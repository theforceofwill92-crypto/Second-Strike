package com.example.domain.engine

import com.example.domain.model.*
import kotlin.random.Random

data class CareerYearSummary(
    val newYear: Int,
    val prospectsGrown: Int,
    val veteransDeclined: Int,
    val retiredNames: List<String>,
    val retiredHofIds: List<String> = emptyList()
)

object CareerProgressionEngine {

    /**
     * Advances all non-retired fighters by 1 year, grows young prospects toward their hidden
     * potentialCeiling, applies wear-based decay to veterans, and triggers natural retirements.
     */
    fun processAnnualCareerRollover(
        state: GameState,
        newYear: Int,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, CareerYearSummary> {
        val rng = Random(seed)
        val retiredIds = mutableSetOf<String>()
        val retiredNames = mutableListOf<String>()
        val retiredHofIds = mutableListOf<String>()
        val headlines = mutableListOf<Headline>()
        val milestones = mutableListOf<String>()
        var prospectsGrown = 0
        var veteransDeclined = 0

        val updatedRoster = state.roster.map { f ->
            if (f.statusEnum == FighterStatus.RETIRED) return@map f
            val aged = f.age + 1
            val attr = f.attributes
            val curOvr = f.overall
            val ceil = f.effectivePotential

            // Natural retirement check for older, worn, or 3-KO-loss fighters
            val retireChance = when {
                aged >= 41 -> 0.85
                aged >= 39 -> 0.55
                f.consecutiveKoLosses >= 3 -> 0.65
                aged >= 36 && (f.wear >= 55 || attr.chin <= 72 || f.streak <= -2) -> 0.48
                aged >= 36 -> 0.25
                aged >= 35 && f.wear >= 70 -> 0.30
                else -> 0.0
            }
            if (retireChance > 0.0 && rng.nextDouble() < retireChance) {
                retiredIds += f.id
                retiredNames += f.name
                if (AwardsAndHofEngine.isHofEligibleLegend(state, f)) retiredHofIds += f.id
                headlines += Headline(
                    id = DynastyEngine.uid("hd"),
                    week = state.promotion.week,
                    category = "LEGACY",
                    title = "RETIREMENT: ${f.name} Leaves Gloves in the Arena",
                    body = "At age $aged (${f.record.display}), \"${f.nickname}\" retires from ${f.disciplineEnum.shortCode} competition and qualifies for Hall of Fame voting.",
                    discipline = f.primaryDiscipline
                )
                milestones += "Yr $newYear: ${f.name} retired (${f.record.display}) — HOF Eligible"
                return@map f.copy(
                    age = aged,
                    status = FighterStatus.RETIRED.name,
                    isChampion = false,
                    ranking = 0,
                    recoveryWeeks = 0,
                    medicalSuspensionDays = 0,
                    statusNote = "Retired at age $aged (${f.record.display})"
                )
            }

            // Career Curve Attribute Progression
            when {
                aged <= 27 && curOvr < ceil -> {
                    prospectsGrown++
                    val gap = (ceil - curOvr).coerceAtLeast(1)
                    val moraleFactor = if (f.morale >= 80) 1 else 0
                    val streakFactor = if (f.streak >= 2) 1 else 0
                    val gain = (1 + (gap / 5).coerceAtMost(2) + moraleFactor + streakFactor).coerceIn(1, 4)
                    val isGrappler = f.disciplineEnum == Discipline.GRAPPLING || f.disciplineEnum == Discipline.WRESTLING
                    val isStriker = f.disciplineEnum == Discipline.BOXING || f.disciplineEnum == Discipline.KICKBOXING
                    val newAttr = attr.copy(
                        striking = (attr.striking + if (isGrappler) gain / 2 else gain).coerceAtMost(ceil.coerceAtMost(98)),
                        grappling = (attr.grappling + if (isStriker) gain / 2 else gain).coerceAtMost(ceil.coerceAtMost(98)),
                        wrestling = (attr.wrestling + (gain * 0.7).toInt().coerceAtLeast(1)).coerceAtMost(96),
                        clinch = (attr.clinch + (gain * 0.6).toInt().coerceAtLeast(1)).coerceAtMost(95),
                        cardio = (attr.cardio + 1).coerceAtMost(97),
                        power = (attr.power + if (rng.nextBoolean()) 1 else 0).coerceAtMost(97),
                        speed = (attr.speed + if (rng.nextBoolean()) 1 else 0).coerceAtMost(97),
                        fightIq = (attr.fightIq + 2).coerceAtMost(96),
                        heart = (attr.heart + if (rng.nextBoolean()) 1 else 0).coerceAtMost(97)
                    )
                    f.copy(
                        age = aged,
                        attributes = newAttr,
                        drawPower = (f.drawPower + if (f.streak >= 2) 2 else 1).coerceAtMost(95),
                        statusNote = "Developing toward POT $ceil (+$gain growth)"
                    )
                }
                aged in 28..31 -> {
                    // Peak Prime: minor IQ & composure polish
                    f.copy(
                        age = aged,
                        attributes = attr.copy(
                            fightIq = (attr.fightIq + 1).coerceAtMost(98),
                            heart = (attr.heart + if (rng.nextDouble() < 0.35) 1 else 0).coerceAtMost(98)
                        )
                    )
                }
                aged >= 32 -> {
                    veteransDeclined++
                    val wearPenalty = if (f.wear >= 60) 2 else if (f.wear >= 35) 1 else 0
                    val agePenalty = when {
                        aged >= 37 -> 3
                        aged >= 34 -> 2
                        else -> 1
                    }
                    val drop = (agePenalty + wearPenalty).coerceAtMost(4)
                    val newAttr = attr.copy(
                        speed = (attr.speed - drop).coerceAtLeast(52),
                        chin = (attr.chin - ((drop + 1) / 2).coerceAtLeast(1)).coerceAtLeast(50),
                        cardio = (attr.cardio - (drop / 2).coerceAtLeast(1)).coerceAtLeast(55),
                        power = (attr.power - if (aged >= 36) 1 else 0).coerceAtLeast(58),
                        striking = (attr.striking - if (aged >= 35) 1 else 0).coerceAtLeast(56),
                        grappling = (attr.grappling - if (aged >= 36) 1 else 0).coerceAtLeast(56),
                        fightIq = (attr.fightIq + if (aged <= 35) 1 else 0).coerceAtMost(99)
                    )
                    f.copy(
                        age = aged,
                        attributes = newAttr,
                        wear = (f.wear + 4).coerceAtMost(100),
                        statusNote = if (aged >= 35) "Aging decline (Wear ${f.wear + 4}%)" else f.statusNote
                    )
                }
                else -> f.copy(age = aged)
            }
        }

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

        val yearHeadline = Headline(
            id = DynastyEngine.uid("hd"),
            week = state.promotion.week,
            category = "SEASON",
            title = "Year $newYear Career Report: $prospectsGrown Prospects Improved",
            body = buildString {
                append("$prospectsGrown young fighters grew toward their potential ceilings, ")
                append("$veteransDeclined veterans logged age/wear regression")
                if (retiredNames.isNotEmpty()) append(", and ${retiredNames.joinToString()} announced retirement!")
                else append(".")
            }
        )

        val summary = CareerYearSummary(newYear, prospectsGrown, veteransDeclined, retiredNames, retiredHofIds)
        val nextState = state.copy(
            roster = updatedRoster,
            divisions = updatedDivs,
            contracts = updatedContracts,
            media = state.media.copy(
                headlines = (headlines + listOf(yearHeadline) + state.media.headlines).take(35)
            ),
            history = state.history.copy(
                milestones = (milestones + state.history.milestones).take(30)
            )
        )
        return nextState to summary
    }

    /**
     * Grants a small post-fight attribute growth nudge to young prospects winning bouts.
     */
    fun applyPostFightGrowth(fighter: Fighter, isWin: Boolean): Fighter {
        if (!isWin || fighter.age > 26 || fighter.overall >= fighter.effectivePotential) return fighter
        val attr = fighter.attributes
        val isWrestler = fighter.disciplineEnum == Discipline.WRESTLING
        val isGrappler = fighter.disciplineEnum == Discipline.GRAPPLING
        val newAttr = when {
            isWrestler -> attr.copy(wrestling = (attr.wrestling + 1).coerceAtMost(98), clinch = (attr.clinch + 1).coerceAtMost(98))
            isGrappler -> attr.copy(grappling = (attr.grappling + 1).coerceAtMost(98), fightIq = (attr.fightIq + 1).coerceAtMost(96))
            else -> attr.copy(striking = (attr.striking + 1).coerceAtMost(98), fightIq = (attr.fightIq + 1).coerceAtMost(96))
        }
        return fighter.copy(
            attributes = newAttr,
            drawPower = (fighter.drawPower + 1).coerceAtMost(96),
            statusNote = "Post-win prospect surge toward POT ${fighter.effectivePotential}"
        )
    }
}
