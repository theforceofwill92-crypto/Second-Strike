package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object FeederLeagueEngine {

    private val firstNames = listOf(
        "Mateo", "Kofi", "Darius", "Soren", "Kenji", "Rafael", "Lukas", "Tariq",
        "Diego", "Emil", "Yuki", "Ibrahim", "Owen", "Arjun", "Marek", "Zane",
        "Hector", "Bastian", "Kaito", "Malik", "Niko", "Andre", "Callum", "Renzo"
    )
    private val lastNames = listOf(
        "Navarro", "Mensah", "Holloway", "Lindqvist", "Takahashi", "Costa", "Novak", "Haddad",
        "Salazar", "Kovacs", "Watanabe", "Okafor", "Gallagher", "Rao", "Zieliński", "Cross",
        "Vega", "Brandt", "Sato", "Diallo", "Petrov", "Mendes", "Byrne", "Ferreira"
    )
    private val nicknames = listOf(
        "Young Gun", "Static", "Redline", "The Kid", "Iron Lung", "Viper",
        "Blitz", "Nightshift", "Sledge", "Mirage", "Cold Front", "Apex Jr."
    )
    private val nationalities = listOf(
        "USA", "Brazil", "Nigeria", "UK", "Japan", "Mexico", "Poland", "Sweden", "Ireland", "Canada", "Thailand", "France"
    )
    private val highlightsByDisc = mapOf(
        Discipline.MMA to listOf(
            "R1 flying knee KO (1:14)",
            "R2 rear-naked choke after 3 takedowns",
            "R1 left-hook walkoff KO (0:52)",
            "R2 ground-and-pound TKO stoppage"
        ),
        Discipline.BOXING to listOf(
            "R2 liver-shot knockdown KO",
            "R1 triple-jab right-hand starch",
            "R3 corner-trapped flurry TKO",
            "R1 counter uppercut flash KO (1:41)"
        ),
        Discipline.KICKBOXING to listOf(
            "R1 spinning back-kick KO (1:28)",
            "R2 brutal calf-kick TKO stoppage",
            "R1 switch head-kick flatline KO",
            "R3 clinch knee barrage TKO"
        ),
        Discipline.GRAPPLING to listOf(
            "Inside heel hook in 0:49",
            "Flying armbar tap in 1:22",
            "Back-take RNC after guard slice (2:05)",
            "D'Arce choke off front-headlock (1:47)"
        ),
        Discipline.WRESTLING to listOf(
            "10-0 Tech Fall via gut-wrench clinic (1:54)",
            "Blast double to instant Pinfall (1:18)",
            "Ankle-pick chain into 12-2 Tech Fall",
            "Mat return lift & cradle Fall (2:26)"
        )
    )

    const val DEV_PURSE = 15_000L

    fun ensureInitialized(state: GameState): GameState {
        if (state.feederLeague.prospects.isNotEmpty()) return state
        val month = state.feederLeague.monthNumber.coerceAtLeast(1)
        val rng = Random(state.promotion.week * 97L + 1337L)
        val prospects = generateSixProspects(state, month, rng)
        val logs = generateMonthlyBouts(prospects, month, rng)
        return state.copy(
            feederLeague = state.feederLeague.copy(
                monthNumber = month,
                prospects = prospects,
                recentBouts = logs
            )
        )
    }

    fun simulateFeederMonth(state: GameState, seed: Long = System.currentTimeMillis()): Pair<GameState, String> {
        val rng = Random(seed)
        val nextMonth = state.feederLeague.monthNumber + 1
        val stipend = 30_000L
        val newProspects = generateSixProspects(state, nextMonth, rng)
        val newBouts = generateMonthlyBouts(newProspects, nextMonth, rng)
        val headline = Headline(
            id = DynastyEngine.uid("hd"),
            week = state.promotion.week,
            category = "FEEDER",
            title = "Feeder Series Month $nextMonth: 6 Fresh Prospects Emerge",
            body = "Regional scouts logged ${newBouts.size} highlight finishes and awarded +${DynastyEngine.formatMoneyShort(stipend)} scouting stipend."
        )
        val updated = state.copy(
            feederLeague = state.feederLeague.copy(
                monthNumber = nextMonth,
                scoutingBudget = state.feederLeague.scoutingBudget + stipend,
                prospects = newProspects,
                recentBouts = (newBouts + state.feederLeague.recentBouts).take(16)
            ),
            media = state.media.copy(headlines = (listOf(headline) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to "Feeder Series Month $nextMonth simulated • 6 new prospects scoutable (+$30K budget)."
    }

    fun transferToScoutingBudget(state: GameState, amount: Long): Pair<GameState, String> {
        if (state.finances.cashBalance < amount) {
            return state to "Need ${DynastyEngine.formatMoneyShort(amount)} cash to fund scouting."
        }
        val tx = FinancialTransaction(
            DynastyEngine.uid("tx"), state.promotion.week,
            "Feeder Series Scouting Allocation", "Scouting", amount, TransactionType.EXPENSE.name
        )
        return state.copy(
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - amount,
                totalExpenses = state.finances.totalExpenses + amount,
                opsExpenseTotal = state.finances.opsExpenseTotal + amount,
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            feederLeague = state.feederLeague.copy(scoutingBudget = state.feederLeague.scoutingBudget + amount),
            savedAtMillis = System.currentTimeMillis()
        ) to "Transferred ${DynastyEngine.formatMoneyShort(amount)} to Scouting Budget."
    }

    fun scoutProspect(state: GameState, prospectId: String): Pair<GameState, String> {
        val prospect = state.feederLeague.prospects.firstOrNull { it.id == prospectId }
            ?: return state to "Prospect not found."
        if (prospect.scouted) return state to "${prospect.name} is already scouted."
        if (state.feederLeague.scoutingBudget < prospect.scoutCost) {
            return state to "Need ${DynastyEngine.formatMoneyShort(prospect.scoutCost)} in Scouting Budget."
        }
        val updatedProspects = state.feederLeague.prospects.map {
            if (it.id == prospectId) it.copy(scouted = true) else it
        }
        return state.copy(
            feederLeague = state.feederLeague.copy(
                scoutingBudget = state.feederLeague.scoutingBudget - prospect.scoutCost,
                prospects = updatedProspects
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "Scouted ${prospect.name}: Hidden ceiling POT ${prospect.hiddenPotentialCeiling} revealed!"
    }

    fun signDevelopmentContract(state: GameState, prospectId: String): Pair<GameState, String> {
        val prospect = state.feederLeague.prospects.firstOrNull { it.id == prospectId }
            ?: return state to "Prospect not found."
        if (prospect.signed) return state to "${prospect.name} is already signed."
        if (state.finances.cashBalance < DEV_PURSE) {
            return state to "Need $15K cash reserve for development signing."
        }

        val fighterId = DynastyEngine.uid("dev")
        val targetDiv = state.divisions.firstOrNull { it.id == prospect.divisionId }
            ?: CustomFighterLabEngine.resolveDivisionFor(state, prospect.disciplineEnum, prospect.weightClass)
        val power = ((prospect.striking * 0.65 + prospect.clinch * 0.35)).roundToInt().coerceIn(50, 95)
        val speed = ((prospect.striking * 0.4 + prospect.cardio * 0.4 + 14)).roundToInt().coerceIn(52, 95)
        val fightIq = ((prospect.heart * 0.35 + prospect.grappling * 0.35 + prospect.striking * 0.3)).roundToInt().coerceIn(50, 95)

        val wins = prospect.amateurRecord.substringBefore("-").toIntOrNull() ?: 5
        val newFighter = Fighter(
            id = fighterId,
            name = prospect.name,
            nickname = prospect.nickname,
            nationality = prospect.nationality,
            age = prospect.age,
            stance = if (prospect.striking % 2 == 0) "Orthodox" else "Southpaw",
            styleLabel = prospect.archetype,
            primaryDiscipline = prospect.discipline,
            secondaryDiscipline = null,
            divisionId = targetDiv.id,
            weightClass = prospect.weightClass,
            status = FighterStatus.ACTIVE.name,
            statusNote = "Dev Contract • POT ${prospect.hiddenPotentialCeiling}",
            ranking = (targetDiv.contenderIds.size + 1).coerceAtMost(15),
            isChampion = false,
            record = FighterRecord(wins, 0, 0, (wins * 0.6).roundToInt(), (wins * 0.25).roundToInt(), (wins * 0.15).roundToInt()),
            attributes = FighterAttributes(
                striking = prospect.striking,
                grappling = prospect.grappling,
                wrestling = prospect.wrestling,
                clinch = prospect.clinch,
                power = power,
                speed = speed,
                cardio = prospect.cardio,
                chin = prospect.chin,
                heart = prospect.heart,
                fightIq = fightIq,
                weightCutDifficulty = prospect.weightCutDifficulty
            ),
            drawPower = prospect.starPower,
            morale = 95,
            wear = 4,
            streak = wins.coerceAtMost(5),
            campQuality = 82,
            lastResultNote = "Feeder highlight: ${prospect.highlightFinish}",
            archetype = prospect.archetype,
            potentialCeiling = prospect.hiddenPotentialCeiling
        )
        val contract = Contract(
            id = DynastyEngine.uid("ct"),
            fighterId = fighterId,
            discipline = prospect.discipline,
            fightsRemaining = 5,
            totalFights = 5,
            showPurse = DEV_PURSE,
            winBonus = DEV_PURSE,
            ppvPointsPct = 0.0,
            exclusive = true,
            signedWeek = state.promotion.week,
            signingBonus = 0L,
            buyoutClause = 45_000L,
            sponsorSplitPct = 75,
            moraleImpactNote = "Feeder Series Development Deal ($15K/$15K)"
        )
        val updatedProspects = state.feederLeague.prospects.map {
            if (it.id == prospectId) it.copy(signed = true, scouted = true) else it
        }
        val headline = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "FEEDER",
            "Prospect Signed: ${prospect.name} Inked to \$15K/\$15K Dev Deal",
            "Feeder grade ${prospect.scoutingGrade} (${prospect.age} yo) joins ${targetDiv.shortName} straight from regional highlights.",
            prospect.discipline
        )
        return state.copy(
            roster = state.roster + newFighter,
            divisions = state.divisions.map {
                if (it.id == targetDiv.id) it.copy(contenderIds = (it.contenderIds + fighterId).distinct()) else it
            },
            contracts = state.contracts + contract,
            feederLeague = state.feederLeague.copy(prospects = updatedProspects),
            media = state.media.copy(headlines = (listOf(headline) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to "Signed ${prospect.name} to a \$15K/\$15K Development Contract!"
    }

    private fun generateSixProspects(state: GameState, month: Int, rng: Random): List<FeederProspect> {
        val discs = Discipline.entries
        val gradePool = listOf("A+", "A", "A-", "B+", "B", "B-", "C+", "C")
        val usedNames = mutableSetOf<String>()
        return (0 until 6).map { idx ->
            var candidateName: String
            do {
                candidateName = "${firstNames.random(rng)} ${lastNames.random(rng)}"
            } while (!usedNames.add(candidateName))

            val disc = discs[(month + idx) % discs.size]
            val arch = Archetype.entries.filter {
                when (disc) {
                    Discipline.BOXING -> it in listOf(Archetype.PRESSURE_BOXER, Archetype.COUNTER_STRIKER, Archetype.KNOCKOUT_ARTIST)
                    Discipline.KICKBOXING -> it in listOf(Archetype.DUTCH_KICKBOXER, Archetype.KNOCKOUT_ARTIST, Archetype.COUNTER_STRIKER)
                    Discipline.GRAPPLING -> it in listOf(Archetype.BJJ_WIZARD, Archetype.LEG_LOCK_SPECIALIST, Archetype.DAGESTANI_WRESTLER)
                    Discipline.WRESTLING -> it in listOf(Archetype.DAGESTANI_WRESTLER, Archetype.ALL_ROUNDER, Archetype.COUNTER_STRIKER)
                    Discipline.MMA -> true
                }
            }.random(rng)
            val div = state.divisions.filter { it.disciplineEnum == disc }.randomOrNull(rng) ?: state.divisions.first()
            val wClass = when {
                div.weightLimitLbs >= 220 -> "Heavyweight"
                div.weightLimitLbs >= 180 -> "Middleweight"
                div.weightLimitLbs >= 165 -> "Welterweight"
                div.weightLimitLbs >= 145 -> "Lightweight"
                else -> "Featherweight"
            }
            val grade = if (idx == 0) gradePool.take(2).random(rng) else gradePool.random(rng)
            val ceiling = when (grade) {
                "A+" -> rng.nextInt(92, 99)
                "A" -> rng.nextInt(88, 95)
                "A-" -> rng.nextInt(85, 92)
                "B+" -> rng.nextInt(82, 89)
                "B" -> rng.nextInt(78, 86)
                "B-" -> rng.nextInt(75, 83)
                else -> rng.nextInt(72, 80)
            }
            val base = (ceiling - rng.nextInt(14, 24)).coerceIn(56, 79)
            val strBoost = if (disc == Discipline.BOXING || disc == Discipline.KICKBOXING) 10 else if (disc == Discipline.GRAPPLING) -10 else 2
            val grpBoost = if (disc == Discipline.GRAPPLING) 15 else if (disc == Discipline.BOXING) -12 else 4
            val age = rng.nextInt(19, 25) // 19..24
            val scoutCost = when (grade) {
                "A+", "A" -> 25_000L
                "A-", "B+" -> 20_000L
                else -> 15_000L
            }
            FeederProspect(
                id = "fdr_m${month}_$idx",
                name = candidateName,
                nickname = nicknames.random(rng),
                nationality = nationalities.random(rng),
                age = age,
                discipline = disc.name,
                weightClass = wClass,
                divisionId = div.id,
                archetype = arch.label,
                scoutingGrade = grade,
                hiddenPotentialCeiling = ceiling,
                highlightFinish = highlightsByDisc[disc]?.random(rng) ?: "R1 stoppage win",
                amateurRecord = "${rng.nextInt(4, 10)}-0",
                striking = (base + strBoost + rng.nextInt(-4, 7)).coerceIn(48, 86),
                grappling = (base + grpBoost + rng.nextInt(-4, 7)).coerceIn(45, 86),
                wrestling = (base + (if (disc == Discipline.MMA || disc == Discipline.GRAPPLING) 5 else -6) + rng.nextInt(-3, 6)).coerceIn(45, 85),
                clinch = (base + rng.nextInt(-5, 7)).coerceIn(46, 84),
                cardio = (base + rng.nextInt(0, 10)).coerceIn(58, 88),
                chin = (base + rng.nextInt(0, 9)).coerceIn(58, 88),
                heart = (base + rng.nextInt(2, 11)).coerceIn(62, 90),
                starPower = (base - 6 + if (grade.startsWith("A")) 10 else 0).coerceIn(42, 82),
                weightCutDifficulty = rng.nextInt(25, 74),
                scoutCost = scoutCost
            )
        }
    }

    private fun generateMonthlyBouts(prospects: List<FeederProspect>, month: Int, rng: Random): List<FeederBoutLog> =
        prospects.take(3).map { p ->
            val foe = "${firstNames.random(rng)} ${lastNames.random(rng)}"
            val method = p.highlightFinish.substringAfter(" ").take(26)
            FeederBoutLog(
                id = DynastyEngine.uid("fbl"),
                monthNumber = month,
                winnerName = p.name,
                loserName = foe,
                discipline = p.discipline,
                method = method,
                highlight = p.highlightFinish
            )
        }
}
