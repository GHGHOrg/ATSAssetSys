package app.ghghorg.atsassets.ui

import app.ghghorg.atsassets.core.DayChange
import app.ghghorg.atsassets.core.Fraction
import app.ghghorg.atsassets.core.Holding
import app.ghghorg.atsassets.core.Money
import app.ghghorg.atsassets.core.Portfolio
import app.ghghorg.atsassets.core.Price
import app.ghghorg.atsassets.core.UnrealizedGains
import app.ghghorg.atsassets.core.Valuation

/*
 * Overall as the screen draws it (view 1, wireframe 01 state A; CR2, 16c): net worth with its price age line, the refresh
 * state and each portfolio with its figures. Plain Kotlin: the screen picks the approved string and puts these in.
 */

/** One portfolio on Overall (wireframe 01 marker 4): its name and its figures as the Portfolios list has them. */
data class OverallPortfolioRowModel(
    val id: String,
    val name: String,
    val figures: PortfolioFiguresModel,
)

/**
 * CR13 (51), AC-79: the net worth card's unrealized gain/loss (wireframes 01 and 02 marker 1 or 2), shown as a portfolio's
 * (CR6): [gain] with its percentage over the cost of the holdings that have one; [allAtCost] while there are shares and
 * none of them has a price, for "(all holdings at cost)" (09 wording 4).
 */
data class NetWorthGainModel(
    val gain: GainModel.Figure,
    val allAtCost: Boolean,
)

/** CR13 (51): the card's unrealized line from K3's net worth figure (4.8); the same on Overall and Net Worth (Total). */
object NetWorthGain {
    fun of(
        holdings: List<Holding>,
        prices: Map<String, Price>,
    ): NetWorthGainModel {
        val withShares = holdings.filter { it.shares.signum() > 0 }
        return NetWorthGainModel(
            gain = HoldingDetail.gainOf(UnrealizedGains.ofNetWorth(holdings, prices)) as GainModel.Figure,
            allAtCost = withShares.isNotEmpty() && withShares.none { prices[it.ticker] != null },
        )
    }
}

/**
 * Net worth (marker 2) as "$10,880.00" and its digits for TalkBack, the age of the oldest price used in it with "some
 * stale" (4.8; 16b decision 1), null when no price is used; the refresh state (markers 2 and 5; 16c decision 1); and the
 * portfolios in the order they were created. CR5 (41): [investments], the sum of every portfolio's value (4.8). CR13
 * (51): [unrealized], net worth's unrealized gain/loss under Investments.
 */
data class OverallModel(
    val netWorth: String,
    val spokenNetWorth: String,
    val investments: String,
    val spokenInvestments: String,
    val unrealized: NetWorthGainModel,
    val prices: PricesAsOfModel?,
    val refresh: PriceRefreshModel,
    val portfolios: List<OverallPortfolioRowModel>,
    // CR5 (41): net worth's 1-day line, the sum over every holding that has one; null for none (4.8).
    val day: DayLineModel? = null,
)

/**
 * CR5 (41): Investments, net worth without cash (4.8): every portfolio's value, its holdings at their price or at cost,
 * summed exactly; the caller rounds it once (4.10). The net worth card on Overall and on Net Worth (Total) shows it.
 */
object Investments {
    fun of(
        portfolios: List<Portfolio>,
        holdingsOf: (String) -> List<Holding>,
        prices: Map<String, Price>,
    ): Fraction = portfolios.fold(Fraction.ZERO) { sum, portfolio ->
        holdingsOf(portfolio.id).fold(sum) { total, holding -> total + Valuation.valued(holding, prices[holding.ticker]).value }
    }
}

object Overall {
    fun of(
        netWorth: Fraction,
        holdings: List<Holding>,
        portfolios: List<Portfolio>,
        holdingsOf: (String) -> List<Holding>,
        prices: Map<String, Price>,
        refresh: PriceRefreshModel,
        days: Map<Pair<String, String>, DayChange?> = emptyMap(),
    ): OverallModel {
        val shown = Money.format(netWorth)
        val investments = Money.format(Investments.of(portfolios, holdingsOf, prices))
        return OverallModel(
            netWorth = shown,
            spokenNetWorth = shown.replace("$", ""),
            investments = investments,
            spokenInvestments = investments.substringAfter('$'),
            unrealized = NetWorthGain.of(holdings, prices),
            prices = PortfolioFigures.pricesAsOf(holdings, prices),
            refresh = refresh,
            portfolios = portfolios.map { OverallPortfolioRowModel(it.id, it.name, PortfolioFigures.of(holdingsOf(it.id), prices, days)) },
            day = PortfolioFigures.dayOf(holdings, days),
        )
    }
}
