package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.HoldingsOrder
import app.ghghorg.atsassets.core.HoldingsSortKey

/*
 * CR14 (52 step 4; spec view 3; wireframe 03 markers 5, 8 and 9): the holdings list's headings and sort menus, drawn
 * from this model (CR2). Plain Kotlin: the screen picks the approved strings and icons for these values.
 */

/** The holdings list's three columns, left to right, each under its own heading. */
enum class HoldingsColumn { TICKER, DAY, VALUE }

/** The arrow on the heading in force: up for A to Z and smallest first, down for Z to A and largest first (wireframe 03). */
enum class SortArrow { UP, DOWN }

/** Which way the order in force runs, for the heading's TalkBack text (view 3: "sorted by value, largest first"). */
enum class SortDirection { A_TO_Z, Z_TO_A, LARGEST_FIRST, SMALLEST_FIRST }

/** One column's heading: [sortedBy] and [direction] while the order in force is this column's, null otherwise. */
data class HoldingsHeadingModel(
    val column: HoldingsColumn,
    val sortedBy: HoldingsSortKey?,
    val direction: SortDirection?,
) {
    val arrow: SortArrow?
        get() = when (direction) {
            null -> null
            SortDirection.A_TO_Z, SortDirection.SMALLEST_FIRST -> SortArrow.UP
            SortDirection.Z_TO_A, SortDirection.LARGEST_FIRST -> SortArrow.DOWN
        }
}

/** An open sort menu: its column's [choices] in the spec's order, and the one in force [checked], null if none is. */
data class HoldingsMenuModel(
    val column: HoldingsColumn,
    val choices: List<HoldingsSortKey>,
    val checked: HoldingsSortKey?,
)

object HoldingsSortView {
    /** The column whose heading or menu gives [key]. */
    fun columnOf(key: HoldingsSortKey): HoldingsColumn = when (key) {
        HoldingsSortKey.TICKER -> HoldingsColumn.TICKER
        HoldingsSortKey.DAY_PERCENT, HoldingsSortKey.DAY_VALUE -> HoldingsColumn.DAY
        HoldingsSortKey.MARKET_VALUE, HoldingsSortKey.GAIN_PERCENT, HoldingsSortKey.GAIN_VALUE -> HoldingsColumn.VALUE
    }

    /** [order]'s direction: the ticker's A to Z or Z to A, a figure's largest or smallest first. */
    fun direction(order: HoldingsOrder): SortDirection = when {
        order.key == HoldingsSortKey.TICKER -> if (order.reversed) SortDirection.Z_TO_A else SortDirection.A_TO_Z
        order.reversed -> SortDirection.SMALLEST_FIRST
        else -> SortDirection.LARGEST_FIRST
    }

    /** The three headings, left to right; only the one of [order]'s column is marked. */
    fun headings(order: HoldingsOrder): List<HoldingsHeadingModel> = HoldingsColumn.entries.map { column ->
        if (column == columnOf(order.key)) {
            HoldingsHeadingModel(column, order.key, direction(order))
        } else {
            HoldingsHeadingModel(column, null, null)
        }
    }

    /** [column]'s menu (view 3: by percent and by value; market value, gain/loss by percent and by value); none for the ticker. */
    fun menu(
        column: HoldingsColumn,
        order: HoldingsOrder,
    ): HoldingsMenuModel? {
        val choices =
            when (column) {
                HoldingsColumn.TICKER -> return null
                HoldingsColumn.DAY -> listOf(HoldingsSortKey.DAY_PERCENT, HoldingsSortKey.DAY_VALUE)
                HoldingsColumn.VALUE -> listOf(HoldingsSortKey.MARKET_VALUE, HoldingsSortKey.GAIN_PERCENT, HoldingsSortKey.GAIN_VALUE)
            }
        return HoldingsMenuModel(column, choices, order.key.takeIf { it in choices })
    }
}
