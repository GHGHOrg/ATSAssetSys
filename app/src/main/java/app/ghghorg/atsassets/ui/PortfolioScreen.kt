package app.ghghorg.atsassets.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import app.ghghorg.atsassets.R
import app.ghghorg.atsassets.core.Fraction
import app.ghghorg.atsassets.core.HoldingsSortKey
import app.ghghorg.atsassets.core.Quantity
import app.ghghorg.atsassets.ui.design.AtsCard
import app.ghghorg.atsassets.ui.design.AtsIconButton
import app.ghghorg.atsassets.ui.design.AtsMenu
import app.ghghorg.atsassets.ui.design.AtsMenuItem
import app.ghghorg.atsassets.ui.design.AtsRowDivider
import app.ghghorg.atsassets.ui.design.AtsScreen
import app.ghghorg.atsassets.ui.design.CardKind
import app.ghghorg.atsassets.ui.theme.AtsIcon
import app.ghghorg.atsassets.ui.theme.AtsTheme
import app.ghghorg.atsassets.ui.theme.LucideIcon
import app.ghghorg.atsassets.ui.theme.gainLossColor
import app.ghghorg.atsassets.ui.theme.tokenDp
import app.ghghorg.atsassets.ui.theme.typeStyle
import java.math.BigDecimal
import kotlin.math.roundToInt

/**
 * One portfolio (view 3, wireframe 3 frame B), in the design system (44a step 8 group (b); drawing
 * spec/wireframes/design/03-portfolios.html frames B and C, D-38): the title band with Back, the name and the ⋮ menu
 * with Rename and Delete (08 decision 1; 29), the summary card with its price age line and refresh lines (16b), the
 * holdings card with its heading and column head, and the links as a card of rows with chevrons. A holding opens Holding
 * detail (10). Pulling down refreshes the prices (16b decision 2). Back closes the menu first, then returns to the list.
 */
@Composable
fun PortfolioScreen(
    state: AppState,
    actions: PortfolioScreenActions,
    modifier: Modifier = Modifier,
) {
    val portfolio = state.shownPortfolio ?: return
    // CR14 (52 step 5): a sort menu, open over the screen, closes on Back as the ⋮ menu does.
    val sortMenu = state.holdingsMenu
    BackHandler(
        onBack =
        when {
            state.portfolioMenuOpen -> actions.onCloseMenu
            sortMenu != null -> actions.onCloseSortMenu
            else -> actions.onBack
        },
    )
    // Where each heading and this screen sit in the window, so a sort menu opens under its heading (wireframe 03 frame C).
    val headingBounds = remember { mutableStateMapOf<HoldingsColumn, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier = modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        // While a menu is open, TalkBack reads only the menu. The Delete dialog and the blocked message are drawn by
        // AppContent over the bar, which hides this screen from TalkBack while they are open (29 step 10).
        val under = if (state.portfolioMenuOpen || sortMenu != null) Modifier.clearAndSetSemantics { } else Modifier
        AtsScreen(
            title = portfolio.name,
            modifier = Modifier.fillMaxSize().then(under),
            onBack = actions.onBack,
            backLabel = stringResource(R.string.back_button),
            actions = {
                AtsIconButton(LucideIcon.ELLIPSIS_VERTICAL, stringResource(R.string.portfolio_menu), actions.onOpenMenu, tint = AtsTheme.colors.iconBand)
            },
        ) {
            PricePullToRefresh(state.refreshing, actions.onRefresh, Modifier.weight(1f).fillMaxWidth()) {
                PortfolioContent(state, portfolio.id, actions, { column, bounds -> headingBounds[column] = bounds }, Modifier.fillMaxSize())
            }
        }
        // CR14 (52 step 5; view 3; wireframe 03 markers 8 and 9): the open sort menu, inside the window over a scrim, under
        // its heading, the choice in force checked. No DropdownMenu or Popup: a separate window would take the focus.
        if (sortMenu != null) {
            val bounds = headingBounds[sortMenu.column]
            AtsMenu(
                items =
                sortMenu.choices.map { key ->
                    AtsMenuItem(stringResource(sortChoice(key)), { actions.onChooseSort(key) }, checked = key == sortMenu.checked)
                },
                onDismiss = actions.onCloseSortMenu,
                title = stringResource(if (sortMenu.column == HoldingsColumn.DAY) R.string.holdings_day_menu else R.string.holdings_value_menu),
                anchor = bounds?.let { IntOffset((it.right - origin.x).roundToInt(), (it.bottom - origin.y).roundToInt()) },
                // 52 step 9, decision 3 (your B): in the headings' condensed style, only as wide as the choices.
                compact = true,
            )
        }
        // The catalog's menu inside the window, over a scrim, under ⋮ (drawing 03 frame C, D-34). No DropdownMenu or
        // Popup: a separate window would take the focus (CLAUDE.md).
        if (state.portfolioMenuOpen) {
            AtsMenu(
                items =
                listOf(
                    AtsMenuItem(stringResource(R.string.rename_button), actions.onRename),
                    AtsMenuItem(stringResource(R.string.portfolio_delete_button), actions.onDelete),
                ),
                onDismiss = actions.onCloseMenu,
                title = stringResource(R.string.portfolio_menu),
            )
        }
    }
}

