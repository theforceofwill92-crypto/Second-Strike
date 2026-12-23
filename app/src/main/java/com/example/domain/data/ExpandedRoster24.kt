package com.example.domain.data

import com.example.domain.model.*

/**
 * Prompt 13 expansion: 11 new divisions (8 Women's across MMA/Boxing/Kickboxing/Grappling
 * + 3 Men's in Light Heavyweight/Featherweight/Bantamweight) and 24 unique fighters
 * (16 Women + 8 Men) with full records, stats, contracts, and rivalries.
 */
object ExpandedRoster24 {

    private fun f(
        id: String, name: String, nick: String, nat: String, age: Int, stance: String,
        arch: Archetype, disc: Discipline, sec: Discipline?, divId: String, wc: String,
        gender: String, rank: Int, champ: Boolean,
        w: Int, l: Int, d: Int, ko: Int, sub: Int, dec: Int,
        str: Int, grp: Int, wre: Int, cli: Int, pow: Int, spd: Int, crd: Int, chn: Int, hrt: Int, iq: Int, cut: Int,
        star: Int, mor: Int, wear: Int, stk: Int, camp: Int,
        rivals: List<String> = emptyList()
    ) = Fighter(
        id = id, name = name, nickname = nick, nationality = nat, age = age, stance = stance,
        styleLabel = arch.label, primaryDiscipline = disc.name, secondaryDiscipline = sec?.name,
        divisionId = divId, weightClass = wc, status = FighterStatus.ACTIVE.name,
        ranking = rank, isChampion = champ,
        record = FighterRecord(w, l, d, ko, sub, dec),
        attributes = FighterAttributes(str, grp, wre, cli, pow, spd, crd, chn, hrt, iq, cut),
        drawPower = star, morale = mor, wear = wear, streak = stk, campQuality = camp,
        archetype = arch.label, rivals = rivals, gender = gender,
        peakStarPower = star, careerTitleDefenses = if (champ) (1 + (rank + age) % 3) else 0
    )

    fun buildExpandedDivisions(): List<Division> = listOf(
        // Women's Divisions (8: 2 per discipline covering Strawweight, Flyweight, Bantamweight, Featherweight)
        Division("div_wmma_sw", "Women's MMA Strawweight", "WMMA SW", Discipline.MMA.name, 115, "wmma-sw-01", null, 2, listOf("wmma-sw-02"), "Women"),
        Division("div_wmma_bw", "Women's MMA Bantamweight", "WMMA BW", Discipline.MMA.name, 135, "wmma-bw-01", null, 3, listOf("wmma-bw-02"), "Women"),
        Division("div_wbox_fw", "Women's Boxing Featherweight", "WBOX FW", Discipline.BOXING.name, 126, "wbox-fw-01", null, 2, listOf("wbox-fw-02"), "Women"),
        Division("div_wbox_flw", "Women's Boxing Flyweight", "WBOX FLW", Discipline.BOXING.name, 112, "wbox-flw-01", null, 1, listOf("wbox-flw-02"), "Women"),
        Division("div_wkb_bw", "Women's Kickboxing Bantamweight", "WKB BW", Discipline.KICKBOXING.name, 135, "wkb-bw-01", null, 2, listOf("wkb-bw-02"), "Women"),
        Division("div_wkb_flw", "Women's Kickboxing Flyweight", "WKB FLW", Discipline.KICKBOXING.name, 125, "wkb-flw-01", null, 1, listOf("wkb-flw-02"), "Women"),
        Division("div_wbjj_fw", "Women's Grappling Featherweight", "WBJJ FW", Discipline.GRAPPLING.name, 145, "wbjj-fw-01", null, 2, listOf("wbjj-fw-02"), "Women"),
        Division("div_wbjj_sw", "Women's Grappling Strawweight", "WBJJ SW", Discipline.GRAPPLING.name, 115, "wbjj-sw-01", null, 1, listOf("wbjj-sw-02"), "Women"),
        // Expanded Men's Divisions (3: Light Heavyweight, Featherweight, Bantamweight)
        Division("div_mma_lhw", "MMA Light Heavyweight", "MMA LHW", Discipline.MMA.name, 205, "mma-lhw-01", null, 2, listOf("mma-lhw-02", "mma-lhw-03"), "Men"),
        Division("div_mma_fw", "MMA Featherweight", "MMA FW", Discipline.MMA.name, 145, "mma-fw-01", null, 3, listOf("mma-fw-02", "mma-fw-03"), "Men"),
        Division("div_mma_bw", "MMA Bantamweight", "MMA BW", Discipline.MMA.name, 135, "mma-bw-01", null, 1, listOf("mma-bw-02"), "Men")
    )

