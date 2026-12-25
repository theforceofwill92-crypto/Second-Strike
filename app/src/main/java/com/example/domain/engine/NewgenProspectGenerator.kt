package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Generates the annual 16-fighter AI Newgen Prospect Class across all 5 disciplines,
 * both genders, and underpopulated weight classes so every division thrives forever.
 */
object NewgenProspectGenerator {

    private val maleFirstNames = listOf(
        "Mateo", "Kofi", "Darius", "Soren", "Kenji", "Rafael", "Lukas", "Tariq",
        "Diego", "Emil", "Yuki", "Ibrahim", "Owen", "Arjun", "Marek", "Zane",
        "Hector", "Bastian", "Kaito", "Malik", "Niko", "Andre", "Callum", "Renzo",
        "Thiago", "Roman", "Enzo", "Declan", "Samir", "Toma", "Jaxon", "Caleb",
        "Nikolai", "Gabriel", "Ismael", "Viktor", "Rohan", "Haruto", "Dante", "Elias"
    )
    private val femaleFirstNames = listOf(
        "Elena", "Sofia", "Amina", "Nadia", "Mei-Ling", "Camila", "Freya", "Tessa",
        "Hana", "Aisha", "Anong", "Chloe", "Yui", "Bianca", "Maya", "Katya",
        "Leila", "Zoe", "Valeria", "Sora", "Kira", "Ines", "Astrid", "Mila",
        "Beatriz", "Rina", "Noor", "Chiara", "Paloma", "Esme", "Talia", "Daria",
        "Keiko", "Samira", "Giselle", "Lucia", "Hanna", "Siena", "Zara", "Naomi"
    )
    private val lastNames = listOf(
        "Navarro", "Mensah", "Holloway", "Lindqvist", "Takahashi", "Costa", "Novak", "Haddad",
        "Salazar", "Kovacs", "Watanabe", "Okafor", "Gallagher", "Rao", "Zielinski", "Cross",
        "Vega", "Brandt", "Sato", "Diallo", "Petrov", "Mendes", "Byrne", "Ferreira",
        "Volkov", "Reyes", "Bauer", "Morales", "Tanaka", "Bello", "Silva", "Khoury",
        "Alvarez", "Moreau", "Rossi", "Sokolov", "Park", "Ibrahimov", "Diaz", "Mercer"
    )
    private val nicknames = listOf(
        "Young Gun", "Prodigy", "Redline", "Blitz", "Mirage", "Cold Front",
        "Iron Will", "Flashpoint", "Tempest", "Viper", "Sledge", "Daybreak",
        "Phenom", "Outlaw", "Zero Hour", "Wildcard", "Razor", "Thunder"
    )
    private val nationalities = listOf(
        "USA", "Brazil", "Nigeria", "UK", "Japan", "Mexico", "Poland", "Sweden",
        "Ireland", "Canada", "Thailand", "France", "Dagestan", "Australia", "Germany", "South Korea", "Georgia", "Spain"
    )
    private val gymsByDiscipline = mapOf(
        Discipline.MMA to listOf(
            "American Top Team", "City Kickboxing", "Kings MMA", "Xtreme Couture",
            "SBG Ireland", "Sanford MMA", "Chute Boxe", "Evolve MMA"
        ),
        Discipline.BOXING to listOf(
            "Kronk Gym", "Wild Card Boxing", "Matchroom Lab", "Canelo Team",
            "Ingle Gym", "Ohashi Boxing", "Mayweather Boxing Club", "Gleason's Gym"
        ),
        Discipline.KICKBOXING to listOf(
            "Mike's Gym", "Hemmers Gym", "K-1 Tokyo Dojo", "Tiger Muay Thai",
            "Fairtex Training Center", "SB Gym Utrecht", "Petchyindee Academy", "Bang Muay Thai"
        ),
        Discipline.GRAPPLING to listOf(
            "New Wave Jiu-Jitsu", "B-Team Jiu-Jitsu", "Atos HQ", "Alliance SP",
            "10th Planet HQ", "Checkmat Santos", "Renzo Gracie Academy", "Art of Jiu-Jitsu"
        ),
        Discipline.WRESTLING to listOf(
            "Penn State RTC", "Iowa Freestyle RTC", "Dagestan Mountain Wrestling", "Oklahoma State WC",
            "Vladikavkaz Mat Club", "Ohio RTC", "Nippon Sport Science WC", "Spartak Wrestling Club"
        ),
        Discipline.BARE_KNUCKLE to listOf("Kronk Boxing Gym", "Chute Boxe", "Amsterdam Kickboxing Club", "American Top Team"),
        Discipline.SUMO to listOf("Ryogoku Heyas", "City Kickboxing", "Iowa Freestyle RTC"),
        Discipline.COMBAT_SAMBO to listOf("Dagestan Mountain Wrestling", "Sambo-70 Moscow", "Khabarovsk Kurtka Club")
    )

