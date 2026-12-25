package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.random.Random

/**
 * 15-Day Grand Sumo Basho Daily Bout Generator & Simulator.
 * - Days 1–10: East vs. West pairings at adjacent sumoRank rungs (no repeats).
 * - Days 11–15: Dynamic senshuraku title-race pairings matching leaderboard leaders.
 * - Day 15 final bout: musubi-no-ichiban (Yokozuna vs. Ozeki / top-record challenger).
 * - Tracks kimarite finish tags (yorikiri, oshidashi, uwatenage, hatakikomi), kyujo
 *   withdrawals (fusen walkover), and automatic kettei-sen playoff bouts on Day 15 ties.
 */
object BashoScheduler {

    val KIMARITE_POOL = listOf("yorikiri", "oshidashi", "uwatenage", "hatakikomi")

    private val bashoCycleNames = listOf(
        "Hatsu Basho (Tokyo)", "Haru Basho (Osaka)", "Natsu Basho (Tokyo)",
        "Nagoya Basho", "Aki Basho (Tokyo)", "Kyushu Basho (Fukuoka)"
    )

    fun generate15DayBasho(
        state: GameState,
        customName: String = "",
        prizePool: Long = 1_200_000L,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, String> {
        val ensured = SumoBanzukeEngine.ensureBanzukeInitialized(state)
        val rng = Random(seed)

        val activeSumo = ensured.roster
            .filter { it.disciplineEnum == Discipline.SUMO && it.statusEnum == FighterStatus.ACTIVE }
            .sortedWith(
                compareBy<Fighter> { it.sumoRank?.tierEnum?.rankOrder ?: 9 }
                    .thenBy { it.sumoRank?.number ?: 0 }
                    .thenBy { if (it.sumoRank?.sideEnum == SumoSide.EAST) 0 else 1 }
                    .thenByDescending { it.overall }
            )
            .toMutableList()

        val invitedFighters = mutableListOf<Fighter>()
        val invitedContracts = mutableListOf<Contract>()
        val existingNames = ensured.roster.map { it.name }.toMutableSet()
        val targetSize = if (activeSumo.size >= 16) 16 else maxOf(8, if (activeSumo.size % 2 == 0) activeSumo.size else activeSumo.size + 1)
        val missingCount = (targetSize - activeSumo.size).coerceAtLeast(0)
        val sumoDiv = ensured.divisions.firstOrNull { it.disciplineEnum == Discipline.SUMO } ?: ensured.divisions.first()

        val rikishiNames = listOf(
            "Kotonowaka II", "Hokuseiho", "Aonishiki", "Takerufuji",
            "Onosato", "Hiradoumi", "Abi Masatora", "Wakatakakage"
        )
        for (i in 0 until missingCount) {
            var qName = rikishiNames.getOrElse(i) { "Shin-Rikishi ${i + 1}" }
            var g = 0
            while (!existingNames.add(qName) && g < 20) {
                qName = "${rikishiNames[rng.nextInt(rikishiNames.size)]} #${rng.nextInt(10, 99)}"
                g++
            }
            val side = if (i % 2 == 0) SumoSide.EAST else SumoSide.WEST
            val mNum = (activeSumo.size / 2 + 1).coerceIn(1, 12)
            val fId = DynastyEngine.uid("smq")
            val base = rng.nextInt(72, 84)
            val qf = Fighter(
                id = fId, name = qName, nickname = "Ozeki Hopeful", nationality = "Japan", age = rng.nextInt(21, 27),
                stance = "Right Yotsu", styleLabel = "Mawashi Pusher", primaryDiscipline = Discipline.SUMO.name, secondaryDiscipline = null,
                divisionId = sumoDiv.id, weightClass = "Openweight", status = FighterStatus.ACTIVE.name, statusNote = "Basho Banzuke Qualifier",
                ranking = 0, isChampion = false, record = FighterRecord(rng.nextInt(8, 18), rng.nextInt(2, 6), 0, rng.nextInt(4, 10), 0, 0),
                attributes = FighterAttributes(60, 62, base + 4, base + 8, base + 4, 62, base, 80, base + 6, base, 18),
                drawPower = rng.nextInt(58, 76), morale = 90, wear = 5, streak = 1, campQuality = 82, gender = "Men",
                bodyWeightLbs = rng.nextInt(325, 405), sumoRank = SumoRank(SumoRankTier.MAEGASHIRA.name, mNum, side.name)
            )
            activeSumo += qf
            invitedFighters += qf
            invitedContracts += Contract(DynastyEngine.uid("ct"), fId, Discipline.SUMO.name, 4, 4, 30_000L, 20_000L, 0.0, false, ensured.promotion.week, 0L, 50_000L, 70, "Basho Qualifier")
        }

        val entries = activeSumo.take(targetSize).mapIndexed { idx, f ->
            val rank = f.sumoRank
            BashoEntry(
                fighterId = f.id, fighterName = f.name, rankTitle = rank?.fullLabel ?: "Maegashira #${(idx / 2) + 1}",
                wins = 0, losses = 0, promoted = false, kyujo = false, kyujoDay = 0, kimariteWins = emptyList(),
                side = (rank?.sideEnum ?: if (idx % 2 == 0) SumoSide.EAST else SumoSide.WEST).name, rankOrderIndex = idx
            )
        }

        val schedule = buildFull15DaySchedule(entries, rng)
        val cycleIdx = ensured.tournaments.count { it.isBasho } % bashoCycleNames.size
        val cleanName = customName.ifBlank { "${bashoCycleNames[cycleIdx]} ${ensured.promotion.year}" }
        val tourneyId = DynastyEngine.uid("basho")

        val basho = Tournament(
            id = tourneyId, name = cleanName, discipline = Discipline.SUMO.name, gender = "Men",
            weightClass = "Openweight", divisionId = sumoDiv.id, format = TournamentFormat.SUMO_BASHO_15.name,
            isOneNight = false, prizePool = prizePool, createdWeek = ensured.promotion.week,
            participantIds = entries.map { it.fighterId }, isBasho = true, bashoDay = 0,
            bashoEntries = entries, bashoSchedule = schedule,
            bashoLog = listOf("Banzuke locked: ${entries.size} rikishi across 15 days (${schedule.size} torikumi bouts).", "Days 1–10: East vs West adjacent rungs • Days 11–15: Senshuraku & musubi-no-ichiban.")
        )
        val hd = Headline(
            DynastyEngine.uid("hd"), ensured.promotion.week, "SUMO",
            "TORIKUMI RELEASED: $cleanName (15-Day Grand Basho)",
            "${entries.size} rikishi paired East vs West across 15 days with dynamic senshuraku title-race matchmaking and Day 15 musubi-no-ichiban.",
            Discipline.SUMO.name
        )
        val updated = ensured.copy(
            roster = ensured.roster + invitedFighters,
            contracts = ensured.contracts + invitedContracts,
            tournaments = listOf(basho) + ensured.tournaments,
            media = ensured.media.copy(headlines = (listOf(hd) + ensured.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to "Generated $cleanName (${entries.size} rikishi • ${schedule.size} scheduled bouts)!"
    }

    /** Generates all 15 days with zero repeated pairings inside the Basho. */
    fun buildFull15DaySchedule(entries: List<BashoEntry>, rng: Random): List<BashoScheduledBout> {
        val usedPairs = mutableSetOf<String>()
        val result = mutableListOf<BashoScheduledBout>()
        for (day in 1..15) {
            val isSenshuraku = day >= 11
            val dayBouts = pairEntriesForDay(entries, day, usedPairs, isSenshuraku, rng)
            result += dayBouts
        }
        return result
    }

    private fun pairKey(a: String, b: String): String = if (a < b) "$a|$b" else "$b|$a"

    private fun pairEntriesForDay(
        entries: List<BashoEntry>,
        day: Int,
        usedPairs: MutableSet<String>,
        senshurakuLeadersFirst: Boolean,
        rng: Random
    ): List<BashoScheduledBout> {
        val healthy = entries.filter { !it.kyujo }
        val pool = if (senshurakuLeadersFirst) {
            healthy.sortedWith(
                compareByDescending<BashoEntry> { it.wins }
                    .thenBy { it.losses }
                    .thenBy { it.rankOrderIndex }
            ).toMutableList()
        } else {
            healthy.sortedWith(compareBy<BashoEntry> { it.rankOrderIndex }.thenBy { if (it.side == SumoSide.EAST.name) 0 else 1 }).toMutableList()
        }

        val dayPairs = mutableListOf<Pair<BashoEntry, BashoEntry>>()
        val remaining = pool.toMutableList()

        // Reserve musubi-no-ichiban on Day 15: Yokozuna vs Ozeki / top-record challenger
        var musubiPair: Pair<BashoEntry, BashoEntry>? = null
        if (day == 15 && remaining.size >= 2) {
            val yokozuna = remaining.firstOrNull { it.rankTitle.contains("Yokozuna", true) } ?: remaining.first()
            val opp = remaining.filter { it.fighterId != yokozuna.fighterId }
                .sortedWith(
                    compareByDescending<BashoEntry> { pairKey(yokozuna.fighterId, it.fighterId) !in usedPairs }
                        .thenByDescending { it.rankTitle.contains("Ozeki", true) }
                        .thenByDescending { it.wins }
                        .thenBy { it.rankOrderIndex }
                ).firstOrNull()
            if (opp != null) {
                musubiPair = yokozuna to opp
                remaining.removeAll { it.fighterId == yokozuna.fighterId || it.fighterId == opp.fighterId }
                usedPairs += pairKey(yokozuna.fighterId, opp.fighterId)
            }
        }

        while (remaining.size >= 2) {
            val a = remaining.removeAt(0)
            // Prioritize East vs West at adjacent rungs on Days 1–10; leaders on Days 11–15
            val candidate = remaining.minByOrNull { b ->
                val repeatedPenalty = if (pairKey(a.fighterId, b.fighterId) in usedPairs) 1000 else 0
                val sameSidePenalty = if (a.side == b.side) 30 else 0
                val gapScore = if (senshurakuLeadersFirst) {
                    abs(a.wins - b.wins) * 20 + abs(a.rankOrderIndex - b.rankOrderIndex)
                } else {
                    abs(a.rankOrderIndex - b.rankOrderIndex) * 12 + rng.nextInt(0, 6)
                }
                repeatedPenalty + sameSidePenalty + gapScore
            } ?: break
            remaining.remove(candidate)
            usedPairs += pairKey(a.fighterId, candidate.fighterId)
            dayPairs += a to candidate
        }

        // Append musubi-no-ichiban as the final bout of Day 15
        if (musubiPair != null) dayPairs += musubiPair

        return dayPairs.mapIndexed { idx, (r, b) ->
            BashoScheduledBout(
                id = "bsh_d${day}_$idx", day = day, orderIndex = idx,
                redFighterId = r.fighterId, redFighterName = r.fighterName, redRankLabel = r.rankTitle,
                blueFighterId = b.fighterId, blueFighterName = b.fighterName, blueRankLabel = b.rankTitle,
                isMusubiNoIchiban = day == 15 && idx == dayPairs.lastIndex
            )
        }
    }

    fun simulateOneBashoDay(
        state: GameState,
        tournamentId: String,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, String> {
        val t = state.tournaments.firstOrNull { it.id == tournamentId } ?: return state to "Basho not found."
        if (!t.isBasho) return state to "Not a Sumo Basho."
        if (t.completed) return state to "Basho already completed."

        // Handle kettei-sen playoff if Day 15 ended in a tie
        if (t.bashoPlayoffActive) {
            return resolvePlayoffRound(state, t, seed)
        }

        val nextDay = t.bashoDay + 1
        if (nextDay > 15) return state to "All 15 days already completed."

        val rng = Random(seed + nextDay * 47L)
        val entries = t.bashoEntries.toMutableList()
        val entryIdxById = { id: String -> entries.indexOfFirst { it.fighterId == id } }
        val dayHighlights = mutableListOf<String>()

        // Small chance of kyujo (injury withdrawal) between Days 4..13 so roster depth stays realistic
        if (nextDay in 4..13 && entries.count { !it.kyujo } > 6 && rng.nextDouble() < 0.08) {
            val victimIdx = entries.indices.filter { !entries[it].kyujo && !entries[it].rankTitle.contains("Yokozuna", true) }.randomOrNull(rng)
            if (victimIdx != null) {
                val v = entries[victimIdx]
                entries[victimIdx] = v.copy(kyujo = true, kyujoDay = nextDay)
                dayHighlights += "D$nextDay KYUJO: ${v.fighterName} withdraws with a knee/rib injury!"
            }
        }

        // Track already-used pairings from previous days
        val usedPairs = t.bashoSchedule
            .filter { it.day < nextDay && it.completed }
            .map { pairKey(it.redFighterId, it.blueFighterId) }
            .toMutableSet()

        // Dynamically re-pair Days 11–15 senshuraku leaders so title-race bouts reflect live standings
        val dayBouts = if (nextDay >= 11 || t.bashoSchedule.none { it.day == nextDay }) {
            pairEntriesForDay(entries, nextDay, usedPairs, nextDay >= 11, rng)
        } else {
            t.bashoSchedule.filter { it.day == nextDay }
        }

        val completedDayBouts = dayBouts.map { sb ->
            val iA = entryIdxById(sb.redFighterId)
            val iB = entryIdxById(sb.blueFighterId)
            if (iA < 0 || iB < 0) return@map sb
            val eA = entries[iA]
            val eB = entries[iB]

            // Handle fusen (kyujo default win)
            if (eA.kyujo || eB.kyujo) {
                val winner = if (eA.kyujo) eB else eA
                val loser = if (eA.kyujo) eA else eB
                val wIdx = if (eA.kyujo) iB else iA
                val lIdx = if (eA.kyujo) iA else iB
                entries[wIdx] = winner.copy(wins = winner.wins + 1, kimariteWins = (winner.kimariteWins + "fusen").takeLast(6))
                entries[lIdx] = loser.copy(losses = loser.losses + 1)
                dayHighlights += "D$nextDay FUSEN: ${winner.fighterName} def. ${loser.fighterName} (kyujo)"
                return@map sb.copy(completed = true, winnerId = winner.fighterId, winnerName = winner.fighterName, kimarite = "fusen", methodLabel = "Fusen (Default)")
            }

            val fA = state.roster.firstOrNull { it.id == eA.fighterId }
            val fB = state.roster.firstOrNull { it.id == eB.fighterId }
            if (fA == null || fB == null) return@map sb

            val bout = Bout(
                id = sb.id, divisionId = t.divisionId, discipline = Discipline.SUMO.name, redFighterId = fA.id, blueFighterId = fB.id,
                slot = if (sb.isMusubiNoIchiban) BoutSlot.MAIN_EVENT.name else BoutSlot.MAIN_CARD.name, isTitleFight = sb.isMusubiNoIchiban,
                rounds = 1, roundMinutes = 1, gender = t.gender
            )
            val sim = NewDisciplinesBoutSimulators.simulateSumo(bout, fA, fB, rng)
            val aWon = sim.winnerId == fA.id
            val kimarite = extractKimarite(sim, rng)
            entries[iA] = if (aWon) eA.copy(wins = eA.wins + 1, kimariteWins = (eA.kimariteWins + kimarite).takeLast(6)) else eA.copy(losses = eA.losses + 1)
            entries[iB] = if (!aWon) eB.copy(wins = eB.wins + 1, kimariteWins = (eB.kimariteWins + kimarite).takeLast(6)) else eB.copy(losses = eB.losses + 1)
            val wName = if (aWon) eA.fighterName else eB.fighterName
            val lName = if (aWon) eB.fighterName else eA.fighterName
            val musubiTag = if (sb.isMusubiNoIchiban) " [MUSUBI]" else ""
            dayHighlights += "D$nextDay$musubiTag: $wName def. $lName ($kimarite)"
            sb.copy(completed = true, winnerId = if (aWon) fA.id else fB.id, winnerName = wName, kimarite = kimarite, methodLabel = "${sim.method.label} ($kimarite)")
        }

        val updatedSchedule = t.bashoSchedule.filter { it.day != nextDay } + completedDayBouts
        val ranked = entries.sortedWith(compareByDescending<BashoEntry> { it.wins }.thenBy { it.losses }.thenBy { it.rankOrderIndex })

        if (nextDay == 15) {
            val topWins = ranked.firstOrNull()?.wins ?: 0
            val tiedLeaders = ranked.filter { it.wins == topWins && !it.kyujo }
            if (tiedLeaders.size >= 2) {
                val playoffBouts = buildPlayoffBouts(tiedLeaders)
                val updatedTourney = t.copy(
                    bashoDay = 15,
                    bashoEntries = ranked,
                    bashoSchedule = updatedSchedule.sortedWith(compareBy({ it.day }, { it.orderIndex })),
                    bashoPlayoffActive = true,
                    bashoPlayoffBouts = playoffBouts,
                    bashoYushoTieIds = tiedLeaders.map { it.fighterId },
                    bashoLog = (listOf("KETTEI-SEN PLAYOFF! ${tiedLeaders.size} rikishi tied at $topWins wins!") + dayHighlights + t.bashoLog).take(40)
                )
                return state.copy(
                    tournaments = state.tournaments.map { if (it.id == t.id) updatedTourney else it },
                    savedAtMillis = System.currentTimeMillis()
                ) to "Day 15 tie at $topWins wins! Kettei-sen playoff triggered (${tiedLeaders.joinToString { it.fighterName }})!"
            }
            return finalizeBasho(state, t.copy(bashoDay = 15, bashoSchedule = updatedSchedule.sortedWith(compareBy({ it.day }, { it.orderIndex })), bashoLog = (dayHighlights + t.bashoLog).take(40)), ranked, ranked.firstOrNull())
        }

        val updatedTourney = t.copy(
            bashoDay = nextDay, bashoEntries = ranked,
            bashoSchedule = updatedSchedule.sortedWith(compareBy({ it.day }, { it.orderIndex })),
            bashoLog = (dayHighlights + t.bashoLog).take(40)
        )
        val leader = ranked.firstOrNull()
        return state.copy(tournaments = state.tournaments.map { if (it.id == t.id) updatedTourney else it }, savedAtMillis = System.currentTimeMillis()) to
            "Basho Day $nextDay/15 done! Leader: ${leader?.fighterName ?: ""} (${leader?.recordDisplay ?: ""})"
    }

    private fun buildPlayoffBouts(tied: List<BashoEntry>): List<BashoScheduledBout> {
        val bouts = mutableListOf<BashoScheduledBout>()
        var idx = 0
        while (idx + 1 < tied.size) {
            val a = tied[idx]; val b = tied[idx + 1]
            bouts += BashoScheduledBout(
                id = "kettei_${idx / 2}", day = 16, orderIndex = idx / 2,
                redFighterId = a.fighterId, redFighterName = a.fighterName, redRankLabel = a.rankTitle,
                blueFighterId = b.fighterId, blueFighterName = b.fighterName, blueRankLabel = b.rankTitle,
                isMusubiNoIchiban = true, isPlayoff = true
            )
            idx += 2
        }
        return bouts
    }

    private fun resolvePlayoffRound(state: GameState, t: Tournament, seed: Long): Pair<GameState, String> {
        val rng = Random(seed + 999L)
        val winners = mutableListOf<BashoEntry>()
        val logs = mutableListOf<String>()
        val entries = t.bashoEntries.toMutableList()
        val resolved = t.bashoPlayoffBouts.map { pb ->
            val fA = state.roster.firstOrNull { it.id == pb.redFighterId }
            val fB = state.roster.firstOrNull { it.id == pb.blueFighterId }
            if (fA == null || fB == null) return@map pb
            val bout = Bout(pb.id, t.divisionId, Discipline.SUMO.name, fA.id, fB.id, BoutSlot.MAIN_EVENT.name, true, 1, 1, gender = t.gender)
            val sim = NewDisciplinesBoutSimulators.simulateSumo(bout, fA, fB, rng)
            val aWon = sim.winnerId == fA.id
            val kimarite = extractKimarite(sim, rng)
            val winId = if (aWon) fA.id else fB.id
            val winName = if (aWon) fA.name else fB.name
            val loseName = if (aWon) fB.name else fA.name
            val wIdx = entries.indexOfFirst { it.fighterId == winId }
            if (wIdx >= 0) {
                entries[wIdx] = entries[wIdx].copy(kimariteWins = (entries[wIdx].kimariteWins + kimarite).takeLast(6))
                winners += entries[wIdx]
            }
            logs += "KETTEI-SEN: $winName def. $loseName ($kimarite)!"
            pb.copy(completed = true, winnerId = winId, winnerName = winName, kimarite = kimarite, methodLabel = "Playoff ($kimarite)")
        }
        // Carry over odd bye fighter if 3-way tie
        val inPlayoffIds = t.bashoPlayoffBouts.flatMap { listOf(it.redFighterId, it.blueFighterId) }.toSet()
        t.bashoYushoTieIds.filter { it !in inPlayoffIds }.forEach { byeId ->
            entries.firstOrNull { it.fighterId == byeId }?.let { winners += it }
        }
        if (winners.size >= 2) {
            val nextPlayoffs = buildPlayoffBouts(winners)
            val updated = t.copy(
                bashoEntries = entries,
                bashoPlayoffBouts = nextPlayoffs,
                bashoYushoTieIds = winners.map { it.fighterId },
                bashoLog = (logs + t.bashoLog).take(40)
            )
            return state.copy(tournaments = state.tournaments.map { if (it.id == t.id) updated else it }) to
                "Playoff round complete! ${winners.size} rikishi advance to final kettei-sen."
        }
        val champ = winners.firstOrNull() ?: entries.firstOrNull()
        return finalizeBasho(
            state,
            t.copy(bashoPlayoffActive = false, bashoPlayoffBouts = resolved, bashoLog = (logs + t.bashoLog).take(40)),
            entries.sortedWith(compareByDescending<BashoEntry> { it.fighterId == champ?.fighterId }.thenByDescending { it.wins }.thenBy { it.losses }),
            champ
        )
    }

    private fun finalizeBasho(
        state: GameState,
        t: Tournament,
        ranked: List<BashoEntry>,
        champion: BashoEntry?
    ): Pair<GameState, String> {
        val finalizedEntries = ranked.map { it.copy(promoted = it.isKachiKoshi) }
        val prizeCost = if (champion != null) t.prizePool else 0L
        val promotedIds = finalizedEntries.filter { it.promoted }.map { it.fighterId }.toSet()
        val updatedRoster = state.roster.map { f ->
            when {
                f.id == champion?.fighterId -> f.copy(drawPower = (f.drawPower + 8).coerceAtMost(99), morale = 100, statusNote = "${t.name} Yusho Champion!")
                f.id in promotedIds -> f.copy(drawPower = (f.drawPower + 3).coerceAtMost(99), morale = (f.morale + 10).coerceAtMost(100), statusNote = "Basho Kachi-Koshi promotion!")
                else -> f
            }
        }
        val updatedTourney = t.copy(
            bashoEntries = finalizedEntries, completed = true,
            championId = champion?.fighterId, championName = champion?.fighterName ?: "", bashoPlayoffActive = false
        )
        val nextTx = if (champion != null) listOf(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "${t.name} Yusho Prize (${champion.fighterName})", "Purses", prizeCost, TransactionType.EXPENSE.name)) + state.finances.transactions else state.finances.transactions
        val headlines = if (champion != null) listOf(Headline(DynastyEngine.uid("hd"), state.promotion.week, "TOURNAMENT", "BASHO YUSHO! ${champion.fighterName} Wins ${t.name} (${champion.recordDisplay})", "${promotedIds.size} rikishi posted 8-7+ Kachi-Koshi records — Banzuke updated!", Discipline.SUMO.name)) + state.media.headlines else state.media.headlines
        val baseUpdated = state.copy(
            roster = updatedRoster, tournaments = state.tournaments.map { if (it.id == t.id) updatedTourney else it },
            finances = state.finances.copy(cashBalance = state.finances.cashBalance - prizeCost, totalExpenses = state.finances.totalExpenses + prizeCost, purseExpenseTotal = state.finances.purseExpenseTotal + prizeCost, transactions = nextTx.take(60)),
            media = state.media.copy(headlines = headlines.take(30)), savedAtMillis = System.currentTimeMillis()
        )
        val (banzukeUpdated, _) = SumoBanzukeEngine.applyBashoResults(baseUpdated, finalizedEntries, t.name)
        val msg = "BASHO FINAL! ${champion?.fighterName ?: ""} wins Yusho (${champion?.recordDisplay ?: ""})! ${promotedIds.size} promoted (8-7+)."
        return banzukeUpdated to msg
    }

    fun simulateRemainingBasho(
        state: GameState,
        tournamentId: String,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, String> {
        var cur = state
        var lastMsg = "Basho already complete."
        var guard = 0
        while (guard < 22) {
            val t = cur.tournaments.firstOrNull { it.id == tournamentId } ?: break
            if (t.completed) break
            val (next, msg) = simulateOneBashoDay(cur, tournamentId, seed + guard * 17L)
            cur = next
            lastMsg = msg
            guard++
        }
        return cur to lastMsg
    }

    private fun extractKimarite(sim: SimulatedBout, rng: Random): String {
        val text = sim.rounds.flatMap { it.commentary }.joinToString(" ") { it.text }.lowercase()
        return KIMARITE_POOL.firstOrNull { text.contains(it) } ?: KIMARITE_POOL.random(rng)
    }
}
