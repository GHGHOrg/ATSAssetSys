package app.ghghorg.atsassets

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.ghghorg.atsassets.core.AssetType
import app.ghghorg.atsassets.core.CashEntry
import app.ghghorg.atsassets.core.CashType
import app.ghghorg.atsassets.core.Instrument
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.Price
import app.ghghorg.atsassets.core.Tab
import app.ghghorg.atsassets.core.Transaction
import app.ghghorg.atsassets.core.TransactionType
import app.ghghorg.atsassets.ui.AppState
import app.ghghorg.atsassets.ui.BuyActions
import app.ghghorg.atsassets.ui.BuyEntryScreen
import app.ghghorg.atsassets.ui.BuyForm
import app.ghghorg.atsassets.ui.BuyReviewScreen
import app.ghghorg.atsassets.ui.EntryQuote
import app.ghghorg.atsassets.ui.Screen
import app.ghghorg.atsassets.ui.SellActions
import app.ghghorg.atsassets.ui.SellEntryScreen
import app.ghghorg.atsassets.ui.SellForm
import app.ghghorg.atsassets.ui.theme.ATSAssetSystemTheme
import app.ghghorg.atsassets.ui.theme.Asap
import app.ghghorg.atsassets.ui.theme.TokenColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/*
 * CR10 (48 step 6; spec 6, Buy and sell entry; AC-61 (d) and (e); AC-74): the quote line on the buy entry, its review and
 * the sell entry. AAPL quoted at $1,666.66 against a previous close of $1,600.00, high $1,700.50, low $1,599.99, at 14:32
 * in New York on 2026-12-06: "Market $1,666.66 +$66.66 (+4.17%)" (66.66 ÷ 1,600 = 4.16625%) over "High $1,700.50, low
 * $1,599.99, as of 14:32 ET". TalkBack reads it as one sentence; the texts are in the tree for their look; at the largest
 * font, upright and turned, neither line is cut off.
 */

private const val QUOTED = "AAPL"

// 14:32 in New York on 2026-12-06 (EST, UTC−5).
private val QUOTE_TIME = Instant.parse("2026-12-06T19:32:00Z")

private val quotePrice =
    Price(BigDecimal("1666.66"), QUOTE_TIME, previousClose = BigDecimal("1600"), high = BigDecimal("1700.50"), low = BigDecimal("1599.99"))

private val quoteBuy =
    Transaction(
        id = "b1",
        portfolioId = "p1",
        ticker = QUOTED,
        type = TransactionType.BUY,
        date = LocalDate.of(2026, 1, 2),
        enteredSeq = 2L,
        quantity = BigDecimal("10"),
        totalCents = 100_000L,
    )

private fun quoteState(
    screen: Screen,
    price: Price? = quotePrice,
): AppState = AppState(
    screen = screen,
    tab = Tab.OVERALL,
    entries =
    listOf(
        CashEntry("o1", LocalDate.of(2026, 1, 1), 10_000_000L, CashType.OPENING_BALANCE, "", 1L),
        CashEntry("c-b1", quoteBuy.date, -100_000L, CashType.TRADE, "", 2L, transactionId = "b1"),
    ),
    transactions = listOf(quoteBuy),
    today = LocalDate.of(2026, 12, 6),
    portfolios = listOf(Portfolio("p1", "Portfolio P", 1L)),
    buyForm = BuyForm(portfolioId = "p1", tickerText = QUOTED, dateText = "20261206", quantityText = "2", totalText = "3333.32"),
    sellForm = SellForm(portfolioId = "p1", ticker = QUOTED, dateText = "20261206", quantityText = "10", totalText = "16666.60", picks = mapOf("b1" to "10")),
    instruments = listOf(Instrument(QUOTED, AssetType.STOCK, verified = true, price = quotePrice)),
    entryQuote = EntryQuote(QUOTED, price),
    priceKeySet = true,
)

private fun text(
    id: Int,
    vararg args: Any,
): String = InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

private val noBuy = BuyActions({}, {}, {}, {}, {}, {}, {})
private val noSell = SellActions({}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, {})

// The two lines as drawn, and the sentence TalkBack reads (D9 proposed, 48 file section 12).
private fun figuresLine(): String = text(R.string.quote_label) + " $1,666.66 " + text(R.string.gain_figures, "+$66.66", "+4.17%")

