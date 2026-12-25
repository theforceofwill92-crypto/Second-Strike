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
     * Advances all non-retired fighters by 1 year via UniverseLifecycleEngine,
     * applying aging curves, KO-accelerated decline, dynamic retirements, HOF queue routing,
     * and the 16-fighter AI Newgen Prospect Class.
     */
    fun processAnnualCareerRollover(
        state: GameState,
        newYear: Int,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, CareerYearSummary> {
        val (nextState, report) = UniverseLifecycleEngine.processYearEnd(state, newYear, seed)
        val summary = CareerYearSummary(
            newYear = report.year,
            prospectsGrown = report.prospectsGrown,
            veteransDeclined = report.veteransDeclined,
            retiredNames = report.retirements.map { it.name },
            retiredHofIds = report.retirements.filter { it.hofQueued }.map { it.fighterId }
        )
        return nextState to summary
    }

    /**
     * Grants a small post-fight attribute growth nudge to young prospects winning bouts.
     */
    fun applyPostFightGrowth(fighter: Fighter, isWin: Boolean): Fighter {
        if (!isWin || fighter.age > 26 || fighter.overall >= fighter.effectivePotential) return fighter
        val attr = fighter.attributes
        val isWrestler = fighter.disciplineEnum == Discipline.WRESTLING || fighter.disciplineEnum == Discipline.SUMO
        val isGrappler = fighter.disciplineEnum == Discipline.GRAPPLING || fighter.disciplineEnum == Discipline.COMBAT_SAMBO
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
