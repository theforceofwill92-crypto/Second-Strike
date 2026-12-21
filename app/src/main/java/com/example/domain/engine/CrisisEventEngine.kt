package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

data class CrisisOutcomeSummary(
    val crisisTitle: String,
    val chosenLabel: String,
    val resolutionSummary: String,
    val outcomeDialogue: String,
    val cashDelta: Long,
    val moraleDelta: Int,
    val rivalryHeatDelta: Int,
    val commissionDelta: Int,
    val hypeDelta: Int,
    val reputationDelta: Int
)

object CrisisEventEngine {

    fun allPart1Crises(state: GameState, week: Int = state.promotion.week, rng: Random = Random.Default): List<Crisis> {
        val active = state.roster.filter { it.statusEnum == FighterStatus.ACTIVE }
        if (active.size < 2) return emptyList()
        val event = state.events.firstOrNull { !it.completed }

        // Prefer a real rival pair if available for maximum authenticity
        val rivalPair = state.media.rivalries.shuffled(rng).firstNotNullOfOrNull { riv ->
            val fa = active.firstOrNull { it.id == riv.fighterAId }
            val fb = active.firstOrNull { it.id == riv.fighterBId }
            if (fa != null && fb != null) fa to fb else null
        }
        val pair = rivalPair ?: run {
            val shuffled = active.shuffled(rng)
            shuffled[0] to shuffled[1]
        }
        return CrisisTemplatesPart1A.build(week, pair.first, pair.second, event) +
            CrisisTemplatesPart1B.build(week, pair.first, pair.second, event) +
            CrisisTemplatesPart2A.build(week, pair.first, pair.second, event) +
            CrisisTemplatesPart2B.build(week, pair.first, pair.second, event)
    }

    fun allCrises(state: GameState, week: Int = state.promotion.week, rng: Random = Random.Default): List<Crisis> =
        allPart1Crises(state, week, rng)

    fun pickNextPart1Crisis(state: GameState, week: Int = state.promotion.week, rng: Random = Random.Default): Crisis? {
        val all = allPart1Crises(state, week, rng)
        if (all.isEmpty()) return null
        val existingTitles = state.crises.map { it.title }.toSet()
        val unseen = all.filter { it.title !in existingTitles }
        return (if (unseen.isNotEmpty()) unseen else all).random(rng)
    }

