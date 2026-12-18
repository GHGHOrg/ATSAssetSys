package app.ghghorg.atsassets.prices.massive

import app.ghghorg.atsassets.core.DailyClose
import app.ghghorg.atsassets.core.HistoryAnswer
import app.ghghorg.atsassets.core.KeyCheck
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

// 51 step 8 (CR13; spec section 7, Price history, section 9; C36, C37; AC-76): the history source on Massive, against
// its answers of 2026-12-18 (your free key; the key is in none of them).
class MassiveSourceTest {
    private fun day(text: String): LocalDate = LocalDate.parse(text)

    private fun close(
        ticker: String,
        date: String,
        value: String,
    ): DailyClose = DailyClose(ticker, day(date), BigDecimal(value))

    // Every connection the source opens, in order, each answering [code] with [body].
    private class Opened(
        code: Int = 200,
        body: String = AAPL_DEC_04_TO_10,
        failure: IOException? = null,
        location: String? = null,
        key: String = "testkey1",
    ) {
        val connections = mutableListOf<FakeConnection>()
        val source =
            MassiveSource(key) { url ->
                FakeConnection(code, body, failure, location).also { it.opened = url }.also(connections::add)
            }
    }

    // Both timestamp forms: Friday 2026-12-04 stamped 00:00 ET, the days from Monday 2026-12-07 stamped 21:00 ET the
    // evening before; each close exact as sent (4.10).
    @Test
    fun aRange_readsEachBarAtItsMarketDate_inBothTimestampForms() = runTest {
        val opened = Opened()
        assertEquals(
            HistoryAnswer.Closes(
                listOf(
                    close("AAPL", "2026-12-04", "345.87"),
                    close("AAPL", "2026-12-07", "349.46"),
                    close("AAPL", "2026-12-08", "354.05"),
                    close("AAPL", "2026-12-09", "352.27"),
                    close("AAPL", "2026-12-10", "341.43"),
                ),
            ),
            opened.source.closes("AAPL", day("2026-12-04"), day("2026-12-10")),
        )
    }

    // One GET, the ticker and the dates in the path, not adjusted for splits; the key in the Authorization header only,
    // never in the URL (section 9); no redirect followed by itself; the connection closed.
    @Test
    fun theRequest_carriesTheTickerAndTheDatesOnly_andTheKeyInAHeader() = runTest {
        val opened = Opened()
        opened.source.closes("AAPL", day("2026-12-04"), day("2026-12-10"))
        val connection = opened.connections.single()
        assertEquals(
            "https://api.massive.com/v2/aggs/ticker/AAPL/range/1/day/2026-12-04/2026-12-10?adjusted=false&sort=asc&limit=5000",
            connection.opened.toString(),
        )
        assertFalse("The key is in the URL", connection.opened.toString().contains("testkey1"))
        assertEquals("Bearer testkey1", connection.getRequestProperty("Authorization"))
        assertEquals("GET", connection.requestMethod)
        assertFalse(connection.instanceFollowRedirects)
        assertTrue(connection.connectTimeout > 0 && connection.readTimeout > 0)
        assertTrue(connection.disconnected)
    }

    // A one-day range gives that day's bar, stamped the evening before (2026-12-18 call 2).
    @Test
    fun aOneDayRange_givesThatDaysBar() = runTest {
        val opened = Opened(body = AAPL_DEC_07)
        assertEquals(
            HistoryAnswer.Closes(listOf(close("AAPL", "2026-12-07", "349.46"))),
            opened.source.closes("AAPL", day("2026-12-07"), day("2026-12-07")),
        )
    }

    // ORLY's 15:1 split on 2025-06-10: each close as traded, $1,348.10 then $91.71, not converted (D11).
    @Test
    fun acrossASplit_eachCloseIsAsTraded() = runTest {
        val closes = (Opened(body = ORLY_JUN_05_TO_12).source.closes("ORLY", day("2025-06-05"), day("2025-06-12")) as HistoryAnswer.Closes).closes
        assertEquals(close("ORLY", "2025-06-09", "1348.1"), closes[2])
        assertEquals(close("ORLY", "2025-06-10", "91.71"), closes[3])
        assertEquals(6, closes.size)
    }