@Composable
private fun PortfolioContent(
    state: AppState,
    portfolioId: String,
    actions: PortfolioScreenActions,
    onHeadingPlaced: (HoldingsColumn, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(tokenDp("spaceMargin")),
        verticalArrangement = Arrangement.spacedBy(tokenDp("spaceGap")),
    ) {
        val holdings = state.portfolioHoldingRows(portfolioId)
        SummaryCard(state.portfolioFigures(portfolioId), state.priceRefresh)
        HoldingsCard(holdings, state.holdingsHeadings, actions, onHeadingPlaced)
        // View 3's links, in its order: Allocation (19), Transaction history (27), Hidden holdings.
        AtsCard(padded = false) {
            LinkRow(stringResource(R.string.allocation_title), stringResource(R.string.allocation_link_spoken), actions.onOpenAllocation)
            AtsRowDivider()
            LinkRow(stringResource(R.string.history_link), stringResource(R.string.history_link_spoken), actions.onOpenHistory)
            AtsRowDivider()
            LinkRow(stringResource(R.string.hidden_link), stringResource(R.string.hidden_link_spoken), actions.onOpenHidden)
        }
    }
}

/**
 * The holdings card (drawing 03 frame B, note 4): "Holdings" in medium 16 as its heading; with holdings, CR14 (52 step 5;
 * view 3; wireframe 03 markers 5, 8 and 9) the three column headings in Asap Condensed 14 medium, secondary, each a
 * button that sorts (the ticker's) or opens its sort menu (the 1-day's and the value's), the one in force with its arrow;
 * then a row per holding in the order in force, or one plain line.
 */
@Composable
private fun HoldingsCard(
    holdings: List<PortfolioHoldingRowModel>,
    headings: List<HoldingsHeadingModel>,
    actions: PortfolioScreenActions,
    onHeadingPlaced: (HoldingsColumn, Rect) -> Unit,
) {
    val colors = AtsTheme.colors
    AtsCard(padded = false) {
        Text(
            text = stringResource(R.string.portfolio_holdings),
            style = typeStyle("sectionHeading"),
            color = colors.text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = tokenDp("spaceInset"), end = tokenDp("spaceInset"), top = tokenDp("spaceInset"))
                .semantics { heading() },
        )
        if (holdings.isEmpty()) {
            Text(
                text = stringResource(R.string.portfolio_no_holdings_yet),
                style = typeStyle("body"),
                color = colors.text,
                modifier = Modifier.padding(tokenDp("spaceInset")),
            )
        } else {
            // The headings stand over their columns: the rows' side padding, and room for the rows' chevron at the end.
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = tokenDp("spaceInset")),
                horizontalArrangement = Arrangement.spacedBy(tokenDp("spaceInset")),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val (ticker, day, value) = headings
                HoldingColumns(
                    modifier = Modifier.weight(1f),
                    ticker = { HoldingsHeading(ticker, actions.onSortHeading, onHeadingPlaced) },
                    day = { HoldingsHeading(day, actions.onSortHeading, onHeadingPlaced) },
                    value = { HoldingsHeading(value, actions.onSortHeading, onHeadingPlaced) },
                )
                Spacer(Modifier.width(tokenDp("fieldMarkSize")))
            }
            AtsRowDivider()
            holdings.forEachIndexed { index, holding ->
                if (index > 0) AtsRowDivider()
                HoldingRow(holding) { actions.onOpenHolding(holding.ticker) }
            }
        }
    }
}

