package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PerformanceInstituteState(
    val nutritionLabLevel: Int = 1,      // 1..5: -5% WeightCutDifficulty per level
    val rehabClinicLevel: Int = 1,       // 1..5: -10% medicalSuspensionDays per level
    val antiDopingLevel: Int = 1,        // 1..5: shields rep & lowers PED cancellations
    val productionStudioLevel: Int = 1   // 1..5: boosts PPV buyrates & social hype
) {
    val totalLevel: Int
        get() = nutritionLabLevel + rehabClinicLevel + antiDopingLevel + productionStudioLevel
}

enum class TournamentFormat(
    val label: String,
    val shortLabel: String,
    val size: Int,
    val isOneNight: Boolean
) {
    ONE_NIGHT_4("One-Night 4-Fighter", "4-MAN 1-NIGHT", 4, true),
    GRAND_PRIX_8("8-Fighter Grand Prix", "8-FIGHTER GP", 8, false),
    WORLD_CUP_16("16-Fighter World Cup", "16-FIGHTER WC", 16, false)
}

@JsonClass(generateAdapter = true)
data class TournamentMatchup(
    val id: String,
    val roundIndex: Int,
    val slotIndex: Int,
    val roundLabel: String,
    val redFighterId: String? = null,
    val redFighterName: String = "TBD",
    val blueFighterId: String? = null,
    val blueFighterName: String = "TBD",
    val winnerId: String? = null,
    val winnerName: String = "",
    val methodLabel: String = "",
    val fatigueCarryRed: Int = 0,
    val fatigueCarryBlue: Int = 0,
    val linkedEventId: String? = null
) {
    val isReady: Boolean get() = redFighterId != null && blueFighterId != null && winnerId == null
    val isComplete: Boolean get() = winnerId != null
}

@JsonClass(generateAdapter = true)
data class Tournament(
    val id: String,
    val name: String,
    val discipline: String,
    val gender: String,
    val weightClass: String,
    val divisionId: String,
    val format: String,
    val isOneNight: Boolean,
    val prizePool: Long,
    val createdWeek: Int,
    val currentRoundIndex: Int = 0,
    val completed: Boolean = false,
    val championId: String? = null,
    val championName: String = "",
    val participantIds: List<String> = emptyList(),
    val matchups: List<TournamentMatchup> = emptyList(),
    val fighterFatigue: Map<String, Int> = emptyMap(),
    val fighterDamage: Map<String, Int> = emptyMap()
) {
    val disciplineEnum: Discipline
        get() = Discipline.entries.firstOrNull { it.name == discipline } ?: Discipline.MMA

    val formatEnum: TournamentFormat
        get() = TournamentFormat.entries.firstOrNull { it.name == format } ?: TournamentFormat.GRAND_PRIX_8
}
