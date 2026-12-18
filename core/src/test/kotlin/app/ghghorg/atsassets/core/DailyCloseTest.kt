package app.ghghorg.atsassets.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

// 51 step 7 (CR13; spec section 7, Price history, and section 8, the `close` row): a kept daily close, exact (4.10).
class DailyCloseTest {
    // Section 8: a close is a number above 0 with up to 8 decimals.
    @Test
    fun aClose_isAboveZero_withUpTo8Decimals() {
        listOf("91.71", "1377.72", "0.00000001", "40.65000000", "3").forEach {
            assertEquals(it, true, DailyCloses.isClose(BigDecimal(it)))
        }
        listOf("0", "0.00", "-1", "-0.01", "0.000000001", "91.123456789").forEach {
            assertEquals(it, false, DailyCloses.isClose(BigDecimal(it)))
        }
    }

    // Trailing zeros beyond the 8th place carry no value: 1.000000000 is 1, a close.
    @Test
    fun trailingZeros_doNotCountAsDecimals() {
        assertEquals(true, DailyCloses.isClose(BigDecimal("1.000000000")))
    }
}
