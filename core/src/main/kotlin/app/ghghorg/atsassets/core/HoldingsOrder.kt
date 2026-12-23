package app.ghghorg.atsassets.core

/**
 * CR14 (spec view 3): what a portfolio's holdings list is sorted by. [text] is the word the store keeps (52 step 2). A
 * figure's order starts largest first; the ticker's starts A to Z.
 */
enum class HoldingsSortKey(
    val text: String,
) {
    TICKER("ticker"),
    DAY_PERCENT("day_percent"),
    DAY_VALUE("day_value"),
    MARKET_VALUE("market_value"),
    GAIN_PERCENT("gain_percent"),
    GAIN_VALUE("gain_value"),
}

/**
 * CR14 (spec section 3 and view 3; C39): the holdings list's sort order, one for every portfolio. App state, not a
 * setting: kept on the phone, not in the backup file, and back to [DEFAULT] after a restore (section 8, step 7).
 * [reversed] is false for the order's first direction (A to Z for the ticker, largest first for a figure) and true for
 * the other.
 */
data class HoldingsOrder(
    val key: HoldingsSortKey,
    val reversed: Boolean,
) {
    /** The key's word, with `:reversed` after it for the other direction, for example `gain_value:reversed`. */
    val text: String get() = if (reversed) key.text + SEPARATOR + REVERSED else key.text

    companion object {
        private const val SEPARATOR = ":"
        private const val REVERSED = "reversed"

        /** Ticker order, A to Z: the list before any choice (view 3). */
        val DEFAULT = HoldingsOrder(HoldingsSortKey.TICKER, reversed = false)

        /**
         * The order [text] names, or [DEFAULT] for none or for a text that names no order. The order only arranges a
         * list, so a damaged value falls back to ticker order rather than stopping the app (52 section 4).
         */
        fun parse(text: String?): HoldingsOrder {
            if (text == null) return DEFAULT
            val parts = text.split(SEPARATOR)
            val key = HoldingsSortKey.entries.find { it.text == parts[0] } ?: return DEFAULT
            return when {
                parts.size == 1 -> HoldingsOrder(key, reversed = false)
                parts.size == 2 && parts[1] == REVERSED -> HoldingsOrder(key, reversed = true)
                else -> DEFAULT
            }
        }
    }
}
