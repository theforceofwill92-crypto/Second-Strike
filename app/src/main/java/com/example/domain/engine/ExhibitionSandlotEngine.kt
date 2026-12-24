package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Fully isolated Exhibition Sandlot Simulator.
 * Operates exclusively on ephemeral Fighter copies — NEVER mutates GameState.
 */
object ExhibitionSandlotEngine {

    fun applyModifiers(
        source: Fighter,
        primeStats: Boolean,
        equalizeWeight: Boolean,
        opponent: Fighter? = null
    ): Fighter {
        var attr = source.attributes
        var age = source.age
        var wear = source.wear
        var status = source.status

        if (primeStats) {
            val ageYearsPastPrime = (source.age - 28).coerceAtLeast(0)
            val chinRestore = (ageYearsPastPrime * 1.4 + source.wear * 0.14).roundToInt()
            val cardioRestore = (ageYearsPastPrime * 1.1 + source.wear * 0.10).roundToInt()
            val speedRestore = (ageYearsPastPrime * 1.2 + source.wear * 0.08).roundToInt()
            val peakCap = max(source.effectivePotential, source.overall + 4).coerceIn(82, 98)
            attr = attr.copy(
                chin = (attr.chin + chinRestore).coerceAtMost(peakCap),
                cardio = (attr.cardio + cardioRestore).coerceAtMost(peakCap),
                speed = (attr.speed + speedRestore).coerceAtMost(peakCap),
                power = (attr.power + (ageYearsPastPrime / 2)).coerceAtMost(peakCap)
            )
            age = source.age.coerceAtMost(28)
            wear = 0
            status = FighterStatus.ACTIVE.name
        }

        if (equalizeWeight && opponent != null) {
            val avgPow = ((attr.power + opponent.attributes.power) / 2.0).roundToInt()
            val avgChin = ((attr.chin + opponent.attributes.chin) / 2.0).roundToInt()
            attr = attr.copy(
                power = ((attr.power * 0.65) + (avgPow * 0.35)).roundToInt().coerceIn(55, 98),
                chin = ((attr.chin * 0.70) + (avgChin * 0.30)).roundToInt().coerceIn(55, 98)
            )
        }

        return source.copy(
            age = age,
            wear = wear,
            status = status,
            recoveryWeeks = 0,
            medicalSuspensionDays = 0,
            drugSuspensionMonths = 0,
            attributes = attr
        )
    }

    fun buildExhibitionSession(
        redSource: Fighter,
        blueSource: Fighter,
        rules: CustomRulesetConfig,
        primeStats: Boolean,
        equalizeWeight: Boolean,
        seed: Long = System.currentTimeMillis()
    ): LiveFightNightSession {
        val red = applyModifiers(redSource, primeStats, equalizeWeight, blueSource)
        val blue = applyModifiers(blueSource, primeStats, equalizeWeight, redSource)
        val sim = simulateBout(red, blue, rules, Random(seed))
        val event = FightEvent(
            id = "exhibition_sandlot",
            title = "EXHIBITION: ${red.name} vs ${blue.name}",
            subtitle = rules.activeSummary,
            discipline = if (rules.allowTakedowns && (rules.allowPunches || rules.allowKicks)) Discipline.MMA.name
            else if (rules.allowSubmissions) Discipline.GRAPPLING.name
            else if (rules.allowKicks) Discipline.KICKBOXING.name
            else Discipline.BOXING.name,
            week = 0,
            venue = rules.arena.label,
            city = "Sandlot Studio",
            arenaCapacity = 0,
            broadcastTier = BroadcastTier.GLOBAL_PPV.name,
            hype = 100,
            marketingSpend = 0L,
            completed = false,
            bouts = listOf(sim.bout)
        )
        return LiveFightNightSession(
            event = event,
            simulatedBouts = listOf(sim),
            currentBoutIndex = 0,
            currentRoundIndex = -1,
            autoPlaying = false,
            finishedEvent = false,
            summary = null,
            isExhibition = true
        )
    }

