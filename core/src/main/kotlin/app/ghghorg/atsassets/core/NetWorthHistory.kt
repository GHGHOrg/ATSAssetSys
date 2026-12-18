package app.ghghorg.atsassets.core

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/**
 * Net worth on one New York calendar date (CR13, 51; spec 4.8, Net worth on a past day): [value] exact (4.10), and
 * [atCost] when a holding with shares had no close on or before that date and was valued at the cost of its remaining
 * lots ("valued at cost").
 */
data class NetWorthPoint(
    val date: LocalDate,
    val value: Fraction,
    val atCost: Boolean,
)

/**
 * A month's month-end value (4.8): the value of its last day, or today's for the current month; [change] is that value
 * less the previous month's, null for the first month. [atCost] as its day's. Exact (4.10); never colored (C11).
 */
data class MonthEnd(
    val month: YearMonth,
    val value: Fraction,
    val change: Fraction?,
    val atCost: Boolean,
)

/**
 * Every holding at the end of each day, asked day after day in order (51 step 9, your B): each holding's shares and cost
 * as running sums of its entries' [UnitChange]s, times its split product that day, so the whole history is one pass in
 * date order, not a replay per day. A holding whose changes the ledger cannot give as sums is replayed on the dates of
 * its own transactions instead (Ledger.lots). Either way the figures are [Holdings.holdings]' for that day.
 */
internal class DailyHoldings(
    transactions: List<Transaction>,
) {
    private val ledger = Ledger(transactions)
    private val keys = transactions.map { it.portfolioId to it.ticker }.distinct().sortedWith(compareBy({ it.first }, { it.second }))
    private val summed = keys.mapNotNull { key -> ledger.unitChanges(key)?.let { Summed(key, it) } }
    private val replayed =
        keys.filter { key -> summed.none { it.key == key } }.map { key ->
            Replayed(key, java.util.TreeSet(transactions.filter { (it.portfolioId to it.ticker) == key }.map { it.date }))
        }

    /** The holdings with a buy dated [day] or earlier, at its end; [day] never goes back between two calls. */
    fun at(day: LocalDate): List<Holding> {
        val end = Place.endOf(day)
        val held = ArrayList<Holding>()
        for (holding in summed) holding.at(end)?.let(held::add)
        for (holding in replayed) holding.at(day)?.let(held::add)
        return held.sortedWith(compareBy<Holding>({ it.portfolioId }, { it.ticker }))
    }

    private inner class Summed(
        val key: Pair<String, String>,
        private val changes: List<UnitChange>,
    ) {
        private var next = 0
        private var units = Fraction.ZERO
        private var cost = Fraction.ZERO

        fun at(end: Place): Holding? {
            while (next < changes.size && changes[next].place <= end) {
                units += changes[next].units
                cost += changes[next].cost
                next++
            }
            if (next == 0) return null
            return Holding(key.first, key.second, ledger.splitProduct(key, end) * units, cost)
        }
    }

    private inner class Replayed(
        private val key: Pair<String, String>,
        private val dates: java.util.SortedSet<LocalDate>,
    ) {
        private var last: LocalDate? = null
        private var held: Holding? = null

        fun at(day: LocalDate): Holding? {
            val latest = dates.headSet(day.plusDays(1)).lastOrNull() ?: return null
            if (latest != last) {
                val lots = ledger.lots(latest, key)
                held =
                    if (lots.isEmpty()) {
                        null
                    } else {
                        Holding(key.first, key.second, lots.fold(Fraction.ZERO) { sum, lot -> sum + lot.remainingQuantity }, lots.fold(Fraction.ZERO) { sum, lot -> sum + lot.cost })
                    }
                last = latest
            }
            return held
        }
    }
}

/** K3's net worth over time (CR13, 51; spec 4.8, view 2). Reads records and closes; never writes them. */
object NetWorthHistory {
    /**
     * One point per New York calendar date from the opening balance's date (the earliest cash entry's) to [today], in
     * order. Each day before [today] is the cash balance at its end plus, for each holding with shares at its end, those
     * shares × that ticker's latest close on or before it from [closes], or the cost of its remaining lots with none
     * ("valued at cost"). The shares are those held at the end of the day in that day's terms, as the replay gives them
     * (Ledger): entries dated that day or earlier in the order of 4.1, a split from its own date only, a reversal from its
     * own date (4.6), so a close as traded meets shares as held (D11). [today]'s point is [todayNetWorth], the net worth
     * card's figure.
     */
    fun points(
        entries: List<CashEntry>,
        transactions: List<Transaction>,
        closes: List<DailyClose>,
        today: LocalDate,
        todayNetWorth: Fraction,
    ): List<NetWorthPoint> {
        val start = entries.minOfOrNull { it.date } ?: return emptyList()
        if (start > today) return emptyList()
        val cash = entries.sortedBy { it.date }
        val closesOf = closes.groupBy { it.ticker }.mapValues { (_, kept) -> kept.sortedBy { it.date } }
        val nextClose = HashMap<String, Int>()
        val latest = HashMap<String, BigDecimal>()
        var cashIndex = 0
        var balance = 0L
        val points = ArrayList<NetWorthPoint>()
        val days = DailyHoldings(transactions)
        var day = start
        while (day < today) {
            while (cashIndex < cash.size && cash[cashIndex].date <= day) balance = Math.addExact(balance, cash[cashIndex++].amountCents)
            var value = Fraction.ofCents(balance)
            var atCost = false
            for (holding in days.at(day)) {
                if (holding.shares.signum() <= 0) continue
                val close = latestClose(holding.ticker, day, closesOf, nextClose, latest)
                if (close == null) {
                    value += holding.cost
                    atCost = true
                } else {
                    value += holding.shares * Fraction.of(close)
                }
            }
            points += NetWorthPoint(day, value, atCost)
            day = day.plusDays(1)
        }
        points += NetWorthPoint(today, todayNetWorth, atCost = false)
        return points
    }

    /** The month-end values of [points], one per month in order (4.8): each month's last point, and its change. */
    fun monthEnds(points: List<NetWorthPoint>): List<MonthEnd> {
        val ends = points.groupBy { YearMonth.from(it.date) }.map { (month, days) -> month to days.last() }
        return ends.mapIndexed { index, (month, last) ->
            MonthEnd(month, last.value, change = if (index == 0) null else last.value - ends[index - 1].second.value, atCost = last.atCost)
        }
    }

    // [ticker]'s latest close on or before [day]; the days only move forward, so each ticker's closes are walked once.
    private fun latestClose(
        ticker: String,
        day: LocalDate,
        closesOf: Map<String, List<DailyClose>>,
        next: HashMap<String, Int>,
        latest: HashMap<String, BigDecimal>,
    ): BigDecimal? {
        val kept = closesOf[ticker] ?: return null
        var index = next[ticker] ?: 0
        while (index < kept.size && kept[index].date <= day) latest[ticker] = kept[index++].value
        next[ticker] = index
        return latest[ticker]
    }
}