    fun buildRoster24(): List<Fighter> = listOf(
        // === WOMEN'S MMA (4) ===
        f("wmma-sw-01", "Mei-Ling Zhou", "Jade Fury", "China", 27, "Orthodox", Archetype.ALL_ROUNDER, Discipline.MMA, Discipline.KICKBOXING, "div_wmma_sw", "Strawweight", "Women", 0, true, 20, 1, 0, 9, 4, 7, 92, 84, 83, 86, 84, 94, 93, 88, 95, 91, 56, 91, 92, 13, 8, 5, listOf("wmma-sw-02")),
        f("wmma-sw-02", "Camila Rocha", "Tempest", "Brazil", 26, "Southpaw", Archetype.BJJ_WIZARD, Discipline.MMA, Discipline.GRAPPLING, "div_wmma_sw", "Strawweight", "Women", 1, false, 16, 2, 0, 3, 9, 4, 81, 93, 86, 85, 76, 89, 91, 84, 90, 88, 52, 82, 87, 11, 5, 4, listOf("wmma-sw-01")),
        f("wmma-bw-01", "Freya Lindholm", "Valkyrie", "Sweden", 29, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.MMA, Discipline.BOXING, "div_wmma_bw", "Bantamweight", "Women", 0, true, 18, 1, 0, 12, 2, 4, 93, 80, 84, 88, 91, 88, 89, 90, 92, 89, 44, 89, 90, 15, 7, 5, listOf("wmma-bw-02")),
        f("wmma-bw-02", "Valentina Kovacs", "Red Mist", "Hungary", 27, "Switch", Archetype.COUNTER_STRIKER, Discipline.MMA, Discipline.KICKBOXING, "div_wmma_bw", "Bantamweight", "Women", 1, false, 15, 2, 0, 7, 3, 5, 89, 82, 79, 84, 82, 91, 90, 85, 88, 90, 48, 80, 85, 12, 4, 4, listOf("wmma-bw-01")),

        // === WOMEN'S BOXING (4) ===
        f("wbox-fw-01", "Sienna Mercer", "The Ace", "USA", 28, "Southpaw", Archetype.COUNTER_STRIKER, Discipline.BOXING, null, "div_wbox_fw", "Featherweight", "Women", 0, true, 22, 0, 0, 10, 0, 12, 95, 20, 20, 85, 84, 95, 94, 89, 93, 94, 38, 93, 92, 10, 22, 5, listOf("wbox-fw-02")),
        f("wbox-fw-02", "Aisha Osei", "Black Gold", "United Kingdom", 25, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.BOXING, Discipline.KICKBOXING, "div_wbox_fw", "Featherweight", "Women", 1, false, 17, 1, 0, 11, 0, 6, 90, 22, 22, 80, 88, 90, 91, 86, 91, 86, 46, 84, 88, 11, 6, 4, listOf("wbox-fw-01")),
        f("wbox-flw-01", "Marisol Delgado", "La Reina", "Mexico", 26, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.BOXING, null, "div_wbox_flw", "Flyweight", "Women", 0, true, 20, 1, 0, 12, 0, 8, 92, 18, 18, 82, 86, 93, 95, 87, 94, 89, 54, 87, 90, 13, 9, 5, listOf("wbox-flw-02")),
        f("wbox-flw-02", "Hana Mori", "Silver Flash", "Japan", 24, "Southpaw", Archetype.COUNTER_STRIKER, Discipline.BOXING, null, "div_wbox_flw", "Flyweight", "Women", 1, false, 15, 0, 0, 6, 0, 9, 90, 18, 18, 76, 76, 96, 93, 84, 89, 92, 42, 79, 88, 7, 15, 4, listOf("wbox-flw-01")),

        // === WOMEN'S KICKBOXING / MUAY THAI (4) ===
        f("wkb-bw-01", "Nadia Benali", "Mirage", "France", 27, "Orthodox", Archetype.DUTCH_KICKBOXER, Discipline.KICKBOXING, Discipline.MMA, "div_wkb_bw", "Bantamweight", "Women", 0, true, 29, 2, 0, 15, 0, 14, 92, 54, 52, 88, 86, 91, 92, 87, 91, 89, 44, 85, 89, 14, 8, 5, listOf("wkb-bw-02")),
        f("wkb-bw-02", "Anong Chaiya", "Lotus Blade", "Thailand", 25, "Southpaw", Archetype.ALL_ROUNDER, Discipline.KICKBOXING, null, "div_wkb_bw", "Bantamweight", "Women", 1, false, 36, 4, 1, 13, 0, 23, 89, 48, 46, 94, 80, 90, 93, 88, 92, 91, 40, 81, 86, 16, 6, 4, listOf("wkb-bw-01")),
        f("wkb-flw-01", "Katya Morozova", "Frostbite", "Ukraine", 26, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.KICKBOXING, Discipline.BOXING, "div_wkb_flw", "Flyweight", "Women", 0, true, 24, 2, 0, 14, 0, 10, 91, 42, 44, 82, 88, 92, 90, 86, 90, 86, 48, 82, 88, 12, 7, 4, listOf("wkb-flw-02")),
        f("wkb-flw-02", "Sofia Alvarez", "Sparrow", "Spain", 24, "Switch", Archetype.COUNTER_STRIKER, Discipline.KICKBOXING, null, "div_wkb_flw", "Flyweight", "Women", 1, false, 18, 2, 0, 8, 0, 10, 87, 40, 42, 80, 77, 94, 92, 83, 88, 88, 43, 74, 85, 9, 5, 4, listOf("wkb-flw-01")),

        // === WOMEN'S GRAPPLING (4) ===
        f("wbjj-fw-01", "Bianca Mendes", "Viper Queen", "Brazil", 27, "Guard", Archetype.BJJ_WIZARD, Discipline.GRAPPLING, Discipline.MMA, "div_wbjj_fw", "Featherweight", "Women", 0, true, 26, 1, 0, 0, 21, 5, 52, 96, 84, 86, 78, 90, 94, 82, 92, 95, 34, 86, 93, 9, 10, 5, listOf("wbjj-fw-02")),
        f("wbjj-fw-02", "Tessa O'Malley", "Celtic Knot", "Ireland", 25, "Seated", Archetype.LEG_LOCK_SPECIALIST, Discipline.GRAPPLING, null, "div_wbjj_fw", "Featherweight", "Women", 1, false, 19, 2, 0, 0, 15, 4, 48, 92, 80, 79, 73, 91, 90, 79, 89, 92, 32, 78, 87, 8, 6, 4, listOf("wbjj-fw-01")),
        f("wbjj-sw-01", "Aiko Watanabe", "Origami", "Japan", 24, "Guard", Archetype.BJJ_WIZARD, Discipline.GRAPPLING, null, "div_wbjj_sw", "Strawweight", "Women", 0, true, 21, 2, 0, 0, 16, 5, 46, 94, 78, 80, 70, 95, 95, 78, 90, 94, 30, 80, 90, 7, 8, 4, listOf("wbjj-sw-02")),
        f("wbjj-sw-02", "Chloe Bennett", "Switchblade", "Canada", 23, "Half-Guard", Archetype.LEG_LOCK_SPECIALIST, Discipline.GRAPPLING, Discipline.MMA, "div_wbjj_sw", "Strawweight", "Women", 1, false, 15, 2, 0, 0, 12, 3, 50, 89, 82, 78, 72, 91, 91, 80, 88, 89, 36, 73, 86, 6, 5, 4, listOf("wbjj-sw-01")),

        // === EXPANDED MEN'S DIVISIONS: LIGHT HEAVYWEIGHT, FEATHERWEIGHT, BANTAMWEIGHT (8) ===
        f("mma-lhw-01", "Jiri Novak", "Samurai Wolf", "Czechia", 30, "Switch", Archetype.KNOCKOUT_ARTIST, Discipline.MMA, Discipline.KICKBOXING, "div_mma_lhw", "Light Heavyweight", "Men", 0, true, 25, 3, 0, 21, 2, 2, 93, 78, 79, 86, 94, 86, 87, 86, 95, 86, 48, 90, 90, 20, 6, 5, listOf("mma-lhw-02")),
        f("mma-lhw-02", "Magomed Aliev", "Iron Peak", "Russia", 29, "Orthodox", Archetype.DAGESTANI_WRESTLER, Discipline.MMA, Discipline.GRAPPLING, "div_mma_lhw", "Light Heavyweight", "Men", 1, false, 19, 1, 0, 8, 5, 6, 86, 91, 95, 89, 87, 84, 92, 89, 91, 90, 60, 83, 88, 13, 7, 5, listOf("mma-lhw-01")),
        f("mma-lhw-03", "Rico Tavares", "Warhound", "Brazil", 31, "Orthodox", Archetype.ALL_ROUNDER, Discipline.MMA, Discipline.BOXING, "div_mma_lhw", "Light Heavyweight", "Men", 2, false, 20, 4, 0, 12, 4, 4, 87, 82, 81, 84, 89, 82, 84, 85, 89, 84, 52, 74, 80, 19, 3, 4),

        f("mma-fw-01", "Ilia Kvaratskhelia", "El Matador II", "Georgia", 26, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.MMA, Discipline.BOXING, "div_mma_fw", "Featherweight", "Men", 0, true, 16, 0, 0, 10, 4, 2, 94, 88, 87, 85, 92, 93, 92, 92, 93, 91, 68, 92, 93, 10, 16, 5, listOf("mma-fw-02")),
        f("mma-fw-02", "Liam Brennan", "The Great", "Australia", 28, "Switch", Archetype.COUNTER_STRIKER, Discipline.MMA, Discipline.KICKBOXING, "div_mma_fw", "Featherweight", "Men", 1, false, 23, 3, 0, 11, 2, 10, 91, 84, 86, 87, 83, 92, 96, 88, 94, 93, 62, 86, 87, 17, 2, 5, listOf("mma-fw-01")),
        f("mma-fw-03", "Diego Morales", "El Toro Jr.", "Mexico", 24, "Orthodox", Archetype.ALL_ROUNDER, Discipline.MMA, Discipline.GRAPPLING, "div_mma_fw", "Featherweight", "Men", 2, false, 14, 1, 0, 7, 4, 3, 84, 83, 81, 82, 82, 90, 90, 86, 90, 84, 58, 76, 88, 8, 5, 4),

        f("mma-bw-01", "Sean O'Reilly", "Suga Pulse", "USA", 27, "Switch", Archetype.COUNTER_STRIKER, Discipline.MMA, Discipline.KICKBOXING, "div_mma_bw", "Bantamweight", "Men", 0, true, 18, 1, 0, 12, 1, 5, 94, 76, 75, 80, 87, 95, 90, 86, 87, 91, 64, 91, 90, 11, 7, 5, listOf("mma-bw-02")),
        f("mma-bw-02", "Merab Dolidze", "The Machine", "Georgia", 29, "Orthodox", Archetype.DAGESTANI_WRESTLER, Discipline.MMA, Discipline.GRAPPLING, "div_mma_bw", "Bantamweight", "Men", 1, false, 19, 3, 0, 3, 2, 14, 82, 88, 96, 89, 77, 90, 99, 89, 96, 88, 66, 84, 89, 14, 9, 5, listOf("mma-bw-01"))
    )

