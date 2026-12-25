package com.example.domain.data

import com.example.domain.model.*

object InitialUniverse {

    fun createInitialGameState(): GameState {
        val roster = buildRoster48() + ExpandedRoster24.buildRoster24() + WrestlingRosterPack.buildRoster()
        val divisions = buildDivisions12() + ExpandedRoster24.buildExpandedDivisions() + WrestlingRosterPack.buildDivisions()
        val contracts = buildContracts(roster)
        val events = buildInitialEvents() + WrestlingRosterPack.buildInitialEvent()

        val promotion = PromotionState(
            name = "Apex Combat Dynasty",
            tagline = "Five Disciplines. Twenty-Six Crowns.",
            week = 1,
            year = 2026,
            activeDisciplineFilter = "ALL",
            reputation = 64,
            commissionStanding = 84,
            fanBase = 1_850_000L,
            broadcastTier = BroadcastTier.STREAMING.name,
            ticketPriceTier = 2,
            ppvPriceDollars = 55,
            headquarters = "Las Vegas, NV",
            totalEventsHeld = 12
        )

        val commission = CommissionState(
            testingPolicy = TestingPolicy.STANDARD.name,
            gloveSafetyStandard = "Reinforced Certified",
            refStrictness = 2,
            sanctioningFeePct = 0.045,
            weighInToleranceLbs = 1.0,
            transparencyScore = 86,
            activeSuspensions = listOf(
                SuspensionEntry(
                    fighterId = "mma-hw-04",
                    fighterName = "Darius Kovač",
                    reason = "Elevated testosterone ratio (out-of-competition)",
                    weeksRemaining = 5,
                    fineAmount = 45_000L,
                    appealSubmitted = false
                )
            ),
            auditLogs = listOf(
                CommissionPolicyLog("log_init_1", 0, "Annual Multi-Discipline License", "Sanctioned MMA, Boxing, Kickboxing/Muay Thai & Submission Grappling across 12 divisions.", true),
                CommissionPolicyLog("log_init_2", 0, "Glove & Mat Safety Audit", "4oz MMA, 8oz KB/MT, 10oz Boxing gloves and submission mats certified.", true),
                CommissionPolicyLog("log_init_3", 0, "Hydration Benchmark Notice", "Fighters with high weight-cut difficulty face mandatory fight-week urinalysis.", true)
            )
        )

        val media = MediaState(
            socialSentiment = 80,
            trendingTopic = "#VolkovVsVance",
            hypeMultiplier = 1.16,
            headlines = listOf(
                Headline("hd_1", 1, "FIGHT", "Volkov vs. Vance Headlines Apex Dynasty 13", "The Siberian Hammer defends the heavyweight crown against undefeated-style contender Marcus Vance.", Discipline.MMA.name),
                Headline("hd_2", 1, "RIVALRY", "Crossover Buzz: Volkov Calls Out Deontay Sterling", "Boxing champion Sterling mocked Volkov's hands after open workouts, fueling mega-fight speculation.", Discipline.BOXING.name),
                Headline("hd_3", 1, "RIVALRY", "O'Connor Targets Mateo Morales Crossover Ring Bout", "Non-exclusive clauses could unlock a blockbuster MMA-vs-Boxing lightweight showdown.", Discipline.MMA.name),
                Headline("hd_4", 1, "COMMISSION", "Hydration Watch on Magomed Nurmagov (Cut Risk 82)", "Commission physicians monitor extreme weight cuts across lightweight championship bouts.", null)
            ),
            rivalries = listOf(
                Rivalry("riv_1", "mma-hw-01", "mma-hw-02", Discipline.MMA.name, 91, "Heavyweight Apex: KO Hammer vs. Complete Fighter"),
                Rivalry("riv_2", "mma-hw-01", "box-hw-01", Discipline.MMA.name, 88, "Crossover Superfight: Octagon Crown vs. Ring Crown"),
                Rivalry("riv_3", "mma-lw-01", "mma-lw-02", Discipline.MMA.name, 95, "Wolf of Dagestan vs. The Dublin Storm"),
                Rivalry("riv_4", "box-hw-01", "box-hw-02", Discipline.BOXING.name, 86, "Counter Master vs. Lights Out Power"),
                Rivalry("riv_5", "box-lw-01", "mma-lw-02", Discipline.BOXING.name, 89, "Golden Boy vs. Dublin Storm Crossover"),
                Rivalry("riv_6", "kb_mw_1", "kb_mw_2", Discipline.KICKBOXING.name, 80, "Dutch Kickboxing vs. Muay Thai Clinch"),
                Rivalry("riv_7", "bjj_ow_1", "bjj_ow_2", Discipline.GRAPPLING.name, 84, "Back-Take Wizard vs. Leg Lock Specialist")
            ) + ExpandedRoster24.buildExpandedRivalries() + WrestlingRosterPack.buildRivalries()
        )

        val finances = FinancesState(
            cashBalance = 4_250_000L,
            totalRevenue = 9_850_000L,
            totalExpenses = 5_600_000L,
            gateRevenueTotal = 3_180_000L,
            ppvRevenueTotal = 3_620_000L,
            broadcastRevenueTotal = 2_190_000L,
            sponsorRevenueTotal = 860_000L,
            purseExpenseTotal = 3_760_000L,
            opsExpenseTotal = 1_840_000L,
            weeklySponsorIncome = 135_000L,
            transactions = listOf(
                FinancialTransaction("tx_1", 1, "Apex Energy Seasonal Sponsorship", "Sponsor", 280_000L, TransactionType.REVENUE.name),
                FinancialTransaction("tx_2", 1, "Global Streaming Advance", "Broadcast", 520_000L, TransactionType.REVENUE.name),
                FinancialTransaction("tx_3", 1, "Venue Arena Deposit (T-Mobile Hall)", "Operations", 185_000L, TransactionType.EXPENSE.name),
                FinancialTransaction("tx_4", 1, "Commission Annual Compliance Fee", "Commission", 48_000L, TransactionType.EXPENSE.name)
            ),
            eventSnapshots = listOf(
                EventFinanceSnapshot("Dynasty X", -5, 2_120_000L, 1_310_000L),
                EventFinanceSnapshot("Ring Warfare 4", -3, 1_890_000L, 1_190_000L),
                EventFinanceSnapshot("Dynasty XI", -2, 2_450_000L, 1_440_000L),
                EventFinanceSnapshot("Sub Wars 2", -1, 1_180_000L, 760_000L)
            )
        )

        val crises = listOf(
            Crisis(
                id = "cr_init_1",
                week = 1,
                title = "Lightweight Champion Hydration Alert",
                description = "Magomed Nurmagov (Cut Difficulty 82/100) arrived 7 lbs heavy during fight-week check-in. Commission physicians warn an aggressive cut could jeopardize the co-main event.",
                severity = CrisisSeverity.HIGH.name,
                category = "WEIGHT_CUT",
                relatedFighterId = "mma-lw-01",
                relatedEventId = "ev_mma_1",
                options = listOf(
                    CrisisOption("opt_rehydrate", "Fund Supervised Nutrition Protocol", "-$65K cash • +6 Commission • +8 Hype", cashDelta = -65_000L, commissionDelta = 6, hypeDelta = 8, moraleDelta = 8, resolutionSummary = "Medical nutritionists safely brought Nurmagov down on weight. Commission praised the proactive protocol."),
                    CrisisOption("opt_catchweight", "Convert to Catchweight & Fine 15%", "+$25K fine • -5 Hype • +2 Commission", cashDelta = 25_000L, commissionDelta = 2, hypeDelta = -5, moraleDelta = -10, resolutionSummary = "Nurmagov forfeited part of his purse to keep the fight intact. Fans debated the ruling."),
                    CrisisOption("opt_push", "Mandate Full Cut Anyway", "-10 Commission • Injury Risk", commissionDelta = -10, hypeDelta = 2, moraleDelta = -18, injureFighterWeeks = 2, resolutionSummary = "Nurmagov made weight but cramped severely during recovery. Formal commission warning issued.")
                )
            ),
            Crisis(
                id = "cr_init_2",
                week = 1,
                title = "Broadcast Graphics Outage Risk",
                description = "Your streaming partner reports instability on the backup satellite encoder ahead of Apex Dynasty 13.",
                severity = CrisisSeverity.MEDIUM.name,
                category = "BROADCAST",
                relatedEventId = "ev_mma_1",
                options = listOf(
                    CrisisOption("opt_redundant", "Rent Dual Fiber Redundancy", "-$45K cash • +5 Reputation • +4 Hype", cashDelta = -45_000L, reputationDelta = 5, hypeDelta = 4, resolutionSummary = "4K broadcast feeds locked with zero-latency failover across all territories."),
                    CrisisOption("opt_risk", "Use Existing Backup Link", "$0 cost • -4 Reputation", reputationDelta = -4, hypeDelta = -3, resolutionSummary = "Minor buffering occurred during walkouts, sparking social media backlash.")
                )
            )
        )

        val history = HistoryState(
            boutResults = listOf(
                BoutResultRecord("res_hist_1", "ev_hist_1", "Dynasty XI", -2, Discipline.MMA.name, "div_mma_hw", "mma-hw-01", "Viktor Volkov", "mma-hw-03", "Mateus Silva", "mma-hw-01", "Viktor Volkov", FinishMethod.KO.name, 2, "3:42", listOf("10-9", "10-9", "10-9"), true, 92, "Fight of the Night"),
                BoutResultRecord("res_hist_2", "ev_hist_2", "Sub Wars 2", -1, Discipline.GRAPPLING.name, "div_bjj_ow", "bjj_ow_1", "Mateo Ferreira", "bjj_ow_3", "Koji Takahashi", "bjj_ow_1", "Mateo Ferreira", FinishMethod.SUBMISSION.name, 1, "7:14", listOf("Sub-Only"), true, 87, "Submission Bonus"),
                BoutResultRecord("res_hist_3", "ev_hist_3", "Ring Warfare 4", -3, Discipline.BOXING.name, "div_box_lw", "box-lw-01", "Mateo Morales", "box-lw-03", "Kenji Takahashi", "box-lw-01", "Mateo Morales", FinishMethod.UNANIMOUS_DEC.name, 12, "3:00", listOf("116-112", "117-111", "115-113"), true, 89, "War of the Year")
            ),
            titleLineage = divisions.mapNotNull { div ->
                val champ = roster.firstOrNull { it.id == div.championId } ?: return@mapNotNull null
                TitleLineageEntry(div.id, div.name, div.discipline, champ.name, -4, div.titleDefenses)
            },
            milestones = listOf(
                "Signed 12 marquee champions & crossover rivals across MMA & Boxing",
                "Expanded roster to 48 athletes across 4 combat disciplines",
                "Sanctioned 12 active championship divisions"
            )
        )

        val baseState = GameState(
            schemaVersion = 6,
            promotion = promotion,
            roster = roster,
            divisions = divisions,
            events = events,
            contracts = contracts,
            commission = commission,
            media = media,
            finances = finances,
            crises = crises,
            history = history
        )
        return com.example.domain.engine.SumoBanzukeEngine.ensureBanzukeInitialized(
            com.example.domain.engine.GymPoliticsEngine.ensureGymsInitialized(
                NewDisciplinesRosterPack.ensureNewDisciplinesRoster(baseState)
            )
        )
    }

