package com.example.domain.engine

import com.example.domain.model.*

data class BanzukeRung(
    val tier: SumoRankTier,
    val number: Int? = null,
    val east: Fighter? = null,
    val west: Fighter? = null
) {
    val key: String get() = if (number != null) "${tier.name}_$number" else tier.name
    val label: String get() = if (number != null) "${tier.label} #$number" else tier.label
}

/**
 * Grand Sumo Banzuke Rank Ladder Engine.
 * Ordered East/West from top to bottom:
 *   Yokozuna -> Ozeki -> Sekiwake -> Komusubi -> Maegashira 1..12.
 * Handles initial seeding, post-Basho kachi-koshi/make-koshi promotion/demotion,
 * Ozeki kadoban demotion rules, and Yokozuna retirement review warnings.
 */
object SumoBanzukeEngine {

    private data class RungSlot(val tier: SumoRankTier, val number: Int? = null, val side: SumoSide)

    private val orderedSlots: List<RungSlot> = buildList {
        listOf(SumoRankTier.YOKOZUNA, SumoRankTier.OZEKI, SumoRankTier.SEKIWAKE, SumoRankTier.KOMUSUBI).forEach { tier ->
            add(RungSlot(tier, null, SumoSide.EAST))
            add(RungSlot(tier, null, SumoSide.WEST))
        }
        for (n in 1..12) {
            add(RungSlot(SumoRankTier.MAEGASHIRA, n, SumoSide.EAST))
            add(RungSlot(SumoRankTier.MAEGASHIRA, n, SumoSide.WEST))
        }
    }

    private val maxSlotIndex = orderedSlots.lastIndex

    private fun slotIndexOf(rank: SumoRank): Int {
        val exact = orderedSlots.indexOfFirst {
            it.tier == rank.tierEnum && it.number == rank.number && it.side == rank.sideEnum
        }
        if (exact >= 0) return exact
        return orderedSlots.indexOfFirst { it.tier == rank.tierEnum && it.number == rank.number }.coerceAtLeast(8)
    }

    /**
     * Initializes existing SUMO roster entries onto valid East/West Banzuke rungs.
     * Non-Sumo fighters are strictly untouched (sumoRank remains null).
     */
    fun ensureBanzukeInitialized(state: GameState): GameState {
        val sumoActive = state.roster
            .filter { it.disciplineEnum == Discipline.SUMO && it.statusEnum != FighterStatus.RETIRED }
            .sortedWith(
                compareByDescending<Fighter> { it.isChampion }
                    .thenByDescending { it.overall }
                    .thenByDescending { it.record.wins }
            )
        val needsInit = sumoActive.any { it.sumoRank == null }
        val nonSumoHasRank = state.roster.any { it.disciplineEnum != Discipline.SUMO && it.sumoRank != null }
        if (!needsInit && !nonSumoHasRank) return state

        val usedSlots = mutableSetOf<Int>()
        val assignments = mutableMapOf<String, SumoRank>()
        sumoActive.forEach { f ->
            val existing = f.sumoRank
            if (existing != null) {
                val idx = slotIndexOf(existing)
                if (usedSlots.add(idx)) {
                    assignments[f.id] = existing
                    return@forEach
                }
            }
            val nextIdx = (0..maxSlotIndex).firstOrNull { it !in usedSlots } ?: maxSlotIndex
            usedSlots += nextIdx
            val slot = orderedSlots[nextIdx]
            assignments[f.id] = SumoRank(
                tier = slot.tier.name,
                number = slot.number,
                side = slot.side.name,
                kadoban = existing?.kadoban ?: false,
                consecutiveLosingBashos = existing?.consecutiveLosingBashos ?: 0,
                retirementReviewWarning = existing?.retirementReviewWarning ?: false
            )
        }

        val updatedRoster = state.roster.map { f ->
            when {
                f.disciplineEnum != Discipline.SUMO -> if (f.sumoRank != null) f.copy(sumoRank = null) else f
                f.id in assignments -> f.copy(sumoRank = assignments[f.id])
                else -> f
            }
        }
        return if (updatedRoster == state.roster) state else state.copy(roster = updatedRoster)
    }

