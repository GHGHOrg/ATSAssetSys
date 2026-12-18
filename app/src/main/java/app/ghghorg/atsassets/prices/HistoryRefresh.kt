package app.ghghorg.atsassets.prices

import app.ghghorg.atsassets.core.HistoryAnswer
import app.ghghorg.atsassets.core.HistoryPlan
import app.ghghorg.atsassets.core.HistorySource
import app.ghghorg.atsassets.core.RecordStore
import app.ghghorg.atsassets.core.Transaction
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate

/**
 * K4's history fetch (CR13, 51; spec section 7, Price history; C37): the closes not kept yet, asked of the history source
 * one ticker at a time and paced within its limit, each ticker's closes kept as they come (K4 writes them itself, as the
 * prices, section 14), so the chart shows what it has meanwhile. It knows only core's HistorySource, not the source
 * behind it. Nothing is logged (spec 9).
 */
object HistoryRefresh {
    /**
     * C37: 13 seconds between two requests keeps within 5 calls a minute, the free plan's limit as search summaries gave
     * it (plan/spikes/price-source.md 10.6; unverified). A first fill of many tickers can take some minutes.
     */
    val SPACING: Duration = Duration.ofSeconds(13)

    /** [failed]: a request failed or was refused, so the quiet refresh-failed line shows; [noKey]: no history key is saved. */
    data class Outcome(
        val failed: Boolean,
        val noKey: Boolean,
    )

    // A status from 500 up: the source itself failed, so the next ticker would fail the same way (as PriceRefresh).
    private const val SERVER_ERROR = 500

    /**
     * Asks [source] for each request of [HistoryPlan.requests] on [today] (New York) over [transactions] and the closes
     * [store] keeps, with [pause] of [SPACING] between two requests. Offline it asks nothing. A request's closes for its
     * own ticker and dates are kept at once; a close already kept is never changed (the store keeps the first). It stops
     * at an answer that would be the same for the next ticker (no key, the key refused, too many calls, no connection, a
     * 5xx answer); an answer about one ticker fails that ticker only. What is stored stays in every case. Store failures
     * propagate.
     */
    suspend fun run(
        transactions: List<Transaction>,
        today: LocalDate,
        online: Boolean,
        source: HistorySource,
        store: RecordStore,
        pause: suspend (Duration) -> Unit = { delay(it.toMillis()) },
    ): Outcome {
        val requests = HistoryPlan.requests(transactions, store.loadCloses(), today, source.earliest(today))
        if (requests.isEmpty()) return Outcome(failed = false, noKey = false)
        if (!online) return Outcome(failed = true, noKey = false)
        var failed = false
        requests.forEachIndexed { index, request ->
            if (index > 0) pause(SPACING)
            when (val answer = source.closes(request.ticker, request.from, request.to)) {
                is HistoryAnswer.Closes -> {
                    val asked = answer.closes.filter { it.ticker == request.ticker && it.date >= request.from && it.date <= request.to }
                    if (asked.isNotEmpty()) store.saveCloses(asked)
                }

                HistoryAnswer.NoKey -> return Outcome(failed = true, noKey = true)

                is HistoryAnswer.KeyRefused, HistoryAnswer.TooManyCalls -> return Outcome(failed = true, noKey = false)

                is HistoryAnswer.NoAnswer -> {
                    if ((answer.status ?: SERVER_ERROR) >= SERVER_ERROR) return Outcome(failed = true, noKey = false)
                    failed = true
                }

                HistoryAnswer.Unreadable -> failed = true
            }
        }
        return Outcome(failed = failed, noKey = false)
    }
}
