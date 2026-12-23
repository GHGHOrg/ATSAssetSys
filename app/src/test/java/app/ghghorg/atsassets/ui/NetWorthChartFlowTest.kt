package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.AssetType
import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.DailyClose
import app.ghghorg.atsassets.core.HistoryAnswer
import app.ghghorg.atsassets.core.Instrument
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.Tab
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

// 51 step 12 (CR13; view 2; AC-81; CR2): the chart's wiring: its points kept with the records and closes, its range in
// view and tapped day in the state, both reset each time the screen opens (not saved), and the gestures passed on.
@OptIn(ExperimentalCoroutinesApi::class)
class NetWorthChartFlowTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Opening balance 2026-01-01, AAPL bought 2026-10-02; the test clock's today in New York is 2026-10-26.
    private val buy = Transaction("b1", "p1", "AAPL", TransactionType.BUY, LocalDate.parse("2026-10-02"), 2L, BigDecimal.TEN, 100_000L)

    private fun store(): FakeStore {
        val line = CashEntry("c-b1", buy.date, -buy.totalCents, CashType.TRADE, "", buy.enteredSeq, transactionId = buy.id)
        val store = FakeStore(stored = listOf(opening(), line))
        store.storedPortfolios = listOf(Portfolio(id = "p1", name = "Portfolio P", createdSeq = 1L))
        store.storedTransactions = listOf(buy)
        store.storedInstruments = listOf(Instrument("AAPL", AssetType.STOCK, verified = true))
        return store
    }

    private fun onNetWorth(
        store: FakeStore = store(),
        history: FakeHistory = FakeHistory(),
    ): AppViewModel {
        val vm = started(store, history = history)
        vm.openNetWorth()
        return vm
    }

    // The points are the records' and the closes', from the opening balance to today; it opens on the last 3 months.
    @Test
    fun theChart_opensOnTheLast3Months() {
        val chart = onNetWorth().state.value.netWorthHistory!!
        assertEquals("2026-07-26", chart.spoken.from)
        assertEquals("2026-10-26", chart.spoken.to)
    }

    // A drag, a pinch and a tap reach the chart; leaving and opening the screen again starts afresh (not saved).
    @Test
    fun theGestures_moveTheChart_andANewOpeningStartsAfresh() {
        val vm = onNetWorth()
        val opened = vm.state.value.netWorthHistory!!
        vm.onChartDrag(0.5f)
        assertNotEquals(opened.spoken.from, vm.state.value.netWorthHistory!!.spoken.from)
        vm.onChartZoom(0.5f, 0.5f)
        vm.onChartTap(1f)
        assertEquals("2026-10-26", vm.state.value.netWorthHistory!!.tapped?.date)
        vm.closeNetWorth()
        vm.openNetWorth()
        assertEquals(opened, vm.state.value.netWorthHistory)
        assertNull(vm.state.value.netWorthHistory!!.tapped)
    }

    // Closes fetched show at once: the days from the buy on are valued at their closes, not at cost.
    @Test
    fun fetchedCloses_showInTheChart() {
        val store = store()
        store.storedHistoryKey = "m4ss1veKey12"
        val before = onNetWorth(store).state.value.netWorthHistory!!
        assertEquals(true, before.someAtCost)
        val history = FakeHistory(answers = mapOf("AAPL" to HistoryAnswer.Closes(listOf(DailyClose("AAPL", LocalDate.parse("2026-10-02"), BigDecimal("100"))))))
        val vm = onNetWorth(store, history)
        val after = vm.state.value.netWorthHistory!!
        assertEquals(false, after.someAtCost)
        assertEquals("2026-10", after.monthEnds.first().month)
    }

    // The fetch's state reaches the chart's lines.
    @Test
    fun withNoHistoryKey_theChartSaysSo() {
        assertEquals(true, onNetWorth().state.value.netWorthHistory!!.noKey)
    }

    // CR14 (52 step 6; view 2; AC-82): Month-end is collapsed each time the screen opens; a tap on its heading opens it,
    // another collapses it; leaving and opening the screen again collapses it (not kept).
    @Test
    fun monthEnd_isCollapsedAtEachOpening_andItsHeadingTogglesIt() {
        val vm = onNetWorth()
        assertFalse(vm.state.value.monthEndOpen)
        vm.toggleMonthEnd()
        assertTrue(vm.state.value.monthEndOpen)
        vm.toggleMonthEnd()
        assertFalse(vm.state.value.monthEndOpen)
        vm.toggleMonthEnd()
        vm.closeNetWorth()
        vm.openNetWorth()
        assertFalse(vm.state.value.monthEndOpen)
    }

    // Off Net Worth (Total) the heading does nothing, and an open list does not outlive the screen.
    @Test
    fun monthEnd_togglesOnNetWorthOnly() {
        val vm = started(store())
        vm.toggleMonthEnd()
        assertFalse(vm.state.value.monthEndOpen)
        vm.openNetWorth()
        vm.toggleMonthEnd()
        vm.closeNetWorth()
        assertFalse(vm.state.value.monthEndOpen)
    }

    // Off Net Worth (Total) the gestures do nothing.
    @Test
    fun theGestures_workOnNetWorthOnly() {
        val vm = started(store())
        vm.selectTab(Tab.MORE)
        vm.onChartDrag(0.5f)
        vm.onChartTap(0.5f)
        vm.openNetWorth()
        assertNull(vm.state.value.netWorthHistory!!.tapped)
        assertEquals("2026-07-26", vm.state.value.netWorthHistory!!.spoken.from)
    }
}