    fun buildExpandedRivalries(): List<Rivalry> = listOf(
        Rivalry("riv_wmma_sw", "wmma-sw-01", "wmma-sw-02", Discipline.MMA.name, 88, "Jade Fury vs. Tempest: Strawweight Gold"),
        Rivalry("riv_wmma_bw", "wmma-bw-01", "wmma-bw-02", Discipline.MMA.name, 85, "Valkyrie vs. Red Mist"),
        Rivalry("riv_wbox_fw", "wbox-fw-01", "wbox-fw-02", Discipline.BOXING.name, 90, "Undefeated Queen vs. British Power"),
        Rivalry("riv_mma_lhw", "mma-lhw-01", "mma-lhw-02", Discipline.MMA.name, 87, "Chaos Striking vs. Iron Wrestling"),
        Rivalry("riv_mma_fw", "mma-fw-01", "mma-fw-02", Discipline.MMA.name, 93, "Featherweight Throne Clash"),
        Rivalry("riv_mma_bw", "mma-bw-01", "mma-bw-02", Discipline.MMA.name, 89, "Sniper Timing vs. Relentless Cardio")
    )

    fun buildContractsFor(fighters: List<Fighter>): List<Contract> = fighters.mapIndexed { idx, f ->
        val show = (((if (f.isChampion) 220_000L else 110_000L) + f.starPower * 900L) / 5_000L) * 5_000L
        Contract(
            id = "ct_${f.id}",
            fighterId = f.id,
            discipline = f.primaryDiscipline,
            fightsRemaining = 2 + (idx % 3),
            totalFights = 4,
            showPurse = show,
            winBonus = ((show * 0.5) / 5_000L).toLong() * 5_000L,
            ppvPointsPct = if (f.isChampion) 1.5 else 0.0,
            exclusive = true,
            signedWeek = -4,
            signingBonus = show / 2,
            buyoutClause = show * 3,
            sponsorSplitPct = if (f.isChampion) 75 else 65
        )
    }