/**
 * CR14 (52 step 5; view 3): one column heading, at least 48 square: its name and, while the order in force is its own,
 * an arrow up (A to Z, smallest first) or down (Z to A, largest first). TalkBack reads it as a button with the order in
 * force, "1-day gain/loss, sorted by value, largest first".
 */
@Composable
private fun HoldingsHeading(
    heading: HoldingsHeadingModel,
    onTap: (HoldingsColumn) -> Unit,
    onPlaced: (HoldingsColumn, Rect) -> Unit,
) {
    val colors = AtsTheme.colors
    val spoken = headingSpoken(heading)
    Row(
        modifier = Modifier
            .heightIn(min = tokenDp("spaceTouch"))
            .widthIn(min = tokenDp("spaceTouch"))
            .onGloballyPositioned { onPlaced(heading.column, it.boundsInRoot()) }
            .clickable(role = Role.Button) { onTap(heading.column) }
            // One node for TalkBack, which reads the content description in place of the name; the name's text stays in
            // the tree for the look's screen test (HoldingsDesignTest).
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        // The ticker's name at the start, over the tickers; the figure columns' at the end, over their figures (52 step 10,
        // Deploy finding L2: "Ticker" alone is narrower than the 48-wide cell).
        horizontalArrangement =
        Arrangement.spacedBy(tokenDp("cardGap"), if (heading.column == HoldingsColumn.TICKER) Alignment.Start else Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = stringResource(columnLabel(heading.column)), style = typeStyle("columnHead"), color = colors.textSecondary)
        heading.arrow?.let {
            AtsIcon(if (it == SortArrow.UP) LucideIcon.ARROW_UP else LucideIcon.ARROW_DOWN, tint = colors.textSecondary, size = tokenDp("fieldMarkSize"))
        }
    }
}

private fun columnLabel(column: HoldingsColumn): Int = when (column) {
    HoldingsColumn.TICKER -> R.string.holdings_column_ticker
    HoldingsColumn.DAY -> R.string.holdings_column_day
    HoldingsColumn.VALUE -> R.string.holdings_column_value
}

/** A sort menu's choice as it shows (view 3). */
private fun sortChoice(key: HoldingsSortKey): Int = when (key) {
    HoldingsSortKey.TICKER -> R.string.holdings_column_ticker
    HoldingsSortKey.DAY_PERCENT -> R.string.holdings_sort_day_percent
    HoldingsSortKey.DAY_VALUE -> R.string.holdings_sort_day_value
    HoldingsSortKey.MARKET_VALUE -> R.string.holdings_sort_market_value
    HoldingsSortKey.GAIN_PERCENT -> R.string.holdings_sort_gain_percent
    HoldingsSortKey.GAIN_VALUE -> R.string.holdings_sort_gain_value
}

/** A heading's TalkBack text: its name, and with the order in force what it is sorted by and which way. */
@Composable
private fun headingSpoken(heading: HoldingsHeadingModel): String {
    val label =
        stringResource(
            when (heading.column) {
                HoldingsColumn.TICKER -> R.string.holdings_heading_ticker_spoken
                HoldingsColumn.DAY -> R.string.holdings_heading_day_spoken
                HoldingsColumn.VALUE -> R.string.holdings_heading_value_spoken
            },
        )
    val direction = heading.direction ?: return label
    val way =
        stringResource(
            when (direction) {
                SortDirection.A_TO_Z -> R.string.holdings_sorted_a_to_z
                SortDirection.Z_TO_A -> R.string.holdings_sorted_z_to_a
                SortDirection.LARGEST_FIRST -> R.string.holdings_sorted_largest_first
                SortDirection.SMALLEST_FIRST -> R.string.holdings_sorted_smallest_first
            },
        )
    val by =
        when (heading.sortedBy) {
            HoldingsSortKey.DAY_PERCENT -> R.string.holdings_sorted_percent
            HoldingsSortKey.DAY_VALUE -> R.string.holdings_sorted_value
            HoldingsSortKey.MARKET_VALUE -> R.string.holdings_sorted_market_value
            HoldingsSortKey.GAIN_PERCENT -> R.string.holdings_sorted_gain_percent
            HoldingsSortKey.GAIN_VALUE -> R.string.holdings_sorted_gain_value
            HoldingsSortKey.TICKER, null -> null
        }
    return if (by == null) {
        stringResource(R.string.holdings_heading_sorted, label, way)
    } else {
        stringResource(R.string.holdings_heading_sorted_by, label, stringResource(by), way)
    }
}

