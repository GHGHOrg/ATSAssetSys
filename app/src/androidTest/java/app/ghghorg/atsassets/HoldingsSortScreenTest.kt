package app.ghghorg.atsassets

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.ghghorg.atsassets.core.AssetType
import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.HoldingsOrder
import app.ghghorg.atsassets.core.HoldingsSortKey
import app.ghghorg.atsassets.core.Instrument
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.Price
import app.ghghorg.atsassets.core.Tab
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import app.ghghorg.atsassets.ui.AppState
import app.ghghorg.atsassets.ui.BottomBar
import app.ghghorg.atsassets.ui.ChartActions
import app.ghghorg.atsassets.ui.DEFAULT_TAB_ORDER
import app.ghghorg.atsassets.ui.DayLineModel
import app.ghghorg.atsassets.ui.DayLineRow
import app.ghghorg.atsassets.ui.DayRowText
import app.ghghorg.atsassets.ui.FigureSign
import app.ghghorg.atsassets.ui.HoldingsColumn
import app.ghghorg.atsassets.ui.NetWorthActions
import app.ghghorg.atsassets.ui.NetWorthScreen
import app.ghghorg.atsassets.ui.OverallScreen
import app.ghghorg.atsassets.ui.PortfolioScreen
import app.ghghorg.atsassets.ui.PortfolioScreenActions
import app.ghghorg.atsassets.ui.Screen
import app.ghghorg.atsassets.ui.SpokenFigure
import app.ghghorg.atsassets.ui.theme.ATSAssetSystemTheme
import app.ghghorg.atsassets.ui.theme.Asap
import app.ghghorg.atsassets.ui.theme.AsapCondensed
import app.ghghorg.atsassets.ui.theme.tokenDp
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
 * 52 step 7 (CR14; views 1, 2, 3 and 6; wireframes 01, 02, 03 and 06; AC-61, AC-82, AC-83): the holdings list's three
 * sortable columns and its menus, the order of the sections on Overall and Net Worth (Total), Month-end's heading, and the
 * cards' 1-day line in body size. AC-83's holdings: AAPL 8 for $1,200.00 at $160 (previous close $158), MSFT 2 for $700.00
 * at $400 ($410), ZETA 5 for $500.00 with no price, all bought 2026-02-01. Holding detail's header with the larger line at
 * the largest font in landscape (AC-82 (a)) is HoldingHeaderTest's: its holding has a previous close, so a 1-day line.
 */

private fun cr14Text(
    id: Int,
    vararg args: Any,
): String = InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

// 2026-10-29 16:00 New York; the buys of 2026-02-01 were held before it, so each counts from its previous close.
private val CR14_PRICE_TIME = Instant.ofEpochSecond(1_793_304_000L)

private fun cr14Buy(
    id: String,
    ticker: String,
    shares: String,
    cents: Long,
    seq: Long,
): Transaction = Transaction(id, "p1", ticker, TransactionType.BUY, LocalDate.of(2026, 2, 1), seq, BigDecimal(shares), cents)

private fun cr14Priced(
    price: String,
    previousClose: String,
): Price = Price(BigDecimal(price), CR14_PRICE_TIME, previousClose = BigDecimal(previousClose))

/** AC-83's Portfolio P on [screen], in [order], with [menu] open and Month-end [monthEndOpen]. */
private fun ac83State(
    screen: Screen,
    order: HoldingsOrder = HoldingsOrder.DEFAULT,
    menu: HoldingsColumn? = null,
    monthEndOpen: Boolean = false,
): AppState {
    val buys = listOf(cr14Buy("b1", "AAPL", "8", 120_000L, 2L), cr14Buy("b2", "MSFT", "2", 70_000L, 3L), cr14Buy("b3", "ZETA", "5", 50_000L, 4L))
    val lines = buys.map { CashEntry("c-${it.id}", it.date, -it.totalCents, CashType.TRADE, "", it.enteredSeq, transactionId = it.id) }
    return AppState(
        screen = screen,
        tab = if (screen == Screen.PORTFOLIO) Tab.PORTFOLIOS else Tab.OVERALL,
        entries = listOf(CashEntry("o1", LocalDate.of(2026, 1, 1), 1_000_000L, CashType.OPENING_BALANCE, "", 1L)) + lines,
        transactions = buys,
        today = LocalDate.of(2026, 10, 30),
        portfolios = listOf(Portfolio("p1", "Portfolio P", 1L)),
        portfolioId = "p1",
        instruments =
        listOf(
            Instrument("AAPL", AssetType.STOCK, verified = true, price = cr14Priced("160", "158")),
            Instrument("MSFT", AssetType.STOCK, verified = true, price = cr14Priced("400", "410")),
            Instrument("ZETA", AssetType.STOCK, verified = true),
        ),
        priceKeySet = true,
        holdingsOrder = order,
        holdingsMenuColumn = menu,
        monthEndOpen = monthEndOpen,
    )
}

