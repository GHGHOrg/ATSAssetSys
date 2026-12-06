package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.AssetType
import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.Instrument
import app.ghghorg.atsassets.core.Listing
import app.ghghorg.atsassets.core.Lookup
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.Price
import app.ghghorg.atsassets.core.Quote
import app.ghghorg.atsassets.core.TickerRefusal
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import app.ghghorg.atsassets.prices.CheckRefusal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/**
 * CR10 (48 step 3): the quote on the buy and sell screens and their reviews (spec 4.3; 6, Buy and sell entry; 7, Quote on
 * entry; AC-74), in the screen state, with a source that counts its calls.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuoteFlowTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val at = Instant.ofEpochSecond(1_793_304_000L)
    private val old = Price(BigDecimal("150"), Instant.ofEpochSecond(1_793_200_000L))

    // AC-74: AAPL at $160.00, previous close $158.00, high $161.20, low $157.90.
    private val aaplQuote = Quote.Priced(BigDecimal("160"), at, BigDecimal("158"), BigDecimal("161.20"), BigDecimal("157.90"))
    private val aaplFresh = Price(BigDecimal("160"), at, previousClose = BigDecimal("158"), high = BigDecimal("161.20"), low = BigDecimal("157.90"))
    private val msftQuote = Quote.Priced(BigDecimal("400"), at, BigDecimal("396"), BigDecimal("402"), BigDecimal("395"))
    private val msftFresh = Price(BigDecimal("400"), at, previousClose = BigDecimal("396"), high = BigDecimal("402"), low = BigDecimal("395"))

    private fun bought(
        id: String,
        ticker: String,
        seq: Long,
    ): Pair<Transaction, CashEntry> {
        val transaction =
            Transaction(
                id = id,
                portfolioId = "p1",
                ticker = ticker,
                type = TransactionType.BUY,
                date = LocalDate.of(2026, 1, 2),
                enteredSeq = seq,
                quantity = BigDecimal("10"),
                totalCents = 100_000L,
            )
        return transaction to CashEntry("c-$id", LocalDate.of(2026, 1, 2), -100_000L, CashType.TRADE, "", seq, transactionId = id)
    }

    /** $10,000 opening, Portfolio P holding 10 AAPL and 10 KO, both verified with an old price. */
    private fun store(): FakeStore {
        val (aapl, aaplLine) = bought("b1", "AAPL", 2L)
        val (ko, koLine) = bought("b2", "KO", 3L)
        return FakeStore(stored = listOf(opening(cents = 1_000_000L), aaplLine, koLine)).apply {
            storedPortfolios = listOf(Portfolio("p1", "Portfolio P", 1L))
            storedTransactions = listOf(aapl, ko)
            storedInstruments = listOf(Instrument("AAPL", AssetType.STOCK, true, old), Instrument("KO", AssetType.STOCK, true, old))
        }
    }

    private fun source(): FakeSource = FakeSource(answer = Lookup.Found(Listing("Common Stock", "XNAS", "USD"))).apply {
        quotes = mapOf("AAPL" to aaplQuote, "MSFT" to msftQuote)
    }

    /** Started, the start's refresh done, and the source's counts cleared. */
    private fun startedWith(
        store: FakeStore = store(),
        source: FakeSource = source(),
        online: () -> Boolean = { true },
    ): AppViewModel = started(store, source = source, online = online, newId = ids()).also {
        source.asked.clear()
        source.quoted.clear()
    }

    private var nextId = 0

    private fun ids(): () -> String = { "id${++nextId}" }

    private fun AppViewModel.openBuy() {
        openBuySellMenu()
        chooseBuy()
    }

    private fun AppViewModel.typeTicker(ticker: String) {
        for (end in 1..ticker.length) onBuyTickerChange(ticker.take(end))
    }

    private fun AppViewModel.fillTheRest() {
        onBuyDateChange("20260201")
        onBuyQuantityChange("2")
        onBuyTotalChange("318.00")
    }

    @Test
    fun aTypedTicker_sendsNothing_untilItsFieldIsLeft_thenIsCheckedAndQuotedOnce() {
        val source = source()
        val vm = startedWith(source = source)
        vm.openBuy()
        vm.typeTicker("MSFT")
        assertEquals("nothing while typing, so AA or MS is never sent", emptyList<String>(), source.asked + source.quoted)
        vm.onBuyTickerDone()
        assertEquals(listOf("MSFT"), source.asked)
        assertEquals(listOf("MSFT"), source.quoted)
        assertEquals(EntryQuote("MSFT", msftFresh), vm.state.value.entryQuote)
        // Leaving the field again with the same ticker asks nothing more.
        vm.onBuyTickerDone()
        assertEquals(listOf("MSFT"), source.asked)
        assertEquals(listOf("MSFT"), source.quoted)
    }

    @Test
    fun aVerifiedTicker_isNotCheckedAgain_andItsQuoteIsKeptAsItsLatestPrice() {
        val store = store()
        val source = source()
        val vm = startedWith(store, source)
        // KO as the refresh at start left it (stale: the source has no quote for it).
        val ko = vm.state.value.instruments.single { it.ticker == "KO" }.price
        vm.openBuy()
        vm.typeTicker("AAPL")
        vm.onBuyTickerDone()
        assertEquals(emptyList<String>(), source.asked)
        assertEquals(listOf("AAPL"), source.quoted)
        assertEquals(EntryQuote("AAPL", aaplFresh), vm.state.value.entryQuote)
        // A held ticker: kept at once, as a refresh of one ticker (section 7), so Holding detail shows it too.
        assertEquals(mapOf("AAPL" to aaplFresh), store.savedPrices.last().first)
        assertEquals(aaplFresh, vm.state.value.instruments.single { it.ticker == "AAPL" }.price)
        assertEquals("another held ticker is untouched", ko, vm.state.value.instruments.single { it.ticker == "KO" }.price)
    }

    @Test
    fun aRefusedTicker_getsNoQuote_andItsRefusalIsReusedAtReview_withoutAskingAgain() {
        val source = source().apply { answer = Lookup.Found(Listing("Common Stock", "OOTC", "USD")) }
        val vm = startedWith(source = source)
        vm.openBuy()
        vm.typeTicker("ZZZZ")
        vm.onBuyTickerDone()
        val refused = CheckRefusal.Ticker(TickerRefusal.NotUsExchange("OOTC"))
        assertEquals(refused, vm.state.value.buyRefusals.check)
        assertEquals(emptyList<String>(), source.quoted)
        assertEquals(null, vm.state.value.entryQuote)
        vm.fillTheRest()
        vm.reviewBuy()
        assertEquals(Screen.BUY, vm.state.value.screen)
        assertEquals(refused, vm.state.value.buyRefusals.check)
        assertEquals("the refusal is reused while the ticker is unchanged", listOf("ZZZZ"), source.asked)
    }

    @Test
    fun theReview_fetchesTheQuoteAgain_asItOpens() {
        val source = source()
        val vm = startedWith(source = source)
        vm.openBuy()
        vm.typeTicker("AAPL")
        vm.onBuyTickerDone()
        vm.fillTheRest()
        vm.reviewBuy()
        assertEquals(Screen.BUY_REVIEW, vm.state.value.screen)
        assertEquals(listOf("AAPL", "AAPL"), source.quoted)
        assertEquals(EntryQuote("AAPL", aaplFresh), vm.state.value.entryQuote)
    }

    @Test
    fun aReviewTappedWithoutLeavingTheField_stillChecksAndQuotes() {
        val source = source()
        val vm = startedWith(source = source)
        vm.openBuy()
        vm.typeTicker("MSFT")
        vm.fillTheRest()
        vm.reviewBuy()
        assertEquals(Screen.BUY_REVIEW, vm.state.value.screen)
        assertEquals(listOf("MSFT"), source.asked)
        assertEquals(listOf("MSFT"), source.quoted)
        assertEquals(EntryQuote("MSFT", msftFresh), vm.state.value.entryQuote)
    }

    @Test
    fun aSwipe_fetchesThisTickersQuoteOnly() {
        val source = source()
        val vm = startedWith(source = source)
        vm.openBuy()
        vm.typeTicker("AAPL")
        vm.onBuyTickerDone()
        vm.onQuoteRefresh()
        assertEquals("KO is held too, but only AAPL is asked", listOf("AAPL", "AAPL"), source.quoted)
    }

    @Test
    fun aSwipe_withNoTickerFilledIn_doesNothing() {
        val source = source()
        val vm = startedWith(source = source)
        vm.openBuy()
        vm.onQuoteRefresh()
        assertEquals(emptyList<String>(), source.asked + source.quoted)
        assertEquals(null, vm.state.value.entryQuote)
    }

    @Test
    fun offline_theStoredPriceShowsStale_withTheFailedLine_andTheBuyStillSaves() {
        val store = store()
        val source = source()
        var online = true
        val vm = startedWith(store, source) { online }
        online = false
        vm.openBuy()
        vm.typeTicker("AAPL")
        vm.onBuyTickerDone()
        assertEquals(emptyList<String>(), source.quoted)
        // The price kept by the refresh at start, now stale.
        assertEquals(EntryQuote("AAPL", aaplFresh.copy(stale = true), failed = true), vm.state.value.entryQuote)
        vm.fillTheRest()
        vm.reviewBuy()
        assertEquals(Screen.BUY_REVIEW, vm.state.value.screen)
        vm.confirmBuy()
        assertEquals(1, store.savedBuys.size)
        assertEquals(Screen.TABS, vm.state.value.screen)
    }

    @Test
    fun aTickerNeverPriced_showsNoPrice_whenItsQuoteCannotBeFetched() {
        val source = source().apply { quotes = emptyMap() }
        var online = true
        val vm = startedWith(source = source) { online }
        vm.openBuy()
        vm.typeTicker("MSFT")
        vm.onBuyTickerDone()
        // The source answered and has no price for it: no price, and no failed line.
        assertEquals(EntryQuote("MSFT", null), vm.state.value.entryQuote)
        online = false
        vm.onQuoteRefresh()
        assertEquals(EntryQuote("MSFT", null, failed = true), vm.state.value.entryQuote)
    }

    @Test
    fun aTickerNotHeld_keepsItsQuoteOnlyWhenItsBuyIsSaved() {
        val store = store()
        val source = source()
        val vm = startedWith(store, source)
        val pricesSaved = store.savedPrices.size
        vm.openBuy()
        vm.typeTicker("MSFT")
        vm.onBuyTickerDone()
        assertEquals("not kept before the buy is saved", pricesSaved, store.savedPrices.size)
        vm.closeBuy()
        assertEquals("dropped when the buy is left", null, vm.state.value.pendingQuote)
        vm.openBuy()
        vm.onBuyTickerDone()
        vm.fillTheRest()
        vm.reviewBuy()
        assertEquals(pricesSaved, store.savedPrices.size)
        vm.confirmBuy()
        assertEquals(1, store.savedBuys.size)
        assertEquals(mapOf("MSFT" to msftFresh), store.savedPrices.last().first)
        assertEquals(msftFresh, vm.state.value.instruments.single { it.ticker == "MSFT" }.price)
        assertEquals(null, vm.state.value.pendingQuote)
    }

    // Deploy Low 1 (48): a quote that comes back after the buy was left is not kept waiting for a later buy.
    @Test
    fun aQuoteThatComesBackAfterTheBuyIsLeft_isNotKeptWaiting() {
        val store = store()
        val source = source()
        val vm = startedWith(store, source)
        val gate = CompletableDeferred<Unit>()
        source.quoteGate = gate
        vm.openBuy()
        vm.typeTicker("MSFT")
        vm.onBuyTickerDone()
        assertTrue(vm.state.value.entryQuote!!.fetching)
        vm.closeBuy()
        gate.complete(Unit)
        assertEquals(null, vm.state.value.pendingQuote)
    }

    @Test
    fun theSave_neverWaitsForAQuote() {
        val store = store()
        val source = source()
        val vm = startedWith(store, source)
        source.quoteGate = CompletableDeferred()
        vm.openBuy()
        vm.typeTicker("AAPL")
        vm.onBuyTickerDone()
        assertTrue(vm.state.value.entryQuote!!.fetching)
        vm.fillTheRest()
        vm.reviewBuy()
        assertEquals(Screen.BUY_REVIEW, vm.state.value.screen)
        vm.confirmBuy()
        assertEquals(1, store.savedBuys.size)
        assertEquals(Screen.TABS, vm.state.value.screen)
    }

    @Test
    fun aBuyFromAHolding_isQuotedAtOnce() {
        val source = source()
        val vm = startedWith(source = source)
        vm.openPortfolio("p1")
        vm.openHolding("AAPL")
        vm.buyFromHolding()
        assertEquals(Screen.BUY, vm.state.value.screen)
        assertEquals(listOf("AAPL"), source.quoted)
        assertEquals(EntryQuote("AAPL", aaplFresh), vm.state.value.entryQuote)
    }

    @Test
    fun theSellScreen_quotesItsTicker_whenItIsPicked() {
        val source = source()
        val vm = startedWith(source = source)
        vm.openBuySellMenu()
        vm.chooseSell()
        assertEquals(Screen.SELL, vm.state.value.screen)
        assertEquals("the first held ticker is picked when the screen opens", listOf("AAPL"), source.quoted)
        vm.onSellTickerChange("KO")
        assertEquals(listOf("AAPL", "KO"), source.quoted)
        assertEquals("KO", vm.state.value.entryQuote!!.ticker)
        assertFalse(vm.state.value.entryQuote!!.fetching)
    }

    // CR2, step 4: the quote line reaches the state on each screen that draws it, and on no other.
    @Test
    fun theQuoteLine_reachesTheBuySellAndReviewScreens_only() {
        val vm = startedWith()
        assertEquals(null, vm.state.value.quoteLine)
        vm.openBuy()
        vm.typeTicker("AAPL")
        assertEquals("no line before the ticker is filled in", null, vm.state.value.quoteLine)
        vm.onBuyTickerDone()
        assertEquals("$160.00", vm.state.value.quoteLine!!.price)
        assertEquals("+$2.00", vm.state.value.quoteLine!!.change)
        assertEquals("$161.20", vm.state.value.quoteLine!!.high)
        vm.onBuyTickerChange("AAP")
        assertEquals("a changed ticker shows no line of the old one", null, vm.state.value.quoteLine)
        vm.onBuyTickerChange("AAPL")
        vm.fillTheRest()
        vm.reviewBuy()
        assertEquals(Screen.BUY_REVIEW, vm.state.value.screen)
        assertEquals("$160.00", vm.state.value.quoteLine!!.price)
        vm.backToBuy()
        vm.closeBuy()
        assertEquals(null, vm.state.value.quoteLine)
        vm.openBuySellMenu()
        vm.chooseSell()
        assertEquals("$160.00", vm.state.value.quoteLine!!.price)
    }

    @Test
    fun reverseAndReenter_ofABuy_isQuotedAtOnce() {
        val source = source()
        val vm = startedWith(source = source)
        vm.openTransaction("b1")
        vm.openReenter()
        assertEquals(Screen.BUY, vm.state.value.screen)
        assertEquals(emptyList<String>(), source.asked)
        assertEquals(listOf("AAPL"), source.quoted)
        assertEquals(EntryQuote("AAPL", aaplFresh), vm.state.value.entryQuote)
    }
}
