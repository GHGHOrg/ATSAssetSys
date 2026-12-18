package app.ghghorg.atsassets.prices

import app.ghghorg.atsassets.core.DailyClose
import app.ghghorg.atsassets.core.HistoryAnswer
import app.ghghorg.atsassets.core.HistoryRequest
import app.ghghorg.atsassets.core.HistorySource
import app.ghghorg.atsassets.core.KeyCheck
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import app.ghghorg.atsassets.ui.FakeStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDate

// 51 step 8 (CR13; spec section 7, Price history; C37; AC-76): the history fetch with a stand-in source that counts calls.
class HistoryRefreshTest {
    private val today = LocalDate.of(2026, 12, 18)
    private val yesterday = LocalDate.of(2026, 12, 17)

    private fun buy(
        ticker: String,
        date: String,
    ): Transaction = Transaction("b-$ticker", "p1", ticker, TransactionType.BUY, LocalDate.parse(date), 1L, BigDecimal.ONE, 100L)

    private fun close(
        ticker: String,
        date: String,
        value: String = "100",
    ): DailyClose = DailyClose(ticker, LocalDate.parse(date), BigDecimal(value))

    /** Answers from [answers] by ticker (Closes of none when not given), recording each request. */
    private class StandIn(
        private val answers: Map<String, HistoryAnswer> = emptyMap(),
    ) : HistorySource {
        val asked = mutableListOf<HistoryRequest>()
        override val name = "Stand-in"

        override fun useKey(key: String?) = Unit

        override fun earliest(today: LocalDate): LocalDate = today.minusYears(2)

        override suspend fun checkKey(key: String): KeyCheck = error("not used")

        override suspend fun closes(
            ticker: String,
            from: LocalDate,
            to: LocalDate,
        ): HistoryAnswer {
            asked.add(HistoryRequest(ticker, from, to))
            return answers[ticker] ?: HistoryAnswer.Closes(emptyList())
        }
    }

    private val pauses = mutableListOf<Duration>()

    private suspend fun run(
        source: HistorySource,
        store: FakeStore,
        transactions: List<Transaction>,
        online: Boolean = true,
    ): HistoryRefresh.Outcome = HistoryRefresh.run(transactions, today, online, source, store) { pauses.add(it) }

    // Each ticker in turn, paced: one pause of the spacing between two requests, none before the first; each ticker's
    // closes kept as they come.
    @Test
    fun eachTicker_isAskedInTurn_pacedWithinTheLimit_andItsClosesKept() = runTest {
        val source =
            StandIn(
                mapOf(
                    "AAPL" to HistoryAnswer.Closes(listOf(close("AAPL", "2026-12-16"), close("AAPL", "2026-12-17"))),
                    "MSFT" to HistoryAnswer.Closes(listOf(close("MSFT", "2026-12-17", "480.5"))),
                ),
            )
        val store = FakeStore()
        val outcome = run(source, store, listOf(buy("MSFT", "2026-12-15"), buy("AAPL", "2026-12-14")))
        assertEquals(
            listOf(HistoryRequest("AAPL", LocalDate.of(2026, 12, 14), yesterday), HistoryRequest("MSFT", LocalDate.of(2026, 12, 15), yesterday)),
            source.asked,
        )
        assertEquals(listOf(HistoryRefresh.SPACING), pauses)
        assertEquals(listOf(close("AAPL", "2026-12-16"), close("AAPL", "2026-12-17"), close("MSFT", "2026-12-17", "480.5")), store.storedCloses)
        assertEquals(2, store.savedCloses.size)
        assertEquals(HistoryRefresh.Outcome(failed = false, noKey = false), outcome)
    }

    // C37: paced at 5 calls a minute at most (search summaries said 5; unverified): 13 seconds between two requests.
    @Test
    fun theSpacing_keepsWithinFiveCallsAMinute() {
        assertEquals(Duration.ofSeconds(13), HistoryRefresh.SPACING)
    }

    // Only missing dates: after the kept closes, a second run asks nothing.
    @Test
    fun aSecondRun_asksOnlyForMissingDates() = runTest {
        val source = StandIn(mapOf("AAPL" to HistoryAnswer.Closes(listOf(close("AAPL", "2026-12-17")))))
        val store = FakeStore().apply { storedCloses = listOf(close("AAPL", "2026-12-15")) }
        run(source, store, listOf(buy("AAPL", "2026-12-15")))
        assertEquals(listOf(HistoryRequest("AAPL", LocalDate.of(2026, 12, 16), yesterday)), source.asked)
        source.asked.clear()
        run(source, store, listOf(buy("AAPL", "2026-12-15")))
        assertEquals(emptyList<HistoryRequest>(), source.asked)
    }

