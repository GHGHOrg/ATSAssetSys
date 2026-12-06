package app.ghghorg.atsassets.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import app.ghghorg.atsassets.R
import app.ghghorg.atsassets.ui.theme.AtsTheme
import app.ghghorg.atsassets.ui.theme.gainLossColor
import app.ghghorg.atsassets.ui.theme.tokenDp
import app.ghghorg.atsassets.ui.theme.typeStyle

/*
 * CR10 (48 step 5): the quote line on the buy and sell screens and their reviews (spec 6, Buy and sell entry; wireframes
 * 10a markers 19 to 21, 10c marker 13), drawn from its model (CR2). Only styles the design system has (C32): the price in
 * body text, the change in the gain and loss colors, the high, low and time as a secondary line; the "updating" and
 * refresh-failed lines are the price refresh's own (section 6, error and loading states).
 */

/**
 * "Market $160.00 +$2.00 (+1.27%)" over "High $161.20, low $157.90, as of 14:32 ET", or "Market: no price"; nothing with
 * no [model]. Both lines wrap rather than cut off (Accessibility (1)). TalkBack reads the figures as one sentence, the
 * node's content description in place of its texts (my reading, checked on the phone in step 7); the updating and failed
 * lines are read on their own as they appear.
 */
@Composable
internal fun QuoteLineView(
    model: QuoteLineModel?,
    modifier: Modifier = Modifier,
) {
    if (model == null) return
    val colors = AtsTheme.colors
    val spoken = quoteSpoken(model)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(tokenDp("cardGap"))) {
        if (model.price != null || !model.fetching) {
            // One sentence for TalkBack, read in place of the texts; the texts stay in the tree, so the screen tests can read
            // their layouts (AC-61 (e); 48 step 6).
            Column(modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }) {
                QuoteFigures(model)
                quoteDetails(model)?.let { Text(text = it, style = typeStyle("small"), color = colors.textSecondary) }
            }
        }
        PriceRefreshLines(refreshing = model.fetching, failed = model.failed)
    }
}

// The first line: the label and price in the text color, the change and its percentage in the gain or loss color.
@Composable
private fun QuoteFigures(model: QuoteLineModel) {
    val colors = AtsTheme.colors
    val price = model.price
    if (price == null) {
        Text(text = stringResource(R.string.quote_no_price), style = typeStyle("body"), color = colors.text)
        return
    }
    val label = stringResource(R.string.quote_label)
    val change = model.change?.let { text -> model.percent?.let { stringResource(R.string.gain_figures, text, it.text) } ?: text }
    val changeColor = gainLossColor(model.spokenChange?.let { signum(it.sign) } ?: 0)
    val stale = if (model.stale) stringResource(R.string.quote_stale) else ""
    val text =
        buildAnnotatedString {
            append("$label $price")
            if (change != null) {
                append(" ")
                withStyle(SpanStyle(color = changeColor)) { append(change) }
            }
            append(stale)
        }
    Text(text = text, style = typeStyle("body"), color = colors.text)
}

// "High $161.20, low $157.90, as of 14:32 ET", with whichever of the high and low the source gave; null with no price.
@Composable
private fun quoteDetails(model: QuoteLineModel): String? {
    val asOf = model.asOf ?: return null
    val high = model.high
    val low = model.low
    return when {
        high != null && low != null -> stringResource(R.string.quote_details_high_low, high, low, asOf)
        high != null -> stringResource(R.string.quote_details_high, high, asOf)
        low != null -> stringResource(R.string.quote_details_low, low, asOf)
        else -> stringResource(R.string.quote_details_time, asOf)
    }
}

/** The line as TalkBack reads it, for example "Market price 160.00 dollars, plus 2.00 dollars, plus 1.27 percent, ...". */
@Composable
internal fun quoteSpoken(model: QuoteLineModel): String {
    val price = model.spokenPrice ?: return stringResource(R.string.quote_no_price_spoken)
    val change =
        model.spokenChange?.let { figure ->
            val dollars = spoken(figure)
            model.percent?.let { stringResource(R.string.gain_spoken, dollars, spoken(it.spoken)) }
                ?: stringResource(R.string.gain_spoken_no_percent, dollars)
        }
    val parts =
        listOfNotNull(
            stringResource(R.string.quote_price_spoken, price),
            change,
            model.spokenHigh?.let { stringResource(R.string.quote_high_spoken, it) },
            model.spokenLow?.let { stringResource(R.string.quote_low_spoken, it) },
            model.asOf?.let { stringResource(R.string.quote_as_of_spoken, it) },
            if (model.stale) stringResource(R.string.price_stale) else null,
        )
    return parts.joinToString(", ")
}

private fun signum(sign: FigureSign): Int = when (sign) {
    FigureSign.PLUS -> 1
    FigureSign.MINUS -> -1
    FigureSign.NONE -> 0
}