    /**
     * Builds the ordered East / West Banzuke sheet:
     * Yokozuna -> Ozeki -> Sekiwake -> Komusubi -> Maegashira 1..12.
     */
    fun buildBanzukeLadder(roster: List<Fighter>): List<BanzukeRung> {
        val sumoFighters = roster.filter {
            it.disciplineEnum == Discipline.SUMO && it.statusEnum != FighterStatus.RETIRED
        }
        val placed = sumoFighters.mapNotNull { f -> f.sumoRank?.let { r -> r to f } }
        val rows = mutableListOf<BanzukeRung>()
        val tiers = listOf(SumoRankTier.YOKOZUNA, SumoRankTier.OZEKI, SumoRankTier.SEKIWAKE, SumoRankTier.KOMUSUBI)
        tiers.forEach { tier ->
            val east = placed.firstOrNull { it.first.tierEnum == tier && it.first.sideEnum == SumoSide.EAST }?.second
            val west = placed.firstOrNull { it.first.tierEnum == tier && it.first.sideEnum == SumoSide.WEST }?.second
            rows += BanzukeRung(tier = tier, number = null, east = east, west = west)
        }
        for (n in 1..12) {
            val east = placed.firstOrNull { it.first.tierEnum == SumoRankTier.MAEGASHIRA && it.first.number == n && it.first.sideEnum == SumoSide.EAST }?.second
            val west = placed.firstOrNull { it.first.tierEnum == SumoRankTier.MAEGASHIRA && it.first.number == n && it.first.sideEnum == SumoSide.WEST }?.second
            rows += BanzukeRung(tier = SumoRankTier.MAEGASHIRA, number = n, east = east, west = west)
        }
        return rows
    }