private fun detailsLine(): String = text(R.string.quote_details_high_low, "$1,700.50", "$1,599.99", "14:32")

private fun quoteSpoken(): String = listOf(
    text(R.string.quote_price_spoken, "1,666.66"),
    text(R.string.gain_spoken, text(R.string.spoken_plus, "66.66"), text(R.string.spoken_plus, "4.17")),
    text(R.string.quote_high_spoken, "1,700.50"),
    text(R.string.quote_low_spoken, "1,599.99"),
    text(R.string.quote_as_of_spoken, "14:32"),
).joinToString(", ")

private fun SemanticsNodeInteractionsProvider.layoutOf(matcher: SemanticsMatcher): Pair<SemanticsNode, TextLayoutResult> {
    val node = onNode(matcher, useUnmergedTree = true).fetchSemanticsNode()
    val layouts = mutableListOf<TextLayoutResult>()
    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
    assertTrue("No text layout for ${node.config}", layouts.isNotEmpty())
    return node to layouts.first()
}

// The color of the span over [part] of the text of [layout], or null when no span covers it.
private fun spanColor(
    layout: TextLayoutResult,
    part: String,
): Color? {
    val text = layout.layoutInput.text
    val start = text.text.indexOf(part)
    assertTrue("\"$part\" in \"${text.text}\"", start >= 0)
    return text.spanStyles.firstOrNull { it.start <= start && it.end >= start + part.length }?.item?.color
}

/** At the usual font: TalkBack's sentence (AC-61 (d)) and the look through the text layouts (AC-61 (e)). */
@RunWith(AndroidJUnit4::class)
class QuoteLineScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent { ATSAssetSystemTheme { content() } }
        composeRule.waitForIdle()
    }

    private fun assertOneSentence(expected: String) {
        assertEquals("Nodes that read the quote", 1, composeRule.onAllNodes(hasContentDescription(expected)).fetchSemanticsNodes().size)
    }

    @Test
    fun buyEntry_readsTheQuote_andDrawsItInTheTokens() {
        show { BuyEntryScreen(quoteState(Screen.BUY), noBuy) }
        assertOneSentence(quoteSpoken())
        val (_, figures) = composeRule.layoutOf(hasText(figuresLine()))
        assertEquals(Asap, figures.layoutInput.style.fontFamily)
        assertEquals(16.sp, figures.layoutInput.style.fontSize)
        assertTrue("The figures' text color", sameColor(figures.layoutInput.style.color, TokenColors.light.text))
        val change = spanColor(figures, text(R.string.gain_figures, "+$66.66", "+4.17%"))
        assertTrue("The change ${change?.let(::describe)}, expected the gain color", change != null && sameColor(change, TokenColors.light.financeGain))
        val (_, details) = composeRule.layoutOf(hasText(detailsLine()))
        assertEquals(14.sp, details.layoutInput.style.fontSize)
        assertTrue("The details' color", sameColor(details.layoutInput.style.color, TokenColors.light.textSecondary))
    }

    @Test
    fun aFall_isDrawnInTheLossColor() {
        val fall = quotePrice.copy(perShare = BigDecimal("1500"))
        show { BuyEntryScreen(quoteState(Screen.BUY, fall), noBuy) }
        val part = text(R.string.gain_figures, "−$100.00", "−6.25%")
        val (_, figures) = composeRule.layoutOf(hasText(text(R.string.quote_label) + " $1,500.00 " + part))
        val change = spanColor(figures, part)
        assertTrue("The change ${change?.let(::describe)}, expected the loss color", change != null && sameColor(change, TokenColors.light.financeLoss))
    }

    @Test
    fun aTickerNeverPriced_readsNoPrice() {
        show { BuyEntryScreen(quoteState(Screen.BUY, price = null), noBuy) }
        assertOneSentence(text(R.string.quote_no_price_spoken))
        composeRule.layoutOf(hasText(text(R.string.quote_no_price)))
    }

    @Test
    fun buyReview_readsTheQuote() {
        show { BuyReviewScreen(quoteState(Screen.BUY_REVIEW), {}, {}) }
        assertOneSentence(quoteSpoken())
    }

    @Test
    fun sellEntry_readsTheQuote_aboveTheLots_andStillScrollsToThem() {
        show { SellEntryScreen(quoteState(Screen.SELL), noSell) }
        assertOneSentence(quoteSpoken())
        val quoteTop = composeRule.onNode(hasContentDescription(quoteSpoken())).fetchSemanticsNode().positionInRoot.y
        val lots = composeRule.onNode(hasText(text(R.string.sell_lots_heading)), useUnmergedTree = true)
        lots.performScrollTo()
        composeRule.waitForIdle()
        val lotsTop = lots.fetchSemanticsNode().positionInRoot.y
        val quoteAfter = composeRule.onNode(hasContentDescription(quoteSpoken())).fetchSemanticsNode().positionInRoot.y
        assertTrue("The quote above the lots: quote at $quoteAfter px (was $quoteTop), lots at $lotsTop px", quoteAfter < lotsTop)
    }
}

