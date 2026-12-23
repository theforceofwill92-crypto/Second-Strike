package com.example.domain.data

import com.example.domain.model.*

/**
 * Prompt 16: Amateur/Pro Freestyle & Folkstyle Wrestling 5th Discipline Pack.
 * Adds 3 Wrestling divisions (2 Men's, 1 Women's), 8 elite Olympic/Pro wrestlers,
 * rivalries, contracts, an inaugural Wrestling super-match card, and safe save migration.
 */
object WrestlingRosterPack {

    private fun w(
        id: String, name: String, nick: String, nat: String, age: Int, stance: String,
        arch: Archetype, divId: String, wc: String, gender: String, rank: Int, champ: Boolean,
        wins: Int, losses: Int, pinsAndTechs: Int, dec: Int,
        str: Int, grp: Int, wre: Int, cli: Int, pow: Int, spd: Int, crd: Int, chn: Int, hrt: Int, iq: Int, cut: Int,
        star: Int, mor: Int, wear: Int, stk: Int, camp: Int,
        rivals: List<String> = emptyList()
    ) = Fighter(
        id = id, name = name, nickname = nick, nationality = nat, age = age, stance = stance,
        styleLabel = arch.label, primaryDiscipline = Discipline.WRESTLING.name, secondaryDiscipline = null,
        divisionId = divId, weightClass = wc, status = FighterStatus.ACTIVE.name,
        ranking = rank, isChampion = champ,
        record = FighterRecord(wins, losses, 0, 0, pinsAndTechs, dec),
        attributes = FighterAttributes(str, grp, wre, cli, pow, spd, crd, chn, hrt, iq, cut),
        drawPower = star, morale = mor, wear = wear, streak = stk, campQuality = camp,
        archetype = arch.label, rivals = rivals, gender = gender,
        peakStarPower = star, careerTitleDefenses = if (champ) 2 else 0
    )

    fun buildDivisions(): List<Division> = listOf(
        Division("div_wre_hw", "Men's Wrestling 213 lbs", "WRE 213", Discipline.WRESTLING.name, 213, "wre-hw-01", null, 2, listOf("wre-hw-02", "wre-hw-03"), "Men"),
        Division("div_wre_ww", "Men's Wrestling 163 lbs", "WRE 163", Discipline.WRESTLING.name, 163, "wre-ww-01", null, 3, listOf("wre-ww-02", "wre-ww-03"), "Men"),
        Division("div_wwre_bw", "Women's Wrestling 136 lbs", "WWRE 136", Discipline.WRESTLING.name, 136, "wwre-bw-01", null, 2, listOf("wwre-bw-02"), "Women")
    )

    fun buildRoster(): List<Fighter> = listOf(
        // Men's 213 lbs (Heavyweight Freestyle)
        w("wre-hw-01", "Kyle Callahan", "Gold Standard", "USA", 27, "Low Single", Archetype.DAGESTANI_WRESTLER, "div_wre_hw", "213 lbs", "Men", 0, true, 32, 1, 21, 11, 56, 76, 97, 94, 88, 91, 95, 86, 95, 93, 38, 90, 92, 11, 14, 5, listOf("wre-hw-02")),
        w("wre-hw-02", "Akhmed Sadulaev", "The Tank", "Russia", 29, "Underhook", Archetype.DAGESTANI_WRESTLER, "div_wre_hw", "213 lbs", "Men", 1, false, 36, 2, 24, 12, 54, 78, 96, 95, 91, 86, 93, 88, 96, 94, 42, 88, 89, 13, 8, 5, listOf("wre-hw-01")),
        w("wre-hw-03", "Reza Yazdani", "Mat Storm", "Iran", 25, "Two-on-One", Archetype.ALL_ROUNDER, "div_wre_hw", "213 lbs", "Men", 2, false, 24, 3, 15, 9, 50, 72, 92, 89, 86, 87, 92, 84, 91, 89, 44, 77, 86, 9, 5, 4),

        // Men's 163 lbs (Welterweight Folkstyle/Freestyle)
        w("wre-ww-01", "Jordan Vance", "Double-Leg King", "USA", 28, "Blast Double", Archetype.DAGESTANI_WRESTLER, "div_wre_ww", "163 lbs", "Men", 0, true, 38, 2, 22, 16, 62, 74, 98, 93, 86, 95, 96, 85, 96, 92, 50, 91, 93, 12, 10, 5, listOf("wre-ww-02")),
        w("wre-ww-02", "Zaurbek Magomedov", "Iron Vice", "Russia", 26, "Single Leg", Archetype.DAGESTANI_WRESTLER, "div_wre_ww", "163 lbs", "Men", 1, false, 29, 2, 18, 11, 58, 76, 95, 92, 83, 92, 94, 84, 93, 93, 52, 82, 88, 10, 7, 5, listOf("wre-ww-01")),
        w("wre-ww-03", "Daichi Takahashi", "Ankle Pick", "Japan", 24, "Low Ankle", Archetype.COUNTER_STRIKER, "div_wre_ww", "163 lbs", "Men", 2, false, 22, 2, 14, 8, 55, 70, 93, 87, 78, 96, 94, 82, 90, 91, 46, 78, 89, 7, 6, 4),

        // Women's 136 lbs (Bantamweight Freestyle)
        w("wwre-bw-01", "Helen Maroulis-Cole", "Mat Empress", "USA", 26, "Clinch", Archetype.ALL_ROUNDER, "div_wwre_bw", "136 lbs", "Women", 0, true, 30, 1, 20, 10, 58, 77, 96, 94, 80, 93, 95, 84, 95, 94, 36, 87, 92, 9, 12, 5, listOf("wwre-bw-02")),
        w("wwre-bw-02", "Yui Sasaki", "Flash Fall", "Japan", 23, "Blast Double", Archetype.COUNTER_STRIKER, "div_wwre_bw", "136 lbs", "Women", 1, false, 26, 1, 19, 7, 54, 75, 95, 90, 78, 97, 96, 83, 93, 92, 34, 85, 91, 6, 9, 5, listOf("wwre-bw-01"))
    )

