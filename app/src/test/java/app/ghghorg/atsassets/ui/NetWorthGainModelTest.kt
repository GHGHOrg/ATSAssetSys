package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.Fraction
import app.ghghorg.atsassets.core.Holding
import app.ghghorg.atsassets.core.Price
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Instant

// 51 step 6 (CR13, AC-79; 4.8): the net worth card's unrealized gain/loss line on Overall and Net Worth (Total), as a
// portfolio's figure is shown (CR6): signed and colored by its sign, with its percentage over the cost of the holdings
// that have one, and "(all holdings at cost)" while no holding with shares has a price.
class NetWorthGainModelTest {
    private fun dollars(value: Long): Fraction = Fraction.of(BigInteger.valueOf(value), BigInteger.ONE)

    private fun price(text: String): Price = Price(BigDecimal(text), Instant.ofEpochSecond(1_793_304_000L), false)

    private val aapl = Holding("p1", "AAPL", dollars(8), dollars(1_200))

    // Example A at $160: +$80.00 (+6.67%), green.
    @Test
    fun exampleA_at160_isPlus80_andPlus6point67Percent() {
        assertEquals(
            NetWorthGainModel(
                gain =
                GainModel.Figure(
                    "+$80.00",
                    SpokenFigure("80.00", FigureSign.PLUS),
                    PercentFigure("+6.67%", SpokenFigure("6.67", FigureSign.PLUS)),
                ),
                allAtCost = false,
            ),
            NetWorthGain.of(listOf(aapl), mapOf("AAPL" to price("160"))),
        )
    }

    // At $140: −$80.00 (−6.67%), red.
    @Test
    fun exampleA_at140_isMinus80_andMinus6point67Percent() {
        val gain = NetWorthGain.of(listOf(aapl), mapOf("AAPL" to price("140"))).gain
        assertEquals("−$80.00", gain.text)
        assertEquals(FigureSign.MINUS, gain.spoken.sign)
        assertEquals("−6.67%", gain.percent!!.text)
    }

    // A second holding with "no price" and a cost of $800.00, in another portfolio, leaves it at +$80.00 (+6.67%);
    // as a portfolio with one such holding, the line has no at-cost words (only all holdings at cost has them).
    @Test
    fun aNoPriceHolding_isLeftOutOfBoth() {
        val xyz = Holding("p2", "XYZ", dollars(5), dollars(800))
        val model = NetWorthGain.of(listOf(aapl, xyz), mapOf("AAPL" to price("160")))
        assertEquals("+$80.00", model.gain.text)
        assertEquals("+6.67%", model.gain.percent!!.text)
        assertEquals(false, model.allAtCost)
    }

    // No holding with shares has a price: $0.00, no percentage, no color, "(all holdings at cost)".
    @Test
    fun noPriceAtAll_isZero_withNoPercentage_andAllAtCost() {
        val model = NetWorthGain.of(listOf(aapl), emptyMap())
        assertEquals(GainModel.Figure("$0.00", SpokenFigure("0.00", FigureSign.NONE), null), model.gain)
        assertEquals(true, model.allAtCost)
    }

    // No holding with shares (none, or only sold out): $0.00 with no percentage and no color, and no at-cost words.
    @Test
    fun noHoldingWithShares_isZero_withNoPercentage() {
        val soldOut = Holding("p1", "MSFT", Fraction.ZERO, Fraction.ZERO)
        for (holdings in listOf(emptyList(), listOf(soldOut))) {
            val model = NetWorthGain.of(holdings, mapOf("MSFT" to price("400")))
            assertEquals(GainModel.Figure("$0.00", SpokenFigure("0.00", FigureSign.NONE), null), model.gain)
            assertEquals(false, model.allAtCost)
        }
    }
}
