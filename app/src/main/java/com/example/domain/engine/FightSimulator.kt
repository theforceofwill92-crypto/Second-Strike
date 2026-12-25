package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

object FightSimulator {

    fun simulateEvent(state: GameState, event: FightEvent, seed: Long = System.currentTimeMillis()): LiveFightNightSession {
        val rng = Random(seed)
        val simBouts = event.bouts.mapNotNull { bout ->
            val red = state.roster.firstOrNull { it.id == bout.redFighterId } ?: return@mapNotNull null
            val blue = state.roster.firstOrNull { it.id == bout.blueFighterId } ?: return@mapNotNull null
            simulateBout(bout, red, blue, state.commission, rng)
        }
        return LiveFightNightSession(
            event = event,
            simulatedBouts = simBouts,
            currentBoutIndex = 0,
            currentRoundIndex = -1,
            autoPlaying = false,
            finishedEvent = false
        )
    }

    private fun simulateBout(
        bout: Bout,
        red: Fighter,
        blue: Fighter,
        commission: CommissionState,
        rng: Random
    ): SimulatedBout {
        val discipline = bout.disciplineEnum
        when (discipline) {
            Discipline.WRESTLING -> return WrestlingBoutSimulator.simulate(bout, red, blue, rng)
            Discipline.BARE_KNUCKLE -> return NewDisciplinesBoutSimulators.simulateBareKnuckle(bout, red, blue, commission, rng)
            Discipline.SUMO -> return NewDisciplinesBoutSimulators.simulateSumo(bout, red, blue, rng)
            Discipline.COMBAT_SAMBO -> return NewDisciplinesBoutSimulators.simulateCombatSambo(bout, red, blue, commission, rng)
            Discipline.MMA, Discipline.BOXING, Discipline.KICKBOXING, Discipline.GRAPPLING -> Unit
        }
        val totalRounds = bout.rounds.coerceAtLeast(1)
        val refFactor = when (commission.refStrictness) {
            1 -> 0.85
            3 -> 1.18
            else -> 1.0
        }

        val roundsLog = mutableListOf<RoundStats>()
        val judgeRedRounds = List(3) { mutableListOf<Int>() }
        val judgeBlueRounds = List(3) { mutableListOf<Int>() }
        val judgeRedTotals = MutableList(3) { 0 }
        val judgeBlueTotals = MutableList(3) { 0 }

        var finishedMethod: FinishMethod? = null
        var winnerId: String? = null
        var finishRound = totalRounds
        var finishClock = "${bout.roundMinutes}:00"
        var isOvertime = false
        var overtimeNote = ""

        var redHealth = 100
        var blueHealth = 100
        var redStamina = 100
        var blueStamina = 100
        var cutRed = 0
        var cutBlue = 0
        var redCumulativeKd = 0
        var blueCumulativeKd = 0

        for (r in 1..totalRounds) {
            val redAttr = red.attributes
            val blueAttr = blue.attributes
            val lines = mutableListOf<CommentaryLine>()

            val fatigueRed = (redStamina / 100.0).coerceIn(0.62, 1.0)
            val fatigueBlue = (blueStamina / 100.0).coerceIn(0.62, 1.0)

            var redStrikes = 0
            var blueStrikes = 0
            var redTd = 0
            var blueTd = 0
            var redCtrl = 0
            var blueCtrl = 0
            var redKd = 0
            var blueKd = 0
            var redSub = 0
            var blueSub = 0
            var redPts = 0
            var bluePts = 0
            var roundCutRed = 0
            var roundCutBlue = 0
            var doctorCheck = false

            when (discipline) {
                Discipline.MMA -> {
                    redStrikes = ((redAttr.striking * 0.22 + redAttr.speed * 0.12) * fatigueRed + rng.nextInt(5, 15)).toInt()
                    blueStrikes = ((blueAttr.striking * 0.22 + blueAttr.speed * 0.12) * fatigueBlue + rng.nextInt(5, 15)).toInt()

                    val tdChanceRed = ((redAttr.wrestling * 0.65 + redAttr.grappling * 0.35) - (blueAttr.wrestling * 0.6 + blueAttr.clinch * 0.2)) / 100.0
                    val tdChanceBlue = ((blueAttr.wrestling * 0.65 + blueAttr.grappling * 0.35) - (redAttr.wrestling * 0.6 + redAttr.clinch * 0.2)) / 100.0
                    if (rng.nextDouble() < tdChanceRed.coerceIn(0.14, 0.72)) {
                        redTd = rng.nextInt(1, 3)
                        redCtrl = rng.nextInt(38, 138)
                    }
                    if (rng.nextDouble() < tdChanceBlue.coerceIn(0.14, 0.72)) {
                        blueTd = rng.nextInt(1, 3)
                        blueCtrl = rng.nextInt(38, 138)
                    }
                    if (redCtrl > 45 && rng.nextDouble() < 0.34 + (redAttr.grappling - blueAttr.grappling) * 0.008) redSub = 1
                    if (blueCtrl > 45 && rng.nextDouble() < 0.34 + (blueAttr.grappling - redAttr.grappling) * 0.008) blueSub = 1

                    val redKoThreat = ((redAttr.power * 0.7 + redAttr.striking * 0.3 - (blueAttr.chin * 0.6 + blueAttr.heart * 0.25)) / 100.0) * refFactor
                    val blueKoThreat = ((blueAttr.power * 0.7 + blueAttr.striking * 0.3 - (redAttr.chin * 0.6 + redAttr.heart * 0.25)) / 100.0) * refFactor
                    if (rng.nextDouble() < (0.08 + redKoThreat * 0.28).coerceIn(0.03, 0.25)) {
                        redKd = 1; redCumulativeKd++
                        lines += CommentaryLine(r, formatClock(bout.roundMinutes, rng), "${red.name} drops ${blue.name} with a thunderous 4oz shot!", "KNOCKDOWN", true)
                    } else if (rng.nextDouble() < (0.08 + blueKoThreat * 0.28).coerceIn(0.03, 0.25)) {
                        blueKd = 1; blueCumulativeKd++
                        lines += CommentaryLine(r, formatClock(bout.roundMinutes, rng), "${blue.name} sits ${red.name} down along the cage fence!", "KNOCKDOWN", false)
                    }

                    roundCutBlue = (redStrikes / 3 + if (rng.nextDouble() < 0.22) rng.nextInt(10, 24) else 0)
                    roundCutRed = (blueStrikes / 3 + if (rng.nextDouble() < 0.22) rng.nextInt(10, 24) else 0)
                    cutBlue = (cutBlue + roundCutBlue).coerceAtMost(100)
                    cutRed = (cutRed + roundCutRed).coerceAtMost(100)

                    lines += CommentaryLine(r, "3:40", "Cage pace: ${red.name} lands $redStrikes sig strikes vs $blueStrikes from ${blue.name}.", "STRIKE", redStrikes >= blueStrikes)
                    if (redTd > 0 || blueTd > 0) {
                        val leader = if (redCtrl >= blueCtrl) red.name else blue.name
                        lines += CommentaryLine(r, "2:05", "$leader drives the bout to the mat (${max(redCtrl, blueCtrl)}s control + ground strikes).", "GRAPPLE", redCtrl >= blueCtrl)
                    }
                    if (redSub > 0) lines += CommentaryLine(r, "0:55", "${red.name} attacks a deep submission off the transition!", "SUB", true)
                    if (blueSub > 0) lines += CommentaryLine(r, "0:48", "${blue.name} locks up a tight choke attempt along the fence!", "SUB", false)
                }

                Discipline.BOXING -> {
                    // Punches only — zero takedowns, ground strikes, or submissions
                    redStrikes = ((redAttr.striking * 0.26 + redAttr.speed * 0.16) * fatigueRed + rng.nextInt(8, 22)).toInt()
                    blueStrikes = ((blueAttr.striking * 0.26 + blueAttr.speed * 0.16) * fatigueBlue + rng.nextInt(8, 22)).toInt()

                    val redKdP = ((redAttr.power * 0.65 + redAttr.striking * 0.35 - (blueAttr.chin * 0.62 + blueAttr.heart * 0.22)) / 100.0) * 0.19 + 0.03
                    val blueKdP = ((blueAttr.power * 0.65 + blueAttr.striking * 0.35 - (redAttr.chin * 0.62 + redAttr.heart * 0.22)) / 100.0) * 0.19 + 0.03
                    if (rng.nextDouble() < redKdP.coerceIn(0.02, 0.18)) {
                        redKd = 1; redCumulativeKd++
                        lines += CommentaryLine(r, formatClock(bout.roundMinutes, rng), "DOWN GOES ${blue.name.uppercase()}! Referee opens the mandatory 10-count!", "KNOCKDOWN", true)
                    } else if (rng.nextDouble() < blueKdP.coerceIn(0.02, 0.18)) {
                        blueKd = 1; blueCumulativeKd++
                        lines += CommentaryLine(r, formatClock(bout.roundMinutes, rng), "MASSIVE RIGHT HAND! ${blue.name} scores a knockdown!", "KNOCKDOWN", false)
                    }
                    roundCutBlue = (redStrikes / 5 + if (rng.nextDouble() < 0.18) rng.nextInt(8, 20) else 0)
                    roundCutRed = (blueStrikes / 5 + if (rng.nextDouble() < 0.18) rng.nextInt(8, 20) else 0)
                    cutBlue = (cutBlue + roundCutBlue).coerceAtMost(100)
                    cutRed = (cutRed + roundCutRed).coerceAtMost(100)

                    lines += CommentaryLine(r, "1:45", "10oz leather (punches only): ${red.name} lands $redStrikes clean shots to ${blue.name}'s $blueStrikes.", "STRIKE", redStrikes >= blueStrikes)
                }

                Discipline.KICKBOXING -> {
                    // Standup strikes + Thai clinch knees — zero takedowns or submissions
                    redStrikes = ((redAttr.striking * 0.25 + redAttr.speed * 0.15 + redAttr.clinch * 0.05) * fatigueRed + rng.nextInt(7, 19)).toInt()
                    blueStrikes = ((blueAttr.striking * 0.25 + blueAttr.speed * 0.15 + blueAttr.clinch * 0.05) * fatigueBlue + rng.nextInt(7, 19)).toInt()

                    val clinchFavorsRed = (redAttr.clinch * 1.2 + redAttr.power * 0.4) >= (blueAttr.clinch * 1.2 + blueAttr.power * 0.4)
                    if (rng.nextDouble() < 0.50) {
                        lines += CommentaryLine(r, "1:58", "${if (clinchFavorsRed) red.name else blue.name} lands heavy Thai clinch knees before the ref breaks.", "CLINCH", clinchFavorsRed)
                    }
                    val redKdP = ((redAttr.power * 0.55 + redAttr.striking * 0.35 + redAttr.clinch * 0.1 - (blueAttr.chin * 0.62 + blueAttr.heart * 0.2)) / 100.0) * 0.22 + 0.05
                    val blueKdP = ((blueAttr.power * 0.55 + blueAttr.striking * 0.35 + blueAttr.clinch * 0.1 - (redAttr.chin * 0.62 + redAttr.heart * 0.2)) / 100.0) * 0.22 + 0.05
                    if (rng.nextDouble() < redKdP.coerceIn(0.02, 0.22)) {
                        redKd = 1; redCumulativeKd++
                        lines += CommentaryLine(r, formatClock(bout.roundMinutes, rng), "THUNDEROUS HEAD KICK! ${blue.name} takes a standing eight-count!", "KNOCKDOWN", true)
                    } else if (rng.nextDouble() < blueKdP.coerceIn(0.02, 0.22)) {
                        blueKd = 1; blueCumulativeKd++
                        lines += CommentaryLine(r, formatClock(bout.roundMinutes, rng), "SWITCH KNEE! ${red.name} hits the canvas!", "KNOCKDOWN", false)
                    }
                    roundCutBlue = (redStrikes / 4 + if (rng.nextDouble() < 0.20) rng.nextInt(9, 20) else 0)
                    roundCutRed = (blueStrikes / 4 + if (rng.nextDouble() < 0.20) rng.nextInt(9, 20) else 0)
                    cutBlue = (cutBlue + roundCutBlue).coerceAtMost(100)
                    cutRed = (cutRed + roundCutRed).coerceAtMost(100)

                    lines += CommentaryLine(r, "0:40", "Standup exchange: ${red.name} $redStrikes vs ${blue.name} $blueStrikes (8oz gloves).", "STRIKE", redStrikes >= blueStrikes)
                }

                Discipline.GRAPPLING -> {
                    // Submission-only / positional points — zero strikes or knockdowns
                    redTd = rng.nextInt(1, 5)
                    blueTd = rng.nextInt(1, 5)
                    val totalSecs = bout.roundMinutes * 60
                    val redWeight = redAttr.grappling + redAttr.wrestling * 0.45 + redAttr.fightIq * 0.35 + rng.nextInt(-8, 12)
                    val blueWeight = blueAttr.grappling + blueAttr.wrestling * 0.45 + blueAttr.fightIq * 0.35 + rng.nextInt(-8, 12)
                    val redShare = (redWeight / (redWeight + blueWeight)).coerceIn(0.25, 0.75)
                    redCtrl = (totalSecs * redShare * 0.72).toInt()
                    blueCtrl = (totalSecs * (1.0 - redShare) * 0.72).toInt()
                    redSub = max(1, ((redAttr.grappling - 72) / 7) + rng.nextInt(0, 3))
                    blueSub = max(1, ((blueAttr.grappling - 72) / 7) + rng.nextInt(0, 3))
                    redPts = redTd * 2 + (if (redCtrl > blueCtrl) 4 else 0) + redSub * 2
                    bluePts = blueTd * 2 + (if (blueCtrl > redCtrl) 4 else 0) + blueSub * 2

                    lines += CommentaryLine(r, "6:45", "Points exchange: ${red.name} ($redPts pts) vs ${blue.name} ($bluePts pts) — no strikes allowed.", "GRAPPLE", redPts >= bluePts)
                    lines += CommentaryLine(r, "3:12", "${if (redCtrl >= blueCtrl) red.name else blue.name} threatens back-mount control (${max(redCtrl, blueCtrl)}s).", "SUB", redCtrl >= blueCtrl)
                }
                Discipline.WRESTLING, Discipline.BARE_KNUCKLE, Discipline.SUMO, Discipline.COMBAT_SAMBO -> Unit
            }

            // Update fighter Health & Stamina vitals dynamically
            val blueDmg = if (discipline == Discipline.GRAPPLING) redSub * 4 else (redStrikes * 0.72 + redKd * 22 + redCtrl * 0.04 + redSub * 5).roundToInt()
            val redDmg = if (discipline == Discipline.GRAPPLING) blueSub * 4 else (blueStrikes * 0.72 + blueKd * 22 + blueCtrl * 0.04 + blueSub * 5).roundToInt()
            blueHealth = (blueHealth - blueDmg).coerceIn(8, 100)
            redHealth = (redHealth - redDmg).coerceIn(8, 100)
            redStamina = (redStamina - ((100 - redAttr.cardio) * 0.14 + 9 + blueCtrl * 0.04).roundToInt()).coerceIn(18, 100)
            blueStamina = (blueStamina - ((100 - blueAttr.cardio) * 0.14 + 9 + redCtrl * 0.04).roundToInt()).coerceIn(18, 100)

            val probs = FightJudgesAndOdds.computeFinishProbabilities(
                discipline, red, blue, redHealth, blueHealth, redStamina, blueStamina, cutRed, cutBlue, refFactor
            )

            // Doctor Check / Stoppage Check for striking disciplines
            if (discipline != Discipline.GRAPPLING && (cutRed >= 48 || cutBlue >= 48)) {
                doctorCheck = true
                val cutName = if (cutBlue >= cutRed) blue.name else red.name
                lines += CommentaryLine(r, formatClock(bout.roundMinutes, rng), "Ringside physician inspects a worsening cut near $cutName's eyebrow.", "DOCTOR", cutBlue >= cutRed)
                if ((cutBlue >= 70 || cutRed >= 70) && rng.nextDouble() < (probs.doctorStopPct / 100.0)) {
                    finishedMethod = FinishMethod.DOCTOR_STOP
                    winnerId = if (cutBlue >= cutRed) red.id else blue.id
                    finishRound = r
                    finishClock = formatClock(bout.roundMinutes, rng)
                    lines += CommentaryLine(r, finishClock, "DOCTOR STOPPAGE! Physician waves off the bout to protect ${cutName}'s vision.", "FINISH", winnerId == red.id)
                }
            }

            // Discipline-specific KO/TKO/Submission Finish Resolution
            if (finishedMethod == null) {
                when (discipline) {
                    Discipline.MMA -> {
                        val bHeart = 1.0 - (blueAttr.heart - 75) * 0.006
                        val rHeart = 1.0 - (redAttr.heart - 75) * 0.006
                        val rFin = ((redKd * 0.34) + (redSub * 0.28) + max(0, 42 - blueHealth) * 0.007) * bHeart * refFactor
                        val bFin = ((blueKd * 0.34) + (blueSub * 0.28) + max(0, 42 - redHealth) * 0.007) * rHeart * refFactor
                        if (rng.nextDouble() < rFin) {
                            finishedMethod = if (redSub > 0 && redKd == 0) FinishMethod.SUBMISSION else if (rng.nextBoolean()) FinishMethod.KO else FinishMethod.TKO
                            winnerId = red.id; finishRound = r; finishClock = formatClock(bout.roundMinutes, rng)
                            lines += CommentaryLine(r, finishClock, "WAVE IT OFF! ${red.name} finishes ${blue.name} via ${finishedMethod.label}!", "FINISH", true)
                        } else if (rng.nextDouble() < bFin) {
                            finishedMethod = if (blueSub > 0 && blueKd == 0) FinishMethod.SUBMISSION else if (rng.nextBoolean()) FinishMethod.KO else FinishMethod.TKO
                            winnerId = blue.id; finishRound = r; finishClock = formatClock(bout.roundMinutes, rng)
                            lines += CommentaryLine(r, finishClock, "STOPPAGE! ${blue.name} stops ${red.name} via ${finishedMethod.label}!", "FINISH", false)
                        }
                    }
                    Discipline.BOXING -> {
                        if (redKd > 0 && (redCumulativeKd >= 3 || blueHealth <= 22 || rng.nextDouble() < 0.28 * refFactor)) {
                            finishedMethod = if (rng.nextDouble() < 0.55) FinishMethod.KO else FinishMethod.TKO
                            winnerId = red.id; finishRound = r; finishClock = formatClock(bout.roundMinutes, rng)
                            lines += CommentaryLine(r, finishClock, "TEN-COUNT WAIVED! ${red.name} wins via ${finishedMethod.label}!", "FINISH", true)
                        } else if (blueKd > 0 && (blueCumulativeKd >= 3 || redHealth <= 22 || rng.nextDouble() < 0.28 * refFactor)) {
                            finishedMethod = if (rng.nextDouble() < 0.55) FinishMethod.KO else FinishMethod.TKO
                            winnerId = blue.id; finishRound = r; finishClock = formatClock(bout.roundMinutes, rng)
                            lines += CommentaryLine(r, finishClock, "RING STOPPAGE! ${blue.name} claims ${finishedMethod.label}!", "FINISH", false)
                        }
                    }
                    Discipline.KICKBOXING -> {
                        if (redKd > 0 && (redCumulativeKd >= 2 || blueHealth <= 24 || rng.nextDouble() < 0.32 * refFactor)) {
                            finishedMethod = if (rng.nextBoolean()) FinishMethod.KO else FinishMethod.TKO
                            winnerId = red.id; finishRound = r; finishClock = formatClock(bout.roundMinutes, rng)
                            lines += CommentaryLine(r, finishClock, "3-KNOCKDOWN RULE! ${red.name} wins by ${finishedMethod.label}!", "FINISH", true)
                        } else if (blueKd > 0 && (blueCumulativeKd >= 2 || redHealth <= 24 || rng.nextDouble() < 0.32 * refFactor)) {
                            finishedMethod = if (rng.nextBoolean()) FinishMethod.KO else FinishMethod.TKO
                            winnerId = blue.id; finishRound = r; finishClock = formatClock(bout.roundMinutes, rng)
                            lines += CommentaryLine(r, finishClock, "REF STEPS IN! ${blue.name} wins by ${finishedMethod.label}!", "FINISH", false)
                        }
                    }
                    Discipline.GRAPPLING -> {
                        val subRoll = rng.nextDouble()
                        val rSubP = (0.34 + (redAttr.grappling - blueAttr.grappling) * 0.015).coerceIn(0.14, 0.58)
                        val bSubP = (0.34 + (blueAttr.grappling - redAttr.grappling) * 0.015).coerceIn(0.14, 0.58)
                        if (subRoll < rSubP * 0.78) {
                            val subName = listOf("Rear-Naked Choke", "Inside Heel Hook", "Armbar", "Darce Choke", "Triangle Choke").random(rng)
                            finishedMethod = FinishMethod.SUBMISSION; winnerId = red.id; finishRound = r; finishClock = formatClock(bout.roundMinutes, rng)
                            lines += CommentaryLine(r, finishClock, "TAP! ${red.name} forces the tap via $subName!", "FINISH", true)
                        } else if (subRoll < (rSubP + bSubP) * 0.78) {
                            val subName = listOf("Rear-Naked Choke", "Inside Heel Hook", "Kimura", "Guillotine Choke", "Kneebar").random(rng)
                            finishedMethod = FinishMethod.SUBMISSION; winnerId = blue.id; finishRound = r; finishClock = formatClock(bout.roundMinutes, rng)
                            lines += CommentaryLine(r, finishClock, "IT'S TIGHT! ${blue.name} finishes with a $subName!", "FINISH", false)
                        } else if (r == totalRounds) {
                            isOvertime = true
                            val redEsc = (rng.nextInt(14, 72) - ((redAttr.grappling - 80) / 2)).coerceAtLeast(8)
                            val blueEsc = (rng.nextInt(14, 72) - ((blueAttr.grappling - 80) / 2)).coerceAtLeast(8)
                            finishedMethod = FinishMethod.OVERTIME_WIN
                            if (redEsc <= blueEsc) {
                                winnerId = red.id; overtimeNote = "OT Escape Time: ${redEsc}s vs ${blueEsc}s"
                                lines += CommentaryLine(r, "OT", "OVERTIME! ${red.name} escapes in ${redEsc}s to beat ${blueEsc}s!", "FINISH", true)
                            } else {
                                winnerId = blue.id; overtimeNote = "OT Escape Time: ${blueEsc}s vs ${redEsc}s"
                                lines += CommentaryLine(r, "OT", "OVERTIME! ${blue.name} escapes in ${blueEsc}s to beat ${redEsc}s!", "FINISH", false)
                            }
                        }
                    }
                    Discipline.WRESTLING, Discipline.BARE_KNUCKLE, Discipline.SUMO, Discipline.COMBAT_SAMBO -> Unit
                }
            }

            // Score round with 3 individual biased judges
            val metrics = RoundScoringMetrics(
                redStrikes, blueStrikes, redTd, blueTd, redCtrl, blueCtrl, redKd, blueKd, redSub, blueSub,
                roundCutRed, roundCutBlue, redPts, bluePts
            )
            val jRed = mutableListOf<Int>()
            val jBlue = mutableListOf<Int>()
            FightJudgesAndOdds.panel.forEachIndexed { idx, judge ->
                val (rp, bp) = FightJudgesAndOdds.scoreRoundForJudge(judge, discipline, metrics, rng)
                jRed += rp; jBlue += bp
                judgeRedRounds[idx] += rp; judgeBlueRounds[idx] += bp
                judgeRedTotals[idx] += rp; judgeBlueTotals[idx] += bp
            }

            roundsLog += RoundStats(
                roundNumber = r,
                redSigStrikes = redStrikes, blueSigStrikes = blueStrikes,
                redTakedowns = redTd, blueTakedowns = blueTd,
                redControlSeconds = redCtrl, blueControlSeconds = blueCtrl,
                redKnockdowns = redKd, blueKnockdowns = blueKd,
                redSubAttempts = redSub, blueSubAttempts = blueSub,
                judgeScoresRed = jRed, judgeScoresBlue = jBlue,
                commentary = lines,
                redHealth = redHealth, blueHealth = blueHealth,
                redStamina = redStamina, blueStamina = blueStamina,
                redPoints = redPts, bluePoints = bluePts,
                doctorCheck = doctorCheck, finishProbabilities = probs
            )
            if (finishedMethod != null) break
        }

        val judgeScorecards = FightJudgesAndOdds.panel.mapIndexed { idx, judge ->
            JudgeScorecard(judge, judgeRedRounds[idx], judgeBlueRounds[idx], judgeRedTotals[idx], judgeBlueTotals[idx])
        }

        val finalWinnerId: String?
        val finalMethod: FinishMethod
        val scorecardStrings: List<String>

        if (discipline == Discipline.GRAPPLING) {
            finalMethod = finishedMethod ?: FinishMethod.OVERTIME_WIN
            finalWinnerId = winnerId ?: red.id
            scorecardStrings = listOf(if (overtimeNote.isNotEmpty()) overtimeNote else "Sub-Only Official Result")
        } else if (finishedMethod != null) {
            finalMethod = finishedMethod
            finalWinnerId = winnerId
            scorecardStrings = judgeScorecards.map { "${it.judge.name.substringAfterLast(' ')}: ${it.summary}" }
        } else {
            val resolved = FightJudgesAndOdds.resolveDecision(red, blue, judgeScorecards)
            finalWinnerId = resolved.first
            finalMethod = resolved.second
            scorecardStrings = resolved.third
        }

        val winnerName = when (finalWinnerId) { red.id -> red.name; blue.id -> blue.name; else -> "Draw" }
        val totalAction = roundsLog.sumOf {
            it.redSigStrikes + it.blueSigStrikes + (it.redKnockdowns + it.blueKnockdowns) * 20 +
                (it.redSubAttempts + it.blueSubAttempts) * 14 + (it.redTakedowns + it.blueTakedowns) * 8
        }
        val finishBonus = if (finalMethod in listOf(FinishMethod.KO, FinishMethod.TKO, FinishMethod.SUBMISSION, FinishMethod.DOCTOR_STOP)) 18 else 0
        val excitement = (52 + (totalAction / max(1, roundsLog.size)) / 2 + finishBonus + if (bout.isTitleFight) 8 else 0).coerceIn(58, 99)

        return SimulatedBout(
            bout = bout, redFighter = red, blueFighter = blue, rounds = roundsLog,
            winnerId = finalWinnerId, winnerName = winnerName, method = finalMethod,
            finishRound = finishRound, finishClock = finishClock, scorecardStrings = scorecardStrings,
            excitementScore = excitement, isOvertime = isOvertime, overtimeNote = overtimeNote,
            judgeScorecards = judgeScorecards, cutSeverityRed = cutRed, cutSeverityBlue = cutBlue
        )
    }

    private fun formatClock(roundMinutes: Int, rng: Random): String {
        val minVal = rng.nextInt(0, roundMinutes)
        val secVal = rng.nextInt(8, 56)
        return "$minVal:${secVal.toString().padStart(2, '0')}"
    }
}
