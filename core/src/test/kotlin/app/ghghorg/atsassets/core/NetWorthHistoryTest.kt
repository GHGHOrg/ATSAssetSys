package app.ghghorg.atsassets.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.time.LocalDate
import java.time.YearMonth

// 51 step 9 (CR13; spec 4.8, Net worth on a past day; AC-75): net worth on each day, and the month-end values.
class NetWorthHistoryTest {
    private fun dollars(value: Long): Fraction = Fraction.of(BigInteger.valueOf(value), BigInteger.ONE)

    private fun day(text: String): LocalDate = LocalDate.parse(text)

    private fun trade(
        id: String,
        type: TransactionType,
        date: String,
        quantity: String,
        totalCents: Long,
        seq: Long,
        allocations: List<SellAllocation> = emptyList(),
        split: SplitRatio? = null,
        reversesId: String? = null,
    ): Transaction = Transaction(id, "p1", "AAPL", type, day(date), seq, BigDecimal(quantity), totalCents, reversesId, allocations, split)

    private fun cash(
        id: String,
        date: String,
        cents: Long,
        seq: Long,
        type: CashType = CashType.TRADE,
    ): CashEntry = CashEntry(id, day(date), cents, type, "", seq)

    private fun close(
        date: String,
        value: String,
        ticker: String = "AAPL",
    ): DailyClose = DailyClose(ticker, day(date), BigDecimal(value))

    // Example A (spec 4.8): opening $10,000 on Jan 1; buy 10 for $1,000 on Jan 2; buy 10 for $1,500 on Feb 1; sell 12 for
    // $2,100 on Mar 1 from lot 1 × 10 and lot 2 × 2.
    private val b1 = trade("b1", TransactionType.BUY, "2026-01-02", "10", 100_000L, 2L)
    private val b2 = trade("b2", TransactionType.BUY, "2026-02-01", "10", 150_000L, 3L)
    private val s1 =
        trade(
            "s1",
            TransactionType.SELL,
            "2026-03-01",
            "12",
            210_000L,
            4L,
            allocations = listOf(SellAllocation("b1", dollars(10)), SellAllocation("b2", dollars(2))),
        )
    private val exampleA = listOf(b1, b2, s1)
    private val exampleACash =
        listOf(
            cash("o1", "2026-01-01", 1_000_000L, 1L, CashType.OPENING_BALANCE),
            cash("c1", "2026-01-02", -100_000L, 2L),
            cash("c2", "2026-02-01", -150_000L, 3L),
            cash("c3", "2026-03-01", 210_000L, 4L),
        )

    // AC-75's closes as traded: $105 on Jan 2, $140 the last in January (Jan 30), $148 on Feb 1, $160 the last in
    // February (Feb 27), $170 on Mar 1.
    private val exampleACloses =
        listOf(close("2026-01-02", "105"), close("2026-01-30", "140"), close("2026-02-01", "148"), close("2026-02-27", "160"), close("2026-03-01", "170"))

    private val today = day("2026-03-03")

    // Today's point is the net worth card's figure, whatever the closes say (4.8): here Example A at $160.
    private val cardToday = dollars(10_880)

    private fun points(
        closes: List<DailyClose>,
        transactions: List<Transaction> = exampleA,
        entries: List<CashEntry> = exampleACash,
        on: LocalDate = today,
    ): Map<LocalDate, NetWorthPoint> = NetWorthHistory.points(entries, transactions, closes, on, cardToday).associateBy { it.date }

