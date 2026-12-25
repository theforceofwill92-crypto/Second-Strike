package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Automated Divisional & P4P Ranking Algorithm.
 * Implements quality-of-opponent point transfers, method & title multipliers,
 * automatic champion/former-champion placement, 180-day inactivity decay (-3%),
 * and UI movement indicators (▲ +N, ▼ -N, NEW).
 */
object AutomatedRankingEngine {

    private const val INACTIVITY_THRESHOLD_WEEKS = 26 // ~182 days (> 180 in-game days)
    private const val INACTIVITY_DECAY_FACTOR = 0.97  // -3% decay
    private val finishMethods = setOf("KO", "TKO", "SUBMISSION", "DOCTOR_STOP", "TECH_FALL", "PINFALL", "RING_OUT", "TOUCH_DOWN", "TOTAL_VICTORY")

    fun initialPointsFor(f: Fighter): Double = when {
        f.isChampion || f.ranking == 0 -> 1460.0 + f.overall * 2.5
        f.ranking in 1..3 -> 1330.0 - (f.ranking - 1) * 45.0 + f.overall * 1.5
        f.ranking in 4..15 -> 1185.0 - (f.ranking - 4) * 26.0 + f.overall
        else -> 870.0 + f.overall * 1.2
    }

    fun ensureInitialized(state: GameState): GameState {
        val ledger = state.rankingLedger
        val missing = state.roster.filter { it.id !in ledger.pointsByFighter }
        if (missing.isEmpty() && ledger.p4pRankByFighter.isNotEmpty()) return state

        val nextPts = ledger.pointsByFighter.toMutableMap()
        val nextWeeks = ledger.lastBoutWeekByFighter.toMutableMap()
        missing.forEach { f ->
            nextPts[f.id] = initialPointsFor(f)
            nextWeeks.putIfAbsent(f.id, state.promotion.week)
        }

        val initialP4p = if (ledger.p4pRankByFighter.isEmpty()) {
            RankingsEngine.computeP4PRankings(state.roster, state.divisions, limit = 15)
                .associate { it.fighter.id to it.rank }
        } else ledger.p4pRankByFighter

        return state.copy(
            rankingLedger = ledger.copy(
                pointsByFighter = nextPts,
                lastBoutWeekByFighter = nextWeeks,
                p4pRankByFighter = initialP4p
            )
        )
    }

