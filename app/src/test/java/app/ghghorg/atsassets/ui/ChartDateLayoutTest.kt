package app.ghghorg.atsassets.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// 51 step 15, phone check 12 (2026-12-19; your A): the chart's dates stay level while they fit side by side with a gap,
// and are tilted 45 degrees when they would touch (at the largest font the three dates overlapped).
class ChartDateLayoutTest {
    private val ats = listOf(0f, 0.5f, 1f)

    // At a normal font three dates of 120 px fit a plot of 720 px with 8 px between them.
    @Test
    fun narrowDates_fitLevel() {
        assertTrue(ChartDateLayout.fitsLevel(listOf(120f, 120f, 120f), ats, plotWidth = 720f, gap = 8f))
    }

    // The phone's largest font: three dates of about 360 px on a plot of about 720 px touch: tilted.
    @Test
    fun wideDates_doNotFitLevel() {
        assertFalse(ChartDateLayout.fitsLevel(listOf(360f, 360f, 360f), ats, plotWidth = 720f, gap = 8f))
    }

    // The gap counts: dates that would just touch do not fit.
    @Test
    fun touchingDates_doNotFit() {
        // First 0..240, middle 240..480, last 480..720: no gap left.
        assertFalse(ChartDateLayout.fitsLevel(listOf(240f, 240f, 240f), ats, plotWidth = 720f, gap = 8f))
        assertTrue(ChartDateLayout.fitsLevel(listOf(240f, 240f, 240f), ats, plotWidth = 720f, gap = 0f))
    }

    // One date (a history of one day) always fits, unless it is wider than the plot.
    @Test
    fun oneDate_fitsWithinThePlot() {
        assertTrue(ChartDateLayout.fitsLevel(listOf(300f), listOf(0.5f), plotWidth = 720f, gap = 8f))
        assertFalse(ChartDateLayout.fitsLevel(listOf(800f), listOf(0.5f), plotWidth = 720f, gap = 8f))
    }

    // Tilted 45 degrees, a date of width w and height h needs (w + h) × sin 45° below the axis, and reaches w × cos 45°
    // left of its point.
    @Test
    fun aTiltedDate_needsThisRoom() {
        assertEquals((360f + 40f) * 0.70710677f, ChartDateLayout.tiltedHeight(360f, 40f), 0.01f)
        assertEquals(360f * 0.70710677f, ChartDateLayout.tiltedReach(360f), 0.01f)
    }
}