    private fun buildDivisions12(): List<Division> = listOf(
        // MMA (3 divisions)
        Division("div_mma_hw", "MMA Heavyweight", "MMA HW", Discipline.MMA.name, 265, "mma-hw-01", null, 3, listOf("mma-hw-02", "mma-hw-03", "mma-hw-04")),
        Division("div_mma_ww", "MMA Welterweight", "MMA WW", Discipline.MMA.name, 170, "mma_ww_1", "mma_ww_2", 1, listOf("mma_ww_2", "mma_ww_3", "mma_ww_4")),
        Division("div_mma_lw", "MMA Lightweight", "MMA LW", Discipline.MMA.name, 155, "mma-lw-01", null, 4, listOf("mma-lw-02", "mma-lw-03", "mma-lw-04")),
        // Boxing (3 divisions)
        Division("div_box_hw", "Boxing Heavyweight", "BOX HW", Discipline.BOXING.name, 265, "box-hw-01", null, 3, listOf("box-hw-02", "box-hw-03", "box-hw-04")),
        Division("div_box_mw", "Boxing Middleweight", "BOX MW", Discipline.BOXING.name, 160, "box_mw_1", "box_mw_2", 1, listOf("box_mw_2", "box_mw_3", "box_mw_4")),
        Division("div_box_lw", "Boxing Lightweight", "BOX LW", Discipline.BOXING.name, 135, "box-lw-01", null, 2, listOf("box-lw-02", "box-lw-03", "box-lw-04")),
        // Kickboxing / Muay Thai (3 divisions)
        Division("div_kb_hw", "Kickboxing Heavyweight", "KB HW", Discipline.KICKBOXING.name, 265, "kb_hw_1", null, 1, listOf("kb_hw_2", "kb_hw_3", "kb_hw_4")),
        Division("div_kb_mw", "Kickboxing Middleweight", "KB MW", Discipline.KICKBOXING.name, 185, "kb_mw_1", null, 2, listOf("kb_mw_2", "kb_mw_3", "kb_mw_4")),
        Division("div_kb_lw", "Muay Thai Lightweight", "MT LW", Discipline.KICKBOXING.name, 155, "kb_lw_1", null, 3, listOf("kb_lw_2", "kb_lw_3", "kb_lw_4")),
        // Submission Grappling (3 divisions)
        Division("div_bjj_ow", "Grappling Openweight", "BJJ OW", Discipline.GRAPPLING.name, 265, "bjj_ow_1", null, 2, listOf("bjj_ow_2", "bjj_ow_3", "bjj_ow_4")),
        Division("div_bjj_mw", "Grappling -185 lbs", "BJJ 185", Discipline.GRAPPLING.name, 185, "bjj_mw_1", null, 1, listOf("bjj_mw_2", "bjj_mw_3", "bjj_mw_4")),
        Division("div_bjj_lw", "Grappling -155 lbs", "BJJ 155", Discipline.GRAPPLING.name, 155, "bjj_lw_1", null, 2, listOf("bjj_lw_2", "bjj_lw_3", "bjj_lw_4"))
    )