    const val ANNUAL_NEWGEN_COUNT = 16

    fun generateAnnualClass(
        state: GameState,
        newYear: Int,
        existingRoster: List<Fighter>,
        rng: Random
    ): Pair<List<Fighter>, List<NewgenProspectSummary>> {
        val usedNames = existingRoster.map { it.name }.toMutableSet()
        val discs = Discipline.entries // All 8 disciplines
        val extraDiscIdx = newYear % discs.size

        // Build 16 discipline slots guaranteeing every discipline receives 2 prospects each year
        val discSlots = mutableListOf<Discipline>()
        discs.forEach { disc ->
            repeat(2) { discSlots += disc }
        }
        discSlots.shuffle(rng)
        if (extraDiscIdx < 0) discSlots += discs.first()

        // Track active fighter counts per division so thinner weight classes are prioritized first
        val divPopulation = state.divisions.associate { div ->
            div.id to existingRoster.count { it.divisionId == div.id && it.statusEnum != FighterStatus.RETIRED }
        }.toMutableMap()

        val fighters = mutableListOf<Fighter>()
        val summaries = mutableListOf<NewgenProspectSummary>()

        discSlots.forEachIndexed { idx, disc ->
            val targetGender = if (idx % 2 == 0) "Men" else "Women"
            val discDivs = state.divisions.filter { it.disciplineEnum == disc }.ifEmpty { state.divisions }
            val genderDivs = discDivs.filter { it.gender.equals(targetGender, ignoreCase = true) }
                .ifEmpty { discDivs }

            // Bias toward the least populated weight class within matching discipline & gender
            val div = genderDivs
                .shuffled(rng)
                .minByOrNull { divPopulation[it.id] ?: 0 }
                ?: discDivs.random(rng)
            divPopulation[div.id] = (divPopulation[div.id] ?: 0) + 1

            val gender = div.gender
            val fPool = if (gender.equals("Women", ignoreCase = true)) femaleFirstNames else maleFirstNames
            var name: String
            var guard = 0
            do {
                name = "${fPool.random(rng)} ${lastNames.random(rng)}"
                guard++
            } while (!usedNames.add(name) && guard < 120)
            if (guard >= 120) name = "${fPool.random(rng)} ${lastNames.random(rng)}-$newYear"

            val age = rng.nextInt(20, 24) // 20 to 23 years old
            val nationality = nationalities.random(rng)
            val gym = gymsByDiscipline[disc]?.random(rng) ?: "Global Combat Lab"
            val nickname = nicknames.random(rng)
            val arch = pickArchetype(disc, rng)
            val weightClass = FeederLeagueEngine.weightClassLabelFor(div)

            // Hidden potential ceiling rolled with occasional generational prospect
            val tierRoll = rng.nextInt(100)
            val (ceiling, hiddenTier) = when {
                tierRoll >= 92 -> rng.nextInt(93, 99) to "GENERATIONAL"
                tierRoll >= 74 -> rng.nextInt(88, 94) to "BLUE-CHIP"
                tierRoll >= 38 -> rng.nextInt(82, 89) to "HIGH-UPSIDE"
                else -> rng.nextInt(76, 83) to "DEVELOPMENTAL"
            }

            val base = (ceiling - rng.nextInt(14, 23)).coerceIn(58, 79)
            val strBoost = when (disc) {
                Discipline.BOXING, Discipline.KICKBOXING, Discipline.BARE_KNUCKLE -> 9
                Discipline.GRAPPLING, Discipline.WRESTLING, Discipline.SUMO -> -9
                Discipline.MMA, Discipline.COMBAT_SAMBO -> 3
            }
            val grpBoost = when (disc) {
                Discipline.GRAPPLING, Discipline.COMBAT_SAMBO -> 12
                Discipline.BOXING, Discipline.BARE_KNUCKLE -> -12
                Discipline.KICKBOXING -> -6
                Discipline.MMA -> 3
                Discipline.WRESTLING, Discipline.SUMO -> 5
            }
            val wreBoost = when (disc) {
                Discipline.WRESTLING, Discipline.SUMO -> 15
                Discipline.COMBAT_SAMBO -> 11
                Discipline.MMA, Discipline.GRAPPLING -> 5
                Discipline.BOXING, Discipline.KICKBOXING, Discipline.BARE_KNUCKLE -> -7
            }
            val cliBoost = if (disc in listOf(Discipline.WRESTLING, Discipline.KICKBOXING, Discipline.SUMO, Discipline.BARE_KNUCKLE, Discipline.COMBAT_SAMBO)) 7 else 0

            val striking = (base + strBoost + rng.nextInt(-3, 6)).coerceIn(48, 86)
            val grappling = (base + grpBoost + rng.nextInt(-3, 6)).coerceIn(46, 86)
            val wrestling = (base + wreBoost + rng.nextInt(-3, 6)).coerceIn(46, 88)
            val clinch = (base + cliBoost + rng.nextInt(-3, 6)).coerceIn(48, 86)
            val cardio = (base + rng.nextInt(1, 9)).coerceIn(60, 88)
            val chin = (base + rng.nextInt(1, 8)).coerceIn(60, 88)
            val heart = (base + rng.nextInt(2, 10)).coerceIn(64, 90)
            val power = ((striking * 0.65) + (clinch * 0.35)).roundToInt().coerceIn(52, 90)
            val speed = ((striking * 0.42) + (cardio * 0.40) + 14).roundToInt().coerceIn(56, 92)
            val fightIq = ((heart * 0.35) + (grappling * 0.32) + (striking * 0.33)).roundToInt().coerceIn(54, 88)
            val starPower = (base - 8 + rng.nextInt(0, 11) + if (hiddenTier == "GENERATIONAL") 6 else 0).coerceIn(40, 82)
            val wins = rng.nextInt(3, 9)
            val losses = if (rng.nextDouble() < 0.72) 0 else 1

            val fighterId = "ng_${newYear}_${idx}_${DynastyEngine.uid("f")}"
            val fighter = Fighter(
                id = fighterId,
                name = name,
                nickname = nickname,
                nationality = nationality,
                age = age,
                stance = if (rng.nextInt(100) < 28) "Southpaw" else "Orthodox",
                styleLabel = arch.label,
                primaryDiscipline = disc.name,
                secondaryDiscipline = null,
                divisionId = div.id,
                weightClass = weightClass,
                status = FighterStatus.FREE_AGENT.name,
                statusNote = "Year $newYear Newgen • $gym",
                ranking = 0,
                isChampion = false,
                record = FighterRecord(
                    wins = wins,
                    losses = losses,
                    draws = 0,
                    koWins = (wins * 0.50).roundToInt(),
                    subWins = (wins * 0.25).roundToInt(),
                    decWins = (wins - (wins * 0.50).roundToInt() - (wins * 0.25).roundToInt()).coerceAtLeast(0)
                ),
                attributes = FighterAttributes(
                    striking = striking,
                    grappling = grappling,
                    wrestling = wrestling,
                    clinch = clinch,
                    power = power,
                    speed = speed,
                    cardio = cardio,
                    chin = chin,
                    heart = heart,
                    fightIq = fightIq,
                    weightCutDifficulty = rng.nextInt(24, 68)
                ),
                drawPower = starPower,
                morale = 86,
                wear = rng.nextInt(2, 9),
                streak = if (losses == 0) wins.coerceAtMost(5) else 1,
                campQuality = rng.nextInt(76, 92),
                lastResultNote = "Top amateur standout out of $gym",
                archetype = arch.label,
                potentialCeiling = ceiling,
                peakStarPower = starPower,
                gender = gender,
                gymAffiliation = gym,
                bodyWeightLbs = if (disc == Discipline.SUMO) rng.nextInt(325, 435) else 0
            )
            fighters += fighter
            summaries += NewgenProspectSummary(
                fighterId = fighter.id,
                name = fighter.name,
                nickname = fighter.nickname,
                age = fighter.age,
                gender = fighter.gender,
                discipline = fighter.primaryDiscipline,
                weightClass = fighter.weightClass,
                divisionId = fighter.divisionId,
                nationality = fighter.nationality,
                gymAffiliation = gym,
                archetype = fighter.archetype,
                overall = fighter.overall,
                hiddenPotentialTier = "HIDDEN"
            )
        }
        return fighters to summaries
    }

    private fun pickArchetype(disc: Discipline, rng: Random): Archetype = Archetype.entries.filter {
        when (disc) {
            Discipline.BOXING, Discipline.BARE_KNUCKLE -> it in listOf(Archetype.PRESSURE_BOXER, Archetype.COUNTER_STRIKER, Archetype.KNOCKOUT_ARTIST)
            Discipline.KICKBOXING -> it in listOf(Archetype.DUTCH_KICKBOXER, Archetype.KNOCKOUT_ARTIST, Archetype.COUNTER_STRIKER)
            Discipline.GRAPPLING -> it in listOf(Archetype.BJJ_WIZARD, Archetype.LEG_LOCK_SPECIALIST, Archetype.DAGESTANI_WRESTLER)
            Discipline.WRESTLING, Discipline.SUMO -> it in listOf(Archetype.DAGESTANI_WRESTLER, Archetype.ALL_ROUNDER, Archetype.COUNTER_STRIKER)
            Discipline.COMBAT_SAMBO -> it in listOf(Archetype.DAGESTANI_WRESTLER, Archetype.LEG_LOCK_SPECIALIST, Archetype.ALL_ROUNDER)
            Discipline.MMA -> true
        }
    }.random(rng)
}