    fun runMonteCarloBatch(
        redSource: Fighter,
        blueSource: Fighter,
        rules: CustomRulesetConfig,
        primeStats: Boolean,
        equalizeWeight: Boolean,
        runs: Int = 100,
        seed: Long = System.currentTimeMillis()
    ): MonteCarloBatchResult {
        val rng = Random(seed)
        val red = applyModifiers(redSource, primeStats, equalizeWeight, blueSource)
        val blue = applyModifiers(blueSource, primeStats, equalizeWeight, redSource)

        var redWins = 0
        var blueWins = 0
        var draws = 0
        var koTkoCount = 0
        var subCount = 0
        var decCount = 0
        var totalSeconds = 0L
        var totalExcitement = 0
        var fastestSec = Int.MAX_VALUE
        var fastestLabel = "—"

        repeat(runs) {
            val sim = simulateBout(red, blue, rules, rng)
            when (sim.winnerId) {
                red.id -> redWins++
                blue.id -> blueWins++
                else -> draws++
            }
            when (sim.method) {
                FinishMethod.KO, FinishMethod.TKO, FinishMethod.DOCTOR_STOP -> koTkoCount++
                FinishMethod.SUBMISSION -> subCount++
                FinishMethod.UNANIMOUS_DEC, FinishMethod.SPLIT_DEC, FinishMethod.MAJORITY_DEC -> decCount++
                FinishMethod.DRAW -> Unit
                else -> koTkoCount++
            }
            val mins = sim.finishClock.substringBefore(":").toIntOrNull() ?: rules.roundMinutes
            val secs = sim.finishClock.substringAfter(":").toIntOrNull() ?: 0
            val dur = (((sim.finishRound - 1) * rules.roundMinutes * 60) + (mins * 60) + secs).coerceAtLeast(10)
            totalSeconds += dur
            totalExcitement += sim.excitementScore
            if (sim.method != FinishMethod.UNANIMOUS_DEC && sim.method != FinishMethod.SPLIT_DEC &&
                sim.method != FinishMethod.MAJORITY_DEC && sim.method != FinishMethod.DRAW && dur < fastestSec
            ) {
                fastestSec = dur
                fastestLabel = "${sim.winnerName} (${sim.method.label} R${sim.finishRound} ${sim.finishClock})"
            }
        }

        return MonteCarloBatchResult(
            runs = runs,
            redName = red.name,
            blueName = blue.name,
            redWins = redWins,
            blueWins = blueWins,
            draws = draws,
            koTkoCount = koTkoCount,
            subCount = subCount,
            decCount = decCount,
            drawCount = draws,
            avgDurationMinutes = (totalSeconds.toDouble() / runs.coerceAtLeast(1)) / 60.0,
            avgExcitement = (totalExcitement / runs.coerceAtLeast(1)).coerceIn(50, 99),
            fastestFinishLabel = fastestLabel
        )
    }

