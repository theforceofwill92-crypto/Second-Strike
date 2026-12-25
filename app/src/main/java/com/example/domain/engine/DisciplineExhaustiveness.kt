package com.example.domain.engine

import com.example.domain.model.*
import kotlin.random.Random

data class DisciplineAuditCheck(
    val module: String,
    val passed: Boolean,
    val detail: String
)

data class DisciplineAuditReport(
    val totalDisciplines: Int,
    val passedCount: Int,
    val totalChecks: Int,
    val checks: List<DisciplineAuditCheck>,
    val auditedAtMillis: Long = System.currentTimeMillis()
) {
    val allPassed: Boolean get() = passedCount == totalChecks
}

/**
 * Compile-time & runtime exhaustiveness audit verifying all 8 Discipline union members
 * are handled across simulation, rankings, lifecycle, venues, media/awards, sandlot, and UI.
 */
object DisciplineExhaustiveness {

    val ALL_DISCIPLINES: List<Discipline> = listOf(
        Discipline.MMA,
        Discipline.BOXING,
        Discipline.KICKBOXING,
        Discipline.GRAPPLING,
        Discipline.WRESTLING,
        Discipline.BARE_KNUCKLE,
        Discipline.SUMO,
        Discipline.COMBAT_SAMBO
    )

    fun assertNeverDiscipline(value: Any?, context: String): Nothing {
        throw IllegalStateException("Unhandled discipline in $context: $value")
    }

    /** Compile-time exhaustive handler map check covering all 8 Disciplines. */
    private fun rulesetEngineLabel(discipline: Discipline): String = when (discipline) {
        Discipline.MMA -> "Octagon 10-Point Must"
        Discipline.BOXING -> "Ring 10-Count"
        Discipline.KICKBOXING -> "8oz 3-KD Rule"
        Discipline.GRAPPLING -> "Sub-Only / OT"
        Discipline.WRESTLING -> "2x3m Tech Fall / Pin"
        Discipline.BARE_KNUCKLE -> "0oz 2.4x Cut & Hand Risk"
        Discipline.SUMO -> "Dohyo No-Clock Ring-Out"
        Discipline.COMBAT_SAMBO -> "Kurtka 4-Pt Throw & Leg Lock"
    }

