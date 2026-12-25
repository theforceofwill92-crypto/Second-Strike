package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Bout simulators for Bare-Knuckle Boxing, Grand Sumo, and Combat Sambo,
 * plus the Broken Hand suspension check and Combat Sambo -> MMA crossover pipeline.
 */
object NewDisciplinesBoutSimulators {

    // ---- 1. BARE-KNUCKLE BOXING (5x2m, 7x2m title, 0oz, 2.4x cut probability, dirty-boxing clinch) ----
    fun simulateBareKnuckle(bout: Bout, red: Fighter, blue: Fighter, commission: CommissionState, rng: Random): SimulatedBout {
        val totalRounds = if (bout.isTitleFight) 7 else 5
        val roundMin = 2
        val refFactor = when (commission.refStrictness) { 1 -> 0.85; 3 -> 1.18; else -> 1.0 }

        val roundsLog = mutableListOf<RoundStats>()
        val judgeRedRounds = List(3) { mutableListOf<Int>() }
        val judgeBlueRounds = List(3) { mutableListOf<Int>() }
        val judgeRedTotals = MutableList(3) { 0 }
        val judgeBlueTotals = MutableList(3) { 0 }

        var finishedMethod: FinishMethod? = null
        var winnerId: String? = null
        var finishRound = totalRounds
        var finishClock = "$roundMin:00"
        var redHealth = 100
        var blueHealth = 100
        var redStamina = 100
        var blueStamina = 100
        var cutRed = 0
        var cutBlue = 0
        var redCumulativeKd = 0
        var blueCumulativeKd = 0

        for (r in 1..totalRounds) {
            val rAttr = red.attributes
            val bAttr = blue.attributes
            val lines = mutableListOf<CommentaryLine>()
            val fatR = (redStamina / 100.0).coerceIn(0.64, 1.0)
            val fatB = (blueStamina / 100.0).coerceIn(0.64, 1.0)

            val redStrikes = ((rAttr.striking * 0.24 + rAttr.clinch * 0.10 + rAttr.speed * 0.10) * fatR + rng.nextInt(8, 20)).toInt()
            val blueStrikes = ((bAttr.striking * 0.24 + bAttr.clinch * 0.10 + bAttr.speed * 0.10) * fatB + rng.nextInt(8, 20)).toInt()
            var redKd = 0
            var blueKd = 0
            var doctorCheck = false

            if (rng.nextDouble() < 0.65) {
                val rLeads = (rAttr.clinch + rAttr.power * 0.4) >= (bAttr.clinch + bAttr.power * 0.4)
                val att = if (rLeads) red.name else blue.name
                val def = if (rLeads) blue.name else red.name
                val move = listOf(
                    "dirty-boxing clinch uppercut", "collar-tie right hook", "short bare-knuckle uppercut in the pocket", "brutal inside left hook"
                ).random(rng)
                lines += CommentaryLine(r, formatClock(roundMin, rng), "$att holds the collar tie and rips a $move onto $def's jaw!", "CLINCH", rLeads)
            }

            // 2.4x facial cut probability driven by 0oz bare knuckles
            val rawCutBlue = (redStrikes / 4.2 + if (rng.nextDouble() < 0.42) rng.nextInt(8, 18) else 0) * 2.4
            val rawCutRed = (blueStrikes / 4.2 + if (rng.nextDouble() < 0.42) rng.nextInt(8, 18) else 0) * 2.4
            val roundCutBlue = rawCutBlue.roundToInt().coerceAtMost(58)
            val roundCutRed = rawCutRed.roundToInt().coerceAtMost(58)
            cutBlue = (cutBlue + roundCutBlue).coerceAtMost(100)
            cutRed = (cutRed + roundCutRed).coerceAtMost(100)
            if (roundCutBlue >= 20 || roundCutRed >= 20) {
                val cutVictim = if (roundCutBlue >= roundCutRed) blue.name else red.name
                lines += CommentaryLine(r, formatClock(roundMin, rng), "Knuckle cut! $cutVictim is leaking crimson from a jagged orbital split (0oz impact).", "DOCTOR", roundCutBlue >= roundCutRed)
            }

            val rKdP = (((rAttr.power * 0.72 + rAttr.striking * 0.28) - (bAttr.chin * 0.58 + bAttr.heart * 0.22)) / 100.0) * 0.26 + 0.06
            val bKdP = (((bAttr.power * 0.72 + bAttr.striking * 0.28) - (rAttr.chin * 0.58 + rAttr.heart * 0.22)) / 100.0) * 0.26 + 0.06
            if (rng.nextDouble() < rKdP.coerceIn(0.04, 0.26)) {
                redKd = 1; redCumulativeKd++
                lines += CommentaryLine(r, formatClock(roundMin, rng), "CRASH! Bare-knuckle bomb drops ${blue.name} in the circular ring!", "KNOCKDOWN", true)
            } else if (rng.nextDouble() < bKdP.coerceIn(0.04, 0.26)) {
                blueKd = 1; blueCumulativeKd++
                lines += CommentaryLine(r, formatClock(roundMin, rng), "DOWN! ${blue.name} floors ${red.name} with naked leather-free knuckles!", "KNOCKDOWN", false)
            }

            lines += CommentaryLine(r, "0:25", "Circular ring volume (0oz punches & clinch only): ${red.name} $redStrikes vs ${blue.name} $blueStrikes.", "STRIKE", redStrikes >= blueStrikes)

            blueHealth = (blueHealth - (redStrikes * 0.85 + redKd * 24).roundToInt()).coerceIn(6, 100)
            redHealth = (redHealth - (blueStrikes * 0.85 + blueKd * 24).roundToInt()).coerceIn(6, 100)
            redStamina = (redStamina - ((100 - rAttr.cardio) * 0.14 + 10).roundToInt()).coerceIn(20, 100)
            blueStamina = (blueStamina - ((100 - bAttr.cardio) * 0.14 + 10).roundToInt()).coerceIn(20, 100)

            val probs = FightJudgesAndOdds.computeFinishProbabilities(
                Discipline.BARE_KNUCKLE, red, blue, redHealth, blueHealth, redStamina, blueStamina, cutRed, cutBlue, refFactor
            )

            // Elevated 2.4x Doctor Stoppage check
            if (cutRed >= 40 || cutBlue >= 40) {
                doctorCheck = true
                val cutName = if (cutBlue >= cutRed) blue.name else red.name
                lines += CommentaryLine(r, formatClock(roundMin, rng), "Ringside physician examines the deep bare-knuckle laceration on $cutName.", "DOCTOR", cutBlue >= cutRed)
                if ((cutBlue >= 58 || cutRed >= 58) && rng.nextDouble() < (probs.doctorStopPct / 100.0).coerceAtLeast(0.28)) {
                    finishedMethod = FinishMethod.DOCTOR_STOP
                    winnerId = if (cutBlue >= cutRed) red.id else blue.id
                    finishRound = r; finishClock = formatClock(roundMin, rng)
                    lines += CommentaryLine(r, finishClock, "DOCTOR STOPPAGE! Blood pours into $cutName's eye — ref waves off the bare-knuckle war!", "FINISH", winnerId == red.id)
                }
            }
            if (finishedMethod == null) {
                if (redKd > 0 && (redCumulativeKd >= 2 || blueHealth <= 28 || rng.nextDouble() < 0.36 * refFactor)) {
                    finishedMethod = if (rng.nextDouble() < 0.6) FinishMethod.KO else FinishMethod.TKO
                    winnerId = red.id; finishRound = r; finishClock = formatClock(roundMin, rng)
                    lines += CommentaryLine(r, finishClock, "WAVED OFF! ${red.name} scores a vicious bare-knuckle ${finishedMethod.label}!", "FINISH", true)
                } else if (blueKd > 0 && (blueCumulativeKd >= 2 || redHealth <= 28 || rng.nextDouble() < 0.36 * refFactor)) {
                    finishedMethod = if (rng.nextDouble() < 0.6) FinishMethod.KO else FinishMethod.TKO
                    winnerId = blue.id; finishRound = r; finishClock = formatClock(roundMin, rng)
                    lines += CommentaryLine(r, finishClock, "IT'S OVER! ${blue.name} puts ${red.name} away by ${finishedMethod.label}!", "FINISH", false)
                }
            }

            val metrics = RoundScoringMetrics(redStrikes, blueStrikes, 0, 0, 0, 0, redKd, blueKd, 0, 0, roundCutRed, roundCutBlue)
            val jRed = mutableListOf<Int>(); val jBlue = mutableListOf<Int>()
            FightJudgesAndOdds.panel.forEachIndexed { idx, judge ->
                val (rp, bp) = FightJudgesAndOdds.scoreRoundForJudge(judge, Discipline.BARE_KNUCKLE, metrics, rng)
                jRed += rp; jBlue += bp
                judgeRedRounds[idx] += rp; judgeBlueRounds[idx] += bp
                judgeRedTotals[idx] += rp; judgeBlueTotals[idx] += bp
            }
            roundsLog += RoundStats(r, redStrikes, blueStrikes, 0, 0, 0, 0, redKd, blueKd, 0, 0, jRed, jBlue, lines, redHealth, blueHealth, redStamina, blueStamina, 0, 0, doctorCheck, probs)
            if (finishedMethod != null) break
        }

        val cards = FightJudgesAndOdds.panel.mapIndexed { idx, judge -> JudgeScorecard(judge, judgeRedRounds[idx], judgeBlueRounds[idx], judgeRedTotals[idx], judgeBlueTotals[idx]) }
        val finalWinnerId: String?
        val finalMethod: FinishMethod
        val scoreStrings: List<String>
        if (finishedMethod != null) {
            finalWinnerId = winnerId; finalMethod = finishedMethod
            scoreStrings = cards.map { "${it.judge.name.substringAfterLast(' ')}: ${it.summary}" }
        } else {
            val res = FightJudgesAndOdds.resolveDecision(red, blue, cards)
            finalWinnerId = res.first; finalMethod = res.second; scoreStrings = res.third
        }
        val winnerName = when (finalWinnerId) { red.id -> red.name; blue.id -> blue.name; else -> "Draw" }
        val excitement = (70 + (redCumulativeKd + blueCumulativeKd) * 8 + if (finalMethod == FinishMethod.DOCTOR_STOP) 10 else if (finishedMethod != null) 14 else 0).coerceIn(66, 99)
        return SimulatedBout(bout.copy(rounds = totalRounds, roundMinutes = roundMin), red, blue, roundsLog, finalWinnerId, winnerName, finalMethod, finishRound, finishClock, scoreStrings, excitement, false, "", cards, cutRed, cutBlue)
    }

