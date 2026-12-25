package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

enum class HearingSource(val label: String) {
    OUT_OF_COMPETITION("Out-of-Competition Random Panel"),
    POST_FIGHT("Post-Fight Mandatory Urinalysis")
}

enum class SponsorFalloutChoice(
    val label: String,
    val hint: String,
    val cashDelta: Long,
    val standingDelta: Int,
    val transparencyDelta: Int,
    val sentimentDelta: Int,
    val fineBonus: Long
) {
    TRANSPARENT_STATEMENT(
        label = "Full Transparency Statement",
        hint = "Standing +8 • Transparency +10 • Sentiment -3",
        cashDelta = -20_000L,
        standingDelta = 8,
        transparencyDelta = 10,
        sentimentDelta = -3,
        fineBonus = 25_000L
    ),
    QUIET_SETTLEMENT(
        label = "Sponsor Rebate & Quiet Settlement",
        hint = "Cash -$65K • Standing -5 • Sentiment +1",
        cashDelta = -65_000L,
        standingDelta = -5,
        transparencyDelta = -6,
        sentimentDelta = 1,
        fineBonus = 0L
    ),
    ZERO_TOLERANCE_FINE(
        label = "Zero-Tolerance Fine ($100K)",
        hint = "Fine +$100K • Standing +10 • Fighter Morale -20",
        cashDelta = 100_000L,
        standingDelta = 10,
        transparencyDelta = 8,
        sentimentDelta = 2,
        fineBonus = 100_000L
    )
}

data class PendingDrugHearing(
    val id: String,
    val fighterId: String,
    val fighterName: String,
    val discipline: Discipline,
    val isChampion: Boolean,
    val isInterimChampion: Boolean,
    val source: HearingSource,
    val substance: String,
    val priorFlags: Int,
    val recentWinBoutId: String?,
    val recentWinLabel: String?,
    val detectedWeek: Int
)

data class CommissionHearingRuling(
    val suspensionMonths: Int, // 6..24
    val stripTitle: Boolean,
    val overturnRecentWin: Boolean,
    val falloutChoice: SponsorFalloutChoice
)

object CommissionRegulatoryEngine {

    private val substances = listOf(
        "Dehydrochlormethyltestosterone (Turinabol)",
        "Ostarine (MK-2866 SARM)",
        "EPO (Erythropoietin)",
        "Drostanolone Metabolite",
        "Clomiphene (Anti-Estrogen)",
        "Human Growth Hormone Marker"
    )

    fun computePostFightMedicalSuspension(
        sim: SimulatedBout,
        isWin: Boolean,
        isRedCorner: Boolean,
        rng: Random = Random.Default
    ): Pair<Int, String> {
        val lastRound = sim.rounds.lastOrNull()
        val remainingHp = if (isRedCorner) lastRound?.redHealth ?: 100 else lastRound?.blueHealth ?: 100
        val kdsAbsorbed = sim.rounds.sumOf { if (isRedCorner) it.blueKnockdowns else it.redKnockdowns }
        val strikesAbsorbed = sim.rounds.sumOf { if (isRedCorner) it.blueSigStrikes else it.redSigStrikes }
        val cutSeverity = if (isRedCorner) sim.cutSeverityRed else sim.cutSeverityBlue

        if (sim.bout.disciplineEnum == Discipline.BARE_KNUCKLE) {
            val (handDays, handNote) = NewDisciplinesBoutSimulators.checkBrokenHandSuspension(sim, isRedCorner, rng)
            if (handDays > 0 && isWin) return handDays to handNote
        }

        return when {
            !isWin && sim.method == FinishMethod.KO -> {
                val days = rng.nextInt(90, 181).coerceIn(30, 180)
                days to "Mandatory concussion hold (KO loss, $days days)"
            }
            !isWin && sim.method == FinishMethod.DOCTOR_STOP -> {
                val days = (60 + cutSeverity / 2 + rng.nextInt(0, 45)).coerceIn(30, 180)
                days to "Facial laceration & physician hold ($days days)"
            }
            !isWin && sim.method == FinishMethod.TKO -> {
                val days = (60 + kdsAbsorbed * 22 + rng.nextInt(0, 45)).coerceIn(30, 180)
                days to "Neurological & trauma hold (TKO loss, $days days)"
            }
            remainingHp <= 40 || kdsAbsorbed >= 2 || cutSeverity >= 55 -> {
                val days = (45 + (45 - remainingHp).coerceAtLeast(0) + kdsAbsorbed * 15 + rng.nextInt(0, 25)).coerceIn(30, 180)
                days to "Heavy war damage hold ($days days • HP $remainingHp%)"
            }
            sim.bout.disciplineEnum !in setOf(Discipline.GRAPPLING, Discipline.WRESTLING, Discipline.SUMO) && (strikesAbsorbed >= 55 || remainingHp <= 62 || kdsAbsorbed >= 1) -> {
                val days = rng.nextInt(30, 61)
                days to "Post-fight precautionary suspension ($days days)"
            }
            sim.bout.disciplineEnum == Discipline.BARE_KNUCKLE -> {
                NewDisciplinesBoutSimulators.checkBrokenHandSuspension(sim, isRedCorner, rng)
            }
            else -> 0 to ""
        }
    }

