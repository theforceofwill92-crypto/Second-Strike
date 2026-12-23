package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RankingLedger(
    val pointsByFighter: Map<String, Double> = emptyMap(),
    val lastBoutWeekByFighter: Map<String, Int> = emptyMap(),
    val divRankDeltaByFighter: Map<String, Int> = emptyMap(),
    val divNewBadges: List<String> = emptyList(),
    val p4pRankByFighter: Map<String, Int> = emptyMap(),
    val p4pDeltaByFighter: Map<String, Int> = emptyMap(),
    val p4pNewBadges: List<String> = emptyList(),
    val lastRecalculatedWeek: Int = 0
)