    @Test
    fun exampleA_eachDayIsCashPlusSharesTimesThatDaysClose() {
        val points = points(exampleACloses)
        assertEquals(NetWorthPoint(day("2026-01-01"), dollars(10_000), atCost = false), points[day("2026-01-01")])
        // $9,000 + 10 × $105.
        assertEquals(NetWorthPoint(day("2026-01-02"), dollars(10_050), atCost = false), points[day("2026-01-02")])
        // A day with no close of its own uses the latest close before it.
        assertEquals(NetWorthPoint(day("2026-01-03"), dollars(10_050), atCost = false), points[day("2026-01-03")])
        assertEquals(dollars(10_050), points.getValue(day("2026-01-29")).value)
        // $9,000 + 10 × $140; Jan 31 keeps Jan 30's close.
        assertEquals(dollars(10_400), points.getValue(day("2026-01-31")).value)
        // $7,500 + 20 × $148.
        assertEquals(NetWorthPoint(day("2026-02-01"), dollars(10_460), atCost = false), points[day("2026-02-01")])
        // $7,500 + 20 × $160.
        assertEquals(dollars(10_700), points.getValue(day("2026-02-28")).value)
        // $9,600 + 8 × $170.
        assertEquals(NetWorthPoint(day("2026-03-01"), dollars(10_960), atCost = false), points[day("2026-03-01")])
        assertEquals(dollars(10_960), points.getValue(day("2026-03-02")).value)
    }

    // One point per New York calendar date, from the opening balance's date to today, in order; today's is the card's.
    @Test
    fun onePointPerDay_fromTheOpeningBalance_toToday_whichIsTheCardsFigure() {
        val points = NetWorthHistory.points(exampleACash, exampleA, exampleACloses, today, cardToday)
        assertEquals(day("2026-01-01"), points.first().date)
        assertEquals(today, points.last().date)
        assertEquals(62, points.size)
        assertEquals(points.map { it.date }, points.map { it.date }.sorted())
        assertEquals(NetWorthPoint(today, cardToday, atCost = false), points.last())
    }

    // With no close at all, each holding is valued at the cost of its remaining lots, and its days are "valued at cost";
    // a day with no holding is not.
    @Test
    fun exampleA_withNoCloseAtAll_isValuedAtCost() {
        val points = points(emptyList())
        assertEquals(NetWorthPoint(day("2026-01-01"), dollars(10_000), atCost = false), points[day("2026-01-01")])
        // $9,000 + $1,000.
        assertEquals(NetWorthPoint(day("2026-01-02"), dollars(10_000), atCost = true), points[day("2026-01-02")])
        // $7,500 + $2,500.
        assertEquals(NetWorthPoint(day("2026-02-01"), dollars(10_000), atCost = true), points[day("2026-02-01")])
        // $9,600 + $1,200.
        assertEquals(NetWorthPoint(day("2026-03-01"), dollars(10_800), atCost = true), points[day("2026-03-01")])
    }

    // A close after a day does not count for it: before Jan 2's close, nothing; a holding with a close only later is
    // valued at cost until that close.
    @Test
    fun aDayBeforeTheFirstClose_isValuedAtCost() {
        val points = points(listOf(close("2026-01-05", "105")))
        assertEquals(NetWorthPoint(day("2026-01-02"), dollars(10_000), atCost = true), points[day("2026-01-02")])
        assertEquals(NetWorthPoint(day("2026-01-05"), dollars(10_050), atCost = false), points[day("2026-01-05")])
    }

    // AC-75: January $10,400 with no change, February $10,700 with +$300.00; the current month is today's value.
    @Test
    fun exampleA_monthEnds() {
        val ends = NetWorthHistory.monthEnds(NetWorthHistory.points(exampleACash, exampleA, exampleACloses, today, cardToday))
        assertEquals(
            listOf(
                MonthEnd(YearMonth.of(2026, 1), dollars(10_400), change = null, atCost = false),
                MonthEnd(YearMonth.of(2026, 2), dollars(10_700), change = dollars(300), atCost = false),
                MonthEnd(YearMonth.of(2026, 3), cardToday, change = dollars(180), atCost = false),
            ),
            ends,
        )
    }

