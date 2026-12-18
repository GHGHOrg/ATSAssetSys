package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.DailyClose
import app.ghghorg.atsassets.core.Fraction
import app.ghghorg.atsassets.core.NetWorthHistory
import app.ghghorg.atsassets.core.SellAllocation
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.time.LocalDate

// 51 step 12 (CR13; view 2; wireframe 02 markers 7 to 9; AC-75, AC-81; CR2): net worth over time and the month-end list
// as the screen draws them, on Example A (spec 4.8) with AC-75's closes, today 2026-03-03.
class NetWorthHistoryViewTest {
    private fun dollars(value: Long): Fraction = Fraction.of(BigInteger.valueOf(value), BigInteger.ONE)

    private fun day(text: String): LocalDate = LocalDate.parse(text)

    private val today = day("2026-03-03")

    private val transactions =
        listOf(
            Transaction("b1", "p1", "AAPL", TransactionType.BUY, day("2026-01-02"), 2L, BigDecimal("10"), 100_000L),
            Transaction("b2", "p1", "AAPL", TransactionType.BUY, day("2026-02-01"), 3L, BigDecimal("10"), 150_000L),
            Transaction(
                "s1",
                "p1",
                "AAPL",
                TransactionType.SELL,
                day("2026-03-01"),
                4L,
                BigDecimal("12"),
                210_000L,
                allocations = listOf(SellAllocation("b1", dollars(10)), SellAllocation("b2", dollars(2))),
            ),
        )
    private val entries =
        listOf(
            CashEntry("o1", day("2026-01-01"), 1_000_000L, CashType.OPENING_BALANCE, "", 1L),
            CashEntry("c1", day("2026-01-02"), -100_000L, CashType.TRADE, "", 2L),
            CashEntry("c2", day("2026-02-01"), -150_000L, CashType.TRADE, "", 3L),
            CashEntry("c3", day("2026-03-01"), 210_000L, CashType.TRADE, "", 4L),
        )

    private fun close(
        date: String,
        value: String,
    ): DailyClose = DailyClose("AAPL", day(date), BigDecimal(value))

    private val closes = listOf(close("2026-01-02", "105"), close("2026-01-30", "140"), close("2026-02-01", "148"), close("2026-02-27", "160"), close("2026-03-01", "170"))

    // The kept field: every day with today's at 0 (the card's figure is put in by the builder).
    private fun past(withCloses: List<DailyClose> = closes) = NetWorthHistory.points(entries, transactions, withCloses, today, Fraction.ZERO)

    private fun model(
        withCloses: List<DailyClose> = closes,
        view: ChartView? = null,
        tapped: LocalDate? = null,
        updating: Boolean = false,
        failed: Boolean = false,
        noKey: Boolean = false,
    ): NetWorthHistoryModel = NetWorthHistoryView.of(past(withCloses), dollars(10_880), today, view, tapped, updating, failed, noKey)!!

    // Before the opening balance there is no chart.
    @Test
    fun withNoPoint_thereIsNoChart() {
        assertNull(NetWorthHistoryView.of(emptyList(), Fraction.ZERO, today, null, null, false, false, false))
    }

    // It opens on the last 3 months, here the whole history: one point per day, the first at the left edge, today at the
    // right, today's value the card's ($10,880.00).
    @Test
    fun itOpensOnTheWholeShortHistory_todayAtTheRightEdge_withTheCardsFigure() {
        val chart = model()
        assertEquals(62, chart.points.size)
        assertEquals(0f, chart.points.first().x, 0f)
        assertEquals(1f, chart.points.last().x, 0f)
        assertEquals(listOf("2026-01-01", "2026-01-31", "2026-03-03"), chart.dates.map { it.text })
        assertEquals(listOf(0f, 0.5f, 1f), chart.dates.map { it.at })
        assertEquals("2026-03-03", chart.spoken.to)
        assertEquals("10,880.00", chart.spoken.last)
    }

    // The amounts run up the left side in steps of 1, 2 or 5 times a power of ten: $10,000.00 to $10,960.00 in steps of
    // $500.00; each point's height is its value between the lowest and highest label.
    @Test
    fun theAmounts_areRoundSteps_andEachPointSitsBetweenThem() {
        val chart = model()
        assertEquals(listOf("$10,000.00", "$10,500.00", "$11,000.00"), chart.amounts.map { it.text })
        assertEquals(listOf(0f, 0.5f, 1f), chart.amounts.map { it.at })
        // Jan 1, $10,000.00, at the bottom; Mar 1, $10,960.00, at 0.96 of the height.
        assertEquals(0f, chart.points.first().y, 0.0001f)
        assertEquals(0.96f, chart.points[59].y, 0.0001f)
    }

