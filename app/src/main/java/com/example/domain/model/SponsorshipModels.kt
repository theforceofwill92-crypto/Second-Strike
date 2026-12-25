package com.example.domain.model

import com.squareup.moshi.JsonClass

enum class SponsorSlotType(val label: String, val shortLabel: String) {
    CANVAS_CENTER("Canvas / Mat Center", "CANVAS / MAT"),
    BROADCAST_CLOCK("Broadcast Clock & Replay", "CLOCK & REPLAY"),
    GEAR_HYDRATION("Official Fight Gear & Hydration", "GEAR & HYDRATION")
}

enum class SponsorClauseType(val label: String) {
    NO_PED_90_DAYS("Zero PED failures in 90 days"),
    MIN_1_EVENT_MONTH("At least 1 event per month"),
    HIGH_SENTIMENT("Fan sentiment ≥ 55%"),
    MULTI_DISCIPLINE("Showcase ≥ 2 disciplines/mo")
}

data class SponsorBrand(
    val id: String,
    val name: String,
    val tagline: String,
    val slotType: SponsorSlotType,
    val baseMonthlyRetainer: Long,
    val minPrestige: Int,
    val clauseType: SponsorClauseType,
    val clauseLabel: String
)

enum class TvContractType(val label: String, val shortCode: String) {
    REGIONAL_CABLE("Regional Cable", "REGIONAL"),
    GLOBAL_STREAMING("Global Streaming", "STREAMING"),
    HYBRID_PPV("Hybrid PPV-Share", "HYBRID PPV")
}

@JsonClass(generateAdapter = true)
data class ActiveSponsorContract(
    val slot: String, // SponsorSlotType.name
    val brandId: String,
    val brandName: String,
    val monthlyRetainer: Long,
    val clauseType: String, // SponsorClauseType.name
    val clauseLabel: String,
    val monthsRemaining: Int,
    val lastPayoutStatus: String = "PENDING" // PENDING, FULL, PENALTY_50
) {
    val slotEnum: SponsorSlotType
        get() = SponsorSlotType.entries.firstOrNull { it.name == slot } ?: SponsorSlotType.CANVAS_CENTER

    val clauseEnum: SponsorClauseType
        get() = SponsorClauseType.entries.firstOrNull { it.name == clauseType } ?: SponsorClauseType.MIN_1_EVENT_MONTH
}

@JsonClass(generateAdapter = true)
data class ActiveTvContract(
    val partnerName: String,
    val contractType: String, // TvContractType.name
    val monthsRemaining: Int,
    val totalMonths: Int,
    val monthlyBaseFee: Long,
    val ppvSharePct: Double,
    val monthlyEventQuota: Int,
    val minMainEventStarPower: Int,
    val requiredDisciplinesPerMonth: Int,
    val renewalBonus: Long,
    val earlyTerminationPenalty: Long,
    val deliverablesMetMonths: Int = 0,
    val lastMonthStatus: String = "ACTIVE"
) {
    val typeEnum: TvContractType
        get() = TvContractType.entries.firstOrNull { it.name == contractType } ?: TvContractType.REGIONAL_CABLE
}

@JsonClass(generateAdapter = true)
data class MonthlyRecurringLog(
    val year: Int,
    val month: Int,
    val sponsorGross: Long,
    val sponsorNet: Long,
    val tvBasePaid: Long,
    val tvPenalty: Long,
    val renewalBonusPaid: Long = 0L,
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
data class RecurringDealsState(
    val sponsors: List<ActiveSponsorContract> = emptyList(),
    val activeTvContract: ActiveTvContract? = null,
    val lastProcessedMonthKey: String = "",
    val lastPedFailureWeek: Int = -99,
    val eventsThisMonth: Int = 0,
    val disciplinesThisMonth: List<String> = emptyList(),
    val maxMainEventStarThisMonth: Int = 0,
    val monthlyLogs: List<MonthlyRecurringLog> = emptyList()
)