    private fun f(
        id: String, name: String, nick: String, nat: String, age: Int, stance: String, arch: Archetype,
        disc: Discipline, sec: Discipline?, divId: String, wc: String,
        rank: Int, champ: Boolean, status: FighterStatus = FighterStatus.ACTIVE, statusNote: String = "", recWks: Int = 0,
        w: Int, l: Int, d: Int, ko: Int, sub: Int, dec: Int,
        str: Int, grp: Int, wre: Int, cli: Int, pow: Int, spd: Int, crd: Int, chn: Int, hrt: Int, iq: Int, cut: Int,
        star: Int, mor: Int, wear: Int, stk: Int, camp: Int, flags: Int = 0,
        rivals: List<String> = emptyList(),
        medSuspDays: Int = 0, drugSuspMonths: Int = 0
    ) = Fighter(
        id = id, name = name, nickname = nick, nationality = nat, age = age, stance = stance, styleLabel = arch.label,
        primaryDiscipline = disc.name, secondaryDiscipline = sec?.name, divisionId = divId, weightClass = wc,
        status = status.name, statusNote = statusNote, recoveryWeeks = recWks, ranking = rank, isChampion = champ,
        record = FighterRecord(w, l, d, ko, sub, dec),
        attributes = FighterAttributes(str, grp, wre, cli, pow, spd, crd, chn, hrt, iq, cut),
        drawPower = star, morale = mor, wear = wear, streak = stk, campQuality = camp, drugFlags = flags,
        archetype = arch.label, rivals = rivals, medicalSuspensionDays = medSuspDays, drugSuspensionMonths = drugSuspMonths
    )

