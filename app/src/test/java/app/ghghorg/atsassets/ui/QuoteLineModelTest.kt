package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.Price
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/** CR10 (48 step 4): the quote line's model (spec 6, Number format and color; 7, Quote on entry; AC-74), worked by hand. */
class QuoteLineModelTest {
    private val today = LocalDate.of(2026, 12, 6)

    // 14:32 in New York on 2026-12-06 (EST, UTC−5).
    private val todayAt1432 = Instant.parse("2026-12-06T19:32:00Z")

    private fun quote(
        price: String,
        previousClose: String? = null,
        high: String? = null,
        low: String? = null,
        time: Instant = todayAt1432,
        stale: Boolean = false,
    ): EntryQuote = EntryQuote(
        "AAPL",
        Price(BigDecimal(price), time, stale, previousClose?.let(::BigDecimal), high?.let(::BigDecimal), low?.let(::BigDecimal)),
    )

    private fun of(quote: EntryQuote): QuoteLineModel = QuoteLine.of(quote, "AAPL", today)!!

    @Test
    fun ac74_aRise_showsThePriceTheChangeThePercentTheHighTheLowAndTheTime() {
        assertEquals(
            QuoteLineModel(
                price = "$160.00",
                spokenPrice = "160.00",
                change = "+$2.00",
                spokenChange = SpokenFigure("2.00", FigureSign.PLUS),
                percent = PercentFigure("+1.27%", SpokenFigure("1.27", FigureSign.PLUS)),
                high = "$161.20",
                spokenHigh = "161.20",
                low = "$157.90",
                spokenLow = "157.90",
                asOf = "14:32",
                stale = false,
                fetching = false,
                failed = false,
            ),
            of(quote("160", "158", "161.20", "157.90")),
        )
    }

    @Test
    fun ac74_aFall_isMinus_andAnUnchangedPrice_hasNoSign() {
        val fall = of(quote("156", "158"))
        assertEquals("−$2.00", fall.change)
        assertEquals(SpokenFigure("2.00", FigureSign.MINUS), fall.spokenChange)
        assertEquals("−1.27%", fall.percent!!.text)
        val flat = of(quote("158", "158"))
        assertEquals("$0.00", flat.change)
        assertEquals(FigureSign.NONE, flat.spokenChange!!.sign)
        assertEquals("0.00%", flat.percent!!.text)
    }

    // A price under $1 shows 4 decimals (section 6), and so does its change (my reading, step 4): AABB of 2026-10-28,
    // 0.0089 against 0.0094, is −$0.0005, and −0.0005 ÷ 0.0094 = −5.3191…%.
    @Test
    fun aPriceUnderOneDollar_showsFourDecimals_withItsChangeHighAndLow() {
        val model = of(quote("0.0089", "0.0094", "0.0095", "0.0083"))
        assertEquals("$0.0089", model.price)
        assertEquals("−$0.0005", model.change)
        assertEquals(SpokenFigure("0.0005", FigureSign.MINUS), model.spokenChange)
        assertEquals("−5.32%", model.percent!!.text)
        assertEquals("$0.0095", model.high)
        assertEquals("$0.0083", model.low)
    }

    // Rounded once, half away from zero (4.10): 0.125 up to 0.13 either way, 0.124 down to 0.12.
    @Test
    fun theChange_roundsHalfAwayFromZero_upAndDown() {
        val up = of(quote("100.125", "100"))
        assertEquals("$100.13", up.price)
        assertEquals("+$0.13", up.change)
        assertEquals("+0.13%", up.percent!!.text)
        val downwards = of(quote("99.875", "100"))
        assertEquals("$99.88", downwards.price)
        assertEquals("−$0.13", downwards.change)
        assertEquals("−0.13%", downwards.percent!!.text)
        val down = of(quote("100.124", "100"))
        assertEquals("+$0.12", down.change)
        assertEquals("+0.12%", down.percent!!.text)
    }

    @Test
    fun thousands_haveACommaBetweenThem() {
        val model = of(quote("1234.5", "1200", "1250", "1199.99"))
        assertEquals("$1,234.50", model.price)
        assertEquals("1,234.50", model.spokenPrice)
        assertEquals("+$34.50", model.change)
        assertEquals("$1,250.00", model.high)
    }

    @Test
    fun withoutAPreviousCloseHighOrLow_thoseAreLeftOut() {
        val model = of(quote("160"))
        assertEquals("$160.00", model.price)
        assertEquals(null, model.change)
        assertEquals(null, model.spokenChange)
        assertEquals(null, model.percent)
        assertEquals(null, model.high)
        assertEquals(null, model.low)
        val onlyHigh = of(quote("160", "158", high = "161.20"))
        assertEquals("$161.20", onlyHigh.high)
        assertEquals(null, onlyHigh.low)
    }

    // AC-74: a quote dated an earlier day in New York shows that date (Friday's close seen on Sunday).
    @Test
    fun aQuoteOfAnEarlierDay_showsItsDate() {
        val friday = Instant.parse("2026-12-04T21:00:00Z")
        assertEquals("2026-12-04 16:00", of(quote("160", time = friday)).asOf)
        // 23:30 in Tokyo on 2026-12-06 is 09:30 in New York the same day: today, so the time only.
        assertEquals("09:30", of(quote("160", time = Instant.parse("2026-12-06T14:30:00Z"))).asOf)
    }

    @Test
    fun staleFetchingAndFailed_areCarried() {
        val stale = QuoteLine.of(quote("160", "158", stale = true).copy(failed = true), "AAPL", today)!!
        assertEquals(true, stale.stale)
        assertEquals(true, stale.failed)
        assertEquals("$160.00", stale.price)
        val fetching = QuoteLine.of(quote("160").copy(fetching = true), "AAPL", today)!!
        assertEquals(true, fetching.fetching)
    }

    @Test
    fun aTickerNeverPriced_hasNoPrice_andNothingElse() {
        val model = QuoteLine.of(EntryQuote("MSFT", null, failed = true), "MSFT", today)!!
        assertEquals(null, model.price)
        assertEquals(null, model.change)
        assertEquals(null, model.high)
        assertEquals(null, model.asOf)
        assertEquals(false, model.stale)
        assertEquals(true, model.failed)
    }

    @Test
    fun noLine_withNoTicker_noQuote_orAQuoteOfAnotherTicker() {
        assertEquals(null, QuoteLine.of(quote("160"), null, today))
        assertEquals(null, QuoteLine.of(null, "AAPL", today))
        assertEquals(null, QuoteLine.of(quote("160"), "MSFT", today))
    }
}
