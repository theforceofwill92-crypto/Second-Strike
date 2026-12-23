package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Commissioner Debug & Event Tester Sandbox Engine.
 * Safely mutates GameState so every system can be tested on demand without breaking persistence.
 */
object SandboxDebugEngine {

    fun listAllCrises(state: GameState): List<Crisis> =
        CrisisEventEngine.allCrises(state, state.promotion.week, Random(42L))

    fun triggerCrisisAt(state: GameState, index: Int): Pair<GameState, Crisis?> {
        val all = listAllCrises(state)
        val picked = all.getOrNull(index) ?: all.firstOrNull() ?: return state to null
        val unique = picked.copy(id = DynastyEngine.uid("cr_dbg"), week = state.promotion.week)
        val updated = state.copy(
            crises = (listOf(unique) + state.crises).take(28),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to unique
    }

    fun triggerRandomWeighInMiss(state: GameState): FightWeekSession? {
        val event = state.events.firstOrNull { !it.completed && it.bouts.isNotEmpty() } ?: return null
        val bout = event.bouts.first()
        val offender = state.roster.firstOrNull { it.id == bout.redFighterId } ?: return null
        val opponent = state.roster.firstOrNull { it.id == bout.blueFighterId } ?: return null
        val overLbs = 2.6
        val finePct = 25
        val showPurse = state.contracts.firstOrNull { it.fighterId == offender.id }?.showPurse ?: 80_000L
        val fineAmt = ((showPurse * finePct) / 100.0).roundToInt().toLong()
        val disruption = FightWeekDisruption.MissedWeight(
            id = DynastyEngine.uid("mw_dbg"),
            boutId = bout.id,
            fighterId = offender.id,
            fighterName = offender.name,
            opponentName = opponent.name,
            weightOverLbs = overLbs,
            isTitleFight = bout.isTitleFight,
            isChampion = offender.isChampion,
            cutDifficulty = offender.attributes.weightCutDifficulty,
            finePct = finePct,
            fineAmount = fineAmt
        )
        return FightWeekSession(
            eventId = event.id,
            eventTitle = event.title,
            currentDay = FightWeekDay.FRIDAY,
            logs = listOf(
                FightWeekLogEntry(
                    FightWeekDay.FRIDAY, "SANDBOX SCALE MISS",
                    "${offender.name} missed weight by +$overLbs lbs vs. ${opponent.name}!",
                    isAlert = true
                )
            ),
            activeDisruption = disruption,
            disruptionsTriggered = 1,
            weighInHandled = true
        )
    }

    fun triggerMainEventInjury(state: GameState): FightWeekSession? {
        val event = state.events.firstOrNull { !it.completed && it.bouts.isNotEmpty() } ?: return null
        val bout = event.bouts.firstOrNull { it.slotEnum == BoutSlot.MAIN_EVENT } ?: event.bouts.first()
        val out = state.roster.firstOrNull { it.id == bout.redFighterId } ?: return null
        val opp = state.roster.firstOrNull { it.id == bout.blueFighterId } ?: return null
        val bookedIds = event.bouts.flatMap { listOf(it.redFighterId, it.blueFighterId) }.toSet()
        val div = state.divisions.firstOrNull { it.id == bout.divisionId }
        val replacements = state.roster
            .filter { it.id !in bookedIds && it.isAvailableToFight && it.canCompeteIn(bout.disciplineEnum) && it.gender == out.gender }
            .take(5)
            .map { f ->
                val chem = EventProjectionEngine.calculateBoutChemistry(f, opp, div, state.media.rivalries, isTitleFight = bout.isTitleFight)
                ReplacementCandidate(
                    fighter = f,
                    bonusPurse = 65_000L,
                    hypeDelta = ((f.starPower - out.starPower) / 3).coerceIn(-10, 14),
                    matchupLabel = chem.matchupLabel,
                    isRival = chem.isRivalry,
                    readinessNote = "Sandbox Short Notice"
                )
            }
        val disruption = FightWeekDisruption.InjuryWithdrawal(
            id = DynastyEngine.uid("inj_dbg"),
            boutId = bout.id,
            slotLabel = bout.slotEnum.label,
            withdrawnFighterId = out.id,
            withdrawnFighterName = out.name,
            opponentFighterId = opp.id,
            opponentName = opp.name,
            injuryReason = "Sandbox Test: Torn meniscus in final sparring",
            recoveryWeeks = 5,
            boutDiscipline = bout.disciplineEnum,
            isTitleFight = bout.isTitleFight,
            eligibleReplacements = replacements
        )
        return FightWeekSession(
            eventId = event.id,
            eventTitle = event.title,
            currentDay = FightWeekDay.WEDNESDAY,
            logs = listOf(
                FightWeekLogEntry(
                    FightWeekDay.WEDNESDAY, "SANDBOX INJURY ALERT",
                    "${out.name} pulled from ${bout.slotEnum.label} vs. ${opp.name}!",
                    isAlert = true
                )
            ),
            activeDisruption = disruption,
            disruptionsTriggered = 1,
            injuryHandled = true
        )
    }

    fun triggerDrugHearing(state: GameState, fighterId: String?): Pair<PendingDrugHearing?, String> {
        val target = fighterId?.let { id -> state.roster.firstOrNull { it.id == id } }
            ?: state.roster.firstOrNull { it.statusEnum == FighterStatus.ACTIVE }
            ?: return null to "No fighter available for PED hearing."
        val hearing = CommissionRegulatoryEngine.buildHearingForFighter(state, target, HearingSource.OUT_OF_COMPETITION)
        return hearing to "SANDBOX: Positive PED test hearing opened for ${target.name}."
    }

    fun buildSandboxPressConference(state: GameState): PressConferenceSession {
        val event = state.events.firstOrNull { it.bouts.isNotEmpty() } ?: state.events.first()
        val live = FightSimulator.simulateEvent(state, event)
        return MediaHubEngine.buildPressConference(state, live)
    }

    fun injectBudget(state: GameState, amount: Long = 5_000_000L): Pair<GameState, String> =
        state.copy(
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance + amount,
                totalRevenue = state.finances.totalRevenue + amount,
                transactions = (listOf(
                    FinancialTransaction(
                        DynastyEngine.uid("tx_dbg"), state.promotion.week,
                        "Sandbox Investor Injection", "Sandbox", amount, TransactionType.REVENUE.name
                    )
                ) + state.finances.transactions).take(60)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "SANDBOX: Injected +${DynastyEngine.formatMoneyShort(amount)} budget!"

    fun clearAllMedicalSuspensions(state: GameState): Pair<GameState, String> {
        val clearedCount = state.roster.count { it.statusEnum == FighterStatus.INJURED || it.medicalSuspensionDays > 0 }
        val updatedRoster = state.roster.map { f ->
            if (f.statusEnum == FighterStatus.INJURED || f.medicalSuspensionDays > 0) {
                f.copy(
                    status = FighterStatus.ACTIVE.name,
                    recoveryWeeks = 0,
                    medicalSuspensionDays = 0,
                    statusNote = "Medically cleared (Sandbox)"
                )
            } else f
        }
        val remainingSusp = state.commission.activeSuspensions.filterNot { it.reason.startsWith("Medical:") }
        return state.copy(
            roster = updatedRoster,
            commission = state.commission.copy(activeSuspensions = remainingSusp),
            savedAtMillis = System.currentTimeMillis()
        ) to "SANDBOX: Cleared $clearedCount medical hold(s)."
    }

    fun maxMoraleAllFighters(state: GameState): Pair<GameState, String> =
        state.copy(
            roster = state.roster.map { f ->
                if (f.statusEnum != FighterStatus.RETIRED) f.copy(morale = 100) else f
            },
            savedAtMillis = System.currentTimeMillis()
        ) to "SANDBOX: All fighters set to 100% morale!"

    fun advance30Days(state: GameState): Pair<GameState, String> {
        var cur = state
        var lastMsg = ""
        repeat(4) { i ->
            val (next, msg) = DynastyEngine.advanceWeek(cur, System.currentTimeMillis() + i * 997L)
            cur = next
            lastMsg = msg
        }
        return cur to "SANDBOX: +30 days (Week ${cur.promotion.week}, Yr ${cur.promotion.year}) • $lastMsg"
    }
}
