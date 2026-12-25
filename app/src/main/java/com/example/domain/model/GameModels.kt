package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PromotionState(
    val name: String,
    val tagline: String,
    val week: Int,
    val year: Int,
    val activeDisciplineFilter: String,
    val reputation: Int,
    val commissionStanding: Int,
    val fanBase: Long,
    val broadcastTier: String,
    val ticketPriceTier: Int, // 1=Accessible, 2=Standard, 3=Premium
    val ppvPriceDollars: Int,
    val headquarters: String,
    val totalEventsHeld: Int,
    val dayOfWeek: Int = 1
)

@JsonClass(generateAdapter = true)
data class FighterAttributes(
    val striking: Int,
    val grappling: Int,
    val wrestling: Int = 70,
    val clinch: Int = 70,
    val power: Int,
    val speed: Int,
    val cardio: Int,
    val chin: Int,
    val heart: Int = 78,
    val fightIq: Int,
    val weightCutDifficulty: Int = 45 // 10=Easy, 95=Extreme cut hazard
) {
    fun overallFor(discipline: Discipline): Int = when (discipline) {
        Discipline.MMA -> (striking * 0.16 + grappling * 0.14 + wrestling * 0.12 + clinch * 0.08 + power * 0.10 + speed * 0.10 + cardio * 0.10 + chin * 0.08 + heart * 0.06 + fightIq * 0.06).toInt()
        Discipline.BOXING -> (striking * 0.26 + clinch * 0.06 + power * 0.16 + speed * 0.15 + cardio * 0.12 + chin * 0.10 + heart * 0.07 + fightIq * 0.08).toInt()
        Discipline.KICKBOXING -> (striking * 0.25 + clinch * 0.14 + power * 0.15 + speed * 0.14 + cardio * 0.11 + chin * 0.08 + heart * 0.06 + fightIq * 0.07).toInt()
        Discipline.GRAPPLING -> (grappling * 0.34 + wrestling * 0.20 + clinch * 0.10 + cardio * 0.14 + fightIq * 0.12 + heart * 0.06 + speed * 0.04).toInt()
        Discipline.WRESTLING -> (wrestling * 0.38 + clinch * 0.22 + cardio * 0.16 + speed * 0.10 + heart * 0.08 + fightIq * 0.06).toInt()
        Discipline.BARE_KNUCKLE -> (striking * 0.25 + power * 0.19 + clinch * 0.14 + chin * 0.13 + heart * 0.11 + speed * 0.10 + cardio * 0.08).toInt()
        Discipline.SUMO -> (clinch * 0.32 + wrestling * 0.28 + power * 0.16 + heart * 0.14 + fightIq * 0.10).toInt()
        Discipline.COMBAT_SAMBO -> (wrestling * 0.20 + grappling * 0.18 + striking * 0.18 + clinch * 0.14 + power * 0.10 + cardio * 0.08 + heart * 0.06 + fightIq * 0.06).toInt()
    }.coerceIn(48, 99)
}

@JsonClass(generateAdapter = true)
data class FighterRecord(
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val koWins: Int,
    val subWins: Int,
    val decWins: Int
) {
    val display: String get() = if (draws > 0) "$wins-$losses-$draws" else "$wins-$losses"
}