    fun buildRivalries(): List<Rivalry> = listOf(
        Rivalry("riv_wre_hw", "wre-hw-01", "wre-hw-02", Discipline.WRESTLING.name, 94, "Gold Standard vs. The Tank: Olympic Mat Finale"),
        Rivalry("riv_wre_ww", "wre-ww-01", "wre-ww-02", Discipline.WRESTLING.name, 91, "Blast Double vs. Iron Vice: 163 lb Crown"),
        Rivalry("riv_wwre_bw", "wwre-bw-01", "wwre-bw-02", Discipline.WRESTLING.name, 90, "Mat Empress vs. Flash Fall")
    )

    fun buildContracts(fighters: List<Fighter>): List<Contract> = fighters.mapIndexed { idx, f ->
        val show = (((if (f.isChampion) 180_000L else 95_000L) + f.starPower * 700L) / 5_000L) * 5_000L
        Contract(
            id = "ct_${f.id}",
            fighterId = f.id,
            discipline = Discipline.WRESTLING.name,
            fightsRemaining = 3 + (idx % 2),
            totalFights = 4,
            showPurse = show,
            winBonus = ((show * 0.5) / 5_000L).toLong() * 5_000L,
            ppvPointsPct = if (f.isChampion) 1.0 else 0.0,
            exclusive = false,
            signedWeek = -3,
            signingBonus = show / 2,
            buyoutClause = show * 3,
            sponsorSplitPct = if (f.isChampion) 75 else 65
        )
    }

    fun buildInitialEvent(): FightEvent = FightEvent(
        id = "ev_wre_1",
        title = "Mat Dynasty Super-Matches",
        subtitle = "Open Wrestling Mat • 2×3m Freestyle",
        discipline = Discipline.WRESTLING.name,
        week = 6,
        venue = "Carver Arena",
        city = "Iowa City, IA",
        arenaCapacity = 15_500,
        broadcastTier = BroadcastTier.STREAMING.name,
        hype = 80,
        marketingSpend = 55_000L,
        completed = false,
        eventType = EventType.BROADCAST_FIGHT_NIGHT.name,
        siteFee = 120_000L,
        bouts = listOf(
            Bout("b_w1_1", "div_wre_hw", Discipline.WRESTLING.name, "wre-hw-01", "wre-hw-02", BoutSlot.MAIN_EVENT.name, true, 2, 3, gender = "Men"),
            Bout("b_w1_2", "div_wre_ww", Discipline.WRESTLING.name, "wre-ww-01", "wre-ww-02", BoutSlot.CO_MAIN.name, true, 2, 3, gender = "Men"),
            Bout("b_w1_3", "div_wwre_bw", Discipline.WRESTLING.name, "wwre-bw-01", "wwre-bw-02", BoutSlot.MAIN_CARD.name, true, 2, 3, gender = "Women")
        )
    )

    /**
     * Safely migrates existing autosaves to include Wrestling divisions, fighters,
     * rivalries, contracts, and the inaugural Mat Dynasty Super-Matches event.
     */
    fun ensureWrestlingRoster(state: GameState): GameState {
        val existingDivIds = state.divisions.map { it.id }.toSet()
        val missingDivs = buildDivisions().filter { it.id !in existingDivIds }
        val existingFighterIds = state.roster.map { it.id }.toSet()
        val missingFighters = buildRoster().filter { it.id !in existingFighterIds }
        val existingContractIds = state.contracts.map { it.fighterId }.toSet()
        val missingContracts = buildContracts(missingFighters).filter { it.fighterId !in existingContractIds }
        val existingRivIds = state.media.rivalries.map { it.id }.toSet()
        val missingRivs = buildRivalries().filter { it.id !in existingRivIds }
        val hasWreEvent = state.events.any { it.id == "ev_wre_1" || it.discipline == Discipline.WRESTLING.name }

        if (missingDivs.isEmpty() && missingFighters.isEmpty() && missingContracts.isEmpty() && missingRivs.isEmpty() && hasWreEvent) {
            return state
        }
        return state.copy(
            divisions = state.divisions + missingDivs,
            roster = state.roster + missingFighters,
            contracts = state.contracts + missingContracts,
            events = if (hasWreEvent) state.events else state.events + buildInitialEvent(),
            media = state.media.copy(rivalries = state.media.rivalries + missingRivs),
            schemaVersion = maxOf(state.schemaVersion, 5)
        )
    }
}