/**
 * A link to another screen (wireframe 03; D-31): a 48 row with the name in 16 and a chevron, "Allocation" (19) and
 * "Hidden holdings", the latter always listed, even with none hidden (wireframe 09 marker 1; 15 wording 2). TalkBack
 * reads [spoken] and a button.
 */
@Composable
private fun LinkRow(
    label: String,
    spoken: String,
    onOpen: () -> Unit,
) {
    val colors = AtsTheme.colors
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = tokenDp("spaceTouch"))
            .clickable(role = Role.Button, onClick = onOpen)
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Button
                onClick {
                    onOpen()
                    true
                }
            }.padding(horizontal = tokenDp("spaceInset")),
        horizontalArrangement = Arrangement.spacedBy(tokenDp("spaceInset")),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = typeStyle("body"), color = colors.text, modifier = Modifier.weight(1f))
        AtsIcon(LucideIcon.CHEVRON_RIGHT, tint = colors.iconChevron, size = tokenDp("fieldMarkSize"))
    }
}

/** The screen's callbacks, passed together. */
class PortfolioScreenActions(
    val onBack: () -> Unit,
    val onOpenMenu: () -> Unit,
    val onCloseMenu: () -> Unit,
    val onRename: () -> Unit,
    val onOpenHolding: (String) -> Unit,
    val onOpenHidden: () -> Unit,
    // 16b: pull-to-refresh (decision 2).
    val onRefresh: () -> Unit = {},
    // 19: "Allocation >" (view 3, view 4).
    val onOpenAllocation: () -> Unit = {},
    // 27: "Transaction history >" (view 3, view 8).
    val onOpenHistory: () -> Unit = {},
    // 29: Delete in the menu (wireframe 10d); the dialog and the blocked message are AppContent's (step 10).
    val onDelete: () -> Unit = {},
    // CR14 (52 step 5): a holdings heading tapped, a sort menu's choice, and the sort menu closed (Back or outside it).
    val onSortHeading: (HoldingsColumn) -> Unit = {},
    val onChooseSort: (HoldingsSortKey) -> Unit = {},
    val onCloseSortMenu: () -> Unit = {},
)

/**
 * Wireframe 3 marker 4, drawn from its model (CR2, 16a decision 1), as the summary card (drawing 03 frame B, note 3;
 * D-38): "Portfolio value" with the 32 figure, Cost and the unrealized gain/loss as 16 lines, the latter in the summary
 * card's own gain or loss color with its sign, with "(all holdings at cost)" while no holding with shares has a price
 * (09 wording 4). Then the 1-day line, the price age line, the oldest price used with ", some stale" when any is (16b
 * decision 1), and "Updating prices" and the refresh-failed line (section 6; AC-42). Each line is read on its own.
 */
@Composable
private fun SummaryCard(
    figures: PortfolioFiguresModel,
    refresh: PriceRefreshModel,
) {
    val colors = AtsTheme.colors
    AtsCard(kind = CardKind.SUMMARY) {
        val valueLabel = stringResource(R.string.portfolio_value_label)
        val valueSpoken = stringResource(R.string.spoken_label_dollars, valueLabel, figures.spokenValue)
        Column(modifier = Modifier.clearAndSetSemantics { contentDescription = valueSpoken }) {
            Text(text = valueLabel, style = typeStyle("small"), color = colors.onSummaryMuted)
            Text(text = figures.value, style = typeStyle("bigFigure"), color = colors.onSummary)
        }
        SummaryLine(stringResource(R.string.portfolio_cost_label), figures.cost, figures.spokenCost)
        SummaryLine(
            label = stringResource(R.string.portfolio_unrealized_label),
            // CR6 (43): with its percentage, read in full.
            amount = gainFigures(figures.gain),
            spokenAmount = spoken(figures.gain.spoken),
            spokenPercent = figures.gain.percent?.let { spoken(it.spoken) },
            atCost = figures.allAtCost,
            amountColor = summaryGainColor(sign(figures.gain)),
        )
        // CR5 (41), wireframe 03 marker 4: the 1-day line, indented and smaller, under the gain/loss.
        figures.day?.let { DaySummaryLine(it, onSummary = true) }
        figures.prices?.let { PricesAsOfLine(it) }
        PriceRefreshLines(refresh.refreshing, refresh.failed, refresh.noKey, onSummary = true)
    }
}