    private fun buildRoster48(): List<Fighter> = listOf(
        // === MMA: HEAVYWEIGHT (Signature 3 + 1 Suspended) ===
        f("mma-hw-01", "Viktor Volkov", "The Siberian Hammer", "Russia", 31, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.MMA, Discipline.BOXING, "div_mma_hw", "Heavyweight", 0, true, w=24,l=2,d=0,ko=20,sub=1,dec=3, str=94,grp=72,wre=81,cli=85,pow=96,spd=80,crd=79,chn=88,hrt=90,iq=84,cut=25, star=91,mor=88,wear=22,stk=6,camp=5, rivals=listOf("mma-hw-02", "box-hw-01")),
        f("mma-hw-02", "Marcus Vance", "Apex", "USA", 29, "Orthodox", Archetype.ALL_ROUNDER, Discipline.MMA, Discipline.GRAPPLING, "div_mma_hw", "Heavyweight", 1, false, w=18,l=1,d=0,ko=11,sub=4,dec=3, str=89,grp=86,wre=88,cli=84,pow=87,spd=82,crd=86,chn=91,hrt=93,iq=88,cut=30, star=84,mor=92,wear=14,stk=7,camp=5, rivals=listOf("mma-hw-01")),
        f("mma-hw-03", "Mateus Silva", "Titan", "Brazil", 34, "Orthodox", Archetype.BJJ_WIZARD, Discipline.MMA, Discipline.GRAPPLING, "div_mma_hw", "Heavyweight", 2, false, w=27,l=6,d=0,ko=9,sub=14,dec=4, str=78,grp=95,wre=80,cli=86,pow=84,spd=73,crd=76,chn=79,hrt=89,iq=86,cut=45, star=76,mor=75,wear=34,stk=-1,camp=4),
        f("mma-hw-04", "Darius Kovač", "The Wall", "Croatia", 30, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.MMA, null, "div_mma_hw", "Heavyweight", 3, false, FighterStatus.SUSPENDED, "Commission PED Suspension", 5, w=13,l=3,d=0,ko=9,sub=1,dec=3, str=83,grp=76,wre=80,cli=82,pow=88,spd=72,crd=75,chn=84,hrt=77,iq=74,cut=55, star=61,mor=48,wear=22,stk=2,camp=3,flags=1, drugSuspMonths=6),

        // === MMA: WELTERWEIGHT (4) ===
        f("mma_ww_1", "Devon Vance-Brooks", "Prime Time", "USA", 28, "Switch", Archetype.DAGESTANI_WRESTLER, Discipline.MMA, Discipline.GRAPPLING, "div_mma_ww", "Welterweight", 0, true, w=17,l=1,d=0,ko=6,sub=4,dec=7, str=84,grp=90,wre=95,cli=88,pow=81,spd=88,crd=92,chn=85,hrt=91,iq=89,cut=68, star=85,mor=90,wear=14,stk=7,camp=5),
        f("mma_ww_2", "Arjun Patel", "Lightning", "UK", 27, "Southpaw", Archetype.COUNTER_STRIKER, Discipline.MMA, Discipline.KICKBOXING, "div_mma_ww", "Welterweight", 1, false, w=15,l=2,d=0,ko=10,sub=1,dec=4, str=91,grp=74,wre=75,cli=80,pow=83,spd=92,crd=86,chn=80,hrt=84,iq=86,cut=52, star=80,mor=84,wear=18,stk=4,camp=4),
        f("mma_ww_3", "Tomasz Nowak", "Wolfsbane", "Poland", 31, "Orthodox", Archetype.BJJ_WIZARD, Discipline.MMA, null, "div_mma_ww", "Welterweight", 2, false, w=14,l=3,d=0,ko=4,sub=6,dec=4, str=77,grp=87,wre=86,cli=84,pow=79,spd=80,crd=88,chn=84,hrt=86,iq=82,cut=61, star=64,mor=76,wear=25,stk=2,camp=4),
        f("mma_ww_4", "Kenji Morita", "Zero", "Japan", 25, "Southpaw", Archetype.ALL_ROUNDER, Discipline.MMA, Discipline.GRAPPLING, "div_mma_ww", "Welterweight", 3, false, w=11,l=1,d=0,ko=4,sub=5,dec=2, str=80,grp=85,wre=82,cli=89,pow=76,spd=87,crd=85,chn=81,hrt=83,iq=88,cut=44, star=68,mor=86,wear=9,stk=3,camp=4),

        // === MMA: LIGHTWEIGHT (Signature 3 + 1 Free Agent) ===
        f("mma-lw-01", "Magomed Nurmagov", "The Wolf of Dagestan", "Russia", 28, "Orthodox", Archetype.DAGESTANI_WRESTLER, Discipline.MMA, Discipline.GRAPPLING, "div_mma_lw", "Lightweight", 0, true, w=26,l=0,d=0,ko=6,sub=13,dec=7, str=84,grp=96,wre=98,cli=95,pow=82,spd=88,crd=96,chn=92,hrt=95,iq=92,cut=82, star=94,mor=90,wear=12,stk=26,camp=5, rivals=listOf("mma-lw-02", "mma-lw-03")),
        f("mma-lw-02", "Liam O’Connor", "The Dublin Storm", "Ireland", 30, "Southpaw", Archetype.COUNTER_STRIKER, Discipline.MMA, Discipline.BOXING, "div_mma_lw", "Lightweight", 1, false, w=22,l=4,d=0,ko=18,sub=1,dec=3, str=95,grp=74,wre=76,cli=80,pow=93,spd=91,crd=78,chn=83,hrt=88,iq=89,cut=74, star=98,mor=70,wear=28,stk=1,camp=5, rivals=listOf("mma-lw-01", "box-lw-01")),
        f("mma-lw-03", "Carlos Mendoza", "El Diablo", "Mexico", 27, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.MMA, Discipline.BOXING, "div_mma_lw", "Lightweight", 2, false, w=19,l=3,d=0,ko=13,sub=3,dec=3, str=91,grp=82,wre=83,cli=85,pow=88,spd=87,crd=94,chn=95,hrt=99,iq=84,cut=65, star=86,mor=94,wear=20,stk=4,camp=4, rivals=listOf("mma-lw-01")),
        f("mma-lw-04", "Soren Lindqvist", "Nordic Axe", "Sweden", 28, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.MMA, Discipline.KICKBOXING, "div_mma_lw", "Lightweight", 0, false, FighterStatus.FREE_AGENT, "Evaluating contract offers", 0, w=12,l=1,d=0,ko=8,sub=2,dec=2, str=84,grp=80,wre=79,cli=81,pow=89,spd=77,crd=81,chn=84,hrt=85,iq=79,cut=62, star=74,mor=80,wear=12,stk=5,camp=4),

        // === BOXING: HEAVYWEIGHT (Signature 3 + 1 Contender) ===
        f("box-hw-01", "Deontay Sterling", "The Crown", "United Kingdom", 30, "Orthodox", Archetype.COUNTER_STRIKER, Discipline.BOXING, Discipline.MMA, "div_box_hw", "Heavyweight", 0, true, w=31,l=0,d=1,ko=25,sub=0,dec=6, str=96,grp=20,wre=20,cli=84,pow=93,spd=88,crd=90,chn=89,hrt=92,iq=94,cut=10, star=96,mor=85,wear=19,stk=12,camp=5, rivals=listOf("box-hw-02", "mma-hw-01")),
        f("box-hw-02", "Darnell Washington", "Lights Out", "USA", 28, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.BOXING, null, "div_box_hw", "Heavyweight", 1, false, w=27,l=1,d=0,ko=26,sub=0,dec=1, str=95,grp=15,wre=15,cli=75,pow=98,spd=84,crd=81,chn=84,hrt=89,iq=79,cut=15, star=90,mor=88,wear=18,stk=6,camp=4, rivals=listOf("box-hw-01")),
        f("box-hw-03", "Oleksandr Kovalenko", "The Professor", "Ukraine", 33, "Southpaw", Archetype.PRESSURE_BOXER, Discipline.BOXING, null, "div_box_hw", "Heavyweight", 2, false, w=23,l=1,d=0,ko=15,sub=0,dec=8, str=94,grp=25,wre=25,cli=88,pow=85,spd=89,crd=97,chn=91,hrt=95,iq=96,cut=12, star=83,mor=91,wear=21,stk=8,camp=5, rivals=listOf("box-hw-01")),
        f("box-hw-04", "Nikolai Petrov", "Red Giant", "Kazakhstan", 29, "Orthodox", Archetype.ALL_ROUNDER, Discipline.BOXING, null, "div_box_hw", "Heavyweight", 3, false, w=18,l=2,d=0,ko=14,sub=0,dec=4, str=85,grp=20,wre=22,cli=72,pow=89,spd=77,crd=83,chn=84,hrt=82,iq=80,cut=22, star=67,mor=78,wear=16,stk=3,camp=4),

        // === BOXING: MIDDLEWEIGHT (4) ===
        f("box_mw_1", "Rafael Ruiz", "El Matador", "Mexico", 27, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.BOXING, null, "div_box_mw", "Middleweight", 0, true, w=26,l=0,d=0,ko=19,sub=0,dec=7, str=91,grp=22,wre=22,cli=80,pow=89,spd=86,crd=91,chn=88,hrt=94,iq=87,cut=64, star=89,mor=92,wear=15,stk=26,camp=5),
        f("box_mw_2", "Samuel Okafor", "Black Viper", "Nigeria", 28, "Southpaw", Archetype.COUNTER_STRIKER, Discipline.BOXING, null, "div_box_mw", "Middleweight", 1, false, w=22,l=1,d=0,ko=15,sub=0,dec=7, str=88,grp=20,wre=20,cli=70,pow=87,spd=90,crd=86,chn=83,hrt=85,iq=88,cut=58, star=76,mor=84,wear=17,stk=5,camp=4),
        f("box_mw_3", "Declan Gallagher", "Belfast Boy", "Ireland", 25, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.BOXING, null, "div_box_mw", "Middleweight", 2, false, FighterStatus.INJURED, "Fractured left metacarpal", 3, w=17,l=1,d=0,ko=10,sub=0,dec=7, str=84,grp=20,wre=22,cli=76,pow=79,spd=85,crd=90,chn=84,hrt=89,iq=82,cut=54, star=68,mor=74,wear=13,stk=4,camp=4, medSuspDays=21),
        f("box_mw_4", "Andre Bellamy", "Silk", "France", 29, "Switch", Archetype.COUNTER_STRIKER, Discipline.BOXING, null, "div_box_mw", "Middleweight", 3, false, w=20,l=2,d=1,ko=8,sub=0,dec=12, str=86,grp=18,wre=18,cli=77,pow=74,spd=91,crd=88,chn=81,hrt=79,iq=91,cut=49, star=65,mor=79,wear=14,stk=2,camp=4),

        // === BOXING: LIGHTWEIGHT (Signature 3 + 1 Free Agent) ===
        f("box-lw-01", "Mateo Morales", "Golden Boy", "Mexico", 25, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.BOXING, Discipline.MMA, "div_box_lw", "Lightweight", 0, true, w=28,l=0,d=0,ko=22,sub=0,dec=6, str=95,grp=18,wre=18,cli=82,pow=91,spd=92,crd=93,chn=90,hrt=94,iq=91,cut=78, star=95,mor=90,wear=11,stk=28,camp=5, rivals=listOf("box-lw-02", "mma-lw-02")),
        f("box-lw-02", "Devon Brooks", "Slick", "USA", 26, "Switch", Archetype.COUNTER_STRIKER, Discipline.BOXING, null, "div_box_lw", "Lightweight", 1, false, w=25,l=0,d=0,ko=14,sub=0,dec=11, str=96,grp=20,wre=20,cli=89,pow=82,spd=94,crd=94,chn=88,hrt=87,iq=95,cut=70, star=89,mor=82,wear=9,stk=25,camp=5, rivals=listOf("box-lw-01")),
        f("box-lw-03", "Kenji Takahashi", "Tokyo Express", "Japan", 27, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.BOXING, null, "div_box_lw", "Lightweight", 2, false, w=21,l=1,d=0,ko=19,sub=0,dec=2, str=93,grp=15,wre=15,cli=77,pow=92,spd=91,crd=91,chn=86,hrt=92,iq=86,cut=60, star=85,mor=86,wear=13,stk=5,camp=4),
        f("box-lw-04", "Ramiro Delgado", "Silver Glove", "Colombia", 25, "Southpaw", Archetype.COUNTER_STRIKER, Discipline.BOXING, null, "div_box_lw", "Lightweight", 0, false, FighterStatus.FREE_AGENT, "Undefeated prospect", 0, w=16,l=0,d=0,ko=11,sub=0,dec=5, str=86,grp=18,wre=18,cli=74,pow=82,spd=90,crd=88,chn=81,hrt=84,iq=85,cut=47, star=72,mor=85,wear=8,stk=16,camp=4),

        // === KICKBOXING: HEAVYWEIGHT (4) ===
        f("kb_hw_1", "Badr El-Khouri", "Atlas Storm", "Morocco", 30, "Orthodox", Archetype.DUTCH_KICKBOXER, Discipline.KICKBOXING, Discipline.BOXING, "div_kb_hw", "Heavyweight", 0, true, w=32,l=3,d=0,ko=25,sub=0,dec=7, str=93,grp=48,wre=50,cli=84,pow=95,spd=82,crd=85,chn=86,hrt=88,iq=86,cut=18, star=86,mor=89,wear=25,stk=7,camp=5, rivals=listOf("kb_hw_2")),
        f("kb_hw_2", "Goran Stojanović", "Balkan Thunder", "Serbia", 28, "Southpaw", Archetype.KNOCKOUT_ARTIST, Discipline.KICKBOXING, null, "div_kb_hw", "Heavyweight", 1, false, w=24,l=4,d=0,ko=18,sub=0,dec=6, str=88,grp=44,wre=46,cli=80,pow=92,spd=79,crd=83,chn=87,hrt=86,iq=82,cut=22, star=73,mor=82,wear=21,stk=4,camp=4, rivals=listOf("kb_hw_1")),
        f("kb_hw_3", "Kofi Boateng", "Ashanti", "Netherlands", 26, "Orthodox", Archetype.DUTCH_KICKBOXER, Discipline.KICKBOXING, Discipline.MMA, "div_kb_hw", "Heavyweight", 2, false, w=19,l=2,d=0,ko=13,sub=0,dec=6, str=84,grp=56,wre=54,cli=91,pow=88,spd=81,crd=84,chn=85,hrt=89,iq=80,cut=25, star=69,mor=85,wear=14,stk=5,camp=4),
        f("kb_hw_4", "Hiroto Watanabe", "Iron Lotus", "Japan", 27, "Orthodox", Archetype.COUNTER_STRIKER, Discipline.KICKBOXING, null, "div_kb_hw", "Heavyweight", 3, false, w=20,l=3,d=1,ko=12,sub=0,dec=8, str=85,grp=42,wre=45,cli=79,pow=84,spd=83,crd=88,chn=84,hrt=87,iq=84,cut=26, star=66,mor=78,wear=17,stk=2,camp=4),

        // === KICKBOXING: MIDDLEWEIGHT (4 incl. 1 Free Agent) ===
        f("kb_mw_1", "Hendrik Van Der Berg", "The Hammer", "Netherlands", 30, "Orthodox", Archetype.DUTCH_KICKBOXER, Discipline.KICKBOXING, Discipline.MMA, "div_kb_mw", "Middleweight", 0, true, w=34,l=4,d=0,ko=22,sub=0,dec=12, str=92,grp=58,wre=56,cli=86,pow=91,spd=85,crd=89,chn=88,hrt=90,iq=87,cut=58, star=84,mor=88,wear=27,stk=8,camp=5, rivals=listOf("kb_mw_2")),
        f("kb_mw_2", "Somchai Rattana", "Iron Shin", "Thailand", 27, "Southpaw", Archetype.ALL_ROUNDER, Discipline.KICKBOXING, null, "div_kb_mw", "Middleweight", 1, false, w=48,l=7,d=1,ko=21,sub=0,dec=27, str=91,grp=55,wre=54,cli=95,pow=84,spd=88,crd=92,chn=91,hrt=95,iq=90,cut=49, star=82,mor=86,wear=30,stk=6,camp=5, rivals=listOf("kb_mw_1")),
        f("kb_mw_3", "Zoran Petrović", "Viper", "Serbia", 28, "Orthodox", Archetype.COUNTER_STRIKER, Discipline.KICKBOXING, Discipline.BOXING, "div_kb_mw", "Middleweight", 2, false, w=26,l=5,d=0,ko=16,sub=0,dec=10, str=86,grp=48,wre=46,cli=78,pow=87,spd=86,crd=82,chn=82,hrt=81,iq=81,cut=62, star=69,mor=75,wear=22,stk=2,camp=4),
        f("kb_mw_4", "Tyson Kamara", "Showstopper", "Australia", 24, "Switch", Archetype.DUTCH_KICKBOXER, Discipline.KICKBOXING, Discipline.MMA, "div_kb_mw", "Middleweight", 0, false, FighterStatus.FREE_AGENT, "Rising Glory standout", 0, w=15,l=1,d=0,ko=11,sub=0,dec=4, str=85,grp=52,wre=50,cli=79,pow=83,spd=90,crd=85,chn=80,hrt=83,iq=82,cut=53, star=71,mor=86,wear=8,stk=6,camp=4),

        // === MUAY THAI: LIGHTWEIGHT (4) ===
        f("kb_lw_1", "Nong-O Chai", "Tsunami", "Thailand", 26, "Orthodox", Archetype.COUNTER_STRIKER, Discipline.KICKBOXING, null, "div_kb_lw", "Lightweight", 0, true, w=42,l=4,d=0,ko=19,sub=0,dec=23, str=93,grp=52,wre=50,cli=94,pow=83,spd=92,crd=91,chn=86,hrt=91,iq=93,cut=65, star=86,mor=90,wear=20,stk=9,camp=5),
        f("kb_lw_2", "Lucas Laurent", "La Foudre", "France", 25, "Switch", Archetype.DUTCH_KICKBOXER, Discipline.KICKBOXING, Discipline.MMA, "div_kb_lw", "Lightweight", 1, false, w=22,l=3,d=0,ko=14,sub=0,dec=8, str=88,grp=60,wre=58,cli=84,pow=82,spd=91,crd=88,chn=80,hrt=84,iq=83,cut=56, star=75,mor=84,wear=13,stk=4,camp=4),
        f("kb_lw_3", "Yuki Sato", "Ronin", "Japan", 28, "Orthodox", Archetype.PRESSURE_BOXER, Discipline.KICKBOXING, null, "div_kb_lw", "Lightweight", 2, false, w=25,l=4,d=1,ko=10,sub=0,dec=15, str=86,grp=50,wre=48,cli=82,pow=79,spd=89,crd=90,chn=85,hrt=88,iq=84,cut=52, star=72,mor=78,wear=19,stk=3,camp=4),
        f("kb_lw_4", "Thiago Silva-Mendes", "Cobra", "Brazil", 27, "Orthodox", Archetype.KNOCKOUT_ARTIST, Discipline.KICKBOXING, Discipline.MMA, "div_kb_lw", "Lightweight", 3, false, w=19,l=2,d=0,ko=12,sub=0,dec=7, str=84,grp=54,wre=52,cli=88,pow=81,spd=86,crd=87,chn=83,hrt=87,iq=80,cut=69, star=64,mor=80,wear=16,stk=2,camp=4),

        // === GRAPPLING: OPENWEIGHT (4 incl. 1 Free Agent) ===
        f("bjj_ow_1", "Mateo Ferreira", "The Boa", "Brazil", 29, "Guard", Archetype.BJJ_WIZARD, Discipline.GRAPPLING, Discipline.MMA, "div_bjj_ow", "Openweight", 0, true, w=28,l=2,d=1,ko=0,sub=22,dec=6, str=58,grp=96,wre=86,cli=88,pow=82,spd=84,crd=92,chn=82,hrt=91,iq=95,cut=15, star=83,mor=92,wear=10,stk=8,camp=5, rivals=listOf("bjj_ow_2")),
        f("bjj_ow_2", "Owen Gallagher", "Heel Hook", "USA", 26, "Seated", Archetype.LEG_LOCK_SPECIALIST, Discipline.GRAPPLING, null, "div_bjj_ow", "Openweight", 1, false, w=24,l=3,d=0,ko=0,sub=19,dec=5, str=52,grp=94,wre=82,cli=80,pow=78,spd=86,crd=89,chn=78,hrt=88,iq=93,cut=18, star=81,mor=86,wear=11,stk=6,camp=5, rivals=listOf("bjj_ow_1")),
        f("bjj_ow_3", "Koji Takahashi", "Osoto", "Japan", 31, "Orthodox", Archetype.ALL_ROUNDER, Discipline.GRAPPLING, Discipline.MMA, "div_bjj_ow", "Openweight", 2, false, w=21,l=5,d=1,ko=0,sub=13,dec=8, str=62,grp=89,wre=90,cli=93,pow=86,spd=78,crd=88,chn=85,hrt=87,iq=88,cut=20, star=66,mor=75,wear=18,stk=-1,camp=4),
        f("bjj_ow_4", "Benoit Marchand", "Titan", "Canada", 27, "Guard", Archetype.LEG_LOCK_SPECIALIST, Discipline.GRAPPLING, Discipline.MMA, "div_bjj_ow", "Openweight", 0, false, FighterStatus.FREE_AGENT, "World trials winner", 0, w=18,l=2,d=0,ko=0,sub=14,dec=4, str=58,grp=90,wre=85,cli=84,pow=85,spd=81,crd=88,chn=82,hrt=86,iq=87,cut=22, star=70,mor=82,wear=9,stk=6,camp=4),

        // === GRAPPLING: -185 LBS (4) ===
        f("bjj_mw_1", "Gabriel Costa", "Anaconda", "Portugal", 24, "Orthodox", Archetype.DAGESTANI_WRESTLER, Discipline.GRAPPLING, Discipline.MMA, "div_bjj_mw", "Middleweight", 0, true, w=19,l=2,d=0,ko=0,sub=15,dec=4, str=55,grp=91,wre=90,cli=86,pow=84,spd=85,crd=89,chn=80,hrt=89,iq=88,cut=48, star=73,mor=88,wear=7,stk=6,camp=4),
        f("bjj_mw_2", "Elias Holm", "Nordic Clamp", "Norway", 27, "Orthodox", Archetype.ALL_ROUNDER, Discipline.GRAPPLING, null, "div_bjj_mw", "Middleweight", 1, false, w=17,l=3,d=0,ko=0,sub=11,dec=6, str=50,grp=88,wre=88,cli=87,pow=81,spd=80,crd=91,chn=79,hrt=86,iq=87,cut=44, star=64,mor=82,wear=10,stk=3,camp=4),
        f("bjj_mw_3", "Diego Santana", "Berimbolo", "Brazil", 25, "Seated", Archetype.BJJ_WIZARD, Discipline.GRAPPLING, null, "div_bjj_mw", "Middleweight", 2, false, w=20,l=4,d=0,ko=0,sub=14,dec=6, str=48,grp=90,wre=76,cli=78,pow=74,spd=89,crd=88,chn=76,hrt=82,iq=91,cut=38, star=68,mor=84,wear=9,stk=4,camp=4),
        f("bjj_mw_4", "Marcus Hale", "Lockdown", "USA", 28, "Half-Guard", Archetype.LEG_LOCK_SPECIALIST, Discipline.GRAPPLING, Discipline.MMA, "div_bjj_mw", "Middleweight", 3, false, w=14,l=3,d=0,ko=0,sub=10,dec=4, str=56,grp=85,wre=83,cli=82,pow=80,spd=79,crd=85,chn=80,hrt=84,iq=85,cut=51, star=60,mor=77,wear=11,stk=2,camp=4),

        // === GRAPPLING: -155 LBS (4) ===
        f("bjj_lw_1", "Lucas Oliveira", "Spider", "Brazil", 26, "Seated", Archetype.BJJ_WIZARD, Discipline.GRAPPLING, null, "div_bjj_lw", "Lightweight", 0, true, w=23,l=2,d=0,ko=0,sub=19,dec=4, str=49,grp=95,wre=79,cli=80,pow=74,spd=93,crd=94,chn=77,hrt=90,iq=94,cut=54, star=78,mor=91,wear=8,stk=7,camp=5),
        f("bjj_lw_2", "Ethan Cole", "Scramble", "USA", 24, "Orthodox", Archetype.DAGESTANI_WRESTLER, Discipline.GRAPPLING, Discipline.MMA, "div_bjj_lw", "Lightweight", 1, false, w=18,l=2,d=0,ko=0,sub=13,dec=5, str=54,grp=89,wre=92,cli=85,pow=77,spd=90,crd=93,chn=81,hrt=91,iq=87,cut=62, star=72,mor=87,wear=7,stk=5,camp=4),
        f("bjj_lw_3", "Haruto Sato", "Kani Basami", "Japan", 27, "Seated", Archetype.LEG_LOCK_SPECIALIST, Discipline.GRAPPLING, null, "div_bjj_lw", "Lightweight", 2, false, w=16,l=3,d=1,ko=0,sub=12,dec=4, str=46,grp=89,wre=77,cli=79,pow=72,spd=92,crd=88,chn=75,hrt=85,iq=90,cut=42, star=67,mor=81,wear=9,stk=3,camp=4),
        f("bjj_lw_4", "Tomas Rivera", "Slipstream", "Spain", 25, "Guard", Archetype.BJJ_WIZARD, Discipline.GRAPPLING, null, "div_bjj_lw", "Lightweight", 3, false, w=15,l=3,d=0,ko=0,sub=11,dec=4, str=51,grp=86,wre=80,cli=81,pow=75,spd=88,crd=89,chn=77,hrt=84,iq=84,cut=49, star=62,mor=80,wear=8,stk=2,camp=4)
    )

