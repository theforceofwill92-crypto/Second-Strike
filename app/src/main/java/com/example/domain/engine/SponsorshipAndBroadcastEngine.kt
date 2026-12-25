package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class TvNegotiationOffer(
    val id: String,
    val partnerName: String,
    val type: TvContractType,
    val monthlyBaseFee: Long,
    val ppvSharePct: Double,
    val monthlyEventQuota: Int,
    val minMainEventStarPower: Int,
    val requiredDisciplinesPerMonth: Int,
    val renewalBonus: Long,
    val earlyTerminationPenalty: Long,
    val summary: String
)

/**
 * Corporate Sponsorships (3 slots, 8 fictional brands, compliance clause penalties)
 * & Recurring TV / Streaming Rights Engine processed on the 1st of every in-game month.
 * Feeds directly into existing FinancesState ledger & totals (zero duplicated P&L tables).
 */
object SponsorshipAndBroadcastEngine {

    val sponsorCatalog: List<SponsorBrand> = listOf(
        // Slot 1: Canvas / Mat Center (3 brands)
        SponsorBrand(
            "sp_apex_alloy", "Apex Alloy Co.", "Heavy industrial framing on the mat center",
            SponsorSlotType.CANVAS_CENTER, 95_000L, 40,
            SponsorClauseType.MIN_1_EVENT_MONTH, "At least 1 event/mo (else -50%)"
        ),
        SponsorBrand(
            "sp_ironveil", "IronVeil Energy", "Center-canvas lightning branding across global PPV",
            SponsorSlotType.CANVAS_CENTER, 145_000L, 58,
            SponsorClauseType.NO_PED_90_DAYS, "Zero PED failures in 90d (else -50%)"
        ),
        SponsorBrand(
            "sp_kuroda", "Kuroda Optics", "Precision Dohyo & Octagon broadcast optics",
            SponsorSlotType.CANVAS_CENTER, 175_000L, 68,
            SponsorClauseType.MULTI_DISCIPLINE, "≥ 2 disciplines/mo (else -50%)"
        ),
        // Slot 2: Broadcast Clock & Replay (2 brands)
        SponsorBrand(
            "sp_chronovault", "ChronoVault Labs", "Official round clock & instant-replay graphic",
            SponsorSlotType.BROADCAST_CLOCK, 80_000L, 35,
            SponsorClauseType.MIN_1_EVENT_MONTH, "At least 1 event/mo (else -50%)"
        ),
        SponsorBrand(
            "sp_pulseline", "PulseLine Telemetry", "Live heart-rate & strike-speed replay HUD",
            SponsorSlotType.BROADCAST_CLOCK, 125_000L, 55,
            SponsorClauseType.HIGH_SENTIMENT, "Fan sentiment ≥ 55% (else -50%)"
        ),
        // Slot 3: Official Fight Gear & Hydration (3 brands)
        SponsorBrand(
            "sp_vanguard", "Vanguard Tape & Wrap", "Corner tape, wraps & hand-protection supplier",
            SponsorSlotType.GEAR_HYDRATION, 68_000L, 30,
            SponsorClauseType.MIN_1_EVENT_MONTH, "At least 1 event/mo (else -50%)"
        ),
        SponsorBrand(
            "sp_onyx_hydro", "Onyx HydroFuel", "Official fight-week electrolyte & rehydration partner",
            SponsorSlotType.GEAR_HYDRATION, 110_000L, 50,
            SponsorClauseType.NO_PED_90_DAYS, "Zero PED failures in 90d (else -50%)"
        ),
        SponsorBrand(
            "sp_titangrip", "TitanGrip Fightwear", "Custom 4oz/8oz/10oz gloves, rashguards & kurtkas",
            SponsorSlotType.GEAR_HYDRATION, 140_000L, 64,
            SponsorClauseType.MULTI_DISCIPLINE, "≥ 2 disciplines/mo (else -50%)"
        )
    )

