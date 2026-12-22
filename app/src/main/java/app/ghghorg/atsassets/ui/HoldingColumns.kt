package app.ghghorg.atsassets.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The holdings list's three parts (CR14, 52 step 5; spec view 3; wireframe 03 marker 5): [ticker] at the left of the
 * first column, [day] at the right edge of the second and [value] at the right edge of the third, the columns 1 : 1 : 1.3
 * of the width with [gap] between them, as the wireframe draws them. The headings use the same layout, so each heading
 * stands over its column. When a part is wider than its column at the font in use, the row gives way as a C26 row does
 * (StartEndRow): [day] and [value] go under [ticker], each on its own line at the right edge, [lineGap] apart, so no
 * figure is cut or squeezed. Each part is measured with the whole width and wraps only when that is too narrow.
 */
@Composable
internal fun HoldingColumns(
    modifier: Modifier = Modifier,
    gap: Dp = 12.dp,
    lineGap: Dp = 2.dp,
    ticker: @Composable () -> Unit,
    day: @Composable () -> Unit,
    value: @Composable () -> Unit,
) {
    Layout(contents = listOf(ticker, day, value), modifier = modifier) { (tickers, days, values), constraints ->
        val parts = constraints.copy(minWidth = 0, minHeight = 0)
        val first = tickers.map { it.measure(parts) }
        val second = days.map { it.measure(parts) }
        val third = values.map { it.measure(parts) }
        val widths = listOf(first, second, third).map { part -> part.maxOfOrNull { it.width } ?: 0 }
        val heights = listOf(first, second, third).map { part -> part.sumOf { it.height } }
        val gapPx = gap.roundToPx()
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else widths.sum() + 2 * gapPx
        // The columns' shares of the width left after the two gaps: 1, 1 and 1.3 of 3.3.
        val room = (width - 2 * gapPx).coerceAtLeast(0)
        val firstColumn = room * 10 / 33
        val secondColumn = room * 10 / 33
        val thirdColumn = room - firstColumn - secondColumn
        val columns = widths[0] <= firstColumn && widths[1] <= secondColumn && widths[2] <= thirdColumn
        val lineGapPx = lineGap.roundToPx()
        val dayTop = if (columns || heights[1] == 0) 0 else heights[0] + lineGapPx
        val valueTop =
            when {
                columns -> 0
                heights[2] == 0 -> dayTop + heights[1]
                heights[1] == 0 -> heights[0] + lineGapPx
                else -> dayTop + heights[1] + lineGapPx
            }
        val height = maxOf(heights[0], dayTop + heights[1], valueTop + heights[2]).coerceIn(constraints.minHeight, constraints.maxHeight)
        val dayEnd = if (columns) firstColumn + gapPx + secondColumn else width
        layout(width, height) {
            var y = 0
            first.forEach {
                it.place(0, y)
                y += it.height
            }
            y = dayTop
            second.forEach {
                it.place(dayEnd - it.width, y)
                y += it.height
            }
            y = valueTop
            third.forEach {
                it.place(width - it.width, y)
                y += it.height
            }
        }
    }
}
