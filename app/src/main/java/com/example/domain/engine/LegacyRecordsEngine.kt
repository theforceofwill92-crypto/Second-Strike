package com.example.domain.engine

import com.example.domain.model.*

data class FastestFinishRecord(
    val bout: BoutResultRecord,
    val totalSeconds: Int
)

data class TitleReignRecord(
    val championName: String,
    val divisionName: String,
    val discipline: Discipline,
    val defenses: Int,
    val wonWeek: Int,
    val isActive: Boolean
)

data class DivisionTimelineGroup(
    val division: Division,
    val entries: List<TitleLineageEntry>
)

object LegacyRecordsEngine {

    fun eligibleHofCandidates(state: GameState): List<Fighter> {
        val inductedIds = state.history.hallOfFame.map { it.fighterId }.toSet()
        val queuedIds = state.history.hofInductionQueue.toSet()
        return state.roster
            .filter { f ->
                f.id !in inductedIds && (
                    f.id in queuedIds ||
                        f.statusEnum == FighterStatus.RETIRED ||
                        f.isChampion ||
                        f.record.wins >= 18 ||
                        f.drawPower >= 82 ||
                        f.overall >= 88
                    )
            }
            .sortedByDescending {
                (if (it.id in queuedIds) 200 else 0) +
                    (if (it.statusEnum == FighterStatus.RETIRED) 60 else 0) +
                    it.record.wins * 2 + (if (it.isChampion) 25 else 0) + it.drawPower / 2 + it.overall / 2
            }
            .take(16)
    }

    fun inductToHallOfFame(state: GameState, fighterId: String): Pair<GameState, String> {
        val fighter = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Fighter not found."
        if (state.history.hallOfFame.any { it.fighterId == fighterId }) {
            return state to "${fighter.name} is already enshrined in the Hall of Fame."
        }
        val div = state.divisions.firstOrNull { it.id == fighter.divisionId }
        val titlesLabel = when {
            fighter.isChampion -> "${div?.shortName ?: fighter.weightClass} Champion"
            state.history.titleLineage.any { it.championName == fighter.name } -> "Former World Champion"
            else -> "Era-Defining Contender"
        }
        val quote = "\"${fighter.name} defined ${fighter.disciplineEnum.displayName} with fearless grit, ${fighter.record.koWins} KO finishes and ${fighter.record.subWins} submissions.\""
        val entry = HallOfFameEntry(
            id = DynastyEngine.uid("hof"),
            fighterId = fighter.id,
            fighterName = fighter.name,
            nickname = fighter.nickname,
            discipline = fighter.primaryDiscipline,
            recordDisplay = fighter.record.display,
            titlesLabel = titlesLabel,
            inductedWeek = state.promotion.week,
            inductionQuote = quote
        )
        val milestone = "WK ${state.promotion.week}: ${fighter.name} inducted into the Combat Dynasty Hall of Fame."
        val headline = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "LEGACY",
            "HALL OF FAME: ${fighter.name} Officially Enshrined",
            "Celebrated for a ${fighter.record.display} career as $titlesLabel across ${fighter.disciplineEnum.shortCode}."
        )
        val updated = state.copy(
            promotion = state.promotion.copy(reputation = (state.promotion.reputation + 4).coerceIn(10, 100)),
            history = state.history.copy(
                hallOfFame = listOf(entry) + state.history.hallOfFame,
                hofInductionQueue = state.history.hofInductionQueue.filterNot { it == fighterId },
                milestones = (listOf(milestone) + state.history.milestones).take(35)
            ),
            media = state.media.copy(headlines = (listOf(headline) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to "${fighter.name} enshrined in the Hall of Fame (+4 Rep)!"
    }

    fun buildDivisionTimelines(state: GameState, filter: Discipline?): List<DivisionTimelineGroup> {
        val divs = if (filter == null) state.divisions else state.divisions.filter { it.discipline == filter.name }
        return divs.map { div ->
            val lineage = state.history.titleLineage
                .filter { it.divisionId == div.id }
                .sortedBy { it.wonWeek }
            DivisionTimelineGroup(div, lineage)
        }
    }

    fun fastestFinishes(state: GameState): List<FastestFinishRecord> {
        val stoppages = setOf("KO", "TKO", "SUBMISSION", "DOCTOR_STOP")
        return state.history.boutResults
            .filter { it.method in stoppages }
            .map { res ->
                val disc = Discipline.entries.firstOrNull { it.name == res.discipline } ?: Discipline.MMA
                val mins = res.finishClock.substringBefore(":").toIntOrNull() ?: disc.roundMinutes
                val secs = res.finishClock.substringAfter(":").toIntOrNull() ?: 0
                val totalSec = ((res.finishRound - 1) * disc.roundMinutes * 60) + (mins * 60) + secs
                FastestFinishRecord(res, totalSec.coerceAtLeast(8))
            }
            .sortedBy { it.totalSeconds }
            .take(5)
    }

    fun longestTitleReigns(state: GameState): List<TitleReignRecord> {
        val activeMap = state.divisions.associateBy { it.id }
        val activeRecords = state.divisions.mapNotNull { div ->
            val champ = state.roster.firstOrNull { it.id == div.championId } ?: return@mapNotNull null
            TitleReignRecord(
                championName = champ.name,
                divisionName = div.name,
                discipline = div.disciplineEnum,
                defenses = div.titleDefenses,
                wonWeek = state.history.titleLineage.firstOrNull { it.divisionId == div.id && it.championName == champ.name }?.wonWeek ?: 1,
                isActive = true
            )
        }
        val historical = state.history.titleLineage.mapNotNull { entry ->
            val activeChampId = activeMap[entry.divisionId]?.championId
            val activeChampName = state.roster.firstOrNull { it.id == activeChampId }?.name
            if (entry.championName == activeChampName) return@mapNotNull null
            TitleReignRecord(
                championName = entry.championName,
                divisionName = entry.divisionName,
                discipline = Discipline.entries.firstOrNull { it.name == entry.discipline } ?: Discipline.MMA,
                defenses = entry.defenses,
                wonWeek = entry.wonWeek,
                isActive = false
            )
        }
        return (activeRecords + historical)
            .sortedByDescending { it.defenses }
            .take(6)
    }

    fun highestGrossingPpvs(state: GameState): List<FightEvent> =
        state.events
            .filter { it.completed && (it.actualPpvRevenue > 0L || it.actualGateRevenue > 0L) }
            .sortedByDescending { it.actualPpvRevenue + it.actualGateRevenue }
            .take(5)
}
