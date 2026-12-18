package app.ghghorg.atsassets.prices.massive

import app.ghghorg.atsassets.core.DailyClose
import app.ghghorg.atsassets.core.DailyCloses
import app.ghghorg.atsassets.core.HistoryAnswer
import app.ghghorg.atsassets.core.HistoryPlan
import app.ghghorg.atsassets.core.HistorySource
import app.ghghorg.atsassets.core.KeyCheck
import app.ghghorg.atsassets.core.MarketDate
import app.ghghorg.atsassets.core.PriceKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.IOException
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Reads Massive's daily aggregates answer (CR13, 51; checked by calls on 2026-12-18): an object with "status" "OK" and,
 * when there are bars, "results", each bar with its close "c" and its timestamp "t" in Unix milliseconds. The keys are
 * read exactly as written: the answer also carries "T", which is not "t".
 */
object MassiveBars {
    /**
     * [ticker]'s closes from [from] to [to] (both included), each at its bar's market date ([HistoryPlan.barDate]) and
     * exact as sent, never as a double (4.10). No "results" is no bar: a range with no market day and a ticker the source
     * does not know both answer so. Unreadable for anything else: not a JSON object, a status other than "OK", a count
     * above 0 with no results, a bar whose "c" is not a number that is a close (above 0, up to 8 decimals) or whose "t"
     * is not a whole number of 0 or more, or two bars on one date. A bar outside the range is left out.
     */
    fun read(
        body: String,
        ticker: String,
        from: LocalDate,
        to: LocalDate,
    ): HistoryAnswer {
        val answer =
            try {
                Json.parseToJsonElement(body) as? JsonObject
            } catch (e: IllegalArgumentException) {
                null
            } ?: return HistoryAnswer.Unreadable
        if (answer.text("status") != "OK") return HistoryAnswer.Unreadable
        val results = answer["results"]
        if (results == null) {
            val count = answer.number("resultsCount")
            return if (count == null || count.signum() == 0) HistoryAnswer.Closes(emptyList()) else HistoryAnswer.Unreadable
        }
        val bars = results as? JsonArray ?: return HistoryAnswer.Unreadable
        val closes = LinkedHashMap<LocalDate, DailyClose>()
        for (bar in bars) {
            val fields = bar as? JsonObject ?: return HistoryAnswer.Unreadable
            val close = fields.number("c")?.takeIf(DailyCloses::isClose) ?: return HistoryAnswer.Unreadable
            val millis = fields.number("t")?.let(::wholeOrNull)?.takeIf { it >= 0 } ?: return HistoryAnswer.Unreadable
            val date = HistoryPlan.barDate(millis)
            if (date in closes) return HistoryAnswer.Unreadable
            closes[date] = DailyClose(ticker, date, close)
        }
        return HistoryAnswer.Closes(closes.values.filter { it.date >= from && it.date <= to })
    }

    private fun wholeOrNull(number: BigDecimal): Long? = try {
        number.longValueExact()
    } catch (e: ArithmeticException) {
        null
    }

    /** The field as an exact decimal, or null when it is missing, JSON null, text or not a number. */
    private fun JsonObject.number(name: String): BigDecimal? {
        val field = this[name] as? JsonPrimitive ?: return null
        return if (field.isString) null else field.content.toBigDecimalOrNull()
    }

    /** The field's text, or null when it is missing or not text. */
    private fun JsonObject.text(name: String): String? {
        val field = this[name] as? JsonPrimitive ?: return null
        return if (field.isString) field.content else null
    }
}

/**
 * K4's history source on Massive's free Stocks Basic plan (CR13, 51; spec section 7, Price history; C35 to C37). The key
 * is the history key given to [useKey], held in memory. It goes in the Authorization header only, never in the URL; no
 * redirect is followed, so it goes to api.massive.com alone. A request carries the ticker and the dates only. Nothing is
 * logged: no ticker, no key, no answer (spec section 9).
 */