    fun buildHearingForFighter(
        state: GameState,
        fighter: Fighter,
        source: HearingSource,
        rng: Random = Random.Default
    ): PendingDrugHearing {
        val div = state.divisions.firstOrNull { it.id == fighter.divisionId }
        val recentWin = state.history.boutResults.firstOrNull {
            it.winnerId == fighter.id && it.method != "NO_CONTEST"
        }
        val winLabel = recentWin?.let { res ->
            val opp = if (res.redFighterId == fighter.id) res.blueFighterName else res.redFighterName
            "W vs $opp (${res.method}, WK ${res.week})"
        }
        return PendingDrugHearing(
            id = DynastyEngine.uid("hr"),
            fighterId = fighter.id,
            fighterName = fighter.name,
            discipline = fighter.disciplineEnum,
            isChampion = fighter.isChampion || div?.championId == fighter.id,
            isInterimChampion = div?.interimChampionId == fighter.id,
            source = source,
            substance = substances.random(rng),
            priorFlags = fighter.drugFlags,
            recentWinBoutId = recentWin?.id,
            recentWinLabel = winLabel,
            detectedWeek = state.promotion.week
        )
    }

    fun runOutOfCompetitionPanel(
        state: GameState,
        seed: Long = System.currentTimeMillis()
    ): Triple<GameState, PendingDrugHearing?, String> {
        val rng = Random(seed)
        val policy = state.commission.testingEnum
        val pool = state.roster.filter { it.statusEnum == FighterStatus.ACTIVE }
        if (pool.isEmpty()) return Triple(state, null, "No active fighters available to test.")

        val sample = pool.shuffled(rng).take(minOf(4, pool.size))
        val cost = max(15_000L, policy.costPerEvent / 3)
        val catchChance = (policy.catchChance * 1.45).coerceIn(0.10, 0.50)
        val flagged = sample.firstOrNull { f ->
            rng.nextDouble() < (catchChance + f.drugFlags * 0.12)
        }

        val tx = FinancialTransaction(
            DynastyEngine.uid("tx"), state.promotion.week,
            "Out-of-Competition PED Panel (${sample.size} athletes)", "Commission",
            cost, TransactionType.EXPENSE.name
        )
        val baseLog = if (flagged != null) {
            CommissionPolicyLog(
                DynastyEngine.uid("log"), state.promotion.week,
                "ADVERSE PED FINDING", "${flagged.name} flagged in random OOC panel — hearing required.", false
            )
        } else {
            CommissionPolicyLog(
                DynastyEngine.uid("log"), state.promotion.week,
                "Clean OOC Panel", "All ${sample.size} sampled fighters cleared anti-doping review.", true
            )
        }

        val updated = state.copy(
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - cost,
                totalExpenses = state.finances.totalExpenses + cost,
                opsExpenseTotal = state.finances.opsExpenseTotal + cost,
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            commission = state.commission.copy(
                transparencyScore = (state.commission.transparencyScore + 2).coerceIn(20, 100),
                auditLogs = (listOf(baseLog) + state.commission.auditLogs).take(30)
            ),
            savedAtMillis = System.currentTimeMillis()
        )

        return if (flagged != null) {
            val hearing = buildHearingForFighter(updated, flagged, HearingSource.OUT_OF_COMPETITION, rng)
            Triple(updated, hearing, "POSITIVE TEST! ${flagged.name} flagged — Commission Hearing convened.")
        } else {
            Triple(updated, null, "OOC Panel complete: ${sample.size} athletes tested clean (-${DynastyEngine.formatMoneyShort(cost)}).")
        }
    }

