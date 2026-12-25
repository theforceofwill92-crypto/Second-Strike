package com.example.domain.data

import com.example.domain.model.*

/**
 * Prompt 22: Seeds 12 unique fighters across BARE_KNUCKLE (2M, 2W), SUMO (4 Openweight),
 * and COMBAT_SAMBO (2M, 2W linked to Eastern European gyms) with divisions, rivalries,
 * contracts, and inaugural events.
 */
object NewDisciplinesRosterPack {

    private fun f(
        id: String, name: String, nick: String, nat: String, age: Int, stance: String,
        arch: Archetype, disc: Discipline, divId: String, wc: String, gender: String,
        rank: Int, champ: Boolean, wins: Int, losses: Int, ko: Int, sub: Int, dec: Int,
        str: Int, grp: Int, wre: Int, cli: Int, pow: Int, spd: Int, crd: Int, chn: Int, hrt: Int, iq: Int, cut: Int,
        star: Int, mor: Int, wear: Int, stk: Int, gym: String, bodyWeight: Int = 0, rivals: List<String> = emptyList()
    ) = Fighter(
        id = id, name = name, nickname = nick, nationality = nat, age = age, stance = stance,
        styleLabel = arch.label, primaryDiscipline = disc.name, secondaryDiscipline = null,
        divisionId = divId, weightClass = wc, status = FighterStatus.ACTIVE.name,
        ranking = rank, isChampion = champ,
        record = FighterRecord(wins, losses, 0, ko, sub, dec),
        attributes = FighterAttributes(str, grp, wre, cli, pow, spd, crd, chn, hrt, iq, cut),
        drawPower = star, morale = mor, wear = wear, streak = stk, campQuality = 88,
        archetype = arch.label, rivals = rivals, gender = gender, gymAffiliation = gym,
        bodyWeightLbs = bodyWeight, peakStarPower = star, careerTitleDefenses = if (champ) 2 else 0
    )

    fun buildDivisions(): List<Division> = listOf(
        Division("div_bk_hw", "Men's Bare-Knuckle HW", "BK HW", Discipline.BARE_KNUCKLE.name, 265, "bk-hw-01", null, 2, listOf("bk-hw-02"), "Men"),
        Division("div_wbk_bw", "Women's Bare-Knuckle BW", "WBK BW", Discipline.BARE_KNUCKLE.name, 135, "wbk-bw-01", null, 1, listOf("wbk-bw-02"), "Women"),
        Division("div_sumo_ow", "Grand Sumo Openweight", "SUMO OW", Discipline.SUMO.name, 420, "sumo-01", null, 3, listOf("sumo-02", "sumo-03", "sumo-04"), "Men"),
        Division("div_sambo_lw", "Men's Combat Sambo LW", "SMB LW", Discipline.COMBAT_SAMBO.name, 155, "smb-lw-01", null, 2, listOf("smb-lw-02"), "Men"),
        Division("div_wsambo_bw", "Women's Combat Sambo BW", "WSMB BW", Discipline.COMBAT_SAMBO.name, 135, "wsmb-bw-01", null, 1, listOf("wsmb-bw-02"), "Women")
    )

