package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Prompt 18: Gym Alliances, Training Camp Buffs & Teammate Matchmaking Politics.
 * Manages 8 iconic fighting camps, specialty stat buffs, 2-loss camp switches,
 * teammate booking refusal / Split Bonus (+50% purse) / betrayal storylines,
 * contract demand modifiers, early prospect scouting, and star-cut holdouts.
 */
object GymPoliticsEngine {

    private const val GOODWILL_COST = 35_000L
    private const val PROSPECT_SCOUT_COST = 20_000L

    fun buildDefaultGyms(): List<GymCamp> = listOf(
        GymCamp("gym_dagestan", "Dagestan Mountain Wrestling", "DMW", "Makhachkala, RU", Discipline.COMBAT_SAMBO.name, "+4 Wrestling & +4 Cardio", GymStatBuffs(wrestling = 4, cardio = 4), 72),
        GymCamp("gym_att", "American Top Team", "ATT", "Coconut Creek, FL", Discipline.MMA.name, "+3 Striking, +3 Grappling & +2 IQ", GymStatBuffs(striking = 3, grappling = 3, fightIq = 2), 70),
        GymCamp("gym_kronk", "Kronk Boxing Gym", "KRNK", "Detroit, MI", Discipline.BOXING.name, "+4 Striking & +4 Chin", GymStatBuffs(striking = 4, chin = 4), 68),
        GymCamp("gym_amsterdam", "Amsterdam Kickboxing Club", "AMS", "Amsterdam, NL", Discipline.KICKBOXING.name, "+4 Striking & +4 Chin", GymStatBuffs(striking = 4, chin = 4), 66),
        GymCamp("gym_newwave", "New Wave Jiu-Jitsu", "NWJJ", "Austin, TX", Discipline.GRAPPLING.name, "+4 Grappling & +3 Fight IQ", GymStatBuffs(grappling = 4, fightIq = 3), 68),
        GymCamp("gym_iowa", "Iowa Freestyle RTC", "IOWA", "Iowa City, IA", Discipline.WRESTLING.name, "+4 Wrestling & +4 Cardio", GymStatBuffs(wrestling = 4, cardio = 4), 70),
        GymCamp("gym_chuteboxe", "Chute Boxe", "CBX", "Curitiba, BR", Discipline.MMA.name, "+4 Power, +3 Clinch & +2 Heart", GymStatBuffs(power = 4, clinch = 3, heart = 2), 67),
        GymCamp("gym_ckb", "City Kickboxing", "CKB", "Auckland, NZ", Discipline.KICKBOXING.name, "+3 Striking, +3 Speed & +3 IQ", GymStatBuffs(striking = 3, speed = 3, fightIq = 3), 71)
    )

    fun ensureGymsInitialized(state: GameState): GameState {
        val defaults = buildDefaultGyms()
        val existingById = state.gyms.associateBy { it.id }
        val gyms = defaults.map { def -> existingById[def.id] ?: def }
        val gymNames = gyms.map { it.name }.toSet()

        val updatedRoster = state.roster.map { f ->
            val currentMatch = gyms.firstOrNull { g ->
                f.gymAffiliation.equals(g.name, true) || f.gymAffiliation.contains(g.shortCode, true)
            }
            if (currentMatch != null && f.gymAffiliation in gymNames) f
            else {
                val target = currentMatch ?: assignDefaultGymFor(f, gyms)
                applyBuffs(f.copy(gymAffiliation = target.name), target.buffs, applyDelta = f.gymAffiliation.isBlank())
            }
        }

        val updatedGyms = gyms.map { g ->
            val campFighters = updatedRoster.filter { it.gymAffiliation == g.name && it.statusEnum != FighterStatus.RETIRED }
            val star = campFighters.maxByOrNull { it.starPower + if (it.isChampion) 25 else 0 }
            g.copy(starFighterId = star?.id)
        }

        if (state.gyms.size == updatedGyms.size && state.roster == updatedRoster && state.gyms.all { old -> updatedGyms.any { it.id == old.id && it.starFighterId == old.starFighterId } }) {
            return state
        }
        return state.copy(roster = updatedRoster, gyms = updatedGyms)
    }

