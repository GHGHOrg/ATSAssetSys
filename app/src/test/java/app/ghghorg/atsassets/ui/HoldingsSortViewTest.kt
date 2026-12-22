package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.HoldingsOrder
import app.ghghorg.atsassets.core.HoldingsSortKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// CR14 (52 step 4; spec view 3; wireframe 03 markers 5, 8 and 9): the headings' and the menus' model. The heading in
// force shows its arrow (up for A to Z and smallest first, down for Z to A and largest first, as the wireframe's "Ticker
// ↑" and "Value ↓"), its menu's choice in force the check; the other headings and choices neither.
class HoldingsSortViewTest {
    private fun headings(order: HoldingsOrder): List<HoldingsHeadingModel> = HoldingsSortView.headings(order)

    @Test
    fun theDefault_tickerAToZ_showsTheTickersUpArrow_andNoOther() {
        assertEquals(
            listOf(
                HoldingsHeadingModel(HoldingsColumn.TICKER, HoldingsSortKey.TICKER, SortDirection.A_TO_Z),
                HoldingsHeadingModel(HoldingsColumn.DAY, null, null),
                HoldingsHeadingModel(HoldingsColumn.VALUE, null, null),
            ),
            headings(HoldingsOrder.DEFAULT),
        )
        assertEquals(listOf(SortArrow.UP, null, null), headings(HoldingsOrder.DEFAULT).map { it.arrow })
    }

    @Test
    fun eachOrder_marksItsColumn_withItsDirectionAndArrow() {
        val cases =
            listOf(
                HoldingsOrder(HoldingsSortKey.TICKER, true) to Triple(HoldingsColumn.TICKER, SortDirection.Z_TO_A, SortArrow.DOWN),
                HoldingsOrder(HoldingsSortKey.DAY_PERCENT, false) to Triple(HoldingsColumn.DAY, SortDirection.LARGEST_FIRST, SortArrow.DOWN),
                HoldingsOrder(HoldingsSortKey.DAY_VALUE, true) to Triple(HoldingsColumn.DAY, SortDirection.SMALLEST_FIRST, SortArrow.UP),
                HoldingsOrder(HoldingsSortKey.MARKET_VALUE, false) to Triple(HoldingsColumn.VALUE, SortDirection.LARGEST_FIRST, SortArrow.DOWN),
                HoldingsOrder(HoldingsSortKey.GAIN_PERCENT, true) to Triple(HoldingsColumn.VALUE, SortDirection.SMALLEST_FIRST, SortArrow.UP),
                HoldingsOrder(HoldingsSortKey.GAIN_VALUE, false) to Triple(HoldingsColumn.VALUE, SortDirection.LARGEST_FIRST, SortArrow.DOWN),
            )
        for ((order, expected) in cases) {
            val shown = headings(order)
            val inForce = shown.single { it.sortedBy != null }
            assertEquals(order.text, expected.first, inForce.column)
            assertEquals(order.text, order.key, inForce.sortedBy)
            assertEquals(order.text, expected.second, inForce.direction)
            assertEquals(order.text, expected.third, inForce.arrow)
            shown.filter { it !== inForce }.forEach { assertNull(order.text, it.arrow) }
        }
    }

    // View 3: the 1-day menu has by percent and by value; the third, market value, gain/loss by percent and by value.
    @Test
    fun theMenus_listTheirChoicesInTheSpecsOrder_withTheOneInForceChecked() {
        assertEquals(
            HoldingsMenuModel(HoldingsColumn.DAY, listOf(HoldingsSortKey.DAY_PERCENT, HoldingsSortKey.DAY_VALUE), checked = null),
            HoldingsSortView.menu(HoldingsColumn.DAY, HoldingsOrder.DEFAULT),
        )
        assertEquals(
            HoldingsMenuModel(
                HoldingsColumn.VALUE,
                listOf(HoldingsSortKey.MARKET_VALUE, HoldingsSortKey.GAIN_PERCENT, HoldingsSortKey.GAIN_VALUE),
                checked = HoldingsSortKey.GAIN_PERCENT,
            ),
            HoldingsSortView.menu(HoldingsColumn.VALUE, HoldingsOrder(HoldingsSortKey.GAIN_PERCENT, reversed = true)),
        )
        // The check stays on its choice in either direction, and only in its own column's menu.
        assertEquals(HoldingsSortKey.DAY_VALUE, HoldingsSortView.menu(HoldingsColumn.DAY, HoldingsOrder(HoldingsSortKey.DAY_VALUE, false))?.checked)
        assertNull(HoldingsSortView.menu(HoldingsColumn.VALUE, HoldingsOrder(HoldingsSortKey.DAY_VALUE, false))?.checked)
        // The ticker heading sorts at once: it has no menu.
        assertNull(HoldingsSortView.menu(HoldingsColumn.TICKER, HoldingsOrder.DEFAULT))
    }

    @Test
    fun eachChoice_belongsToOneColumn() {
        assertEquals(HoldingsColumn.TICKER, HoldingsSortView.columnOf(HoldingsSortKey.TICKER))
        assertEquals(HoldingsColumn.DAY, HoldingsSortView.columnOf(HoldingsSortKey.DAY_PERCENT))
        assertEquals(HoldingsColumn.DAY, HoldingsSortView.columnOf(HoldingsSortKey.DAY_VALUE))
        assertEquals(HoldingsColumn.VALUE, HoldingsSortView.columnOf(HoldingsSortKey.MARKET_VALUE))
        assertEquals(HoldingsColumn.VALUE, HoldingsSortView.columnOf(HoldingsSortKey.GAIN_PERCENT))
        assertEquals(HoldingsColumn.VALUE, HoldingsSortView.columnOf(HoldingsSortKey.GAIN_VALUE))
    }
}
