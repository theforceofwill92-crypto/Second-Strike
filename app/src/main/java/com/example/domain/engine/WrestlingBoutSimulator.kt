package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Freestyle/Folkstyle Wrestling super-match simulator & cross-discipline MMA transition pipeline.
 * Rules: 2 periods × 3 minutes on an open mat. No strikes, no submissions.
 * Scoring: Takedowns (2 or 4 pts), Exposure/Near-Fall (2 or 4 pts), Reversals (1 pt), Push-Outs (1 pt).
 * Finishes: Technical Fall (10-point lead), Pinfall (Fall), or Points Decision.
 */
object WrestlingBoutSimulator {

    fun simulate(
        bout: Bout,
        red: Fighter,
        blue: Fighter,
        rng: Random
    ): SimulatedBout {
        val totalPeriods = 2
        val periodMinutes = 3
        val roundsLog = mutableListOf<RoundStats>()
        val redPeriodPtsList = mutableListOf<Int>()
        val bluePeriodPtsList = mutableListOf<Int>()

        var totalRedPts = 0
        var totalBluePts = 0
        var redStamina = 100
        var blueStamina = 100
        var redHealth = 100
        var blueHealth = 100

        var finishedMethod: FinishMethod? = null
        var winnerId: String? = null
        var finishPeriod = totalPeriods
        var finishClock = "$periodMinutes:00"
        var finishNote = ""

        for (p in 1..totalPeriods) {
            val rAttr = red.attributes
            val bAttr = blue.attributes
            val lines = mutableListOf<CommentaryLine>()

            val rFatigue = (redStamina / 100.0).coerceIn(0.68, 1.0)
            val bFatigue = (blueStamina / 100.0).coerceIn(0.68, 1.0)

            val rPower = (rAttr.wrestling * 0.48 + rAttr.clinch * 0.28 + rAttr.cardio * 0.16 + rAttr.speed * 0.08) * rFatigue
            val bPower = (bAttr.wrestling * 0.48 + bAttr.clinch * 0.28 + bAttr.cardio * 0.16 + bAttr.speed * 0.08) * bFatigue

            var pRedPts = 0
            var pBluePts = 0
            var redTd = 0
            var blueTd = 0
            var redCtrl = 0
            var blueCtrl = 0

            val exchanges = rng.nextInt(4, 7)
            for (ex in 1..exchanges) {
                if (finishedMethod != null) break
                val clockSec = (175 - (ex * 24) - rng.nextInt(0, 14)).coerceIn(8, 175)
                val clock = "${clockSec / 60}:${(clockSec % 60).toString().padStart(2, '0')}"

                val redWinProb = ((rPower - bPower) * 0.018 + 0.50).coerceIn(0.18, 0.82)
                val redScores = rng.nextDouble() < redWinProb
                val attacker = if (redScores) red else blue
                val defender = if (redScores) blue else red
                val attWre = if (redScores) rAttr.wrestling else bAttr.wrestling
                val defWre = if (redScores) bAttr.wrestling else rAttr.wrestling
                val edge = (attWre - defWre).coerceAtLeast(-15)

                val roll = rng.nextDouble()
                val ptsAwarded: Int
                val tag: String
                val desc: String

                when {
                    // Instant Pinfall off exposure/mat return
                    roll < (0.045 + edge.coerceAtLeast(0) * 0.004).coerceIn(0.02, 0.11) -> {
                        ptsAwarded = 4
                        tag = "FINISH"
                        desc = "FALL! ${attacker.name} flattens ${defender.name}'s shoulders to the mat with a crushing gut-wrench turn!"
                        if (redScores) {
                            pRedPts += ptsAwarded; totalRedPts += ptsAwarded; redTd++; redCtrl += 28
                            winnerId = red.id
                        } else {
                            pBluePts += ptsAwarded; totalBluePts += ptsAwarded; blueTd++; blueCtrl += 28
                            winnerId = blue.id
                        }
                        finishedMethod = FinishMethod.PINFALL
                        finishPeriod = p
                        finishClock = clock
                        finishNote = "Pinfall (Fall) in P$p at $clock (${totalRedPts}-${totalBluePts})"
                        lines += CommentaryLine(p, clock, desc, tag, redScores)
                        break
                    }
                    // 4-point high-amplitude blast double / exposure
                    roll < 0.22 -> {
                        ptsAwarded = 4
                        tag = "TAKEDOWN"
                        val move = listOf("explosive blast double", "huge mat return lift", "feet-to-back gut-wrench").random(rng)
                        desc = "${attacker.name} hits an $move on ${defender.name} for +4 PTS!"
                        if (redScores) { redTd++; redCtrl += 24 } else { blueTd++; blueCtrl += 24 }
                    }
                    // 2-point takedown (single-leg, ankle pick)
                    roll < 0.56 -> {
                        ptsAwarded = 2
                        tag = "TAKEDOWN"
                        val move = listOf("lightning single-leg shot", "low ankle pick", "sharp double-leg snapdown", "high-crotch mat return").random(rng)
                        desc = "${attacker.name} finishes a $move against ${defender.name} (+2 PTS)."
                        if (redScores) { redTd++; redCtrl += 20 } else { blueTd++; blueCtrl += 20 }
                    }
                    // 2-point exposure / near-fall (gut-wrench / lace)
                    roll < 0.78 -> {
                        ptsAwarded = 2
                        tag = "EXPOSURE"
                        val move = listOf("tight gut-wrench turn", "leg-lace exposure", "near-fall cradle").random(rng)
                        desc = "${attacker.name} locks up a $move on top for +2 exposure points!"
                        if (redScores) redCtrl += 18 else blueCtrl += 18
                    }
                    // 1-point reversal
                    roll < 0.90 -> {
                        ptsAwarded = 1
                        tag = "REVERSAL"
                        desc = "${attacker.name} scrambles out of trouble with a crisp mat reversal (+1 PT)."
                    }
                    // 1-point push-out
                    else -> {
                        ptsAwarded = 1
                        tag = "PUSHOUT"
                        desc = "${attacker.name} drives ${defender.name} out of the red protection zone (+1 PT step-out)."
                    }
                }

                if (redScores) { pRedPts += ptsAwarded; totalRedPts += ptsAwarded }
                else { pBluePts += ptsAwarded; totalBluePts += ptsAwarded }

                lines += CommentaryLine(p, clock, "$desc [${totalRedPts}-${totalBluePts}]", tag, redScores)

                // Check 10-point Technical Fall superiority rule
                if (abs(totalRedPts - totalBluePts) >= 10) {
                    finishedMethod = FinishMethod.TECH_FALL
                    winnerId = if (totalRedPts > totalBluePts) red.id else blue.id
                    finishPeriod = p
                    finishClock = clock
                    finishNote = "Technical Fall (${totalRedPts}-${totalBluePts}) • 10-pt superiority"
                    val techWinner = if (winnerId == red.id) red.name else blue.name
                    lines += CommentaryLine(
                        p, clock,
                        "TECHNICAL FALL! $techWinner reaches a 10-point lead ($totalRedPts-$totalBluePts) — match terminated!",
                        "FINISH", winnerId == red.id
                    )
                    break
                }
            }

            if (lines.isEmpty()) {
                lines += CommentaryLine(p, "1:30", "Heavy hand-fighting in the clinch between ${red.name} and ${blue.name}.", "CLINCH", true)
            }

            redPeriodPtsList += pRedPts
            bluePeriodPtsList += pBluePts

            // Grappling fatigue (no striking damage or cuts)
            val rDrain = ((100 - rAttr.cardio) * 0.16 + 13 + blueCtrl * 0.06).roundToInt()
            val bDrain = ((100 - bAttr.cardio) * 0.16 + 13 + redCtrl * 0.06).roundToInt()
            redStamina = (redStamina - rDrain).coerceIn(22, 100)
            blueStamina = (blueStamina - bDrain).coerceIn(22, 100)
            redHealth = (redHealth - (blueTd * 4 + pBluePts)).coerceIn(38, 100)
            blueHealth = (blueHealth - (redTd * 4 + pRedPts)).coerceIn(38, 100)

            val techProb = ((abs(totalRedPts - totalBluePts) * 8) + 12).coerceIn(8, 92)
            roundsLog += RoundStats(
                roundNumber = p,
                redSigStrikes = 0, blueSigStrikes = 0,
                redTakedowns = redTd, blueTakedowns = blueTd,
                redControlSeconds = redCtrl, blueControlSeconds = blueCtrl,
                redKnockdowns = 0, blueKnockdowns = 0,
                redSubAttempts = 0, blueSubAttempts = 0,
                judgeScoresRed = listOf(pRedPts, pRedPts, pRedPts),
                judgeScoresBlue = listOf(pBluePts, pBluePts, pBluePts),
                commentary = lines,
                redHealth = redHealth, blueHealth = blueHealth,
                redStamina = redStamina, blueStamina = blueStamina,
                redPoints = pRedPts, bluePoints = pBluePts,
                doctorCheck = false,
                finishProbabilities = FinishProbabilities(koTkoPct = 0, submissionPct = 0, doctorStopPct = 0)
            )
            // Guard unused warning if needed
            if (techProb < 0) break
            if (finishedMethod != null) break
        }

        val finalMethod: FinishMethod
        val finalWinnerId: String
        if (finishedMethod != null && winnerId != null) {
            finalMethod = finishedMethod
            finalWinnerId = winnerId
        } else {
            val lead = totalRedPts - totalBluePts
            when {
                lead > 0 -> {
                    finalWinnerId = red.id
                    finalMethod = if (lead >= 4) FinishMethod.UNANIMOUS_DEC else FinishMethod.SPLIT_DEC
                }
                lead < 0 -> {
                    finalWinnerId = blue.id
                    finalMethod = if (abs(lead) >= 4) FinishMethod.UNANIMOUS_DEC else FinishMethod.SPLIT_DEC
                }
                else -> {
                    // Criteria tiebreaker: higher single-period high or higher wrestling rating
                    finalWinnerId = if (red.attributes.wrestling >= blue.attributes.wrestling) red.id else blue.id
                    finalMethod = FinishMethod.MAJORITY_DEC
                    finishNote = "Criteria Tiebreaker (${totalRedPts}-${totalBluePts})"
                }
            }
        }

        val officialLabel = if (finishNote.isNotEmpty()) finishNote else "Official Mat Score: ${red.name.substringAfterLast(' ')} $totalRedPts - $totalBluePts ${blue.name.substringAfterLast(' ')}"
        val matCard = JudgeScorecard(
            judge = JudgeProfile("j_mat", "Mat Chair", "Tech Pts", 0.0, 1.0, 0.0),
            redRoundScores = redPeriodPtsList,
            blueRoundScores = bluePeriodPtsList,
            redTotal = totalRedPts,
            blueTotal = totalBluePts
        )
        val winnerName = if (finalWinnerId == red.id) red.name else blue.name
        val totalPts = totalRedPts + totalBluePts
        val finishBonus = if (finalMethod in setOf(FinishMethod.TECH_FALL, FinishMethod.PINFALL)) 16 else 0
        val excitement = (58 + totalPts * 2 + finishBonus + if (bout.isTitleFight) 6 else 0).coerceIn(60, 99)

        return SimulatedBout(
            bout = bout.copy(rounds = totalPeriods, roundMinutes = periodMinutes),
            redFighter = red,
            blueFighter = blue,
            rounds = roundsLog,
            winnerId = finalWinnerId,
            winnerName = winnerName,
            method = finalMethod,
            finishRound = finishPeriod,
            finishClock = finishClock,
            scorecardStrings = listOf(officialLabel),
            excitementScore = excitement,
            isOvertime = false,
            overtimeNote = officialLabel,
            judgeScorecards = listOf(matCard),
            cutSeverityRed = 0,
            cutSeverityBlue = 0
        )
    }

