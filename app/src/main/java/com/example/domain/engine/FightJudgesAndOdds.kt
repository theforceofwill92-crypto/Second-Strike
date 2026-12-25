package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

internal data class RoundScoringMetrics(
    val redStrikes: Int,
    val blueStrikes: Int,
    val redTakedowns: Int,
    val blueTakedowns: Int,
    val redCtrlSec: Int,
    val blueCtrlSec: Int,
    val redKd: Int,
    val blueKd: Int,
    val redSub: Int,
    val blueSub: Int,
    val redCutDamage: Int,
    val blueCutDamage: Int,
    val redPoints: Int = 0,
    val bluePoints: Int = 0
)

internal object FightJudgesAndOdds {

    val panel: List<JudgeProfile> = listOf(
        JudgeProfile(
            id = "j_vance",
            name = "Sal Vance",
            biasLabel = "Damage",
            damageWeight = 1.45,
            controlWeight = 0.55,
            volumeWeight = 0.85
        ),
        JudgeProfile(
            id = "j_ortiz",
            name = "Elena Ortiz",
            biasLabel = "Control",
            damageWeight = 0.85,
            controlWeight = 1.55,
            volumeWeight = 1.05
        ),
        JudgeProfile(
            id = "j_sato",
            name = "Kenji Sato",
            biasLabel = "Volume",
            damageWeight = 1.05,
            controlWeight = 0.85,
            volumeWeight = 1.38
        )
    )

    fun computeFinishProbabilities(
        discipline: Discipline,
        red: Fighter,
        blue: Fighter,
        redHealth: Int,
        blueHealth: Int,
        redStamina: Int,
        blueStamina: Int,
        cutRed: Int,
        cutBlue: Int,
        refFactor: Double
    ): FinishProbabilities {
        val avgFatigueBoost = ((100 - minOf(redStamina, blueStamina)) * 0.14).coerceIn(0.0, 14.0)
        val lowestHealth = minOf(redHealth, blueHealth)
        val healthDanger = ((100 - lowestHealth) * 0.42).coerceIn(0.0, 38.0)
        val worstCut = max(cutRed, cutBlue)

        return when (discipline) {
            Discipline.BOXING -> {
                val powerEdge = (max(red.attributes.power, blue.attributes.power) - minOf(red.attributes.chin, blue.attributes.chin)) * 0.25
                val ko = (10.0 + healthDanger + avgFatigueBoost * 0.6 + powerEdge).times(refFactor).roundToInt().coerceIn(5, 78)
                val doc = (if (worstCut > 25) (worstCut - 20) * 0.45 else 2.0).times(refFactor).roundToInt().coerceIn(1, 32)
                FinishProbabilities(koTkoPct = ko, submissionPct = 0, doctorStopPct = doc)
            }
            Discipline.KICKBOXING -> {
                val powerEdge = (max(red.attributes.power, blue.attributes.power) - minOf(red.attributes.chin, blue.attributes.chin)) * 0.28
                val ko = (14.0 + healthDanger * 1.05 + avgFatigueBoost * 0.7 + powerEdge).times(refFactor).roundToInt().coerceIn(7, 82)
                val doc = (if (worstCut > 22) (worstCut - 18) * 0.5 else 3.0).times(refFactor).roundToInt().coerceIn(1, 36)
                FinishProbabilities(koTkoPct = ko, submissionPct = 0, doctorStopPct = doc)
            }
            Discipline.GRAPPLING -> {
                val grapEdge = (max(red.attributes.grappling, blue.attributes.grappling) - 70) * 0.9
                val sub = (22.0 + grapEdge + avgFatigueBoost * 0.9 + (100 - lowestHealth) * 0.2).roundToInt().coerceIn(12, 85)
                FinishProbabilities(koTkoPct = 0, submissionPct = sub, doctorStopPct = 0)
            }
            Discipline.MMA -> {
                val powerEdge = (max(red.attributes.power, blue.attributes.power) - minOf(red.attributes.chin, blue.attributes.chin)) * 0.24
                val ko = (12.0 + healthDanger * 0.95 + avgFatigueBoost * 0.65 + powerEdge).times(refFactor).roundToInt().coerceIn(6, 75)
                val grapEdge = (max(red.attributes.grappling, blue.attributes.grappling) - minOf(red.attributes.grappling, blue.attributes.grappling)) * 0.45
                val sub = (9.0 + grapEdge + avgFatigueBoost * 0.55).roundToInt().coerceIn(4, 58)
                val doc = (if (worstCut > 20) (worstCut - 16) * 0.55 else 3.0).times(refFactor).roundToInt().coerceIn(2, 38)
                FinishProbabilities(koTkoPct = ko, submissionPct = sub, doctorStopPct = doc)
            }
            Discipline.WRESTLING, Discipline.SUMO -> FinishProbabilities(koTkoPct = 0, submissionPct = 0, doctorStopPct = 0)
            Discipline.BARE_KNUCKLE -> {
                val powerEdge = (max(red.attributes.power, blue.attributes.power) - minOf(red.attributes.chin, blue.attributes.chin)) * 0.30
                val ko = (18.0 + healthDanger * 1.15 + avgFatigueBoost * 0.7 + powerEdge).times(refFactor).roundToInt().coerceIn(10, 88)
                val doc = (if (worstCut > 14) (worstCut - 10) * 1.1 else 8.0).times(refFactor).roundToInt().coerceIn(6, 62)
                FinishProbabilities(koTkoPct = ko, submissionPct = 0, doctorStopPct = doc)
            }
            Discipline.COMBAT_SAMBO -> {
                val ko = (14.0 + healthDanger + avgFatigueBoost * 0.6).times(refFactor).roundToInt().coerceIn(8, 76)
                val sub = (18.0 + avgFatigueBoost * 0.7).roundToInt().coerceIn(10, 68)
                val doc = (if (worstCut > 24) (worstCut - 18) * 0.5 else 3.0).times(refFactor).roundToInt().coerceIn(2, 34)
                FinishProbabilities(koTkoPct = ko, submissionPct = sub, doctorStopPct = doc)
            }
        }
    }

