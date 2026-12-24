package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RetiredFighterSummary(
    val fighterId: String,
    val name: String,
    val nickname: String,
    val age: Int,
    val discipline: String,
    val recordDisplay: String,
    val reason: String,
    val hofQueued: Boolean
)

@JsonClass(generateAdapter = true)
data class NewgenProspectSummary(
    val fighterId: String,
    val name: String,
    val nickname: String,
    val age: Int,
    val gender: String,
    val discipline: String,
    val weightClass: String,
    val divisionId: String,
    val nationality: String,
    val gymAffiliation: String,
    val archetype: String,
    val overall: Int,
    val hiddenPotentialTier: String
)

@JsonClass(generateAdapter = true)
data class AnnualLifecycleReport(
    val id: String,
    val year: Int,
    val weekHeld: Int,
    val totalAged: Int,
    val prospectsGrown: Int,
    val primeMaintained: Int,
    val veteransDeclined: Int,
    val acceleratedKoDeclines: Int,
    val retirements: List<RetiredFighterSummary> = emptyList(),
    val newgens: List<NewgenProspectSummary> = emptyList(),
    val headlineSummary: String = ""
)
