package app.ghghorg.atsassets

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.ghghorg.atsassets.core.AssetType
import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.DailyClose
import app.ghghorg.atsassets.core.Fraction
import app.ghghorg.atsassets.core.Instrument
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.Price
import app.ghghorg.atsassets.core.SellAllocation
import app.ghghorg.atsassets.core.Tab
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import app.ghghorg.atsassets.ui.AppState
import app.ghghorg.atsassets.ui.BottomBar
import app.ghghorg.atsassets.ui.ChartActions
import app.ghghorg.atsassets.ui.DEFAULT_TAB_ORDER
import app.ghghorg.atsassets.ui.NetWorthActions
import app.ghghorg.atsassets.ui.NetWorthScreen
import app.ghghorg.atsassets.ui.Screen
import app.ghghorg.atsassets.ui.theme.ATSAssetSystemTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/*
 * 51 step 13 (CR13; view 2; wireframe 02 markers 7 to 9; AC-61, AC-81): net worth over time and the month-end list on
 * screen. Example A (spec 4.8) at AAPL $160, with AC-75's closes as traded, today 2026-06-01: the chart opens on
 * 2026-03-01 to 2026-06-01 ($10,960.00 on Mar 1 at the $170 close, kept until today's $10,880.00 at $160).
 */

private fun chartText(
    id: Int,
    vararg args: Any,
): String = InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

private fun day(text: String): LocalDate = LocalDate.parse(text)

private fun close(
    date: String,
    value: String,
): DailyClose = DailyClose("AAPL", day(date), BigDecimal(value))

private val AC75_CLOSES =
    listOf(close("2026-01-02", "105"), close("2026-01-30", "140"), close("2026-02-01", "148"), close("2026-02-27", "160"), close("2026-03-01", "170"))

/**
 * Net Worth (Total) on Example A; [closes] the kept closes, [tapped] a marked day, [keySet] whether a history key is saved,
 * CR14 (52 step 7) [monthEndOpen] whether Month-end's list is open (collapsed, as the screen opens, unless a test reads its
 * rows, as after a tap on its heading).
 */
private fun chartState(
    closes: List<DailyClose> = AC75_CLOSES,
    tapped: LocalDate? = null,
    keySet: Boolean = true,
    monthEndOpen: Boolean = false,
): AppState {
    fun trade(
        id: String,
        type: TransactionType,
        date: String,
        quantity: String,
        cents: Long,
        seq: Long,
        allocations: List<SellAllocation> = emptyList(),
    ) = Transaction(id, "p1", "AAPL", type, day(date), seq, BigDecimal(quantity), cents, allocations = allocations)
    val b1 = trade("b1", TransactionType.BUY, "2026-01-02", "10", 100_000L, 2L)
    val b2 = trade("b2", TransactionType.BUY, "2026-02-01", "10", 150_000L, 3L)
    val s1 =
        trade(
            "s1",
            TransactionType.SELL,
            "2026-03-01",
            "12",
            210_000L,
            4L,
            listOf(SellAllocation("b1", Fraction.of(BigDecimal("10"))), SellAllocation("b2", Fraction.of(BigDecimal("2")))),
        )

    fun line(
        transaction: Transaction,
        cents: Long,
    ) = CashEntry("c-${transaction.id}", transaction.date, cents, CashType.TRADE, "", transaction.enteredSeq, transactionId = transaction.id)
    val opening = CashEntry("o1", day("2026-01-01"), 1_000_000L, CashType.OPENING_BALANCE, "", 1L)
    return AppState(
        screen = Screen.NET_WORTH,
        tab = Tab.OVERALL,
        entries = listOf(opening, line(b1, -100_000L), line(b2, -150_000L), line(s1, 210_000L)),
        transactions = listOf(b1, b2, s1),
        today = day("2026-06-01"),
        portfolios = listOf(Portfolio("p1", "Portfolio P", 1L)),
        instruments = listOf(Instrument("AAPL", AssetType.STOCK, verified = true, price = Price(BigDecimal("160"), Instant.ofEpochSecond(1_793_304_000L)))),
        priceKeySet = true,
        closes = closes,
        historyKeySet = keySet,
        chartTapped = tapped,
        monthEndOpen = monthEndOpen,
    )
}

