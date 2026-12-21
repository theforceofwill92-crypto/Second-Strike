package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.max
import kotlin.math.roundToInt

data class MediaRightsDeal(
    val id: String,
    val partnerName: String,
    val tier: BroadcastTier,
    val termYears: Int,
    val signingBonus: Long,
    val rightsPerEvent: Long,
    val minStarPowerAvg: Int,
    val ppvMultiplier: Double,
    val clauseSummary: String
)

data class RivalPoachingBid(
    val id: String,
    val rivalPromotion: String,
    val fighter: Fighter,
    val offerPurse: Long,
    val counterCost: Long,
    val urgencyLabel: String,
    val isFreeAgent: Boolean
)

object FinanceBroadcastEngine {

    val mediaDealCatalog: List<MediaRightsDeal> = listOf(
        MediaRightsDeal(
            id = "deal_regional",
            partnerName = "Regional Cable Network",
            tier = BroadcastTier.REGIONAL,
            termYears = 2,
            signingBonus = 120_000L,
            rightsPerEvent = 320_000L,
            minStarPowerAvg = 65,
            ppvMultiplier = 1.0,
            clauseSummary = "Top-5 star average ≥ 65 • Flexible regional windows"
        ),
        MediaRightsDeal(
            id = "deal_pulse",
            partnerName = "Pulse+ Streaming",
            tier = BroadcastTier.STREAMING,
            termYears = 3,
            signingBonus = 380_000L,
            rightsPerEvent = 620_000L,
            minStarPowerAvg = 74,
            ppvMultiplier = 1.25,
            clauseSummary = "Top-5 star average ≥ 74 • Global mobile simulcast"
        ),
        MediaRightsDeal(
            id = "deal_network",
            partnerName = "Prime Sports Network",
            tier = BroadcastTier.NATIONAL_TV,
            termYears = 4,
            signingBonus = 720_000L,
            rightsPerEvent = 1_050_000L,
            minStarPowerAvg = 80,
            ppvMultiplier = 1.45,
            clauseSummary = "Top-5 star average ≥ 80 • 12 marquee main events/yr"
        ),
        MediaRightsDeal(
            id = "deal_sovereign",
            partnerName = "Crown Sovereign PPV",
            tier = BroadcastTier.GLOBAL_PPV,
            termYears = 5,
            signingBonus = 1_400_000L,
            rightsPerEvent = 1_850_000L,
            minStarPowerAvg = 85,
            ppvMultiplier = 1.85,
            clauseSummary = "Top-5 star average ≥ 85 • Worldwide stadium exclusivity"
        )
    )

    fun topStarPowerAverage(state: GameState): Int {
        val top5 = state.roster.filter { it.statusEnum != FighterStatus.FREE_AGENT }
            .sortedByDescending { it.drawPower }
            .take(5)
        if (top5.isEmpty()) return 0
        return top5.map { it.drawPower }.average().roundToInt()
    }