    // A ticker the source does not know gets an empty answer, as a range with no market day would.
    @Test
    fun anUnknownTicker_givesNoCloses() = runTest {
        assertEquals(
            HistoryAnswer.Closes(emptyList()),
            Opened(body = UNKNOWN_TICKER).source.closes("ZZZZQX", day("2026-12-01"), day("2026-12-10")),
        )
    }

    // A bar outside the range asked for is not taken (the source gave none on 2026-12-18; nothing is assumed).
    @Test
    fun aBarOutsideTheRange_isLeftOut() = runTest {
        val closes = (Opened().source.closes("AAPL", day("2026-12-07"), day("2026-12-08")) as HistoryAnswer.Closes).closes
        assertEquals(listOf(day("2026-12-07"), day("2026-12-08")), closes.map { it.date })
    }

    // A made-up key got 401 with "Unknown API Key" (2026-12-18 call 5); 403 is refused too.
    @Test
    fun aRefusedKey_isKeyRefused() = runTest {
        assertEquals(HistoryAnswer.KeyRefused(401), Opened(code = 401, body = MADE_UP_KEY).source.closes("AAPL", day("2026-12-08"), day("2026-12-08")))
        assertEquals(HistoryAnswer.KeyRefused(403), Opened(code = 403, body = MADE_UP_KEY).source.closes("AAPL", day("2026-12-08"), day("2026-12-08")))
    }

    @Test
    fun tooManyCalls_otherStatuses_aRedirect_andNoConnection() = runTest {
        val from = day("2026-12-08")
        assertEquals(HistoryAnswer.TooManyCalls, Opened(code = 429, body = "").source.closes("AAPL", from, from))
        assertEquals(HistoryAnswer.NoAnswer(500), Opened(code = 500, body = "").source.closes("AAPL", from, from))
        // A redirect is not followed: one connection only, and the key goes nowhere else.
        val redirected = Opened(code = 302, body = "", location = "https://elsewhere.example/x")
        assertEquals(HistoryAnswer.NoAnswer(302), redirected.source.closes("AAPL", from, from))
        assertEquals(1, redirected.connections.size)
        assertEquals(HistoryAnswer.NoAnswer(null), Opened(failure = IOException("offline")).source.closes("AAPL", from, from))
    }

    // An answer not in the source's form keeps nothing: not JSON, an error status, results without a close above 0 or a
    // whole time, a count with no results, or two bars on one date.
    @Test
    fun anAnswerNotInTheSourcesForm_isUnreadable() = runTest {
        val bodies =
            listOf(
                "not json",
                "[]",
                """{"status":"ERROR","request_id":"x","error":"Unknown API Key"}""",
                """{"ticker":"AAPL","resultsCount":1,"status":"OK"}""",
                """{"ticker":"AAPL","resultsCount":1,"status":"OK","results":[{"t":1796695200000}]}""",
                """{"ticker":"AAPL","resultsCount":1,"status":"OK","results":[{"c":"354.05","t":1796695200000}]}""",
                """{"ticker":"AAPL","resultsCount":1,"status":"OK","results":[{"c":0,"t":1796695200000}]}""",
                """{"ticker":"AAPL","resultsCount":1,"status":"OK","results":[{"c":354.05}]}""",
                """{"ticker":"AAPL","resultsCount":1,"status":"OK","results":[{"c":354.05,"t":1796695200000.5}]}""",
                """{"ticker":"AAPL","resultsCount":1,"status":"OK","results":[{"c":354.05,"T":1796695200000}]}""",
                """{"ticker":"AAPL","resultsCount":2,"status":"OK","results":[{"c":354.05,"t":1796695200000},{"c":354.06,"t":1796695200000}]}""",
            )
        for (body in bodies) {
            assertEquals(body, HistoryAnswer.Unreadable, Opened(body = body).source.closes("AAPL", day("2026-12-01"), day("2026-12-10")))
        }
    }