    /**
     * Safely migrates older autosaves to include all 11 new divisions and 24 fighters
     * without overwriting user progress, records, or cash.
     */
    fun ensureExpandedRoster(state: GameState): GameState {
        val existingIds = state.roster.map { it.id }.toSet()
        val missingFighters = buildRoster24().filter { it.id !in existingIds }
        val existingDivIds = state.divisions.map { it.id }.toSet()
        val missingDivs = buildExpandedDivisions().filter { it.id !in existingDivIds }
        if (missingFighters.isEmpty() && missingDivs.isEmpty()) return state

        val existingContractIds = state.contracts.map { it.fighterId }.toSet()
        val newContracts = buildContractsFor(missingFighters.filter { it.id !in existingContractIds })
        val existingRivIds = state.media.rivalries.map { it.id }.toSet()
        val newRivalries = buildExpandedRivalries().filter { it.id !in existingRivIds }
        val newLineage = missingDivs.mapNotNull { div ->
            val champ = (state.roster + missingFighters).firstOrNull { it.id == div.championId } ?: return@mapNotNull null
            TitleLineageEntry(div.id, div.name, div.discipline, champ.name, state.promotion.week, div.titleDefenses)
        }
        return state.copy(
            schemaVersion = maxOf(state.schemaVersion, 4),
            roster = state.roster + missingFighters,
            divisions = state.divisions + missingDivs,
            contracts = state.contracts + newContracts,
            media = state.media.copy(rivalries = (state.media.rivalries + newRivalries).take(24)),
            history = state.history.copy(titleLineage = state.history.titleLineage + newLineage)
        )
    }
}
