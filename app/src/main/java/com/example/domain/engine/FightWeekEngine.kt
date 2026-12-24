package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

object FightWeekEngine {

    private val injuryReasons = listOf(
        "Torn meniscus in final wrestling scramble",
        "Severe rib cartilage fracture during sparring",
        "Deep eyebrow laceration requiring stitches",
        "Staph infection flagged by commission physician",
        "Acute hamstring strain hitting pads"
    )

    fun startFightWeek(state: GameState, eventId: String): FightWeekSession? {
        val event = state.events.firstOrNull { it.id == eventId && !it.completed } ?: return null
        if (event.bouts.isEmpty()) return null

        val riskyCutters = event.bouts
            .flatMap { listOfNotNull(state.roster.firstOrNull { f -> f.id == it.redFighterId }, state.roster.firstOrNull { f -> f.id == it.blueFighterId }) }
            .distinctBy { it.id }
            .filter { it.attributes.weightCutDifficulty >= 65 }

        val logs = mutableListOf(
            FightWeekLogEntry(
                FightWeekDay.MONDAY, "CHECK-IN",
                "${event.title} fight week opens in ${event.city}. ${event.bouts.size} bouts scheduled."
            )
        )
        if (riskyCutters.isNotEmpty()) {
            logs += FightWeekLogEntry(
                FightWeekDay.MONDAY, "CUT WATCH",
                "Commission flags ${riskyCutters.joinToString { "${it.name} (${it.attributes.weightCutDifficulty})" }} for elevated weight-cut risk.",
                isAlert = true
            )
        }
        return FightWeekSession(
            eventId = event.id,
            eventTitle = event.title,
            currentDay = FightWeekDay.MONDAY,
            logs = logs
        )
    }

