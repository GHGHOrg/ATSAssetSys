package app.ghghorg.atsassets.core

import org.junit.Assert.assertEquals
import org.junit.Test

// CR14 (52 step 3; spec view 3; AC-83): the sort rules. A figure's order starts largest first, the ticker's A to Z;
// choosing the order in force reverses it; exact figures (4.10), ties by ticker A to Z, a row without the figure last
// in either direction, in ticker order.
class HoldingsSortTest {
    private fun dollars(text: String): Fraction = Fraction.of(java.math.BigDecimal(text))

    // AC-83: Example A at $160 (previous close $158), MSFT 2 shares bought for $700.00 at $400.00 (previous close
    // $410.00), ZETA 5 shares bought for $500.00 with no price.
    private val aapl = HoldingSortFigures("AAPL", dollars("1280"), DayChange(dollars("16"), dollars("1264")), UnrealizedGain(dollars("80"), dollars("1200")))
    private val msft = HoldingSortFigures("MSFT", dollars("800"), DayChange(dollars("-20"), dollars("820")), UnrealizedGain(dollars("100"), dollars("700")))
    private val zeta = HoldingSortFigures("ZETA", marketValue = null, day = null, gain = null)

    // Given in an order no rule gives, so each test shows the rule's own order.
    private val rows = listOf(msft, zeta, aapl)

    private fun order(
        key: HoldingsSortKey,
        reversed: Boolean = false,
    ): List<String> = HoldingsSort.sorted(rows, HoldingsOrder(key, reversed)) { it }.map { it.ticker }