    // ---- 2. GRAND SUMO (Openweight, No Round Clock, Raised Clay Dohyo, Rapid Burst Ticks) ----
    fun simulateSumo(bout: Bout, red: Fighter, blue: Fighter, rng: Random): SimulatedBout {
        val redWeight = if (red.bodyWeightLbs > 0) red.bodyWeightLbs else 340
        val blueWeight = if (blue.bodyWeightLbs > 0) blue.bodyWeightLbs else 340
        val rScore = red.attributes.clinch * 0.34 + red.attributes.wrestling * 0.28 + red.attributes.heart * 0.14 + (redWeight * 0.12)
        val bScore = blue.attributes.clinch * 0.34 + blue.attributes.wrestling * 0.28 + blue.attributes.heart * 0.14 + (blueWeight * 0.12)

        var redBalance = 100
        var blueBalance = 100
        var redPush = 0
        var bluePush = 0
        var redCtrl = 0
        var blueCtrl = 0
        val lines = mutableListOf<CommentaryLine>()
        var elapsed = 1
        var method = FinishMethod.RING_OUT
        var winnerId = red.id
        var kimarite = "yorikiri"

        lines += CommentaryLine(1, "0:00", "HAKKEYOI! Explosive tachiai charge on the clay dohyo — ${red.name} (${redWeight} lbs) slams chest-to-chest with ${blue.name} (${blueWeight} lbs)!", "TACHIAI", rScore >= bScore)

        val maxTicks = 12
        for (tick in 1..maxTicks) {
            elapsed += rng.nextInt(2, 6)
            val clock = "0:${elapsed.coerceAtMost(59).toString().padStart(2, '0')}"
            val winProb = ((rScore - bScore) * 0.015 + 0.50).coerceIn(0.22, 0.78)
            val redEdge = rng.nextDouble() < winProb
            val att = if (redEdge) red else blue
            val def = if (redEdge) blue else red
            val dmg = rng.nextInt(14, 28)

            if (redEdge) { blueBalance -= dmg; redPush++; redCtrl += 4 } else { redBalance -= dmg; bluePush++; blueCtrl += 4 }

            val curDefBal = if (redEdge) blueBalance else redBalance
            if (curDefBal <= 18 && tick < maxTicks && rng.nextDouble() < 0.34) {
                if (redEdge) blueBalance = 24 else redBalance = 24
                lines += CommentaryLine(1, clock, "INCREDIBLE TAWARA SAVE! ${def.name} digs a heel into the straw bale at the clay edge and twists back inside!", "SAVE", !redEdge)
                continue
            }
            if (curDefBal <= 0 || tick == maxTicks) {
                winnerId = att.id
                val isRingOut = rng.nextDouble() < 0.62
                if (isRingOut) {
                    method = FinishMethod.RING_OUT
                    kimarite = if (rng.nextBoolean()) "yorikiri" else "oshidashi"
                    lines += CommentaryLine(1, clock, "RING-OUT (${kimarite.uppercase()})! ${att.name} drives ${def.name} over the raised straw boundary!", "FINISH", redEdge)
                } else {
                    method = FinishMethod.TOUCH_DOWN
                    kimarite = if (rng.nextBoolean()) "uwatenage" else "hatakikomi"
                    lines += CommentaryLine(1, clock, "TOUCH-DOWN (${kimarite.uppercase()})! ${att.name} wrenches the mawashi and brings ${def.name} down to the clay!", "FINISH", redEdge)
                }
                break
            } else {
                val exchange = listOf(
                    "locks a deep right-hand inside mawashi belt grip",
                    "blasts forward with relentless tsuppari palm thrusts",
                    "pivots sharply at the edge to off-balance the hips",
                    "drives low shoulder leverage straight through center clay"
                ).random(rng)
                lines += CommentaryLine(1, clock, "${att.name} $exchange against ${def.name}!", "CLINCH", redEdge)
            }
        }

        val finishClock = "0:${elapsed.coerceAtMost(59).toString().padStart(2, '0')}"
        val note = "${method.label} ($kimarite) • ${redWeight} vs ${blueWeight} lbs • No Clock"
        val rd = RoundStats(
            roundNumber = 1, redSigStrikes = 0, blueSigStrikes = 0,
            redTakedowns = redPush, blueTakedowns = bluePush,
            redControlSeconds = redCtrl, blueControlSeconds = blueCtrl,
            redKnockdowns = 0, blueKnockdowns = 0, redSubAttempts = 0, blueSubAttempts = 0,
            judgeScoresRed = listOf(if (winnerId == red.id) 1 else 0),
            judgeScoresBlue = listOf(if (winnerId == blue.id) 1 else 0),
            commentary = lines, redHealth = redBalance.coerceIn(10, 100), blueHealth = blueBalance.coerceIn(10, 100),
            redStamina = 86, blueStamina = 86, redPoints = redPush, bluePoints = bluePush,
            doctorCheck = false, finishProbabilities = FinishProbabilities(0, 0, 0)
        )
        return SimulatedBout(
            bout = bout.copy(rounds = 1, roundMinutes = 1), redFighter = red, blueFighter = blue,
            rounds = listOf(rd), winnerId = winnerId, winnerName = if (winnerId == red.id) red.name else blue.name,
            method = method, finishRound = 1, finishClock = finishClock, scorecardStrings = listOf(note),
            excitementScore = (74 + elapsed / 2 + if (bout.isTitleFight) 10 else 0).coerceIn(72, 99),
            isOvertime = false, overtimeNote = note, judgeScorecards = emptyList(), cutSeverityRed = 0, cutSeverityBlue = 0
        )
    }