// The chart's TalkBack sentence for the opening range with AC-75's closes.
private fun openingSentence(): String = chartText(R.string.net_worth_history_spoken, "2026-03-01", "2026-06-01", "10,960.00", "10,880.00", "10,960.00", "10,880.00")

/**
 * The chart and the month-end list for TalkBack and their look (AC-61 (d) and (e), AC-81): the chart is one sentence for
 * the range in view; each month-end row reads its month, value and change; a tapped day reads and shows its date with
 * "ET" and its value; days valued at cost bring the dashes' line, and no history key its own line.
 */
@RunWith(AndroidJUnit4::class)
class NetWorthChartTalkBackTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(state: AppState) {
        composeRule.setContent { ATSAssetSystemTheme { NetWorthScreen(state, NetWorthActions({}, {})) } }
    }

    @Test
    fun theChart_readsTheRangeInView_asOneSentence() {
        show(chartState())
        composeRule.onNode(hasContentDescription(openingSentence())).assertExists()
        composeRule.onNodeWithText(string(R.string.net_worth_history_heading)).assertExists()
        // No day at cost in view: no dashes' line; a key is saved: no key line.
        composeRule.onNodeWithText(string(R.string.net_worth_history_dashes)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.net_worth_history_no_key)).assertDoesNotExist()
    }

    // Month-end, newest first: June is today's $10,880.00, −$80.00 against May's $10,960.00; January has no change.
    @Test
    fun eachMonthEndRow_readsItsFigures() {
        // CR14 (52 step 7): the list opened, as after a tap on its heading; the heading reads that it is expanded.
        show(chartState(monthEndOpen = true))
        composeRule.onNode(hasContentDescription(string(R.string.month_end_expanded_spoken))).assertExists()
        val june = chartText(R.string.month_end_row_spoken, "2026-06", "10,880.00", chartText(R.string.spoken_minus, "80.00"))
        composeRule.onNode(hasContentDescription(june)).performScrollTo().assertIsDisplayed()
        val january = chartText(R.string.month_end_first_row_spoken, "2026-01", "10,400.00")
        composeRule.onNode(hasContentDescription(january)).performScrollTo().assertIsDisplayed()
    }

    // The tapped day's line is one sentence for TalkBack (its texts sit under it, so they are found by it, CLAUDE.md).
    @Test
    fun aTappedDay_readsItsDateAndValue() {
        show(chartState(tapped = day("2026-03-01")))
        composeRule.onNode(hasContentDescription(chartText(R.string.net_worth_history_day_spoken, "2026-03-01", "10,960.00"))).assertExists()
    }

    // With no close and no history key: the sentence says some days are at cost, the dashes' line and the key line show,
    // and a month-end row valued at cost says so.
    @Test
    fun withNoCloseAndNoKey_theChartSaysSo() {
        show(chartState(closes = emptyList(), keySet = false, monthEndOpen = true))
        // Mar 1 to May 31 at cost: $9,600.00 + $1,200.00; today the card's $10,880.00.
        val sentence = chartText(R.string.net_worth_history_spoken, "2026-03-01", "2026-06-01", "10,800.00", "10,880.00", "10,880.00", "10,800.00")
        composeRule.onNode(hasContentDescription(chartText(R.string.net_worth_history_spoken_at_cost, sentence))).assertExists()
        composeRule.onNodeWithText(string(R.string.net_worth_history_dashes)).assertExists()
        composeRule.onNodeWithText(string(R.string.net_worth_history_no_key)).assertExists()
        val may = chartText(R.string.month_end_at_cost_spoken, chartText(R.string.month_end_row_spoken, "2026-05", "10,800.00", "0.00"))
        composeRule.onNode(hasContentDescription(may)).performScrollTo().assertIsDisplayed()
    }
}

/**
 * The gestures (AC-81; your decision of 2026-12-18: by finger only): a sideways drag reaches the chart as a drag, right
 * above 0; a pinch as a zoom below 1, a spread above 1; a tap as a share of the plot; an upward swipe on the chart is left
 * to the screen's scroll, not taken as a drag.
 */