    fun buildRoster(): List<Fighter> = listOf(
        // 4 BARE-KNUCKLE (2 Men, 2 Women)
        f("bk-hw-01", "Derrick Boone", "Iron Knuckle", "USA", 31, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.BARE_KNUCKLE, "div_bk_hw", "Heavyweight", "Men", 0, true, 12, 1, 10, 0, 2, 92, 52, 55, 86, 96, 82, 84, 92, 95, 81, 35, 87, 92, 14, 7, "Kronk Boxing Gym", 242, listOf("bk-hw-02")),
        f("bk-hw-02", "Tommy Ward", "Belfast Bruiser", "Ireland", 29, "Southpaw", Archetype.PRESSURE_BOXER, Discipline.BARE_KNUCKLE, "div_bk_hw", "Heavyweight", "Men", 1, false, 9, 1, 7, 0, 2, 89, 50, 56, 88, 91, 84, 86, 90, 96, 83, 38, 82, 89, 12, 5, "Kronk Boxing Gym", 236, listOf("bk-hw-01")),
        f("wbk-bw-01", "Roxy Mendez", "Red Tape", "Mexico", 27, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.BARE_KNUCKLE, "div_wbk_bw", "Bantamweight", "Women", 0, true, 10, 0, 8, 0, 2, 91, 54, 58, 87, 89, 89, 90, 88, 95, 84, 42, 85, 93, 9, 10, "Chute Boxe", 135, listOf("wbk-bw-02")),
        f("wbk-bw-02", "Freya Brennan", "Brass Knuckles", "UK", 28, "Southpaw", Archetype.KNOCKOUT_ARTIST, Discipline.BARE_KNUCKLE, "div_wbk_bw", "Bantamweight", "Women", 1, false, 8, 1, 6, 0, 2, 88, 52, 54, 84, 86, 88, 87, 86, 93, 82, 40, 79, 87, 10, 4, "Amsterdam Kickboxing Club", 134, listOf("wbk-bw-01")),

        // 4 SUMO (Openweight with realistic body mass)
        f("sumo-01", "Kento Terunofuji", "Iron Mountain", "Japan", 30, "Migi-Yotsu", Archetype.ALL_ROUNDER, Discipline.SUMO, "div_sumo_ow", "Openweight", "Men", 0, true, 48, 9, 0, 26, 22, 60, 72, 96, 97, 94, 72, 82, 88, 96, 92, 10, 91, 94, 15, 9, "City Kickboxing", 392, listOf("sumo-02")),
        f("sumo-02", "Batu Ganbaatar", "Steppe Storm", "Mongolia", 27, "Hidari-Yotsu", Archetype.DAGESTANI_WRESTLER, Discipline.SUMO, "div_sumo_ow", "Openweight", "Men", 1, false, 41, 10, 0, 22, 19, 62, 74, 94, 95, 92, 78, 85, 86, 95, 90, 10, 86, 90, 11, 6, "Iowa Freestyle RTC", 362, listOf("sumo-01")),
        f("sumo-03", "Riku Takahashi", "Clay Bull", "Japan", 25, "Tsukioshi", Archetype.PRESSURE_BOXER, Discipline.SUMO, "div_sumo_ow", "Openweight", "Men", 2, false, 34, 11, 0, 18, 16, 65, 68, 91, 93, 95, 74, 80, 89, 93, 86, 10, 80, 88, 9, 4, "City Kickboxing", 418, listOf("sumo-04")),
        f("sumo-04", "Tamatoa Vaai", "Pacific Anchor", "Samoa", 28, "Migi-Yotsu", Archetype.KNOCKOUT_ARTIST, Discipline.SUMO, "div_sumo_ow", "Openweight", "Men", 3, false, 31, 12, 0, 15, 16, 64, 66, 90, 92, 96, 70, 78, 90, 91, 84, 10, 78, 86, 10, 3, "American Top Team", 435, listOf("sumo-03")),

        // 4 COMBAT SAMBO (2 Men, 2 Women linked to Eastern European gyms)
        f("smb-lw-01", "Magomed Nurmagov", "Mountain Eagle", "Russia", 26, "Orthodox", Archetype.DAGESTANI_WRESTLER, Discipline.COMBAT_SAMBO, "div_sambo_lw", "Lightweight", "Men", 0, true, 21, 0, 8, 9, 4, 85, 94, 96, 93, 86, 89, 95, 88, 96, 94, 52, 90, 94, 8, 11, "Dagestan Mountain Wrestling", 155, listOf("smb-lw-02")),
        f("smb-lw-02", "Timur Khasanov", "Kurtka Storm", "Kazakhstan", 25, "Southpaw", Archetype.ALL_ROUNDER, Discipline.COMBAT_SAMBO, "div_sambo_lw", "Lightweight", "Men", 1, false, 18, 2, 7, 8, 3, 86, 90, 92, 90, 84, 90, 92, 85, 93, 90, 48, 82, 89, 7, 6, "Dagestan Mountain Wrestling", 155, listOf("smb-lw-01")),
        f("wsmb-bw-01", "Daria Sokolova", "Red Jacket", "Ukraine", 25, "Orthodox", Archetype.LEG_LOCK_SPECIALIST, Discipline.COMBAT_SAMBO, "div_wsambo_bw", "Bantamweight", "Women", 0, true, 16, 1, 5, 9, 2, 82, 93, 92, 89, 80, 91, 93, 84, 94, 92, 36, 84, 92, 6, 8, "Dagestan Mountain Wrestling", 135, listOf("wsmb-bw-02")),
        f("wsmb-bw-02", "Nino Kvaratskhelia", "Georgian Throw", "Georgia", 24, "Southpaw", Archetype.DAGESTANI_WRESTLER, Discipline.COMBAT_SAMBO, "div_wsambo_bw", "Bantamweight", "Women", 1, false, 14, 1, 4, 7, 3, 80, 91, 93, 91, 79, 89, 91, 83, 92, 89, 34, 78, 90, 6, 5, "Dagestan Mountain Wrestling", 135, listOf("wsmb-bw-01"))
    )

