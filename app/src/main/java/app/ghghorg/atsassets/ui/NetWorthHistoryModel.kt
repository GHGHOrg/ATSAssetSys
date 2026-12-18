package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.Fraction
import app.ghghorg.atsassets.core.Money
import app.ghghorg.atsassets.core.NetWorthHistory
import app.ghghorg.atsassets.core.NetWorthPoint
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong

/*
 * Net worth over time and the month-end list as Net Worth (Total) draws them (CR13, 51 step 12; view 2; wireframe 02
 * markers 7 to 9; CR2). Plain Kotlin: the figures are K3's (NetWorthHistory), exact until shown; the places on the chart
 * are shares of its width and height (floats for drawing only, never a shown figure). The screen picks the approved
 * string for each and draws these values.
 */

/** The range in view: its left edge [startDay] and its width [days], in epoch days (fractions while it moves). */
data class ChartView(
    val startDay: Double,
    val days: Double,
)

/** One day on the chart: [x] across (0 the left edge, 1 the right), [y] up (0 the lowest label, 1 the highest). */
data class ChartPoint(
    val x: Float,
    val y: Float,
    val atCost: Boolean,
)

/** A label on an axis: its [text] and where it sits, as a share of the axis ([at], 0 to 1). */
data class AxisLabel(
    val text: String,
    val at: Float,
)

/** The tapped day (marker 7): its date (the screen adds "ET"), its value, whether it is valued at cost, and its place. */
data class TappedDayModel(
    val date: String,
    val value: String,
    val spokenValue: String,
    val atCost: Boolean,
    val x: Float,
    val y: Float,
)

/** What TalkBack reads for the chart (AC-81): the range in view's first and last dates and values, highest and lowest. */
data class ChartSpoken(
    val from: String,
    val to: String,
    val first: String,
    val last: String,
    val highest: String,
    val lowest: String,
    val someAtCost: Boolean,
)

/** One month-end row (marker 8): YYYY-MM, its value, its change signed and not colored (null for the first month). */
data class MonthEndRowModel(
    val month: String,
    val value: String,
    val spokenValue: String,
    val change: String?,
    val spokenChange: SpokenFigure?,
    val atCost: Boolean,
)

/**
 * The chart and the month-end list: the days in view, the amounts up the left and the dates along the bottom, the
 * tapped day, [someAtCost] when a day in view is valued at cost (the line saying what the dashes mean), the fetch's quiet
 * lines ([updating], [failed], [noKey]), the sentence TalkBack reads, and the month-end rows, newest first.
 */
data class NetWorthHistoryModel(
    val points: List<ChartPoint>,
    val amounts: List<AxisLabel>,
    val dates: List<AxisLabel>,
    val tapped: TappedDayModel?,
    val someAtCost: Boolean,
    val updating: Boolean,
    val failed: Boolean,
    val noKey: Boolean,
    val spoken: ChartSpoken,
    val monthEnds: List<MonthEndRowModel>,
)

/**
 * Where the chart's dates go (51 step 15, phone check 12; your A of 2026-12-19): level under the plot while they fit side
 * by side with a gap, each placed as drawn (the first from the left edge, the last up to the right edge, the others
 * centred on their point); tilted 45 degrees, each ending at its point, when they would touch, as at the largest font.
 * Sizes in pixels; only for drawing.
 */
object ChartDateLayout {
    private const val SIN_45 = 0.70710677f

    /** True when dates of [widths], at [ats] (shares of [plotWidth]), fit level with [gap] between two of them. */
    fun fitsLevel(
        widths: List<Float>,
        ats: List<Float>,
        plotWidth: Float,
        gap: Float,
    ): Boolean {
        if (widths.any { it > plotWidth }) return false
        val starts = widths.indices.map { (ats[it] * plotWidth - widths[it] * ats[it]).coerceIn(0f, plotWidth - widths[it]) }
        return (1 until widths.size).all { starts[it - 1] + widths[it - 1] + gap <= starts[it] }
    }

    /** The height a date of [width] and [height] needs below the axis when tilted 45 degrees. */
    fun tiltedHeight(
        width: Float,
        height: Float,
    ): Float = (width + height) * SIN_45