    // TalkBack: the range in view in one sentence (AC-81).
    @Test
    fun theSpokenSentence_isTheRangeInView() {
        assertEquals(ChartSpoken("2026-01-01", "2026-03-03", "10,000.00", "10,880.00", "10,960.00", "10,000.00", someAtCost = false), model().spoken)
    }

    // Days valued at cost are marked, and the line under the chart says so while any is in view (C38).
    @Test
    fun daysValuedAtCost_areMarked() {
        val chart = model(withCloses = emptyList())
        assertTrue(chart.someAtCost)
        assertTrue(chart.spoken.someAtCost)
        assertEquals(false, chart.points.first().atCost)
        assertEquals(true, chart.points[1].atCost)
        // Today's point is the card's, never at cost.
        assertEquals(false, chart.points.last().atCost)
        assertEquals(false, model().someAtCost)
    }

    // A tapped day: its date with "ET" (the screen adds it), its value and whether it is valued at cost, and where it is.
    @Test
    fun aTappedDay_showsItsDateAndValue() {
        val tapped = model(tapped = day("2026-03-01")).tapped!!
        assertEquals(TappedDayModel("2026-03-01", "$10,960.00", "10,960.00", atCost = false, x = 59f / 61f, y = 0.96f), tapped.copy(y = 0.96f))
        assertEquals(0.96f, tapped.y, 0.0001f)
        assertTrue(model(withCloses = emptyList(), tapped = day("2026-01-02")).tapped!!.atCost)
        // A day out of view, or none tapped: no mark.
        val march = ChartView(day("2026-02-02").toEpochDay().toDouble(), 29.0)
        assertNull(model(view = march, tapped = day("2026-01-02")).tapped)
        assertNull(model().tapped)
    }

    // A range moved by the gestures: only its days are drawn, and the labels and sentence follow it.
    @Test
    fun aMovedRange_drawsItsOwnDays() {
        val february = ChartView(day("2026-02-01").toEpochDay().toDouble(), 27.0)
        val chart = model(view = february)
        assertEquals(28, chart.points.size)
        assertEquals(listOf("2026-02-01", "2026-02-14", "2026-02-28"), chart.dates.map { it.text })
        assertEquals(ChartSpoken("2026-02-01", "2026-02-28", "10,460.00", "10,700.00", "10,700.00", "10,460.00", someAtCost = false), chart.spoken)
    }

    // The quiet lines: updating while closes are fetched, failed, and no history key (C37).
    @Test
    fun theStateLines_comeFromTheFetch() {
        val chart = model(updating = true, failed = true, noKey = true)
        assertTrue(chart.updating)
        assertTrue(chart.failed)
        assertTrue(chart.noKey)
    }

    // Month-end, newest first (AC-75): the current month today's value, each change signed and not colored, the first
    // month none.
    @Test
    fun theMonthEnds_newestFirst() {
        assertEquals(
            listOf(
                MonthEndRowModel("2026-03", "$10,880.00", "10,880.00", "+$180.00", SpokenFigure("180.00", FigureSign.PLUS), atCost = false),
                MonthEndRowModel("2026-02", "$10,700.00", "10,700.00", "+$300.00", SpokenFigure("300.00", FigureSign.PLUS), atCost = false),
                MonthEndRowModel("2026-01", "$10,400.00", "10,400.00", null, null, atCost = false),
            ),
            model().monthEnds,
        )
        val atCost = model(withCloses = emptyList()).monthEnds
        assertEquals(true, atCost[2].atCost)
        assertEquals("$0.00", atCost[1].change)
    }

    // A flat range still has labels: one step around the value, never below $0.00.
    @Test
    fun aFlatRange_hasLabelsAroundIt() {
        val flat = NetWorthHistoryView.of(past().take(1), dollars(10_000), day("2026-01-01"), null, null, false, false, false)!!
        assertEquals(listOf("$9,999.00", "$10,000.00", "$10,001.00"), flat.amounts.map { it.text })
        assertEquals(0.5f, flat.points.single().y, 0.0001f)
        assertEquals(0.5f, flat.points.single().x, 0f)
        val zero = NetWorthHistoryView.of(past().take(1), Fraction.ZERO, day("2026-01-01"), null, null, false, false, false)!!
        assertEquals("$0.00", zero.amounts.first().text)
    }
}
