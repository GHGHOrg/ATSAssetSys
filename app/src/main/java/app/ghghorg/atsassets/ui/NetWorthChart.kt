package app.ghghorg.atsassets.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.ghghorg.atsassets.R
import app.ghghorg.atsassets.ui.design.AtsCard
import app.ghghorg.atsassets.ui.design.AtsRowDivider
import app.ghghorg.atsassets.ui.design.AtsSectionHeading
import app.ghghorg.atsassets.ui.theme.AtsIcon
import app.ghghorg.atsassets.ui.theme.AtsTheme
import app.ghghorg.atsassets.ui.theme.LucideIcon
import app.ghghorg.atsassets.ui.theme.tokenDp
import app.ghghorg.atsassets.ui.theme.typeStyle
import kotlin.math.abs

/** The chart's gestures, passed together (view 2: by finger only, no buttons). */
class ChartActions(
    // A drag of a share of the plot's width; a finger moving right is above 0.
    val onDrag: (Float) -> Unit = {},
    // A pinch (below 1) or spread (above 1), around a share of the plot's width.
    val onZoom: (Float, Float) -> Unit = { _, _ -> },
    // A tap at a share of the plot's width.
    val onTap: (Float) -> Unit = {},
    // CR14 (52 step 6): a tap on Month-end's heading.
    val onToggleMonthEnd: () -> Unit = {},
)

/**
 * Net worth over time and the month-end list (CR13, 51 step 12; view 2; wireframe 02 markers 7 to 9), drawn from their
 * model (CR2) with Compose's Canvas (decision 3) and the design system's tokens only (C38): the amounts up the left in the
 * one-day style on divider lines, three dates along the bottom, the line in the text color, solid for days at market
 * values and dashed in the secondary text color for days valued at cost; a tapped day's dotted line and dot. Moved by
 * finger only: a sideways drag along the timeline (an up-and-down drag scrolls the screen), two fingers to squeeze or
 * stretch, a tap to mark a day. TalkBack reads the chart as one sentence for the range in view (AC-81). CR14 (52 step 6;
 * AC-82): Month-end's rows show only while [monthEndOpen]; its heading opens and collapses them.
 */
@Composable
internal fun NetWorthHistorySection(
    model: NetWorthHistoryModel,
    actions: ChartActions,
    monthEndOpen: Boolean = false,
) {
    AtsSectionHeading(stringResource(R.string.net_worth_history_heading))
    AtsCard {
        Chart(model, actions)
        model.tapped?.let { TappedDay(it) }
        if (model.someAtCost) Quiet(stringResource(R.string.net_worth_history_dashes))
        if (model.updating) Quiet(stringResource(R.string.net_worth_history_updating))
        if (model.failed && !model.noKey) Quiet(stringResource(R.string.net_worth_history_failed))
        if (model.noKey) Quiet(stringResource(R.string.net_worth_history_no_key))
    }
    MonthEndHeading(monthEndOpen, actions.onToggleMonthEnd)
    if (monthEndOpen) {
        AtsCard(padded = false) {
            model.monthEnds.forEachIndexed { index, row ->
                if (index > 0) AtsRowDivider()
                MonthEndRow(row)
            }
        }
    }
}

/**
 * CR14 (52 step 6; view 2; wireframe 02 marker 8): Month-end's heading, in the section heading's look, with chevron-down
 * while the list is collapsed and chevron-up while it is open; at least 48 tall. TalkBack reads it as a heading and a
 * button that says whether the list is collapsed or expanded.
 */
@Composable
private fun MonthEndHeading(
    open: Boolean,
    onToggle: () -> Unit,
) {
    val colors = AtsTheme.colors
    val spoken = stringResource(if (open) R.string.month_end_expanded_spoken else R.string.month_end_collapsed_spoken)
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = tokenDp("spaceTouch"))
            .clickable(role = Role.Button, onClick = onToggle)
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Button
                heading()
                onClick {
                    onToggle()
                    true
                }
            },
        horizontalArrangement = Arrangement.spacedBy(tokenDp("cardGap")),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = stringResource(R.string.month_end_heading), style = typeStyle("label"), color = colors.textSecondary)
        AtsIcon(if (open) LucideIcon.CHEVRON_UP else LucideIcon.CHEVRON_DOWN, tint = colors.textSecondary, size = tokenDp("fieldMarkSize"))
    }
}