    fun simulateBout(
        red: Fighter,
        blue: Fighter,
        rules: CustomRulesetConfig,
        rng: Random
    ): SimulatedBout {
        val maxRounds = if (rules.noTimeLimit) 20 else rules.rounds.coerceIn(1, 15)
        val roundMin = rules.roundMinutes.coerceIn(2, 10)
        val disc = when {
            rules.allowTakedowns && (rules.allowPunches || rules.allowKicks) -> Discipline.MMA
            rules.allowSubmissions && !rules.allowPunches -> Discipline.GRAPPLING
            rules.allowKicks -> Discipline.KICKBOXING
            else -> Discipline.BOXING
        }
        val bout = Bout(
            id = "exh_bout_${rng.nextInt(100_000)}",
            divisionId = "sandlot_exh",
            discipline = disc.name,
            redFighterId = red.id,
            blueFighterId = blue.id,
            slot = BoutSlot.MAIN_EVENT.name,
            isTitleFight = false,
            rounds = if (rules.noTimeLimit) 1 else rules.rounds,
            roundMinutes = roundMin,
            gender = red.gender
        )

        var redHp = 100.0
        var blueHp = 100.0
        var redStam = 100.0
        var blueStam = 100.0
        var redCut = 0
        var blueCut = 0
        var redTotalDmg = 0.0
        var blueTotalDmg = 0.0
        var redTotalPts = 0
        var blueTotalPts = 0
        var winnerId: String? = null
        var winnerName = "DRAW"
        var method = FinishMethod.DRAW
        var finishRound = maxRounds
        var finishClock = "${roundMin}:00"
        var excitement = 72
        val roundList = mutableListOf<RoundStats>()
        val judgeRedTotals = MutableList(3) { 0 }
        val judgeBlueTotals = MutableList(3) { 0 }

        for (r in 1..maxRounds) {
            val isStrikingOnlyRound = rules.alternatingRules && r % 2 == 1
            val canStrike = rules.allowPunches || rules.allowKicks || rules.allowElbows || rules.allowKnees
            val canGrapple = !isStrikingOnlyRound && (rules.allowTakedowns || rules.allowSubmissions)
            val canSub = !isStrikingOnlyRound && rules.allowSubmissions
            val canGnp = !isStrikingOnlyRound && rules.allowGroundStrikes

            val rAtk = offensiveScore(red, canStrike, canGrapple, canSub, rules) * (0.76 + redStam / 420.0)
            val bAtk = offensiveScore(blue, canStrike, canGrapple, canSub, rules) * (0.76 + blueStam / 420.0)
            val rDef = (red.attributes.chin * 0.45 + red.attributes.fightIq * 0.3 + red.attributes.heart * 0.25)
            val bDef = (blue.attributes.chin * 0.45 + blue.attributes.fightIq * 0.3 + blue.attributes.heart * 0.25)

            val scale = roundMin / 5.0
            val rStr = if (canStrike) ((rAtk * 0.28 + rng.nextInt(3, 18)) * scale).roundToInt().coerceAtLeast(1) else 0
            val bStr = if (canStrike) ((bAtk * 0.28 + rng.nextInt(3, 18)) * scale).roundToInt().coerceAtLeast(1) else 0
            val rTd = if (canGrapple && rng.nextDouble() < 0.62) rng.nextInt(0, 3) else 0
            val bTd = if (canGrapple && rng.nextDouble() < 0.62) rng.nextInt(0, 3) else 0
            val rCtrl = if (canGrapple) (rTd * 45 + rng.nextInt(0, 55)).coerceAtMost(roundMin * 55) else 0
            val bCtrl = if (canGrapple) (bTd * 45 + rng.nextInt(0, 55)).coerceAtMost(roundMin * 55) else 0
            val rSubAtt = if (canSub && rng.nextDouble() < 0.58) rng.nextInt(0, 3) else 0
            val bSubAtt = if (canSub && rng.nextDouble() < 0.58) rng.nextInt(0, 3) else 0

            val dmgMult = rules.gloveSize.damageMult * (if (rules.allowElbows || rules.allowSoccerKicks) 1.12 else 1.0)
            val rDmg = if (canStrike) (rStr * 0.48 * dmgMult * (red.attributes.power / bDef.coerceAtLeast(50.0))) else 0.0
            val bDmg = if (canStrike) (bStr * 0.48 * dmgMult * (blue.attributes.power / rDef.coerceAtLeast(50.0))) else 0.0

            val gnpBonusR = if (canGnp && rTd > 0) rTd * 4.5 * dmgMult else 0.0
            val gnpBonusB = if (canGnp && bTd > 0) bTd * 4.5 * dmgMult else 0.0

            blueHp = (blueHp - (rDmg + gnpBonusR)).coerceAtLeast(0.0)
            redHp = (redHp - (bDmg + gnpBonusB)).coerceAtLeast(0.0)
            redTotalDmg += (rDmg + gnpBonusR)
            blueTotalDmg += (bDmg + gnpBonusB)

            val rKd = if (canStrike && rDmg + gnpBonusR >= 14.0 && rng.nextDouble() < 0.42 * dmgMult) 1 else 0
            val bKd = if (canStrike && bDmg + gnpBonusB >= 14.0 && rng.nextDouble() < 0.42 * dmgMult) 1 else 0
            if (rKd > 0) blueHp = (blueHp - 16.0).coerceAtLeast(0.0)
            if (bKd > 0) redHp = (redHp - 16.0).coerceAtLeast(0.0)

            // Cuts amplified by bare-knuckle gloves & elbows
            val cutBias = rules.gloveSize.cutMult * (if (rules.allowElbows) 1.3 else 1.0)
            if (canStrike && rng.nextDouble() < 0.14 * cutBias) blueCut = (blueCut + rng.nextInt(10, 26)).coerceAtMost(100)
            if (canStrike && rng.nextDouble() < 0.14 * cutBias) redCut = (redCut + rng.nextInt(10, 26)).coerceAtMost(100)

            redStam = (redStam - (8.0 * scale + (100 - red.attributes.cardio) * 0.16)).coerceAtLeast(22.0)
            blueStam = (blueStam - (8.0 * scale + (100 - blue.attributes.cardio) * 0.16)).coerceAtLeast(22.0)

            val lines = buildRoundCommentary(r, red, blue, rules, isStrikingOnlyRound, rStr, bStr, rTd, bTd, rKd, bKd, rSubAtt, bSubAtt, rng)
            var rPts = rStr + rTd * 4 + rKd * 6 + rSubAtt * 3
            var bPts = bStr + bTd * 4 + bKd * 6 + bSubAtt * 3
            redTotalPts += rPts
            blueTotalPts += bPts

            // Check stoppage / finish conditions
            val finishChanceKoB = if (canStrike && rules.scoringMode != SandlotScoring.POINTS_ONLY) {
                (((100.0 - blueHp) / 115.0) * 0.45 * dmgMult + rKd * 0.25).coerceIn(0.0, 0.85)
            } else 0.0
            val finishChanceKoR = if (canStrike && rules.scoringMode != SandlotScoring.POINTS_ONLY) {
                (((100.0 - redHp) / 115.0) * 0.45 * dmgMult + bKd * 0.25).coerceIn(0.0, 0.85)
            } else 0.0
            val subChanceR = if (canSub && rules.scoringMode != SandlotScoring.POINTS_ONLY) {
                (rSubAtt * 0.16 * (red.attributes.grappling / blue.attributes.grappling.coerceAtLeast(50).toDouble())).coerceIn(0.0, 0.65)
            } else 0.0
            val subChanceB = if (canSub && rules.scoringMode != SandlotScoring.POINTS_ONLY) {
                (bSubAtt * 0.16 * (blue.attributes.grappling / red.attributes.grappling.coerceAtLeast(50).toDouble())).coerceIn(0.0, 0.65)
            } else 0.0

            var roundEndedByFinish = false
            val roll = rng.nextDouble()
            when {
                roll < finishChanceKoB || blueHp <= 4.0 -> {
                    winnerId = red.id; winnerName = red.name
                    method = if (rKd > 0 || rules.gloveSize == GloveSize.BARE_KNUCKLE) FinishMethod.KO else FinishMethod.TKO
                    roundEndedByFinish = true
                }
                roll < finishChanceKoB + finishChanceKoR || redHp <= 4.0 -> {
                    winnerId = blue.id; winnerName = blue.name
                    method = if (bKd > 0 || rules.gloveSize == GloveSize.BARE_KNUCKLE) FinishMethod.KO else FinishMethod.TKO
                    roundEndedByFinish = true
                }
                canStrike && blueCut >= 88 && rules.scoringMode != SandlotScoring.POINTS_ONLY -> {
                    winnerId = red.id; winnerName = red.name; method = FinishMethod.DOCTOR_STOP; roundEndedByFinish = true
                }
                canStrike && redCut >= 88 && rules.scoringMode != SandlotScoring.POINTS_ONLY -> {
                    winnerId = blue.id; winnerName = blue.name; method = FinishMethod.DOCTOR_STOP; roundEndedByFinish = true
                }
                rng.nextDouble() < subChanceR -> {
                    winnerId = red.id; winnerName = red.name; method = FinishMethod.SUBMISSION; roundEndedByFinish = true
                }
                rng.nextDouble() < subChanceB -> {
                    winnerId = blue.id; winnerName = blue.name; method = FinishMethod.SUBMISSION; roundEndedByFinish = true
                }
            }

            val finalLines = if (roundEndedByFinish) {
                val clk = "${rng.nextInt(0, roundMin)}:${rng.nextInt(10, 59)}"
                finishRound = r; finishClock = clk
                lines + CommentaryLine(r, clk, "IT'S ALL OVER! $winnerName stops the bout via ${method.label} in the ${rules.arena.label}!", "FINISH", winnerId == red.id)
            } else lines

            val jScoresRed = MutableList(3) { if (rPts >= bPts) 10 else if (bPts - rPts >= 14) 8 else 9 }
            val jScoresBlue = MutableList(3) { if (bPts > rPts) 10 else if (rPts - bPts >= 14) 8 else 9 }
            for (j in 0..2) { judgeRedTotals[j] += jScoresRed[j]; judgeBlueTotals[j] += jScoresBlue[j] }

            excitement = (excitement + rKd * 7 + bKd * 7 + rSubAtt * 3 + bSubAtt * 3 + if (roundEndedByFinish) 10 else 1).coerceIn(58, 99)
            roundList += RoundStats(
                roundNumber = r, redSigStrikes = rStr, blueSigStrikes = bStr,
                redTakedowns = rTd, blueTakedowns = bTd, redControlSeconds = rCtrl, blueControlSeconds = bCtrl,
                redKnockdowns = rKd, blueKnockdowns = bKd, redSubAttempts = rSubAtt, blueSubAttempts = bSubAtt,
                judgeScoresRed = jScoresRed, judgeScoresBlue = jScoresBlue, commentary = finalLines,
                redHealth = redHp.roundToInt(), blueHealth = blueHp.roundToInt(),
                redStamina = redStam.roundToInt(), blueStamina = blueStam.roundToInt(),
                redPoints = redTotalPts, bluePoints = blueTotalPts,
                doctorCheck = redCut >= 65 || blueCut >= 65,
                finishProbabilities = FinishProbabilities((finishChanceKoB + finishChanceKoR).times(65).roundToInt().coerceIn(5, 95), (subChanceR + subChanceB).times(65).roundToInt().coerceIn(0, 90), if (redCut > 50 || blueCut > 50) 25 else 5)
            )
            if (roundEndedByFinish) break
        }

        // Distance resolution honoring custom Scoring Mode
        val scoreStrings = if (winnerId == null) {
            when (rules.scoringMode) {
                SandlotScoring.FINISH_ONLY -> {
                    winnerName = "TIME LIMIT DRAW"; method = FinishMethod.DRAW
                    listOf("FINISH ONLY — Distance Reached (Draw)")
                }
                SandlotScoring.PRIDE_WHOLE_FIGHT -> {
                    val rScore = redTotalDmg + redTotalPts * 0.25
                    val bScore = blueTotalDmg + blueTotalPts * 0.25
                    if (abs(rScore - bScore) < 1.5) {
                        winnerName = "DRAW"; method = FinishMethod.DRAW
                    } else if (rScore > bScore) {
                        winnerId = red.id; winnerName = red.name; method = FinishMethod.UNANIMOUS_DEC
                    } else {
                        winnerId = blue.id; winnerName = blue.name; method = FinishMethod.UNANIMOUS_DEC
                    }
                    listOf("PRIDE WHOLE-FIGHT: ${red.name} ${rScore.roundToInt()} vs ${blue.name} ${bScore.roundToInt()}")
                }
                SandlotScoring.POINTS_ONLY -> {
                    if (redTotalPts == blueTotalPts) {
                        winnerName = "DRAW"; method = FinishMethod.DRAW
                    } else if (redTotalPts > blueTotalPts) {
                        winnerId = red.id; winnerName = red.name; method = FinishMethod.UNANIMOUS_DEC
                    } else {
                        winnerId = blue.id; winnerName = blue.name; method = FinishMethod.UNANIMOUS_DEC
                    }
                    listOf("POINTS TOTAL: ${redTotalPts} - ${blueTotalPts}")
                }
                SandlotScoring.TEN_POINT_MUST -> {
                    val rWinCards = (0..2).count { judgeRedTotals[it] > judgeBlueTotals[it] }
                    val bWinCards = (0..2).count { judgeBlueTotals[it] > judgeRedTotals[it] }
                    when {
                        rWinCards > bWinCards -> {
                            winnerId = red.id; winnerName = red.name
                            method = if (rWinCards == 3) FinishMethod.UNANIMOUS_DEC else FinishMethod.SPLIT_DEC
                        }
                        bWinCards > rWinCards -> {
                            winnerId = blue.id; winnerName = blue.name
                            method = if (bWinCards == 3) FinishMethod.UNANIMOUS_DEC else FinishMethod.SPLIT_DEC
                        }
                        else -> { winnerName = "DRAW"; method = FinishMethod.DRAW }
                    }
                    (0..2).map { "${judgeRedTotals[it]}-${judgeBlueTotals[it]}" }
                }
            }
        } else {
            listOf("Stopped in Round $finishRound ($finishClock) • ${rules.gloveSize.shortLabel}")
        }

        return SimulatedBout(
            bout = bout, redFighter = red, blueFighter = blue, rounds = roundList,
            winnerId = winnerId, winnerName = winnerName, method = method,
            finishRound = finishRound, finishClock = finishClock,
            scorecardStrings = scoreStrings, excitementScore = excitement,
            cutSeverityRed = redCut, cutSeverityBlue = blueCut
        )
    }