    // No key, or a text that is no key: NoKey, and nothing is sent.
    @Test
    fun noKey_connectsNowhere() = runTest {
        for (text in listOf(null, "", "abc 123", "abc\n123")) {
            val opened = Opened()
            opened.source.useKey(text)
            assertEquals(text, HistoryAnswer.NoKey, opened.source.closes("AAPL", day("2026-12-08"), day("2026-12-08")))
            assertEquals(text, 0, opened.connections.size)
        }
        assertEquals(HistoryAnswer.NoKey, Opened(key = "").source.closes("AAPL", day("2026-12-08"), day("2026-12-08")))
    }

    @Test
    fun useKey_theNextCallsUseTheNewKey() = runTest {
        val opened = Opened()
        opened.source.useKey("newkey2")
        opened.source.closes("AAPL", day("2026-12-04"), day("2026-12-10"))
        assertEquals("Bearer newkey2", opened.connections.single().getRequestProperty("Authorization"))
    }

    // 51 step 11 (your A): a key is tested with one request for AAPL on the last weekday before today in New York, with
    // the tested key in the header and the key in use untouched; 200 accepts it, 401 and 403 refuse it (a made-up key got
    // 401, 2026-12-18).
    @Test
    fun checkKey_isOneRequestForAFixedTicker_withTheTestedKey() = runTest {
        val connections = mutableListOf<FakeConnection>()
        // Monday 2026-12-21 in New York: the last weekday before it is Friday 2026-12-18.
        val source =
            MassiveSource("testkey1", today = { day("2026-12-21") }) { url ->
                FakeConnection(200, AAPL_DEC_07).also { it.opened = url }.also(connections::add)
            }
        assertEquals(KeyCheck.Accepted, source.checkKey("newkey2"))
        val check = connections.single()
        assertEquals(
            "https://api.massive.com/v2/aggs/ticker/AAPL/range/1/day/2026-12-18/2026-12-18?adjusted=false&sort=asc&limit=5000",
            check.opened.toString(),
        )
        assertEquals("Bearer newkey2", check.getRequestProperty("Authorization"))
        assertFalse(check.instanceFollowRedirects)
        assertTrue(check.disconnected)
        // The key in use is still the first.
        source.closes("AAPL", day("2026-12-07"), day("2026-12-07"))
        assertEquals("Bearer testkey1", connections.last().getRequestProperty("Authorization"))
    }

    @Test
    fun checkKey_answers() = runTest {
        suspend fun checked(
            code: Int,
            failure: IOException? = null,
        ): KeyCheck = MassiveSource("testkey1") { FakeConnection(code, MADE_UP_KEY, failure) }.checkKey("newkey2")
        assertEquals(KeyCheck.Refused(401), checked(401))
        assertEquals(KeyCheck.Refused(403), checked(403))
        assertEquals(KeyCheck.TooManyCalls, checked(429))
        assertEquals(KeyCheck.NoAnswer(500), checked(500))
        assertEquals(KeyCheck.NoAnswer(302), checked(302))
        assertEquals(KeyCheck.NoAnswer(null), checked(200, IOException("offline")))
    }

    @Test
    fun checkKey_aTextThatIsNoKey_isNotAKey_andConnectsNowhere() = runTest {
        for (text in listOf("", "abc 123", "abc\n123", "abc:123")) {
            val opened = Opened()
            assertEquals(text, KeyCheck.NotAKey, opened.source.checkKey(text))
            assertEquals(text, 0, opened.connections.size)
        }
    }

    // C36: the free plan gives 2 years; the source's name as the screens show it.
    @Test
    fun theEarliestDate_isTwoYearsBack_andItsName() {
        val source = MassiveSource("testkey1")
        assertEquals(day("2024-12-18"), source.earliest(day("2026-12-18")))
        assertEquals("Massive", source.name)
    }
}