    private fun assignDefaultGymFor(f: Fighter, gyms: List<GymCamp>): GymCamp {
        val byId = gyms.associateBy { it.id }
        val raw = f.gymAffiliation.lowercase()
        val nat = f.nationality.lowercase()
        return when {
            f.disciplineEnum == Discipline.COMBAT_SAMBO || "dagestan" in raw || "russia" in nat || "georgia" in nat || "kazakhstan" in nat || "ukraine" in nat ->
                byId.getValue("gym_dagestan")
            f.disciplineEnum == Discipline.WRESTLING || "iowa" in raw || "penn" in raw ->
                byId.getValue("gym_iowa")
            f.disciplineEnum == Discipline.GRAPPLING || "jiu-jitsu" in raw || "atos" in raw || "new wave" in raw ->
                byId.getValue("gym_newwave")
            f.disciplineEnum == Discipline.BOXING || f.disciplineEnum == Discipline.BARE_KNUCKLE || "kronk" in raw ->
                if (f.id.hashCode() % 3 == 0) byId.getValue("gym_chuteboxe") else byId.getValue("gym_kronk")
            f.disciplineEnum == Discipline.KICKBOXING || "amsterdam" in raw || "hemmers" in raw || "mike's" in raw ->
                if (f.id.hashCode() % 2 == 0) byId.getValue("gym_amsterdam") else byId.getValue("gym_ckb")
            f.disciplineEnum == Discipline.SUMO || "japan" in nat || "samoa" in nat || "australia" in nat || "new zealand" in nat ->
                byId.getValue("gym_ckb")
            "brazil" in nat || "chute" in raw -> byId.getValue("gym_chuteboxe")
            else -> if (kotlin.math.abs(f.id.hashCode()) % 2 == 0) byId.getValue("gym_att") else byId.getValue("gym_ckb")
        }
    }

    fun areTeammates(state: GameState, redId: String, blueId: String): Boolean {
        val r = state.roster.firstOrNull { it.id == redId } ?: return false
        val b = state.roster.firstOrNull { it.id == blueId } ?: return false
        return r.gymAffiliation.isNotBlank() && r.gymAffiliation.equals(b.gymAffiliation, ignoreCase = true)
    }

    fun teammateSplitBonusAmount(state: GameState, redId: String, blueId: String): Long {
        val rPurse = state.contracts.firstOrNull { it.fighterId == redId }?.showPurse ?: 60_000L
        val bPurse = state.contracts.firstOrNull { it.fighterId == blueId }?.showPurse ?: 60_000L
        return ((rPurse + bPurse) * 0.50).toLong()
    }