/** A figure's color on the summary card: its own gain and loss colors, or its text color at $0.00 (D-38). */
@Composable
internal fun summaryGainColor(signum: Int): Color {
    val colors = AtsTheme.colors
    return when {
        signum > 0 -> colors.financeGainOnSummary
        signum < 0 -> colors.financeLossOnSummary
        else -> colors.onSummary
    }
}

/** "Prices as of 2026-11-06 16:00 ET", with ", some stale" when any price used is stale (16b decision 1). */
@Composable
private fun PricesAsOfLine(prices: PricesAsOfModel) {
    val text = stringResource(if (prices.someStale) R.string.portfolio_prices_as_of_some_stale else R.string.portfolio_prices_as_of, prices.asOf)
    val spoken =
        stringResource(
            if (prices.someStale) R.string.portfolio_prices_as_of_some_stale_spoken else R.string.portfolio_prices_as_of_spoken,
            prices.asOf,
        )
    Text(
        text = text,
        style = typeStyle("oneDay"),
        color = AtsTheme.colors.onSummaryMuted,
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
    )
}

/**
 * What TalkBack reads for a summary line: its label, its figure in dollars, its percentage when it has one, and "all
 * holdings at cost" with [atCost]. CR13 (51): the net worth card reads its unrealized line with it too.
 */
@Composable
internal fun summaryLineSpoken(
    label: String,
    spokenAmount: String,
    spokenPercent: String?,
    atCost: Boolean,
): String {
    val base =
        spokenPercent?.let { stringResource(R.string.spoken_label_dollars_percent, label, spokenAmount, it) }
            ?: stringResource(R.string.spoken_label_dollars, label, spokenAmount)
    return if (atCost) stringResource(R.string.portfolio_row_at_cost_spoken, base) else base
}

/**
 * A 16 line of the summary card: its label on the left in the card's label color, its figure on the right. CR13 (51):
 * also the net worth card's unrealized line, where the card's one sentence (clearAndSetSemantics) hides this line's own.
 */
@Composable
internal fun SummaryLine(
    label: String,
    amount: String,
    spokenAmount: String,
    atCost: Boolean = false,
    amountColor: Color = AtsTheme.colors.onSummary,
    spokenPercent: String? = null,
) {
    val colors = AtsTheme.colors
    val spoken = summaryLineSpoken(label, spokenAmount, spokenPercent, atCost)
    Column(modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }) {
        // CR6 (43): the figure stays at the right edge, beside the label or under it (C26).
        StartEndRow(
            modifier = Modifier.fillMaxWidth(),
            start = { Text(text = label, style = typeStyle("body"), color = colors.onSummaryMuted) },
            end = { Text(text = amount, style = typeStyle("body"), color = amountColor, textAlign = TextAlign.End) },
        )
        if (atCost) {
            Text(
                text = stringResource(R.string.holdings_at_cost),
                style = typeStyle("small"),
                color = colors.onSummaryMuted,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

/**
 * A holding (wireframe 3 marker 5, format of marker 6), drawn from its model (CR2, 16a decision 1): the ticker in
 * medium 16 and the shares in secondary 14 under it; CR14 (52 step 5) the 1-day figure over its percentage in a column
 * of its own, none for a holding without one; the value in 16 and the gain/loss in 14 in green or red with its sign at its
 * latest price, or "no price, at cost" (4.8); a sold-out holding shows 0 shares and $0.00 with no flag (11 wording 4). A
 * stale price shows "stale" with its own time in condensed 12 under the gain (wireframe 3 marker 6; 16b). Then a chevron
 * (drawing 03 frame B, note 5). One tap target opening Holding detail (iteration 10), read by TalkBack as one button,
 * every figure in full.
 */
@Composable
private fun HoldingRow(
    holding: PortfolioHoldingRowModel,
    onOpen: () -> Unit,
) {
    val colors = AtsTheme.colors
    val shares = stringResource(if (holding.oneShare) R.string.holding_share_one else R.string.holding_shares, holding.shares)
    val soldOut = holding.soldOut
    val gain = holding.gain
    val staleAsOf = holding.staleAsOf
    val spoken =
        when {
            soldOut -> stringResource(R.string.holding_row_sold_out_spoken, holding.ticker, shares, holding.spokenValue)

            gain is GainModel.Figure && staleAsOf != null ->
                stringResource(R.string.holding_row_gain_stale_spoken, holding.ticker, shares, holding.spokenValue, gainSpoken(gain), staleAsOf)

            gain is GainModel.Figure -> stringResource(R.string.holding_row_gain_spoken, holding.ticker, shares, holding.spokenValue, gainSpoken(gain))

            else -> stringResource(R.string.holding_row_spoken, holding.ticker, shares, holding.spokenValue)
        }.let { daySpoken(it, holding.day) }
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = tokenDp("spaceTouch"))
            .clickable(role = Role.Button, onClick = onOpen)
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Button
                onClick {
                    onOpen()
                    true
                }
            }.padding(tokenDp("spaceInset")),
        horizontalArrangement = Arrangement.spacedBy(tokenDp("spaceInset")),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // CR14 (52 step 5; view 3): three columns under the headings; at a font too large for them the two figure columns
        // go under the ticker at the right edge, as CR6's C26 rows did (HoldingColumns).
        HoldingColumns(
            modifier = Modifier.weight(1f),
            ticker = {
                Column {
                    Text(text = holding.ticker, style = typeStyle("sectionHeading"), color = colors.text)
                    Text(text = shares, style = typeStyle("small"), color = colors.textSecondary)
                }
            },
            day = { holding.day?.let { DayFigures(it) } },
            value = { HoldingFigures(holding) },
        )
        AtsIcon(LucideIcon.CHEVRON_RIGHT, tint = colors.iconChevron, size = tokenDp("fieldMarkSize"))
    }
}