/** Massive's answer for AAPL, 2026-12-04 to 2026-12-10, not adjusted (2026-12-18 call 1), as sent. */
private const val AAPL_DEC_04_TO_10 =
    """{"ticker":"AAPL","queryCount":5,"resultsCount":5,"adjusted":false,"results":[{"v":3.4402411095723e+07,"vw":346.8927,"o":349.76,"c":345.87,"h":350.9199,"l":344.27,"t":1796360400000,"n":642252},{"v":3.0017582843723e+07,"vw":348.5546,"o":348.84,"c":349.46,"h":352.16,"l":345.33,"t":1796608800000,"n":672380},{"v":3.8083153707308e+07,"vw":352.7824,"o":350.63,"c":354.05,"h":354.7,"l":348.16,"t":1796695200000,"n":630969},{"v":3.1715296400614e+07,"vw":351.3378,"o":353.56,"c":352.27,"h":353.85,"l":348.14,"t":1796781600000,"n":591380},{"v":4.0289250989953e+07,"vw":343.8198,"o":348.2,"c":341.43,"h":351.78,"l":340.87,"t":1796868000000,"n":729422}],"status":"OK","request_id":"ba11a3c2ae1b1f729b31932c62e8c30d","count":5}"""

/** Massive's answer for AAPL, 2026-12-07 alone (2026-12-18 call 2), as sent. */
private const val AAPL_DEC_07 =
    """{"ticker":"AAPL","queryCount":1,"resultsCount":1,"adjusted":false,"results":[{"v":3.0017582843723e+07,"vw":348.5546,"o":348.84,"c":349.46,"h":352.16,"l":345.33,"t":1796608800000,"n":672380}],"status":"OK","request_id":"9293ae1a0cf7945cfcd7febbfdd5c72f","count":1}"""

/** Massive's answer for ORLY, 2025-06-05 to 2025-06-12, not adjusted, across its 15:1 split (2026-12-18 call 3), as sent. */
private const val ORLY_JUN_05_TO_12 =
    """{"ticker":"ORLY","queryCount":6,"resultsCount":6,"adjusted":false,"results":[{"v":266024,"vw":1369.0353,"o":1362.94,"c":1371.8,"h":1375.06,"l":1358.86,"t":1749096000000,"n":19838},{"v":333777,"vw":1382.6039,"o":1378.78,"c":1377.72,"h":1394.41,"l":1367.375,"t":1749182400000,"n":22045},{"v":372411,"vw":1346.7999,"o":1375,"c":1348.1,"h":1376.215,"l":1332.3,"t":1749441600000,"n":27503},{"v":5.204007e+06,"vw":91.2268,"o":90,"c":91.71,"h":92.12,"l":89.61,"t":1749528000000,"n":104835},{"v":5.804062e+06,"vw":90.24,"o":91.71,"c":90.01,"h":91.8716,"l":89.53,"t":1749614400000,"n":92610},{"v":4.604028e+06,"vw":90.7762,"o":90.05,"c":91.05,"h":91.34,"l":90,"t":1749700800000,"n":65598}],"status":"OK","request_id":"84065e7217aef8f7997f746c9a209e86","count":6}"""

/** Massive's answer for a ticker it does not know (2026-12-18 call 4), as sent. */
private const val UNKNOWN_TICKER =
    """{"ticker":"ZZZZQX","queryCount":0,"resultsCount":0,"adjusted":false,"status":"OK","request_id":"c3a596020bbae2c52414ec07b8099025"}"""

/** Massive's 401 answer to a made-up key (2026-12-18 call 5), as sent. */
private const val MADE_UP_KEY = """{"status":"ERROR","request_id":"1c952c11a954a6fcf9ee784707fcb0d6","error":"Unknown API Key"}"""

/** An HttpURLConnection that answers from memory. [failure] is thrown when the status is asked for. */
private class FakeConnection(
    private val code: Int,
    private val body: String,
    private val failure: IOException? = null,
    private val location: String? = null,
) : HttpURLConnection(URL("https://example.invalid/")) {
    override fun getHeaderField(name: String?): String? = if (name.equals("Location", ignoreCase = true)) location else null

    lateinit var opened: URL
    var disconnected = false

    override fun connect() {
        failure?.let { throw it }
    }

    override fun getResponseCode(): Int {
        failure?.let { throw it }
        return code
    }

    override fun getInputStream(): InputStream {
        failure?.let { throw it }
        if (code >= 400) throw IOException("HTTP $code")
        return ByteArrayInputStream(body.toByteArray())
    }

    override fun disconnect() {
        disconnected = true
    }

    override fun usingProxy(): Boolean = false
}