    // ---- 3. COMBAT SAMBO (1x5m, 2x5m Title, Kurtka + 4oz, Throws + Total Victory + Leg Locks + Strikes) ----
    fun simulateCombatSambo(bout: Bout, red: Fighter, blue: Fighter, commission: CommissionState, rng: Random): SimulatedBout {
        val totalRounds = if (bout.isTitleFight) 2 else 1
        val roundMin = 5
        val refFactor = when (commission.refStrictness) { 1 -> 0.85; 3 -> 1.18; else -> 1.0 }
        val roundsLog = mutableListOf<RoundStats>()
        var totalRedPts = 0; var totalBluePts = 0
        var redHealth = 100; var blueHealth = 100
        var redStamina = 100; var blueStamina = 100
        var cutRed = 0; var cutBlue = 0
        var finishedMethod: FinishMethod? = null
        var winnerId: String? = null
        var finishRound = totalRounds
        var finishClock = "$roundMin:00"
        var note = ""

        for (r in 1..totalRounds) {
            val rA = red.attributes; val bA = blue.attributes
            val lines = mutableListOf<CommentaryLine>()
            val rStr = ((rA.striking * 0.22 + rA.speed * 0.12) * (redStamina / 100.0) + rng.nextInt(5, 14)).toInt()
            val bStr = ((bA.striking * 0.22 + bA.speed * 0.12) * (blueStamina / 100.0) + rng.nextInt(5, 14)).toInt()
            var rTd = 0; var bTd = 0; var rCtrl = 0; var bCtrl = 0; var rKd = 0; var bKd = 0; var rSub = 0; var bSub = 0
            var rPts = 0; var bPts = 0

            lines += CommentaryLine(r, "4:20", "Kurtka grip battle & 4oz exchange: ${red.name} lands $rStr strikes vs $bStr from ${blue.name}.", "STRIKE", rStr >= bStr)

            val throwEdgeRed = ((rA.wrestling * 0.55 + rA.clinch * 0.45) - (bA.wrestling * 0.5 + bA.clinch * 0.35)) / 100.0
            val throwProbR = (0.50 + throwEdgeRed * 0.8).coerceIn(0.24, 0.76)
            val redThrows = rng.nextDouble() < throwProbR
            val tAtt = if (redThrows) red else blue
            val tDef = if (redThrows) blue else red
            val tMove = listOf("high-amplitude kurtka hip throw", "explosive lapel seoi-nage", "head-control harai-goshi", "flying jacketed throw").random(rng)
            if (redThrows) { rTd += 1; rPts += 4; totalRedPts += 4; rCtrl += 65 } else { bTd += 1; bPts += 4; totalBluePts += 4; bCtrl += 65 }
            lines += CommentaryLine(r, "3:05", "${tAtt.name} launches ${tDef.name} with a $tMove (+4 PTS)!", "THROW", redThrows)

            // Instant Total Victory when throw is paired with clean pin!
            if (rng.nextDouble() < 0.20 + max(0.0, abs(throwEdgeRed)) * 0.25) {
                finishedMethod = FinishMethod.TOTAL_VICTORY
                winnerId = tAtt.id; finishRound = r; finishClock = formatClock(roundMin, rng)
                note = "Total Victory (4-pt Kurtka Throw + Pin)"
                lines += CommentaryLine(r, finishClock, "TOTAL VICTORY! ${tAtt.name} hits the jacketed throw directly into a crushing chest pin!", "FINISH", redThrows)
            }

            if (finishedMethod == null) {
                val subProbR = (0.28 + (rA.grappling - bA.grappling) * 0.012).coerceIn(0.12, 0.52)
                if (rng.nextDouble() < 0.55) {
                    val isRedSub = rng.nextDouble() < subProbR
                    val sAtt = if (isRedSub) red else blue
                    val subMove = listOf("kneebar", "straight ankle lock", "armbar from kurtka pin", "rear-naked choke").random(rng)
                    if (isRedSub) rSub++ else bSub++
                    lines += CommentaryLine(r, "1:50", "${sAtt.name} attacks a savage $subMove off the ground-and-pound scramble!", "SUB", isRedSub)
                    if (rng.nextDouble() < 0.36) {
                        finishedMethod = FinishMethod.SUBMISSION
                        winnerId = sAtt.id; finishRound = r; finishClock = formatClock(roundMin, rng)
                        note = "Submission ($subMove)"
                        lines += CommentaryLine(r, finishClock, "TAP! ${sAtt.name} snaps the $subMove in tight for the Sambo finish!", "FINISH", isRedSub)
                    }
                }
            }
            if (finishedMethod == null) {
                val rKoP = (((rA.power * 0.65 + rA.striking * 0.35) - bA.chin * 0.6) / 100.0) * 0.24 * refFactor + 0.08
                val bKoP = (((bA.power * 0.65 + bA.striking * 0.35) - rA.chin * 0.6) / 100.0) * 0.24 * refFactor + 0.08
                if (rng.nextDouble() < rKoP.coerceIn(0.04, 0.24)) {
                    rKd = 1; finishedMethod = if (rng.nextBoolean()) FinishMethod.KO else FinishMethod.TKO
                    winnerId = red.id; finishRound = r; finishClock = formatClock(roundMin, rng)
                    lines += CommentaryLine(r, finishClock, "HEAD-CONTROL STRIKE! ${red.name} lands devastating knees & 4oz GnP for the ${finishedMethod.label}!", "FINISH", true)
                } else if (rng.nextDouble() < bKoP.coerceIn(0.04, 0.24)) {
                    bKd = 1; finishedMethod = if (rng.nextBoolean()) FinishMethod.KO else FinishMethod.TKO
                    winnerId = blue.id; finishRound = r; finishClock = formatClock(roundMin, rng)
                    lines += CommentaryLine(r, finishClock, "SAMBO KNOCKOUT! ${blue.name} finishes ${red.name} via ${finishedMethod.label}!", "FINISH", false)
                }
            }

            blueHealth = (blueHealth - (rStr * 0.7 + rTd * 6 + rKd * 22).roundToInt()).coerceIn(10, 100)
            redHealth = (redHealth - (bStr * 0.7 + bTd * 6 + bKd * 22).roundToInt()).coerceIn(10, 100)
            cutBlue = (cutBlue + rStr / 4).coerceAtMost(100); cutRed = (cutRed + bStr / 4).coerceAtMost(100)
            redStamina = (redStamina - 16).coerceIn(24, 100); blueStamina = (blueStamina - 16).coerceIn(24, 100)

            roundsLog += RoundStats(r, rStr, bStr, rTd, bTd, rCtrl, bCtrl, rKd, bKd, rSub, bSub, listOf(rPts), listOf(bPts), lines, redHealth, blueHealth, redStamina, blueStamina, rPts, bPts, false, FinishProbabilities(24, 28, 8))
            if (finishedMethod != null) break
        }

        val finalMethod = finishedMethod ?: if (abs(totalRedPts - totalBluePts) >= 4) FinishMethod.UNANIMOUS_DEC else FinishMethod.SPLIT_DEC
        val finalWinner = winnerId ?: if (totalRedPts > totalBluePts) red.id else if (totalBluePts > totalRedPts) blue.id else if (red.attributes.wrestling >= blue.attributes.wrestling) red.id else blue.id
        val scoreNote = if (note.isNotEmpty()) note else "Sambo Mat Score: $totalRedPts - $totalBluePts"
        val card = JudgeScorecard(JudgeProfile("j_sambo", "Sambo Chair", "Throws+Pts", 0.0, 1.0, 0.0), roundsLog.map { it.redPoints }, roundsLog.map { it.bluePoints }, totalRedPts, totalBluePts)
        return SimulatedBout(
            bout.copy(rounds = totalRounds, roundMinutes = roundMin), red, blue, roundsLog,
            finalWinner, if (finalWinner == red.id) red.name else blue.name, finalMethod,
            finishRound, finishClock, listOf(scoreNote), (68 + (totalRedPts + totalBluePts) * 2 + if (finishedMethod != null) 14 else 0).coerceIn(66, 99),
            false, scoreNote, listOf(card), cutRed, cutBlue
        )
    }

