package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Grand Prix & World Cup Single-Elimination Tournament Engine.
 * Supports 4-Fighter One-Night Contender Tourneys, 8-Fighter Grand Prix, 16-Fighter World Cups,
 * and 15-Day Grand Sumo Basho leagues across all 8 disciplines, both genders, and all weight classes.
 * Automatically seeds winners forward and carries over cumulative fatigue/damage in One-Night brackets.
 */
object TournamentEngine {

    fun createTournament(
        state: GameState,
        name: String,
        format: TournamentFormat,
        discipline: Discipline,
        gender: String,
        weightClass: String,
        prizePool: Long,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, String> {
        val rng = Random(seed)
        val size = format.size
        val targetDiv = state.divisions.firstOrNull {
            it.discipline == discipline.name &&
                it.gender.equals(gender, true) &&
                RankingsEngine.divisionMatchesWeightClass(it, weightClass)
        } ?: state.divisions.firstOrNull {
            it.discipline == discipline.name && it.gender.equals(gender, true)
        } ?: state.divisions.firstOrNull {
            it.discipline == discipline.name
        } ?: state.divisions.first()

        val wcLabel = if (weightClass == "ALL") FeederLeagueEngine.weightClassLabelFor(targetDiv) else weightClass

        // Prefer active fighters in exact discipline + gender + weight class, then relax weight class
        val exact = state.roster.filter {
            it.statusEnum != FighterStatus.RETIRED &&
                it.primaryDiscipline == discipline.name &&
                it.gender.equals(gender, true) &&
                it.divisionId == targetDiv.id
        }
        val relaxed = state.roster.filter {
            it.statusEnum != FighterStatus.RETIRED &&
                it.primaryDiscipline == discipline.name &&
                it.gender.equals(gender, true) &&
                it.id !in exact.map { f -> f.id }.toSet()
        }
        val pool = (exact + relaxed).sortedByDescending { it.overall }.take(size).toMutableList()

        // Auto-invite regional tournament qualifiers if roster lacks enough entrants for 8/16 brackets
        val invitedFighters = mutableListOf<Fighter>()
        val invitedContracts = mutableListOf<Contract>()
        val existingNames = state.roster.map { it.name }.toMutableSet()
        val missingCount = (size - pool.size).coerceAtLeast(0)
        for (i in 0 until missingCount) {
            val fId = DynastyEngine.uid("gpq")
            val qName = generateQualifierName(gender, existingNames, rng)
            val base = rng.nextInt(71, 84)
            val qFighter = Fighter(
                id = fId, name = qName, nickname = listOf("Contender", "Qualifier", "Wildcard", "Challenger").random(rng),
                nationality = listOf("USA", "Brazil", "Japan", "UK", "Poland", "Russia", "Mexico", "France").random(rng),
                age = rng.nextInt(22, 30), stance = if (i % 2 == 0) "Orthodox" else "Southpaw",
                styleLabel = Archetype.ALL_ROUNDER.label, primaryDiscipline = discipline.name, secondaryDiscipline = null,
                divisionId = targetDiv.id, weightClass = wcLabel, status = FighterStatus.ACTIVE.name,
                statusNote = "Grand Prix Qualifier Invite", ranking = 0, isChampion = false,
                record = FighterRecord(rng.nextInt(7, 15), rng.nextInt(1, 4), 0, rng.nextInt(3, 8), rng.nextInt(1, 5), rng.nextInt(1, 4)),
                attributes = FighterAttributes(
                    striking = if (discipline in listOf(Discipline.GRAPPLING, Discipline.WRESTLING)) base - 8 else base + 4,
                    grappling = if (discipline == Discipline.GRAPPLING) base + 8 else base - 2,
                    wrestling = if (discipline == Discipline.WRESTLING) base + 10 else base,
                    clinch = base + rng.nextInt(-3, 5), power = base, speed = base + 2,
                    cardio = base + 3, chin = base + 1, heart = base + 4, fightIq = base, weightCutDifficulty = rng.nextInt(30, 62)
                ),
                drawPower = rng.nextInt(54, 72), morale = 90, wear = 8, streak = rng.nextInt(1, 4),
                campQuality = 80, archetype = Archetype.ALL_ROUNDER.label, gender = gender, peakStarPower = 70
            )
            pool += qFighter
            invitedFighters += qFighter
            invitedContracts += Contract(
                id = DynastyEngine.uid("ct"), fighterId = fId, discipline = discipline.name,
                fightsRemaining = 4, totalFights = 4, showPurse = 25_000L, winBonus = 25_000L,
                ppvPointsPct = 0.0, exclusive = false, signedWeek = state.promotion.week,
                signingBonus = 0L, buyoutClause = 60_000L, sponsorSplitPct = 70, moraleImpactNote = "Grand Prix Entry Deal"
            )
        }

        // Seed opening bracket: #1 vs #N, #2 vs #N-1 etc.
        val seeded = pool.sortedByDescending { it.overall }
        val tourneyId = DynastyEngine.uid("gp")
        val cleanName = name.ifBlank { "${discipline.shortCode} ${wcLabel} ${format.shortLabel}" }

        if (format == TournamentFormat.SUMO_BASHO_15) {
            return SumoBashoEngine.createBasho(
                state, tourneyId, cleanName, gender, targetDiv.id, format, prizePool,
                seeded, invitedFighters, invitedContracts, missingCount
            )
        }

        val roundCount = when (size) { 4 -> 2; 8 -> 3; else -> 4 }
        val matchups = mutableListOf<TournamentMatchup>()

        val openingCount = size / 2
        val openingEventId = DynastyEngine.uid("ev_gp")
        val openingBouts = mutableListOf<Bout>()

        for (s in 0 until openingCount) {
            val red = seeded[s]
            val blue = seeded[size - 1 - s]
            val mId = "${tourneyId}_r0_m$s"
            matchups += TournamentMatchup(
                id = mId, roundIndex = 0, slotIndex = s, roundLabel = roundLabelFor(0, roundCount),
                redFighterId = red.id, redFighterName = red.name,
                blueFighterId = blue.id, blueFighterName = blue.name,
                linkedEventId = openingEventId
            )
            openingBouts += Bout(
                id = DynastyEngine.uid("bout"), divisionId = targetDiv.id, discipline = discipline.name,
                redFighterId = red.id, blueFighterId = blue.id,
                slot = if (s == 0) BoutSlot.MAIN_EVENT.name else if (s == 1) BoutSlot.CO_MAIN.name else BoutSlot.MAIN_CARD.name,
                isTitleFight = false, rounds = discipline.standardRounds, roundMinutes = discipline.roundMinutes, gender = gender
            )
        }

        // Pre-build empty downstream bracket rounds (QF -> SF -> FINAL)
        for (r in 1 until roundCount) {
            val count = openingCount shr r
            for (s in 0 until count) {
                matchups += TournamentMatchup(
                    id = "${tourneyId}_r${r}_m$s", roundIndex = r, slotIndex = s, roundLabel = roundLabelFor(r, roundCount)
                )
            }
        }

        val openingEvent = FightEvent(
            id = openingEventId,
            title = if (format.isOneNight) "$cleanName (One-Night)" else "$cleanName • ${roundLabelFor(0, roundCount)}",
            subtitle = "${format.label} • Prize ${DynastyEngine.formatMoneyShort(prizePool)}",
            discipline = discipline.name,
            week = state.promotion.week + 2,
            venue = "Apex Grand Prix Arena",
            city = state.promotion.headquarters,
            arenaCapacity = 16_000,
            broadcastTier = state.promotion.broadcastTier,
            hype = 76,
            marketingSpend = 0L,
            completed = false,
            bouts = openingBouts
        )

        val tournament = Tournament(
            id = tourneyId, name = cleanName, discipline = discipline.name, gender = gender,
            weightClass = wcLabel, divisionId = targetDiv.id, format = format.name,
            isOneNight = format.isOneNight, prizePool = prizePool, createdWeek = state.promotion.week,
            participantIds = seeded.map { it.id }, matchups = matchups
        )
        val hd = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "TOURNAMENT",
            "ANNOUNCED: $cleanName (${DynastyEngine.formatMoneyShort(prizePool)} Pool)",
            "${format.label} bracket set across ${discipline.shortCode} $gender $wcLabel! ${if (format.isOneNight) "One-night cumulative fatigue rules active." else "Single-elimination across future cards."}",
            discipline.name
        )
        return state.copy(
            roster = state.roster + invitedFighters,
            contracts = state.contracts + invitedContracts,
            events = state.events + openingEvent,
            tournaments = listOf(tournament) + state.tournaments,
            media = state.media.copy(headlines = (listOf(hd) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to "Created $cleanName (${format.label} • $missingCount qualifiers invited)!"
    }

    fun simulateMatchup(
        state: GameState,
        tournamentId: String,
        matchupId: String,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, String> {
        val tourney = state.tournaments.firstOrNull { it.id == tournamentId } ?: return state to "Tournament not found."
        if (tourney.completed) return state to "Tournament already completed."
        val m = tourney.matchups.firstOrNull { it.id == matchupId } ?: return state to "Matchup not found."
        if (!m.isReady) return state to "Matchup is not ready yet."

        val rawRed = state.roster.firstOrNull { it.id == m.redFighterId } ?: return state to "Red corner missing."
        val rawBlue = state.roster.firstOrNull { it.id == m.blueFighterId } ?: return state to "Blue corner missing."
        val redFatigue = tourney.fighterFatigue[rawRed.id] ?: 0
        val blueFatigue = tourney.fighterFatigue[rawBlue.id] ?: 0
        val redDmg = tourney.fighterDamage[rawRed.id] ?: 0
        val blueDmg = tourney.fighterDamage[rawBlue.id] ?: 0

        // Carry over cumulative fatigue/minor damage for One-Night tournaments
        val simRed = if (tourney.isOneNight) applyCarryOver(rawRed, redFatigue, redDmg) else rawRed
        val simBlue = if (tourney.isOneNight) applyCarryOver(rawBlue, blueFatigue, blueDmg) else rawBlue
        val disc = tourney.disciplineEnum
        val isFinal = m.roundLabel == "FINAL"
        val tempBout = Bout(
            id = "tb_${m.id}", divisionId = tourney.divisionId, discipline = disc.name,
            redFighterId = simRed.id, blueFighterId = simBlue.id,
            slot = if (isFinal) BoutSlot.MAIN_EVENT.name else BoutSlot.MAIN_CARD.name,
            isTitleFight = isFinal, rounds = if (isFinal) disc.titleRounds else disc.standardRounds,
            roundMinutes = disc.roundMinutes, gender = tourney.gender
        )
        val tempEvent = FightEvent(
            id = "tev_${m.id}", title = "${tourney.name} (${m.roundLabel})", subtitle = "",
            discipline = disc.name, week = state.promotion.week, venue = "Apex Arena", city = state.promotion.headquarters,
            arenaCapacity = 15_000, broadcastTier = state.promotion.broadcastTier, hype = 80,
            marketingSpend = 0L, completed = false, bouts = listOf(tempBout)
        )
        val tempState = state.copy(roster = state.roster.map { when (it.id) { simRed.id -> simRed; simBlue.id -> simBlue; else -> it } })
        val session = FightSimulator.simulateEvent(tempState, tempEvent, seed)
        val sim = session.simulatedBouts.firstOrNull() ?: return state to "Simulation error."
        val winner = if (sim.winnerId == rawBlue.id) rawBlue else rawRed
        val methodStr = "${sim.method.label} (R${sim.finishRound})"

        val nextFatigue = tourney.fighterFatigue.toMutableMap()
        val nextDamage = tourney.fighterDamage.toMutableMap()
        if (tourney.isOneNight) {
            val addedFatigue = (10 + sim.rounds.size * 5).coerceAtMost(24)
            val addedDmg = (6 + (100 - (sim.rounds.lastOrNull()?.let { if (winner.id == rawRed.id) it.redHealth else it.blueHealth } ?: 85)) / 5).coerceIn(5, 20)
            nextFatigue[winner.id] = ((nextFatigue[winner.id] ?: 0) + addedFatigue).coerceAtMost(45)
            nextDamage[winner.id] = ((nextDamage[winner.id] ?: 0) + addedDmg).coerceAtMost(40)
        }

        val updatedMatchups = tourney.matchups.map { row ->
            when {
                row.id == m.id -> row.copy(
                    winnerId = winner.id, winnerName = winner.name, methodLabel = methodStr,
                    fatigueCarryRed = redFatigue, fatigueCarryBlue = blueFatigue
                )
                !isFinal && row.roundIndex == m.roundIndex + 1 && row.slotIndex == m.slotIndex / 2 -> {
                    if (m.slotIndex % 2 == 0) row.copy(redFighterId = winner.id, redFighterName = winner.name)
                    else row.copy(blueFighterId = winner.id, blueFighterName = winner.name)
                }
                else -> row
            }
        }

        val roundComplete = updatedMatchups.filter { it.roundIndex == m.roundIndex }.all { it.isComplete }
        val nextRoundIdx = if (!isFinal && roundComplete) m.roundIndex + 1 else tourney.currentRoundIndex

        // Queue next round bouts onto a future event card when the round finishes
        val addedEvents = mutableListOf<FightEvent>()
        if (!isFinal && roundComplete) {
            val nextPairs = updatedMatchups.filter { it.roundIndex == nextRoundIdx && it.isReady }
            if (nextPairs.isNotEmpty()) {
                val rLabel = nextPairs.first().roundLabel
                addedEvents += FightEvent(
                    id = DynastyEngine.uid("ev_gp"),
                    title = "${tourney.name} • $rLabel",
                    subtitle = "Grand Prix Auto-Seeded $rLabel Card",
                    discipline = disc.name,
                    week = state.promotion.week + if (tourney.isOneNight) 0 else 4,
                    venue = "Apex Grand Prix Arena",
                    city = state.promotion.headquarters,
                    arenaCapacity = 18_000,
                    broadcastTier = state.promotion.broadcastTier,
                    hype = 84,
                    marketingSpend = 0L,
                    completed = false,
                    bouts = nextPairs.mapIndexed { idx, p ->
                        Bout(
                            id = DynastyEngine.uid("bout"), divisionId = tourney.divisionId, discipline = disc.name,
                            redFighterId = p.redFighterId ?: "", blueFighterId = p.blueFighterId ?: "",
                            slot = if (idx == 0) BoutSlot.MAIN_EVENT.name else BoutSlot.CO_MAIN.name,
                            isTitleFight = rLabel == "FINAL", rounds = if (rLabel == "FINAL") disc.titleRounds else disc.standardRounds,
                            roundMinutes = disc.roundMinutes, gender = tourney.gender
                        )
                    }
                )
            }
        }

        val updatedTourney = tourney.copy(
            matchups = updatedMatchups,
            currentRoundIndex = nextRoundIdx,
            completed = isFinal,
            championId = if (isFinal) winner.id else null,
            championName = if (isFinal) winner.name else "",
            fighterFatigue = nextFatigue,
            fighterDamage = nextDamage
        )

        val updatedRoster = state.roster.map { f ->
            if (f.id == winner.id && isFinal) {
                f.copy(drawPower = (f.drawPower + 7).coerceAtMost(99), morale = 100, statusNote = "${tourney.name} Champion!")
            } else f
        }
        val prizeCost = if (isFinal) tourney.prizePool else 0L
        val nextTx = if (isFinal) {
            listOf(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "${tourney.name} Prize Pool (${winner.name})", "Purses", prizeCost, TransactionType.EXPENSE.name)) + state.finances.transactions
        } else state.finances.transactions
        val headlines = if (isFinal) {
            listOf(Headline(DynastyEngine.uid("hd"), state.promotion.week, "TOURNAMENT", "GRAND PRIX CHAMPION! ${winner.name} Wins ${tourney.name}", "Defeated ${if (winner.id == rawRed.id) rawBlue.name else rawRed.name} via $methodStr to claim ${DynastyEngine.formatMoneyShort(prizePoolLabel(tourney))}!", disc.name)) + state.media.headlines
        } else state.media.headlines

        val msg = if (isFinal) "CHAMPION: ${winner.name} wins ${tourney.name} (${DynastyEngine.formatMoneyShort(tourney.prizePool)} prize paid)!"
        else "${winner.name} advances via $methodStr!" + if (tourney.isOneNight) " (One-night fatigue applied)" else ""

        return state.copy(
            roster = updatedRoster,
            events = state.events + addedEvents,
            tournaments = state.tournaments.map { if (it.id == tourney.id) updatedTourney else it },
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - prizeCost,
                totalExpenses = state.finances.totalExpenses + prizeCost,
                purseExpenseTotal = state.finances.purseExpenseTotal + prizeCost,
                transactions = nextTx.take(60)
            ),
            media = state.media.copy(headlines = headlines.take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to msg
    }

    fun simulateCurrentRound(state: GameState, tournamentId: String, seed: Long = System.currentTimeMillis()): Pair<GameState, String> {
        var cur = state
        val t = cur.tournaments.firstOrNull { it.id == tournamentId } ?: return cur to "Tournament not found."
        val ready = t.matchups.filter { it.roundIndex == t.currentRoundIndex && it.isReady }
        if (ready.isEmpty()) return cur to "No ready bouts in current round."
        var lastMsg = ""
        ready.forEachIndexed { idx, m ->
            val (next, msg) = simulateMatchup(cur, tournamentId, m.id, seed + idx * 97L)
            cur = next; lastMsg = msg
        }
        return cur to "${ready.size} bouts simulated! $lastMsg"
    }

    fun simulateBashoDay(state: GameState, tournamentId: String, seed: Long = System.currentTimeMillis()): Pair<GameState, String> =
        SumoBashoEngine.simulateBashoDay(state, tournamentId, seed)

    private fun prizePoolLabel(t: Tournament) = t.prizePool

    private fun applyCarryOver(f: Fighter, fatigue: Int, damage: Int): Fighter {
        if (fatigue == 0 && damage == 0) return f
        val attr = f.attributes
        return f.copy(
            attributes = attr.copy(
                cardio = (attr.cardio - fatigue / 2).coerceAtLeast(48),
                chin = (attr.chin - damage / 3).coerceAtLeast(48),
                speed = (attr.speed - fatigue / 3).coerceAtLeast(48),
                striking = (attr.striking - damage / 4).coerceAtLeast(48)
            )
        )
    }

    private fun roundLabelFor(roundIndex: Int, totalRounds: Int): String = when (totalRounds - roundIndex) {
        1 -> "FINAL"
        2 -> "SF"
        3 -> "QF"
        else -> "R16"
    }

    private fun generateQualifierName(gender: String, used: MutableSet<String>, rng: Random): String {
        val mNames = listOf("Victor", "Tarek", "Bruno", "Dante", "Ryu", "Sven", "Gael", "Omar", "Nico", "Ivan", "Cole", "Koa")
        val fNames = listOf("Lina", "Maya", "Clara", "Rina", "Sasha", "Talia", "Nora", "Zara", "Jada", "Kira", "Mina", "Eva")
        val lasts = listOf("Santos", "Silva", "Kowalski", "Park", "Reyes", "Mendoza", "Volkov", "Bauer", "Ndiaye", "Rossi", "Sato", "Hogan")
        val pool = if (gender.equals("Women", true)) fNames else mNames
        var candidate: String
        do { candidate = "${pool.random(rng)} ${lasts.random(rng)}" } while (!used.add(candidate))
        return candidate
    }
}