private fun startsWith(start: String): SemanticsMatcher = SemanticsMatcher("the sentence starting \"$start\"") { node ->
    node.config.getOrElseNullable(SemanticsProperties.ContentDescription) { null }?.firstOrNull()?.startsWith(start) == true
}

private fun sentence(node: SemanticsNode): String = node.config[SemanticsProperties.ContentDescription].first()

private val tickerHeadingAToZ: String
    get() = cr14Text(R.string.holdings_heading_sorted, string(R.string.holdings_heading_ticker_spoken), string(R.string.holdings_sorted_a_to_z))

/**
 * AC-61 (d), AC-83: the headings read the order in force as buttons; the rows come in that order and each reads every
 * figure; the headings and the menu's choices take their taps, the choice in force selected.
 */
@RunWith(AndroidJUnit4::class)
class HoldingsSortTalkBackTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        state: AppState,
        actions: PortfolioScreenActions = PortfolioScreenActions({}, {}, {}, {}, {}, {}),
    ) {
        composeRule.setContent { ATSAssetSystemTheme { PortfolioScreen(state, actions) } }
        composeRule.waitForIdle()
    }

    @Test
    fun theHeadings_readTheOrderInForce() {
        show(ac83State(Screen.PORTFOLIO))
        composeRule.onNode(hasContentDescription(tickerHeadingAToZ) and hasClickAction()).assertExists()
        composeRule.onNode(hasContentDescription(string(R.string.holdings_heading_day_spoken)) and hasClickAction()).assertExists()
        composeRule.onNode(hasContentDescription(string(R.string.holdings_heading_value_spoken)) and hasClickAction()).assertExists()
    }

    // View 3's example, word for word.
    @Test
    fun theDayHeading_byValue_readsViewThreesExample() {
        show(ac83State(Screen.PORTFOLIO, HoldingsOrder(HoldingsSortKey.DAY_VALUE, reversed = false)))
        val spoken =
            cr14Text(
                R.string.holdings_heading_sorted_by,
                string(R.string.holdings_heading_day_spoken),
                string(R.string.holdings_sorted_value),
                string(R.string.holdings_sorted_largest_first),
            )
        assertEquals("1-day gain/loss, sorted by value, largest first", spoken)
        composeRule.onNode(hasContentDescription(spoken) and hasClickAction()).assertExists()
        composeRule.onNode(hasContentDescription(string(R.string.holdings_heading_ticker_spoken)) and hasClickAction()).assertExists()
    }

    // Gain/loss by percent: MSFT (+14.29%), AAPL (+6.67%), then ZETA (no price); each row reads its figures in full.
    @Test
    fun theRows_followTheOrder_andReadEveryFigure() {
        show(ac83State(Screen.PORTFOLIO, HoldingsOrder(HoldingsSortKey.GAIN_PERCENT, reversed = false)))
        val rows = listOf("MSFT, ", "AAPL, ", "ZETA, ").map { composeRule.onNode(startsWith(it)).fetchSemanticsNode() }
        val tops = rows.map { it.positionInRoot.y }
        assertTrue("MSFT, AAPL, ZETA from the top: $tops", tops[0] < tops[1] && tops[1] < tops[2])
        val (msft, aapl, zeta) = rows.map { sentence(it) }
        listOf("800.00", cr14Text(R.string.spoken_plus, "100.00"), cr14Text(R.string.spoken_plus, "14.29"), cr14Text(R.string.spoken_minus, "20.00"), cr14Text(R.string.spoken_minus, "2.44"))
            .forEach { assertTrue("MSFT's row reads \"$it\": $msft", msft.contains(it)) }
        listOf("1,280.00", cr14Text(R.string.spoken_plus, "80.00"), cr14Text(R.string.spoken_plus, "6.67"), cr14Text(R.string.spoken_plus, "16.00"), cr14Text(R.string.spoken_plus, "1.27"))
            .forEach { assertTrue("AAPL's row reads \"$it\": $aapl", aapl.contains(it)) }
        assertTrue("ZETA's row reads its value at cost: $zeta", zeta.contains("500.00"))
    }

    @Test
    fun theHeadings_takeTheirTaps() {
        val tapped = mutableListOf<HoldingsColumn>()
        show(ac83State(Screen.PORTFOLIO), PortfolioScreenActions({}, {}, {}, {}, {}, {}, onSortHeading = { tapped += it }))
        composeRule.onNode(hasContentDescription(tickerHeadingAToZ) and hasClickAction()).performClick()
        composeRule.onNode(hasContentDescription(string(R.string.holdings_heading_day_spoken)) and hasClickAction()).performClick()
        composeRule.onNode(hasContentDescription(string(R.string.holdings_heading_value_spoken)) and hasClickAction()).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(HoldingsColumn.TICKER, HoldingsColumn.DAY, HoldingsColumn.VALUE), tapped)
    }

    // The value menu open with gain/loss by percent in force: its three choices, that one selected, and a choice's tap.
    @Test
    fun theValueMenu_marksTheChoiceInForce_andTakesATap() {
        val chosen = mutableListOf<HoldingsSortKey>()
        val state = ac83State(Screen.PORTFOLIO, HoldingsOrder(HoldingsSortKey.GAIN_PERCENT, reversed = true), menu = HoldingsColumn.VALUE)
        show(state, PortfolioScreenActions({}, {}, {}, {}, {}, {}, onChooseSort = { chosen += it }))
        val item = { id: Int -> composeRule.onNode(hasText(string(id)) and hasClickAction()) }
        item(R.string.holdings_sort_market_value).assertIsNotSelected()
        item(R.string.holdings_sort_gain_percent).assertIsSelected()
        item(R.string.holdings_sort_gain_value).assertIsNotSelected().performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(HoldingsSortKey.GAIN_VALUE), chosen)
        assertTrue("The menu's check: ${composeRule.drawnIcons()}", composeRule.drawnIcons().any { it.first == "check" })
    }

    // 52 step 10, Deploy finding L2: with another order in force (no arrow), "Ticker" starts where the rows' tickers start,
    // the row's inset in from the card's edge, not at the end of its 48-wide cell.
    @Test
    fun theTickerHeading_startsAtTheTickers_withoutItsArrow() {
        show(ac83State(Screen.PORTFOLIO, HoldingsOrder(HoldingsSortKey.DAY_VALUE, reversed = false)))
        val heading = composeRule.onNode(hasText(string(R.string.holdings_column_ticker)), useUnmergedTree = true).fetchSemanticsNode()
        val row = composeRule.onNode(startsWith("AAPL, ")).fetchSemanticsNode()
        val inset = with(composeRule.density) { tokenDp("spaceInset").toPx() }
        assertEquals("\"Ticker\"'s left edge, px", row.positionInRoot.x + inset, heading.positionInRoot.x, 1.5f)
    }

    // 52 step 9, decision 3 (your B at the phone check; wireframe 03 frame C): the sort menu's choices in the column
    // heads' Asap Condensed 14 medium, the menu narrower than the design system's menu width, each choice at least 48 tall.
    @Test
    fun theSortMenu_isCompact_inTheHeadingsStyle() {
        show(ac83State(Screen.PORTFOLIO, menu = HoldingsColumn.VALUE))
        val choices = listOf(R.string.holdings_sort_market_value, R.string.holdings_sort_gain_percent, R.string.holdings_sort_gain_value)
        val menuWidth = with(composeRule.density) { tokenDp("layerMenuWidth").toPx() }
        val touch = with(composeRule.density) { tokenDp("spaceTouch").toPx() }
        for (id in choices) {
            val style = composeRule.onNode(hasText(string(id)), useUnmergedTree = true).laidOutStyle()
            assertEquals(string(id), AsapCondensed, style.fontFamily)
            assertEquals(string(id), 14.sp, style.fontSize)
            assertEquals(string(id), FontWeight.W500, style.fontWeight)
            val item = composeRule.onNode(hasText(string(id)) and hasClickAction()).fetchSemanticsNode()
            assertTrue("${string(id)}: ${item.size.width} px, the menu width ${menuWidth.toInt()} px", item.size.width < menuWidth)
            assertTrue("${string(id)}: ${item.size.height} px, at least ${touch.toInt()} px", item.size.height >= touch - 0.5f)
        }
    }
}

