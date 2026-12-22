package app.ghghorg.atsassets.core

/**
 * CR14 (52 step 3; spec view 3): the exact figures one holding row is sorted by (4.10). Null where the row has no such
 * figure: [marketValue] with no price (valued at cost, "no price"), [day] with no 1-day figure (4.8, C24), [gain] with no
 * price or for a fully sold holding (52 section 4), and a percentage where its starting value or cost is $0.00.
 */
data class HoldingSortFigures(
    val ticker: String,
    val marketValue: Fraction?,
    val day: DayChange?,
    val gain: UnrealizedGain?,
)

/**
 * CR14 (52 step 3; spec view 3): the holdings list in [HoldingsOrder]. A figure's order puts the largest first and its
 * reverse the smallest; the ticker's goes A to Z and its reverse Z to A. Figures are compared exactly (4.10), not as
 * shown. Equal figures follow ticker order, A to Z, in either direction; a row without the figure comes after every row
 * that has it, in either direction, in ticker order.
 */
object HoldingsSort {
    fun <T> sorted(
        items: List<T>,
        order: HoldingsOrder,
        figures: (T) -> HoldingSortFigures,
    ): List<T> {
        val byTicker = compareBy<HoldingSortFigures> { it.ticker }
        val comparator =
            if (order.key == HoldingsSortKey.TICKER) {
                if (order.reversed) byTicker.reversed() else byTicker
            } else {
                byFigure(order).then(byTicker)
            }
        return items.sortedWith { a, b -> comparator.compare(figures(a), figures(b)) }
    }

    // Rows with the figure first, largest first (or smallest first, reversed), then the rows without it, as equals.
    private fun byFigure(order: HoldingsOrder): Comparator<HoldingSortFigures> = Comparator { a, b ->
        val x = figure(a, order.key)
        val y = figure(b, order.key)
        when {
            x == null && y == null -> 0
            x == null -> 1
            y == null -> -1
            order.reversed -> x.compareTo(y)
            else -> y.compareTo(x)
        }
    }

    private fun figure(
        row: HoldingSortFigures,
        key: HoldingsSortKey,
    ): Fraction? = when (key) {
        HoldingsSortKey.TICKER -> null
        HoldingsSortKey.DAY_PERCENT -> row.day?.percent
        HoldingsSortKey.DAY_VALUE -> row.day?.change
        HoldingsSortKey.MARKET_VALUE -> row.marketValue
        HoldingsSortKey.GAIN_PERCENT -> row.gain?.percent
        HoldingsSortKey.GAIN_VALUE -> row.gain?.gain
    }
}

/**
 * CR14 (spec view 3): the order after [choice] is tapped (the ticker heading) or picked (a menu): the order in force
 * chosen again turns around; another order starts in its first direction (A to Z, or largest first).
 */
fun HoldingsOrder.after(choice: HoldingsSortKey): HoldingsOrder = if (choice == key) {
    copy(reversed = !reversed)
} else {
    HoldingsOrder(choice, reversed = false)
}