@RunWith(AndroidJUnit4::class)
class NetWorthChartGestureTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val drags = mutableListOf<Float>()
    private val zooms = mutableListOf<Float>()
    private val taps = mutableListOf<Float>()

    private fun show() {
        val actions = ChartActions(onDrag = { drags += it }, onZoom = { zoom, _ -> zooms += zoom }, onTap = { taps += it })
        composeRule.setContent { ATSAssetSystemTheme { NetWorthScreen(chartState(), NetWorthActions({}, {}, actions)) } }
    }

    private fun chart() = composeRule.onNode(hasContentDescription(openingSentence()))

    @Test
    fun aDragRight_showsEarlierDays_andLeft_later() {
        show()
        chart().performTouchInput { swipeRight() }
        assertTrue("A drag right: ${drags.sum()}", drags.sum() > 0f)
        drags.clear()
        chart().performTouchInput { swipeLeft() }
        assertTrue("A drag left: ${drags.sum()}", drags.sum() < 0f)
    }

    @Test
    fun aPinch_squeezes_andASpread_stretches() {
        show()
        chart().performTouchInput {
            pinch(Offset(left + width * 0.1f, centerY), Offset(centerX - 10f, centerY), Offset(right - width * 0.1f, centerY), Offset(centerX + 10f, centerY))
        }
        assertTrue("A pinch: ${zooms.fold(1f) { all, it -> all * it }}", zooms.fold(1f) { all, it -> all * it } < 1f)
        zooms.clear()
        chart().performTouchInput {
            pinch(Offset(centerX - 10f, centerY), Offset(left + width * 0.1f, centerY), Offset(centerX + 10f, centerY), Offset(right - width * 0.1f, centerY))
        }
        assertTrue("A spread: ${zooms.fold(1f) { all, it -> all * it }}", zooms.fold(1f) { all, it -> all * it } > 1f)
    }

    @Test
    fun aTap_marksADay_andAnUpwardSwipe_isNoDrag() {
        show()
        chart().performClick()
        assertEquals(1, taps.size)
        assertTrue("A tap within the plot: ${taps.single()}", taps.single() in 0f..1f)
        chart().performTouchInput { swipeUp() }
        assertEquals(emptyList<Float>(), drags)
    }
}

/**
 * AC-61 (a), AC-81: at the largest font, upright and turned, drawn as in the app above the bottom bar: the chart lies
 * within the screen's width and is shown when scrolled to, and the month-end list's rows can be reached.
 */
@RunWith(AndroidJUnit4::class)
class NetWorthChartLargestFontTest {
    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain =
        RuleChain
            .outerRule(DeviceUnlockedRule())
            .around(DeviceSettingsRule(fontScale = 2.0f))
            .around(composeRule)

    private fun check(landscape: Boolean) {
        composeRule.turn(landscape)
        composeRule.setContent {
            ATSAssetSystemTheme {
                Surface {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // CR14 (52 step 7): Month-end opened, so its rows can be reached.
                        Box(modifier = Modifier.weight(1f)) { NetWorthScreen(chartState(monthEndOpen = true), NetWorthActions({}, {})) }
                        BottomBar(DEFAULT_TAB_ORDER, Tab.OVERALL, {})
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val chart = composeRule.onNode(hasContentDescription(openingSentence()))
        chart.performScrollTo().assertIsDisplayed()
        val node = chart.fetchSemanticsNode()
        val width = composeRule.onRoot().fetchSemanticsNode().size.width
        assertTrue("The chart starts left of the screen", node.positionInRoot.x >= -0.5f)
        assertTrue("The chart ends right of the screen", node.positionInRoot.x + node.size.width <= width + 0.5f)
        val january: SemanticsMatcher = hasContentDescription(chartText(R.string.month_end_first_row_spoken, "2026-01", "10,400.00"))
        composeRule.onNode(january).performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasContentDescription(string(R.string.month_end_expanded_spoken))).assertExists()
    }

    @Test
    fun upright() = check(landscape = false)

    @Test
    fun turned() = check(landscape = true)
}
