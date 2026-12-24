package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class BoutChemistry(
    val boutId: String,
    val matchupLabel: String,
    val styleBonus: Int,
    val rankingBonus: Int,
    val rivalryHeat: Int,
    val chemistryScore: Int,
    val isRivalry: Boolean
)

data class CardFinancialProjection(
    val projectedHype: Int,
    val cardChemistry: Int,
    val chemistryGrade: String,
    val rankingScore: Int,
    val rivalryScore: Int,
    val styleScore: Int,
    val mixedRulesBonus: Int,
    val attendance: Int,
    val attendancePct: Int,
    val ticketGate: Long,
    val ppvBuys: Long,
    val ppvRevenue: Long,
    val broadcastRevenue: Long,
    val estimatedPurses: Long,
    val siteFee: Long,
    val commissionFee: Long,
    val totalRevenue: Long,
    val totalExpenses: Long,
    val projectedNetProfit: Long,
    val boutBreakdown: Map<String, BoutChemistry>,
    val isCoPromoted: Boolean = false,
    val ppvSplitPct: Int = 100,
    val coPromoBuyrateBonusPct: Int = 0
)

object EventProjectionEngine {

    fun calculateBoutChemistry(
        red: Fighter,
        blue: Fighter,
        division: Division?,
        rivalries: List<Rivalry>,
        boutId: String = "",
        isTitleFight: Boolean = false
    ): BoutChemistry {
        val (styleLabel, styleBonus) = evaluateStyleMatchup(red, blue)

        val redRankScore = rankValue(red, division)
        val blueRankScore = rankValue(blue, division)
        val rankingBonus = ((redRankScore + blueRankScore) / 2.0 + if (isTitleFight) 10 else 0).roundToInt().coerceIn(0, 35)

        val activeRivalry = rivalries.firstOrNull {
            (it.fighterAId == red.id && it.fighterBId == blue.id) ||
                (it.fighterAId == blue.id && it.fighterBId == red.id)
        }
        val isRival = activeRivalry != null || red.isRivalWith(blue.id) || blue.isRivalWith(red.id)
        val heat = when {
            activeRivalry != null -> activeRivalry.heat
            isRival -> 82
            else -> 0
        }

        val parityBonus = (12 - abs(red.overall - blue.overall)).coerceIn(0, 12)
        val starAvg = (red.starPower + blue.starPower) / 2.0
        val total = (40 + styleBonus + (rankingBonus * 0.65) + (heat * 0.25) + parityBonus + (starAvg * 0.14))
            .roundToInt()
            .coerceIn(35, 100)

        return BoutChemistry(
            boutId = boutId,
            matchupLabel = styleLabel,
            styleBonus = styleBonus,
            rankingBonus = rankingBonus,
            rivalryHeat = heat,
            chemistryScore = total,
            isRivalry = isRival
        )
    }

    fun evaluateStyleMatchup(red: Fighter, blue: Fighter): Pair<String, Int> {
        val pair = setOf(red.archetype, blue.archetype)
        return when {
            pair == setOf(Archetype.KNOCKOUT_ARTIST.label, Archetype.COUNTER_STRIKER.label) ->
                "High-Voltage Sniper Duel" to 18
            pair == setOf(Archetype.DAGESTANI_WRESTLER.label, Archetype.BJJ_WIZARD.label) ->
                "Elite Grappling Chess" to 17
            pair == setOf(Archetype.PRESSURE_BOXER.label, Archetype.DUTCH_KICKBOXER.label) ->
                "Standup War" to 18
            pair == setOf(Archetype.KNOCKOUT_ARTIST.label, Archetype.PRESSURE_BOXER.label) ->
                "Guaranteed Slugfest" to 20
            pair == setOf(Archetype.BJJ_WIZARD.label, Archetype.LEG_LOCK_SPECIALIST.label) ->
                "Submission Showcase" to 16
            red.archetype == Archetype.KNOCKOUT_ARTIST.label && blue.archetype == Archetype.KNOCKOUT_ARTIST.label ->
                "Double KO Threat" to 19
            red.archetype == Archetype.ALL_ROUNDER.label || blue.archetype == Archetype.ALL_ROUNDER.label ->
                "Balanced Style Clash" to 12
            red.archetype == blue.archetype ->
                "Mirror Stylistic Test" to 10
            else -> "Classic Contrast" to 14
        }
    }