/**
 * AC-61 (b), AC-83: both sort menus keep the window's focus and take a tap. On a test activity, not MainActivity: the menus
 * show only with a holding, which the emulator cannot make (a buy needs the price source; 28 risk 4); a separate window
 * would take the focus on any activity (ScreenTestSupport's assertFocusHeld).
 */
@RunWith(AndroidJUnit4::class)
class HoldingsSortMenuFocusTest {
    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(DeviceUnlockedRule()).around(composeRule)

    @Test
    fun bothMenus_keepTheFocus_andTakeATap() {
        var state by mutableStateOf(ac83State(Screen.PORTFOLIO))
        val chosen = mutableListOf<HoldingsSortKey>()
        val actions =
            PortfolioScreenActions(
                {},
                {},
                {},
                {},
                {},
                {},
                onSortHeading = { column -> state = state.copy(holdingsMenuColumn = column) },
                onChooseSort = { key ->
                    chosen += key
                    state = state.copy(holdingsMenuColumn = null)
                },
                onCloseSortMenu = { state = state.copy(holdingsMenuColumn = null) },
            )
        composeRule.setContent { ATSAssetSystemTheme { PortfolioScreen(state, actions) } }
        val cases =
            listOf(
                Triple(R.string.holdings_heading_day_spoken, R.string.holdings_sort_day_value, HoldingsSortKey.DAY_VALUE),
                Triple(R.string.holdings_heading_value_spoken, R.string.holdings_sort_market_value, HoldingsSortKey.MARKET_VALUE),
            )
        for ((heading, choice, key) in cases) {
            val item = hasText(string(choice)) and hasClickAction()
            composeRule.assertFocusHeld("the ${string(heading)} menu") {
                composeRule.onNode(hasContentDescription(string(heading)) and hasClickAction()).performScrollTo().performClick()
                composeRule.waitUntil(5_000) { composeRule.onAllNodes(item).fetchSemanticsNodes().isNotEmpty() }
            }
            composeRule.onNode(item).performClick()
            composeRule.waitUntil(5_000) { composeRule.onAllNodes(item).fetchSemanticsNodes().isEmpty() }
            assertEquals(key, chosen.last())
        }
    }
}