    private fun buildContracts(roster: List<Fighter>): List<Contract> {
        val signatureContracts = mapOf(
            "mma-hw-01" to Contract("ct_mma-hw-01", "mma-hw-01", Discipline.MMA.name, 3, 4, 450_000L, 450_000L, 4.5, true, -6, 225_000L, 1_350_000L, 75),
            "mma-hw-02" to Contract("ct_mma-hw-02", "mma-hw-02", Discipline.MMA.name, 4, 4, 220_000L, 220_000L, 0.0, true, -2, 110_000L, 660_000L, 65),
            "mma-hw-03" to Contract("ct_mma-hw-03", "mma-hw-03", Discipline.MMA.name, 2, 4, 160_000L, 160_000L, 0.0, true, -8, 80_000L, 480_000L, 65),
            "mma-lw-01" to Contract("ct_mma-lw-01", "mma-lw-01", Discipline.MMA.name, 3, 4, 500_000L, 500_000L, 5.0, true, -4, 250_000L, 1_500_000L, 80),
            "mma-lw-02" to Contract("ct_mma-lw-02", "mma-lw-02", Discipline.MMA.name, 2, 4, 650_000L, 350_000L, 4.0, false, -5, 325_000L, 1_950_000L, 80, "Non-exclusive crossover clause"),
            "mma-lw-03" to Contract("ct_mma-lw-03", "mma-lw-03", Discipline.MMA.name, 4, 4, 190_000L, 190_000L, 0.0, true, -1, 95_000L, 570_000L, 65),
            "box-hw-01" to Contract("ct_box-hw-01", "box-hw-01", Discipline.BOXING.name, 3, 4, 1_200_000L, 800_000L, 6.0, false, -3, 600_000L, 3_600_000L, 80, "Non-exclusive superfight clause"),
            "box-hw-02" to Contract("ct_box-hw-02", "box-hw-02", Discipline.BOXING.name, 3, 4, 600_000L, 400_000L, 2.0, true, -4, 300_000L, 1_800_000L, 70),
            "box-hw-03" to Contract("ct_box-hw-03", "box-hw-03", Discipline.BOXING.name, 2, 4, 450_000L, 350_000L, 1.5, true, -6, 225_000L, 1_350_000L, 70),
            "box-lw-01" to Contract("ct_box-lw-01", "box-lw-01", Discipline.BOXING.name, 4, 4, 850_000L, 650_000L, 5.0, true, -2, 425_000L, 2_550_000L, 80),
            "box-lw-02" to Contract("ct_box-lw-02", "box-lw-02", Discipline.BOXING.name, 3, 4, 500_000L, 400_000L, 2.5, true, -5, 250_000L, 1_500_000L, 70),
            "box-lw-03" to Contract("ct_box-lw-03", "box-lw-03", Discipline.BOXING.name, 3, 4, 300_000L, 250_000L, 0.0, true, -4, 150_000L, 900_000L, 65)
        )

        return roster.filter { it.statusEnum != FighterStatus.FREE_AGENT }.mapIndexed { idx, f ->
            signatureContracts[f.id] ?: run {
                val baseShow = when {
                    f.isChampion -> 220_000L + (f.starPower * 1_500L)
                    f.ranking == 1 -> 125_000L + (f.starPower * 900L)
                    else -> 55_000L + (f.starPower * 550L)
                }
                val roundedShow = (baseShow / 5_000L) * 5_000L
                val fightsLeft = if (idx % 5 == 0) 1 else (2 + idx % 3)
                Contract(
                    id = "ct_${f.id}",
                    fighterId = f.id,
                    discipline = f.primaryDiscipline,
                    fightsRemaining = fightsLeft,
                    totalFights = 4,
                    showPurse = roundedShow,
                    winBonus = ((roundedShow * 0.55) / 5_000L).toLong() * 5_000L,
                    ppvPointsPct = if (f.isChampion) 1.5 else 0.0,
                    exclusive = true,
                    signedWeek = -8,
                    signingBonus = roundedShow / 2,
                    buyoutClause = roundedShow * 3,
                    sponsorSplitPct = if (f.isChampion) 75 else 65
                )
            }
        }
    }