    /**
     * Recalculates hidden rankingPoints, divisional Top 15 rankings, and global P4P Top 15
     * immediately after an event concludes.
     */
    fun recalculateAfterEvent(state: GameState, boutResults: List<BoutResultRecord>): GameState {
        val seeded = ensureInitialized(state)
        val pts = seeded.rankingLedger.pointsByFighter.toMutableMap()
        val lastWeeks = seeded.rankingLedger.lastBoutWeekByFighter.toMutableMap()
        val prevDivRank = seeded.roster.associate { it.id to it.ranking }.toMutableMap()
        val prevP4p = seeded.rankingLedger.p4pRankByFighter
        val rosterMap = seeded.roster.associateBy { it.id }.toMutableMap()
        val week = seeded.promotion.week

        // 1. Quality-of-Opponent Point Transfer per completed bout
        val displacedFormerChamps = mutableMapOf<String, String>() // divId -> formerChampId
        boutResults.forEach { res ->
            lastWeeks[res.redFighterId] = week
            lastWeeks[res.blueFighterId] = week

            val winnerId = res.winnerId ?: return@forEach // Draw transfers no points
            val loserId = if (winnerId == res.redFighterId) res.blueFighterId else res.redFighterId
            val winner = rosterMap[winnerId] ?: return@forEach
            val loser = rosterMap[loserId] ?: return@forEach

            val loserRank = if (loser.isChampion) 0 else loser.ranking
            val winnerRank = if (winner.isChampion) 0 else winner.ranking

            // (a) Opponent's current rank differential
            val rankDiff = if (loserRank == 0) max(1, winnerRank) else max(0, winnerRank - loserRank)
            val baseGain = when {
                loserRank == 0 -> 96.0
                loserRank in 1..3 -> 74.0 + rankDiff * 5.5
                loserRank in 4..10 -> 46.0 + rankDiff * 3.5
                loserRank in 11..15 -> 28.0 + rankDiff * 2.0
                else -> 14.0
            }

            // (b) Method of victory modifier (+25% KO/TKO/SUB, -20% Split Decision)
            val methodMult = when {
                res.method in finishMethods -> 1.25
                res.method == "SPLIT_DEC" -> 0.80
                else -> 1.00
            }

            // (c) Title fight multiplier (+40%)
            val titleMult = if (res.isTitleFight) 1.40 else 1.00
            val transfer = baseGain * methodMult * titleMult

            val wPts = pts[winnerId] ?: initialPointsFor(winner)
            val lPts = pts[loserId] ?: initialPointsFor(loser)
            pts[winnerId] = (wPts + transfer).coerceIn(500.0, 2600.0)
            pts[loserId] = (lPts - (transfer * 0.55)).coerceIn(500.0, 2400.0)

            // Track undisputed title changes so former champ lands cleanly at #1
            if (res.isTitleFight && loserRank == 0) {
                displacedFormerChamps[res.divisionId] = loserId
            }
        }

        // 2. Recompute Divisional Top 15 & Movement Indicators
        val newDivDeltas = mutableMapOf<String, Int>()
        val newDivBadges = mutableListOf<String>()
        val updatedDivs = seeded.divisions.map { div ->
            val champId = div.championId
            if (champId != null) {
                rosterMap[champId]?.let { c ->
                    val oldR = prevDivRank[champId] ?: 0
                    rosterMap[champId] = c.copy(isChampion = true, ranking = 0)
                    if (oldR > 0) newDivDeltas[champId] = oldR
                }
            }

            val formerChampId = displacedFormerChamps[div.id]?.takeIf { it != champId }
            val candidates = rosterMap.values
                .filter {
                    it.divisionId == div.id &&
                        it.id != champId &&
                        it.statusEnum != FighterStatus.FREE_AGENT &&
                        it.statusEnum != FighterStatus.RETIRED
                }
                .sortedWith(
                    compareByDescending<Fighter> { it.id == formerChampId }
                        .thenByDescending { pts[it.id] ?: initialPointsFor(it) }
                )
                .take(15)

            candidates.forEachIndexed { idx, f ->
                val newRank = idx + 1
                val oldRank = prevDivRank[f.id] ?: 0
                rosterMap[f.id] = f.copy(isChampion = false, ranking = newRank)
                when {
                    oldRank == 0 && f.id != formerChampId -> newDivBadges += f.id
                    oldRank > 0 && oldRank != newRank -> newDivDeltas[f.id] = oldRank - newRank
                }
            }

            // Clear rank for anyone who fell out of Top 15
            val topIds = candidates.map { it.id }.toSet()
            rosterMap.values
                .filter { it.divisionId == div.id && it.id != champId && it.id !in topIds && it.ranking > 0 }
                .forEach { fallen -> rosterMap[fallen.id] = fallen.copy(ranking = 0) }

            div.copy(contenderIds = candidates.map { it.id })
        }

        // 3. Recompute Global P4P Top 15 & Movement Indicators
        val updatedRoster = seeded.roster.map { rosterMap[it.id] ?: it }
        val p4pScored = updatedRoster
            .filter { it.statusEnum != FighterStatus.FREE_AGENT && it.statusEnum != FighterStatus.RETIRED }
            .map { f ->
                val rp = pts[f.id] ?: initialPointsFor(f)
                val totalBouts = (f.record.wins + f.record.losses + f.record.draws).coerceAtLeast(1)
                val winRate = f.record.wins.toDouble() / totalBouts
                val score = rp * 0.055 + f.overall * 0.35 + (if (f.isChampion) 12.0 else 0.0) + winRate * 10.0
                f.id to score
            }
            .sortedByDescending { it.second }
            .take(15)

        val newP4pRanks = mutableMapOf<String, Int>()
        val newP4pDeltas = mutableMapOf<String, Int>()
        val newP4pBadges = mutableListOf<String>()
        p4pScored.forEachIndexed { idx, (id, _) ->
            val rank = idx + 1
            newP4pRanks[id] = rank
            val old = prevP4p[id]
            when {
                old == null -> newP4pBadges += id
                old != rank -> newP4pDeltas[id] = old - rank
            }
        }

        return seeded.copy(
            roster = updatedRoster,
            divisions = updatedDivs,
            rankingLedger = RankingLedger(
                pointsByFighter = pts,
                lastBoutWeekByFighter = lastWeeks,
                divRankDeltaByFighter = newDivDeltas,
                divNewBadges = newDivBadges.distinct(),
                p4pRankByFighter = newP4pRanks,
                p4pDeltaByFighter = newP4pDeltas,
                p4pNewBadges = newP4pBadges.distinct(),
                lastRecalculatedWeek = week
            )
        )
    }

    /**
     * Applies -3% ranking point decay to any non-injured active fighter who has gone
     * more than 180 in-game days (> 26 weeks) without a scheduled bout.
     */
    fun applyInactivityDecay(state: GameState): GameState {
        val seeded = ensureInitialized(state)
        val week = seeded.promotion.week
        val pts = seeded.rankingLedger.pointsByFighter.toMutableMap()
        val lastWeeks = seeded.rankingLedger.lastBoutWeekByFighter.toMutableMap()
        var decayedAny = false

        seeded.roster.forEach { f ->
            val isNonInjuredActive = f.statusEnum == FighterStatus.ACTIVE && f.medicalSuspensionDays == 0
            val scheduled = seeded.events.any { ev -> !ev.completed && ev.bouts.any { it.redFighterId == f.id || it.blueFighterId == f.id } }
            val lastWk = lastWeeks[f.id] ?: week
            val inactiveWeeks = week - lastWk
            if (isNonInjuredActive && !scheduled && inactiveWeeks > INACTIVITY_THRESHOLD_WEEKS) {
                val cur = pts[f.id] ?: initialPointsFor(f)
                pts[f.id] = (cur * INACTIVITY_DECAY_FACTOR).coerceAtLeast(500.0)
                // Advance marker by 26 weeks so decay fires once per 180-day period
                lastWeeks[f.id] = week
                decayedAny = true
            }
        }
        return if (!decayedAny) seeded else seeded.copy(
            rankingLedger = seeded.rankingLedger.copy(
                pointsByFighter = pts,
                lastBoutWeekByFighter = lastWeeks
            )
        )
    }
}