    /**
     * Updates Sumo Banzuke rungs after a 15-day Basho concludes:
     * - Kachi-koshi (8+ wins): promote rungs based on win margin; clear kadoban/warning.
     * - Make-koshi (<=7 wins): demote rungs; Ozeki enters kadoban on 1st losing Basho,
     *   demotes to Sekiwake on 2nd consecutive losing Basho.
     * - Yokozuna: never demotes; triggers retirement review warning after 2 straight sub-.500 Bashos.
     */
    fun applyBashoResults(
        state: GameState,
        entries: List<BashoEntry>,
        bashoName: String
    ): Pair<GameState, List<Headline>> {
        val ensured = ensureBanzukeInitialized(state)
        val entryById = entries.associateBy { it.fighterId }
        val newHeadlines = mutableListOf<Headline>()

        data class ScoredCandidate(val fighter: Fighter, val targetIndex: Int, val nextRank: SumoRank, val note: String?)

        val sumoRoster = ensured.roster.filter { it.disciplineEnum == Discipline.SUMO && it.statusEnum != FighterStatus.RETIRED }
        val candidates = sumoRoster.map { f ->
            val current = f.sumoRank ?: SumoRank(SumoRankTier.MAEGASHIRA.name, 12, SumoSide.EAST.name)
            val curIdx = slotIndexOf(current)
            val res = entryById[f.id]
            if (res == null) {
                return@map ScoredCandidate(f, curIdx, current, null)
            }
            val wins = res.wins
            val losses = res.losses
            if (wins >= 8) {
                val marginShift = when {
                    wins >= 14 -> 6
                    wins >= 12 -> 4
                    wins >= 10 -> 3
                    else -> 2
                }
                val newIdx = (curIdx - marginShift).coerceAtLeast(if (current.tierEnum == SumoRankTier.YOKOZUNA) 0 else 1)
                val cleared = current.copy(kadoban = false, consecutiveLosingBashos = 0, retirementReviewWarning = false)
                val note = "$bashoName: Kachi-koshi (${wins}-${losses}) ↑ Banzuke rise!"
                ScoredCandidate(f, newIdx, cleared, note)
            } else {
                val nextLossStreak = current.consecutiveLosingBashos + 1
                val demoteShift = when {
                    wins <= 2 -> 6
                    wins <= 4 -> 4
                    wins <= 6 -> 3
                    else -> 2
                }
                when (current.tierEnum) {
                    SumoRankTier.YOKOZUNA -> {
                        val warn = nextLossStreak >= 2
                        if (warn) {
                            newHeadlines += Headline(
                                DynastyEngine.uid("hd"), ensured.promotion.week, "SUMO",
                                "YOKOZUNA RETIREMENT REVIEW: ${f.name} Posts ${wins}-${losses}",
                                "After $nextLossStreak straight sub-.500 Bashos, the Yokozuna Deliberation Council issued a formal retirement review warning.",
                                Discipline.SUMO.name
                            )
                        }
                        val nextR = current.copy(kadoban = false, consecutiveLosingBashos = nextLossStreak, retirementReviewWarning = warn)
                        val note = if (warn) "Retirement Review Warning ($nextLossStreak straight make-koshi)" else "$bashoName: Make-koshi (${wins}-${losses}) — Yokozuna held"
                        ScoredCandidate(f, curIdx, nextR, note)
                    }
                    SumoRankTier.OZEKI -> {
                        if (!current.kadoban) {
                            newHeadlines += Headline(
                                DynastyEngine.uid("hd"), ensured.promotion.week, "SUMO",
                                "KADOBAN ALERT: Ozeki ${f.name} Must Win 8 Next Basho",
                                "Finished ${wins}-${losses} in $bashoName. One more losing Basho will demote ${f.name} to Sekiwake.",
                                Discipline.SUMO.name
                            )
                            val nextR = current.copy(kadoban = true, consecutiveLosingBashos = nextLossStreak, retirementReviewWarning = false)
                            ScoredCandidate(f, curIdx, nextR, "KADOBAN — must post 8+ wins next Basho")
                        } else {
                            newHeadlines += Headline(
                                DynastyEngine.uid("hd"), ensured.promotion.week, "SUMO",
                                "OZEKI DEMOTED: ${f.name} Drops to Sekiwake",
                                "Second consecutive losing Basho (${wins}-${losses}) ends ${f.name}'s Ozeki run.",
                                Discipline.SUMO.name
                            )
                            val sekiwakeIdx = orderedSlots.indexOfFirst { it.tier == SumoRankTier.SEKIWAKE }.coerceAtLeast(4)
                            val nextR = current.copy(tier = SumoRankTier.SEKIWAKE.name, number = null, kadoban = false, consecutiveLosingBashos = nextLossStreak)
                            ScoredCandidate(f, sekiwakeIdx, nextR, "Demoted from Ozeki to Sekiwake (2nd make-koshi)")
                        }
                    }
                    else -> {
                        val newIdx = (curIdx + demoteShift).coerceAtMost(maxSlotIndex)
                        val nextR = current.copy(kadoban = false, consecutiveLosingBashos = nextLossStreak, retirementReviewWarning = false)
                        ScoredCandidate(f, newIdx, nextR, "$bashoName: Make-koshi (${wins}-${losses}) ↓ demoted")
                    }
                }
            }
        }

        // Resolve unique East/West slots respecting Yokozuna lock (never demotes)
        val sorted = candidates.sortedWith(
            compareBy<ScoredCandidate> { it.targetIndex }
                .thenByDescending { it.fighter.isChampion }
                .thenByDescending { entryById[it.fighter.id]?.wins ?: 0 }
                .thenByDescending { it.fighter.overall }
        )
        val occupied = mutableSetOf<Int>()
        val finalById = mutableMapOf<String, Pair<SumoRank, String?>>()
        sorted.forEach { cand ->
            val desired = cand.targetIndex.coerceIn(0, maxSlotIndex)
            val chosenIdx = when {
                desired !in occupied -> desired
                else -> (desired..maxSlotIndex).firstOrNull { it !in occupied }
                    ?: (desired downTo 0).firstOrNull { it !in occupied }
                    ?: desired
            }
            occupied += chosenIdx
            val slot = orderedSlots[chosenIdx]
            val finalTier = if (cand.nextRank.tierEnum == SumoRankTier.YOKOZUNA) SumoRankTier.YOKOZUNA else slot.tier
            val finalNum = if (finalTier == SumoRankTier.MAEGASHIRA) slot.number else null
            finalById[cand.fighter.id] = cand.nextRank.copy(
                tier = finalTier.name,
                number = finalNum,
                side = slot.side.name
            ) to cand.note
        }

        val updatedRoster = ensured.roster.map { f ->
            val pair = finalById[f.id] ?: return@map f
            val (nextRank, note) = pair
            f.copy(
                sumoRank = nextRank,
                statusNote = note ?: f.statusNote
            )
        }
        return ensured.copy(
            roster = updatedRoster,
            media = ensured.media.copy(headlines = (newHeadlines + ensured.media.headlines).take(30))
        ) to newHeadlines
    }
}