class MassiveSource(
    key: String = "",
    // 51 step 11: today in New York, for the key check's date.
    private val today: () -> LocalDate = { LocalDate.now(MarketDate.ZONE) },
    private val open: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
) : HistorySource {
    // The key in use, in memory only; empty is no key.
    @Volatile
    private var key: String = ""

    init {
        useKey(key)
    }

    override val name: String = "Massive"

    /** A text that is not a key is no key: only letters and digits ever reach the header (as the price key, 30). */
    override fun useKey(key: String?) {
        this.key = key?.takeIf(PriceKey::isKey).orEmpty()
    }

    /** C36: the free plan gives 2 years of daily bars (AAPL from 2024-12-18 on 2026-12-18). */
    override fun earliest(today: LocalDate): LocalDate = today.minusYears(YEARS_GIVEN)

    override suspend fun closes(
        ticker: String,
        from: LocalDate,
        to: LocalDate,
    ): HistoryAnswer {
        if (key.isEmpty()) return HistoryAnswer.NoKey
        return withContext(Dispatchers.IO) { fetch(ticker, from, to) }
    }

    /**
     * 51 step 11 (your A): one request of AAPL's bar on the last weekday before today in New York, with [tested] in the
     * header; it carries no data of yours. Only the status is read: 200 accepts the key, 401 and 403 refuse it (a made-up
     * key got 401, 2026-12-18), 429 is too many calls; anything else, a redirect included, is no answer. The key in use
     * is not touched.
     */
    override suspend fun checkKey(key: String): KeyCheck {
        if (!PriceKey.isKey(key)) return KeyCheck.NotAKey
        var day = today().minusDays(1)
        while (day.dayOfWeek == DayOfWeek.SATURDAY || day.dayOfWeek == DayOfWeek.SUNDAY) day = day.minusDays(1)
        return withContext(Dispatchers.IO) {
            var api: HttpURLConnection? = null
            try {
                api = prepared(CHECK_TICKER, day, day, key)
                when (val status = api.responseCode) {
                    HttpURLConnection.HTTP_OK -> KeyCheck.Accepted
                    HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN -> KeyCheck.Refused(status)
                    TOO_MANY_REQUESTS -> KeyCheck.TooManyCalls
                    else -> KeyCheck.NoAnswer(status)
                }
            } catch (e: IOException) {
                KeyCheck.NoAnswer(status = null)
            } finally {
                api?.disconnect()
            }
        }
    }

    // A GET of [ticker]'s daily bars from [from] to [to], not adjusted, with both timeouts, following no redirect, and
    // [bearer] as the key in the Authorization header.
    private fun prepared(
        ticker: String,
        from: LocalDate,
        to: LocalDate,
        bearer: String,
    ): HttpURLConnection {
        val path = "${URLEncoder.encode(ticker, Charsets.UTF_8)}/range/1/day/$from/$to"
        return open(URL("$AGGREGATES$path?adjusted=false&sort=asc&limit=$LIMIT")).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false
            setRequestProperty("Authorization", "Bearer $bearer")
        }
    }

    /**
     * One GET of the daily bars, not adjusted for splits (D11), oldest first, up to 5,000 bars (2 years hold about 500,
     * so one page always holds them). Only the status is trusted before reading: 200 is read, 401 and 403 refuse the key
     * (a made-up key got 401 on 2026-12-18), 429 is too many calls; anything else, a redirect included, is no answer.
     */
    private fun fetch(
        ticker: String,
        from: LocalDate,
        to: LocalDate,
    ): HistoryAnswer {
        var api: HttpURLConnection? = null
        return try {
            api = prepared(ticker, from, to, key)
            when (val status = api.responseCode) {
                HttpURLConnection.HTTP_OK -> api.inputStream.use { MassiveBars.read(it.readBytes().decodeToString(), ticker, from, to) }
                HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN -> HistoryAnswer.KeyRefused(status)
                TOO_MANY_REQUESTS -> HistoryAnswer.TooManyCalls
                else -> HistoryAnswer.NoAnswer(status)
            }
        } catch (e: IOException) {
            HistoryAnswer.NoAnswer(status = null)
        } finally {
            api?.disconnect()
        }
    }

    private companion object {
        const val AGGREGATES = "https://api.massive.com/v2/aggs/ticker/"

        // 51 step 11: the key check's ticker, fixed; no ticker of yours is sent for it.
        const val CHECK_TICKER = "AAPL"
        const val LIMIT = 5000
        const val YEARS_GIVEN = 2L
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        const val TOO_MANY_REQUESTS = 429
    }
}