    fun rollPostFightDrugTest(
        state: GameState,
        bouts: List<SimulatedBout>,
        seed: Long = System.currentTimeMillis()
    ): PendingDrugHearing? {
        val rng = Random(seed)
        val chance = state.commission.testingEnum.catchChance
        val fighters = bouts.flatMap { listOf(it.redFighter, it.blueFighter) }.distinctBy { it.id }
        val hit = fighters.firstOrNull { f ->
            rng.nextDouble() < (chance * 0.65 + f.drugFlags * 0.08)
        } ?: return null
        val fresh = state.roster.firstOrNull { it.id == hit.id } ?: hit
        return buildHearingForFighter(state, fresh, HearingSource.POST_FIGHT, rng)
    }

    fun issueCommissionRuling(
        state: GameState,
        hearing: PendingDrugHearing,
        ruling: CommissionHearingRuling
    ): Pair<GameState, String> {
        val months = ruling.suspensionMonths.coerceIn(6, 24)
        val suspWeeks = months * 4
        val fallout = ruling.falloutChoice
        val totalFine = 50_000L + fallout.fineBonus
        val shouldStrip = ruling.stripTitle && (hearing.isChampion || hearing.isInterimChampion)

        val updatedDivs = if (shouldStrip) {
            state.divisions.map { div ->
                when {
                    div.championId == hearing.fighterId -> div.copy(championId = null, titleDefenses = 0)
                    div.interimChampionId == hearing.fighterId -> div.copy(interimChampionId = null)
                    else -> div
                }
            }
        } else state.divisions

        var overturnedNote = ""
        var wonRecordAdj = false
        val updatedResults = if (ruling.overturnRecentWin && hearing.recentWinBoutId != null) {
            state.history.boutResults.map { res ->
                if (res.id == hearing.recentWinBoutId) {
                    wonRecordAdj = true
                    overturnedNote = " • Recent win overturned to No Contest"
                    res.copy(method = "NO_CONTEST", winnerId = null, winnerName = "No Contest", bonusTag = "NC (PED)")
                } else res
            }
        } else state.history.boutResults

        val updatedRoster = state.roster.map { f ->
            if (f.id == hearing.fighterId) {
                val adjRecord = if (wonRecordAdj) {
                    f.record.copy(wins = max(0, f.record.wins - 1), draws = f.record.draws + 1)
                } else f.record
                f.copy(
                    status = FighterStatus.SUSPENDED.name,
                    isChampion = if (shouldStrip) false else f.isChampion,
                    drugFlags = f.drugFlags + 1,
                    drugSuspensionMonths = months,
                    recoveryWeeks = max(f.recoveryWeeks, suspWeeks),
                    morale = (f.morale - if (fallout == SponsorFalloutChoice.ZERO_TOLERANCE_FINE) 22 else 12).coerceIn(10, 100),
                    record = adjRecord,
                    statusNote = "PED suspension ($months mo) — ${hearing.substance.substringBefore(" ")}"
                )
            } else f
        }

        val newSusp = SuspensionEntry(
            fighterId = hearing.fighterId,
            fighterName = hearing.fighterName,
            reason = "PED Violation: ${hearing.substance.substringBefore(" ")} ($months mo)",
            weeksRemaining = suspWeeks,
            fineAmount = totalFine,
            appealSubmitted = false
        )
        val filteredSusp = state.commission.activeSuspensions.filterNot { it.fighterId == hearing.fighterId }
        val stripText = if (shouldStrip) " • Title Stripped" else ""
        val audit = CommissionPolicyLog(
            DynastyEngine.uid("log"), state.promotion.week,
            "Commission Hearing: ${hearing.fighterName}",
            "$months-mo suspension, ${fallout.label}$stripText$overturnedNote.",
            fallout.standingDelta >= 0
        )
        val headline = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "COMMISSION",
            "${hearing.fighterName} Suspended $months Months After Failed Drug Test",
            "Commission ruled on ${hearing.substance}. ${fallout.label}$stripText$overturnedNote.",
            hearing.discipline.name
        )
        val tx = FinancialTransaction(
            DynastyEngine.uid("tx"), state.promotion.week,
            "Commission Hearing (${fallout.label}): ${hearing.fighterName}", "Commission",
            kotlin.math.abs(fallout.cashDelta),
            if (fallout.cashDelta >= 0) TransactionType.REVENUE.name else TransactionType.EXPENSE.name
        )