    // A month whose last day is valued at cost says so.
    @Test
    fun aMonthEndValuedAtCost_saysSo() {
        val ends = NetWorthHistory.monthEnds(NetWorthHistory.points(exampleACash, exampleA, emptyList(), today, cardToday))
        assertEquals(MonthEnd(YearMonth.of(2026, 1), dollars(10_000), change = null, atCost = true), ends[0])
        assertEquals(MonthEnd(YearMonth.of(2026, 2), dollars(10_000), change = Fraction.ZERO, atCost = true), ends[1])
    }

    // Example B: buy 10 for $1,000 on Jan 2; a 2:1 split on Mar 1; a buy of 5 for $500 dated Feb 15 entered afterwards.
    // A split counts from its own date only, so a close as traded meets shares as held: Feb 28 values 15 shares at $104,
    // Mar 1 values 30 shares at $52, both $1,560.00 (D11).
    @Test
    fun exampleB_acrossTheSplit_eachDayIsInThatDaysTerms() {
        val buy = trade("b1", TransactionType.BUY, "2026-01-02", "10", 100_000L, 2L)
        val split = trade("x1", TransactionType.SPLIT, "2026-03-01", "0", 0L, 3L, split = SplitRatio(2, 1))
        val late = trade("b2", TransactionType.BUY, "2026-02-15", "5", 50_000L, 4L)
        val entries =
            listOf(
                cash("o1", "2026-01-01", 1_000_000L, 1L, CashType.OPENING_BALANCE),
                cash("c1", "2026-01-02", -100_000L, 2L),
                cash("c2", "2026-02-15", -50_000L, 4L),
            )
        val points = points(listOf(close("2026-02-28", "104"), close("2026-03-01", "52")), listOf(buy, split, late), entries)
        // $8,500 + 15 × $104.
        assertEquals(dollars(10_060), points.getValue(day("2026-02-28")).value)
        // $8,500 + 30 × $52.
        assertEquals(dollars(10_060), points.getValue(day("2026-03-01")).value)
    }

    // A reversal changes the line from its own date on only (4.6: the records as they stand). Example A to Feb 20, with
    // the Feb 1 buy reversed on Feb 10 and its $1,500 back in cash that day.
    @Test
    fun aReversal_changesTheLineFromItsOwnDateOnly() {
        val reversal = trade("r1", TransactionType.REVERSAL, "2026-02-10", "0", 0L, 5L, reversesId = "b2")
        val entries = exampleACash.dropLast(1) + cash("c4", "2026-02-10", 150_000L, 5L)
        val points = points(listOf(close("2026-02-01", "148")), listOf(b1, b2, reversal), entries, on = day("2026-02-20"))
        // Feb 9: $7,500 + 20 × $148; Feb 10: $9,000 + 10 × $148.
        assertEquals(dollars(10_460), points.getValue(day("2026-02-09")).value)
        assertEquals(dollars(10_480), points.getValue(day("2026-02-10")).value)
    }

    // The same ticker in two portfolios takes the same close; one holding at cost makes the day "valued at cost".
    @Test
    fun twoHoldings_oneWithoutClose_makeTheDayValuedAtCost() {
        val other = Transaction("m1", "p2", "MSFT", TransactionType.BUY, day("2026-01-02"), 5L, BigDecimal("2"), 80_000L)
        val inQ = Transaction("q1", "p2", "AAPL", TransactionType.BUY, day("2026-01-02"), 6L, BigDecimal("1"), 10_000L)
        val entries = exampleACash.take(2) + cash("c5", "2026-01-02", -80_000L, 5L) + cash("c6", "2026-01-02", -10_000L, 6L)
        val points = points(listOf(close("2026-01-02", "105")), listOf(b1, other, inQ), entries, on = day("2026-01-05"))
        // $8,100 cash + 11 AAPL × $105 + MSFT at its $800 cost.
        assertEquals(NetWorthPoint(day("2026-01-02"), dollars(10_055), atCost = true), points[day("2026-01-02")])
        // With MSFT's close too, the day is not at cost: 2 × $410 = $820.
        val priced = points(listOf(close("2026-01-02", "105"), close("2026-01-02", "410", "MSFT")), listOf(b1, other, inQ), entries, on = day("2026-01-05"))
        assertEquals(NetWorthPoint(day("2026-01-02"), dollars(10_075), atCost = false), priced[day("2026-01-02")])
    }