    fun applyTeammateBookingResolution(
        state: GameState,
        redId: String,
        blueId: String,
        resolution: TeammateBookingResolution
    ): Pair<GameState, String> {
        val ensured = ensureGymsInitialized(state)
        if (!areTeammates(ensured, redId, blueId)) return ensured to ""
        val red = ensured.roster.first { it.id == redId }
        val blue = ensured.roster.first { it.id == blueId }
        val gym = ensured.gyms.firstOrNull { it.name.equals(red.gymAffiliation, true) } ?: return ensured to ""

        return when (resolution) {
            TeammateBookingResolution.NONE -> ensured to "REFUSED: ${red.name} & ${blue.name} train at ${gym.name}. Pay Split Bonus (+50%) or trigger Betrayal!"
            TeammateBookingResolution.SPLIT_BONUS -> {
                val bonus = teammateSplitBonusAmount(ensured, redId, blueId)
                if (ensured.finances.cashBalance < bonus) return ensured to "Need ${DynastyEngine.formatMoneyShort(bonus)} for Teammate Split Bonus."
                val tx = FinancialTransaction(DynastyEngine.uid("tx"), ensured.promotion.week, "Teammate Split Bonus (${gym.shortCode}): ${red.name} vs ${blue.name}", "Purses", bonus, TransactionType.EXPENSE.name)
                ensured.copy(
                    finances = ensured.finances.copy(
                        cashBalance = ensured.finances.cashBalance - bonus,
                        totalExpenses = ensured.finances.totalExpenses + bonus,
                        purseExpenseTotal = ensured.finances.purseExpenseTotal + bonus,
                        transactions = (listOf(tx) + ensured.finances.transactions).take(60)
                    ),
                    gyms = ensured.gyms.map { if (it.id == gym.id) it.copy(relationship = (it.relationship + 4).coerceAtMost(100), lastIncidentNote = "Paid ${DynastyEngine.formatMoneyShort(bonus)} Split Bonus") else it }
                ) to "Paid ${DynastyEngine.formatMoneyShort(bonus)} Split Bonus to ${gym.shortCode}!"
            }
            TeammateBookingResolution.BETRAYAL -> {
                val newRiv = Rivalry(
                    id = DynastyEngine.uid("riv"), fighterAId = redId, fighterBId = blueId,
                    discipline = red.primaryDiscipline, heat = 92,
                    tagline = "CAMP BETRAYAL: ${gym.name} splits down the middle!"
                )
                val hd = Headline(DynastyEngine.uid("hd"), ensured.promotion.week, "DRAMA", "BETRAYAL AT ${gym.name.uppercase()}! ${red.name} vs ${blue.name}", "Former training partners forced to collide without a Split Bonus. Camp relationship plunged -15!", red.primaryDiscipline)
                ensured.copy(
                    roster = ensured.roster.map {
                        when (it.id) {
                            redId -> it.copy(rivals = (it.rivals + blueId).distinct(), morale = (it.morale - 10).coerceAtLeast(25))
                            blueId -> it.copy(rivals = (it.rivals + redId).distinct(), morale = (it.morale - 10).coerceAtLeast(25))
                            else -> it
                        }
                    },
                    media = ensured.media.copy(
                        rivalries = listOf(newRiv) + ensured.media.rivalries,
                        headlines = (listOf(hd) + ensured.media.headlines).take(30)
                    ),
                    gyms = ensured.gyms.map { if (it.id == gym.id) it.copy(relationship = (it.relationship - 15).coerceAtLeast(0), lastIncidentNote = "Betrayal storyline: ${red.name} vs ${blue.name}") else it }
                ) to "Camp Betrayal sparked! Rivalry heat 92, ${gym.shortCode} relationship -15."
            }
        }
    }