    fun avgRosterStarPower(state: GameState): Int {
        val active = state.roster.filter { it.statusEnum != FighterStatus.RETIRED && it.statusEnum != FighterStatus.FREE_AGENT }
        if (active.isEmpty()) return 60
        return active.map { it.drawPower }.average().roundToInt()
    }

    fun scaledRetainer(state: GameState, brand: SponsorBrand): Long {
        val avgStar = avgRosterStarPower(state)
        val mult = (0.65 + state.promotion.reputation * 0.008) * (0.65 + avgStar * 0.008)
        return ((brand.baseMonthlyRetainer * mult) / 5_000L).roundToLong() * 5_000L
    }

    fun signSponsor(state: GameState, brandId: String, termMonths: Int = 6): Pair<GameState, String> {
        val brand = sponsorCatalog.firstOrNull { it.id == brandId } ?: return state to "Sponsor brand not found."
        if (state.promotion.reputation < brand.minPrestige) {
            return state to "${brand.name} requires prestige ≥ ${brand.minPrestige} (current: ${state.promotion.reputation})."
        }
        val retainer = scaledRetainer(state, brand)
        val contract = ActiveSponsorContract(
            slot = brand.slotType.name,
            brandId = brand.id,
            brandName = brand.name,
            monthlyRetainer = retainer,
            clauseType = brand.clauseType.name,
            clauseLabel = brand.clauseLabel,
            monthsRemaining = termMonths.coerceIn(3, 12)
        )
        val updatedSponsors = state.recurringDeals.sponsors.filter { it.slot != brand.slotType.name } + contract
        val hd = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "BUSINESS",
            "SPONSOR SIGNED: ${brand.name} (${brand.slotType.shortLabel})",
            "${DynastyEngine.formatMoneyShort(retainer)}/mo retainer over $termMonths months. Clause: ${brand.clauseLabel}."
        )
        return state.copy(
            recurringDeals = state.recurringDeals.copy(sponsors = updatedSponsors),
            media = state.media.copy(headlines = (listOf(hd) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to "Signed ${brand.name} for ${DynastyEngine.formatMoneyShort(retainer)}/mo (${brand.slotType.shortLabel})!"
    }

    fun terminateSponsor(state: GameState, slot: SponsorSlotType): Pair<GameState, String> {
        val existing = state.recurringDeals.sponsors.firstOrNull { it.slot == slot.name }
            ?: return state to "No active sponsor in ${slot.shortLabel}."
        val updated = state.recurringDeals.sponsors.filter { it.slot != slot.name }
        return state.copy(
            recurringDeals = state.recurringDeals.copy(sponsors = updated),
            savedAtMillis = System.currentTimeMillis()
        ) to "Ended ${existing.brandName} deal (${slot.shortLabel})."
    }

    fun buildTvNegotiationOffers(state: GameState, termMonths: Int = 6): List<TvNegotiationOffer> {
        val prestige = state.promotion.reputation
        val top5 = FinanceBroadcastEngine.topStarPowerAverage(state)
        val scale = (0.55 + prestige * 0.009) * (0.55 + top5 * 0.009)
        val cleanTerm = termMonths.coerceIn(3, 12)
        return listOf(
            TvNegotiationOffer(
                id = "tv_regional",
                partnerName = "Tri-State Fight Cable",
                type = TvContractType.REGIONAL_CABLE,
                monthlyBaseFee = ((140_000L * scale) / 5_000L).roundToLong() * 5_000L,
                ppvSharePct = 0.0,
                monthlyEventQuota = 1,
                minMainEventStarPower = 62,
                requiredDisciplinesPerMonth = 1,
                renewalBonus = ((80_000L * cleanTerm / 6.0) / 5_000L).roundToLong() * 5_000L,
                earlyTerminationPenalty = 120_000L,
                summary = "1 event/mo • Main event star ≥ 62 • Predictable cable base"
            ),
            TvNegotiationOffer(
                id = "tv_streaming",
                partnerName = "Pulse+ Global Stream",
                type = TvContractType.GLOBAL_STREAMING,
                monthlyBaseFee = ((260_000L * scale) / 5_000L).roundToLong() * 5_000L,
                ppvSharePct = 5.0,
                monthlyEventQuota = 1,
                minMainEventStarPower = 72,
                requiredDisciplinesPerMonth = 2,
                renewalBonus = ((180_000L * cleanTerm / 6.0) / 5_000L).roundToLong() * 5_000L,
                earlyTerminationPenalty = 240_000L,
                summary = "1 event/mo • ≥ 2 disciplines/mo • Main star ≥ 72 • +5% PPV share"
            ),
            TvNegotiationOffer(
                id = "tv_hybrid_ppv",
                partnerName = "Sovereign Combat PPV",
                type = TvContractType.HYBRID_PPV,
                monthlyBaseFee = ((340_000L * scale) / 5_000L).roundToLong() * 5_000L,
                ppvSharePct = 12.5,
                monthlyEventQuota = 2,
                minMainEventStarPower = 78,
                requiredDisciplinesPerMonth = 2,
                renewalBonus = ((320_000L * cleanTerm / 6.0) / 5_000L).roundToLong() * 5_000L,
                earlyTerminationPenalty = 400_000L,
                summary = "2 events/mo • ≥ 2 disciplines/mo • Main star ≥ 78 • +12.5% PPV share"
            )
        )
    }

    fun signTvContract(state: GameState, offer: TvNegotiationOffer, termMonths: Int): Pair<GameState, String> {
        val cleanTerm = termMonths.coerceIn(3, 12)
        val penalty = state.recurringDeals.activeTvContract?.earlyTerminationPenalty ?: 0L
        val txList = state.finances.transactions.toMutableList()
        if (penalty > 0L) {
            txList.add(0, FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "Early Termination Penalty (${state.recurringDeals.activeTvContract?.partnerName})", "Broadcast", penalty, TransactionType.EXPENSE.name))
        }
        val activeTv = ActiveTvContract(
            partnerName = offer.partnerName,
            contractType = offer.type.name,
            monthsRemaining = cleanTerm,
            totalMonths = cleanTerm,
            monthlyBaseFee = offer.monthlyBaseFee,
            ppvSharePct = offer.ppvSharePct,
            monthlyEventQuota = offer.monthlyEventQuota,
            minMainEventStarPower = offer.minMainEventStarPower,
            requiredDisciplinesPerMonth = offer.requiredDisciplinesPerMonth,
            renewalBonus = offer.renewalBonus,
            earlyTerminationPenalty = offer.earlyTerminationPenalty,
            deliverablesMetMonths = 0,
            lastMonthStatus = "SIGNED"
        )
        val tier = when (offer.type) {
            TvContractType.REGIONAL_CABLE -> BroadcastTier.REGIONAL.name
            TvContractType.GLOBAL_STREAMING -> BroadcastTier.STREAMING.name
            TvContractType.HYBRID_PPV -> BroadcastTier.GLOBAL_PPV.name
        }
        val hd = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "BUSINESS",
            "TV RIGHTS DEAL: ${offer.partnerName} ($cleanTerm Months)",
            "${DynastyEngine.formatMoneyShort(offer.monthlyBaseFee)}/mo base + ${offer.ppvSharePct}% PPV share. Quota: ${offer.monthlyEventQuota} event(s)/mo."
        )
        val updated = state.copy(
            promotion = state.promotion.copy(broadcastTier = tier),
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - penalty,
                totalExpenses = state.finances.totalExpenses + penalty,
                opsExpenseTotal = state.finances.opsExpenseTotal + penalty,
                mediaDealLabel = offer.partnerName,
                mediaDealMinStarPower = offer.minMainEventStarPower,
                transactions = txList.take(60)
            ),
            recurringDeals = state.recurringDeals.copy(activeTvContract = activeTv),
            media = state.media.copy(headlines = (listOf(hd) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        )
        val penNote = if (penalty > 0L) " (paid ${DynastyEngine.formatMoneyShort(penalty)} exit fee)" else ""
        return updated to "Signed ${offer.partnerName} (${DynastyEngine.formatMoneyShort(offer.monthlyBaseFee)}/mo x ${cleanTerm}m)$penNote!"
    }

    fun terminateTvContract(state: GameState): Pair<GameState, String> {
        val active = state.recurringDeals.activeTvContract ?: return state to "No active recurring TV contract."
        val pen = active.earlyTerminationPenalty
        val tx = FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "TV Exit Penalty: ${active.partnerName}", "Broadcast", pen, TransactionType.EXPENSE.name)
        return state.copy(
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - pen,
                totalExpenses = state.finances.totalExpenses + pen,
                opsExpenseTotal = state.finances.opsExpenseTotal + pen,
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            recurringDeals = state.recurringDeals.copy(activeTvContract = null),
            savedAtMillis = System.currentTimeMillis()
        ) to "Terminated ${active.partnerName} (-${DynastyEngine.formatMoneyShort(pen)} early-exit penalty)."
    }

