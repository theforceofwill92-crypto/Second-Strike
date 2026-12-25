package com.example.domain.model

enum class SandlotArena(val label: String, val surfaceNote: String) {
    CAGE("Cage", "Fenced octagon cage"),
    BOXING_RING("Boxing Ring", "4-rope squared circle"),
    OPEN_MAT("Open Mat", "Boundary-free competition mat"),
    PIT("The Pit", "Sloped karate-style fighting pit"),
    DOHYO("Clay Dohyo", "Raised straw-bounded sumo ring")
}

enum class GloveSize(val label: String, val shortLabel: String, val damageMult: Double, val cutMult: Double) {
    BARE_KNUCKLE("Bare-Knuckle (0oz)", "0oz BK", 1.28, 1.50),
    OZ_4("4oz MMA Gloves", "4oz", 1.00, 1.00),
    OZ_8("8oz Pro Boxing", "8oz", 0.86, 0.72),
    OZ_10("10oz Classic", "10oz", 0.78, 0.60)
}

enum class SandlotScoring(val label: String, val shortLabel: String) {
    TEN_POINT_MUST("10-Point Must", "10-PT MUST"),
    PRIDE_WHOLE_FIGHT("Whole-Fight Pride Judging", "PRIDE WHOLE"),
    POINTS_ONLY("Points Only", "POINTS ONLY"),
    FINISH_ONLY("Finish Only (Draw on Distance)", "FINISH ONLY")
}

enum class SandlotPreset(val label: String) {
    PRIDE_RULES("Pride Rules"),
    BARE_KNUCKLE("Bare-Knuckle"),
    MIXED_RULES("Mixed-Rules"),
    SUBMISSION_ONLY("Sub-Only"),
    NO_TIME_LIMIT("No-Time-Limit"),
    COMBAT_SAMBO("Combat Sambo"),
    CUSTOM("Custom")
}

data class CustomRulesetConfig(
    val preset: SandlotPreset = SandlotPreset.PRIDE_RULES,
    val arena: SandlotArena = SandlotArena.BOXING_RING,
    val gloveSize: GloveSize = GloveSize.OZ_4,
    val rounds: Int = 3,
    val noTimeLimit: Boolean = false,
    val roundMinutes: Int = 5,
    val alternatingRules: Boolean = false,
    val allowPunches: Boolean = true,
    val allowKicks: Boolean = true,
    val allowElbows: Boolean = false,
    val allowKnees: Boolean = true,
    val allowSoccerKicks: Boolean = true,
    val allowTakedowns: Boolean = true,
    val allowGroundStrikes: Boolean = true,
    val allowSubmissions: Boolean = true,
    val allowStandUps: Boolean = true,
    val scoringMode: SandlotScoring = SandlotScoring.PRIDE_WHOLE_FIGHT
) {
    val activeSummary: String
        get() = buildString {
            append(arena.label).append(" • ").append(gloveSize.shortLabel).append(" • ")
            if (noTimeLimit) append("No Time Limit")
            else append("$rounds×${roundMinutes}m")
            if (alternatingRules) append(" • Alt Rules")
            append(" • ").append(scoringMode.shortLabel)
        }

    companion object {
        fun fromPreset(preset: SandlotPreset): CustomRulesetConfig = when (preset) {
            SandlotPreset.PRIDE_RULES -> CustomRulesetConfig(
                preset = preset, arena = SandlotArena.BOXING_RING, gloveSize = GloveSize.OZ_4,
                rounds = 3, noTimeLimit = false, roundMinutes = 5, alternatingRules = false,
                allowPunches = true, allowKicks = true, allowElbows = false, allowKnees = true,
                allowSoccerKicks = true, allowTakedowns = true, allowGroundStrikes = true,
                allowSubmissions = true, allowStandUps = true, scoringMode = SandlotScoring.PRIDE_WHOLE_FIGHT
            )
            SandlotPreset.BARE_KNUCKLE -> CustomRulesetConfig(
                preset = preset, arena = SandlotArena.PIT, gloveSize = GloveSize.BARE_KNUCKLE,
                rounds = 5, noTimeLimit = false, roundMinutes = 2, alternatingRules = false,
                allowPunches = true, allowKicks = false, allowElbows = false, allowKnees = false,
                allowSoccerKicks = false, allowTakedowns = false, allowGroundStrikes = false,
                allowSubmissions = false, allowStandUps = true, scoringMode = SandlotScoring.TEN_POINT_MUST
            )
            SandlotPreset.MIXED_RULES -> CustomRulesetConfig(
                preset = preset, arena = SandlotArena.CAGE, gloveSize = GloveSize.OZ_4,
                rounds = 4, noTimeLimit = false, roundMinutes = 3, alternatingRules = true,
                allowPunches = true, allowKicks = true, allowElbows = true, allowKnees = true,
                allowSoccerKicks = false, allowTakedowns = true, allowGroundStrikes = true,
                allowSubmissions = true, allowStandUps = true, scoringMode = SandlotScoring.TEN_POINT_MUST
            )
            SandlotPreset.SUBMISSION_ONLY -> CustomRulesetConfig(
                preset = preset, arena = SandlotArena.OPEN_MAT, gloveSize = GloveSize.BARE_KNUCKLE,
                rounds = 1, noTimeLimit = false, roundMinutes = 10, alternatingRules = false,
                allowPunches = false, allowKicks = false, allowElbows = false, allowKnees = false,
                allowSoccerKicks = false, allowTakedowns = true, allowGroundStrikes = false,
                allowSubmissions = true, allowStandUps = false, scoringMode = SandlotScoring.FINISH_ONLY
            )
            SandlotPreset.NO_TIME_LIMIT -> CustomRulesetConfig(
                preset = preset, arena = SandlotArena.PIT, gloveSize = GloveSize.BARE_KNUCKLE,
                rounds = 1, noTimeLimit = true, roundMinutes = 5, alternatingRules = false,
                allowPunches = true, allowKicks = true, allowElbows = true, allowKnees = true,
                allowSoccerKicks = true, allowTakedowns = true, allowGroundStrikes = true,
                allowSubmissions = true, allowStandUps = false, scoringMode = SandlotScoring.FINISH_ONLY
            )
            SandlotPreset.COMBAT_SAMBO -> CustomRulesetConfig(
                preset = preset, arena = SandlotArena.OPEN_MAT, gloveSize = GloveSize.OZ_4,
                rounds = 2, noTimeLimit = false, roundMinutes = 5, alternatingRules = false,
                allowPunches = true, allowKicks = true, allowElbows = false, allowKnees = true,
                allowSoccerKicks = false, allowTakedowns = true, allowGroundStrikes = true,
                allowSubmissions = true, allowStandUps = true, scoringMode = SandlotScoring.POINTS_ONLY
            )
            SandlotPreset.CUSTOM -> CustomRulesetConfig(preset = SandlotPreset.CUSTOM)
        }
    }
}

data class SandlotFighterOption(
    val fighter: Fighter,
    val sourceTag: String, // "ACTIVE", "HOF", "RETIRED", "PRESET"
    val isPreset: Boolean = false
)

data class MonteCarloBatchResult(
    val runs: Int,
    val redName: String,
    val blueName: String,
    val redWins: Int,
    val blueWins: Int,
    val draws: Int,
    val koTkoCount: Int,
    val subCount: Int,
    val decCount: Int,
    val drawCount: Int,
    val avgDurationMinutes: Double,
    val avgExcitement: Int,
    val fastestFinishLabel: String
)
