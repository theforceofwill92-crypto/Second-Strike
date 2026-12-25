package com.example.domain.model

import com.squareup.moshi.JsonClass

enum class SumoRankTier(val label: String, val shortCode: String, val rankOrder: Int) {
    YOKOZUNA("Yokozuna", "Y", 0),
    OZEKI("Ozeki", "O", 1),
    SEKIWAKE("Sekiwake", "S", 2),
    KOMUSUBI("Komusubi", "K", 3),
    MAEGASHIRA("Maegashira", "M", 4)
}

enum class SumoSide(val label: String, val shortCode: String) {
    EAST("East", "E"),
    WEST("West", "W")
}

@JsonClass(generateAdapter = true)
data class SumoRank(
    val tier: String, // SumoRankTier.name
    val number: Int? = null, // 1..12 for Maegashira
    val side: String, // SumoSide.name
    val kadoban: Boolean = false,
    val consecutiveLosingBashos: Int = 0,
    val retirementReviewWarning: Boolean = false
) {
    val tierEnum: SumoRankTier
        get() = SumoRankTier.entries.firstOrNull { it.name == tier } ?: SumoRankTier.MAEGASHIRA

    val sideEnum: SumoSide
        get() = SumoSide.entries.firstOrNull { it.name == side } ?: SumoSide.EAST

    val shortLabel: String
        get() = buildString {
            append(sideEnum.shortCode)
            append(" ")
            append(tierEnum.shortCode)
            if (tierEnum == SumoRankTier.MAEGASHIRA && number != null) append(number)
        }

    val fullLabel: String
        get() = buildString {
            append(sideEnum.label)
            append(" ")
            append(tierEnum.label)
            if (tierEnum == SumoRankTier.MAEGASHIRA && number != null) append(" #$number")
        }
}