    fun triggerNewCrisisModal(state: GameState, seed: Long = System.currentTimeMillis()): Pair<GameState, Crisis?> {
        val crisis = pickNextPart1Crisis(state, state.promotion.week, Random(seed)) ?: return state to null
        val uniqueCrisis = crisis.copy(id = DynastyEngine.uid("cr"))
        val updated = state.copy(
            crises = (listOf(uniqueCrisis) + state.crises).take(24),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to uniqueCrisis
    }

    fun resolveCrisisWithOutcome(
        state: GameState,
        crisisId: String,
        optionId: String
    ): Triple<GameState, CrisisOutcomeSummary?, String> {
        val crisis = state.crises.firstOrNull { it.id == crisisId && !it.resolved }
            ?: return Triple(state, null, "Crisis already resolved.")
        val option = crisis.options.firstOrNull { it.id == optionId }
            ?: return Triple(state, null, "Option not found.")

        val updatedCrises = state.crises.map {
            if (it.id == crisisId) it.copy(resolved = true, resolvedSummary = option.resolutionSummary) else it
        }

        // Update morale, suspensions, and injuries on involved fighter(s)
        val updatedRoster = state.roster.map { f ->
            when {
                f.id == crisis.relatedFighterId -> f.copy(
                    morale = (f.morale + option.moraleDelta).coerceIn(10, 100),
                    status = when {
                        option.suspendFighterWeeks > 0 -> FighterStatus.SUSPENDED.name
                        option.injureFighterWeeks > 0 -> FighterStatus.INJURED.name
                        else -> f.status
                    },
                    recoveryWeeks = max(f.recoveryWeeks, max(option.suspendFighterWeeks, option.injureFighterWeeks)),
                    medicalSuspensionDays = if (option.injureFighterWeeks > 0) max(f.medicalSuspensionDays, option.injureFighterWeeks * 7) else f.medicalSuspensionDays,
                    statusNote = when {
                        option.suspendFighterWeeks > 0 -> "Suspended via crisis ruling"
                        option.injureFighterWeeks > 0 -> "Medical hold (${option.injureFighterWeeks} wks)"
                        else -> f.statusNote
                    }
                )
                f.id == crisis.relatedOpponentId && option.moraleDelta != 0 -> f.copy(
                    morale = (f.morale + option.moraleDelta / 2).coerceIn(10, 100)
                )
                else -> f
            }
        }

        // Update event / PPV hype
        val updatedEvents = if (option.hypeDelta != 0) {
            val targetId = crisis.relatedEventId ?: state.events.firstOrNull { !it.completed }?.id
            state.events.map { ev ->
                if (ev.id == targetId && !ev.completed) ev.copy(hype = (ev.hype + option.hypeDelta).coerceIn(15, 100)) else ev
            }
        } else state.events

        // Update rivalry heat & media multiplier
        val existingRivalryIdx = if (crisis.relatedFighterId != null && crisis.relatedOpponentId != null) {
            state.media.rivalries.indexOfFirst {
                (it.fighterAId == crisis.relatedFighterId && it.fighterBId == crisis.relatedOpponentId) ||
                    (it.fighterAId == crisis.relatedOpponentId && it.fighterBId == crisis.relatedFighterId)
            }
        } else -1

        val updatedRivalries = state.media.rivalries.toMutableList()
        if (option.rivalryHeatDelta != 0) {
            if (existingRivalryIdx >= 0) {
                val r = updatedRivalries[existingRivalryIdx]
                updatedRivalries[existingRivalryIdx] = r.copy(heat = (r.heat + option.rivalryHeatDelta).coerceIn(10, 100))
            } else if (crisis.relatedFighterId != null && crisis.relatedOpponentId != null) {
                val fa = state.roster.firstOrNull { it.id == crisis.relatedFighterId }
                updatedRivalries.add(
                    0,
                    Rivalry(
                        id = DynastyEngine.uid("riv"),
                        fighterAId = crisis.relatedFighterId,
                        fighterBId = crisis.relatedOpponentId,
                        discipline = fa?.primaryDiscipline ?: Discipline.MMA.name,
                        heat = (45 + option.rivalryHeatDelta).coerceIn(25, 100),
                        tagline = "Ignited by ${crisis.title}",
                        active = true
                    )
                )
            }
        }
        val nextHypeMult = (state.media.hypeMultiplier + option.rivalryHeatDelta * 0.004 + option.hypeDelta * 0.003).coerceIn(0.80, 1.85)

        val updatedSuspensions = if (option.suspendFighterWeeks > 0 && crisis.relatedFighterId != null) {
            val f = state.roster.firstOrNull { it.id == crisis.relatedFighterId }
            if (f != null) state.commission.activeSuspensions + SuspensionEntry(f.id, f.name, crisis.title, option.suspendFighterWeeks, option.fineAmount, false)
            else state.commission.activeSuspensions
        } else state.commission.activeSuspensions

        val tx = if (option.cashDelta != 0L) {
            listOf(
                FinancialTransaction(
                    DynastyEngine.uid("tx"), state.promotion.week,
                    "Crisis Ruling: ${crisis.title}", "Crisis",
                    abs(option.cashDelta),
                    if (option.cashDelta > 0) TransactionType.REVENUE.name else TransactionType.EXPENSE.name
                )
            )
        } else emptyList()

        val headline = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "DRAMA",
            "${crisis.category}: ${option.label}",
            option.resolutionSummary
        )

        val updatedState = state.copy(
            promotion = state.promotion.copy(
                reputation = (state.promotion.reputation + option.reputationDelta).coerceIn(5, 100),
                commissionStanding = (state.promotion.commissionStanding + option.commissionDelta).coerceIn(5, 100)
            ),
            roster = updatedRoster,
            events = updatedEvents,
            crises = updatedCrises,
            commission = state.commission.copy(
                activeSuspensions = updatedSuspensions,
                auditLogs = (listOf(CommissionPolicyLog(DynastyEngine.uid("log"), state.promotion.week, crisis.title, option.label, option.commissionDelta >= 0)) + state.commission.auditLogs).take(30)
            ),
            media = state.media.copy(
                socialSentiment = (state.media.socialSentiment + option.reputationDelta).coerceIn(15, 100),
                hypeMultiplier = nextHypeMult,
                rivalries = updatedRivalries.take(16),
                headlines = (listOf(headline) + state.media.headlines).take(30)
            ),
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance + option.cashDelta,
                totalRevenue = state.finances.totalRevenue + max(0L, option.cashDelta),
                totalExpenses = state.finances.totalExpenses + max(0L, -option.cashDelta),
                transactions = (tx + state.finances.transactions).take(60)
            ),
            savedAtMillis = System.currentTimeMillis()
        )

        val outcome = CrisisOutcomeSummary(
            crisisTitle = crisis.title,
            chosenLabel = option.label,
            resolutionSummary = option.resolutionSummary,
            outcomeDialogue = option.outcomeDialogue,
            cashDelta = option.cashDelta,
            moraleDelta = option.moraleDelta,
            rivalryHeatDelta = option.rivalryHeatDelta,
            commissionDelta = option.commissionDelta,
            hypeDelta = option.hypeDelta,
            reputationDelta = option.reputationDelta
        )
        return Triple(updatedState, outcome, option.resolutionSummary)
    }
}