    // Exact (4.10): 3 shares bought for $1.00 at a close of $0.3333 are $0.9999, not rounded per day.
    @Test
    fun eachValue_isExact() {
        val buy = trade("b1", TransactionType.BUY, "2026-01-02", "3", 100L, 2L)
        val entries = listOf(cash("o1", "2026-01-01", 1_000L, 1L, CashType.OPENING_BALANCE), cash("c1", "2026-01-02", -100L, 2L))
        val points = points(listOf(close("2026-01-02", "0.3333")), listOf(buy), entries, on = day("2026-01-03"))
        assertEquals(Fraction.of(BigDecimal("9.9999")), points.getValue(day("2026-01-02")).value)
    }

    // Your B (51 step 9): the running sums give exactly the replay's holdings (Holdings.holdings) on every day, on both
    // timing shapes, whose recipe has every kind of entry: buys, sells across two lots, splits both ways, and reversals
    // of a sell, a split and a buy; and on Examples A and B.
    @Test
    fun theRunningSums_matchTheReplay_onEveryDay() {
        val histories =
            ScaleShape.entries.flatMap { shape -> listOf(100, 300).map { ScaleHistories.build(it, shape).transactions } } +
                listOf(exampleA, ExampleB.transactions)
        for (transactions in histories) {
            val daily = DailyHoldings(transactions)
            var day = transactions.minOf { it.date }.minusDays(1)
            val last = transactions.maxOf { it.date }.plusDays(2)
            while (day <= last) {
                assertEquals("$day", Holdings.holdings(transactions, day), daily.at(day))
                day = day.plusDays(1)
            }
        }
    }

    // A split factor that is not above 0 (K1 never saves one) leaves no sums: that holding is replayed, with the same
    // figures. A factor of −1, as the replay values it (a factor of 0 the replay cannot value either).
    @Test
    fun aHoldingWithoutSums_isReplayed_withTheSameFigures() {
        val negative = trade("x0", TransactionType.SPLIT, "2026-02-10", "0", 0L, 5L, split = SplitRatio(-1, 1))
        val transactions = listOf(b1, b2, negative)
        assertEquals(null, Ledger(transactions).unitChanges("p1" to "AAPL"))
        val daily = DailyHoldings(transactions)
        var day = day("2026-01-01")
        while (day <= day("2026-02-15")) {
            assertEquals("$day", Holdings.holdings(transactions, day), daily.at(day))
            day = day.plusDays(1)
        }
    }

    private object ExampleB {
        val transactions =
            listOf(
                Transaction("b1", "p1", "AAPL", TransactionType.BUY, LocalDate.parse("2026-01-02"), 2L, BigDecimal("10"), 100_000L),
                Transaction("x1", "p1", "AAPL", TransactionType.SPLIT, LocalDate.parse("2026-03-01"), 3L, BigDecimal.ZERO, 0L, split = SplitRatio(2, 1)),
                Transaction("b2", "p1", "AAPL", TransactionType.BUY, LocalDate.parse("2026-02-15"), 4L, BigDecimal("5"), 50_000L),
            )
    }

    // No data, no points; no month-ends either.
    @Test
    fun noCashEntry_hasNoPoint() {
        assertEquals(emptyList<NetWorthPoint>(), NetWorthHistory.points(emptyList(), emptyList(), emptyList(), today, Fraction.ZERO))
        assertEquals(emptyList<MonthEnd>(), NetWorthHistory.monthEnds(emptyList()))
    }
}