    private fun offensiveScore(f: Fighter, canStrike: Boolean, canGrapple: Boolean, canSub: Boolean, rules: CustomRulesetConfig): Double {
        val str = if (canStrike) f.attributes.striking * 0.65 + f.attributes.speed * 0.20 + f.attributes.power * 0.15 else 20.0
        val grp = if (canGrapple) f.attributes.wrestling * 0.45 + f.attributes.grappling * 0.40 + f.attributes.clinch * 0.15 else 20.0
        val subBoost = if (canSub) f.attributes.grappling * 0.12 else 0.0
        val kickBoost = if (rules.allowKicks || rules.allowSoccerKicks) 4.0 else 0.0
        return when {
            canStrike && canGrapple -> (str * 0.55 + grp * 0.45 + subBoost + kickBoost)
            canStrike -> str + kickBoost
            else -> grp + subBoost
        }
    }

    private fun buildRoundCommentary(
        r: Int, red: Fighter, blue: Fighter, rules: CustomRulesetConfig, isAltStriking: Boolean,
        rStr: Int, bStr: Int, rTd: Int, bTd: Int, rKd: Int, bKd: Int, rSub: Int, bSub: Int, rng: Random
    ): List<CommentaryLine> {
        val list = mutableListOf<CommentaryLine>()
        val modeTag = if (isAltStriking) "STRIKING-ONLY RD" else rules.arena.label.uppercase()
        list += CommentaryLine(r, "0:05", "Round $r opens ($modeTag • ${rules.gloveSize.shortLabel})!", "CORNER")
        if (rules.allowPunches) list += CommentaryLine(r, "1:${rng.nextInt(10, 50)}", "${red.name} and ${blue.name} trade crisp punches ($rStr–$bStr landed).", "STRIKE", rStr >= bStr)
        if (rules.allowKicks) list += CommentaryLine(r, "1:55", "${if (rng.nextBoolean()) red.name else blue.name} snaps a wicked calf kick in the ${rules.arena.label}!", "STRIKE")
        if (rules.allowElbows) list += CommentaryLine(r, "2:18", "Razor-sharp elbow slices inside the pocket — crowd erupts!", "CLINCH")
        if (rules.allowSoccerKicks && !isAltStriking && rng.nextDouble() < 0.35) {
            list += CommentaryLine(r, "2:44", "Pride-style soccer kick grazes the downed opponent!", "STRIKE")
        }
        if (rKd > 0) list += CommentaryLine(r, "3:02", "KNOCKDOWN! ${red.name} floors ${blue.name} with ${rules.gloveSize.shortLabel} power!", "KNOCKDOWN", true)
        if (bKd > 0) list += CommentaryLine(r, "3:28", "KNOCKDOWN! ${blue.name} drops ${red.name}!", "KNOCKDOWN", false)
        if (!isAltStriking && (rTd > 0 || bTd > 0)) list += CommentaryLine(r, "3:55", "${if (rTd >= bTd) red.name else blue.name} scores a thunderous takedown!", "GRAPPLE", rTd >= bTd)
        if (!isAltStriking && rules.allowStandUps && rng.nextDouble() < 0.3) list += CommentaryLine(r, "4:12", "Referee calls a quick stand-up to keep the action scorching!", "CORNER")
        if (!isAltStriking && (rSub > 0 || bSub > 0)) list += CommentaryLine(r, "4:35", "Deep submission scare — ${if (rSub >= bSub) red.name else blue.name} hunts the tap!", "SUB", rSub >= bSub)
        return list
    }
}
