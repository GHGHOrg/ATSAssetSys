package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.Price

/**
 * CR10 (48 step 3): the quote of the ticker on the buy and sell screens and their reviews (spec 6, Buy and sell entry;
 * 7, Quote on entry). [price] is the fresh quote, or, when it could not be fetched, the price last kept for the ticker,
 * marked stale; null for a ticker never priced ("no price"). [fetching] while a fetch runs; [failed] when the last one
 * could not reach the source (offline, no key, no answer, too many calls): the screen's quiet refresh-failed line.
 */
data class EntryQuote(
    val ticker: String,
    val price: Price?,
    val fetching: Boolean = false,
    val failed: Boolean = false,
)

/**
 * CR10 (48 step 3; spec 7, Quote on entry): the fresh quote of a ticker not held yet, kept only when its buy is saved,
 * and dropped if it is not.
 */
data class PendingQuote(
    val ticker: String,
    val price: Price,
)