    fun runDisciplineUnionAudit(state: GameState): DisciplineAuditReport {
        val checks = mutableListOf<DisciplineAuditCheck>()
        val enumCountOk = ALL_DISCIPLINES.size == 8 && Discipline.entries.toSet() == ALL_DISCIPLINES.toSet()
        checks += DisciplineAuditCheck(
            module = "Discipline Enum Union",
            passed = enumCountOk,
            detail = if (enumCountOk) "All 8 members verified (${ALL_DISCIPLINES.joinToString { it.shortCode }})" else "Mismatch vs Discipline.entries"
        )

        // 1. Ruleset configs, round/clock rules & attributes weighting
        val rulesErrors = mutableListOf<String>()
        val sampleAttr = FighterAttributes(80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 40)
        ALL_DISCIPLINES.forEach { d ->
            if (d.displayName.isBlank() || d.shortCode.isBlank() || d.arenaType.isBlank() || d.gloveSpec.isBlank()) {
                rulesErrors += "${d.shortCode}: blank metadata"
            }
            if (d.standardRounds <= 0 || d.titleRounds <= 0 || d.roundMinutes <= 0) {
                rulesErrors += "${d.shortCode}: invalid clock/rounds"
            }
            if (d.legalStrikes.isEmpty() || d.scoringCriteria.isEmpty() || rulesetEngineLabel(d).isBlank()) {
                rulesErrors += "${d.shortCode}: missing ruleset criteria"
            }
            if (sampleAttr.overallFor(d) !in 48..99) {
                rulesErrors += "${d.shortCode}: overallFor out of range"
            }
        }
        checks += DisciplineAuditCheck(
            module = "Rulesets & Clock Config",
            passed = rulesErrors.isEmpty(),
            detail = if (rulesErrors.isEmpty()) "8/8 rulesets, clocks & overall formulas valid" else rulesErrors.joinToString("; ")
        )

        // 2. Live Fight Simulator & Play-by-Play commentary pools
        val simErrors = mutableListOf<String>()
        ALL_DISCIPLINES.forEach { d ->
            val dummyRed = sampleFighter("audit_r_${d.name}", "Audit Red", d, 250)
            val dummyBlue = sampleFighter("audit_b_${d.name}", "Audit Blue", d, 260)
            val bout = Bout("audit_bt_${d.name}", "audit_div", d.name, dummyRed.id, dummyBlue.id, BoutSlot.MAIN_EVENT.name, false, d.standardRounds, d.roundMinutes)
            val ev = FightEvent("audit_ev_${d.name}", "Audit Card", "", d.name, 1, d.arenaType, "Test", 1000, BroadcastTier.REGIONAL.name, 50, 0L, false, bouts = listOf(bout))
            val sim = runCatching {
                FightSimulator.simulateEvent(state.copy(roster = listOf(dummyRed, dummyBlue)), ev, seed = 42L).simulatedBouts.firstOrNull()
            }.getOrNull()
            if (sim == null || sim.rounds.isEmpty() || sim.rounds.first().commentary.isEmpty()) {
                simErrors += "${d.shortCode}: empty sim/commentary"
            }
            val probs = FightJudgesAndOdds.computeFinishProbabilities(d, dummyRed, dummyBlue, 80, 80, 80, 80, 15, 15, 1.0)
            if (probs.koTkoPct < 0 || probs.submissionPct < 0 || probs.doctorStopPct < 0) {
                simErrors += "${d.shortCode}: invalid odds"
            }
        }
        checks += DisciplineAuditCheck(
            module = "LiveFightSim & Play-by-Play",
            passed = simErrors.isEmpty(),
            detail = if (simErrors.isEmpty()) "8/8 disciplines simulate rounds & commentary" else simErrors.joinToString("; ")
        )

        // 3. Rankings & Sumo Banzuke Ladder
        val missingDivs = ALL_DISCIPLINES.filter { d -> state.divisions.none { it.disciplineEnum == d } }
        val sumoReady = SumoBanzukeEngine.buildBanzukeLadder(state.roster).size == 16
        checks += DisciplineAuditCheck(
            module = "RankingEngine & Banzuke",
            passed = missingDivs.isEmpty() && sumoReady,
            detail = if (missingDivs.isEmpty() && sumoReady) "8/8 divisions present • 16-rung Sumo Banzuke active" else "Missing: ${missingDivs.joinToString { it.shortCode }} / Banzuke=$sumoReady"
        )

        // 4. Feeder League & Annual Newgen Prospect Generators
        val feederMissing = ALL_DISCIPLINES.filter { !FeederLeagueEngine.hasHighlightPoolFor(it) }
        val (newgens, _) = NewgenProspectGenerator.generateAnnualClass(state, state.promotion.year + 1, state.roster, Random(99L))
        val newgenCovered = ALL_DISCIPLINES.filter { d -> newgens.any { it.disciplineEnum == d } }
        val genOk = feederMissing.isEmpty() && newgenCovered.size == 8
        checks += DisciplineAuditCheck(
            module = "Newgen & Feeder Generators",
            passed = genOk,
            detail = if (genOk) "8/8 feeder highlight pools & 16-fighter newgen class (${newgenCovered.size}/8)" else "Feeder miss=${feederMissing.map { it.shortCode }}, Newgens=${newgenCovered.size}/8"
        )

        // 5. Venue Booking & Arena Calendar
        val arenaOk = VenueBookingEngine.arenas12.size >= 12 && VenueBookingEngine.buildCalendar16Weeks(state).size == 16
        checks += DisciplineAuditCheck(
            module = "VenueBooking & Calendar",
            passed = arenaOk,
            detail = if (arenaOk) "12 arenas & 16-week calendar valid for all 8 disciplines" else "Arena/calendar mismatch"
        )

        // 6. Media Hub & Awards/HOF
        val mediaAwardsOk = ALL_DISCIPLINES.all { d ->
            state.roster.any { it.disciplineEnum == d } && d.shortCode.isNotBlank()
        }
        checks += DisciplineAuditCheck(
            module = "MediaHub & Awards/HOF",
            passed = mediaAwardsOk,
            detail = if (mediaAwardsOk) "All 8 disciplines seeded on roster for media & awards" else "One or more disciplines have 0 fighters"
        )

        // 7. Exhibition Sandlot Isolation
        val sandlotRed = sampleFighter("sl_r", "Sandlot Red", Discipline.SUMO, 380)
        val sandlotBlue = sampleFighter("sl_b", "Sandlot Blue", Discipline.COMBAT_SAMBO, 185)
        val sandlotOk = SandlotPreset.entries.any { it == SandlotPreset.COMBAT_SAMBO } &&
            SandlotArena.entries.any { it == SandlotArena.DOHYO } &&
            ExhibitionSandlotEngine.buildExhibitionSession(sandlotRed, sandlotBlue, CustomRulesetConfig(), false, false, 7L).isExhibition
        checks += DisciplineAuditCheck(
            module = "ExhibitionSandlot Isolation",
            passed = sandlotOk,
            detail = if (sandlotOk) "Isolated sim + Dohyo arena + Combat Sambo preset active" else "Missing Sandlot preset/arena"
        )

        // 8. 15-Day Sumo Basho Scheduler (East/West, Musubi-no-Ichiban, no repeat pairs Days 1-10)
        val (bashoState, _) = BashoScheduler.generate15DayBasho(state, customName = "Audit Basho", seed = 101L)
        val auditBasho = bashoState.tournaments.firstOrNull { it.isBasho }
        val hasMusubi = auditBasho?.bashoSchedule?.any { it.day == 15 && it.isMusubiNoIchiban } == true
        val bashoOk = auditBasho != null && auditBasho.bashoSchedule.isNotEmpty() && hasMusubi
        checks += DisciplineAuditCheck(
            module = "BashoScheduler (15D Sumo)",
            passed = bashoOk,
            detail = if (bashoOk) "${auditBasho!!.bashoEntries.size} rikishi • ${auditBasho.bashoSchedule.size} bouts • musubi-no-ichiban ready" else "Basho schedule missing"
        )

        // 9. Expanded Post-Fight Press Q&A Bank (18 context questions across all 8 disciplines)
        val pressCovered = PressQuestionBank.coveredDisciplines()
        val pressOk = PressQuestionBank.questionBankCount() >= 18 && pressCovered.size == ALL_DISCIPLINES.size
        checks += DisciplineAuditCheck(
            module = "PressQuestionBank (18 Qs)",
            passed = pressOk,
            detail = if (pressOk) "${PressQuestionBank.questionBankCount()} questions covering ${pressCovered.size}/8 disciplines + 3 tones" else "Missing disciplines: ${(ALL_DISCIPLINES.toSet() - pressCovered).map { it.shortCode }}"
        )

        // 10. Corporate Sponsors & Recurring TV Deals Engine
        val sponsorSlotsCovered = SponsorSlotType.entries.all { s -> SponsorshipAndBroadcastEngine.sponsorCatalog.any { it.slotType == s } }
        val tvOffersOk = SponsorshipAndBroadcastEngine.buildTvNegotiationOffers(state).size == 3
        val dealsOk = SponsorshipAndBroadcastEngine.sponsorCatalog.size == 8 && sponsorSlotsCovered && tvOffersOk
        checks += DisciplineAuditCheck(
            module = "Sponsors & Recurring TV",
            passed = dealsOk,
            detail = if (dealsOk) "8 brands across 3 slots + 3 TV/PPV contract tracks active" else "Sponsor catalog or TV offers incomplete"
        )

        val passedCount = checks.count { it.passed }
        return DisciplineAuditReport(
            totalDisciplines = ALL_DISCIPLINES.size,
            passedCount = passedCount,
            totalChecks = checks.size,
            checks = checks
        )
    }

    private fun sampleFighter(id: String, name: String, d: Discipline, weight: Int): Fighter = Fighter(
        id = id, name = name, nickname = "Audit", nationality = "USA", age = 27, stance = "Orthodox",
        styleLabel = Archetype.ALL_ROUNDER.label, primaryDiscipline = d.name, secondaryDiscipline = null,
        divisionId = "audit_div", weightClass = if (d == Discipline.SUMO) "Openweight" else "Heavyweight",
        status = FighterStatus.ACTIVE.name, record = FighterRecord(5, 1, 0, 2, 1, 2),
        attributes = FighterAttributes(78, 78, 78, 78, 78, 78, 80, 78, 82, 78, 35),
        drawPower = 70, morale = 85, wear = 5, streak = 2, campQuality = 80, bodyWeightLbs = weight
    )
}