    fun projectEvent(state: GameState, event: FightEvent): CardFinancialProjection {
        val eventType = event.eventTypeEnum
        val broadcastTier = event.broadcastEnum
        val cityPreset = HostCityPresets.forCity(event.city)
        val ticketMultiplier = cityPreset?.ticketMultiplier ?: 1.0

        val breakdown = mutableMapOf<String, BoutChemistry>()
        var weightedHypeSum = 0.0
        var totalWeight = 0.0
        var estPurses = 0L
        var rankingTotal = 0
        var rivalryTotal = 0
        var styleTotal = 0
        val usedDisciplines = mutableSetOf<String>()

        event.bouts.forEach { bout ->
            val red = state.roster.firstOrNull { it.id == bout.redFighterId }
            val blue = state.roster.firstOrNull { it.id == bout.blueFighterId }
            usedDisciplines += bout.discipline

            val redShow = state.contracts.firstOrNull { it.fighterId == bout.redFighterId }?.showPurse ?: 40_000L
            val blueShow = state.contracts.firstOrNull { it.fighterId == bout.blueFighterId }?.showPurse ?: 40_000L
            estPurses += redShow + blueShow + bout.purseBonus

            if (red != null && blue != null) {
                val div = state.divisions.firstOrNull { it.id == bout.divisionId }
                val chem = calculateBoutChemistry(red, blue, div, state.media.rivalries, bout.id, bout.isTitleFight)
                breakdown[bout.id] = chem
                val w = bout.slotEnum.hypeWeight
                weightedHypeSum += chem.chemistryScore * w
                totalWeight += w
                rankingTotal += chem.rankingBonus
                rivalryTotal += chem.rivalryHeat
                styleTotal += chem.styleBonus
            }
        }

        val boutCount = event.bouts.size.coerceAtLeast(1)
        val baseCardChem = if (totalWeight > 0) (weightedHypeSum / totalWeight).roundToInt() else 45
        val mixedBonus = if (event.isMixedRules && usedDisciplines.size >= 2) (usedDisciplines.size * 3).coerceAtMost(10) else 0
        val depthBonus = (event.bouts.size * 2).coerceAtMost(10)
        val cardChemistry = (baseCardChem + mixedBonus + (if (event.bouts.isNotEmpty()) 0 else -15)).coerceIn(25, 100)

        val projectedHype = (
            (event.hype * 0.35) +
                (cardChemistry * 0.50) +
                (event.marketingSpend / 35_000.0).coerceAtMost(8.0) +
                depthBonus +
                mixedBonus +
                PerformanceInstituteEngine.hypeBonus(state.performanceInstitute)
            ).roundToInt().coerceIn(25, 100)

        val chemGrade = when {
            cardChemistry >= 88 -> "BLOCKBUSTER"
            cardChemistry >= 78 -> "ELECTRIC"
            cardChemistry >= 66 -> "SOLID"
            cardChemistry >= 52 -> "WARMUP"
            else -> "THIN CARD"
        }

        val fillRatio = ((projectedHype * 0.62 + state.promotion.reputation * 0.42 + (if (eventType == EventType.INTERNATIONAL_STADIUM) 6.0 else 0.0)) / 100.0)
            .coerceIn(0.38, 1.0)
        val attendance = (event.arenaCapacity * fillRatio).roundToInt()
        val baseTicket = when (state.promotion.ticketPriceTier) {
            1 -> 95.0
            3 -> 235.0
            else -> 155.0
        }
        val ticketGate = (attendance * baseTicket * ticketMultiplier).toLong()

        val rivalClashMult = if (VenueBookingEngine.hasRivalPpvConflict(state.promotion.week, event.week)) 0.75 else 1.0
        val rawPpv = (
            state.promotion.fanBase * 0.042 *
                broadcastTier.ppvMultiplier *
                eventType.ppvMultiplier *
                (projectedHype / 76.0) *
                state.media.hypeMultiplier *
                event.coPromoBuyrateMultiplier *
                rivalClashMult *
                PerformanceInstituteEngine.ppvBuyrateMultiplier(state.performanceInstitute)
            ).toLong()
        val ppvBuys = if (event.bouts.isEmpty()) 0L else max(8_000L, rawPpv)
        val ppvShareRatio = event.ppvSplitPct.coerceIn(50, 100) / 100.0
        val ppvRev = (ppvBuys * state.promotion.ppvPriceDollars * 0.48 * ppvShareRatio).toLong()
        val broadcastRev = broadcastTier.rightsPerEvent + eventType.broadcastBonus
        val commissionFee = ((ticketGate + broadcastRev) * state.commission.sanctioningFeePct).toLong()
        val totalRev = ticketGate + ppvRev + broadcastRev
        val totalExp = estPurses + event.siteFee + commissionFee + state.commission.testingEnum.costPerEvent

        return CardFinancialProjection(
            projectedHype = projectedHype,
            cardChemistry = cardChemistry,
            chemistryGrade = chemGrade,
            rankingScore = if (event.bouts.isEmpty()) 0 else (rankingTotal / boutCount).coerceIn(0, 35),
            rivalryScore = if (event.bouts.isEmpty()) 0 else (rivalryTotal / boutCount).coerceIn(0, 100),
            styleScore = if (event.bouts.isEmpty()) 0 else (styleTotal / boutCount).coerceIn(0, 20),
            mixedRulesBonus = mixedBonus,
            attendance = attendance,
            attendancePct = (fillRatio * 100.0).roundToInt(),
            ticketGate = ticketGate,
            ppvBuys = ppvBuys,
            ppvRevenue = ppvRev,
            broadcastRevenue = broadcastRev,
            estimatedPurses = estPurses,
            siteFee = event.siteFee,
            commissionFee = commissionFee,
            totalRevenue = totalRev,
            totalExpenses = totalExp,
            projectedNetProfit = totalRev - totalExp,
            boutBreakdown = breakdown,
            isCoPromoted = event.isCoPromoted,
            ppvSplitPct = event.ppvSplitPct,
            coPromoBuyrateBonusPct = ((event.coPromoBuyrateMultiplier - 1.0) * 100.0).roundToInt().coerceAtLeast(0)
        )
    }

    private fun rankValue(fighter: Fighter, division: Division?): Int = when {
        fighter.isChampion -> 25
        division?.interimChampionId == fighter.id -> 20
        fighter.ranking in 1..3 -> 16
        fighter.ranking in 4..10 -> 11
        fighter.ranking in 11..15 -> 7
        else -> 4
    }
}
