package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.AssetType
import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.HoldingsOrder
import app.ghghorg.atsassets.core.HoldingsSortKey
import app.ghghorg.atsassets.core.Instrument
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.Quote
import app.ghghorg.atsassets.core.Tab
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import app.ghghorg.atsassets.core.UnreadableDataException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

// CR14 (52 step 4; spec view 3, section 3; AC-83): the holdings sort order in the screen state. One order for every
// portfolio, applied at once and kept in the store; the ticker heading sorts, the other two open their menu; kept across
// a restart and an unlock.
@OptIn(ExperimentalCoroutinesApi::class)
class HoldingsSortFlowTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // 2026-10-29 16:00 New York: after the buys of 2026-02-01, so each lot counts from the previous close.
    private val at = Instant.ofEpochSecond(1_793_304_000L)

    private fun bought(
        id: String,
        portfolioId: String,
        ticker: String,
        shares: String,
        cents: Long,
    ): Transaction = Transaction(id, portfolioId, ticker, TransactionType.BUY, LocalDate.of(2026, 2, 1), 2L, BigDecimal(shares), cents)

    /**
     * AC-83: Portfolio P with AAPL 8 for $1,200.00, MSFT 2 for $700.00 and ZETA 5 for $500.00; Portfolio Q with AAPL 1 for
     * $150.00 and ZETA 1 for $100.00. AAPL quoted $160 (previous close $158), MSFT $400 ($410), ZETA not at all.
     */
    private fun store(): FakeStore = FakeStore(
        stored = listOf(CashEntry("o1", LocalDate.of(2026, 1, 1), 1_000_000L, CashType.OPENING_BALANCE, "", 1L)),
    ).apply {
        storedPortfolios = listOf(Portfolio("p1", "Portfolio P", 1L), Portfolio("p2", "Portfolio Q", 2L))
        storedTransactions =
            listOf(
                bought("b1", "p1", "AAPL", "8", 120_000L),
                bought("b2", "p1", "MSFT", "2", 70_000L),
                bought("b3", "p1", "ZETA", "5", 50_000L),
                bought("b4", "p2", "AAPL", "1", 15_000L),
                bought("b5", "p2", "ZETA", "1", 10_000L),
            )
        storedInstruments =
            listOf(Instrument("AAPL", AssetType.STOCK, true), Instrument("MSFT", AssetType.STOCK, true), Instrument("ZETA", AssetType.STOCK, true))
    }

    private fun source(): FakeSource = FakeSource().apply {
        quotes =
            mapOf(
                "AAPL" to Quote.Priced(BigDecimal("160"), at, BigDecimal("158")),
                "MSFT" to Quote.Priced(BigDecimal("400"), at, BigDecimal("410")),
            )
    }

    private fun onPortfolioP(store: FakeStore = store()): AppViewModel {
        val vm = started(store, source = source())
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolio("p1")
        return vm
    }

    private fun AppViewModel.tickers(portfolioId: String = "p1"): List<String> = state.value.portfolioHoldingRows(portfolioId).map { it.ticker }

    @Test
    fun atStart_theListIsInTickerOrder_withTheTickersArrow() {
        val vm = onPortfolioP()
        assertEquals(HoldingsOrder.DEFAULT, vm.state.value.holdingsOrder)
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), vm.tickers())
        assertEquals(listOf(SortArrow.UP, null, null), vm.state.value.holdingsHeadings.map { it.arrow })
        assertNull(vm.state.value.holdingsMenu)
    }

    // The ticker heading sorts at once and turns the order around; each change is kept in the store.
    @Test
    fun theTickerHeading_reversesAtOnce_andIsKept() {
        val store = store()
        val vm = onPortfolioP(store)
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        assertEquals(listOf("ZETA", "MSFT", "AAPL"), vm.tickers())
        assertEquals(listOf(SortArrow.DOWN, null, null), vm.state.value.holdingsHeadings.map { it.arrow })
        assertNull(vm.state.value.holdingsMenu)
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), vm.tickers())
        assertEquals(listOf(HoldingsOrder(HoldingsSortKey.TICKER, true), HoldingsOrder.DEFAULT), store.savedHoldingsOrders)
    }

    // The 1-day heading opens its menu; a choice sorts, closes the menu and is kept; the same choice again reverses.
    @Test
    fun theDayHeading_opensItsMenu_andAChoiceSorts_andTheSameChoiceReverses() {
        val store = store()
        val vm = onPortfolioP(store)
        vm.onHoldingsHeading(HoldingsColumn.DAY)
        assertEquals(HoldingsMenuModel(HoldingsColumn.DAY, listOf(HoldingsSortKey.DAY_PERCENT, HoldingsSortKey.DAY_VALUE), null), vm.state.value.holdingsMenu)
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), vm.tickers())
        assertTrue(store.savedHoldingsOrders.isEmpty())
        vm.chooseHoldingsSort(HoldingsSortKey.DAY_VALUE)
        assertNull(vm.state.value.holdingsMenu)
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), vm.tickers())
        assertEquals(listOf(null, SortArrow.DOWN, null), vm.state.value.holdingsHeadings.map { it.arrow })
        vm.onHoldingsHeading(HoldingsColumn.DAY)
        assertEquals(HoldingsSortKey.DAY_VALUE, vm.state.value.holdingsMenu?.checked)
        vm.chooseHoldingsSort(HoldingsSortKey.DAY_VALUE)
        assertEquals(listOf("MSFT", "AAPL", "ZETA"), vm.tickers())
        assertEquals(listOf(null, SortArrow.UP, null), vm.state.value.holdingsHeadings.map { it.arrow })
        assertEquals(
            listOf(HoldingsOrder(HoldingsSortKey.DAY_VALUE, false), HoldingsOrder(HoldingsSortKey.DAY_VALUE, true)),
            store.savedHoldingsOrders,
        )
    }

    @Test
    fun theValueHeading_opensItsMenu_withItsThreeChoices() {
        val vm = onPortfolioP()
        vm.onHoldingsHeading(HoldingsColumn.VALUE)
        assertEquals(
            listOf(HoldingsSortKey.MARKET_VALUE, HoldingsSortKey.GAIN_PERCENT, HoldingsSortKey.GAIN_VALUE),
            vm.state.value.holdingsMenu?.choices,
        )
        vm.chooseHoldingsSort(HoldingsSortKey.GAIN_PERCENT)
        assertEquals(listOf("MSFT", "AAPL", "ZETA"), vm.tickers())
        vm.onHoldingsHeading(HoldingsColumn.VALUE)
        vm.chooseHoldingsSort(HoldingsSortKey.MARKET_VALUE)
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), vm.tickers())
    }

    // A choice counts only from its own column's open menu; Back closes the menu and keeps the order.
    @Test
    fun aChoice_withNoMenuOrFromAnotherColumn_isIgnored_andClosingKeepsTheOrder() {
        val store = store()
        val vm = onPortfolioP(store)
        vm.chooseHoldingsSort(HoldingsSortKey.MARKET_VALUE)
        assertEquals(HoldingsOrder.DEFAULT, vm.state.value.holdingsOrder)
        vm.onHoldingsHeading(HoldingsColumn.DAY)
        vm.chooseHoldingsSort(HoldingsSortKey.MARKET_VALUE)
        assertEquals(HoldingsOrder.DEFAULT, vm.state.value.holdingsOrder)
        vm.closeHoldingsMenu()
        assertNull(vm.state.value.holdingsMenu)
        assertEquals(HoldingsOrder.DEFAULT, vm.state.value.holdingsOrder)
        assertTrue(store.savedHoldingsOrders.isEmpty())
    }

    // One menu at a time: no sort menu over the ⋮ menu, no ⋮ menu over a sort menu, and no heading tap under either.
    @Test
    fun theSortMenus_andThePortfolioMenu_doNotOpenOverEachOther() {
        val vm = onPortfolioP()
        vm.openPortfolioMenu()
        vm.onHoldingsHeading(HoldingsColumn.DAY)
        assertNull(vm.state.value.holdingsMenu)
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        assertEquals(HoldingsOrder.DEFAULT, vm.state.value.holdingsOrder)
        vm.closePortfolioMenu()
        vm.onHoldingsHeading(HoldingsColumn.VALUE)
        vm.openPortfolioMenu()
        assertFalse(vm.state.value.portfolioMenuOpen)
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        assertEquals(HoldingsOrder.DEFAULT, vm.state.value.holdingsOrder)
        assertEquals(HoldingsColumn.VALUE, vm.state.value.holdingsMenu?.column)
    }

    // AC-83: the chosen order holds in every portfolio.
    @Test
    fun theOrder_holdsInEveryPortfolio() {
        val vm = onPortfolioP()
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        vm.closePortfolio()
        vm.openPortfolio("p2")
        assertEquals(listOf("ZETA", "AAPL"), vm.tickers("p2"))
        vm.onHoldingsHeading(HoldingsColumn.VALUE)
        vm.chooseHoldingsSort(HoldingsSortKey.MARKET_VALUE)
        assertEquals(listOf("AAPL", "ZETA"), vm.tickers("p2"))
        assertEquals(listOf("AAPL", "MSFT", "ZETA"), vm.tickers("p1"))
    }

    // AC-83: kept after closing and reopening the app (a new ViewModel on the same store) and after an unlock; the menu
    // closes with the lock, as the other layers.
    @Test
    fun theOrder_isKeptAcrossARestart_andAnUnlock() {
        val store = store()
        val vm = onPortfolioP(store)
        vm.onHoldingsHeading(HoldingsColumn.VALUE)
        vm.chooseHoldingsSort(HoldingsSortKey.GAIN_VALUE)
        val again = onPortfolioP(store)
        assertEquals(HoldingsOrder(HoldingsSortKey.GAIN_VALUE, false), again.state.value.holdingsOrder)
        assertEquals(listOf("MSFT", "AAPL", "ZETA"), again.tickers())
        again.onHoldingsHeading(HoldingsColumn.DAY)
        again.onLocked()
        again.onUnlocked()
        assertNull(again.state.value.holdingsMenu)
        assertEquals(HoldingsOrder(HoldingsSortKey.GAIN_VALUE, false), again.state.value.holdingsOrder)
    }

    // Leaving the portfolio closes its menu; the order stays.
    @Test
    fun leavingThePortfolio_closesTheMenu() {
        val vm = onPortfolioP()
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        vm.onHoldingsHeading(HoldingsColumn.DAY)
        vm.closePortfolio()
        assertNull(vm.state.value.holdingsMenu)
        vm.openPortfolio("p1")
        assertNull(vm.state.value.holdingsMenu)
        assertEquals(HoldingsOrder(HoldingsSortKey.TICKER, true), vm.state.value.holdingsOrder)
    }

    // 52 step 4, my reading: the spec gives no wording for a failed save, so the order applies at once and stays on the
    // screen until the app closes; unreadable data shows the unreadable screen, as every other save.
    @Test
    fun aFailedSave_keepsTheOrderOnScreen_andUnreadableDataShowsTheUnreadableScreen() {
        val store = store().apply { holdingsOrderSaveError = IOException("disk") }
        val vm = onPortfolioP(store)
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        assertEquals(listOf("ZETA", "MSFT", "AAPL"), vm.tickers())
        assertEquals(Screen.PORTFOLIO, vm.state.value.screen)
        assertNull(store.storedHoldingsOrder)
        store.holdingsOrderSaveError = UnreadableDataException("damaged")
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        assertEquals(Screen.UNREADABLE, vm.state.value.screen)
    }

    // The headings answer only on a portfolio's screen.
    @Test
    fun offThePortfolioScreen_theHeadingsDoNothing() {
        val vm = started(store(), source = source())
        vm.onHoldingsHeading(HoldingsColumn.TICKER)
        vm.onHoldingsHeading(HoldingsColumn.DAY)
        assertEquals(HoldingsOrder.DEFAULT, vm.state.value.holdingsOrder)
        assertNull(vm.state.value.holdingsMenu)
    }
}
