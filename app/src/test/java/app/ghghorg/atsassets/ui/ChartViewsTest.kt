package app.ghghorg.atsassets.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

// 51 step 12 (CR13; view 2; AC-81): the range of the net worth chart in view, moved by finger only (your decision,
// 2026-12-18): it opens on the last 3 months with today at the right edge; a drag moves along the timeline; a pinch
// squeezes it up to the whole range; a spread stretches it down to 1 month.
class ChartViewsTest {
    private val first = LocalDate.parse("2024-01-01")
    private val today = LocalDate.parse("2026-12-18")

    private fun day(text: String): Double = LocalDate.parse(text).toEpochDay().toDouble()

    private val opening = ChartView(day("2026-09-18"), day("2026-12-18") - day("2026-09-18"))

    @Test
    fun itOpensOnTheLast3Months_withTodayAtTheRightEdge() {
        assertEquals(opening, ChartViews.opening(first, today))
        // 2026-09-18 to 2026-12-18.
        assertEquals(91.0, opening.days, 0.0)
    }

    // A history shorter than 3 months shows whole.
    @Test
    fun aShortHistory_opensWhole() {
        assertEquals(ChartView(day("2026-11-01"), 47.0), ChartViews.opening(LocalDate.parse("2026-11-01"), today))
        // Only today: one day, no width.
        assertEquals(ChartView(day("2026-12-18"), 0.0), ChartViews.opening(today, today))
    }

    // A finger moving right shows earlier days: the range moves back by the share of its width dragged.
    @Test
    fun aDrag_movesAlongTheTimeline() {
        val back = ChartViews.panned(opening, dragged = 0.5f, first = first, today = today)
        assertEquals(ChartView(opening.startDay - 45.5, 91.0), back)
        // Then left again by a quarter: later by 22.75 days.
        assertEquals(ChartView(opening.startDay - 22.75, 91.0), ChartViews.panned(back, dragged = -0.25f, first = first, today = today))
    }

    // Today stays the right edge at most, and the opening balance's date the left edge at least.
    @Test
    fun aDrag_stopsAtBothEnds() {
        assertEquals(opening, ChartViews.panned(opening, dragged = -1f, first = first, today = today))
        val far = ChartViews.panned(opening, dragged = 100f, first = first, today = today)
        assertEquals(ChartView(day("2024-01-01"), 91.0), far)
    }

    // A pinch (the fingers closer: zoom below 1) puts more time in view, up to the whole range; the day under the
    // fingers stays where it is.
    @Test
    fun aPinch_squeezes_upToTheWholeRange_keepingTheDayUnderTheFingers() {
        val squeezed = ChartViews.zoomed(opening, zoom = 0.5f, focus = 0.5f, first = first, today = today)
        assertEquals(182.0, squeezed.days, 0.0)
        // The middle day stays in the middle, unless an end stops it: here today stops the right edge.
        assertEquals(day("2026-12-18") - 182.0, squeezed.startDay, 0.0)
        val whole = ChartViews.zoomed(opening, zoom = 0.01f, focus = 0.5f, first = first, today = today)
        assertEquals(ChartView(day("2024-01-01"), day("2026-12-18") - day("2024-01-01")), whole)
    }

    // A spread (the fingers apart: zoom above 1) puts less time in view, down to 1 month.
    @Test
    fun aSpread_stretches_downTo1Month() {
        val stretched = ChartViews.zoomed(opening, zoom = 2f, focus = 0.5f, first = first, today = today)
        assertEquals(45.5, stretched.days, 0.0)
        // The middle day stays in the middle.
        assertEquals(opening.startDay + 45.5 - 22.75, stretched.startDay, 0.0)
        val month = ChartViews.zoomed(opening, zoom = 100f, focus = 1f, first = first, today = today)
        // From 2026-11-18 to 2026-12-18: 30 days.
        assertEquals(ChartView(day("2026-11-18"), 30.0), month)
    }

    // A history shorter than a month cannot be stretched below its own length, nor squeezed beyond it.
    @Test
    fun aShortHistory_staysWhole() {
        val start = LocalDate.parse("2026-12-10")
        val whole = ChartViews.opening(start, today)
        assertEquals(whole, ChartViews.zoomed(whole, zoom = 4f, focus = 0.5f, first = start, today = today))
        assertEquals(whole, ChartViews.zoomed(whole, zoom = 0.25f, focus = 0.5f, first = start, today = today))
        assertEquals(whole, ChartViews.panned(whole, dragged = 0.5f, first = start, today = today))
    }

    // A tap at a share of the width is the nearest day.
    @Test
    fun aTap_isTheNearestDay() {
        assertEquals(LocalDate.parse("2026-09-18"), ChartViews.dayAt(opening, 0f))
        assertEquals(today, ChartViews.dayAt(opening, 1f))
        assertEquals(LocalDate.parse("2026-11-03"), ChartViews.dayAt(opening, 0.5f))
        assertEquals(today, ChartViews.dayAt(ChartView(day("2026-12-18"), 0.0), 0.3f))
    }
}