    // What the answer holds outside the request (another ticker, a date not asked for) is not kept.
    @Test
    fun onlyTheAskedTickerAndDates_areKept() = runTest {
        val answer = HistoryAnswer.Closes(listOf(close("AAPL", "2026-12-12"), close("AAPL", "2026-12-16"), close("MSFT", "2026-12-16"), close("AAPL", "2026-12-18")))
        val store = FakeStore()
        run(StandIn(mapOf("AAPL" to answer)), store, listOf(buy("AAPL", "2026-12-15")))
        assertEquals(listOf(close("AAPL", "2026-12-16")), store.storedCloses)
    }

    // An empty answer keeps nothing and fails nothing (a ticker the source does not know: valued at cost, 4.8).
    @Test
    fun anEmptyAnswer_keepsNothing_andIsNoFailure() = runTest {
        val store = FakeStore()
        val outcome = run(StandIn(), store, listOf(buy("ZZZZQX", "2026-12-01")))
        assertEquals(emptyList<DailyClose>(), store.storedCloses)
        assertEquals(0, store.savedCloses.size)
        assertEquals(HistoryRefresh.Outcome(failed = false, noKey = false), outcome)
    }

    // No key: nothing is sent past the first ask (the source sends nothing without one) and nothing is kept.
    @Test
    fun noKey_stopsAtOnce_andSaysSo() = runTest {
        val source = StandIn(mapOf("AAPL" to HistoryAnswer.NoKey, "MSFT" to HistoryAnswer.NoKey))
        val store = FakeStore()
        val outcome = run(source, store, listOf(buy("AAPL", "2026-12-01"), buy("MSFT", "2026-12-01")))
        assertEquals(1, source.asked.size)
        assertEquals(emptyList<Duration>(), pauses)
        assertEquals(HistoryRefresh.Outcome(failed = true, noKey = true), outcome)
    }

    // A refused key, too many calls, no connection or a 5xx would be the same for the next ticker: it stops there, and
    // what is stored stays (section 7).
    @Test
    fun anAnswerTheNextTickerWouldShare_stopsTheRun() = runTest {
        val stoppers = listOf(HistoryAnswer.KeyRefused(401), HistoryAnswer.TooManyCalls, HistoryAnswer.NoAnswer(null), HistoryAnswer.NoAnswer(503))
        for (answer in stoppers) {
            val source = StandIn(mapOf("AAPL" to answer))
            val store = FakeStore().apply { storedCloses = listOf(close("AAPL", "2026-12-14", "250")) }
            val outcome = run(source, store, listOf(buy("AAPL", "2026-12-14"), buy("MSFT", "2026-12-01")))
            assertEquals("$answer", listOf("AAPL"), source.asked.map { it.ticker })
            assertEquals("$answer", listOf(close("AAPL", "2026-12-14", "250")), store.storedCloses)
            assertEquals("$answer", HistoryRefresh.Outcome(failed = true, noKey = false), outcome)
        }
    }

    // An answer about one ticker (unreadable, a 4xx) fails that ticker only: the next is still asked.
    @Test
    fun anAnswerAboutOneTicker_failsItAlone() = runTest {
        for (answer in listOf(HistoryAnswer.Unreadable, HistoryAnswer.NoAnswer(404))) {
            val source = StandIn(mapOf("AAPL" to answer, "MSFT" to HistoryAnswer.Closes(listOf(close("MSFT", "2026-12-17")))))
            val store = FakeStore()
            val outcome = run(source, store, listOf(buy("AAPL", "2026-12-14"), buy("MSFT", "2026-12-14")))
            assertEquals("$answer", listOf("AAPL", "MSFT"), source.asked.map { it.ticker })
            assertEquals("$answer", listOf(close("MSFT", "2026-12-17")), store.storedCloses)
            assertEquals("$answer", HistoryRefresh.Outcome(failed = true, noKey = false), outcome)
        }
    }

    // Offline, nothing is asked: the run fails quietly and what is stored stays.
    @Test
    fun offline_asksNothing() = runTest {
        val source = StandIn()
        val outcome = run(source, FakeStore(), listOf(buy("AAPL", "2026-12-01")), online = false)
        assertEquals(emptyList<HistoryRequest>(), source.asked)
        assertEquals(HistoryRefresh.Outcome(failed = true, noKey = false), outcome)
    }

    // Nothing to ask (no buy): nothing is sent and nothing fails, online or not.
    @Test
    fun nothingToAsk_isNoFailure() = runTest {
        assertEquals(HistoryRefresh.Outcome(failed = false, noKey = false), run(StandIn(), FakeStore(), emptyList()))
        assertEquals(HistoryRefresh.Outcome(failed = false, noKey = false), run(StandIn(), FakeStore(), emptyList(), online = false))
    }
}