/**
 * CR14 (52 step 5; view 3; AC-83): the 1-day column: the dollar figure in 16 over its percentage in 14 in brackets, both
 * colored by the dollar figure's sign (section 6), as the gain/loss under the value; no percentage at a start of $0.00.
 */
@Composable
private fun DayFigures(day: DayLineModel) {
    val color = gainLossColor(daySign(day))
    Column(horizontalAlignment = Alignment.End) {
        Text(text = day.text, style = typeStyle("body"), color = color, textAlign = TextAlign.End)
        day.percent?.let {
            Text(text = stringResource(R.string.holdings_day_percent, it), style = typeStyle("small"), color = color, textAlign = TextAlign.End)
        }
    }
}

/** The value column: its value, its gain/loss or "no price, at cost", and "stale, as of" (the 1-day has its own column). */
@Composable
private fun HoldingFigures(holding: PortfolioHoldingRowModel) {
    val colors = AtsTheme.colors
    val gain = holding.gain
    Column(horizontalAlignment = Alignment.End) {
        Text(text = holding.value, style = typeStyle("body"), color = colors.text, textAlign = TextAlign.End)
        if (!holding.soldOut) {
            when (gain) {
                is GainModel.Figure ->
                    Text(
                        text = gainFigures(gain),
                        style = typeStyle("small"),
                        color = gainLossColor(sign(gain)),
                        textAlign = TextAlign.End,
                    )

                GainModel.NoPrice ->
                    Text(
                        text = stringResource(R.string.holding_no_price),
                        style = typeStyle("small"),
                        color = colors.textSecondary,
                        textAlign = TextAlign.End,
                    )
            }
        }
        holding.staleAsOf?.let {
            Text(
                text = stringResource(R.string.holding_row_stale, it),
                style = typeStyle("oneDay"),
                color = colors.textSecondary,
                textAlign = TextAlign.End,
            )
        }
    }
}

/**
 * "1 share" only when the quantity as shown is exactly "1", otherwise "0 shares", "10 shares", "2.5 shares" (section 6
 * quantity format; 12 decision 4): Android's plural strings take whole numbers only, so the shown text decides.
 */
@Composable
internal fun sharesText(shares: Fraction): String {
    val shown = Quantity.format(shares)
    return stringResource(if (shown == "1") R.string.holding_share_one else R.string.holding_shares, shown)
}

/** As [sharesText], for a quantity as typed. */
@Composable
internal fun sharesText(shares: BigDecimal): String = sharesText(Fraction.of(shares))