@JsonClass(generateAdapter = true)
data class Fighter(
    val id: String,
    val name: String,
    val nickname: String,
    val nationality: String,
    val age: Int,
    val stance: String,
    val styleLabel: String,
    val primaryDiscipline: String,
    val secondaryDiscipline: String?,
    val divisionId: String,
    val weightClass: String,
    val status: String,
    val statusNote: String = "",
    val recoveryWeeks: Int = 0,
    val ranking: Int = 0,
    val isChampion: Boolean = false,
    val record: FighterRecord,
    val attributes: FighterAttributes,
    val drawPower: Int, // StarPower 1..100
    val morale: Int,
    val wear: Int,
    val streak: Int,
    val campQuality: Int,
    val drugFlags: Int = 0,
    val lastResultNote: String = "",
    val archetype: String = Archetype.ALL_ROUNDER.label,
    val rivals: List<String> = emptyList(),
    val medicalSuspensionDays: Int = 0,
    val drugSuspensionMonths: Int = 0,
    val potentialCeiling: Int = 0,
    val consecutiveKoLosses: Int = 0,
    val peakStarPower: Int = 0,
    val careerTitleDefenses: Int = 0,
    val gender: String = "Men",
    val gymAffiliation: String = "",
    val bodyWeightLbs: Int = 0,
    val sumoRank: SumoRank? = null
) {
    val disciplineEnum: Discipline get() = Discipline.entries.firstOrNull { it.name == primaryDiscipline } ?: Discipline.MMA
    val secondaryDisciplineEnum: Discipline? get() = secondaryDiscipline?.let { code -> Discipline.entries.firstOrNull { it.name == code } }
    val statusEnum: FighterStatus get() = FighterStatus.entries.firstOrNull { it.name == status } ?: FighterStatus.ACTIVE
    val starPower: Int get() = drawPower
    val overall: Int get() = attributes.overallFor(disciplineEnum)
    val effectivePotential: Int
        get() = if (potentialCeiling > 0) potentialCeiling else when {
            age <= 24 -> (overall + 12).coerceIn(overall, 96)
            age <= 27 -> (overall + 6).coerceIn(overall, 95)
            else -> overall
        }
    val careerPhase: String
        get() = when {
            statusEnum == FighterStatus.RETIRED -> "Retired Legend"
            age <= 25 -> "Rising Prospect"
            age <= 31 -> "Peak Prime"
            age <= 35 -> "Seasoned Veteran"
            else -> "Aging Decline"
        }
    val isAvailableToFight: Boolean
        get() = statusEnum == FighterStatus.ACTIVE && recoveryWeeks == 0 && medicalSuspensionDays == 0 && drugSuspensionMonths == 0
    fun canCompeteIn(discipline: Discipline): Boolean =
        primaryDiscipline == discipline.name || secondaryDiscipline == discipline.name
    fun isRivalWith(otherId: String): Boolean = rivals.contains(otherId)
}

@JsonClass(generateAdapter = true)
data class Division(
    val id: String,
    val name: String,
    val shortName: String,
    val discipline: String,
    val weightLimitLbs: Int,
    val championId: String?,
    val interimChampionId: String?,
    val titleDefenses: Int,
    val contenderIds: List<String>,
    val gender: String = "Men"
) {
    val disciplineEnum: Discipline get() = Discipline.entries.firstOrNull { it.name == discipline } ?: Discipline.MMA
}

@JsonClass(generateAdapter = true)
data class Contract(
    val id: String,
    val fighterId: String,
    val discipline: String,
    val fightsRemaining: Int,
    val totalFights: Int,
    val showPurse: Long,
    val winBonus: Long,
    val ppvPointsPct: Double,
    val exclusive: Boolean,
    val signedWeek: Int,
    val signingBonus: Long = 0L,
    val buyoutClause: Long = 0L,
    val sponsorSplitPct: Int = 70,
    val moraleImpactNote: String = ""
)

@JsonClass(generateAdapter = true)
data class Bout(
    val id: String,
    val divisionId: String,
    val discipline: String,
    val redFighterId: String,
    val blueFighterId: String,
    val slot: String,
    val isTitleFight: Boolean,
    val rounds: Int,
    val roundMinutes: Int,
    val purseBonus: Long = 0L,
    val completed: Boolean = false,
    val resultId: String? = null,
    val gender: String = "Men"
) {
    val disciplineEnum: Discipline get() = Discipline.entries.firstOrNull { it.name == discipline } ?: Discipline.MMA
    val slotEnum: BoutSlot get() = BoutSlot.entries.firstOrNull { it.name == slot } ?: BoutSlot.MAIN_CARD
}