    /** How far left of its point a tilted date of [width] reaches. */
    fun tiltedReach(width: Float): Float = width * SIN_45
}

/** The range in view and the gestures that move it (view 2; your decision of 2026-12-18: by finger only). */
object ChartViews {
    /** The last 3 months with [today] at the right edge, or the whole range from [first] when it is shorter. */
    fun opening(
        first: LocalDate,
        today: LocalDate,
    ): ChartView {
        val end = today.toEpochDay().toDouble()
        val start = maxOf(first, today.minusMonths(3)).toEpochDay().toDouble()
        return ChartView(start, end - start)
    }

    /**
     * A drag of [dragged] times the chart's width (a finger moving right is above 0, and shows earlier days): the range
     * moves by that share of its width, its left edge at the opening balance's date at least and its right edge at today
     * at most.
     */
    fun panned(
        view: ChartView,
        dragged: Float,
        first: LocalDate,
        today: LocalDate,
    ): ChartView = clamped(ChartView(view.startDay - dragged * view.days, view.days), first, today)

    /**
     * A pinch or spread by [zoom] (below 1 the fingers closer: more time in view; above 1 apart: less), around [focus], a
     * share of the width: the day under the fingers stays put while the ends allow. The width is between 1 month (or the
     * whole range when shorter) and the whole range.
     */
    fun zoomed(
        view: ChartView,
        zoom: Float,
        focus: Float,
        first: LocalDate,
        today: LocalDate,
    ): ChartView {
        if (zoom <= 0f) return view
        val whole = (today.toEpochDay() - first.toEpochDay()).toDouble()
        val month = minOf(whole, (today.toEpochDay() - today.minusMonths(1).toEpochDay()).toDouble())
        val days = (view.days / zoom).coerceIn(month, whole)
        val focusDay = view.startDay + focus * view.days
        return clamped(ChartView(focusDay - focus * days, days), first, today)
    }

    /** The day nearest a tap at [at], a share of the width. */
    fun dayAt(
        view: ChartView,
        at: Float,
    ): LocalDate = LocalDate.ofEpochDay((view.startDay + at.coerceIn(0f, 1f) * view.days).roundToLong())

    private fun clamped(
        view: ChartView,
        first: LocalDate,
        today: LocalDate,
    ): ChartView {
        val start = first.toEpochDay().toDouble()
        val end = today.toEpochDay().toDouble()
        val days = view.days.coerceIn(0.0, end - start)
        return ChartView(view.startDay.coerceIn(start, end - days), days)
    }
}

/** Builds the model (CR2) from K3's points, today's net worth (the card's), the range in view and the tapped day. */
object NetWorthHistoryView {
    // The amounts' steps: 1, 2 or 5 times a power of ten, about this many between the lowest and the highest label.
    private const val STEPS = 3

