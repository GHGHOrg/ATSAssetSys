package app.ghghorg.atsassets.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/**
 * What the history source answered for one ticker's range (CR13, 51; spec section 7, Price history). [Closes] holds the
 * bars it gave, by market date, possibly none: a range with no market day and a ticker the source does not know get the
 * same empty answer (2026-12-18 calls). The rest keep what is stored and are tried again at the next refresh.
 */
sealed interface HistoryAnswer {
    data class Closes(
        val closes: List<DailyClose>,
    ) : HistoryAnswer

    /** No history key is saved: nothing was sent. */
    data object NoKey : HistoryAnswer

    /** The source refused the key (401 for a made-up key on 2026-12-18). */
    data class KeyRefused(
        val status: Int,
    ) : HistoryAnswer

    data object TooManyCalls : HistoryAnswer

    /** No answer: offline, a timeout, or an unexpected status; [status] is null when none came. */
    data class NoAnswer(
        val status: Int?,
    ) : HistoryAnswer

    /** An answer that is not the source's form; nothing of it is kept. */
    data object Unreadable : HistoryAnswer
}

/**
 * K4's history source (CR13, 51; C36, C37), separate from the selected price source: daily closes as traded, not
 * adjusted for splits (D11). Its key is the history key, held in memory and set by [useKey]; it travels in a header
 * only, never in a URL, and is never logged (spec section 9).
 */
interface HistorySource {
    /** The source's name as the screens show it (30). */
    val name: String

    /** A text that is not a key ([PriceKey.isKey]) is no key. */
    fun useKey(key: String?)

    /** The earliest market date the source gives on [today] (C36: 2 years on the free plan). */
    fun earliest(today: LocalDate): LocalDate

    /**
     * 51 step 11 (your A): tests [key] at the source before it is saved, as the price key is (30 decision 2), without
     * keeping it: the key in use does not change. Never throws for a network failure.
     */
    suspend fun checkKey(key: String): KeyCheck

    /** [ticker]'s closes from [from] to [to], both market dates and both included. Never throws for a network failure. */
    suspend fun closes(
        ticker: String,
        from: LocalDate,
        to: LocalDate,
    ): HistoryAnswer
}

/** One request of the history fetch: [ticker]'s closes from [from] to [to], both included. */
data class HistoryRequest(
    val ticker: String,
    val from: LocalDate,
    val to: LocalDate,
)

object HistoryPlan {
    /**
     * The requests for the closes not kept yet (section 7, Price history), by ticker. Which: every ticker with a buy
     * that is not reversed (a reversed buy held no share on any day, so its closes would never be used), held now or
     * not, from the later of its first such buy and [earliest] to the day before [today] (New York). Only missing dates:
     * after its last kept close; and before its first kept close only when its first buy, not the source's edge, sets
     * the start, so the days the source does not give are not asked again at each refresh. A range with no weekday holds
     * no market day and is not asked.
     */
    fun requests(
        transactions: List<Transaction>,
        kept: List<DailyClose>,
        today: LocalDate,
        earliest: LocalDate,
    ): List<HistoryRequest> {
        val reversed = transactions.mapNotNullTo(HashSet()) { it.reversesId }
        val firstBuys =
            transactions
                .filter { it.type == TransactionType.BUY && it.id !in reversed }
                .groupBy { it.ticker }
                .mapValues { (_, buys) -> buys.minOf { it.date } }
        val keptDates = kept.groupBy({ it.ticker }, { it.date })
        val yesterday = today.minusDays(1)
        return firstBuys.keys.sorted().flatMap { ticker ->
            val firstBuy = firstBuys.getValue(ticker)
            val start = maxOf(firstBuy, earliest)
            val dates = keptDates[ticker].orEmpty()
            val ranges =
                if (dates.isEmpty()) {
                    listOf(start to yesterday)
                } else {
                    val before = if (firstBuy >= earliest) start to dates.min().minusDays(1) else null
                    listOfNotNull(before, dates.max().plusDays(1) to yesterday)
                }
            ranges.filter { (from, to) -> hasWeekday(from, to) }.map { (from, to) -> HistoryRequest(ticker, from, to) }
        }
    }

    /**
     * A bar's market date from its timestamp [millis] (section 7, CHECKED 2026-12-18): the date in New York, or the next
     * date when the time there is 12:00 or later, as the source stamps its bars at 00:00 ET on their date before
     * 2026-12-07 and at 21:00 ET on the evening before from then on.
     */
    fun barDate(millis: Long): LocalDate {
        val time = Instant.ofEpochMilli(millis).atZone(MarketDate.ZONE)
        return if (time.hour >= NOON) time.toLocalDate().plusDays(1) else time.toLocalDate()
    }

    private const val NOON = 12

    // True when [from] to [to] (both included) holds a Monday to Friday.
    private fun hasWeekday(
        from: LocalDate,
        to: LocalDate,
    ): Boolean {
        if (from > to) return false
        if (to.toEpochDay() - from.toEpochDay() >= 2) return true
        return generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.any {
            it.dayOfWeek != DayOfWeek.SATURDAY && it.dayOfWeek != DayOfWeek.SUNDAY
        }
    }
}