@JsonClass(generateAdapter = true)
data class FightEvent(
    val id: String,
    val title: String,
    val subtitle: String,
    val discipline: String,
    val week: Int,
    val venue: String,
    val city: String,
    val arenaCapacity: Int,
    val broadcastTier: String,
    val hype: Int,
    val marketingSpend: Long,
    val completed: Boolean,
    val bouts: List<Bout>,
    val actualGateRevenue: Long = 0L,
    val actualPpvBuys: Long = 0L,
    val actualPpvRevenue: Long = 0L,
    val actualTotalPayout: Long = 0L,
    val attendance: Int = 0,
    val eventType: String = EventType.BROADCAST_FIGHT_NIGHT.name,
    val siteFee: Long = 0L,
    val isMixedRules: Boolean = false,
    val isCoPromoted: Boolean = false,
    val coPromoPartner: String = "",
    val ppvSplitPct: Int = 100,
    val coPromoRuleset: String = "",
    val coPromoBuyrateMultiplier: Double = 1.0
) {
    val disciplineEnum: Discipline get() = Discipline.entries.firstOrNull { it.name == discipline } ?: Discipline.MMA
    val broadcastEnum: BroadcastTier get() = BroadcastTier.entries.firstOrNull { it.name == broadcastTier } ?: BroadcastTier.REGIONAL
    val eventTypeEnum: EventType get() = EventType.entries.firstOrNull { it.name == eventType } ?: EventType.BROADCAST_FIGHT_NIGHT
    val cardFormatLabel: String get() = when {
        isCoPromoted -> "CO-PROMO"
        isMixedRules -> "MIXED-RULES"
        else -> disciplineEnum.shortCode
    }
}

@JsonClass(generateAdapter = true)
data class CommissionPolicyLog(
    val id: String,
    val week: Int,
    val title: String,
    val detail: String,
    val positive: Boolean
)

@JsonClass(generateAdapter = true)
data class SuspensionEntry(
    val fighterId: String,
    val fighterName: String,
    val reason: String,
    val weeksRemaining: Int,
    val fineAmount: Long,
    val appealSubmitted: Boolean
)

@JsonClass(generateAdapter = true)
data class CommissionState(
    val testingPolicy: String,
    val gloveSafetyStandard: String,
    val refStrictness: Int,
    val sanctioningFeePct: Double,
    val weighInToleranceLbs: Double,
    val transparencyScore: Int,
    val activeSuspensions: List<SuspensionEntry>,
    val auditLogs: List<CommissionPolicyLog>
) {
    val testingEnum: TestingPolicy get() = TestingPolicy.entries.firstOrNull { it.name == testingPolicy } ?: TestingPolicy.STANDARD
}

@JsonClass(generateAdapter = true)
data class Headline(
    val id: String,
    val week: Int,
    val category: String,
    val title: String,
    val body: String,
    val discipline: String? = null
)

