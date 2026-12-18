package app.ghghorg.atsassets.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

// 51 step 8 (CR13; spec section 7, Price history; AC-76): which closes the history fetch asks for.
class HistoryPlanTest {
    // Friday 2026-12-18 in New York: yesterday is Thursday 2026-12-17; the free plan's 2 years start 2024-12-18.
    private val today = LocalDate.of(2026, 12, 18)
    private val earliest = LocalDate.of(2024, 12, 18)

    private fun buy(
        id: String,
        ticker: String,
        date: String,
        portfolioId: String = "p1",
    ): Transaction = Transaction(id, portfolioId, ticker, TransactionType.BUY, LocalDate.parse(date), 1L, BigDecimal.ONE, 100L)

    private fun reversal(
        id: String,
        of: Transaction,
    ): Transaction = Transaction(id, of.portfolioId, of.ticker, TransactionType.REVERSAL, of.date, 2L, BigDecimal.ZERO, 0L, reversesId = of.id)

    private fun close(
        ticker: String,
        date: String,
    ): DailyClose = DailyClose(ticker, LocalDate.parse(date), BigDecimal("100"))

    private fun plan(
        transactions: List<Transaction>,
        kept: List<DailyClose> = emptyList(),
    ): List<HistoryRequest> = HistoryPlan.requests(transactions, kept, today, earliest)

    // With nothing kept: each ticker with a buy, from the later of its first buy and the source's earliest date to
    // yesterday; by ticker.
    @Test
    fun nothingKept_asksFromTheLaterOfTheFirstBuyAndTheEarliestDate_toYesterday() {
        val transactions =
            listOf(
                buy("b1", "MSFT", "2026-03-02"),
                buy("b2", "AAPL", "2024-01-02"),
                buy("b3", "MSFT", "2025-07-01", portfolioId = "p2"),
            )
        assertEquals(
            listOf(
                HistoryRequest("AAPL", earliest, LocalDate.of(2026, 12, 17)),
                HistoryRequest("MSFT", LocalDate.of(2025, 7, 1), LocalDate.of(2026, 12, 17)),
            ),
            plan(transactions),
        )
    }

    // Held now or not: a ticker sold out still has its days; only the buys and their dates count.
    @Test
    fun aTickerSoldOut_isAskedForToo() {
        val sell = Transaction("s1", "p1", "ORLY", TransactionType.SELL, LocalDate.of(2025, 8, 1), 3L, BigDecimal.ONE, 100L)
        assertEquals(listOf("ORLY"), plan(listOf(buy("b1", "ORLY", "2025-06-02"), sell)).map { it.ticker })
    }

    // A reversed buy held no share on any day, so its closes would never be used: it is left out. A ticker with another
    // buy that stands starts at that buy.
    @Test
    fun aReversedBuy_doesNotCount() {
        val typo = buy("b1", "APPL", "2026-02-02")
        val early = buy("b2", "AAPL", "2025-01-02")
        val late = buy("b3", "AAPL", "2026-02-02")
        val transactions = listOf(typo, reversal("r1", typo), early, reversal("r2", early), late)
        assertEquals(listOf(HistoryRequest("AAPL", LocalDate.of(2026, 2, 2), LocalDate.of(2026, 12, 17))), plan(transactions))
    }

    // Only missing dates: after the last kept close, to yesterday; a close once kept is never asked for again.
    @Test
    fun withClosesKept_asksOnlyAfterTheLastKeptClose() {
        val kept = listOf(close("AAPL", "2026-12-10"), close("AAPL", "2026-12-11"), close("AAPL", "2024-12-18"))
        assertEquals(
            listOf(HistoryRequest("AAPL", LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 17))),
            plan(listOf(buy("b1", "AAPL", "2024-01-02")), kept),
        )
    }

    // Kept up to yesterday: nothing to ask.
    @Test
    fun keptUpToYesterday_asksNothing() {
        val kept = listOf(close("AAPL", "2024-12-18"), close("AAPL", "2026-12-17"))
        assertEquals(emptyList<HistoryRequest>(), plan(listOf(buy("b1", "AAPL", "2024-01-02")), kept))
    }

    // A range of Saturday and Sunday only has no market day: on Monday 2026-12-14 with Friday kept, nothing is asked.
    @Test
    fun aRangeOfAWeekendOnly_isNotAsked() {
        // Bought on Friday 2026-12-11, that day's close kept.
        val monday = LocalDate.of(2026, 12, 14)
        val kept = listOf(close("AAPL", "2026-12-11"))
        val bought = listOf(buy("b1", "AAPL", "2026-12-11"))
        assertEquals(emptyList<HistoryRequest>(), HistoryPlan.requests(bought, kept, monday, earliest))
        // On Tuesday, Saturday to Monday is asked.
        assertEquals(listOf(HistoryRequest("AAPL", LocalDate.of(2026, 12, 12), monday)), HistoryPlan.requests(bought, kept, monday.plusDays(1), earliest))
    }

    // A buy entered later with an earlier date than the first kept close: the days before it are asked for too.
    @Test
    fun aBuyBeforeTheFirstKeptClose_asksForTheDaysBeforeIt() {
        val kept = listOf(close("MSFT", "2026-06-01"), close("MSFT", "2026-12-17"))
        assertEquals(
            listOf(HistoryRequest("MSFT", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 5, 31))),
            plan(listOf(buy("b1", "MSFT", "2026-03-02")), kept),
        )
    }

    // The source's own edge: a first buy before the earliest date starts at the earliest date, and the days between it
    // and the first kept close are the source's (it gave none), so they are not asked again.
    @Test
    fun theSourcesEdge_isNotAskedAgain() {
        val kept = listOf(close("AAPL", "2024-12-19"), close("AAPL", "2026-12-17"))
        assertEquals(emptyList<HistoryRequest>(), plan(listOf(buy("b1", "AAPL", "2024-01-02")), kept))
    }

    // A buy made today, or no buy at all: nothing to ask.
    @Test
    fun aBuyMadeToday_orNoBuy_asksNothing() {
        assertEquals(emptyList<HistoryRequest>(), plan(listOf(buy("b1", "AAPL", "2026-12-18"))))
        assertEquals(emptyList<HistoryRequest>(), plan(emptyList()))
    }

    // Another ticker's closes do not count, and a close for a ticker with no buy asks for nothing (section 8).
    @Test
    fun closesCountForTheirOwnTickerOnly() {
        val kept = listOf(close("MSFT", "2026-12-17"), close("OLDCO", "2026-01-02"))
        assertEquals(
            listOf(HistoryRequest("AAPL", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 17))),
            plan(listOf(buy("b1", "AAPL", "2026-12-01")), kept),
        )
    }

    // A bar's market date in New York (section 7, CHECKED 2026-12-18): 00:00 ET on its own date before 2026-12-07, and
    // 21:00 ET the evening before from then on.
    @Test
    fun aBarsDate_isItsMarketDate_inBothForms() {
        // AAPL's bar of Friday 2026-12-04, stamped 2026-12-04 00:00 ET.
        assertEquals(LocalDate.of(2026, 12, 4), HistoryPlan.barDate(1_796_360_400_000L))
        // AAPL's bar of Monday 2026-12-07, stamped Sunday 2026-12-06 21:00 ET.
        assertEquals(LocalDate.of(2026, 12, 7), HistoryPlan.barDate(1_796_608_800_000L))
        // ORLY's bar of Tuesday 2025-06-10, stamped 2025-06-10 00:00 ET (daylight time).
        assertEquals(LocalDate.of(2025, 6, 10), HistoryPlan.barDate(1_749_528_000_000L))
    }
}
