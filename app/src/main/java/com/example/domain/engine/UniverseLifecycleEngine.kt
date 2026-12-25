package com.example.domain.engine

import com.example.domain.model.*
import kotlin.random.Random

/**
 * Long-Term Universe Progression Engine (January calendar year rollover).
 * Handles:
 *  1. Annual aging & stat curves (21-27 growth, 28-32 prime, 33+ decline accelerated by KO losses)
 *  2. Dynamic retirements (age 36+, or 34+ on a 3-fight losing streak) with news & HOF queue routing
 *  3. AI Newgen Prospect Class (16 fresh 20-23yo prospects across all 5 disciplines & both genders)
 */
object UniverseLifecycleEngine {

    fun processYearEnd(
        state: GameState,
        newYear: Int,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, AnnualLifecycleReport> {
        val rng = Random(seed)
        val retiredIds = mutableSetOf<String>()
        val retirements = mutableListOf<RetiredFighterSummary>()
        val newHofQueueIds = mutableListOf<String>()
        val headlines = mutableListOf<Headline>()
        val milestones = mutableListOf<String>()

        var totalAged = 0
        var prospectsGrown = 0
        var primeMaintained = 0
        var veteransDeclined = 0
        var acceleratedKoDeclines = 0

        val agedRoster = state.roster.map { f ->
            if (f.statusEnum == FighterStatus.RETIRED) return@map f
            totalAged++
            val aged = f.age + 1
            val attr = f.attributes
            val ceil = f.effectivePotential
            val curOvr = f.overall

            // Dynamic Retirement Evaluation:
            // Age 36+ OR age 34+ on a 3-fight losing streak (plus extreme 3 consecutive KO loss safeguard)
            val losingSkid = f.streak <= -3
            val retireReason: String? = when {
                aged >= 41 -> "Age $aged twilight career retirement"
                aged >= 39 && rng.nextDouble() < 0.72 -> "Age $aged veteran retirement"
                f.consecutiveKoLosses >= 3 && rng.nextDouble() < 0.70 -> "Age $aged • ${f.consecutiveKoLosses} consecutive KO losses"
                aged >= 34 && losingSkid && rng.nextDouble() < 0.58 -> "Age $aged • ${-f.streak}-fight losing streak"
                aged >= 36 && (f.wear >= 55 || attr.chin <= 72 || f.streak <= -2) && rng.nextDouble() < 0.48 ->
                    "Age $aged veteran decline (Wear ${f.wear}%)"
                aged >= 36 && rng.nextDouble() < 0.28 -> "Age $aged retirement decision"
                else -> null
            }

            if (retireReason != null) {
                retiredIds += f.id
                val alreadyInducted = state.history.hallOfFame.any { it.fighterId == f.id }
                val hofEligible = !alreadyInducted && AwardsAndHofEngine.isHofEligibleLegend(state, f)
                if (hofEligible) newHofQueueIds += f.id

                retirements += RetiredFighterSummary(
                    fighterId = f.id,
                    name = f.name,
                    nickname = f.nickname,
                    age = aged,
                    discipline = f.primaryDiscipline,
                    recordDisplay = f.record.display,
                    reason = retireReason,
                    hofQueued = hofEligible
                )
                headlines += Headline(
                    id = DynastyEngine.uid("hd"),
                    week = state.promotion.week,
                    category = "LEGACY",
                    title = "RETIREMENT: ${f.name} Hangs Up the Gloves",
                    body = "$retireReason (${f.record.display} in ${f.disciplineEnum.shortCode})." +
                        if (hofEligible) " Routed into the Hall of Fame induction queue!" else "",
                    discipline = f.primaryDiscipline
                )
                milestones += "Yr $newYear: ${f.name} retired at age $aged (${f.record.display})" +
                    if (hofEligible) " — HOF Queue" else ""
                return@map f.copy(
                    age = aged,
                    status = FighterStatus.RETIRED.name,
                    isChampion = false,
                    ranking = 0,
                    recoveryWeeks = 0,
                    medicalSuspensionDays = 0,
                    statusNote = "Retired ($retireReason)"
                )
            }

            // Aging & Stat Curve
            when {
                // 21-27 (plus young <=20 prospects): +1 to +3 technical stats (striking, grappling, wrestling, cardio)
                aged <= 27 -> {
                    prospectsGrown++
                    val gap = (ceil - curOvr).coerceAtLeast(1)
                    val moraleBonus = if (f.morale >= 80) 1 else 0
                    val streakBonus = if (f.streak >= 2) 1 else 0
                    val baseGain = (1 + (gap / 6).coerceAtMost(1) + if (moraleBonus + streakBonus > 0 && rng.nextBoolean()) 1 else 0)
                        .coerceIn(1, 3)

                    fun techGain(bias: Int): Int = (baseGain + bias + rng.nextInt(0, 2)).coerceIn(1, 3)
                    val strBias = if (f.disciplineEnum in listOf(Discipline.BOXING, Discipline.KICKBOXING, Discipline.BARE_KNUCKLE)) 0 else -1
                    val grpBias = if (f.disciplineEnum in listOf(Discipline.GRAPPLING, Discipline.COMBAT_SAMBO)) 0 else -1
                    val wreBias = if (f.disciplineEnum in listOf(Discipline.WRESTLING, Discipline.SUMO, Discipline.COMBAT_SAMBO)) 0 else -1

                    val cap = ceil.coerceAtLeast(curOvr + 2).coerceAtMost(98)
                    val newAttr = attr.copy(
                        striking = (attr.striking + techGain(strBias)).coerceAtMost(cap),
                        grappling = (attr.grappling + techGain(grpBias)).coerceAtMost(cap),
                        wrestling = (attr.wrestling + techGain(wreBias)).coerceAtMost(cap),
                        cardio = (attr.cardio + rng.nextInt(1, 4)).coerceAtMost(98),
                        clinch = (attr.clinch + rng.nextInt(0, 2)).coerceAtMost(96),
                        fightIq = (attr.fightIq + rng.nextInt(1, 3)).coerceAtMost(96),
                        power = (attr.power + if (rng.nextDouble() < 0.45) 1 else 0).coerceAtMost(97),
                        speed = (attr.speed + if (rng.nextDouble() < 0.45) 1 else 0).coerceAtMost(97)
                    )
                    f.copy(
                        age = aged,
                        attributes = newAttr,
                        drawPower = (f.drawPower + if (f.streak >= 2) 2 else 1).coerceAtMost(96),
                        statusNote = "Year $newYear Growth (+$baseGain tech • Developing)"
                    )
                }

                // 28-32: Peak Prime — hold physical & technical stats steady
                aged in 28..32 -> {
                    primeMaintained++
                    f.copy(
                        age = aged,
                        attributes = attr.copy(
                            fightIq = (attr.fightIq + if (rng.nextDouble() < 0.45) 1 else 0).coerceAtMost(99)
                        ),
                        statusNote = if (f.statusNote.startsWith("Year ") || f.statusNote.startsWith("Developing")) {
                            "Peak Prime (Age $aged)"
                        } else f.statusNote
                    )
                }

                // 33+: Gradual chin, cardio & speed loss — accelerated after brutal KO losses
                else -> {
                    veteransDeclined++
                    val baseDrop = when {
                        aged >= 37 -> 3
                        aged >= 35 -> 2
                        else -> 1
                    }
                    val koAccel = when {
                        f.consecutiveKoLosses >= 2 -> 3
                        f.consecutiveKoLosses == 1 -> 2
                        else -> 0
                    }
                    val wearPenalty = if (f.wear >= 65) 1 else 0
                    if (koAccel > 0) acceleratedKoDeclines++

                    val chinDrop = (baseDrop + koAccel + wearPenalty).coerceIn(1, 6)
                    val speedDrop = (baseDrop + (koAccel / 2) + wearPenalty).coerceIn(1, 5)
                    val cardioDrop = (baseDrop + if (f.wear >= 60) 1 else 0).coerceIn(1, 4)
                    val wearGain = 4 + koAccel * 2

                    val newAttr = attr.copy(
                        chin = (attr.chin - chinDrop).coerceAtLeast(45),
                        speed = (attr.speed - speedDrop).coerceAtLeast(48),
                        cardio = (attr.cardio - cardioDrop).coerceAtLeast(52),
                        power = (attr.power - if (aged >= 36) 1 else 0).coerceAtLeast(55),
                        fightIq = (attr.fightIq + if (aged <= 35 && rng.nextDouble() < 0.35) 1 else 0).coerceAtMost(99)
                    )
                    val nextWear = (f.wear + wearGain).coerceAtMost(100)
                    f.copy(
                        age = aged,
                        attributes = newAttr,
                        wear = nextWear,
                        statusNote = if (koAccel > 0) {
                            "KO-accelerated decline (Chin -$chinDrop, Wear $nextWear%)"
                        } else {
                            "Veteran decline (Age $aged • Wear $nextWear%)"
                        }
                    )
                }
            }
        }

        // Clean belts, rankings, and contracts for retired athletes
        val updatedDivs = if (retiredIds.isEmpty()) state.divisions else state.divisions.map { div ->
            div.copy(
                championId = div.championId?.takeUnless { it in retiredIds },
                interimChampionId = div.interimChampionId?.takeUnless { it in retiredIds },
                contenderIds = div.contenderIds.filterNot { it in retiredIds }
            )
        }
        val updatedContracts = if (retiredIds.isEmpty()) state.contracts else {
            state.contracts.filterNot { it.fighterId in retiredIds }
        }

        // Merge newly queued HOF legends ahead of older uninducted ones
        val alreadyInducted = state.history.hallOfFame.map { it.fighterId }.toSet()
        val updatedHofQueue = (newHofQueueIds + state.history.hofInductionQueue)
            .distinct()
            .filterNot { it in alreadyInducted }

        // 3. AI Newgen Prospect Class: 16 fresh 20-23yo prospects across all 5 disciplines & both genders
        val (newgenFighters, newgenSummaries) = NewgenProspectGenerator.generateAnnualClass(
            state = state.copy(divisions = updatedDivs),
            newYear = newYear,
            existingRoster = agedRoster,
            rng = rng
        )
        val combinedRoster = agedRoster + newgenFighters

        val headlineSummary = buildString {
            append("$prospectsGrown prospects improved, $primeMaintained held prime, $veteransDeclined declined")
            if (acceleratedKoDeclines > 0) append(" ($acceleratedKoDeclines KO-accelerated)")
            if (retirements.isNotEmpty()) append(", ${retirements.size} retired")
            append(", and ${newgenFighters.size} newgens entered the universe.")
        }

        val seasonHeadline = Headline(
            id = DynastyEngine.uid("hd"),
            week = state.promotion.week,
            category = "SEASON",
            title = "JANUARY YEAR $newYear: ${newgenFighters.size} Newgen Prospects Arrive",
            body = headlineSummary
        )

        milestones += "Yr $newYear: ${newgenFighters.size} AI Newgen prospects debuted across 5 disciplines"

        val report = AnnualLifecycleReport(
            id = DynastyEngine.uid("ulr"),
            year = newYear,
            weekHeld = state.promotion.week,
            totalAged = totalAged,
            prospectsGrown = prospectsGrown,
            primeMaintained = primeMaintained,
            veteransDeclined = veteransDeclined,
            acceleratedKoDeclines = acceleratedKoDeclines,
            retirements = retirements,
            newgens = newgenSummaries,
            headlineSummary = headlineSummary
        )

        val nextState = state.copy(
            roster = combinedRoster,
            divisions = updatedDivs,
            contracts = updatedContracts,
            media = state.media.copy(
                headlines = (headlines + listOf(seasonHeadline) + state.media.headlines).take(40)
            ),
            history = state.history.copy(
                milestones = (milestones + state.history.milestones).take(35),
                hofInductionQueue = updatedHofQueue,
                annualLifecycleReports = (listOf(report) + state.history.annualLifecycleReports.filterNot { it.year == newYear }).take(15)
            ),
            savedAtMillis = System.currentTimeMillis()
        )
        return nextState to report
    }
}