    /**
     * Cross-discipline pipeline: transitions an active Freestyle/Pro Wrestler into an MMA division
     * matching their gender and closest weight limit, preserving elite wrestling & clinch ratings.
     */
    fun transitionToMma(state: GameState, fighterId: String): Pair<GameState, String> {
        val fighter = state.roster.firstOrNull { it.id == fighterId }
            ?: return state to "Fighter not found."
        if (fighter.disciplineEnum != Discipline.WRESTLING) {
            return state to "${fighter.name} is not in the Wrestling division."
        }
        if (fighter.statusEnum == FighterStatus.RETIRED) {
            return state to "Retired legends cannot transition divisions."
        }

        val currentDiv = state.divisions.firstOrNull { it.id == fighter.divisionId }
        val currentWeight = currentDiv?.weightLimitLbs ?: 185
        val targetDiv = state.divisions
            .filter { it.discipline == Discipline.MMA.name && it.gender.equals(fighter.gender, ignoreCase = true) }
            .minByOrNull { abs(it.weightLimitLbs - currentWeight) }
            ?: state.divisions.firstOrNull { it.discipline == Discipline.MMA.name }
            ?: return state to "No MMA division available."

        val newWeightLabel = when (targetDiv.shortName.substringAfterLast(" ")) {
            "HW" -> "Heavyweight"
            "LHW" -> "Light Heavyweight"
            "MW" -> "Middleweight"
            "WW" -> "Welterweight"
            "LW" -> "Lightweight"
            "FW" -> "Featherweight"
            "BW" -> "Bantamweight"
            "FLW" -> "Flyweight"
            "SW" -> "Strawweight"
            else -> targetDiv.name.substringAfterLast(" ")
        }

        // Preserve elite wrestling & clinch ratings; lift basic MMA defense/sub floor cleanly
        val newAttrs = fighter.attributes.copy(
            striking = max(fighter.attributes.striking, 68),
            grappling = max(fighter.attributes.grappling, 70),
            wrestling = fighter.attributes.wrestling,
            clinch = fighter.attributes.clinch
        )
        val transitioned = fighter.copy(
            primaryDiscipline = Discipline.MMA.name,
            secondaryDiscipline = Discipline.WRESTLING.name,
            divisionId = targetDiv.id,
            weightClass = newWeightLabel,
            isChampion = false,
            ranking = 0,
            attributes = newAttrs,
            drawPower = (fighter.drawPower + 4).coerceAtMost(99),
            statusNote = "Crossed over from Freestyle Wrestling (WRE → MMA)"
        )

        val updatedRoster = state.roster.map { if (it.id == fighterId) transitioned else it }
        val updatedDivs = state.divisions.map { div ->
            when (div.id) {
                fighter.divisionId -> div.copy(
                    championId = if (div.championId == fighterId) null else div.championId,
                    contenderIds = div.contenderIds.filterNot { it == fighterId }
                )
                targetDiv.id -> div.copy(
                    contenderIds = (div.contenderIds + fighterId).distinct()
                )
                else -> div
            }
        }
        val updatedContracts = state.contracts.map { c ->
            if (c.fighterId == fighterId) c.copy(discipline = Discipline.MMA.name) else c
        }

        val headline = Headline(
            id = DynastyEngine.uid("hd"),
            week = state.promotion.week,
            category = "CROSSOVER",
            title = "BLOCKBUSTER: ${fighter.name} Transitions from Wrestling to MMA!",
            body = "Keeping ${fighter.attributes.wrestling} wrestling & ${fighter.attributes.clinch} clinch ratings, \"${fighter.nickname}\" enters ${targetDiv.name}.",
            discipline = Discipline.MMA.name
        )
        val post = SocialPost(
            id = DynastyEngine.uid("soc"),
            handle = "@ApexInsider",
            displayName = "Apex Combat Insider",
            verified = true,
            week = state.promotion.week,
            timestampLabel = "Just now",
            category = "CROSSOVER",
            body = "BREAKING: Wrestling standout ${fighter.name} (${fighter.attributes.wrestling} WRE / ${fighter.attributes.clinch} CLI) officially signs to compete in ${targetDiv.name}! Dangerous matchup for everyone in the cage.",
            likes = 18_400,
            reposts = 4_920
        )

        return state.copy(
            roster = updatedRoster,
            divisions = updatedDivs,
            contracts = updatedContracts,
            media = state.media.copy(
                headlines = (listOf(headline) + state.media.headlines).take(30),
                socialFeed = (listOf(post) + state.media.socialFeed).take(40)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "${fighter.name} transitioned to ${targetDiv.name}! (WRE ${fighter.attributes.wrestling} & CLI ${fighter.attributes.clinch} kept)"
    }
}
