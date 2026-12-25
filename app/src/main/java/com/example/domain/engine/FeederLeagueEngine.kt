package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object FeederLeagueEngine {

    private val maleFirstNames = listOf(
        "Mateo", "Kofi", "Darius", "Soren", "Kenji", "Rafael", "Lukas", "Tariq",
        "Diego", "Emil", "Yuki", "Ibrahim", "Owen", "Arjun", "Marek", "Zane",
        "Hector", "Bastian", "Kaito", "Malik", "Niko", "Andre", "Callum", "Renzo"
    )
    private val femaleFirstNames = listOf(
        "Elena", "Sofia", "Amina", "Nadia", "Mei-Ling", "Camila", "Freya", "Tessa",
        "Hana", "Aisha", "Anong", "Chloe", "Yui", "Bianca", "Maya", "Katya",
        "Leila", "Zoe", "Valeria", "Sora", "Kira", "Ines", "Astrid", "Mila"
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
        ),
        Discipline.BARE_KNUCKLE to listOf(
            "R1 0oz uppercut KO in the pocket (0:58)",
            "R2 Doctor Stoppage via orbital cut",
            "R3 dirty-boxing clinch barrage TKO",
            "R1 bare-knuckle left-hook flatline"
        ),
        Discipline.SUMO to listOf(
            "Instant tachiai oshidashi push-out",
            "Dramatic tawara-edge uwatenage throw",
            "Belt-grip yorikiri force-out win",
            "Quick hatakikomi slap-down touch-down"
        ),
        Discipline.COMBAT_SAMBO to listOf(
            "High-amplitude kurtka throw Total Victory",
            "R1 standing kneebar submission tap (1:34)",
            "Hip toss to ground-strike TKO (2:12)",
            "Sambo collar-tie straight-ankle lock"
        )
    )

    fun hasHighlightPoolFor(discipline: Discipline): Boolean =
        !highlightsByDisc[discipline].isNullOrEmpty()

    const val DEV_PURSE = 15_000L
    const val FREE_AGENT_SCOUT_COST = 25_000L

    fun ensureInitialized(state: GameState): GameState {
        if (state.feederLeague.prospects.isNotEmpty()) return state
        val month = state.feederLeague.monthNumber.coerceAtLeast(1)
        val rng = Random(state.promotion.week * 97L + 1337L)
        val prospects = generateSixProspects(state, month, rng)
        val logs = generateMonthlyBouts(prospects, month, rng)
        return state.copy(
            feederLeague = state.feederLeague.copy(monthNumber = month, prospects = prospects, recentBouts = logs)
        )
    }

    fun simulateFeederMonth(state: GameState, seed: Long = System.currentTimeMillis()): Pair<GameState, String> {
        val rng = Random(seed)
        val nextMonth = state.feederLeague.monthNumber + 1
        val stipend = 30_000L
        val newProspects = generateSixProspects(state, nextMonth, rng)
        val newBouts = generateMonthlyBouts(newProspects, nextMonth, rng)
        val headline = Headline(
            id = DynastyEngine.uid("hd"), week = state.promotion.week, category = "FEEDER",
            title = "Feeder Series Month $nextMonth: 6 Fresh Prospects Emerge",
            body = "Regional scouts spanned all 5 disciplines, both genders, and multiple weight classes (+${DynastyEngine.formatMoneyShort(stipend)} stipend)."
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
        return updated to "Feeder Series Month $nextMonth simulated • 6 prospects across all disciplines & genders."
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
        val prospect = state.feederLeague.prospects.firstOrNull { it.id == prospectId } ?: return state to "Prospect not found."
        if (prospect.scouted) return state to "${prospect.name} is already scouted."
        if (state.feederLeague.scoutingBudget < prospect.scoutCost) {
            return state to "Need ${DynastyEngine.formatMoneyShort(prospect.scoutCost)} in Scouting Budget."
        }
        return state.copy(
            feederLeague = state.feederLeague.copy(
                scoutingBudget = state.feederLeague.scoutingBudget - prospect.scoutCost,
                prospects = state.feederLeague.prospects.map { if (it.id == prospectId) it.copy(scouted = true) else it }
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "Scouted ${prospect.name}: Hidden ceiling POT ${prospect.hiddenPotentialCeiling} revealed!"
    }

    fun signDevelopmentContract(state: GameState, prospectId: String): Pair<GameState, String> {
        val prospect = state.feederLeague.prospects.firstOrNull { it.id == prospectId } ?: return state to "Prospect not found."
        if (prospect.signed) return state to "${prospect.name} is already signed."
        if (state.finances.cashBalance < DEV_PURSE) return state to "Need $15K cash reserve for development signing."

        val fighterId = DynastyEngine.uid("dev")
        val targetDiv = state.divisions.firstOrNull { it.id == prospect.divisionId }
            ?: state.divisions.firstOrNull { it.discipline == prospect.discipline && it.gender.equals(prospect.gender, true) }
            ?: CustomFighterLabEngine.resolveDivisionFor(state, prospect.disciplineEnum, prospect.weightClass)
        val newFighter = buildFighterFromStats(
            id = fighterId, name = prospect.name, nickname = prospect.nickname, nationality = prospect.nationality,
            age = prospect.age, disc = prospect.disciplineEnum, div = targetDiv, weightClass = prospect.weightClass,
            gender = prospect.gender, archetype = prospect.archetype,
            wins = prospect.amateurRecord.substringBefore("-").toIntOrNull() ?: 5,
            losses = 0, status = FighterStatus.ACTIVE,
            note = "Dev Contract • POT ${prospect.hiddenPotentialCeiling}",
            lastResult = "Feeder highlight: ${prospect.highlightFinish}",
            striking = prospect.striking, grappling = prospect.grappling, wrestling = prospect.wrestling,
            clinch = prospect.clinch, cardio = prospect.cardio, chin = prospect.chin, heart = prospect.heart,
            starPower = prospect.starPower, weightCut = prospect.weightCutDifficulty, potential = prospect.hiddenPotentialCeiling
        )
        val contract = Contract(
            id = DynastyEngine.uid("ct"), fighterId = fighterId, discipline = prospect.discipline,
            fightsRemaining = 5, totalFights = 5, showPurse = DEV_PURSE, winBonus = DEV_PURSE,
            ppvPointsPct = 0.0, exclusive = true, signedWeek = state.promotion.week,
            signingBonus = 0L, buyoutClause = 45_000L, sponsorSplitPct = 75,
            moraleImpactNote = "Feeder Series Development Deal ($15K/$15K)"
        )
        val headline = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "FEEDER",
            "Prospect Signed: ${prospect.name} (${prospect.gender}) Inked to \$15K/\$15K Deal",
            "Feeder grade ${prospect.scoutingGrade} joins ${targetDiv.shortName} straight from regional highlights.",
            prospect.discipline
        )
        return state.copy(
            roster = state.roster + newFighter,
            divisions = state.divisions.map { if (it.id == targetDiv.id) it.copy(contenderIds = (it.contenderIds + fighterId).distinct()) else it },
            contracts = state.contracts + contract,
            feederLeague = state.feederLeague.copy(prospects = state.feederLeague.prospects.map { if (it.id == prospectId) it.copy(signed = true, scouted = true) else it }),
            media = state.media.copy(headlines = (listOf(headline) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to "Signed ${prospect.name} (${targetDiv.shortName}) to a \$15K/\$15K Development Contract!"
    }

    /**
     * Generates 3 new signable free agents across all disciplines, weight classes & genders
     * (honoring the active filter when provided). Used when the Free Agent pool runs dry.
     */
    fun scoutFreeAgents(
        state: GameState,
        disciplineFilter: String = "ALL",
        genderFilter: String = "ALL",
        count: Int = 3,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, String> {
        if (state.finances.cashBalance < FREE_AGENT_SCOUT_COST) {
            return state to "Need ${DynastyEngine.formatMoneyShort(FREE_AGENT_SCOUT_COST)} cash to scout new free agents."
        }
        val rng = Random(seed)
        val eligibleDivs = state.divisions.filter {
            (disciplineFilter == "ALL" || it.discipline == disciplineFilter) &&
                (genderFilter == "ALL" || it.gender.equals(genderFilter, ignoreCase = true))
        }.ifEmpty { state.divisions }

        val existingNames = state.roster.map { it.name }.toMutableSet()
        val created = (0 until count).map { idx ->
            val div = eligibleDivs[(idx + rng.nextInt(eligibleDivs.size)) % eligibleDivs.size]
            val disc = div.disciplineEnum
            val gender = div.gender
            val fPool = if (gender.equals("Women", true)) femaleFirstNames else maleFirstNames
            var name: String
            do { name = "${fPool.random(rng)} ${lastNames.random(rng)}" } while (!existingNames.add(name))
            val arch = pickArchetypeFor(disc, rng)
            val wc = weightClassLabelFor(div)
            val base = rng.nextInt(70, 86)
            val strBoost = when (disc) {
                Discipline.BOXING, Discipline.KICKBOXING, Discipline.BARE_KNUCKLE -> 8
                Discipline.GRAPPLING, Discipline.WRESTLING, Discipline.SUMO -> -10
                Discipline.MMA, Discipline.COMBAT_SAMBO -> 2
            }
            val grpBoost = when (disc) {
                Discipline.GRAPPLING, Discipline.COMBAT_SAMBO -> 13
                Discipline.BOXING, Discipline.BARE_KNUCKLE -> -12
                Discipline.KICKBOXING -> -6
                Discipline.MMA, Discipline.WRESTLING, Discipline.SUMO -> 4
            }
            val wreBoost = when (disc) {
                Discipline.WRESTLING, Discipline.SUMO -> 15
                Discipline.COMBAT_SAMBO -> 11
                Discipline.MMA, Discipline.GRAPPLING -> 4
                Discipline.BOXING, Discipline.KICKBOXING, Discipline.BARE_KNUCKLE -> -8
            }
            buildFighterFromStats(
                id = DynastyEngine.uid("fa"), name = name, nickname = nicknames.random(rng),
                nationality = nationalities.random(rng), age = rng.nextInt(22, 32), disc = disc, div = div,
                weightClass = wc, gender = gender, archetype = arch.label,
                wins = rng.nextInt(6, 18), losses = rng.nextInt(0, 5), status = FighterStatus.FREE_AGENT,
                note = "Scouted Free Agent • Ready to negotiate",
                lastResult = highlightsByDisc[disc]?.random(rng) ?: "Highlight finish",
                striking = (base + strBoost).coerceIn(50, 92), grappling = (base + grpBoost).coerceIn(48, 93),
                wrestling = (base + wreBoost).coerceIn(48, 94), clinch = (base + rng.nextInt(-3, 8)).coerceIn(50, 91),
                cardio = (base + rng.nextInt(0, 10)).coerceIn(60, 93), chin = (base + rng.nextInt(0, 9)).coerceIn(60, 92),
                heart = (base + rng.nextInt(2, 10)).coerceIn(65, 94), starPower = (base - 4 + rng.nextInt(0, 12)).coerceIn(48, 86),
                weightCut = rng.nextInt(26, 72), potential = (base + rng.nextInt(4, 12)).coerceIn(76, 95)
            )
        }
        val tx = FinancialTransaction(
            DynastyEngine.uid("tx"), state.promotion.week,
            "Global Free Agent Scouting ($count Athletes)", "Scouting", FREE_AGENT_SCOUT_COST, TransactionType.EXPENSE.name
        )
        val hd = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "MARKET",
            "Scouts Uncover $count New Free Agents",
            created.joinToString { "${it.name} (${it.disciplineEnum.shortCode} ${it.weightClass})" } + " are now open for contract talks."
        )
        return state.copy(
            roster = state.roster + created,
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - FREE_AGENT_SCOUT_COST,
                totalExpenses = state.finances.totalExpenses + FREE_AGENT_SCOUT_COST,
                opsExpenseTotal = state.finances.opsExpenseTotal + FREE_AGENT_SCOUT_COST,
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            media = state.media.copy(headlines = (listOf(hd) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to "Scouted $count new free agents into the market (-$25K)!"
    }

    internal fun weightClassLabelFor(div: Division): String {
        val raw = div.shortName.substringAfterLast(" ")
        return when (raw) {
            "HW" -> "Heavyweight"; "LHW" -> "Light Heavyweight"; "MW" -> "Middleweight"
            "WW" -> "Welterweight"; "LW" -> "Lightweight"; "FW" -> "Featherweight"
            "BW" -> "Bantamweight"; "FLW" -> "Flyweight"; "SW" -> "Strawweight"
            "OW" -> "Openweight"; "185" -> "-185 lbs"; "155" -> "-155 lbs"
            "213" -> "213 lbs"; "163" -> "163 lbs"; "136" -> "136 lbs"
            else -> raw
        }
    }

    private fun pickArchetypeFor(disc: Discipline, rng: Random): Archetype = Archetype.entries.filter {
        when (disc) {
            Discipline.BOXING, Discipline.BARE_KNUCKLE -> it in listOf(Archetype.PRESSURE_BOXER, Archetype.COUNTER_STRIKER, Archetype.KNOCKOUT_ARTIST)
            Discipline.KICKBOXING -> it in listOf(Archetype.DUTCH_KICKBOXER, Archetype.KNOCKOUT_ARTIST, Archetype.COUNTER_STRIKER)
            Discipline.GRAPPLING -> it in listOf(Archetype.BJJ_WIZARD, Archetype.LEG_LOCK_SPECIALIST, Archetype.DAGESTANI_WRESTLER)
            Discipline.WRESTLING, Discipline.SUMO -> it in listOf(Archetype.DAGESTANI_WRESTLER, Archetype.ALL_ROUNDER, Archetype.COUNTER_STRIKER)
            Discipline.COMBAT_SAMBO -> it in listOf(Archetype.DAGESTANI_WRESTLER, Archetype.LEG_LOCK_SPECIALIST, Archetype.ALL_ROUNDER)
            Discipline.MMA -> true
        }
    }.random(rng)

    private fun generateSixProspects(state: GameState, month: Int, rng: Random): List<FeederProspect> {
        val discs = Discipline.entries.shuffled(rng)
        val gradePool = listOf("A+", "A", "A-", "B+", "B", "B-", "C+", "C")
        val usedNames = mutableSetOf<String>()
        return (0 until 8).map { idx ->
            // Guarantees all 8 disciplines represented each month
            val disc = discs[idx % discs.size]
            val discDivs = state.divisions.filter { it.disciplineEnum == disc }.ifEmpty { state.divisions }
            val wantWomen = idx % 2 == 1
            val div = discDivs.filter { it.gender.equals(if (wantWomen) "Women" else "Men", true) }.randomOrNull(rng)
                ?: discDivs.random(rng)
            val gender = div.gender
            val fPool = if (gender.equals("Women", true)) femaleFirstNames else maleFirstNames
            var candidateName: String
            do { candidateName = "${fPool.random(rng)} ${lastNames.random(rng)}" } while (!usedNames.add(candidateName))

            val arch = pickArchetypeFor(disc, rng)
            val wClass = weightClassLabelFor(div)
            val grade = if (idx == 0) gradePool.take(2).random(rng) else gradePool.random(rng)
            val ceiling = when (grade) {
                "A+" -> rng.nextInt(92, 99); "A" -> rng.nextInt(88, 95); "A-" -> rng.nextInt(85, 92)
                "B+" -> rng.nextInt(82, 89); "B" -> rng.nextInt(78, 86); "B-" -> rng.nextInt(75, 83)
                else -> rng.nextInt(72, 80)
            }
            val base = (ceiling - rng.nextInt(14, 24)).coerceIn(56, 79)
            val strBoost = when (disc) {
                Discipline.BOXING, Discipline.KICKBOXING, Discipline.BARE_KNUCKLE -> 10
                Discipline.GRAPPLING, Discipline.WRESTLING, Discipline.SUMO -> -10
                Discipline.MMA, Discipline.COMBAT_SAMBO -> 2
            }
            val grpBoost = when (disc) {
                Discipline.GRAPPLING, Discipline.COMBAT_SAMBO -> 15
                Discipline.BOXING, Discipline.BARE_KNUCKLE -> -12
                Discipline.KICKBOXING -> -5
                Discipline.MMA, Discipline.WRESTLING, Discipline.SUMO -> 4
            }
            val wreBoost = when (disc) {
                Discipline.WRESTLING, Discipline.SUMO -> 15
                Discipline.COMBAT_SAMBO -> 11
                Discipline.MMA, Discipline.GRAPPLING -> 5
                Discipline.BOXING, Discipline.KICKBOXING, Discipline.BARE_KNUCKLE -> -6
            }
            val cliBoost = when (disc) {
                Discipline.WRESTLING, Discipline.SUMO, Discipline.BARE_KNUCKLE, Discipline.COMBAT_SAMBO, Discipline.KICKBOXING -> 9
                Discipline.MMA, Discipline.BOXING, Discipline.GRAPPLING -> 0
            }
            val scoutCost = when (grade) { "A+", "A" -> 25_000L; "A-", "B+" -> 20_000L; else -> 15_000L }
            FeederProspect(
                id = "fdr_m${month}_$idx", name = candidateName, nickname = nicknames.random(rng),
                nationality = nationalities.random(rng), age = rng.nextInt(19, 25),
                discipline = disc.name, weightClass = wClass, divisionId = div.id, gender = gender,
                archetype = arch.label, scoutingGrade = grade, hiddenPotentialCeiling = ceiling,
                highlightFinish = highlightsByDisc[disc]?.random(rng) ?: "R1 stoppage win",
                amateurRecord = "${rng.nextInt(4, 10)}-0",
                striking = (base + strBoost + rng.nextInt(-4, 7)).coerceIn(48, 86),
                grappling = (base + grpBoost + rng.nextInt(-4, 7)).coerceIn(45, 86),
                wrestling = (base + wreBoost + rng.nextInt(-3, 6)).coerceIn(45, 88),
                clinch = (base + cliBoost + rng.nextInt(-5, 7)).coerceIn(46, 86),
                cardio = (base + rng.nextInt(0, 10)).coerceIn(58, 88),
                chin = (base + rng.nextInt(0, 9)).coerceIn(58, 88),
                heart = (base + rng.nextInt(2, 11)).coerceIn(62, 90),
                starPower = (base - 6 + if (grade.startsWith("A")) 10 else 0).coerceIn(42, 82),
                weightCutDifficulty = rng.nextInt(25, 74), scoutCost = scoutCost
            )
        }
    }

    private fun buildFighterFromStats(
        id: String, name: String, nickname: String, nationality: String, age: Int,
        disc: Discipline, div: Division, weightClass: String, gender: String, archetype: String,
        wins: Int, losses: Int, status: FighterStatus, note: String, lastResult: String,
        striking: Int, grappling: Int, wrestling: Int, clinch: Int, cardio: Int, chin: Int,
        heart: Int, starPower: Int, weightCut: Int, potential: Int
    ): Fighter {
        val power = ((striking * 0.65 + clinch * 0.35)).roundToInt().coerceIn(50, 95)
        val speed = ((striking * 0.4 + cardio * 0.4 + 14)).roundToInt().coerceIn(52, 95)
        val fightIq = ((heart * 0.35 + grappling * 0.35 + striking * 0.3)).roundToInt().coerceIn(50, 95)
        return Fighter(
            id = id, name = name, nickname = nickname, nationality = nationality, age = age,
            stance = if (striking % 2 == 0) "Orthodox" else "Southpaw", styleLabel = archetype,
            primaryDiscipline = disc.name, secondaryDiscipline = null, divisionId = div.id,
            weightClass = weightClass, status = status.name, statusNote = note,
            ranking = if (status == FighterStatus.FREE_AGENT) 0 else (div.contenderIds.size + 1).coerceAtMost(15),
            isChampion = false,
            record = FighterRecord(wins, losses, 0, (wins * 0.55).roundToInt(), (wins * 0.25).roundToInt(), (wins * 0.20).roundToInt()),
            attributes = FighterAttributes(striking, grappling, wrestling, clinch, power, speed, cardio, chin, heart, fightIq, weightCut),
            drawPower = starPower, morale = if (status == FighterStatus.FREE_AGENT) 84 else 95,
            wear = if (status == FighterStatus.FREE_AGENT) 8 else 4, streak = wins.coerceAtMost(5),
            campQuality = 82, lastResultNote = lastResult, archetype = archetype,
            potentialCeiling = potential, peakStarPower = starPower, gender = gender
        )
    }

    private fun generateMonthlyBouts(prospects: List<FeederProspect>, month: Int, rng: Random): List<FeederBoutLog> =
        prospects.take(3).map { p ->
            val fPool = if (p.gender.equals("Women", true)) femaleFirstNames else maleFirstNames
            val foe = "${fPool.random(rng)} ${lastNames.random(rng)}"
            FeederBoutLog(
                id = DynastyEngine.uid("fbl"), monthNumber = month, winnerName = p.name, loserName = foe,
                discipline = p.discipline, method = p.highlightFinish.substringAfter(" ").take(26), highlight = p.highlightFinish
            )
        }
}