    fun signMediaDeal(state: GameState, dealId: String): Pair<GameState, String> {
        val deal = mediaDealCatalog.firstOrNull { it.id == dealId } ?: return state to "Rights deal not found."
        val avgStar = topStarPowerAverage(state)
        if (avgStar < deal.minStarPowerAvg) {
            return state to "Clause failed: Top-5 StarPower avg is $avgStar (requires ≥ ${deal.minStarPowerAvg})."
        }
        if (state.finances.activeMediaDealId == deal.id && state.finances.mediaDealYearsLeft > 1) {
            return state to "Already signed with ${deal.partnerName} (${state.finances.mediaDealYearsLeft} yrs left)."
        }

        val tx = FinancialTransaction(
            DynastyEngine.uid("tx"), state.promotion.week,
            "Rights Signing Bonus: ${deal.partnerName} (${deal.termYears} yr)",
            "Broadcast", deal.signingBonus, TransactionType.REVENUE.name
        )
        val hd = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "BUSINESS",
            "${state.promotion.name} Inks ${deal.termYears}-Year ${deal.partnerName} Deal",
            "Multi-year rights agreement includes ${DynastyEngine.formatMoneyShort(deal.rightsPerEvent)}/card and a ${deal.minStarPowerAvg}+ star-power guarantee."
        )
        val updated = state.copy(
            promotion = state.promotion.copy(
                broadcastTier = deal.tier.name,
                reputation = (state.promotion.reputation + 4).coerceIn(10, 100)
            ),
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance + deal.signingBonus,
                totalRevenue = state.finances.totalRevenue + deal.signingBonus,
                broadcastRevenueTotal = state.finances.broadcastRevenueTotal + deal.signingBonus,
                activeMediaDealId = deal.id,
                mediaDealYearsLeft = deal.termYears,
                mediaDealLabel = deal.partnerName,
                mediaDealMinStarPower = deal.minStarPowerAvg,
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            media = state.media.copy(headlines = (listOf(hd) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to "Signed ${deal.partnerName} (${deal.termYears} yrs • +${DynastyEngine.formatMoneyShort(deal.signingBonus)} bonus)!"
    }

    fun buildRivalWatchlist(state: GameState): List<RivalPoachingBid> {
        val rivals = listOf("Titan Cage FC", "Iron Ring Boxing", "Zenith Strike GP")
        val freeAgents = state.roster.filter { it.statusEnum == FighterStatus.FREE_AGENT }
            .sortedByDescending { it.overall }
            .take(3)
        val expiringIds = state.contracts.filter { it.fightsRemaining <= 1 }.map { it.fighterId }.toSet()
        val expiring = state.roster.filter { it.id in expiringIds && it.statusEnum == FighterStatus.ACTIVE }
            .sortedByDescending { it.drawPower }
            .take(3)

        val combined = (freeAgents.map { it to true } + expiring.map { it to false }).distinctBy { it.first.id }.take(5)
        return combined.mapIndexed { idx, (f, isFa) ->
            val baseOffer = (f.overall * 1_400L + f.drawPower * 1_100L)
            val rivalOffer = ((baseOffer * (1.0 + (idx % 3) * 0.12)) / 5_000L).toLong() * 5_000L
            val counter = max(25_000L, (rivalOffer * 0.55 / 5_000L).toLong() * 5_000L)
            RivalPoachingBid(
                id = "bid_${f.id}",
                rivalPromotion = rivals[idx % rivals.size],
                fighter = f,
                offerPurse = rivalOffer,
                counterCost = counter,
                urgencyLabel = if (isFa) "FREE AGENT BID" else "EXPIRING CONTRACT",
                isFreeAgent = isFa
            )
        }
    }

    fun counterRivalBid(state: GameState, bid: RivalPoachingBid): Pair<GameState, String> {
        if (state.finances.cashBalance < bid.counterCost) {
            return state to "Need ${DynastyEngine.formatMoneyShort(bid.counterCost)} to outbid ${bid.rivalPromotion}."
        }
        val f = bid.fighter
        val updatedRoster = state.roster.map {
            if (it.id == f.id) it.copy(
                status = FighterStatus.ACTIVE.name,
                morale = (it.morale + 12).coerceIn(10, 100),
                statusNote = "Matched ${bid.rivalPromotion} offer"
            ) else it
        }
        val hasContract = state.contracts.any { it.fighterId == f.id }
        val updatedContracts = if (hasContract) {
            state.contracts.map {
                if (it.fighterId == f.id) it.copy(
                    fightsRemaining = it.fightsRemaining + 3,
                    totalFights = it.totalFights + 3,
                    showPurse = max(it.showPurse, bid.offerPurse)
                ) else it
            }
        } else {
            state.contracts + Contract(
                id = DynastyEngine.uid("ct"),
                fighterId = f.id,
                discipline = f.primaryDiscipline,
                fightsRemaining = 4,
                totalFights = 4,
                showPurse = bid.offerPurse,
                winBonus = bid.offerPurse / 2,
                ppvPointsPct = if (f.drawPower >= 82) 1.5 else 0.0,
                signedWeek = state.promotion.week,
                exclusive = true
            )
        }
        val tx = FinancialTransaction(
            DynastyEngine.uid("tx"), state.promotion.week,
            "Counter-Bid Retention: ${f.name} vs ${bid.rivalPromotion}",
            "Signing", bid.counterCost, TransactionType.EXPENSE.name
        )
        return state.copy(
            roster = updatedRoster,
            contracts = updatedContracts,
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - bid.counterCost,
                totalExpenses = state.finances.totalExpenses + bid.counterCost,
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "Outbid ${bid.rivalPromotion} — ${f.name} locked in (-${DynastyEngine.formatMoneyShort(bid.counterCost)})!"
    }
}