/** At the largest font, upright: neither line is cut off (Accessibility (1); AC-61). */
@RunWith(AndroidJUnit4::class)
class QuoteLineLargestFontPortraitTest {
    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(DeviceUnlockedRule()).around(DeviceSettingsRule(fontScale = 2.0f)).around(composeRule)

    @Test
    fun buyEntry() = composeRule.checkWhole(landscape = false) { BuyEntryScreen(quoteState(Screen.BUY), noBuy) }

    @Test
    fun buyReview() = composeRule.checkWhole(landscape = false) { BuyReviewScreen(quoteState(Screen.BUY_REVIEW), {}, {}) }

    @Test
    fun sellEntry() = composeRule.checkWhole(landscape = false) { SellEntryScreen(quoteState(Screen.SELL), noSell) }
}

/** At the largest font, turned: neither line is cut off. */
@RunWith(AndroidJUnit4::class)
class QuoteLineLargestFontLandscapeTest {
    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(DeviceUnlockedRule()).around(DeviceSettingsRule(fontScale = 2.0f)).around(composeRule)

    @Test
    fun buyEntry() = composeRule.checkWhole(landscape = true) { BuyEntryScreen(quoteState(Screen.BUY), noBuy) }

    @Test
    fun buyReview() = composeRule.checkWhole(landscape = true) { BuyReviewScreen(quoteState(Screen.BUY_REVIEW), {}, {}) }

    @Test
    fun sellEntry() = composeRule.checkWhole(landscape = true) { SellEntryScreen(quoteState(Screen.SELL), noSell) }
}

private typealias QuoteRule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

private fun QuoteRule.checkWhole(
    landscape: Boolean,
    content: @Composable () -> Unit,
) {
    turn(landscape)
    setContent { ATSAssetSystemTheme { content() } }
    waitForIdle()
    val width = onRoot().fetchSemanticsNode().size.width
    listOf(figuresLine(), detailsLine()).forEach { line ->
        onNode(hasText(line), useUnmergedTree = true).performScrollTo()
        waitForIdle()
        val (node, layout) = layoutOf(hasText(line))
        assertWhole(line, node, layout, width)
    }
}

// Within the screen, and not cut off, tested line by line (the hasVisualOverflow pitfall, 43): each line fits the node,
// the last line ends at the text's end, nothing is ellipsized, no line is lost below.
private fun assertWhole(
    name: String,
    node: SemanticsNode,
    layout: TextLayoutResult,
    width: Int,
) {
    val left = node.positionInRoot.x
    val right = left + node.size.width
    val shape =
        "\"$name\": node ${node.size.width}x${node.size.height} px at x $left, text ${layout.size.width}x${layout.size.height} px, " +
            "${layout.lineCount} lines, height overflow ${layout.didOverflowHeight}, screen $width px"
    assertTrue("Starts left of the screen: $shape", left >= -0.5f)
    assertTrue("Ends right of the screen: $shape", right <= width + 0.5f)
    val last = layout.lineCount - 1
    (0..last).forEach { line ->
        val lineWidth = layout.getLineRight(line) - layout.getLineLeft(line)
        assertTrue("Line ${line + 1} is $lineWidth px wide: $shape", lineWidth <= node.size.width + 0.5f)
    }
    assertEquals("Ends early: $shape", layout.layoutInput.text.length, layout.getLineEnd(last))
    assertFalse("Ellipsized: $shape", layout.isLineEllipsized(last))
    assertFalse("Cut off below: $shape", layout.didOverflowHeight)
}
