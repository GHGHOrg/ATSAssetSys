package app.ghghorg.atsassets.core

import java.math.BigDecimal
import java.time.LocalDate

/**
 * A kept daily close (CR13, 51; spec section 7, Price history): [ticker]'s close as traded on market [date] in New York,
 * not adjusted for splits, so it meets the shares as held that day (D11). [value] is exact (4.10). Once kept it is never
 * fetched again or changed; K2 keeps it and the backup file carries it (section 8, the `close` row).
 */
data class DailyClose(
    val ticker: String,
    val date: LocalDate,
    val value: BigDecimal,
)

object DailyCloses {
    /** The most decimals a close has (section 8). */
    const val DECIMALS = 8

    /** A close is a number above 0 with up to [DECIMALS] decimals (section 8); zeros after the last digit carry none. */
    fun isClose(value: BigDecimal): Boolean = value.signum() > 0 && value.stripTrailingZeros().scale() <= DECIMALS
}