@Composable
private fun Chart(
    model: NetWorthHistoryModel,
    actions: ChartActions,
) {
    val colors = AtsTheme.colors
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelStyle = typeStyle("oneDay").copy(color = colors.textSecondary)
    val amounts = model.amounts.map { measurer.measure(it.text, labelStyle) }
    val dates = model.dates.map { measurer.measure(it.text, labelStyle) }
    val gap = with(density) { tokenDp("spaceGap").toPx() }
    val spoken =
        stringResource(
            R.string.net_worth_history_spoken,
            model.spoken.from,
            model.spoken.to,
            model.spoken.first,
            model.spoken.last,
            model.spoken.highest,
            model.spoken.lowest,
        ).let { if (model.spoken.someAtCost) stringResource(R.string.net_worth_history_spoken_at_cost, it) else it }
    val height = tokenDp("financeDonutSize") * maxOf(1f, density.fontScale)
    val line = with(density) { tokenDp("fieldFocusOutline").toPx() }
    val grid = with(density) { tokenDp("fieldOutline").toPx() }
    val dash = PathEffect.dashPathEffect(floatArrayOf(gap, with(density) { tokenDp("barLineGap").toPx() }))
    val dot = with(density) { tokenDp("radioDot").toPx() } / 2
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // The plot starts right of the widest amount. 51 step 15, phone check 12 (your A): the dates stay level while
        // they fit side by side, and are tilted 45 degrees when they would touch; the plot then also starts far enough
        // right for the first date's tilt. The gestures and taps are shares of the plot's width.
        val amountsLeft = (amounts.maxOfOrNull { it.size.width } ?: 0) + gap
        val tilted =
            !ChartDateLayout.fitsLevel(
                dates.map { it.size.width.toFloat() },
                model.dates.map { it.at },
                constraints.maxWidth - amountsLeft,
                gap,
            )
        val left = if (tilted) maxOf(amountsLeft, ChartDateLayout.tiltedReach(dates.first().size.width.toFloat())) else amountsLeft
        ChartCanvas(model, actions, amounts, dates, left, tilted, gap, height, line, grid, dash, dot, spoken)
    }
}