@JsonClass(generateAdapter = true)
data class Rivalry(
    val id: String,
    val fighterAId: String,
    val fighterBId: String,
    val discipline: String,
    val heat: Int,
    val tagline: String,
    val active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class MediaState(
    val socialSentiment: Int,
    val trendingTopic: String,
    val hypeMultiplier: Double,
    val headlines: List<Headline>,
    val rivalries: List<Rivalry>,
    val socialFeed: List<SocialPost> = emptyList()
)

@JsonClass(generateAdapter = true)
data class FinancialTransaction(
    val id: String,
    val week: Int,
    val label: String,
    val category: String,
    val amount: Long,
    val type: String
)

@JsonClass(generateAdapter = true)
data class EventFinanceSnapshot(
    val eventTitle: String,
    val week: Int,
    val revenue: Long,
    val expenses: Long,
    val gateRevenue: Long = 0L,
    val ppvRevenue: Long = 0L,
    val broadcastRevenue: Long = 0L,
    val siteFee: Long = 0L,
    val purses: Long = 0L,
    val bonuses: Long = 0L,
    val productionCost: Long = 0L
)

@JsonClass(generateAdapter = true)
data class FinancesState(
    val cashBalance: Long,
    val totalRevenue: Long,
    val totalExpenses: Long,
    val gateRevenueTotal: Long,
    val ppvRevenueTotal: Long,
    val broadcastRevenueTotal: Long,
    val sponsorRevenueTotal: Long,
    val purseExpenseTotal: Long,
    val opsExpenseTotal: Long,
    val weeklySponsorIncome: Long,
    val transactions: List<FinancialTransaction>,
    val eventSnapshots: List<EventFinanceSnapshot>,
    val activeMediaDealId: String = "deal_regional",
    val mediaDealYearsLeft: Int = 2,
    val mediaDealLabel: String = "Regional Cable Network",
    val mediaDealMinStarPower: Int = 65
)

@JsonClass(generateAdapter = true)
data class CrisisOption(
    val id: String,
    val label: String,
    val consequenceHint: String,
    val cashDelta: Long = 0L,
    val reputationDelta: Int = 0,
    val commissionDelta: Int = 0,
    val hypeDelta: Int = 0,
    val moraleDelta: Int = 0,
    val suspendFighterWeeks: Int = 0,
    val injureFighterWeeks: Int = 0,
    val fineAmount: Long = 0L,
    val resolutionSummary: String,
    val rivalryHeatDelta: Int = 0,
    val outcomeDialogue: String = "",
    val toneTag: String = ""
)

@JsonClass(generateAdapter = true)
data class Crisis(
    val id: String,
    val week: Int,
    val title: String,
    val description: String,
    val severity: String,
    val category: String,
    val relatedFighterId: String? = null,
    val relatedEventId: String? = null,
    val options: List<CrisisOption>,
    val resolved: Boolean = false,
    val resolvedSummary: String = "",
    val dialogue: List<String> = emptyList(),
    val speakerTag: String = "",
    val relatedOpponentId: String? = null
) {
    val severityEnum: CrisisSeverity get() = CrisisSeverity.entries.firstOrNull { it.name == severity } ?: CrisisSeverity.MEDIUM
}

@JsonClass(generateAdapter = true)
data class BoutResultRecord(
    val id: String,
    val eventId: String,
    val eventTitle: String,
    val week: Int,
    val discipline: String,
    val divisionId: String,
    val redFighterId: String,
    val redFighterName: String,
    val blueFighterId: String,
    val blueFighterName: String,
    val winnerId: String?,
    val winnerName: String,
    val method: String,
    val finishRound: Int,
    val finishClock: String,
    val scorecards: List<String>,
    val isTitleFight: Boolean,
    val excitementScore: Int,
    val bonusTag: String = ""
)

@JsonClass(generateAdapter = true)
data class TitleLineageEntry(
    val divisionId: String,
    val divisionName: String,
    val discipline: String,
    val championName: String,
    val wonWeek: Int,
    val defenses: Int
)

@JsonClass(generateAdapter = true)
data class HallOfFameEntry(
    val id: String,
    val fighterId: String,
    val fighterName: String,
    val nickname: String,
    val discipline: String,
    val recordDisplay: String,
    val titlesLabel: String,
    val inductedWeek: Int,
    val inductionQuote: String,
    val careerPeakStarPower: Int = 85,
    val titleDefensesCount: Int = 0,
    val signatureWins: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class HistoryState(
    val boutResults: List<BoutResultRecord>,
    val titleLineage: List<TitleLineageEntry>,
    val milestones: List<String>,
    val hallOfFame: List<HallOfFameEntry> = emptyList(),
    val annualAwards: List<AnnualAwardsCeremony> = emptyList(),
    val activePrestigePerk: String = "",
    val hofInductionQueue: List<String> = emptyList(),
    val annualLifecycleReports: List<AnnualLifecycleReport> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GameState(
    val schemaVersion: Int = 3,
    val savedAtMillis: Long = System.currentTimeMillis(),
    val promotion: PromotionState,
    val roster: List<Fighter>,
    val divisions: List<Division>,
    val events: List<FightEvent>,
    val contracts: List<Contract>,
    val commission: CommissionState,
    val media: MediaState,
    val finances: FinancesState,
    val crises: List<Crisis>,
    val history: HistoryState,
    val feederLeague: FeederLeagueState = FeederLeagueState(),
    val rankingLedger: RankingLedger = RankingLedger(),
    val tournaments: List<Tournament> = emptyList(),
    val performanceInstitute: PerformanceInstituteState = PerformanceInstituteState(),
    val gyms: List<GymCamp> = emptyList(),
    val recurringDeals: RecurringDealsState = RecurringDealsState()
)