    /** Post-fight Broken Hand suspension check (30-90 days) for Bare-Knuckle driven by punch volume vs opponent chin. */
    fun checkBrokenHandSuspension(sim: SimulatedBout, isRedCorner: Boolean, rng: Random): Pair<Int, String> {
        if (sim.bout.disciplineEnum != Discipline.BARE_KNUCKLE) return 0 to ""
        val punchesThrown = sim.rounds.sumOf { if (isRedCorner) it.redSigStrikes else it.blueSigStrikes }
        val oppChin = if (isRedCorner) sim.blueFighter.attributes.chin else sim.redFighter.attributes.chin
        val risk = ((punchesThrown - 38) * 0.008 + (oppChin - 76) * 0.009).coerceIn(0.10, 0.52)
        return if (rng.nextDouble() < risk) {
            val days = rng.nextInt(30, 91)
            days to "Broken hand fracture (0oz volume vs chin, $days days)"
        } else 0 to ""
    }

    /** One-click cross-discipline transition from Combat Sambo to MMA. */
    fun transitionSamboToMma(state: GameState, fighterId: String): Pair<GameState, String> {
        val f = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Fighter not found."
        if (f.disciplineEnum != Discipline.COMBAT_SAMBO) return state to "${f.name} is not in Combat Sambo."
        val curDiv = state.divisions.firstOrNull { it.id == f.divisionId }
        val targetDiv = state.divisions
            .filter { it.discipline == Discipline.MMA.name && it.gender.equals(f.gender, true) }
            .minByOrNull { abs(it.weightLimitLbs - (curDiv?.weightLimitLbs ?: 155)) }
            ?: return state to "No MMA division available."
        val wc = FeederLeagueEngine.weightClassLabelFor(targetDiv)
        val moved = f.copy(
            primaryDiscipline = Discipline.MMA.name, secondaryDiscipline = Discipline.COMBAT_SAMBO.name,
            divisionId = targetDiv.id, weightClass = wc, isChampion = false, ranking = 0,
            drawPower = (f.drawPower + 5).coerceAtMost(99),
            statusNote = "Crossed over from Combat Sambo (SAMBO → MMA)"
        )
        val hd = Headline(DynastyEngine.uid("hd"), state.promotion.week, "CROSSOVER", "BLOCKBUSTER: ${f.name} Moves From Combat Sambo to MMA!", "Bringing kurtka throws, head-control GnP & leg locks out of ${f.gymAffiliation.ifBlank { "Dagestan Mountain Wrestling" }} into ${targetDiv.name}.", Discipline.MMA.name)
        return state.copy(
            roster = state.roster.map { if (it.id == fighterId) moved else it },
            divisions = state.divisions.map { div ->
                when (div.id) {
                    f.divisionId -> div.copy(championId = if (div.championId == fighterId) null else div.championId, contenderIds = div.contenderIds.filterNot { it == fighterId })
                    targetDiv.id -> div.copy(contenderIds = (div.contenderIds + fighterId).distinct())
                    else -> div
                }
            },
            contracts = state.contracts.map { if (it.fighterId == fighterId) it.copy(discipline = Discipline.MMA.name) else it },
            media = state.media.copy(headlines = (listOf(hd) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to "${f.name} transitioned to ${targetDiv.name}! (SAMBO → MMA)"
    }

    private fun formatClock(roundMinutes: Int, rng: Random): String {
        val m = rng.nextInt(0, roundMinutes)
        val s = rng.nextInt(8, 56)
        return "$m:${s.toString().padStart(2, '0')}"
    }
}
