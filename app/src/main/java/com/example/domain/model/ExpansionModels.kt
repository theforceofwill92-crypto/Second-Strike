package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FeederProspect(
    val id: String,
    val name: String,
    val nickname: String,
    val nationality: String,
    val age: Int, // 19..24
    val discipline: String,
    val weightClass: String,
    val divisionId: String,
    val gender: String = "Men",
    val archetype: String,
    val scoutingGrade: String, // "A+" .. "C"
    val hiddenPotentialCeiling: Int, // 74..98
    val highlightFinish: String,
    val amateurRecord: String,
    val striking: Int,
    val grappling: Int,
    val wrestling: Int,
    val clinch: Int,
    val cardio: Int,
    val chin: Int,
    val heart: Int,
    val starPower: Int,
    val weightCutDifficulty: Int,
    val scoutCost: Long = 15_000L,
    val scouted: Boolean = false,
    val signed: Boolean = false
) {
    val disciplineEnum: Discipline
        get() = Discipline.entries.firstOrNull { it.name == discipline } ?: Discipline.MMA
}

@JsonClass(generateAdapter = true)
data class FeederBoutLog(
    val id: String,
    val monthNumber: Int,
    val winnerName: String,
    val loserName: String,
    val discipline: String,
    val method: String,
    val highlight: String
)

@JsonClass(generateAdapter = true)
data class FeederLeagueState(
    val monthNumber: Int = 1,
    val scoutingBudget: Long = 120_000L,
    val prospects: List<FeederProspect> = emptyList(),
    val recentBouts: List<FeederBoutLog> = emptyList()
)

data class CustomFighterDraft(
    val name: String = "",
    val nickname: String = "",
    val nationality: String = "USA",
    val age: Int = 24,
    val discipline: Discipline = Discipline.MMA,
    val weightClass: String = "Welterweight",
    val archetype: Archetype = Archetype.ALL_ROUNDER,
    val striking: Int = 72,
    val grappling: Int = 72,
    val wrestling: Int = 72,
    val clinch: Int = 70,
    val cardio: Int = 74,
    val chin: Int = 74,
    val heart: Int = 76,
    val starPower: Int = 65,
    val weightCutDifficulty: Int = 45,
    val rivalIds: Set<String> = emptySet()
) {
    val totalPointsUsed: Int
        get() = striking + grappling + wrestling + clinch + cardio + chin + heart + starPower + weightCutDifficulty

    val pointsRemaining: Int
        get() = MAX_POINT_POOL - totalPointsUsed

    companion object {
        const val MAX_POINT_POOL = 650
    }
}

enum class CoPromoRuleset(
    val label: String,
    val shortLabel: String,
    val discipline: Discipline,
    val detail: String,
    val gloveSpec: String
) {
    STANDARD_BOXING(
        label = "Standard Boxing",
        shortLabel = "STD BOXING",
        discipline = Discipline.BOXING,
        detail = "10oz gloves • Punches only • 10-point must",
        gloveSpec = "10oz Laced"
    ),
    STANDARD_MMA(
        label = "Standard MMA",
        shortLabel = "STD MMA",
        discipline = Discipline.MMA,
        detail = "4oz gloves • Full striking, takedowns & subs",
        gloveSpec = "4oz Fingerless"
    ),
    HYBRID_4OZ_BOXING(
        label = "Hybrid 4oz-Glove Boxing",
        shortLabel = "4OZ BOXING",
        discipline = Discipline.BOXING,
        detail = "4oz MMA gloves • Boxing-only striking rules",
        gloveSpec = "4oz Hybrid"
    )
}
