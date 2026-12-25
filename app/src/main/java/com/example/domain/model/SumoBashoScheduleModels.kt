package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BashoScheduledBout(
    val id: String,
    val day: Int,
    val orderIndex: Int,
    val redFighterId: String,
    val redFighterName: String,
    val redRankLabel: String,
    val blueFighterId: String,
    val blueFighterName: String,
    val blueRankLabel: String,
    val isMusubiNoIchiban: Boolean = false,
    val isPlayoff: Boolean = false,
    val completed: Boolean = false,
    val winnerId: String? = null,
    val winnerName: String = "",
    val kimarite: String = "",
    val methodLabel: String = ""
)