    fun advanceDay(
        state: GameState,
        session: FightWeekSession,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, FightWeekSession> {
        if (session.activeDisruption != null || session.readyForBroadcast) return state to session
        val event = state.events.firstOrNull { it.id == session.eventId } ?: return state to session
        val nextDay = FightWeekDay.entries.getOrNull(session.currentDay.ordinal + 1) ?: return state to session
        val rng = Random(seed)

        var updatedState = state
        val newLogs = session.logs.toMutableList()
        var disruption: FightWeekDisruption? = null
        var hypeDelta = session.hypeDeltaTotal
        var disruptionsCount = session.disruptionsTriggered
        var injuryHandled = session.injuryHandled
        var weighInHandled = session.weighInHandled

        when (nextDay) {
            FightWeekDay.TUESDAY -> {
                updatedState = adjustEventHype(updatedState, event.id, 2)
                hypeDelta += 2
                newLogs.add(0, FightWeekLogEntry(nextDay, "WORKOUTS", "Open workouts packed the plaza (+2 Hype). Early hydration checks underway."))
            }
            FightWeekDay.WEDNESDAY -> {
                val headliners = event.bouts.filter { it.slotEnum in listOf(BoutSlot.MAIN_EVENT, BoutSlot.CO_MAIN) }
                val candidateBout = headliners.firstOrNull()
                val shouldInjure = !injuryHandled && candidateBout != null &&
                    rng.nextDouble() < (0.42 * PerformanceInstituteEngine.injuryWithdrawalMultiplier(updatedState.performanceInstitute))
                if (shouldInjure && candidateBout != null) {
                    val injDisruption = buildInjuryDisruption(updatedState, event, candidateBout, rng)
                    if (injDisruption != null) {
                        disruption = injDisruption
                        disruptionsCount += 1
                        injuryHandled = true
                        newLogs.add(0, FightWeekLogEntry(
                            nextDay, "INJURY ALERT",
                            "${injDisruption.withdrawnFighterName} OUT of ${injDisruption.slotLabel}! ${injDisruption.injuryReason}.",
                            isAlert = true
                        ))
                    }
                } else {
                    newLogs.add(0, FightWeekLogEntry(nextDay, "CAMPS", "All Main & Co-Main camps cleared final hard sparring safely."))
                }
            }
            FightWeekDay.THURSDAY -> {
                val boost = if (event.bouts.any { b ->
                        val r = updatedState.roster.firstOrNull { it.id == b.redFighterId }
                        val bl = updatedState.roster.firstOrNull { it.id == b.blueFighterId }
                        r != null && bl != null && (r.isRivalWith(bl.id) || bl.isRivalWith(r.id))
                    }) 4 else 2
                updatedState = adjustEventHype(updatedState, event.id, boost)
                hypeDelta += boost
                newLogs.add(0, FightWeekLogEntry(nextDay, "PRESSER", "Press conference face-offs went viral (+$boost Hype)."))
            }
            FightWeekDay.FRIDAY -> {
                val missCandidate = if (!weighInHandled) pickWeightMissCandidate(updatedState, event, rng) else null
                if (missCandidate != null) {
                    val (bout, offender, opponent) = missCandidate
                    val overLbs = ((12 + rng.nextInt(44)) / 10.0)
                    val finePct = when {
                        overLbs >= 4.0 -> 30
                        overLbs >= 2.0 -> 25
                        else -> 20
                    }
                    val showPurse = updatedState.contracts.firstOrNull { it.fighterId == offender.id }?.showPurse ?: 80_000L
                    val fineAmt = ((showPurse * finePct) / 100.0).roundToInt().toLong()
                    disruption = FightWeekDisruption.MissedWeight(
                        id = DynastyEngine.uid("mw"),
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
                    disruptionsCount += 1
                    weighInHandled = true
                    newLogs.add(0, FightWeekLogEntry(
                        nextDay, "MISSED WEIGHT",
                        "${offender.name} hit the scale +$overLbs lbs over limit vs. ${opponent.name}!",
                        isAlert = true
                    ))
                } else {
                    updatedState = adjustEventHype(updatedState, event.id, 3)
                    hypeDelta += 3
                    newLogs.add(0, FightWeekLogEntry(nextDay, "WEIGH-INS", "Every athlete hit contracted weight cleanly (+3 Hype). Ready for Fight Night!"))
                }
            }
            FightWeekDay.SATURDAY -> {
                newLogs.add(0, FightWeekLogEntry(nextDay, "GO LIVE", "Arena lights are hot! ${event.bouts.size} bouts cleared to walk out."))
            }
            FightWeekDay.MONDAY -> Unit
        }

        val updatedSession = session.copy(
            currentDay = nextDay,
            activeDisruption = disruption,
            logs = newLogs.take(20),
            disruptionsTriggered = disruptionsCount,
            hypeDeltaTotal = hypeDelta,
            readyForBroadcast = (nextDay == FightWeekDay.SATURDAY && disruption == null),
            injuryHandled = injuryHandled,
            weighInHandled = weighInHandled
        )
        return updatedState to updatedSession
    }

    fun resolveMissedWeight(
        state: GameState,
        session: FightWeekSession,
        disruption: FightWeekDisruption.MissedWeight,
        action: MissedWeightAction
    ): Triple<GameState, FightWeekSession, String> {
        val event = state.events.firstOrNull { it.id == session.eventId } ?: return Triple(state, session, "Event missing.")
        val logMsg: String
        val updatedState: GameState
        var hypeDelta = 0

        when (action) {
            MissedWeightAction.FINE_CATCHWEIGHT -> {
                hypeDelta = -5
                logMsg = "Fined ${disruption.fighterName} ${disruption.finePct}% (${DynastyEngine.formatMoneyShort(disruption.fineAmount)}); catchweight bout proceeds."
                updatedState = adjustEventHype(state, event.id, hypeDelta).let { s ->
                    s.copy(
                        promotion = s.promotion.copy(commissionStanding = (s.promotion.commissionStanding + 2).coerceIn(0, 100)),
                        finances = s.finances.copy(
                            cashBalance = s.finances.cashBalance + disruption.fineAmount,
                            totalRevenue = s.finances.totalRevenue + disruption.fineAmount,
                            transactions = (listOf(
                                FinancialTransaction(DynastyEngine.uid("tx"), s.promotion.week, "Weigh-In Fine (${disruption.finePct}%): ${disruption.fighterName}", "Commission", disruption.fineAmount, TransactionType.REVENUE.name)
                            ) + s.finances.transactions).take(60)
                        ),
                        media = s.media.copy(headlines = (listOf(
                            Headline(DynastyEngine.uid("hd"), s.promotion.week, "COMMISSION", "${disruption.fighterName} Fined ${disruption.finePct}% for Missing Weight", "Bout shifted to catchweight against ${disruption.opponentName}.")
                        ) + s.media.headlines).take(30)),
                        savedAtMillis = System.currentTimeMillis()
                    )
                }
            }
            MissedWeightAction.TITLE_STRIP -> {
                hypeDelta = -3
                val bout = event.bouts.firstOrNull { it.id == disruption.boutId }
                logMsg = "STRIPPED! ${disruption.fighterName} lost the title on the scale. ${disruption.opponentName} can still win the vacant belt."
                updatedState = adjustEventHype(state, event.id, hypeDelta).let { s ->
                    s.copy(
                        promotion = s.promotion.copy(commissionStanding = (s.promotion.commissionStanding + 5).coerceIn(0, 100)),
                        roster = s.roster.map { f ->
                            if (f.id == disruption.fighterId) f.copy(isChampion = false, ranking = 1, morale = (f.morale - 12).coerceIn(10, 100), statusNote = "Stripped on scale")
                            else f
                        },
                        divisions = s.divisions.map { div ->
                            if (bout != null && div.id == bout.divisionId && div.championId == disruption.fighterId) div.copy(championId = null)
                            else div
                        },
                        media = s.media.copy(headlines = (listOf(
                            Headline(DynastyEngine.uid("hd"), s.promotion.week, "COMMISSION", "BREAKING: ${disruption.fighterName} Stripped of Title on the Scale!", "Missed weight by ${disruption.weightOverLbs} lbs. Only ${disruption.opponentName} is eligible for the crown.")
                        ) + s.media.headlines).take(30)),
                        savedAtMillis = System.currentTimeMillis()
                    )
                }
            }
            MissedWeightAction.CANCEL_BOUT -> {
                hypeDelta = -12
                logMsg = "Bout cancelled after ${disruption.fighterName} missed weight by ${disruption.weightOverLbs} lbs."
                updatedState = adjustEventHype(
                    state.copy(
                        events = state.events.map { ev ->
                            if (ev.id == event.id) ev.copy(bouts = ev.bouts.filterNot { it.id == disruption.boutId }) else ev
                        },
                        roster = state.roster.map { f ->
                            if (f.id == disruption.fighterId) f.copy(morale = (f.morale - 10).coerceIn(10, 100), statusNote = "Fight cancelled (weight miss)") else f
                        },
                        promotion = state.promotion.copy(commissionStanding = (state.promotion.commissionStanding + 4).coerceIn(0, 100)),
                        savedAtMillis = System.currentTimeMillis()
                    ),
                    event.id, hypeDelta
                )
            }
        }

        val updatedSession = session.copy(
            activeDisruption = null,
            hypeDeltaTotal = session.hypeDeltaTotal + hypeDelta,
            logs = listOf(FightWeekLogEntry(session.currentDay, "RULING", logMsg)) + session.logs
        )
        return Triple(updatedState, updatedSession, logMsg)
    }

    fun resolveInjuryWithdrawal(
        state: GameState,
        session: FightWeekSession,
        disruption: FightWeekDisruption.InjuryWithdrawal,
        candidate: ReplacementCandidate?
    ): Triple<GameState, FightWeekSession, String> {
        val event = state.events.firstOrNull { it.id == session.eventId } ?: return Triple(state, session, "Event missing.")
        val injuredRoster = state.roster.map { f ->
            if (f.id == disruption.withdrawnFighterId) f.copy(
                status = FighterStatus.INJURED.name,
                recoveryWeeks = disruption.recoveryWeeks,
                medicalSuspensionDays = disruption.recoveryWeeks * 7,
                statusNote = disruption.injuryReason
            ) else f
        }

        if (candidate == null) {
            val hypeDelta = -14
            val msg = "Cancelled ${disruption.withdrawnFighterName} vs. ${disruption.opponentName} (No replacement)."
            val updated = adjustEventHype(
                state.copy(
                    roster = injuredRoster,
                    events = state.events.map { ev ->
                        if (ev.id == event.id) ev.copy(bouts = ev.bouts.filterNot { it.id == disruption.boutId }) else ev
                    },
                    savedAtMillis = System.currentTimeMillis()
                ),
                event.id, hypeDelta
            )
            return Triple(updated, session.copy(activeDisruption = null, hypeDeltaTotal = session.hypeDeltaTotal + hypeDelta, logs = listOf(FightWeekLogEntry(session.currentDay, "CANCELLED", msg, true)) + session.logs), msg)
        }

        val rep = candidate.fighter
        val updatedEvents = state.events.map { ev ->
            if (ev.id == event.id) {
                val nextBouts = ev.bouts.map { b ->
                    if (b.id == disruption.boutId) {
                        b.copy(
                            redFighterId = if (b.redFighterId == disruption.withdrawnFighterId) rep.id else b.redFighterId,
                            blueFighterId = if (b.blueFighterId == disruption.withdrawnFighterId) rep.id else b.blueFighterId,
                            purseBonus = b.purseBonus + candidate.bonusPurse
                        )
                    } else b
                }
                val withReplacement = ev.copy(bouts = nextBouts)
                val projectedHype = (EventProjectionEngine.projectEvent(state.copy(roster = injuredRoster), withReplacement).projectedHype + candidate.hypeDelta).coerceIn(25, 100)
                withReplacement.copy(hype = projectedHype)
            } else ev
        }
        val msg = "48-HR SAVIOR: ${rep.name} steps in for ${DynastyEngine.formatMoneyShort(candidate.bonusPurse)} bonus (${if (candidate.hypeDelta >= 0) "+" else ""}${candidate.hypeDelta} Hype)."
        val updatedState = state.copy(
            roster = injuredRoster,
            events = updatedEvents,
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - candidate.bonusPurse,
                totalExpenses = state.finances.totalExpenses + candidate.bonusPurse,
                purseExpenseTotal = state.finances.purseExpenseTotal + candidate.bonusPurse,
                transactions = (listOf(
                    FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "48-Hr Replacement Bonus: ${rep.name}", "Purses", candidate.bonusPurse, TransactionType.EXPENSE.name)
                ) + state.finances.transactions).take(60)
            ),
            media = state.media.copy(headlines = (listOf(
                Headline(DynastyEngine.uid("hd"), state.promotion.week, "FIGHT", "SHORT NOTICE! ${rep.name} Steps In vs. ${disruption.opponentName}", "Replaced injured ${disruption.withdrawnFighterName} on 48 hours' notice for a ${DynastyEngine.formatMoneyShort(candidate.bonusPurse)} bonus.")
            ) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        )
        return Triple(updatedState, session.copy(activeDisruption = null, hypeDeltaTotal = session.hypeDeltaTotal + candidate.hypeDelta, logs = listOf(FightWeekLogEntry(session.currentDay, "REPLACED", msg)) + session.logs), msg)
    }

    private fun pickWeightMissCandidate(state: GameState, event: FightEvent, rng: Random): Triple<Bout, Fighter, Fighter>? {
        val pairs = event.bouts.flatMap { bout ->
            val r = state.roster.firstOrNull { it.id == bout.redFighterId }
            val b = state.roster.firstOrNull { it.id == bout.blueFighterId }
            if (r != null && b != null) listOf(Triple(bout, r, b), Triple(bout, b, r)) else emptyList()
        }.sortedByDescending { it.second.attributes.weightCutDifficulty }
        if (pairs.isEmpty()) return null
        val topRisk = pairs.first()
        val prob = (((topRisk.second.attributes.weightCutDifficulty - 25) / 85.0).coerceIn(0.28, 0.78)) *
            PerformanceInstituteEngine.weightMissChanceMultiplier(state.performanceInstitute)
        return if (rng.nextDouble() < prob) topRisk else null
    }

    private fun buildInjuryDisruption(state: GameState, event: FightEvent, bout: Bout, rng: Random): FightWeekDisruption.InjuryWithdrawal? {
        val red = state.roster.firstOrNull { it.id == bout.redFighterId } ?: return null
        val blue = state.roster.firstOrNull { it.id == bout.blueFighterId } ?: return null
        val redWithdraws = rng.nextBoolean()
        val out = if (redWithdraws) red else blue
        val opp = if (redWithdraws) blue else red
        val bookedIds = event.bouts.flatMap { listOf(it.redFighterId, it.blueFighterId) }.toSet()
        val div = state.divisions.firstOrNull { it.id == bout.divisionId }

        val replacements = state.roster
            .filter { it.id !in bookedIds && it.isAvailableToFight && it.canCompeteIn(bout.disciplineEnum) }
            .map { f ->
                val chem = EventProjectionEngine.calculateBoutChemistry(f, opp, div, state.media.rivalries, isTitleFight = bout.isTitleFight)
                val bonus = (((max(35_000L, f.starPower * 1_400L)) / 5_000L) * 5_000L)
                val hypeDelta = ((f.starPower - out.starPower) / 3) + (if (chem.isRivalry) 8 else 0)
                ReplacementCandidate(
                    fighter = f,
                    bonusPurse = bonus,
                    hypeDelta = hypeDelta.coerceIn(-12, 16),
                    matchupLabel = chem.matchupLabel,
                    isRival = chem.isRivalry,
                    readinessNote = if (f.divisionId == bout.divisionId) "On Weight • Ready" else "Catchweight • 48-Hr"
                )
            }
            .sortedByDescending { (if (it.isRival) 30 else 0) + it.fighter.overall }
            .take(6)

        return FightWeekDisruption.InjuryWithdrawal(
            id = DynastyEngine.uid("inj"),
            boutId = bout.id,
            slotLabel = bout.slotEnum.label,
            withdrawnFighterId = out.id,
            withdrawnFighterName = out.name,
            opponentFighterId = opp.id,
            opponentName = opp.name,
            injuryReason = injuryReasons.random(rng),
            recoveryWeeks = rng.nextInt(3, 7),
            boutDiscipline = bout.disciplineEnum,
            isTitleFight = bout.isTitleFight,
            eligibleReplacements = replacements
        )
    }

    private fun adjustEventHype(state: GameState, eventId: String, delta: Int): GameState =
        state.copy(
            events = state.events.map { ev ->
                if (ev.id == eventId) ev.copy(hype = (ev.hype + delta).coerceIn(20, 100)) else ev
            }
        )
}