    fun scoreRoundForJudge(
        judge: JudgeProfile,
        discipline: Discipline,
        m: RoundScoringMetrics,
        rng: Random
    ): Pair<Int, Int> {
        if (discipline in setOf(Discipline.GRAPPLING, Discipline.WRESTLING, Discipline.SUMO, Discipline.COMBAT_SAMBO)) {
            return when {
                m.redPoints > m.bluePoints -> 10 to 9
                m.bluePoints > m.redPoints -> 9 to 10
                m.redCtrlSec >= m.blueCtrlSec -> 10 to 9
                else -> 9 to 10
            }
        }
        val redDamage = m.redKd * 24.0 + m.blueCutDamage * 0.42
        val blueDamage = m.blueKd * 24.0 + m.redCutDamage * 0.42
        val redControl = m.redTakedowns * 9.0 + m.redCtrlSec * 0.11 + m.redSub * 11.0
        val blueControl = m.blueTakedowns * 9.0 + m.blueCtrlSec * 0.11 + m.blueSub * 11.0

        val redScore = redDamage * judge.damageWeight + redControl * judge.controlWeight + m.redStrikes * judge.volumeWeight
        val blueScore = blueDamage * judge.damageWeight + blueControl * judge.controlWeight + m.blueStrikes * judge.volumeWeight
        val diff = (redScore - blueScore) + rng.nextDouble(-4.2, 4.2)

        return when {
            diff >= 21.0 || (m.redKd >= 1 && diff > 5.0) -> 10 to 8
            diff <= -21.0 || (m.blueKd >= 1 && diff < -5.0) -> 8 to 10
            diff >= 0.0 -> 10 to 9
            else -> 9 to 10
        }
    }

    fun resolveDecision(
        red: Fighter,
        blue: Fighter,
        cards: List<JudgeScorecard>
    ): Triple<String?, FinishMethod, List<String>> {
        var redJudges = 0
        var blueJudges = 0
        val strings = cards.map { card ->
            when (card.favoredCorner) {
                1 -> redJudges++
                -1 -> blueJudges++
            }
            "${card.judge.name.substringAfterLast(' ')} (${card.judge.biasLabel}): ${card.summary}"
        }
        return when {
            redJudges == 3 -> Triple(red.id, FinishMethod.UNANIMOUS_DEC, strings)
            blueJudges == 3 -> Triple(blue.id, FinishMethod.UNANIMOUS_DEC, strings)
            redJudges == 2 && blueJudges == 0 -> Triple(red.id, FinishMethod.MAJORITY_DEC, strings)
            blueJudges == 2 && redJudges == 0 -> Triple(blue.id, FinishMethod.MAJORITY_DEC, strings)
            redJudges == 2 -> Triple(red.id, FinishMethod.SPLIT_DEC, strings)
            blueJudges == 2 -> Triple(blue.id, FinishMethod.SPLIT_DEC, strings)
            else -> Triple(null, FinishMethod.DRAW, strings)
        }
    }
}