/**
 * AC-61 (a) and (e), AC-83: at the largest font, upright and turned, drawn above the bottom bar as in the app, the three
 * headings and each row can be reached, are shown and lie within the screen's width; the heading in force shows its arrow.
 */
@RunWith(AndroidJUnit4::class)
class HoldingsSortLargestFontTest {
    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain =
        RuleChain
            .outerRule(DeviceUnlockedRule())
            .around(DeviceSettingsRule(fontScale = 2.0f))
            .around(composeRule)

    private fun check(landscape: Boolean) {
        composeRule.turn(landscape)
        val state = ac83State(Screen.PORTFOLIO, HoldingsOrder(HoldingsSortKey.MARKET_VALUE, reversed = false))
        composeRule.setContent {
            ATSAssetSystemTheme {
                Surface {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) { PortfolioScreen(state, PortfolioScreenActions({}, {}, {}, {}, {}, {})) }
                        BottomBar(DEFAULT_TAB_ORDER, Tab.PORTFOLIOS, {})
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val width = composeRule.onRoot().fetchSemanticsNode().size.width
        val value =
            cr14Text(
                R.string.holdings_heading_sorted_by,
                string(R.string.holdings_heading_value_spoken),
                string(R.string.holdings_sorted_market_value),
                string(R.string.holdings_sorted_largest_first),
            )
        val matchers =
            listOf(
                hasContentDescription(string(R.string.holdings_heading_ticker_spoken)),
                hasContentDescription(string(R.string.holdings_heading_day_spoken)),
                hasContentDescription(value),
                startsWith("AAPL, "),
                startsWith("MSFT, "),
                startsWith("ZETA, "),
            )
        for (matcher in matchers) {
            val node = composeRule.onNode(matcher).performScrollTo().assertIsDisplayed().fetchSemanticsNode()
            val left = node.positionInRoot.x
            val right = left + node.size.width
            assertTrue("${matcher.description} starts left of the screen: $left px", left >= -0.5f)
            assertTrue("${matcher.description} ends right of the screen: $right px of $width px", right <= width + 0.5f)
        }
        assertTrue("The value heading's down arrow: ${composeRule.drawnIcons()}", composeRule.drawnIcons().any { it.first == "arrow-down" })
    }

    @Test
    fun upright() = check(landscape = false)

    @Test
    fun turned() = check(landscape = true)
}

/**
 * AC-61 (d) and (e), AC-82: the order of the sections on Overall and Net Worth (Total), Month-end's heading collapsed and
 * expanded, and the 1-day line's size in a card against a row's.
 */
@RunWith(AndroidJUnit4::class)
class ScreenLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun top(matcher: SemanticsMatcher): Float = composeRule.onNode(matcher, useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y

    // View 1: the net worth card, the portfolios, then "Allocation by".
    @Test
    fun overall_showsThePortfolios_beforeTheAllocation() {
        composeRule.setContent { ATSAssetSystemTheme { OverallScreen(ac83State(Screen.TABS), {}, {}) } }
        composeRule.waitForIdle()
        val portfolios = top(hasText(string(R.string.overall_portfolios_heading)))
        val allocation = top(startsWith(cr14Text(R.string.allocation_by_spoken, "")))
        assertTrue("The portfolios ($portfolios px) above \"Allocation by\" ($allocation px)", portfolios < allocation)
    }

    // View 2: the composition, net worth over time, Month-end, then the breakdowns.
    @Test
    fun netWorth_showsTheComposition_thenTheChart_thenMonthEnd_thenTheBreakdowns() {
        composeRule.setContent { ATSAssetSystemTheme { NetWorthScreen(ac83State(Screen.NET_WORTH), NetWorthActions({}, {})) } }
        composeRule.waitForIdle()
        val tops =
            listOf(
                top(hasText(string(R.string.net_worth_composition_heading))),
                top(hasText(string(R.string.net_worth_history_heading))),
                top(hasContentDescription(string(R.string.month_end_collapsed_spoken))),
                top(hasText(string(R.string.allocation_by_asset_type))),
            )
        assertTrue("Composition, Net worth over time, Month-end, By asset type from the top: $tops", tops.zipWithNext().all { (a, b) -> a < b })
    }

    // Month-end opens collapsed, its heading a button that says so; a tap opens it, and the heading then says expanded.
    @Test
    fun monthEnd_isCollapsed_andItsHeadingOpensIt() {
        var state by mutableStateOf(ac83State(Screen.NET_WORTH))
        val actions = NetWorthActions({}, {}, ChartActions(onToggleMonthEnd = { state = state.copy(monthEndOpen = !state.monthEndOpen) }))
        composeRule.setContent { ATSAssetSystemTheme { NetWorthScreen(state, actions) } }
        composeRule.waitForIdle()
        val october = startsWith("2026-10")
        assertTrue("No month-end row while collapsed", composeRule.onAllNodes(october).fetchSemanticsNodes().isEmpty())
        composeRule.onNode(hasContentDescription(string(R.string.month_end_collapsed_spoken)) and hasClickAction()).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasContentDescription(string(R.string.month_end_expanded_spoken)) and hasClickAction()).assertExists()
        composeRule.onNode(october).performScrollTo().assertIsDisplayed()
        assertTrue("The heading's chevron up: ${composeRule.drawnIcons()}", composeRule.drawnIcons().any { it.first == "chevron-up" })
    }

    // The cards' 1-day line (indented) in body size, Asap 16; a row's "1-day" stays in the one-day style, Asap Condensed 12.
    @Test
    fun theCardsDayLine_isBodySize_andARowsStaysSmall() {
        val day = DayLineModel("+$16.00", SpokenFigure("16.00", FigureSign.PLUS), "+1.27%", SpokenFigure("1.27", FigureSign.PLUS))
        composeRule.setContent {
            ATSAssetSystemTheme {
                Column {
                    DayLineRow(day, indented = true)
                    DayRowText(day)
                }
            }
        }
        composeRule.waitForIdle()
        val card = composeRule.onNode(hasText(string(R.string.day_label)), useUnmergedTree = true).laidOutStyle()
        assertEquals(Asap, card.fontFamily)
        assertEquals(16.sp, card.fontSize)
        val figures = composeRule.onAllNodes(hasText("+$16.00 (+1.27%)"), useUnmergedTree = true)
        val sizes = figures.fetchSemanticsNodes().indices.map { figures[it].laidOutStyle().fontSize }
        assertEquals("The card's figures and the row's", listOf(16.sp, 12.sp), sizes)
        val row = composeRule.onNode(hasText(string(R.string.day_row)), useUnmergedTree = true).laidOutStyle()
        assertEquals(AsapCondensed, row.fontFamily)
        assertEquals(12.sp, row.fontSize)
    }
}