    fun recordCompletedEvent(state: GameState, session: LiveFightNightSession): GameState {
        val discs = session.simulatedBouts.map { it.bout.discipline }.distinct()
        val mainBout = session.simulatedBouts.lastOrNull()
        val mainStar = if (mainBout != null) maxOf(mainBout.redFighter.drawPower, mainBout.blueFighter.drawPower) else 0
        val rd = state.recurringDeals
        return state.copy(
            recurringDeals = rd.copy(
                eventsThisMonth = rd.eventsThisMonth + 1,
                disciplinesThisMonth = (rd.disciplinesThisMonth + discs).distinct(),
                maxMainEventStarThisMonth = maxOf(rd.maxMainEventStarThisMonth, mainStar)
            )
        )
    }

    fun recordPedFailure(state: GameState): GameState =
        state.copy(recurringDeals = state.recurringDeals.copy(lastPedFailureWeek = state.promotion.week))

    /** Runs automatically on the 1st of every in-game month (or on demand for testing). */
    fun processMonthlyRecurringIfDue(state: GameState, forceNow: Boolean = false): Pair<GameState, String?> {
        val monthIdx = (((state.promotion.week - 1) % 52) / 4) + 1 // 1..13 -> clamp to 1..12
        val month = monthIdx.coerceIn(1, 12)
        val monthKey = "${state.promotion.year}-$month"
        val rd = state.recurringDeals
        if (!forceNow && rd.lastProcessedMonthKey == monthKey) return state to null

        var sponsorGross = 0L
        var sponsorNet = 0L
        var penaltyCount = 0
        val nextSponsors = rd.sponsors.mapNotNull { sc ->
            sponsorGross += sc.monthlyRetainer
            val breached = when (sc.clauseEnum) {
                SponsorClauseType.NO_PED_90_DAYS -> (state.promotion.week - rd.lastPedFailureWeek) in 0..12
                SponsorClauseType.MIN_1_EVENT_MONTH -> rd.eventsThisMonth < 1
                SponsorClauseType.HIGH_SENTIMENT -> state.media.socialSentiment < 55
                SponsorClauseType.MULTI_DISCIPLINE -> rd.disciplinesThisMonth.distinct().size < 2
            }
            val payout = if (breached) { penaltyCount++; sc.monthlyRetainer / 2 } else sc.monthlyRetainer
            sponsorNet += payout
            val left = sc.monthsRemaining - 1
            if (left <= 0) null else sc.copy(monthsRemaining = left, lastPayoutStatus = if (breached) "PENALTY_50" else "FULL")
        }

        var tvPaid = 0L
        var tvPenalty = 0L
        var renewalBonusPaid = 0L
        val nextTv = rd.activeTvContract?.let { tv ->
            val quotaMet = rd.eventsThisMonth >= tv.monthlyEventQuota
            val starMet = rd.eventsThisMonth == 0 || rd.maxMainEventStarThisMonth >= tv.minMainEventStarPower
            val discMet = rd.disciplinesThisMonth.distinct().size >= tv.requiredDisciplinesPerMonth
            val metAll = quotaMet && starMet && discMet
            if (metAll) {
                tvPaid = tv.monthlyBaseFee
            } else {
                tvPaid = (tv.monthlyBaseFee * 0.75).roundToLong()
                tvPenalty = tv.monthlyBaseFee - tvPaid
            }
            val left = tv.monthsRemaining - 1
            if (left <= 0) {
                if (tv.deliverablesMetMonths + (if (metAll) 1 else 0) >= tv.totalMonths - 1) {
                    renewalBonusPaid = tv.renewalBonus
                }
                null
            } else {
                tv.copy(
                    monthsRemaining = left,
                    deliverablesMetMonths = tv.deliverablesMetMonths + if (metAll) 1 else 0,
                    lastMonthStatus = if (metAll) "FULL" else "SHORTFALL"
                )
            }
        }

        val totalCashIn = sponsorNet + tvPaid + renewalBonusPaid
        val newTx = mutableListOf<FinancialTransaction>()
        if (sponsorNet > 0L) {
            val tag = if (penaltyCount > 0) " ($penaltyCount clause cut -50%)" else ""
            newTx += FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "Monthly Sponsors (${nextSponsors.size} active)$tag", "Sponsor", sponsorNet, TransactionType.REVENUE.name)
        }
        if (tvPaid > 0L) {
            newTx += FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "Monthly TV Rights (${rd.activeTvContract?.partnerName ?: ""})", "Broadcast", tvPaid, TransactionType.REVENUE.name)
        }
        if (renewalBonusPaid > 0L) {
            newTx += FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "TV Contract Completion Renewal Bonus", "Broadcast", renewalBonusPaid, TransactionType.REVENUE.name)
        }

        val logNote = buildString {
            if (penaltyCount > 0) append("$penaltyCount sponsor clause penalty (-50%). ")
            if (tvPenalty > 0L) append("TV deliverable shortfall (-${DynastyEngine.formatMoneyShort(tvPenalty)}). ")
            if (renewalBonusPaid > 0L) append("Renewal bonus +${DynastyEngine.formatMoneyShort(renewalBonusPaid)}!")
            if (isEmpty()) append("All recurring clauses met.")
        }.trim()

        val log = MonthlyRecurringLog(state.promotion.year, month, sponsorGross, sponsorNet, tvPaid, tvPenalty, renewalBonusPaid, logNote)
        val updated = state.copy(
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance + totalCashIn,
                totalRevenue = state.finances.totalRevenue + totalCashIn,
                sponsorRevenueTotal = state.finances.sponsorRevenueTotal + sponsorNet,
                broadcastRevenueTotal = state.finances.broadcastRevenueTotal + tvPaid + renewalBonusPaid,
                transactions = (newTx + state.finances.transactions).take(60)
            ),
            recurringDeals = rd.copy(
                sponsors = nextSponsors,
                activeTvContract = nextTv,
                lastProcessedMonthKey = monthKey,
                eventsThisMonth = 0,
                disciplinesThisMonth = emptyList(),
                maxMainEventStarThisMonth = 0,
                monthlyLogs = (listOf(log) + rd.monthlyLogs).take(12)
            ),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to if (totalCashIn > 0L || rd.sponsors.isNotEmpty() || rd.activeTvContract != null) {
            "1st of Month Payout: +${DynastyEngine.formatMoneyShort(totalCashIn)} ($logNote)"
        } else null
    }
}
