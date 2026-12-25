package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SocialPost(
    val id: String,
    val handle: String,
    val displayName: String,
    val verified: Boolean,
    val timestampLabel: String,
    val category: String, // FINISH, DECISION, WEIGH_IN, PED_TEST, CALLOUT, PRESS
    val body: String,
    val likes: Int,
    val reposts: Int,
    val week: Int,
    val relatedFighterId: String? = null,
    val taggedFighterId: String? = null,
    val isCallout: Boolean = false,
    val rivalryHeat: Int = 0,
    val userLiked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PressOption(
    val id: String,
    val tone: String, // PROMOTER_HYPE, DIPLOMATIC, BRUTAL_HONESTY
    val toneLabel: String,
    val responseText: String,
    val moraleDelta: Int,
    val hypeDelta: Int,
    val sentimentDelta: Int,
    val commissionDelta: Int = 0,
    val rivalryHeatDelta: Int = 0,
    val outcomeSummary: String
)

@JsonClass(generateAdapter = true)
data class PressQuestion(
    val id: String,
    val journalistName: String,
    val outlet: String,
    val topicTag: String,
    val questionText: String,
    val relatedFighterId: String? = null,
    val options: List<PressOption>,
    val answeredOptionId: String? = null,
    val disciplineTag: String = "ALL"
)

data class PressConferenceSession(
    val id: String,
    val eventTitle: String,
    val week: Int,
    val questions: List<PressQuestion>,
    val currentIndex: Int = 0,
    val completed: Boolean = false,
    val totalHypeDelta: Int = 0,
    val totalSentimentDelta: Int = 0,
    val totalMoraleDelta: Int = 0,
    val totalCommissionDelta: Int = 0,
    val lastOutcomeNote: String = ""
)