    /**
     * Null with no point (before the opening balance). [past] is K3's points with today's at 0; today's becomes
     * [todayNetWorth] (4.8: today's point is today's net worth). [view] null is the opening range.
     */
    fun of(
        past: List<NetWorthPoint>,
        todayNetWorth: Fraction,
        today: LocalDate,
        view: ChartView?,
        tapped: LocalDate?,
        updating: Boolean,
        failed: Boolean,
        noKey: Boolean,
    ): NetWorthHistoryModel? {
        if (past.isEmpty()) return null
        val points = past.map { if (it.date == today) NetWorthPoint(today, todayNetWorth, atCost = false) else it }
        val range = view ?: ChartViews.opening(points.first().date, points.last().date)
        val first = floor(range.startDay).toLong()
        val last = kotlin.math.ceil(range.startDay + range.days).toLong()
        val shown = points.filter { it.date.toEpochDay() in first..last }.ifEmpty { listOf(points.last()) }
        val values = shown.map { cents(it.value) }
        val (low, step, high) = steps(values.min(), values.max())
        val span = (high - low).toDouble()
        fun x(date: LocalDate): Float = if (range.days <= 0.0) 0.5f else ((date.toEpochDay() - range.startDay) / range.days).toFloat()

        fun y(value: BigDecimal): Float = ((value - low).toDouble() / span).toFloat()
        val amounts = generateSequence(low) { it + step }.takeWhile { it <= high }.map { AxisLabel(money(it), y(it)) }.toList()
        val startDate = LocalDate.ofEpochDay(kotlin.math.ceil(range.startDay).toLong())
        val endDate = LocalDate.ofEpochDay(floor(range.startDay + range.days).toLong())
        val middle = LocalDate.ofEpochDay(floor(range.startDay + range.days / 2).toLong())
        val dates = listOf(AxisLabel(startDate.toString(), 0f), AxisLabel(middle.toString(), 0.5f), AxisLabel(endDate.toString(), 1f))
        val tappedPoint = tapped?.let { day -> shown.firstOrNull { it.date == day } }
        val someAtCost = shown.any { it.atCost }
        return NetWorthHistoryModel(
            points = shown.map { ChartPoint(x(it.date), y(cents(it.value)), it.atCost) },
            amounts = amounts,
            dates = if (range.days <= 0.0) listOf(AxisLabel(startDate.toString(), 0.5f)) else dates,
            tapped =
            tappedPoint?.let {
                val value = money(cents(it.value))
                TappedDayModel(it.date.toString(), value, digits(value), it.atCost, x(it.date), y(cents(it.value)))
            },
            someAtCost = someAtCost,
            updating = updating,
            failed = failed,
            noKey = noKey,
            spoken =
            ChartSpoken(
                from = shown.first().date.toString(),
                to = shown.last().date.toString(),
                first = digits(money(values.first())),
                last = digits(money(values.last())),
                highest = digits(money(values.max())),
                lowest = digits(money(values.min())),
                someAtCost = someAtCost,
            ),
            monthEnds = monthEnds(points),
        )
    }

    // Month-end (4.8), newest first: each value and its change shown once rounded, signed, not colored (C11).
    private fun monthEnds(points: List<NetWorthPoint>): List<MonthEndRowModel> = NetWorthHistory.monthEnds(points).reversed().map { end ->
        val value = Money.format(end.value)
        val change = end.change?.let { it.rounded(2).movePointRight(2).longValueExact() }
        MonthEndRowModel(
            month = end.month.toString(),
            value = value,
            spokenValue = digits(value),
            change = change?.let(::signedAmount),
            spokenChange = change?.let(SpokenFigure::ofAmount),
            atCost = end.atCost,
        )
    }

    // The value shown, at cents (4.10: rounded once, for showing).
    private fun cents(value: Fraction): BigDecimal = value.rounded(2)

    private fun money(value: BigDecimal): String = Money.format(Fraction.of(value))

    private fun digits(money: String): String = money.substringAfter('$')

    /**
     * The lowest label, the step and the highest label for values from [min] to [max]: a step of 1, 2 or 5 times a power
     * of ten (at least a cent) giving about [STEPS] steps, the labels on whole steps around the values. A flat range gets
     * $1.00 either side, never below $0.00.
     */
    private fun steps(
        min: BigDecimal,
        max: BigDecimal,
    ): Triple<BigDecimal, BigDecimal, BigDecimal> {
        var low = min
        var high = max
        if (low.compareTo(high) == 0) {
            low = (low - BigDecimal.ONE).max(BigDecimal.ZERO)
            high += BigDecimal.ONE
        }
        val raw = (high - low).toDouble() / STEPS
        val power = floor(log10(raw)).toInt()
        val mantissa = raw / 10.0.pow(power)
        val nice = listOf(1, 2, 5, 10).first { it >= mantissa - 1e-9 }
        val step = BigDecimal.valueOf(nice.toLong()).scaleByPowerOfTen(power).max(BigDecimal("0.01")).setScale(2, RoundingMode.HALF_UP)
        val lowLabel = low.divide(step, 0, RoundingMode.FLOOR) * step
        val highLabel = high.divide(step, 0, RoundingMode.CEILING) * step
        return Triple(lowLabel, step, if (highLabel.compareTo(lowLabel) == 0) lowLabel + step else highLabel)
    }
}