        val updated = state.copy(
            promotion = state.promotion.copy(
                commissionStanding = (state.promotion.commissionStanding + fallout.standingDelta).coerceIn(5, 100)
            ),
            roster = updatedRoster,
            divisions = updatedDivs,
            commission = state.commission.copy(
                transparencyScore = (state.commission.transparencyScore + fallout.transparencyDelta).coerceIn(15, 100),
                activeSuspensions = listOf(newSusp) + filteredSusp,
                auditLogs = (listOf(audit) + state.commission.auditLogs).take(30)
            ),
            media = state.media.copy(
                socialSentiment = (state.media.socialSentiment + fallout.sentimentDelta).coerceIn(15, 100),
                trendingTopic = "#${hearing.fighterName.replace(" ", "")}Hearing",
                headlines = (listOf(headline) + state.media.headlines).take(30)
            ),
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance + fallout.cashDelta,
                totalRevenue = state.finances.totalRevenue + max(0L, fallout.cashDelta),
                totalExpenses = state.finances.totalExpenses + max(0L, -fallout.cashDelta),
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            history = state.history.copy(boutResults = updatedResults),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to "Ruling issued: ${hearing.fighterName} suspended $months mo$stripText$overturnedNote."
    }

    fun requestMedicalClearance(state: GameState, fighterId: String): Pair<GameState, String> {
        val f = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Fighter not found."
        if (f.medicalSuspensionDays <= 0) return state to "${f.name} has no active medical hold."
        if (f.medicalSuspensionDays > 30) {
            return state to "Denied: ${f.name} has ${f.medicalSuspensionDays} days left (must be ≤ 30 days for early MRI clearance)."
        }
        val fee = 15_000L
        if (state.finances.cashBalance < fee) return state to "Insufficient funds ($15K independent MRI clearance fee)."

        val updatedRoster = state.roster.map {
            if (it.id == fighterId) it.copy(
                medicalSuspensionDays = 0,
                recoveryWeeks = if (it.drugSuspensionMonths > 0) it.recoveryWeeks else 0,
                status = if (it.drugSuspensionMonths > 0) it.status else FighterStatus.ACTIVE.name,
                statusNote = if (it.drugSuspensionMonths > 0) it.statusNote else "Cleared via MRI review"
            ) else it
        }
        val updatedSusp = state.commission.activeSuspensions.filterNot {
            it.fighterId == fighterId && it.reason.contains("Medical", ignoreCase = true)
        }
        val tx = FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "MRI Clearance Review: ${f.name}", "Commission", fee, TransactionType.EXPENSE.name)
        val log = CommissionPolicyLog(DynastyEngine.uid("log"), state.promotion.week, "Medical Clearance Granted", "${f.name} passed independent neurological/MRI review.", true)
        return state.copy(
            roster = updatedRoster,
            commission = state.commission.copy(activeSuspensions = updatedSusp, auditLogs = (listOf(log) + state.commission.auditLogs).take(30)),
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - fee,
                totalExpenses = state.finances.totalExpenses + fee,
                opsExpenseTotal = state.finances.opsExpenseTotal + fee,
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "${f.name} medically cleared for matchmaking (-$15K MRI fee)."
    }

    fun daysToWeeks(days: Int): Int = ceil(days / 7.0).toInt().coerceAtLeast(1)
}
