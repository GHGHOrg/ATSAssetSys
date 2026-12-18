package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.AssetType
import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.DailyClose
import app.ghghorg.atsassets.core.HistoryAnswer
import app.ghghorg.atsassets.core.HistoryRequest
import app.ghghorg.atsassets.core.Instrument
import app.ghghorg.atsassets.core.KeyCheck
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.Tab
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import kotlinx.coroutines.CompletableDeferred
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
import java.math.BigDecimal
import java.time.LocalDate

// 51 step 11 (CR13; C37; spec section 7, Price history; wireframe 10f marker 4; AC-76): the history key in the screen
// state, as the price key (30): loaded at start, entered, tested with the history source (your A), saved and cleared in
// Settings, Prices, never held beyond its last 4 characters; and the history fetch it starts, one at a time.
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryKeyFlowTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val oldKey = "m4ss1veOldKeyAB12"
    private val newKey = "m4ss1veNewKey7Q2X"

    // AAPL bought on 2026-10-02; the test clock's today in New York is 2026-10-26.
    private val buy = Transaction("b1", "p1", "AAPL", TransactionType.BUY, LocalDate.parse("2026-10-02"), 2L, BigDecimal.TEN, 100_000L)
    private val kept = DailyClose("AAPL", LocalDate.parse("2026-10-02"), BigDecimal("251.5"))

    private fun store(historyKey: String? = null): FakeStore {
        val line = CashEntry("c-b1", buy.date, -buy.totalCents, CashType.TRADE, "", buy.enteredSeq, transactionId = buy.id)
        val store = FakeStore(stored = listOf(opening(), line))
        store.storedPortfolios = listOf(Portfolio(id = "p1", name = "Portfolio P", createdSeq = 1L))
        store.storedTransactions = listOf(buy)
        store.storedInstruments = listOf(Instrument("AAPL", AssetType.STOCK, verified = true))
        store.storedHistoryKey = historyKey
        return store
    }

    private fun onSettings(
        store: FakeStore = store(),
        history: FakeHistory = FakeHistory(),
        online: () -> Boolean = { true },
    ): AppViewModel {
        val vm = started(store, online = online, history = history)
        vm.selectTab(Tab.MORE)
        vm.openSettings()
        return vm
    }

    private fun typed(
        text: String,
        store: FakeStore = store(),
        history: FakeHistory = FakeHistory(),
        online: () -> Boolean = { true },
    ): AppViewModel {
        val vm = onSettings(store, history, online)
        vm.openHistoryKeyEntry()
        vm.onKeyTextChange(text)
        return vm
    }

    @Test
    fun atStart_theStoredHistoryKeyGoesToTheHistorySource_andTheStateKeepsOnlyItsEnding() {
        val history = FakeHistory()
        val vm = started(store(historyKey = oldKey), history = history)
        assertEquals(oldKey, history.keyInUse)
        val state = vm.state.value
        assertTrue(state.historyKeySet)
        assertEquals("AB12", state.historyKeyEnding)
        assertFalse(state.toString().contains(oldKey))
    }

    // The kept closes are read at start, for the chart.
    @Test
    fun atStart_theKeptClosesAreRead() {
        val store = store()
        store.storedCloses = listOf(kept)
        assertEquals(listOf(kept), started(store).state.value.closes)
    }

    // Wireframe 10f marker 4: the history key's row under Prices, with the source's name and the key's ending.
    @Test
    fun settings_showTheHistoryKeysRow() {
        val none = onSettings().state.value.settings.historyKey
        assertEquals(PriceSourceRow("History stand-in", keySet = false, keyEnding = "", spokenEnding = ""), none)
        val saved = onSettings(store(historyKey = oldKey)).state.value.settings.historyKey
        assertEquals(PriceSourceRow("History stand-in", keySet = true, keyEnding = "AB12", spokenEnding = "A B 1 2"), saved)
    }

    // The same key entry as the price key's, for the history source: its name, its key's state.
    @Test
    fun theHistoryKeysEntry_isTheKeyEntry_forTheHistorySource() {
        val vm = onSettings(store(historyKey = oldKey))
        vm.openHistoryKeyEntry()
        assertEquals(KeyEntry(forHistory = true), vm.state.value.keyEntry)
        val model = vm.state.value.keyEntryModel!!
        assertEquals("History stand-in", model.source)
        assertTrue(model.keySet)
        assertEquals("AB12", model.keyEnding)
        assertTrue(model.forHistory)
    }

    // Your A: tested with the history source, not the price source; stored, given to the history source, the entry closed,
    // and a fetch of the missing closes started; the price key is not touched.
    @Test
    fun save_aKeyTheHistorySourceAccepts_isStored_andAFetchStarts() {
        val store = store()
        val history = FakeHistory(answers = mapOf("AAPL" to HistoryAnswer.Closes(listOf(kept))))
        val vm = typed("  $newKey \n", store, history)
        val priceKeys = store.savedPriceKeys.toList()
        vm.saveKey()
        assertEquals(listOf(newKey), history.checked)
        assertEquals(listOf<String?>(newKey), store.savedHistoryKeys)
        assertEquals(newKey, history.keyInUse)
        assertEquals(priceKeys, store.savedPriceKeys)
        val state = vm.state.value
        assertNull(state.keyEntry)
        assertTrue(state.historyKeySet)
        assertEquals("7Q2X", state.historyKeyEnding)
        assertFalse(state.toString().contains(newKey))
        // The fetch: AAPL from its buy to yesterday in New York, kept and read into the state.
        assertEquals(listOf(HistoryRequest("AAPL", LocalDate.parse("2026-10-02"), LocalDate.parse("2026-10-25"))), history.asked)
        assertEquals(listOf(kept), store.storedCloses)
        assertEquals(listOf(kept), state.closes)
        assertFalse(state.historyRefreshing)
        assertFalse(state.historyFailed)
    }

    // A key the source refuses is not stored; the typed text stays with the reason; the key in use is unchanged.
    @Test
    fun save_aKeyTheHistorySourceRefuses_isNotStored() {
        val store = store(historyKey = oldKey)
        val history = FakeHistory(check = KeyCheck.Refused(401))
        val vm = typed(newKey, store, history)
        vm.saveKey()
        assertEquals(KeyEntry(text = newKey, refusal = KeyRefusal.Refused(401), forHistory = true), vm.state.value.keyEntry)
        assertEquals(emptyList<String?>(), store.savedHistoryKeys)
        assertEquals(oldKey, history.keyInUse)
        assertEquals("AB12", vm.state.value.historyKeyEnding)
    }

    // Offline: nothing is sent; the reason says so.
    @Test
    fun save_offline_sendsNothing() {
        val history = FakeHistory()
        val vm = typed(newKey, history = history, online = { false })
        vm.saveKey()
        assertEquals(KeyRefusal.Offline, vm.state.value.keyEntry?.refusal)
        assertEquals(emptyList<String>(), history.checked)
    }

    // Clear: asked first, then the key goes from the store and the history source; nothing is fetched.
    @Test
    fun clear_removesTheHistoryKey_andFetchesNothing() {
        val store = store(historyKey = oldKey)
        val history = FakeHistory()
        val vm = onSettings(store, history)
        vm.openHistoryKeyEntry()
        vm.askClearKey()
        assertTrue(vm.state.value.keyEntry!!.confirmingClear)
        history.asked.clear()
        vm.confirmClearKey()
        assertEquals(listOf<String?>(null), store.savedHistoryKeys)
        assertNull(history.keyInUse)
        assertFalse(vm.state.value.historyKeySet)
        assertNull(vm.state.value.keyEntry)
        assertEquals(emptyList<HistoryRequest>(), history.asked)
    }

    // Clear asks only with a history key saved.
    @Test
    fun clear_withNoHistoryKey_isNotOffered() {
        val vm = onSettings()
        vm.openHistoryKeyEntry()
        vm.askClearKey()
        assertFalse(vm.state.value.keyEntry!!.confirmingClear)
    }

    // Section 7: after each automatic refresh while online, the missing closes are fetched.
    @Test
    fun aRefresh_online_fetchesTheMissingCloses() {
        val history = FakeHistory()
        val vm = started(store(historyKey = oldKey), history = history)
        assertEquals(listOf("AAPL"), history.asked.map { it.ticker })
        history.asked.clear()
        vm.onPullToRefresh()
        assertEquals(listOf("AAPL"), history.asked.map { it.ticker })
    }

    // Offline, nothing is fetched, and the fetch fails quietly.
    @Test
    fun aRefresh_offline_fetchesNothing() {
        val history = FakeHistory()
        val vm = started(store(historyKey = oldKey), history = history, online = { false })
        assertEquals(emptyList<HistoryRequest>(), history.asked)
        assertFalse(vm.state.value.historyRefreshing)
    }

    // With no history key, nothing is sent and the state says so, for the chart's line (C37).
    @Test
    fun withNoHistoryKey_nothingIsSent_andTheStateSaysSo() {
        val history = FakeHistory()
        val vm = started(store(historyKey = null), history = history)
        assertEquals(emptyList<HistoryRequest>(), history.asked)
        assertTrue(vm.state.value.historyNoKey)
    }

    // 51 step 15, phone check 8 (2026-12-19): with no key the run says so and is no failure; after a key is saved, the
    // failed line must not show beside "Updating past prices…" (it showed the no-key run's mark).
    @Test
    fun aRunWithNoKey_isNoFailure_andAfterAKeyIsSavedNoFailedLineShowsWhileItFetches() {
        val gate = CompletableDeferred<Unit>()
        val history = FakeHistory(gate = gate)
        val vm = onSettings(store(historyKey = null), history)
        assertTrue(vm.state.value.historyNoKey)
        assertFalse(vm.state.value.historyFailed)
        vm.openHistoryKeyEntry()
        vm.onKeyTextChange(newKey)
        vm.saveKey()
        assertTrue(vm.state.value.historyRefreshing)
        assertFalse(vm.state.value.historyFailed)
        gate.complete(Unit)
        assertFalse(vm.state.value.historyFailed)
        assertFalse(vm.state.value.historyNoKey)
    }

    // A new run clears an earlier failure while it runs; a failure of its own shows again when it ends.
    @Test
    fun aNewRun_clearsAnEarlierFailure_whileItRuns() {
        val history = FakeHistory(answers = mapOf("AAPL" to HistoryAnswer.KeyRefused(401)))
        val vm = started(store(historyKey = oldKey), history = history)
        assertTrue(vm.state.value.historyFailed)
        val gate = CompletableDeferred<Unit>()
        history.gate = gate
        history.answers = emptyMap()
        vm.onPullToRefresh()
        assertTrue(vm.state.value.historyRefreshing)
        assertFalse(vm.state.value.historyFailed)
        gate.complete(Unit)
        assertFalse(vm.state.value.historyFailed)
        history.gate = null
        history.answers = mapOf("AAPL" to HistoryAnswer.TooManyCalls)
        vm.onPullToRefresh()
        assertTrue(vm.state.value.historyFailed)
    }

    // A refused or failed request keeps what is stored and fails quietly (section 7).
    @Test
    fun aFailedFetch_keepsWhatIsStored_andSaysSo() {
        val store = store(historyKey = oldKey)
        store.storedCloses = listOf(kept)
        val history = FakeHistory(answers = mapOf("AAPL" to HistoryAnswer.KeyRefused(401)))
        val vm = started(store, history = history)
        assertEquals(listOf(kept), store.storedCloses)
        assertTrue(vm.state.value.historyFailed)
        assertFalse(vm.state.value.historyNoKey)
    }

    // One fetch at a time: a second start while one runs does nothing (C37: the pacing holds across triggers).
    @Test
    fun oneFetchAtATime() {
        val gate = CompletableDeferred<Unit>()
        val history = FakeHistory(gate = gate)
        val vm = started(store(historyKey = oldKey), history = history)
        assertTrue(vm.state.value.historyRefreshing)
        vm.onPullToRefresh()
        assertEquals(1, history.asked.size)
        gate.complete(Unit)
        assertFalse(vm.state.value.historyRefreshing)
        assertEquals(1, history.asked.size)
    }
}
