package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.Fraction
import app.ghghorg.atsassets.core.MarketDate
import app.ghghorg.atsassets.core.Money
import java.math.BigDecimal
import java.math.BigInteger
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * CR10 (48 step 4): the quote line on the buy and sell screens and their reviews, as the screens draw it (spec 6, Buy and
 * sell entry and Number format and color; 7, Quote on entry; AC-74; CR2). Plain Kotlin: the screen picks the approved
 * strings (D9) and puts these values in.
 */

/**
 * The quote of the flow's ticker: [price] "$160.00", or null for "no price"; [change] "+$2.00" against the previous close,
 * whose [spokenChange] sign also gives the color (green, red or none), and [percent] "+1.27%", both null with no previous
 * close; [high] and [low], each null when the source gave none; [asOf] "14:32" today in New York, or "2026-12-04 16:00"
 * on an earlier day (the screen adds "ET"); [stale]; [fetching] while a fetch runs; [failed] for the quiet line.
 */
data class QuoteLineModel(
    val price: String?,
    val spokenPrice: String?,
    val change: String?,
    val spokenChange: SpokenFigure?,
    val percent: PercentFigure?,
    val high: String?,
    val spokenHigh: String?,
    val low: String?,
    val spokenLow: String?,
    val asOf: String?,
    val stale: Boolean,
    val fetching: Boolean,
    val failed: Boolean,
)

object QuoteLine {
    private const val MINUS = "−"
    private val ONE_DOLLAR = Fraction.of(BigInteger.ONE, BigInteger.ONE)
    private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    /**
     * The line for [ticker], the flow's ticker, from [quote]; null with no ticker, no quote, or a quote of another ticker
     * (the screen shows no line). [today] is today in New York. Each figure is exact and rounded once (4.10). The change
     * takes the price's decimals: 4 when the price is under $1, else 2 (my reading of section 6, 48 step 4).
     */
    fun of(
        quote: EntryQuote?,
        ticker: String?,
        today: LocalDate,
    ): QuoteLineModel? {
        if (ticker == null || quote == null || quote.ticker != ticker) return null
        val price = quote.price ?: return QuoteLineModel(null, null, null, null, null, null, null, null, null, null, false, quote.fetching, quote.failed)
        val perShare = Fraction.of(price.perShare)
        val decimals = if (perShare.abs() < ONE_DOLLAR) 4 else 2
        val change = price.previousClose?.let { perShare - Fraction.of(it) }?.rounded(decimals)
        val high = price.high?.let { Money.formatPerShare(Fraction.of(it)) }
        val low = price.low?.let { Money.formatPerShare(Fraction.of(it)) }
        val shown = Money.formatPerShare(perShare)
        val zoned = price.time.atZone(MarketDate.ZONE)
        return QuoteLineModel(
            price = shown,
            spokenPrice = digits(shown),
            change = change?.let { signed(it) },
            spokenChange = change?.let { SpokenFigure(magnitude(it), signOf(it)) },
            percent = price.previousClose?.let { close -> Percent.of((perShare - Fraction.of(close)) / Fraction.of(close)) },
            high = high,
            spokenHigh = high?.let { digits(it) },
            low = low,
            spokenLow = low?.let { digits(it) },
            asOf = zoned.format(if (zoned.toLocalDate() == today) TIME else DATE_TIME),
            stale = price.stale,
            fetching = quote.fetching,
            failed = quote.failed,
        )
    }

    // "+$2.00", "−$0.0005" or "$0.00": a change that rounds to zero has no sign (section 6).
    private fun signed(value: BigDecimal): String = when (value.signum()) {
        1 -> "+$" + magnitude(value)
        -1 -> "$MINUS$" + magnitude(value)
        else -> "$" + magnitude(value)
    }

    // The magnitude with a comma between thousands and its own decimals.
    private fun magnitude(value: BigDecimal): String {
        val plain = value.abs().toPlainString()
        val whole = plain.substringBefore('.').reversed().chunked(3).joinToString(",").reversed()
        return if ('.' in plain) whole + "." + plain.substringAfter('.') else whole
    }

    private fun signOf(value: BigDecimal): FigureSign = when (value.signum()) {
        1 -> FigureSign.PLUS
        -1 -> FigureSign.MINUS
        else -> FigureSign.NONE
    }

    private fun digits(dollars: String): String = dollars.substringAfter('$')
}
