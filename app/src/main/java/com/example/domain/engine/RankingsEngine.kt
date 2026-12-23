package com.example.domain.engine

import com.example.domain.model.Division
import com.example.domain.model.Fighter
import com.example.domain.model.FighterStatus
import kotlin.math.roundToInt

data class P4PRankingEntry(
    val rank: Int,
    val fighter: Fighter,
    val score: Double,
    val finishRatePct: Int,
    val isInterimChampion: Boolean
)

data class DivisionRankingView(
    val division: Division,
    val champion: Fighter?,
    val interimChampion: Fighter?,
    val contenders: List<Fighter>, // Ordered Top 15 ranked contenders
    val maxSlots: Int = 15
)

object RankingsEngine {

    fun computeP4PRankings(
        roster: List<Fighter>,
        divisions: List<Division>,
        limit: Int = 15
    ): List<P4PRankingEntry> {
        val interimIds = divisions.mapNotNull { it.interimChampionId }.toSet()
        return roster
            .filter { it.statusEnum != FighterStatus.FREE_AGENT && it.statusEnum != FighterStatus.RETIRED }
            .map { f ->
                val totalBouts = (f.record.wins + f.record.losses + f.record.draws).coerceAtLeast(1)
                val winRate = f.record.wins.toDouble() / totalBouts
                val finishRate = if (f.record.wins > 0) {
                    (f.record.koWins + f.record.subWins).toDouble() / f.record.wins
                } else 0.0
                val isInterim = f.id in interimIds && !f.isChampion
                val titleBonus = when {
                    f.isChampion -> 8.5
                    isInterim -> 4.0
                    else -> 0.0
                }
                val streakBonus = f.streak.coerceIn(-4, 10) * 0.75
                val volumeBonus = (f.record.wins.coerceAtMost(35) / 35.0) * 3.5
                val p4pScore = (f.overall * 0.48) + (winRate * 14.0) + (finishRate * 4.5) +
                    titleBonus + streakBonus + volumeBonus + (f.starPower * 0.06)
                P4PRankingEntry(
                    rank = 0,
                    fighter = f,
                    score = (p4pScore * 10.0).roundToInt() / 10.0,
                    finishRatePct = (finishRate * 100.0).roundToInt(),
                    isInterimChampion = isInterim
                )
            }
            .sortedByDescending { it.score }
            .take(limit)
            .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
    }

    fun getDivisionRankings(division: Division, roster: List<Fighter>): DivisionRankingView {
        val champion = division.championId?.let { id -> roster.firstOrNull { it.id == id } }
        val interim = division.interimChampionId?.let { id ->
            if (id != division.championId) roster.firstOrNull { it.id == id } else null
        }
        val excludedIds = setOfNotNull(champion?.id, interim?.id)

        val orderedByIds = division.contenderIds
            .mapNotNull { cid -> roster.firstOrNull { it.id == cid && it.id !in excludedIds && it.statusEnum != FighterStatus.FREE_AGENT } }

        val remainingInDiv = roster
            .filter {
                it.divisionId == division.id &&
                    it.id !in excludedIds &&
                    it.id !in orderedByIds.map { c -> c.id }.toSet() &&
                    it.statusEnum != FighterStatus.FREE_AGENT
            }
            .sortedByDescending { it.overall }

        return DivisionRankingView(
            division = division,
            champion = champion,
            interimChampion = interim,
            contenders = (orderedByIds + remainingInDiv).take(15),
            maxSlots = 15
        )
    }

    fun getWeightClassesFor(divisions: List<Division>, disciplineFilter: String, genderFilter: String = "ALL"): List<String> {
        val filtered = divisions.filter {
            (disciplineFilter == "ALL" || it.discipline == disciplineFilter) &&
                (genderFilter == "ALL" || it.gender.equals(genderFilter, ignoreCase = true))
        }
        return filtered.map { div ->
            val raw = div.shortName.substringAfterLast(" ")
            when (raw) {
                "HW" -> "Heavyweight"
                "LHW" -> "Light Heavyweight"
                "MW" -> "Middleweight"
                "WW" -> "Welterweight"
                "LW" -> "Lightweight"
                "FW" -> "Featherweight"
                "BW" -> "Bantamweight"
                "FLW" -> "Flyweight"
                "SW" -> "Strawweight"
                "OW" -> "Openweight"
                "185" -> "-185 lbs"
                "155" -> "-155 lbs"
                "213" -> "213 lbs"
                "163" -> "163 lbs"
                "136" -> "136 lbs"
                else -> raw
            }
        }.distinct()
    }

    fun divisionMatchesWeightClass(division: Division, weightClassFilter: String): Boolean {
        if (weightClassFilter == "ALL") return true
        val lowerName = division.name.lowercase()
        return when (weightClassFilter) {
            "Heavyweight" -> "heavyweight" in lowerName && "light heavyweight" !in lowerName
            "Light Heavyweight" -> "light heavyweight" in lowerName
            "Middleweight" -> "middleweight" in lowerName
            "Welterweight" -> "welterweight" in lowerName
            "Lightweight" -> "lightweight" in lowerName
            "Featherweight" -> "featherweight" in lowerName
            "Bantamweight" -> "bantamweight" in lowerName
            "Flyweight" -> "flyweight" in lowerName
            "Strawweight" -> "strawweight" in lowerName
            "Openweight" -> "openweight" in lowerName
            "-185 lbs" -> "185" in lowerName
            "-155 lbs" -> "155" in lowerName
            "213 lbs" -> "213" in lowerName
            "163 lbs" -> "163" in lowerName
            "136 lbs" -> "136" in lowerName
            else -> weightClassFilter.lowercase() in lowerName
        }
    }
}