    /** Fighters who lose 2+ fights in a row can switch camps and receive the new gym's specialty buffs. */
    fun switchFighterCamp(state: GameState, fighterId: String, newGymId: String): Pair<GameState, String> {
        val ensured = ensureGymsInitialized(state)
        val f = ensured.roster.firstOrNull { it.id == fighterId } ?: return ensured to "Fighter not found."
        if (f.streak > -2) return ensured to "${f.name} must lose 2 fights in a row before switching camps."
        val target = ensured.gyms.firstOrNull { it.id == newGymId } ?: return ensured to "Camp not found."
        if (f.gymAffiliation.equals(target.name, true)) return ensured to "${f.name} already trains at ${target.name}."

        val updatedFighter = applyBuffs(
            f.copy(gymAffiliation = target.name, morale = (f.morale + 12).coerceAtMost(100), statusNote = "Switched to ${target.name} (${target.specialtyLabel})"),
            target.buffs, applyDelta = true
        )
        val hd = Headline(DynastyEngine.uid("hd"), ensured.promotion.week, "CAMP", "CAMP SWITCH: ${f.name} Joins ${target.name}", "After a tough skid, \"${f.nickname}\" chases a fresh start with ${target.specialtyLabel} bonuses.", f.primaryDiscipline)
        return ensured.copy(
            roster = ensured.roster.map { if (it.id == fighterId) updatedFighter else it },
            gyms = ensured.gyms.map { g ->
                when {
                    g.name.equals(f.gymAffiliation, true) -> g.copy(relationship = (g.relationship - 5).coerceAtLeast(0), lastIncidentNote = "${f.name} departed camp")
                    g.id == target.id -> g.copy(relationship = (g.relationship + 5).coerceAtMost(100), lastIncidentNote = "Recruited ${f.name}")
                    else -> g
                }
            },
            media = ensured.media.copy(headlines = (listOf(hd) + ensured.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to "${f.name} switched to ${target.name} (${target.specialtyLabel})!"
    }

    /** Cutting a gym's star upsets the camp and pushes teammates into holdouts or trade demands. */
    fun onFighterReleased(state: GameState, released: Fighter): GameState {
        val ensured = ensureGymsInitialized(state)
        val gym = ensured.gyms.firstOrNull { it.name.equals(released.gymAffiliation, true) } ?: return ensured
        val isStar = released.isChampion || released.starPower >= 80 || released.ranking in 1..3 || gym.starFighterId == released.id
        if (!isStar) return ensured

        val nextRoster = ensured.roster.map { f ->
            if (f.id != released.id && f.gymAffiliation.equals(gym.name, true) && f.statusEnum == FighterStatus.ACTIVE) {
                f.copy(morale = (f.morale - 18).coerceAtLeast(20), statusNote = "Holdout risk — angry over ${released.name} cut")
            } else f
        }
        val hd = Headline(DynastyEngine.uid("hd"), ensured.promotion.week, "HOLDOUT", "${gym.name.uppercase()} OUTRAGED! Teammates Protest ${released.name} Cut", "Camp relationship plunged -22! Fighters at ${gym.shortCode} are threatening holdouts and trade demands.", released.primaryDiscipline)
        return ensured.copy(
            roster = nextRoster,
            gyms = ensured.gyms.map { if (it.id == gym.id) it.copy(relationship = (it.relationship - 22).coerceAtLeast(0), lastIncidentNote = "Outraged over cutting star ${released.name}") else it },
            media = ensured.media.copy(headlines = (listOf(hd) + ensured.media.headlines).take(30))
        )
    }

    fun investGoodwill(state: GameState, gymId: String): Pair<GameState, String> {
        val ensured = ensureGymsInitialized(state)
        val gym = ensured.gyms.firstOrNull { it.id == gymId } ?: return ensured to "Gym not found."
        if (ensured.finances.cashBalance < GOODWILL_COST) return ensured to "Need ${DynastyEngine.formatMoneyShort(GOODWILL_COST)} to sponsor camp."
        val tx = FinancialTransaction(DynastyEngine.uid("tx"), ensured.promotion.week, "Camp Partnership Grant: ${gym.name}", "Operations", GOODWILL_COST, TransactionType.EXPENSE.name)
        return ensured.copy(
            finances = ensured.finances.copy(
                cashBalance = ensured.finances.cashBalance - GOODWILL_COST,
                totalExpenses = ensured.finances.totalExpenses + GOODWILL_COST,
                opsExpenseTotal = ensured.finances.opsExpenseTotal + GOODWILL_COST,
                transactions = (listOf(tx) + ensured.finances.transactions).take(60)
            ),
            gyms = ensured.gyms.map { if (it.id == gymId) it.copy(relationship = (it.relationship + 12).coerceAtMost(100), lastIncidentNote = "Received $35K camp sponsorship (+12)") else it },
            savedAtMillis = System.currentTimeMillis()
        ) to "${gym.name} relationship +12! (-$35K)"
    }

    fun scoutEarlyProspect(state: GameState, gymId: String, seed: Long = System.currentTimeMillis()): Pair<GameState, String> {
        val ensured = ensureGymsInitialized(state)
        val gym = ensured.gyms.firstOrNull { it.id == gymId } ?: return ensured to "Gym not found."
        if (!gym.canScoutProspect) return ensured to "Need relationship ≥ 70 with ${gym.name} for early prospect access."
        if (ensured.finances.cashBalance < PROSPECT_SCOUT_COST) return ensured to "Need ${DynastyEngine.formatMoneyShort(PROSPECT_SCOUT_COST)} to sign prospect."

        val rng = Random(seed)
        val disc = Discipline.entries.firstOrNull { it.name == gym.disciplineFocus } ?: Discipline.MMA
        val div = ensured.divisions.firstOrNull { it.discipline == disc.name } ?: ensured.divisions.first()
        val fId = DynastyEngine.uid("gymp")
        val firstNames = listOf("Kamil", "Mateo", "Lucas", "Ren", "Taro", "Darius", "Igor", "Noah", "Elena", "Sofia", "Amina", "Yui")
        val lastNames = listOf("Volkov", "Silva", "Kowalski", "Sato", "Haddad", "Novak", "Mendes", "Costa", "Park", "Cross")
        val name = "${firstNames.random(rng)} ${lastNames.random(rng)}"
        val base = rng.nextInt(70, 79)
        val raw = Fighter(
            id = fId, name = name, nickname = "${gym.shortCode} Prodigy", nationality = gym.location.substringAfterLast(", "),
            age = rng.nextInt(20, 23), stance = if (rng.nextBoolean()) "Orthodox" else "Southpaw",
            styleLabel = Archetype.ALL_ROUNDER.label, primaryDiscipline = disc.name, secondaryDiscipline = null,
            divisionId = div.id, weightClass = FeederLeagueEngine.weightClassLabelFor(div),
            status = FighterStatus.ACTIVE.name, statusNote = "Early access amateur prospect (${gym.shortCode})",
            ranking = 0, isChampion = false, record = FighterRecord(rng.nextInt(4, 8), 0, 0, 3, 2, 1),
            attributes = FighterAttributes(base, base, base, base, base, base + 2, base + 3, base, base + 4, base + 1, rng.nextInt(28, 56)),
            drawPower = rng.nextInt(54, 68), morale = 94, wear = 2, streak = 4, campQuality = 90,
            archetype = Archetype.ALL_ROUNDER.label, potentialCeiling = rng.nextInt(86, 95),
            peakStarPower = 66, gender = div.gender, gymAffiliation = gym.name,
            bodyWeightLbs = if (disc == Discipline.SUMO) rng.nextInt(330, 420) else 0
        )
        val buffed = applyBuffs(raw, gym.buffs, applyDelta = true)
        val contract = Contract(DynastyEngine.uid("ct"), fId, disc.name, 4, 4, 25_000L, 25_000L, 0.0, true, ensured.promotion.week, 10_000L, 75_000L, 70, "Early Camp Prospect")
        val tx = FinancialTransaction(DynastyEngine.uid("tx"), ensured.promotion.week, "Early Prospect Sign (${gym.shortCode}): $name", "Purses", PROSPECT_SCOUT_COST, TransactionType.EXPENSE.name)
        return ensured.copy(
            roster = ensured.roster + buffed,
            contracts = ensured.contracts + contract,
            finances = ensured.finances.copy(
                cashBalance = ensured.finances.cashBalance - PROSPECT_SCOUT_COST,
                totalExpenses = ensured.finances.totalExpenses + PROSPECT_SCOUT_COST,
                transactions = (listOf(tx) + ensured.finances.transactions).take(60)
            ),
            gyms = ensured.gyms.map { if (it.id == gymId) it.copy(relationship = (it.relationship + 3).coerceAtMost(100), lastIncidentNote = "Promoted prospect $name") else it },
            savedAtMillis = System.currentTimeMillis()
        ) to "Signed ${gym.shortCode} amateur prospect $name (${buffed.overall} OVR • ${gym.specialtyLabel})!"
    }

    fun contractDemandMultiplier(state: GameState, fighter: Fighter): Double {
        val gym = state.gyms.firstOrNull { it.name.equals(fighter.gymAffiliation, true) } ?: return 1.0
        return (1.0 + gym.contractDiscountPct / 100.0).coerceIn(0.82, 1.22)
    }

    private fun applyBuffs(f: Fighter, b: GymStatBuffs, applyDelta: Boolean): Fighter {
        if (!applyDelta) return f
        val a = f.attributes
        return f.copy(
            attributes = a.copy(
                striking = (a.striking + b.striking).coerceIn(48, 99),
                grappling = (a.grappling + b.grappling).coerceIn(48, 99),
                wrestling = (a.wrestling + b.wrestling).coerceIn(48, 99),
                clinch = (a.clinch + b.clinch).coerceIn(48, 99),
                power = (a.power + b.power).coerceIn(48, 99),
                speed = (a.speed + b.speed).coerceIn(48, 99),
                cardio = (a.cardio + b.cardio).coerceIn(48, 99),
                chin = (a.chin + b.chin).coerceIn(48, 99),
                heart = (a.heart + b.heart).coerceIn(48, 99),
                fightIq = (a.fightIq + b.fightIq).coerceIn(48, 99)
            )
        )
    }
}
