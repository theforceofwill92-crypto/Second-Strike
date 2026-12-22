package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AwardWinnerEntry(
    val category: String,
    val discipline: String,
    val winnerName: String,
    val detail: String,
    val scoreLabel: String
)

@JsonClass(generateAdapter = true)
data class PromoterReportCard(
    val year: Int,
    val grade: String, // S+, S, A+, A, B, C, D, F
    val profitabilityScore: Int,
    val cardCompletionScore: Int,
    val satisfactionScore: Int,
    val perkTitle: String,
    val perkDescription: String
)

@JsonClass(generateAdapter = true)
data class AnnualAwardsCeremony(
    val id: String,
    val year: Int,
    val weekHeld: Int,
    val disciplineAwards: List<AwardWinnerEntry>,
    val fightOfTheYear: String,
    val fightOfTheYearDetail: String,
    val koOfTheYear: String,
    val koOfTheYearDetail: String,
    val submissionOfTheYear: String,
    val submissionOfTheYearDetail: String,
    val upsetOfTheYear: String,
    val upsetOfTheYearDetail: String,
    val reportCard: PromoterReportCard
)

data class HofInductionPreview(
    val fighter: Fighter,
    val titlesLabel: String,
    val careerTimeline: List<String>,
    val signatureWins: List<String>,
    val beltLineage: List<String>,
    val defaultTribute: String
)