// The chart itself, its labels measured and its layout chosen by [Chart].
@Composable
private fun ChartCanvas(
    model: NetWorthHistoryModel,
    actions: ChartActions,
    amounts: List<TextLayoutResult>,
    dates: List<TextLayoutResult>,
    left: Float,
    tilted: Boolean,
    gap: Float,
    height: Dp,
    line: Float,
    grid: Float,
    dash: PathEffect,
    dot: Float,
    spoken: String,
) {
    val colors = AtsTheme.colors
    val onDrag by rememberUpdatedState(actions.onDrag)
    val onZoom by rememberUpdatedState(actions.onZoom)
    val onTap by rememberUpdatedState(actions.onTap)
    Canvas(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { contentDescription = spoken }
            .pointerInput(left) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val plot = (size.width - left).coerceAtLeast(1f)
                    var sideways = false
                    var travelled = Offset.Zero
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            val zoom = event.calculateZoom()
                            if (zoom != 1f) onZoom(zoom, (event.calculateCentroid().x - left) / plot)
                            event.changes.forEach { it.consume() }
                        } else if (pressed.size == 1) {
                            val change = pressed.single()
                            val moved = change.positionChange()
                            if (!sideways) {
                                travelled += moved
                                sideways = abs(travelled.x) > viewConfiguration.touchSlop && abs(travelled.x) > abs(travelled.y)
                            }
                            if (sideways && moved.x != 0f) {
                                onDrag(moved.x / plot)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }.pointerInput(left) {
                detectTapGestures { at -> onTap((at.x - left) / (size.width - left).coerceAtLeast(1f)) }
            },
    ) {
        val bottom =
            if (tilted) {
                (dates.maxOfOrNull { ChartDateLayout.tiltedHeight(it.size.width.toFloat(), it.size.height.toFloat()) } ?: 0f) + gap
            } else {
                (dates.maxOfOrNull { it.size.height } ?: 0) + gap
            }
        val top = (amounts.firstOrNull()?.size?.height ?: 0) / 2f
        val plotWidth = size.width - left
        val plotHeight = size.height - bottom - top
        fun x(share: Float) = left + share * plotWidth

        fun y(share: Float) = top + (1f - share) * plotHeight
        model.amounts.forEachIndexed { index, label ->
            val text = amounts[index]
            drawLine(colors.divider, Offset(left, y(label.at)), Offset(size.width, y(label.at)), strokeWidth = grid)
            drawText(text, topLeft = Offset(left - gap - text.size.width, y(label.at) - text.size.height / 2f))
        }
        model.dates.forEachIndexed { index, label ->
            val text = dates[index]
            if (tilted) {
                // Tilted 45 degrees about its point under the axis, ending there and running down to the left.
                val point = Offset(x(label.at), top + plotHeight + gap)
                rotate(degrees = -45f, pivot = point) { drawText(text, topLeft = Offset(point.x - text.size.width, point.y)) }
            } else {
                val at = x(label.at) - text.size.width * label.at
                drawText(text, topLeft = Offset(at.coerceIn(left, size.width - text.size.width), size.height - text.size.height))
            }
        }
        clipRect(left = left, top = 0f, right = size.width, bottom = top + plotHeight) {
            val points = model.points
            if (points.size == 1) drawCircle(colors.text, dot, Offset(x(points[0].x), y(points[0].y)))
            for (index in 1 until points.size) {
                val from = points[index - 1]
                val to = points[index]
                drawLine(
                    color = if (to.atCost) colors.textSecondary else colors.text,
                    start = Offset(x(from.x), y(from.y)),
                    end = Offset(x(to.x), y(to.y)),
                    strokeWidth = line,
                    cap = StrokeCap.Round,
                    pathEffect = if (to.atCost) dash else null,
                )
            }
            model.tapped?.let { day ->
                drawLine(colors.textSecondary, Offset(x(day.x), top), Offset(x(day.x), top + plotHeight), strokeWidth = grid, pathEffect = dash)
                drawCircle(colors.text, dot, Offset(x(day.x), y(day.y)))
            }
        }
    }
}

/** The tapped day under the chart: its date with "ET" and its net worth, and "valued at cost" when it is. */
@Composable
private fun TappedDay(day: TappedDayModel) {
    val colors = AtsTheme.colors
    val spoken =
        stringResource(if (day.atCost) R.string.net_worth_history_day_at_cost_spoken else R.string.net_worth_history_day_spoken, day.date, day.spokenValue)
    Column(modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = stringResource(R.string.net_worth_history_day, day.date), style = typeStyle("small"), color = colors.text)
            Text(text = day.value, style = typeStyle("small"), color = colors.text, textAlign = TextAlign.End)
        }
        if (day.atCost) Text(text = stringResource(R.string.net_worth_history_at_cost), style = typeStyle("small"), color = colors.textSecondary)
    }
}

/** One month-end row: the month, its value and its change signed and not colored, and "valued at cost" when it is. */
@Composable
private fun MonthEndRow(row: MonthEndRowModel) {
    val colors = AtsTheme.colors
    val base =
        row.spokenChange?.let { stringResource(R.string.month_end_row_spoken, row.month, row.spokenValue, spoken(it)) }
            ?: stringResource(R.string.month_end_first_row_spoken, row.month, row.spokenValue)
    val said = if (row.atCost) stringResource(R.string.month_end_at_cost_spoken, base) else base
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = tokenDp("spaceTouch"))
            .clearAndSetSemantics { contentDescription = said }
            .padding(horizontal = tokenDp("spaceInset")),
        horizontalArrangement = Arrangement.spacedBy(tokenDp("rowControlGap")),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = row.month, style = typeStyle("body"), color = colors.text, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(text = row.value, style = typeStyle("body"), color = colors.text, textAlign = TextAlign.End)
            row.change?.let { Text(text = it, style = typeStyle("small"), color = colors.text, textAlign = TextAlign.End) }
            if (row.atCost) Text(text = stringResource(R.string.net_worth_history_at_cost), style = typeStyle("small"), color = colors.textSecondary)
        }
    }
}

@Composable
private fun Quiet(text: String) {
    Text(text = text, style = typeStyle("small"), color = AtsTheme.colors.textSecondary)
}