    @Test
    fun ac83_tickerOrder_andItsReverse() {
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), order(HoldingsSortKey.TICKER))
        assertEquals(listOf("ZETA", "MSFT", "AAPL"), order(HoldingsSortKey.TICKER, reversed = true))
    }

    @Test
    fun ac83_oneDayByValue_andItsReverse_withZetaLastBothWays() {
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), order(HoldingsSortKey.DAY_VALUE))
        assertEquals(listOf("MSFT", "AAPL", "ZETA"), order(HoldingsSortKey.DAY_VALUE, reversed = true))
    }

    @Test
    fun ac83_oneDayByPercent() {
        // +1.27% (16 ÷ 1,264) and −2.44% (−20 ÷ 820).
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), order(HoldingsSortKey.DAY_PERCENT))
        assertEquals(listOf("MSFT", "AAPL", "ZETA"), order(HoldingsSortKey.DAY_PERCENT, reversed = true))
    }

    @Test
    fun ac83_marketValue_andItsReverse() {
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), order(HoldingsSortKey.MARKET_VALUE))
        assertEquals(listOf("MSFT", "AAPL", "ZETA"), order(HoldingsSortKey.MARKET_VALUE, reversed = true))
    }

    @Test
    fun ac83_gainByPercent_andByValue() {
        // +14.29% (100 ÷ 700) over +6.67% (80 ÷ 1,200); +$100.00 over +$80.00.
        assertEquals(listOf("MSFT", "AAPL", "ZETA"), order(HoldingsSortKey.GAIN_PERCENT))
        assertEquals(listOf("MSFT", "AAPL", "ZETA"), order(HoldingsSortKey.GAIN_VALUE))
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), order(HoldingsSortKey.GAIN_PERCENT, reversed = true))
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), order(HoldingsSortKey.GAIN_VALUE, reversed = true))
    }

    // Equal figures follow ticker order, A to Z, in either direction; so do rows without the figure.
    @Test
    fun ties_andRowsWithoutTheFigure_followTickerOrder_inEitherDirection() {
        val same = dollars("500")
        val b = HoldingSortFigures("BBB", same, null, null)
        val a = HoldingSortFigures("AAA", same, null, null)
        val c = HoldingSortFigures("CCC", dollars("900"), null, null)
        val y = HoldingSortFigures("YYY", null, null, null)
        val x = HoldingSortFigures("XXX", null, null, null)
        val given = listOf(y, b, c, x, a)
        val largest = HoldingsSort.sorted(given, HoldingsOrder(HoldingsSortKey.MARKET_VALUE, reversed = false)) { it }
        assertEquals(listOf("CCC", "AAA", "BBB", "XXX", "YYY"), largest.map { it.ticker })
        val smallest = HoldingsSort.sorted(given, HoldingsOrder(HoldingsSortKey.MARKET_VALUE, reversed = true)) { it }
        assertEquals(listOf("AAA", "BBB", "CCC", "XXX", "YYY"), smallest.map { it.ticker })
    }

    // A cost of $0.00 has no percentage (4.8), so that row is last by gain/loss percent though it has a gain in dollars.
    @Test
    fun aGainOverACostOfZero_hasNoPercentage_andIsLastByPercent_notByValue() {
        val free = HoldingSortFigures("FREE", dollars("50"), null, UnrealizedGain(dollars("50"), Fraction.ZERO))
        val paid = HoldingSortFigures("PAID", dollars("110"), null, UnrealizedGain(dollars("10"), dollars("100")))
        assertEquals(listOf("PAID", "FREE"), HoldingsSort.sorted(listOf(free, paid), HoldingsOrder(HoldingsSortKey.GAIN_PERCENT, false)) { it }.map { it.ticker })
        assertEquals(listOf("FREE", "PAID"), HoldingsSort.sorted(listOf(free, paid), HoldingsOrder(HoldingsSortKey.GAIN_VALUE, false)) { it }.map { it.ticker })
    }

    // Exact figures (4.10; CLAUDE.md, exact fractions): 1/3 and 3,333/10,000 both show as 33.33%, but 1/3 is larger, so
    // it comes first though its ticker is later; and 6,667/10,000 before 2/3 (66.67% rounded up), shown the same.
    @Test
    fun percentagesEqualAsShown_sortByTheirExactFigures() {
        val third = HoldingSortFigures("ZZZ", null, null, UnrealizedGain(Fraction.ONE, dollars("3")))
        val almost = HoldingSortFigures("AAA", null, null, UnrealizedGain(dollars("3333"), dollars("10000")))
        val twoThirds = HoldingSortFigures("YYY", null, null, UnrealizedGain(dollars("2"), dollars("3")))
        val over = HoldingSortFigures("BBB", null, null, UnrealizedGain(dollars("6667"), dollars("10000")))
        assertEquals("33.33", third.gain!!.percent!!.times(dollars("100")).rounded(2).toPlainString())
        assertEquals("33.33", almost.gain!!.percent!!.times(dollars("100")).rounded(2).toPlainString())
        val sorted = HoldingsSort.sorted(listOf(almost, over, third, twoThirds), HoldingsOrder(HoldingsSortKey.GAIN_PERCENT, false)) { it }
        assertEquals(listOf("BBB", "YYY", "ZZZ", "AAA"), sorted.map { it.ticker })
    }

    // Choosing: a new order starts in its first direction; the order in force chosen again reverses, and again returns.
    @Test
    fun choosingTheOrderInForce_reversesIt_andAnotherStartsInItsFirstDirection() {
        val start = HoldingsOrder.DEFAULT
        assertEquals(HoldingsOrder(HoldingsSortKey.TICKER, reversed = true), start.after(HoldingsSortKey.TICKER))
        assertEquals(start, start.after(HoldingsSortKey.TICKER).after(HoldingsSortKey.TICKER))
        val market = start.after(HoldingsSortKey.MARKET_VALUE)
        assertEquals(HoldingsOrder(HoldingsSortKey.MARKET_VALUE, reversed = false), market)
        assertEquals(HoldingsOrder(HoldingsSortKey.MARKET_VALUE, reversed = true), market.after(HoldingsSortKey.MARKET_VALUE))
        // From a reversed order, another choice starts in its own first direction.
        assertEquals(
            HoldingsOrder(HoldingsSortKey.GAIN_PERCENT, reversed = false),
            market.after(HoldingsSortKey.MARKET_VALUE).after(HoldingsSortKey.GAIN_PERCENT),
        )
    }

    // A list of one or none is itself.
    @Test
    fun oneRowOrNone() {
        assertEquals(emptyList<HoldingSortFigures>(), HoldingsSort.sorted(emptyList<HoldingSortFigures>(), HoldingsOrder.DEFAULT) { it })
        assertEquals(listOf(zeta), HoldingsSort.sorted(listOf(zeta), HoldingsOrder(HoldingsSortKey.DAY_VALUE, true)) { it })
    }
}
