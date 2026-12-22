package app.ghghorg.atsassets.core

import org.junit.Assert.assertEquals
import org.junit.Test

// CR14 (52 step 2; spec section 3, view 3; C39): the holdings sort order as the store keeps it, app state, not a setting.
class HoldingsOrderTest {
    // Before any choice the list is in ticker order, A to Z (view 3).
    @Test
    fun theDefault_isTickerAToZ() {
        assertEquals(HoldingsOrder(HoldingsSortKey.TICKER, reversed = false), HoldingsOrder.DEFAULT)
    }

    // Each of the six orders, in both directions, is kept as its text and read back as itself.
    @Test
    fun everyOrder_isKeptAsItsText_andReadBack() {
        val texts = mutableListOf<String>()
        for (key in HoldingsSortKey.entries) {
            for (reversed in listOf(false, true)) {
                val order = HoldingsOrder(key, reversed)
                texts.add(order.text)
                assertEquals(order, HoldingsOrder.parse(order.text))
            }
        }
        assertEquals(12, texts.toSet().size)
        assertEquals("ticker", HoldingsOrder.DEFAULT.text)
        assertEquals("gain_value:reversed", HoldingsOrder(HoldingsSortKey.GAIN_VALUE, reversed = true).text)
    }

    // No kept order, or one that cannot be read, is ticker order, A to Z: the order only arranges a list, so a damaged
    // value does not stop the app (52 section 4).
    @Test
    fun noText_orAnUnreadableOne_isTheDefault() {
        for (text in listOf(null, "", "price", "ticker:", "ticker:forward", "ticker:reversed:reversed", "TICKER", " ticker")) {
            assertEquals(text.toString(), HoldingsOrder.DEFAULT, HoldingsOrder.parse(text))
        }
    }
}
