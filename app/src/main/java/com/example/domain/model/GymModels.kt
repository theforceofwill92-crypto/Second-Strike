package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GymStatBuffs(
    val striking: Int = 0,
    val grappling: Int = 0,
    val wrestling: Int = 0,
    val clinch: Int = 0,
    val power: Int = 0,
    val speed: Int = 0,
    val cardio: Int = 0,
    val chin: Int = 0,
    val heart: Int = 0,
    val fightIq: Int = 0
) {
    val summary: String
        get() = buildList {
            if (striking > 0) add("+$striking STR")
            if (grappling > 0) add("+$grappling GRP")
            if (wrestling > 0) add("+$wrestling WRE")
            if (clinch > 0) add("+$clinch CLI")
            if (power > 0) add("+$power POW")
            if (speed > 0) add("+$speed SPD")
            if (cardio > 0) add("+$cardio CRD")
            if (chin > 0) add("+$chin CHN")
            if (heart > 0) add("+$heart HRT")
            if (fightIq > 0) add("+$fightIq IQ")
        }.joinToString(" • ")
}

@JsonClass(generateAdapter = true)
data class GymCamp(
    val id: String,
    val name: String,
    val shortCode: String,
    val location: String,
    val disciplineFocus: String,
    val specialtyLabel: String,
    val buffs: GymStatBuffs,
    val relationship: Int = 68, // 0..100
    val starFighterId: String? = null,
    val lastIncidentNote: String = ""
) {
    val moodLabel: String
        get() = when {
            relationship >= 80 -> "Strong Ally"
            relationship >= 60 -> "Cordial"
            relationship >= 40 -> "Strained"
            else -> "Hostile"
        }

    val contractDiscountPct: Int
        get() = when {
            relationship >= 80 -> -15
            relationship >= 70 -> -10
            relationship <= 25 -> 18
            relationship <= 40 -> 10
            else -> 0
        }

    val canScoutProspect: Boolean
        get() = relationship >= 70
}

enum class TeammateBookingResolution {
    NONE,
    SPLIT_BONUS,
    BETRAYAL
}
