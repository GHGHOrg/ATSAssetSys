package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.AmountError
import app.ghghorg.atsassets.core.AutoLock
import app.ghghorg.atsassets.core.BackupRecords
import app.ghghorg.atsassets.core.BackupReminder
import app.ghghorg.atsassets.core.BackupState
import app.ghghorg.atsassets.core.CashDirection
import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashEntryRefusal
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.ClassList
import app.ghghorg.atsassets.core.ClassLists
import app.ghghorg.atsassets.core.ClassOverride
import app.ghghorg.atsassets.core.Classification
import app.ghghorg.atsassets.core.DailyClose
import app.ghghorg.atsassets.core.HiddenHolding
import app.ghghorg.atsassets.core.HistoryAnswer
import app.ghghorg.atsassets.core.HistoryRequest
import app.ghghorg.atsassets.core.HistorySource
import app.ghghorg.atsassets.core.HoldingsOrder
import app.ghghorg.atsassets.core.Instrument
import app.ghghorg.atsassets.core.KeyCheck
import app.ghghorg.atsassets.core.ListResult
import app.ghghorg.atsassets.core.ListUsers
import app.ghghorg.atsassets.core.Lookup
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.PortfolioRefusal
import app.ghghorg.atsassets.core.PortfolioRemoval
import app.ghghorg.atsassets.core.Price
import app.ghghorg.atsassets.core.PriceSource
import app.ghghorg.atsassets.core.ProfileAnswer
import app.ghghorg.atsassets.core.Quote
import app.ghghorg.atsassets.core.RecordStore
import app.ghghorg.atsassets.core.RestoreAbandonedException
import app.ghghorg.atsassets.core.SourceProfile
import app.ghghorg.atsassets.core.Tab
import app.ghghorg.atsassets.core.TabOrder
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.UnreadableDataException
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
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadWithNoEntriesShowsOverallWithNoData() {
        val vm = started(FakeStore())
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertFalse(state.holdsData)
        assertEquals(0L, state.netWorthCents)
    }

    @Test
    fun loadWithOpeningBalanceShowsNetWorth() {
        val vm = started(FakeStore(stored = listOf(opening())))
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertTrue(state.holdsData)
        assertEquals(1_000_000L, state.netWorthCents)
    }

    @Test
    fun futureDatedOpeningBalanceHoldsDataButNetWorthIsZero() {
        val vm = started(FakeStore(stored = listOf(opening(date = "2026-12-01"))))
        val state = vm.state.value
        assertTrue(state.holdsData)
        assertEquals(0L, state.netWorthCents)
    }

    @Test
    fun unreadableDataShowsTheUnreadableScreen() {
        val vm = started(FakeStore(loadError = UnreadableDataException("unreadable")))
        assertEquals(Screen.UNREADABLE, vm.state.value.screen)
        assertFalse(vm.state.value.holdsData)
    }

    @Test
    fun startTwiceCreatesAndLoadsTheStoreOnce() {
        val store = FakeStore()
        var created = 0
        val vm = AppViewModel(
            storeProvider = {
                created++
                store
            },
            clock = clockAt("2026-10-26T12:00:00Z"),
            newId = { "c1" },
            priceSource = FakeSource(),
            historySource = FakeHistory(),
            isOnline = { true },
        )
        vm.start()
        vm.start()
        assertEquals(1, created)
        assertEquals(1, store.loadCalls)
    }

    @Test
    fun defaultDateIsTodayInNewYorkNotInTokyo() {
        val vm = started(FakeStore(), clockAt("2026-03-01T02:00:00Z", ZoneId.of("Asia/Tokyo")))
        vm.openForm()
        assertEquals(Screen.FORM, vm.state.value.screen)
        assertEquals("2026-02-28", vm.state.value.form.dateText)
    }

    @Test
    fun refusedAmountsGiveTheirReasonAndKeepTheTypedText() {
        val cases = mapOf(
            "" to AmountError.EMPTY,
            "0" to AmountError.ZERO,
            "1.234" to AmountError.TOO_MANY_DECIMALS,
            "abc" to AmountError.BAD_FORMAT,
            "\$5" to AmountError.BAD_FORMAT,
            "1,000" to AmountError.BAD_FORMAT,
            "-5" to AmountError.BAD_FORMAT,
            ".5" to AmountError.BAD_FORMAT,
        )
        for ((text, expected) in cases) {
            val vm = started(FakeStore())
            vm.openForm()
            vm.onAmountChange(text)
            vm.review()
            val state = vm.state.value
            assertEquals("amount '$text'", expected, state.refusals.amount)
            assertEquals("screen for '$text'", Screen.FORM, state.screen)
            assertEquals("kept '$text'", text, state.form.amountText)
        }
    }

    @Test
    fun refusedDatesGiveTheirReasonAndKeepTheTypedText() {
        val cases = mapOf(
            "" to DateRefusal.EMPTY,
            "   " to DateRefusal.EMPTY,
            "2026-02-30" to DateRefusal.NOT_A_DATE,
            "10/05/2026" to DateRefusal.NOT_A_DATE,
        )
        for ((text, expected) in cases) {
            val vm = started(FakeStore())
            vm.openForm()
            vm.fill(date = text, amount = "100.00")
            vm.review()
            val state = vm.state.value
            assertEquals("date '$text'", expected, state.refusals.date)
            assertEquals("screen for '$text'", Screen.FORM, state.screen)
            assertEquals("kept '$text'", text, state.form.dateText)
        }
    }

    @Test
    fun aNoteWithALineBreakIsRefused() {
        val vm = started(FakeStore())
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "100.00", note = "a\nb")
        vm.review()
        assertTrue(vm.state.value.refusals.noteHasLineBreak)
        assertEquals(Screen.FORM, vm.state.value.screen)
    }

    @Test
    fun severalWrongFieldsAreAllReportedTogether() {
        val vm = started(FakeStore())
        vm.openForm()
        vm.fill(date = "nope", amount = "abc", note = "a\nb")
        vm.review()
        val refusals = vm.state.value.refusals
        assertEquals(AmountError.BAD_FORMAT, refusals.amount)
        assertEquals(DateRefusal.NOT_A_DATE, refusals.date)
        assertTrue(refusals.noteHasLineBreak)
        assertEquals(Screen.FORM, vm.state.value.screen)
    }

    @Test
    fun aValidFormGoesToReviewAndSavesNothing() {
        val store = FakeStore()
        val vm = started(store)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        assertEquals(Screen.REVIEW, vm.state.value.screen)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun backToEditKeepsTheTypedText() {
        val vm = started(FakeStore())
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00", note = "Start")
        vm.review()
        vm.backToEdit()
        assertEquals(Screen.FORM, vm.state.value.screen)
        assertEquals(FormState("2026-01-01", "10000.00", "Start"), vm.state.value.form)
    }

    @Test
    fun confirmSavesOneOpeningBalanceAndShowsOverall() {
        val store = FakeStore()
        val vm = started(store)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00", note = "Start")
        vm.review()
        vm.confirm()
        assertEquals(1, store.saved.size)
        val entry = store.saved.single().single()
        assertEquals("c1", entry.id)
        assertEquals(CashType.OPENING_BALANCE, entry.type)
        assertEquals(LocalDate.of(2026, 1, 1), entry.date)
        assertEquals(1_000_000L, entry.amountCents)
        assertEquals("Start", entry.note)
        assertEquals(1L, entry.enteredSeq)
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertEquals(1, state.entries.size)
        assertTrue(state.holdsData)
        assertEquals(1_000_000L, state.netWorthCents)
        assertEquals(FormState(), state.form)
    }

    // Replaced in 03 (step 4, your decision): the form opens as a deposit once the opening balance exists
    // (wireframe 10b marker 16), so a second one cannot be started. K1 still refuses it (OpeningBalanceTest).
    @Test
    fun withAnOpeningBalanceASecondOneCannotBeStarted() {
        val store = FakeStore(stored = listOf(opening()))
        val vm = started(store)
        vm.openForm()
        assertEquals(CashType.DEPOSIT, vm.state.value.form.type)
        vm.onTypeChange(CashType.OPENING_BALANCE)
        assertEquals(CashType.DEPOSIT, vm.state.value.form.type)
        vm.fill(date = "2026-01-01", amount = "500.00")
        vm.review()
        vm.confirm()
        val saved = store.saved.single().single()
        assertEquals(CashType.DEPOSIT, saved.type)
        assertEquals(1, vm.state.value.entries.count { it.type == CashType.OPENING_BALANCE })
    }

    @Test
    fun aFailedSaveStaysOnReviewAndChangesNothing() {
        val store = FakeStore(saveError = IllegalStateException("disk"))
        val vm = started(store)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        vm.confirm()
        val state = vm.state.value
        assertEquals(Screen.REVIEW, state.screen)
        assertEquals(SaveRefusal.SAVE_FAILED, state.refusals.save)
        assertTrue(state.entries.isEmpty())
        assertFalse(state.saving)
    }

    @Test
    fun anUnreadableStoreDuringSaveShowsTheUnreadableScreen() {
        val store = FakeStore(saveError = UnreadableDataException("unreadable"))
        val vm = started(store)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        // 22a: on the review before the save, so only the save can show the unreadable screen.
        assertEquals(Screen.REVIEW, vm.state.value.screen)
        vm.confirm()
        assertEquals(Screen.UNREADABLE, vm.state.value.screen)
    }

    @Test
    fun confirmTwiceQuicklySavesOnce() {
        val gate = CompletableDeferred<Unit>()
        val store = FakeStore(gate = gate)
        val vm = started(store)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        vm.confirm()
        vm.confirm()
        gate.complete(Unit)
        assertEquals(1, store.saved.size)
    }

    @Test
    fun confirmOutsideReviewDoesNothing() {
        val store = FakeStore()
        val vm = started(store)
        assertEquals(Screen.TABS, vm.state.value.screen)
        vm.confirm()
        assertTrue(store.saved.isEmpty())
        vm.openForm()
        assertEquals(Screen.FORM, vm.state.value.screen)
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.confirm()
        assertTrue(store.saved.isEmpty())
        assertEquals(Screen.FORM, vm.state.value.screen)
    }

    @Test
    fun closeFormReturnsToOverallAndKeepsTheText() {
        val vm = started(FakeStore())
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "abc", note = "Start")
        vm.review()
        assertEquals(AmountError.BAD_FORMAT, vm.state.value.refusals.amount)
        vm.closeForm()
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertEquals(FormState("2026-01-01", "abc", "Start"), state.form)
        assertEquals(Refusals(), state.refusals)
        vm.openForm()
        assertEquals(Screen.FORM, vm.state.value.screen)
        assertEquals(FormState("2026-01-01", "abc", "Start"), vm.state.value.form)
    }

    @Test
    fun closeFormOutsideTheFormDoesNothing() {
        val store = FakeStore()
        val vm = started(store)
        vm.closeForm()
        assertEquals(Screen.TABS, vm.state.value.screen)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        assertEquals(Screen.REVIEW, vm.state.value.screen)
        vm.closeForm()
        assertEquals(Screen.REVIEW, vm.state.value.screen)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun defaultTabOrderIsMoreCashPortfoliosOverall() {
        assertEquals(listOf(Tab.MORE, Tab.CASH, Tab.PORTFOLIOS, Tab.OVERALL), DEFAULT_TAB_ORDER)
    }

    @Test
    fun loadOpensOnTheOverallTab() {
        val state = started(FakeStore(stored = listOf(opening()))).state.value
        assertEquals(Screen.TABS, state.screen)
        assertEquals(Tab.OVERALL, state.tab)
    }

    @Test
    fun selectTabShowsThatTab() {
        val vm = started(FakeStore())
        for (tab in Tab.entries) {
            vm.selectTab(tab)
            assertEquals(Screen.TABS, vm.state.value.screen)
            assertEquals(tab, vm.state.value.tab)
        }
    }

    @Test
    fun theFormOpenedFromCashClosesBackToCash() {
        val vm = started(FakeStore())
        vm.selectTab(Tab.CASH)
        vm.openForm()
        assertEquals(Screen.FORM, vm.state.value.screen)
        vm.closeForm()
        assertEquals(Screen.TABS, vm.state.value.screen)
        assertEquals(Tab.CASH, vm.state.value.tab)
    }

    @Test
    fun confirmFromCashReturnsToCash() {
        val vm = started(FakeStore())
        vm.selectTab(Tab.CASH)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        vm.confirm()
        assertEquals(Screen.TABS, vm.state.value.screen)
        assertEquals(Tab.CASH, vm.state.value.tab)
    }

    @Test
    fun confirmFromOverallReturnsToOverall() {
        val vm = started(FakeStore())
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        vm.confirm()
        assertEquals(Tab.OVERALL, vm.state.value.tab)
    }

    @Test
    fun selectTabFromTheFormKeepsTheTypedTextAndClearsRefusals() {
        val vm = started(FakeStore())
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "abc", note = "Start")
        vm.review()
        vm.selectTab(Tab.MORE)
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertEquals(Tab.MORE, state.tab)
        assertEquals(FormState("2026-01-01", "abc", "Start"), state.form)
        assertEquals(Refusals(), state.refusals)
    }

    @Test
    fun selectTabFromTheReviewSavesNothingAndKeepsTheText() {
        val store = FakeStore()
        val vm = started(store)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00", note = "Start")
        vm.review()
        vm.selectTab(Tab.PORTFOLIOS)
        assertEquals(Screen.TABS, vm.state.value.screen)
        assertEquals(FormState("2026-01-01", "10000.00", "Start"), vm.state.value.form)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun backGoesToOverallOnlyFromTheOtherTabs() {
        val vm = started(FakeStore())
        for (tab in listOf(Tab.MORE, Tab.CASH, Tab.PORTFOLIOS)) {
            vm.selectTab(tab)
            assertTrue("back on $tab", vm.state.value.backGoesToOverall)
        }
        vm.selectTab(Tab.OVERALL)
        assertFalse(vm.state.value.backGoesToOverall)
        vm.selectTab(Tab.CASH)
        vm.openForm()
        assertFalse(vm.state.value.backGoesToOverall)
    }

    @Test
    fun unlockOnATabResetsToOverall() {
        val vm = started(FakeStore())
        vm.selectTab(Tab.CASH)
        vm.onUnlocked()
        assertEquals(Screen.TABS, vm.state.value.screen)
        assertEquals(Tab.OVERALL, vm.state.value.tab)
    }

    @Test
    fun unlockWithTheFormOpenKeepsTheFormAndItsTab() {
        val vm = started(FakeStore())
        vm.selectTab(Tab.CASH)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "12")
        vm.onUnlocked()
        assertEquals(Screen.FORM, vm.state.value.screen)
        assertEquals(Tab.CASH, vm.state.value.tab)
        assertEquals("12", vm.state.value.form.amountText)
        vm.review()
        vm.onUnlocked()
        assertEquals(Screen.REVIEW, vm.state.value.screen)
    }

    @Test
    fun selectTabIsIgnoredOnTheUnreadableScreen() {
        val vm = started(FakeStore(loadError = UnreadableDataException("unreadable")))
        vm.selectTab(Tab.CASH)
        assertEquals(Screen.UNREADABLE, vm.state.value.screen)
        assertEquals(Tab.OVERALL, vm.state.value.tab)
    }

    @Test
    fun cashTabWithNoEntriesShowsZeroNoRowsAndTheCashEntryButton() {
        val state = started(FakeStore()).state.value
        assertEquals(0L, state.cashBalanceCents)
        assertTrue(state.cashRows.isEmpty())
        assertEquals(CashType.OPENING_BALANCE, state.cashEntryType)
    }

    @Test
    fun cashTabAfterSavingShowsTheBalanceAndOneRowAndTheButtonOpensADeposit() {
        val vm = started(FakeStore())
        vm.selectTab(Tab.CASH)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        vm.confirm()
        val state = vm.state.value
        assertEquals(1_000_000L, state.cashBalanceCents)
        assertEquals(listOf("c1"), state.cashRows.map { it.entry.id })
        assertEquals(1_000_000L, state.cashRows.single().balanceAfterCents)
        assertEquals(CashType.DEPOSIT, state.cashEntryType)
    }

    @Test
    fun futureDatedOpeningBalanceCountsOnTheCashTabButNotInNetWorth() {
        val state = started(FakeStore(stored = listOf(opening(date = "2026-12-01")))).state.value
        assertEquals(1_000_000L, state.cashBalanceCents)
        assertEquals(0L, state.netWorthCents)
        assertEquals(CashType.DEPOSIT, state.cashEntryType)
    }

    @Test
    fun theFormIsTheOpeningBalanceUntilItExists() {
        val vm = started(FakeStore())
        vm.openForm()
        assertEquals(CashType.OPENING_BALANCE, vm.state.value.form.type)
    }

    @Test
    fun withAnOpeningBalanceTheFormOpensAsADeposit() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.selectTab(Tab.CASH)
        vm.openForm()
        assertEquals(CashType.DEPOSIT, vm.state.value.form.type)
    }

    // Narrowed in 04 (your decision, step 3): Adjustment and Interest/dividend can be chosen from 04
    // (theFourTypesCanBeChosen); the opening balance and trade lines stay ignored here.
    @Test
    fun theTypeChangesToWithdrawalAndBack_openingBalanceAndTradeAreIgnored() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.openForm()
        vm.onTypeChange(CashType.WITHDRAWAL)
        assertEquals(CashType.WITHDRAWAL, vm.state.value.form.type)
        for (other in listOf(CashType.OPENING_BALANCE, CashType.TRADE)) {
            vm.onTypeChange(other)
            assertEquals("$other", CashType.WITHDRAWAL, vm.state.value.form.type)
        }
        vm.onTypeChange(CashType.DEPOSIT)
        assertEquals(CashType.DEPOSIT, vm.state.value.form.type)
    }

    @Test
    fun theOpeningBalanceTypeCannotBeChanged() {
        val vm = started(FakeStore())
        vm.openForm()
        vm.onTypeChange(CashType.DEPOSIT)
        assertEquals(CashType.OPENING_BALANCE, vm.state.value.form.type)
    }

    @Test
    fun aDepositIsSavedPositiveWithTheNextSeqAndReturnsToCash() {
        val store = FakeStore(stored = listOf(opening()))
        val vm = started(store)
        vm.selectTab(Tab.CASH)
        vm.openForm()
        vm.fill(date = "2026-01-05", amount = "500.00", note = "Pay")
        vm.review()
        assertEquals(Screen.REVIEW, vm.state.value.screen)
        vm.confirm()
        val entry = store.saved.single().single()
        assertEquals(CashType.DEPOSIT, entry.type)
        assertEquals(50_000L, entry.amountCents)
        assertEquals(2L, entry.enteredSeq)
        assertEquals("Pay", entry.note)
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertEquals(Tab.CASH, state.tab)
        assertEquals(1_050_000L, state.cashBalanceCents)
        assertEquals(1_050_000L, state.netWorthCents)
    }

    @Test
    fun aWithdrawalIsSavedNegative() {
        val store = FakeStore(stored = listOf(opening()))
        val vm = started(store)
        vm.openForm()
        vm.onTypeChange(CashType.WITHDRAWAL)
        vm.fill(date = "2026-01-05", amount = "300.00")
        vm.review()
        vm.confirm()
        assertEquals(-30_000L, store.saved.single().single().amountCents)
        assertEquals(970_000L, vm.state.value.cashBalanceCents)
    }

    // Example C with a withdrawal in place of the buy (03 file, section 3).
    @Test
    fun exampleC_cashOnly_isRefusedAtReview_keepsTheTextAndSavesNothing() {
        val existing = listOf(opening(cents = 100_000L), withdrawal("2026-01-10", 80_000L, seq = 2L))
        val store = FakeStore(stored = existing)
        val vm = started(store)
        vm.openForm()
        vm.onTypeChange(CashType.WITHDRAWAL)
        vm.fill(date = "2026-01-05", amount = "300.00", note = "Rent")
        vm.review()
        val state = vm.state.value
        assertEquals(Screen.FORM, state.screen)
        assertEquals(CashEntryRefusal.NegativeCash(LocalDate.of(2026, 1, 10), 10_000L), state.refusals.cash)
        assertEquals(FormState("2026-01-05", "300.00", "Rent", CashType.WITHDRAWAL), state.form)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun aDateBeforeTheOpeningBalanceIsRefusedNamingIt() {
        val vm = started(FakeStore(stored = listOf(opening(date = "2026-01-10"))))
        vm.openForm()
        vm.fill(date = "2026-01-09", amount = "5.00")
        vm.review()
        assertEquals(CashEntryRefusal.BeforeOpeningBalance(LocalDate.of(2026, 1, 10)), vm.state.value.refusals.cash)
        assertEquals(Screen.FORM, vm.state.value.screen)
    }

    @Test
    fun aDepositWithSeveralWrongFieldsReportsThemTogether() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.openForm()
        vm.fill(date = "nope", amount = "abc", note = "a\nb")
        vm.review()
        val refusals = vm.state.value.refusals
        assertEquals(AmountError.BAD_FORMAT, refusals.amount)
        assertEquals(DateRefusal.NOT_A_DATE, refusals.date)
        assertTrue(refusals.noteHasLineBreak)
        assertEquals(null, refusals.cash)
        assertEquals(Screen.FORM, vm.state.value.screen)
    }

    @Test
    fun aLineBreakAndABlockedWithdrawalAreReportedTogether() {
        val vm = started(FakeStore(stored = listOf(opening(cents = 100_000L))))
        vm.openForm()
        vm.onTypeChange(CashType.WITHDRAWAL)
        vm.fill(date = "2026-01-05", amount = "2000.00", note = "a\nb")
        vm.review()
        val refusals = vm.state.value.refusals
        assertTrue(refusals.noteHasLineBreak)
        assertEquals(CashEntryRefusal.NegativeCash(LocalDate.of(2026, 1, 5), 100_000L), refusals.cash)
    }

    @Test
    fun aBalanceThatWouldBeTooLargeIsRefused() {
        val vm = started(FakeStore(stored = listOf(opening(cents = Long.MAX_VALUE - 10L))))
        vm.openForm()
        vm.fill(date = "2026-01-05", amount = "1.00")
        vm.review()
        assertEquals(CashEntryRefusal.TooLarge, vm.state.value.refusals.cash)
        assertEquals(Screen.FORM, vm.state.value.screen)
    }

    @Test
    fun editingTheDateOrAmountClearsTheCashRefusal() {
        val vm = started(FakeStore(stored = listOf(opening(date = "2026-01-10"))))
        vm.openForm()
        vm.fill(date = "2026-01-09", amount = "5.00")
        vm.review()
        vm.onDateChange("2026-01-11")
        assertEquals(null, vm.state.value.refusals.cash)
        vm.onDateChange("2026-01-09")
        vm.review()
        vm.onAmountChange("6.00")
        assertEquals(null, vm.state.value.refusals.cash)
    }

    // Iteration 04: interest/dividend and adjustment (04 decisions 1, 2 and 4).
    @Test
    fun theFourTypesCanBeChosen() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.openForm()
        for (type in listOf(CashType.INTEREST_DIVIDEND, CashType.ADJUSTMENT, CashType.WITHDRAWAL, CashType.DEPOSIT)) {
            vm.onTypeChange(type)
            assertEquals("$type", type, vm.state.value.form.type)
        }
    }

    @Test
    fun anAdjustmentStartsWithTheInDirection() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        assertEquals(CashDirection.IN, vm.state.value.form.direction)
    }

    @Test
    fun theDirectionIsKeptAcrossATypeSwitch() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.onDirectionChange(CashDirection.OUT)
        vm.onTypeChange(CashType.DEPOSIT)
        vm.onTypeChange(CashType.ADJUSTMENT)
        assertEquals(CashDirection.OUT, vm.state.value.form.direction)
    }

    @Test
    fun theTypeAdjustmentIsKeptWhenTheFormIsClosedAndOpenedAgain() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.closeForm()
        vm.openForm()
        assertEquals(CashType.ADJUSTMENT, vm.state.value.form.type)
    }

    @Test
    fun interestDividendIsSavedPositive() {
        val store = FakeStore(stored = listOf(opening()))
        val vm = started(store)
        vm.openForm()
        vm.onTypeChange(CashType.INTEREST_DIVIDEND)
        vm.fill(date = "2026-01-05", amount = "12.34")
        vm.review()
        vm.confirm()
        val entry = store.saved.single().single()
        assertEquals(CashType.INTEREST_DIVIDEND, entry.type)
        assertEquals(1_234L, entry.amountCents)
    }

    @Test
    fun anAdjustmentInIsSavedPositiveWithItsNote() {
        val store = FakeStore(stored = listOf(opening()))
        val vm = started(store)
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.fill(date = "2026-01-05", amount = "20.00", note = "Match broker balance")
        vm.review()
        vm.confirm()
        val entry = store.saved.single().single()
        assertEquals(CashType.ADJUSTMENT, entry.type)
        assertEquals(2_000L, entry.amountCents)
        assertEquals("Match broker balance", entry.note)
    }

    @Test
    fun anAdjustmentOutIsSavedNegative() {
        val store = FakeStore(stored = listOf(opening()))
        val vm = started(store)
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.onDirectionChange(CashDirection.OUT)
        vm.fill(date = "2026-01-05", amount = "5.00", note = "Fee")
        vm.review()
        vm.confirm()
        assertEquals(-500L, store.saved.single().single().amountCents)
        assertEquals(999_500L, vm.state.value.cashBalanceCents)
    }

    @Test
    fun aLeftOverOutDirectionDoesNotFlipADeposit() {
        val store = FakeStore(stored = listOf(opening()))
        val vm = started(store)
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.onDirectionChange(CashDirection.OUT)
        vm.onTypeChange(CashType.DEPOSIT)
        vm.fill(date = "2026-01-05", amount = "5.00")
        vm.review()
        vm.confirm()
        assertEquals(500L, store.saved.single().single().amountCents)
    }

    @Test
    fun anAdjustmentWithoutANoteIsRefused_keepsTheTextAndSavesNothing() {
        val store = FakeStore(stored = listOf(opening()))
        val vm = started(store)
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.fill(date = "2026-01-05", amount = "20.00", note = "   ")
        vm.review()
        val state = vm.state.value
        assertTrue(state.refusals.noteRequired)
        assertEquals(Screen.FORM, state.screen)
        assertEquals("   ", state.form.noteText)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun noteRequiredIsReportedTogetherWithTheAmountAndDate() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.fill(date = "nope", amount = "abc", note = "")
        vm.review()
        val refusals = vm.state.value.refusals
        assertEquals(AmountError.BAD_FORMAT, refusals.amount)
        assertEquals(DateRefusal.NOT_A_DATE, refusals.date)
        assertTrue(refusals.noteRequired)
    }

    @Test
    fun editingTheNoteClearsNoteRequired() {
        val vm = started(FakeStore(stored = listOf(opening())))
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.fill(date = "2026-01-05", amount = "20.00", note = "")
        vm.review()
        vm.onNoteChange("Fix")
        assertFalse(vm.state.value.refusals.noteRequired)
    }

    @Test
    fun anOutgoingAdjustmentThatOverdrawsIsRefused() {
        val vm = started(FakeStore(stored = listOf(opening(cents = 100_000L))))
        vm.openForm()
        vm.onTypeChange(CashType.ADJUSTMENT)
        vm.onDirectionChange(CashDirection.OUT)
        vm.fill(date = "2026-01-05", amount = "2000.00", note = "Fix")
        vm.review()
        assertEquals(CashEntryRefusal.NegativeCash(LocalDate.of(2026, 1, 5), 100_000L), vm.state.value.refusals.cash)
    }

    // Iteration 05: the cash entry detail and the reversal (spec 4.6; 05 decisions 1 and 4).
    private fun withDeposit(): AppViewModel {
        val vm = started(FakeStore(stored = listOf(opening(), deposit("2026-01-05", 50_000L, seq = 2L))))
        vm.selectTab(Tab.CASH)
        return vm
    }

    @Test
    fun openDetailShowsTheEntryAndOffersReverse() {
        val vm = withDeposit()
        vm.openDetail("d2")
        val state = vm.state.value
        assertEquals(Screen.DETAIL, state.screen)
        assertEquals("d2", state.detailEntry?.id)
        assertTrue(state.reverseOffered)
        assertEquals(null, state.detailReversedBy)
        assertEquals(null, state.detailReverses)
    }

    // 44a step 8 group (d) part 2, CR2's wiring test (open item 48): the detail, the form and the review draw from the
    // state's models, which follow the entry shown and the text typed.
    @Test
    fun theDetailFormAndReview_drawFromTheStatesModels() {
        val vm = withDeposit()
        vm.openDetail("d2")
        val detail = vm.state.value.cashDetailModel!!
        assertEquals(CashDetailTitle.Entry(CashType.DEPOSIT), detail.title)
        assertEquals(CashEntryShown(CashType.DEPOSIT, "2026-01-05", 50_000L), detail.entry)
        assertEquals(CashDetailStatus.NotReversed, detail.status)
        assertTrue(detail.reverseOffered)
        vm.closeDetail()
        vm.openForm()
        assertEquals(CashFormTitle.ENTRY, vm.state.value.cashFormModel.title)
        vm.fill(date = "2026-01-06", amount = "300.00", note = "")
        assertEquals(CashReviews.of(vm.state.value.form), vm.state.value.cashReviewModel)
    }

    @Test
    fun theOpeningBalanceDetailDoesNotOfferReverse() {
        val vm = withDeposit()
        vm.openDetail("o1")
        assertEquals(Screen.DETAIL, vm.state.value.screen)
        assertFalse(vm.state.value.reverseOffered)
    }

    @Test
    fun openDetailWithAnUnknownIdIsIgnored() {
        val vm = withDeposit()
        vm.openDetail("nope")
        assertEquals(Screen.TABS, vm.state.value.screen)
    }

    @Test
    fun closeDetailReturnsToCash() {
        val vm = withDeposit()
        vm.openDetail("d2")
        vm.closeDetail()
        assertEquals(Screen.TABS, vm.state.value.screen)
        assertEquals(Tab.CASH, vm.state.value.tab)
    }

    @Test
    fun openReversalStartsWithTheOriginalDateAndTheGivenNote() {
        val vm = withDeposit()
        vm.openDetail("d2")
        vm.openReversal("Reversal of the deposit of 2026-01-05 ET")
        val state = vm.state.value
        assertEquals(Screen.REVERSAL, state.screen)
        assertEquals(ReversalForm("2026-01-05", "Reversal of the deposit of 2026-01-05 ET"), state.reversal)
    }

    @Test
    fun openReversalIsIgnoredWhenReverseIsNotOffered() {
        val vm = withDeposit()
        vm.openDetail("o1")
        vm.openReversal("x")
        assertEquals(Screen.DETAIL, vm.state.value.screen)
    }

    @Test
    fun confirmReversalSavesTheOppositeAdjustmentAndReturnsToTheOriginalsDetail() {
        val store = FakeStore(stored = listOf(opening(), deposit("2026-01-05", 50_000L, seq = 2L)))
        val vm = started(store)
        vm.selectTab(Tab.CASH)
        vm.openDetail("d2")
        vm.openReversal("Reversal of the deposit of 2026-01-05 ET")
        vm.confirmReversal()
        val saved = store.saved.single().single()
        assertEquals(CashType.ADJUSTMENT, saved.type)
        assertEquals(-50_000L, saved.amountCents)
        assertEquals("d2", saved.reversesId)
        assertEquals("Reversal of the deposit of 2026-01-05 ET", saved.note)
        val state = vm.state.value
        assertEquals(Screen.DETAIL, state.screen)
        assertEquals("d2", state.detailEntry?.id)
        assertEquals("c1", state.detailReversedBy?.id)
        assertFalse(state.reverseOffered)
        assertEquals(1_000_000L, state.cashBalanceCents)
        assertEquals(ReversalForm(), state.reversal)
    }

    @Test
    fun theReversalsDetailLinksToTheOriginalAndOffersNoReverse() {
        val vm = withDeposit()
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.confirmReversal()
        vm.openDetail("c1")
        val state = vm.state.value
        assertEquals("d2", state.detailReverses?.id)
        assertFalse(state.reverseOffered)
    }

    @Test
    fun aReversalDatedBeforeTheOriginalIsRefused_keepsTheTextAndSavesNothing() {
        val store = FakeStore(stored = listOf(opening(), deposit("2026-01-05", 50_000L, seq = 2L)))
        val vm = started(store)
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.onReversalDateChange("2026-01-04")
        vm.confirmReversal()
        val state = vm.state.value
        assertEquals(Screen.REVERSAL, state.screen)
        assertEquals(CashEntryRefusal.BeforeOriginal(LocalDate.of(2026, 1, 5)), state.refusals.cash)
        assertEquals(ReversalForm("2026-01-04", "Reversal"), state.reversal)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun aBlankReversalNoteIsRefused() {
        val vm = withDeposit()
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.onReversalNoteChange("  ")
        vm.confirmReversal()
        assertTrue(vm.state.value.refusals.noteRequired)
        assertEquals(Screen.REVERSAL, vm.state.value.screen)
    }

    @Test
    fun aBadReversalDateAndALineBreakAreReportedTogether() {
        val vm = withDeposit()
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.onReversalDateChange("nope")
        vm.onReversalNoteChange("a\nb")
        vm.confirmReversal()
        val refusals = vm.state.value.refusals
        assertEquals(DateRefusal.NOT_A_DATE, refusals.date)
        assertTrue(refusals.noteHasLineBreak)
        assertEquals(null, refusals.cash)
    }

    // Defect found in 05 phone check 5: a blank note hid the date refusal, because K1 stops at the note.
    @Test
    fun aReversalDateBeforeTheOriginalAndABlankNoteAreReportedTogether() {
        val vm = withDeposit()
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.onReversalDateChange("2026-01-04")
        vm.onReversalNoteChange("")
        vm.confirmReversal()
        val refusals = vm.state.value.refusals
        assertTrue(refusals.noteRequired)
        assertEquals(CashEntryRefusal.BeforeOriginal(LocalDate.of(2026, 1, 5)), refusals.cash)
    }

    @Test
    fun aReversalThatMakesCashNegativeAndABlankNoteAreReportedTogether() {
        val stored =
            listOf(
                opening(cents = 100_000L),
                deposit("2026-01-05", 50_000L, seq = 2L),
                withdrawal("2026-01-06", 50_000L, seq = 3L),
                withdrawal("2026-01-10", 80_000L, seq = 4L),
            )
        val vm = started(FakeStore(stored = stored))
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.onReversalNoteChange("  ")
        vm.confirmReversal()
        val refusals = vm.state.value.refusals
        assertTrue(refusals.noteRequired)
        assertEquals(CashEntryRefusal.NegativeCash(LocalDate.of(2026, 1, 10), 30_000L), refusals.cash)
    }

    @Test
    fun aReversalThatMakesLaterCashNegativeIsRefused() {
        val stored =
            listOf(
                opening(cents = 100_000L),
                deposit("2026-01-05", 50_000L, seq = 2L),
                withdrawal("2026-01-06", 50_000L, seq = 3L),
                withdrawal("2026-01-10", 80_000L, seq = 4L),
            )
        val vm = started(FakeStore(stored = stored))
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.confirmReversal()
        assertEquals(CashEntryRefusal.NegativeCash(LocalDate.of(2026, 1, 10), 30_000L), vm.state.value.refusals.cash)
    }

    @Test
    fun cancelReversalReturnsToTheDetailAndSavesNothing() {
        val store = FakeStore(stored = listOf(opening(), deposit("2026-01-05", 50_000L, seq = 2L)))
        val vm = started(store)
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.cancelReversal()
        assertEquals(Screen.DETAIL, vm.state.value.screen)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun editingTheReversalDateOrNoteClearsItsRefusals() {
        val vm = withDeposit()
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.onReversalDateChange("2026-01-04")
        vm.confirmReversal()
        vm.onReversalDateChange("2026-01-06")
        assertEquals(null, vm.state.value.refusals.cash)
        vm.onReversalNoteChange("")
        vm.confirmReversal()
        vm.onReversalNoteChange("Fix")
        assertFalse(vm.state.value.refusals.noteRequired)
    }

    @Test
    fun theBarWorksFromTheDetailAndTheReversal() {
        val vm = withDeposit()
        vm.openDetail("d2")
        vm.selectTab(Tab.OVERALL)
        assertEquals(Screen.TABS, vm.state.value.screen)
        vm.selectTab(Tab.CASH)
        vm.openDetail("d2")
        vm.openReversal("Reversal")
        vm.selectTab(Tab.MORE)
        assertEquals(Screen.TABS, vm.state.value.screen)
        assertEquals(Tab.MORE, vm.state.value.tab)
    }

    // Iteration 06: the Cash list filters (view 7; 06 decisions 1 to 4).
    private fun withFourEntries(): AppViewModel {
        val stored =
            listOf(
                opening(),
                deposit("2026-01-05", 50_000L, seq = 2L),
                withdrawal("2026-01-06", 30_000L, seq = 3L),
                deposit("2026-01-10", 5_000L, seq = 4L),
            )
        val vm = started(FakeStore(stored = stored))
        vm.selectTab(Tab.CASH)
        return vm
    }

    private fun AppViewModel.shownIds(): List<String> = state.value.cashFilteredRows.map { it.entry.id }

    @Test
    fun withNoFilterEveryRowIsShownAndNoFilterIsActive() {
        val vm = withFourEntries()
        assertFalse(vm.state.value.filterActive)
        assertEquals(vm.state.value.cashRows, vm.state.value.cashFilteredRows)
    }

    @Test
    fun fromAndToNarrowTheRows() {
        val vm = withFourEntries()
        vm.onFilterFromChange("20260105")
        vm.onFilterToChange("20260106")
        assertTrue(vm.state.value.filterActive)
        assertEquals(listOf("w3", "d2"), vm.shownIds())
    }

    @Test
    fun aTypeChipNarrowsTheRows_andKeepsTheRealBalances() {
        val vm = withFourEntries()
        vm.onFilterTypeChange(CashType.DEPOSIT)
        assertEquals(listOf("d4", "d2"), vm.shownIds())
        assertEquals(listOf(1_025_000L, 1_050_000L), vm.state.value.cashFilteredRows.map { it.balanceAfterCents })
    }

    @Test
    fun allClearsTheChip_andOtherTypesAreIgnored() {
        val vm = withFourEntries()
        vm.onFilterTypeChange(CashType.WITHDRAWAL)
        vm.onFilterTypeChange(CashType.OPENING_BALANCE)
        vm.onFilterTypeChange(CashType.TRADE)
        assertEquals(CashType.WITHDRAWAL, vm.state.value.cashFilterForm.type)
        vm.onFilterTypeChange(null)
        assertEquals(null, vm.state.value.cashFilterForm.type)
        assertFalse(vm.state.value.filterActive)
    }

    @Test
    fun anIncompleteDateIsIgnoredWithoutAMessage() {
        val vm = withFourEntries()
        vm.onFilterFromChange("202601")
        assertEquals(null, vm.state.value.filterFromRefusal)
        assertFalse(vm.state.value.filterActive)
        assertEquals(4, vm.state.value.cashFilteredRows.size)
    }

    @Test
    fun aFullLengthDateThatIsNotADateShowsTheMessageAndIsIgnored() {
        val vm = withFourEntries()
        vm.onFilterFromChange("20261301")
        vm.onFilterToChange("20260230")
        assertEquals(DateRefusal.NOT_A_DATE, vm.state.value.filterFromRefusal)
        assertEquals(DateRefusal.NOT_A_DATE, vm.state.value.filterToRefusal)
        assertFalse(vm.state.value.filterActive)
        assertEquals(4, vm.state.value.cashFilteredRows.size)
    }

    // 29 step 8 (decision 4; the 29 file, 13.3) replaces 06's expectation "From after To shows no rows", which asserted the
    // defect: To before From now shows its line and counts as no bound, so the list shows from From on.
    @Test
    fun fromAfterTo_refusesTo_andShowsFromFromOn() {
        val vm = withFourEntries()
        vm.onFilterFromChange("20260108")
        vm.onFilterToChange("20260105")
        assertTrue(vm.state.value.filterActive)
        assertEquals(null, vm.state.value.filterFromRefusal)
        assertEquals(DateRefusal.BEFORE_FROM, vm.state.value.filterToRefusal)
        assertEquals(listOf("d4"), vm.shownIds())
    }

    @Test
    fun clearFiltersResetsTheDatesAndTheChip() {
        val vm = withFourEntries()
        vm.onFilterFromChange("20260105")
        vm.onFilterToChange("20260106")
        vm.onFilterTypeChange(CashType.DEPOSIT)
        vm.clearFilters()
        assertEquals(CashFilterForm(), vm.state.value.cashFilterForm)
        assertFalse(vm.state.value.filterActive)
        assertEquals(4, vm.state.value.cashFilteredRows.size)
    }

    // Iteration 06, after phone check 12 (your request): digits only, dashes shown by the field, an immediate error for
    // any other character (a change to 06 decision 1).
    @Test
    fun aNonDigitShowsTheDigitsMessageAtOnce_andIsNoBound() {
        val vm = withFourEntries()
        vm.onFilterFromChange("2")
        assertEquals(null, vm.state.value.filterFromRefusal)
        vm.onFilterFromChange("2a")
        assertEquals(DateRefusal.NOT_DIGITS, vm.state.value.filterFromRefusal)
        vm.onFilterToChange("2026-")
        assertEquals(DateRefusal.NOT_DIGITS, vm.state.value.filterToRefusal)
        assertFalse(vm.state.value.filterActive)
        assertEquals(4, vm.state.value.cashFilteredRows.size)
    }

    @Test
    fun fewerThanEightDigitsShowNoMessageAndAreNoBound() {
        val vm = withFourEntries()
        vm.onFilterFromChange("2026010")
        assertEquals(null, vm.state.value.filterFromRefusal)
        assertFalse(vm.state.value.filterActive)
    }

    @Test
    fun aNinthDigitIsNotAccepted() {
        val vm = withFourEntries()
        vm.onFilterFromChange("20260105")
        vm.onFilterFromChange("202601051")
        assertEquals("20260105", vm.state.value.cashFilterForm.fromText)
    }

    @Test
    fun aDatePastedWithDashesIsRefusedAsNotDigits() {
        val vm = withFourEntries()
        vm.onFilterFromChange("2026-01-05")
        assertEquals(DateRefusal.NOT_DIGITS, vm.state.value.filterFromRefusal)
        assertFalse(vm.state.value.filterActive)
    }

    @Test
    fun theFiltersLastAcrossATabSwitchTheDetailAndAnUnlock() {
        val vm = withFourEntries()
        vm.onFilterTypeChange(CashType.DEPOSIT)
        vm.selectTab(Tab.OVERALL)
        vm.selectTab(Tab.CASH)
        vm.openDetail("d2")
        vm.closeDetail()
        vm.onUnlocked()
        vm.selectTab(Tab.CASH)
        assertEquals(CashType.DEPOSIT, vm.state.value.cashFilterForm.type)
        assertEquals(listOf("d4", "d2"), vm.shownIds())
    }

    @Test
    fun selectTabIsIgnoredWhileSaving() {
        val gate = CompletableDeferred<Unit>()
        val store = FakeStore(gate = gate)
        val vm = started(store)
        vm.openForm()
        vm.fill(date = "2026-01-01", amount = "10000.00")
        vm.review()
        vm.confirm()
        vm.selectTab(Tab.MORE)
        assertEquals(Screen.REVIEW, vm.state.value.screen)
        gate.complete(Unit)
        assertEquals(Tab.OVERALL, vm.state.value.tab)
        assertEquals(1, store.saved.size)
    }

    // Iteration 07: create a portfolio (spec 4.7, wireframe 10d frames A and C).

    private fun withOpening(portfolios: List<Portfolio> = emptyList()): Pair<AppViewModel, FakeStore> {
        val store = FakeStore(stored = listOf(opening())).apply { storedPortfolios = portfolios }
        return started(store) to store
    }

    private val main = Portfolio(id = "p1", name = "Main", createdSeq = 1L)

    @Test
    fun thePortfoliosLoadAtStartInCreationOrder() {
        val second = Portfolio(id = "p2", name = "Second", createdSeq = 2L)
        val (vm, _) = withOpening(listOf(second, main))
        assertEquals(listOf(main, second), vm.state.value.portfolios)
    }

    @Test
    fun newPortfolioOpensAnEmptyDialogOverTheTab() {
        val (vm, _) = withOpening()
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolioDialog()
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertEquals(Tab.PORTFOLIOS, state.tab)
        assertEquals(PortfolioDialog(), state.portfolioDialog)
    }

    @Test
    fun createSavesThePortfolioClosesTheDialogAndKeepsTheTab() {
        val (vm, store) = withOpening()
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("  Main  ")
        vm.createPortfolio()
        val state = vm.state.value
        val saved = Portfolio(id = "c1", name = "Main", createdSeq = 1L)
        assertEquals(listOf(saved), store.savedPortfolios)
        assertEquals(listOf(saved), state.portfolios)
        assertEquals(null, state.portfolioDialog)
        assertEquals(Tab.OVERALL, state.tab)
        assertEquals(Screen.TABS, state.screen)
    }

    @Test
    fun aNewPortfolioIsListedLast() {
        val (vm, _) = withOpening(listOf(main))
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("投資信託")
        vm.createPortfolio()
        assertEquals(listOf("Main", "投資信託"), vm.state.value.portfolios.map { it.name })
    }

    @Test
    fun refusedNamesGiveTheirReasonKeepTheTextAndSaveNothing() {
        val cases = mapOf(
            "投資" to PortfolioRefusal.TooShort,
            "  ab  " to PortfolioRefusal.TooShort,
            "123" to PortfolioRefusal.NoLetter,
            "---" to PortfolioRefusal.NoLetter,
            " main " to PortfolioRefusal.Duplicate("Main"),
            "MAIN" to PortfolioRefusal.Duplicate("Main"),
        )
        for ((text, expected) in cases) {
            val (vm, store) = withOpening(listOf(main))
            vm.openPortfolioDialog()
            vm.onPortfolioNameChange(text)
            vm.createPortfolio()
            val dialog = vm.state.value.portfolioDialog
            assertEquals("refusal for '$text'", expected, dialog?.refusal)
            assertEquals("kept '$text'", text, dialog?.nameText)
            assertEquals("saved for '$text'", emptyList<Portfolio>(), store.savedPortfolios)
        }
    }

    @Test
    fun typingClearsTheRefusal() {
        val (vm, _) = withOpening()
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("ab")
        vm.createPortfolio()
        vm.onPortfolioNameChange("abc")
        assertEquals(PortfolioDialog(nameText = "abc"), vm.state.value.portfolioDialog)
    }

    // Decision 4: a line break, typed or pasted, becomes a space.
    @Test
    fun aLineBreakInTheNameBecomesASpace() {
        val (vm, _) = withOpening()
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("Main\nAccount\r\nTwo\rThree")
        assertEquals("Main Account Two Three", vm.state.value.portfolioDialog?.nameText)
    }

    @Test
    fun cancelClosesTheDialogAndSavesNothing() {
        val (vm, store) = withOpening()
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("Main")
        vm.cancelPortfolioDialog()
        assertEquals(null, vm.state.value.portfolioDialog)
        assertEquals(emptyList<Portfolio>(), store.savedPortfolios)
        vm.openPortfolioDialog()
        assertEquals(PortfolioDialog(), vm.state.value.portfolioDialog)
    }

    // Decision 3: unit tested here; the phone check is open item 33.
    @Test
    fun beforeTheOpeningBalanceNewPortfolioAsksForItInsteadOfTheDialog() {
        val vm = started(FakeStore())
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolioDialog()
        val state = vm.state.value
        assertEquals(null, state.portfolioDialog)
        assertTrue(state.portfolioNeedsOpeningBalance)
    }

    @Test
    fun theOpeningBalanceMessageGoesAwayOnATabSwitch() {
        val vm = started(FakeStore())
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolioDialog()
        vm.selectTab(Tab.OVERALL)
        assertFalse(vm.state.value.portfolioNeedsOpeningBalance)
    }

    @Test
    fun aFailedSaveKeepsTheDialogAndTheText() {
        val store = FakeStore(stored = listOf(opening()), saveError = IllegalStateException("disk"))
        val vm = started(store)
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("Main")
        vm.createPortfolio()
        val state = vm.state.value
        assertEquals(PortfolioDialog(nameText = "Main", save = SaveRefusal.SAVE_FAILED), state.portfolioDialog)
        assertEquals(emptyList<Portfolio>(), state.portfolios)
        assertFalse(state.saving)
    }

    @Test
    fun unreadableDataOnSaveShowsTheUnreadableScreen() {
        val store = FakeStore(stored = listOf(opening()), saveError = UnreadableDataException("unreadable"))
        val vm = started(store)
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("Main")
        // 22a: on Overall with the dialog open before the save, so only the save can show the unreadable screen.
        assertEquals(Screen.TABS, vm.state.value.screen)
        assertEquals("Main", vm.state.value.portfolioDialog?.nameText)
        vm.createPortfolio()
        assertEquals(Screen.UNREADABLE, vm.state.value.screen)
    }

    @Test
    fun createAndCancelAreIgnoredWhileSaving() {
        val gate = CompletableDeferred<Unit>()
        val store = FakeStore(stored = listOf(opening()), gate = gate)
        val vm = started(store)
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("Main")
        vm.createPortfolio()
        vm.createPortfolio()
        vm.cancelPortfolioDialog()
        assertTrue(vm.state.value.saving)
        gate.complete(Unit)
        assertEquals(1, store.savedPortfolios.size)
        assertEquals(null, vm.state.value.portfolioDialog)
    }

    @Test
    fun anUnlockKeepsTheOpenDialogAndItsTab() {
        val (vm, _) = withOpening()
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolioDialog()
        vm.onPortfolioNameChange("Ma")
        vm.onUnlocked()
        val state = vm.state.value
        assertEquals(Tab.PORTFOLIOS, state.tab)
        assertEquals("Ma", state.portfolioDialog?.nameText)
    }

    // Iteration 08: the portfolio screen and rename (spec 4.7, wireframes 3 frame B and 10d frame B).

    private val trust = Portfolio(id = "p2", name = "投資信託", createdSeq = 2L)

    private fun onMain(): Pair<AppViewModel, FakeStore> {
        val (vm, store) = withOpening(listOf(main, trust))
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolio("p1")
        return vm to store
    }

    private fun renamingMain(): Pair<AppViewModel, FakeStore> {
        val (vm, store) = onMain()
        vm.openPortfolioMenu()
        vm.openRename()
        return vm to store
    }

    @Test
    fun aRowOpensThePortfolioScreen() {
        val (vm, _) = onMain()
        val state = vm.state.value
        assertEquals(Screen.PORTFOLIO, state.screen)
        assertEquals(Tab.PORTFOLIOS, state.tab)
        assertEquals(main, state.shownPortfolio)
        assertFalse(state.portfolioMenuOpen)
    }

    @Test
    fun anUnknownPortfolioIsIgnored() {
        val (vm, _) = withOpening(listOf(main))
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolio("missing")
        assertEquals(Screen.TABS, vm.state.value.screen)
    }

    @Test
    fun backFromThePortfolioScreenGoesToTheList() {
        val (vm, _) = onMain()
        vm.closePortfolio()
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertEquals(Tab.PORTFOLIOS, state.tab)
        assertEquals(null, state.shownPortfolio)
    }

    @Test
    fun theMenuOpensAndCloses() {
        val (vm, _) = onMain()
        vm.openPortfolioMenu()
        assertTrue(vm.state.value.portfolioMenuOpen)
        vm.closePortfolioMenu()
        assertFalse(vm.state.value.portfolioMenuOpen)
        assertEquals(Screen.PORTFOLIO, vm.state.value.screen)
    }

    // Wireframe 10d frame B: the field starts with the current name.
    @Test
    fun renameClosesTheMenuAndOpensTheDialogWithTheCurrentName() {
        val (vm, _) = renamingMain()
        val state = vm.state.value
        assertFalse(state.portfolioMenuOpen)
        assertEquals(PortfolioDialog(nameText = "Main"), state.renameDialog)
    }

    @Test
    fun saveRenamesOnTheScreenAndInTheListInTheSamePlace() {
        val (vm, store) = renamingMain()
        vm.onRenameNameChange("  Main Account ")
        vm.saveRename()
        val state = vm.state.value
        assertEquals(listOf("p1" to "Main Account"), store.renames)
        assertEquals(listOf("Main Account", "投資信託"), state.portfolios.map { it.name })
        assertEquals("Main Account", state.shownPortfolio?.name)
        assertEquals(null, state.renameDialog)
        assertEquals(Screen.PORTFOLIO, state.screen)
        assertFalse(state.saving)
    }

    // Criterion 55: a change of case only is accepted on rename.
    @Test
    fun aChangeOfCaseOnlyIsSaved() {
        val (vm, store) = renamingMain()
        vm.onRenameNameChange("MAIN")
        vm.saveRename()
        assertEquals(listOf("p1" to "MAIN"), store.renames)
        assertEquals("MAIN", vm.state.value.shownPortfolio?.name)
    }

    // Wireframe 10d marker 4: saving the unchanged name closes the dialog and changes nothing.
    @Test
    fun theUnchangedNameClosesTheDialogWithNoWrite() {
        val (vm, store) = renamingMain()
        vm.onRenameNameChange(" Main ")
        vm.saveRename()
        assertEquals(null, vm.state.value.renameDialog)
        assertEquals(emptyList<Pair<String, String>>(), store.renames)
    }

    @Test
    fun refusedRenamesGiveTheirReasonKeepTheTextAndSaveNothing() {
        val cases = mapOf(
            "投資信託" to PortfolioRefusal.Duplicate("投資信託"),
            "投資" to PortfolioRefusal.TooShort,
            "  ab  " to PortfolioRefusal.TooShort,
            "123" to PortfolioRefusal.NoLetter,
            "---" to PortfolioRefusal.NoLetter,
        )
        for ((text, expected) in cases) {
            val (vm, store) = renamingMain()
            vm.onRenameNameChange(text)
            vm.saveRename()
            val dialog = vm.state.value.renameDialog
            assertEquals("refusal for '$text'", expected, dialog?.refusal)
            assertEquals("kept '$text'", text, dialog?.nameText)
            assertEquals("saved for '$text'", emptyList<Pair<String, String>>(), store.renames)
        }
    }

    @Test
    fun typingInRenameClearsTheRefusalAndALineBreakBecomesASpace() {
        val (vm, _) = renamingMain()
        vm.onRenameNameChange("ab")
        vm.saveRename()
        vm.onRenameNameChange("Main\nAccount")
        assertEquals(PortfolioDialog(nameText = "Main Account"), vm.state.value.renameDialog)
    }

    @Test
    fun cancelRenameClosesTheDialogAndSavesNothing() {
        val (vm, store) = renamingMain()
        vm.onRenameNameChange("Other")
        vm.cancelRename()
        val state = vm.state.value
        assertEquals(null, state.renameDialog)
        assertEquals("Main", state.shownPortfolio?.name)
        assertEquals(emptyList<Pair<String, String>>(), store.renames)
    }

    @Test
    fun aFailedRenameKeepsTheDialogAndTheText() {
        val store = FakeStore(stored = listOf(opening()), saveError = IllegalStateException("disk"))
        store.storedPortfolios = listOf(main)
        val vm = started(store)
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolio("p1")
        vm.openRename()
        vm.onRenameNameChange("Main Account")
        vm.saveRename()
        val state = vm.state.value
        assertEquals(PortfolioDialog(nameText = "Main Account", save = SaveRefusal.SAVE_FAILED), state.renameDialog)
        assertEquals("Main", state.shownPortfolio?.name)
        assertFalse(state.saving)
    }

    @Test
    fun unreadableDataOnRenameShowsTheUnreadableScreen() {
        val store = FakeStore(stored = listOf(opening()), saveError = UnreadableDataException("unreadable"))
        store.storedPortfolios = listOf(main)
        val vm = started(store)
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolio("p1")
        vm.openRename()
        vm.onRenameNameChange("Main Account")
        // 22a: on the portfolio with the dialog open before the save, so only the save can show the unreadable screen.
        assertEquals(Screen.PORTFOLIO, vm.state.value.screen)
        assertEquals("Main Account", vm.state.value.renameDialog?.nameText)
        vm.saveRename()
        assertEquals(Screen.UNREADABLE, vm.state.value.screen)
    }

    @Test
    fun saveCancelAndBackAreIgnoredWhileSavingARename() {
        val gate = CompletableDeferred<Unit>()
        val store = FakeStore(stored = listOf(opening()), gate = gate)
        store.storedPortfolios = listOf(main)
        val vm = started(store)
        vm.selectTab(Tab.PORTFOLIOS)
        vm.openPortfolio("p1")
        vm.openRename()
        vm.onRenameNameChange("Main Account")
        vm.saveRename()
        vm.saveRename()
        vm.cancelRename()
        vm.closePortfolio()
        assertTrue(vm.state.value.saving)
        assertEquals(Screen.PORTFOLIO, vm.state.value.screen)
        gate.complete(Unit)
        assertEquals(1, store.renames.size)
        assertEquals(null, vm.state.value.renameDialog)
    }

    @Test
    fun anUnlockKeepsThePortfolioScreenAndTheRenameDialog() {
        val (vm, _) = renamingMain()
        vm.onRenameNameChange("Mai")
        vm.onUnlocked()
        val state = vm.state.value
        assertEquals(Screen.PORTFOLIO, state.screen)
        assertEquals("Mai", state.renameDialog?.nameText)
    }

    @Test
    fun aTabFromThePortfolioScreenLeavesIt() {
        val (vm, _) = onMain()
        vm.openPortfolioMenu()
        vm.selectTab(Tab.CASH)
        val state = vm.state.value
        assertEquals(Screen.TABS, state.screen)
        assertEquals(Tab.CASH, state.tab)
        assertEquals(null, state.shownPortfolio)
        assertFalse(state.portfolioMenuOpen)
    }
}

internal fun clockAt(
    instant: String,
    zone: ZoneId = ZoneOffset.UTC,
): Clock = Clock.fixed(Instant.parse(instant), zone)

internal fun started(
    store: FakeStore,
    clock: Clock = clockAt("2026-10-26T12:00:00Z"),
    source: FakeSource = FakeSource(),
    online: () -> Boolean = { true },
    newId: () -> String = { "c1" },
    zone: ZoneId = ZoneOffset.UTC,
    backupDueAfter: Duration = BackupReminder.AFTER,
    history: FakeHistory = FakeHistory(),
): AppViewModel {
    val vm =
        AppViewModel(
            storeProvider = { store },
            clock = clock,
            newId = newId,
            priceSource = source,
            historySource = history,
            isOnline = online,
            deviceZone = { zone },
            backupDueAfter = backupDueAfter,
            // CR13 (51 step 11): the history fetch's pacing does not wait in a test.
            historyPause = {},
        )
    vm.start()
    return vm
}

/**
 * CR13 (51 step 11): a history source in memory, as Massive behaves: with no key in use it sends nothing and answers
 * NoKey; with one it answers [answers] by ticker (no closes when not given) and records each request; [check] answers a
 * key test, each tested key recorded; [gate] makes a request wait.
 */
internal class FakeHistory(
    var answers: Map<String, HistoryAnswer> = emptyMap(),
    var check: KeyCheck = KeyCheck.Accepted,
    var gate: CompletableDeferred<Unit>? = null,
) : HistorySource {
    override val name = "History stand-in"
    val usedKeys = mutableListOf<String?>()
    var keyInUse: String? = null
    val asked = mutableListOf<HistoryRequest>()
    val checked = mutableListOf<String>()

    override fun useKey(key: String?) {
        usedKeys.add(key)
        keyInUse = key
    }

    override fun earliest(today: LocalDate): LocalDate = today.minusYears(2)

    override suspend fun checkKey(key: String): KeyCheck {
        checked.add(key)
        return check
    }

    override suspend fun closes(
        ticker: String,
        from: LocalDate,
        to: LocalDate,
    ): HistoryAnswer {
        if (keyInUse.isNullOrEmpty()) return HistoryAnswer.NoKey
        asked.add(HistoryRequest(ticker, from, to))
        gate?.await()
        return answers[ticker] ?: HistoryAnswer.Closes(emptyList())
    }
}

/** A price source in memory: it answers [answer] and records each ticker asked; [gate] makes it wait. */
internal class FakeSource(
    var answer: Lookup = Lookup.NotFound,
    val gate: CompletableDeferred<Unit>? = null,
) : PriceSource {
    override val name: String = "Test source"

    override val backupName: String = "testsource"

    val asked = mutableListOf<String>()

    override suspend fun lookUp(ticker: String): Lookup {
        asked.add(ticker)
        gate?.await()
        return answer
    }

    // 16a: each ticker's quote (NoQuote when not set), the tickers asked in order, and [quoteGate] makes it wait.
    var quotes: Map<String, Quote> = emptyMap()
    val quoted = mutableListOf<String>()
    var quoteGate: CompletableDeferred<Unit>? = null

    override suspend fun quote(ticker: String): Quote {
        quoted.add(ticker)
        quotedWithKey.add(keyInUse)
        quoteGate?.await()
        return quotes[ticker] ?: Quote.NoQuote
    }

    // 23a: each ticker's profile answer (an empty answer, as for an ETF, when not set) and the tickers asked in order.
    var profiles: Map<String, ProfileAnswer> = emptyMap()
    val profiled = mutableListOf<String>()

    override suspend fun profile(ticker: String): ProfileAnswer {
        profiled.add(ticker)
        return profiles[ticker] ?: ProfileAnswer.Given(SourceProfile(null, null))
    }

    // 30: each key the source was given to use (null is none) with the one in force, each key tested in order, and the
    // test's answer; [keyGate] makes the test wait.
    var keyInUse: String? = null
    val usedKeys = mutableListOf<String?>()
    val quotedWithKey = mutableListOf<String?>()
    var keyCheck: KeyCheck = KeyCheck.Accepted
    val checkedKeys = mutableListOf<String>()
    var keyGate: CompletableDeferred<Unit>? = null

    override fun useKey(key: String?) {
        usedKeys.add(key)
        keyInUse = key
    }

    override suspend fun checkKey(key: String): KeyCheck {
        checkedKeys.add(key)
        keyGate?.await()
        return keyCheck
    }
}

private fun AppViewModel.fill(
    date: String,
    amount: String,
    note: String = "",
) {
    onDateChange(date)
    onAmountChange(amount)
    onNoteChange(note)
}

internal fun opening(
    date: String = "2026-01-01",
    cents: Long = 1_000_000L,
): CashEntry = CashEntry(
    id = "o1",
    date = LocalDate.parse(date),
    amountCents = cents,
    type = CashType.OPENING_BALANCE,
    note = "",
    enteredSeq = 1L,
)

private fun deposit(
    date: String,
    cents: Long,
    seq: Long,
): CashEntry = CashEntry(
    id = "d$seq",
    date = LocalDate.parse(date),
    amountCents = cents,
    type = CashType.DEPOSIT,
    note = "",
    enteredSeq = seq,
)

private fun withdrawal(
    date: String,
    cents: Long,
    seq: Long,
): CashEntry = CashEntry(
    id = "w$seq",
    date = LocalDate.parse(date),
    amountCents = -cents,
    type = CashType.WITHDRAWAL,
    note = "",
    enteredSeq = seq,
)

/** A store in memory. It records every save, and can fail or wait on demand. */
internal class FakeStore(
    var stored: List<CashEntry> = emptyList(),
    val loadError: Throwable? = null,
    val saveError: Throwable? = null,
    val gate: CompletableDeferred<Unit>? = null,
) : RecordStore {
    var loadCalls = 0
    val saved = mutableListOf<List<CashEntry>>()
    var storedPortfolios: List<Portfolio> = emptyList()
    val savedPortfolios = mutableListOf<Portfolio>()
    val renames = mutableListOf<Pair<String, String>>()

    override suspend fun loadCashEntries(): List<CashEntry> {
        loadCalls++
        loadError?.let { throw it }
        return stored
    }

    // 34: each restore as given, and an error that fails one. All or nothing, as the Room store: a failure changes
    // nothing; a success leaves exactly the file's records, the instruments without prices, no key and no backup.
    val replacements = mutableListOf<Pair<BackupRecords, List<Instrument>>>()
    var replaceError: Throwable? = null

    // A restore no longer wanted when its write would end ([stillWanted] false) is rolled back, as the Room store's.
    override suspend fun replaceAll(
        records: BackupRecords,
        instruments: List<Instrument>,
        stillWanted: () -> Boolean,
    ) {
        gate?.await()
        replaceError?.let { throw it }
        if (!stillWanted()) throw RestoreAbandonedException()
        replacements.add(records to instruments)
        stored = records.cashEntries
        storedPortfolios = records.portfolios
        storedTransactions = records.transactions
        storedHidden = records.hidden
        storedOverrides = records.overrides
        storedClassLists = records.lists
        storedAutoLock = records.autoLock
        storedTabOrder = records.tabOrder
        storedInstruments = instruments.map { Instrument(it.ticker, it.assetType, verified = true) }
        storedPriceKey = null
        storedBackupState = BackupState()
        // CR13 (51 step 10): the file's closes replace the kept ones, and the history key is deleted (section 8, step 7).
        storedCloses = records.closes
        storedHistoryKey = null
        // CR14 (52 step 2; section 8, step 7): the new settings row has no holdings sort order.
        storedHoldingsOrder = null
    }

    override suspend fun saveCashEntries(entries: List<CashEntry>) {
        gate?.await()
        saveError?.let { throw it }
        saved.add(entries)
        stored = stored + entries
    }

    override suspend fun loadPortfolios(): List<Portfolio> {
        loadError?.let { throw it }
        return storedPortfolios
    }

    override suspend fun savePortfolio(portfolio: Portfolio) {
        gate?.await()
        saveError?.let { throw it }
        savedPortfolios.add(portfolio)
        storedPortfolios = storedPortfolios + portfolio
    }

    override suspend fun renamePortfolio(
        id: String,
        name: String,
    ) {
        gate?.await()
        saveError?.let { throw it }
        renames.add(id to name)
        storedPortfolios = storedPortfolios.map { if (it.id == id) it.copy(name = name) else it }
    }

    // 29: each deletion as given, and an error that fails a deletion alone (as pricesSaveError, open item 54).
    val deletions = mutableListOf<PortfolioRemoval>()
    var deleteError: Throwable? = null

    /** All or nothing, as the Room store: a failure removes nothing. */
    override suspend fun deletePortfolio(removal: PortfolioRemoval) {
        gate?.await()
        deleteError?.let { throw it }
        deletions.add(removal)
        storedPortfolios = storedPortfolios.filter { it.id != removal.portfolioId }
        storedTransactions = storedTransactions.filter { it.id !in removal.transactionIds }
        stored = stored.filter { it.id !in removal.cashEntryIds }
        storedHidden = storedHidden - removal.hidden.toSet()
        storedOverrides = storedOverrides - removal.overrides.toSet()
    }

    var storedTransactions: List<Transaction> = emptyList()
    val savedBuys = mutableListOf<Pair<Transaction, CashEntry>>()
    var storedInstruments: List<Instrument> = emptyList()
    val savedInstruments = mutableListOf<Instrument>()

    override suspend fun loadTransactions(): List<Transaction> {
        loadError?.let { throw it }
        return storedTransactions
    }

    /** Both or neither, as the Room store: a failure saves nothing. */
    override suspend fun saveBuy(
        transaction: Transaction,
        cashLine: CashEntry,
        unhide: List<HiddenHolding>,
    ) {
        gate?.await()
        saveError?.let { throw it }
        savedBuys.add(transaction to cashLine)
        storedTransactions = storedTransactions + transaction
        stored = stored + cashLine
        storedHidden = storedHidden - unhide.toSet()
    }

    val savedSells = mutableListOf<Pair<Transaction, CashEntry>>()

    /** All or nothing, as the Room store: a failure saves nothing. */
    override suspend fun saveSell(
        transaction: Transaction,
        cashLine: CashEntry,
    ) {
        gate?.await()
        saveError?.let { throw it }
        savedSells.add(transaction to cashLine)
        storedTransactions = storedTransactions + transaction
        stored = stored + cashLine
    }

    val savedSplits = mutableListOf<Transaction>()

    override suspend fun saveSplit(transaction: Transaction) {
        gate?.await()
        saveError?.let { throw it }
        savedSplits.add(transaction)
        storedTransactions = storedTransactions + transaction
    }

    val savedReversals = mutableListOf<Pair<Transaction, CashEntry?>>()

    /** Both or neither, as the Room store: a failure saves nothing. */
    override suspend fun saveReversal(
        transaction: Transaction,
        cashLine: CashEntry?,
        unhide: List<HiddenHolding>,
    ) {
        gate?.await()
        saveError?.let { throw it }
        savedReversals.add(transaction to cashLine)
        storedTransactions = storedTransactions + transaction
        cashLine?.let { stored = stored + it }
        storedHidden = storedHidden - unhide.toSet()
    }

    val savedPairs = mutableListOf<List<Any>>()

    /** All or nothing, as the Room store: a failure saves nothing. */
    override suspend fun savePair(
        reversal: Transaction,
        reversalCashLine: CashEntry,
        replacement: Transaction,
        replacementCashLine: CashEntry,
        unhide: List<HiddenHolding>,
    ) {
        gate?.await()
        saveError?.let { throw it }
        savedPairs.add(listOf(reversal, reversalCashLine, replacement, replacementCashLine))
        storedTransactions = storedTransactions + reversal + replacement
        stored = stored + reversalCashLine + replacementCashLine
        storedHidden = storedHidden - unhide.toSet()
    }

    val savedSplitPairs = mutableListOf<Pair<Transaction, Transaction>>()

    /** Both or neither, as the Room store: a failure saves nothing. */
    override suspend fun saveSplitPair(
        reversal: Transaction,
        replacement: Transaction,
    ) {
        gate?.await()
        saveError?.let { throw it }
        savedSplitPairs.add(reversal to replacement)
        storedTransactions = storedTransactions + reversal + replacement
    }

    override suspend fun loadInstruments(): List<Instrument> {
        loadError?.let { throw it }
        return storedInstruments
    }

    override suspend fun saveInstrument(instrument: Instrument) {
        saveError?.let { throw it }
        savedInstruments.add(instrument)
        storedInstruments = storedInstruments.filter { it.ticker != instrument.ticker } + instrument
    }

    // 16a: each refresh's prices as saved, applied to the stored instruments as RoomRecordStore does.
    val savedPrices = mutableListOf<Pair<Map<String, Price>, Collection<String>>>()

    // 22a: the price save fails only by [pricesSaveError], not by [saveError], so a test of another save is not ended by the
    // price refresh at start (open item 54).
    var pricesSaveError: Throwable? = null

    // 23a: the profiles each save was given, as RoomRecordStore saves them; 25: the held tickers each save was given.
    val savedProfiles = mutableListOf<Map<String, SourceProfile>>()
    val savedHeld = mutableListOf<Collection<String>>()

    override suspend fun savePrices(
        fresh: Map<String, Price>,
        failed: Collection<String>,
        profiles: Map<String, SourceProfile>,
        held: Collection<String>,
    ) {
        pricesSaveError?.let { throw it }
        savedPrices.add(fresh to failed)
        savedProfiles.add(profiles)
        savedHeld.add(held)
        val saved = profiles.filterKeys { ticker -> storedInstruments.any { it.ticker == ticker } }
        storedInstruments =
            storedInstruments.map { instrument ->
                val priced =
                    when (instrument.ticker) {
                        in fresh -> instrument.copy(price = fresh.getValue(instrument.ticker).copy(stale = false))
                        in failed -> instrument.copy(price = instrument.price?.copy(stale = true))
                        else -> instrument
                    }
                saved[instrument.ticker]?.let { priced.copy(profile = it) } ?: priced
            }
        // 25 decision 4: then the stored profiles of the held tickers, as RoomRecordStore's profilesToAdd.
        val again =
            held.distinct().filter { it !in saved }.mapNotNull { ticker ->
                storedInstruments.firstOrNull { it.ticker == ticker }?.profile
            }
        storedClassLists = Classification.extended(storedClassLists, saved.values + again)
    }

    var storedHidden: List<HiddenHolding> = emptyList()

    override suspend fun loadHidden(): List<HiddenHolding> {
        loadError?.let { throw it }
        return storedHidden
    }

    override suspend fun hide(holding: HiddenHolding) {
        gate?.await()
        saveError?.let { throw it }
        check(holding !in storedHidden) { "already hidden" }
        storedHidden = storedHidden + holding
    }

    override suspend fun unhide(holding: HiddenHolding) {
        gate?.await()
        saveError?.let { throw it }
        check(holding in storedHidden) { "not hidden" }
        storedHidden = storedHidden - holding
    }

    // 20: null until a choice is saved; loading then gives the default, as RoomRecordStore does.
    var storedAutoLock: AutoLock? = null
    val savedAutoLocks = mutableListOf<AutoLock>()

    override suspend fun loadAutoLock(): AutoLock {
        loadError?.let { throw it }
        return storedAutoLock ?: AutoLock.EVERY_LEAVE
    }

    override suspend fun saveAutoLock(choice: AutoLock) {
        gate?.await()
        saveError?.let { throw it }
        savedAutoLocks.add(choice)
        storedAutoLock = choice
    }

    // 22: null until an order is saved; loading then gives the default, as RoomRecordStore does. [tabOrderSaveError]
    // fails this save alone, so the start's price refresh still saves.
    var storedTabOrder: TabOrder? = null
    val savedTabOrders = mutableListOf<TabOrder>()
    var tabOrderSaveError: Throwable? = null

    override suspend fun loadTabOrder(): TabOrder {
        loadError?.let { throw it }
        return storedTabOrder ?: TabOrder.DEFAULT
    }

    override suspend fun saveTabOrder(order: TabOrder) {
        gate?.await()
        (tabOrderSaveError ?: saveError)?.let { throw it }
        savedTabOrders.add(order)
        storedTabOrder = order
    }

    // 30: the price source's API key; each save as given (null is a clear). A key is stored from the start, as the tests
    // before 30 ran an app with a key; a test of an app without one sets null. [priceKeySaveError] fails this save alone,
    // so the start's price refresh still saves.
    var storedPriceKey: String? = "testkey1"
    val savedPriceKeys = mutableListOf<String?>()
    var priceKeySaveError: Throwable? = null

    override suspend fun loadPriceKey(): String? {
        loadError?.let { throw it }
        return storedPriceKey
    }

    override suspend fun savePriceKey(key: String?) {
        gate?.await()
        (priceKeySaveError ?: saveError)?.let { throw it }
        savedPriceKeys.add(key)
        storedPriceKey = key
    }

    // CR13 (51): the history key, none from the start; each save as given (null is a clear).
    var storedHistoryKey: String? = null
    val savedHistoryKeys = mutableListOf<String?>()

    override suspend fun loadHistoryKey(): String? {
        loadError?.let { throw it }
        return storedHistoryKey
    }

    override suspend fun saveHistoryKey(key: String?) {
        gate?.await()
        saveError?.let { throw it }
        savedHistoryKeys.add(key)
        storedHistoryKey = key
    }

    // CR14 (52 step 2): the holdings sort order, none from the start (ticker A to Z, as RoomRecordStore reads it); each
    // save as given. [holdingsOrderSaveError] (52 step 4) fails this save alone.
    var storedHoldingsOrder: HoldingsOrder? = null
    val savedHoldingsOrders = mutableListOf<HoldingsOrder>()
    var holdingsOrderSaveError: Throwable? = null

    override suspend fun loadHoldingsOrder(): HoldingsOrder {
        loadError?.let { throw it }
        return storedHoldingsOrder ?: HoldingsOrder.DEFAULT
    }

    override suspend fun saveHoldingsOrder(order: HoldingsOrder) {
        gate?.await()
        (holdingsOrderSaveError ?: saveError)?.let { throw it }
        savedHoldingsOrders.add(order)
        storedHoldingsOrder = order
    }

    // CR13 (51): the kept closes as the Room store keeps them: a close kept for its ticker and date is never changed;
    // read back by ticker, then date. [closesSaveError] fails these saves alone.
    var storedCloses: List<DailyClose> = emptyList()
    val savedCloses = mutableListOf<List<DailyClose>>()
    var closesSaveError: Throwable? = null

    override suspend fun loadCloses(): List<DailyClose> {
        loadError?.let { throw it }
        return storedCloses
    }

    override suspend fun saveCloses(closes: List<DailyClose>) {
        (closesSaveError ?: saveError)?.let { throw it }
        savedCloses.add(closes)
        val kept = storedCloses.map { it.ticker to it.date }.toSet()
        storedCloses = (storedCloses + closes.filter { (it.ticker to it.date) !in kept }).sortedWith(compareBy({ it.ticker }, { it.date }))
    }

    // 31: the backup state as the Room store keeps it, and each write of it in order ("started", then "ended" with the
    // moment or null). [backupSaveError] fails these saves alone; [backupEndError] only the save after the write.
    var storedBackupState: BackupState = BackupState()
    val backupSaves = mutableListOf<Pair<String, Instant?>>()
    var backupSaveError: Throwable? = null
    var backupEndError: Throwable? = null

    // 31, Deploy finding 1: fails only the save that would make a moment the last backup, not the mark's removal.
    var backupMomentError: Throwable? = null

    override suspend fun loadBackupState(): BackupState {
        loadError?.let { throw it }
        return storedBackupState
    }

    override suspend fun saveBackupStarted() {
        (backupSaveError ?: saveError)?.let { throw it }
        backupSaves.add("started" to null)
        storedBackupState = storedBackupState.copy(unfinished = true)
    }

    override suspend fun saveBackupEnded(completedAt: Instant?) {
        (backupEndError ?: backupSaveError ?: saveError)?.let { throw it }
        if (completedAt != null) backupMomentError?.let { throw it }
        backupSaves.add("ended" to completedAt)
        storedBackupState = BackupState(lastBackup = completedAt ?: storedBackupState.lastBackup, unfinished = false)
    }

    // 23a: the sector and geography lists, empty until a profile adds to them.
    var storedClassLists = ClassLists()

    override suspend fun loadClassLists(): ClassLists {
        loadError?.let { throw it }
        return storedClassLists
    }

    // 25: add, rename and delete by K10's rule, as RoomRecordStore's DAO does; listSaveError fails one of them alone.
    var listSaveError: Exception? = null

    override suspend fun addListValue(
        list: ClassList,
        name: String,
    ) {
        gate?.await()
        listSaveError?.let { throw it }
        val added =
            Classification.add(storedClassLists, list, name) as? ListResult.Added
                ?: throw IllegalArgumentException("The value was refused.")
        storedClassLists = added.lists
    }

    override suspend fun renameListValue(
        list: ClassList,
        from: String,
        to: String,
    ) {
        gate?.await()
        listSaveError?.let { throw it }
        val profiles = storedInstruments.mapNotNull { it.profile }
        val renamed =
            Classification.rename(storedClassLists, list, from, to, profiles) as? ListResult.Renamed
                ?: throw IllegalArgumentException("The new name was refused.")
        storedClassLists = renamed.lists
        storedOverrides = storedOverrides.map { if (it.list == list && it.value == renamed.from) it.copy(value = renamed.to) else it }
    }

    override suspend fun deleteListValue(
        list: ClassList,
        value: String,
        removed: List<ClassOverride>,
    ) {
        gate?.await()
        listSaveError?.let { throw it }
        val naming = storedOverrides.filter { it.list == list && it.value == value }
        require(naming.all { o -> removed.any { it.sameHolding(o) } }) { "The value is in use." }
        val users = ListUsers(overrides = storedOverrides)
        val deleted =
            Classification.delete(storedClassLists, list, value, users) as? ListResult.Deleted
                ?: throw IllegalArgumentException("The value was refused.")
        storedClassLists = deleted.lists
        storedOverrides = storedOverrides - naming.toSet()
    }

    // 24: the holdings' overrides, each value on its list as RoomRecordStore requires; overrideSaveError fails a save or a
    // clear alone.
    var storedOverrides: List<ClassOverride> = emptyList()
    var overrideSaveError: Exception? = null

    override suspend fun loadOverrides(): List<ClassOverride> {
        loadError?.let { throw it }
        return storedOverrides
    }

    override suspend fun saveOverride(override: ClassOverride) {
        gate?.await()
        overrideSaveError?.let { throw it }
        val value = requireNotNull(Classification.overrideValue(storedClassLists[override.list], override.value)) { "The value is not on its list." }
        storedOverrides = storedOverrides.filterNot { it.sameHolding(override) } + override.copy(value = value)
    }

    override suspend fun clearOverride(
        portfolioId: String,
        ticker: String,
        list: ClassList,
    ) {
        gate?.await()
        overrideSaveError?.let { throw it }
        storedOverrides = storedOverrides.filterNot { it.portfolioId == portfolioId && it.ticker == ticker && it.list == list }
    }

    private fun ClassOverride.sameHolding(other: ClassOverride): Boolean = portfolioId == other.portfolioId && ticker == other.ticker && list == other.list
}