    private fun buildInitialEvents(): List<FightEvent> = listOf(
        FightEvent(
            id = "ev_mma_1",
            title = "Apex Dynasty 13",
            subtitle = "Volkov vs. Vance • Nurmagov vs. O’Connor",
            discipline = Discipline.MMA.name,
            week = 1,
            venue = "T-Mobile Hall",
            city = "Las Vegas, NV",
            arenaCapacity = 19_500,
            broadcastTier = BroadcastTier.STREAMING.name,
            hype = 90,
            marketingSpend = 150_000L,
            completed = false,
            eventType = EventType.PPV_MEGA_CARD.name,
            siteFee = 250_000L,
            bouts = listOf(
                Bout("b_m1_1", "div_mma_hw", Discipline.MMA.name, "mma-hw-01", "mma-hw-02", BoutSlot.MAIN_EVENT.name, true, 5, 5),
                Bout("b_m1_2", "div_mma_lw", Discipline.MMA.name, "mma-lw-01", "mma-lw-02", BoutSlot.CO_MAIN.name, true, 5, 5),
                Bout("b_m1_3", "div_mma_ww", Discipline.MMA.name, "mma_ww_1", "mma_ww_2", BoutSlot.MAIN_CARD.name, true, 5, 5)
            )
        ),
        FightEvent(
            id = "ev_box_1",
            title = "Crown Boxing Series 5",
            subtitle = "Sterling vs. Washington • Morales vs. Brooks",
            discipline = Discipline.BOXING.name,
            week = 3,
            venue = "Madison Arena",
            city = "New York, NY",
            arenaCapacity = 18_200,
            broadcastTier = BroadcastTier.STREAMING.name,
            hype = 86,
            marketingSpend = 110_000L,
            completed = false,
            eventType = EventType.PPV_MEGA_CARD.name,
            siteFee = 400_000L,
            bouts = listOf(
                Bout("b_b1_1", "div_box_hw", Discipline.BOXING.name, "box-hw-01", "box-hw-02", BoutSlot.MAIN_EVENT.name, true, 12, 3),
                Bout("b_b1_2", "div_box_lw", Discipline.BOXING.name, "box-lw-01", "box-lw-02", BoutSlot.CO_MAIN.name, true, 12, 3),
                Bout("b_b1_3", "div_box_mw", Discipline.BOXING.name, "box_mw_1", "box_mw_2", BoutSlot.MAIN_CARD.name, true, 12, 3)
            )
        ),
        FightEvent(
            id = "ev_kb_1",
            title = "Eight Limbs Grand Prix",
            subtitle = "Van Der Berg vs. Rattana",
            discipline = Discipline.KICKBOXING.name,
            week = 5,
            venue = "Saitama Dome Annex",
            city = "Tokyo, JP",
            arenaCapacity = 14_000,
            broadcastTier = BroadcastTier.STREAMING.name,
            hype = 78,
            marketingSpend = 70_000L,
            completed = false,
            eventType = EventType.INTERNATIONAL_STADIUM.name,
            siteFee = 850_000L,
            bouts = listOf(
                Bout("b_k1_1", "div_kb_mw", Discipline.KICKBOXING.name, "kb_mw_1", "kb_mw_2", BoutSlot.MAIN_EVENT.name, true, 5, 3),
                Bout("b_k1_2", "div_kb_hw", Discipline.KICKBOXING.name, "kb_hw_1", "kb_hw_2", BoutSlot.CO_MAIN.name, true, 5, 3),
                Bout("b_k1_3", "div_kb_lw", Discipline.KICKBOXING.name, "kb_lw_1", "kb_lw_2", BoutSlot.MAIN_CARD.name, true, 5, 3)
            )
        ),
        FightEvent(
            id = "ev_bjj_1",
            title = "Submission Dynasty Open",
            subtitle = "Ferreira vs. Gallagher • Sub-Only",
            discipline = Discipline.GRAPPLING.name,
            week = 7,
            venue = "Austin Fight Pavilion",
            city = "Austin, TX",
            arenaCapacity = 8_500,
            broadcastTier = BroadcastTier.STREAMING.name,
            hype = 74,
            marketingSpend = 45_000L,
            completed = false,
            eventType = EventType.BROADCAST_FIGHT_NIGHT.name,
            siteFee = 95_000L,
            bouts = listOf(
                Bout("b_g1_1", "div_bjj_ow", Discipline.GRAPPLING.name, "bjj_ow_1", "bjj_ow_2", BoutSlot.MAIN_EVENT.name, true, 1, 15),
                Bout("b_g1_2", "div_bjj_mw", Discipline.GRAPPLING.name, "bjj_mw_1", "bjj_mw_2", BoutSlot.CO_MAIN.name, true, 1, 15),
                Bout("b_g1_3", "div_bjj_lw", Discipline.GRAPPLING.name, "bjj_lw_1", "bjj_lw_2", BoutSlot.MAIN_CARD.name, true, 1, 15)
            )
        )
    )
}