    fun buildRivalries(): List<Rivalry> = listOf(
        Rivalry("riv_bk_hw", "bk-hw-01", "bk-hw-02", Discipline.BARE_KNUCKLE.name, 92, "Iron Knuckle vs. Belfast Bruiser: 0oz War"),
        Rivalry("riv_sumo_ow", "sumo-01", "sumo-02", Discipline.SUMO.name, 95, "Yokozuna Clash on the Clay Dohyo"),
        Rivalry("riv_sambo_lw", "smb-lw-01", "smb-lw-02", Discipline.COMBAT_SAMBO.name, 90, "Mountain Eagle vs. Kurtka Storm")
    )

    fun buildContracts(fighters: List<Fighter>): List<Contract> = fighters.mapIndexed { idx, f ->
        val show = (((if (f.isChampion) 170_000L else 95_000L) + f.starPower * 650L) / 5_000L) * 5_000L
        Contract(
            id = "ct_${f.id}", fighterId = f.id, discipline = f.primaryDiscipline,
            fightsRemaining = 3 + (idx % 2), totalFights = 4, showPurse = show,
            winBonus = ((show * 0.5) / 5_000L).toLong() * 5_000L,
            ppvPointsPct = if (f.isChampion) 1.0 else 0.0, exclusive = false, signedWeek = -2,
            signingBonus = show / 2, buyoutClause = show * 3, sponsorSplitPct = if (f.isChampion) 75 else 65
        )
    }

    fun buildInitialEvent(): FightEvent = FightEvent(
        id = "ev_new_disc_1",
        title = "Global Ruleset Showcase",
        subtitle = "Mixed-Rules • Bare-Knuckle, Grand Sumo & Combat Sambo",
        discipline = Discipline.BARE_KNUCKLE.name,
        week = 7,
        venue = "Saitama Dome",
        city = "Tokyo, JP",
        arenaCapacity = 36_000,
        broadcastTier = BroadcastTier.STREAMING.name,
        hype = 84,
        marketingSpend = 60_000L,
        completed = false,
        eventType = EventType.INTERNATIONAL_STADIUM.name,
        siteFee = 450_000L,
        isMixedRules = true,
        bouts = listOf(
            Bout("b_nd_1", "div_bk_hw", Discipline.BARE_KNUCKLE.name, "bk-hw-01", "bk-hw-02", BoutSlot.MAIN_EVENT.name, true, 7, 2, gender = "Men"),
            Bout("b_nd_2", "div_sumo_ow", Discipline.SUMO.name, "sumo-01", "sumo-02", BoutSlot.CO_MAIN.name, true, 1, 1, gender = "Men"),
            Bout("b_nd_3", "div_sambo_lw", Discipline.COMBAT_SAMBO.name, "smb-lw-01", "smb-lw-02", BoutSlot.MAIN_CARD.name, true, 2, 5, gender = "Men"),
            Bout("b_nd_4", "div_wbk_bw", Discipline.BARE_KNUCKLE.name, "wbk-bw-01", "wbk-bw-02", BoutSlot.MAIN_CARD.name, true, 7, 2, gender = "Women")
        )
    )

    fun ensureNewDisciplinesRoster(state: GameState): GameState {
        val divIds = state.divisions.map { it.id }.toSet()
        val fIds = state.roster.map { it.id }.toSet()
        val cIds = state.contracts.map { it.fighterId }.toSet()
        val rIds = state.media.rivalries.map { it.id }.toSet()
        val missDivs = buildDivisions().filter { it.id !in divIds }
        val missFighters = buildRoster().filter { it.id !in fIds }
        val missContracts = buildContracts(missFighters).filter { it.fighterId !in cIds }
        val missRivs = buildRivalries().filter { it.id !in rIds }
        val hasEv = state.events.any { it.id == "ev_new_disc_1" }
        if (missDivs.isEmpty() && missFighters.isEmpty() && missContracts.isEmpty() && missRivs.isEmpty() && hasEv) return state
        return state.copy(
            divisions = state.divisions + missDivs,
            roster = state.roster + missFighters,
            contracts = state.contracts + missContracts,
            events = if (hasEv) state.events else state.events + buildInitialEvent(),
            media = state.media.copy(rivalries = state.media.rivalries + missRivs),
            schemaVersion = maxOf(state.schemaVersion, 6)
        )
    }
}
