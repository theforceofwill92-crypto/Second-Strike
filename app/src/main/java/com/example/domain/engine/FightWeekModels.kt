package com.example.domain.engine

import com.example.domain.model.Discipline
import com.example.domain.model.Fighter

enum class FightWeekDay(
    val dayNumber: Int,
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    MONDAY(1, "MON", "Media Check-In", "Fighters arrive for commission medicals & embedded cameras."),
    TUESDAY(2, "TUE", "Open Workouts", "Public workouts, crowd energy & early weight-cut tracking."),
    WEDNESDAY(3, "WED", "Final Hard Sparring", "Peak injury-risk day as camps finish final tune-ups."),
    THURSDAY(4, "THU", "Press Conference", "Heated face-offs ignite rivalries & PPV buy-rate momentum."),
    FRIDAY(5, "FRI", "Official Weigh-Ins", "Commission scale check — every athlete must hit the limit."),
    SATURDAY(6, "SAT", "Fight Night Walkouts", "All bouts cleared by commission. Broadcast feed is hot!")
}

enum class MissedWeightAction {
    FINE_CATCHWEIGHT,
    TITLE_STRIP,
    CANCEL_BOUT
}

data class ReplacementCandidate(
    val fighter: Fighter,
    val bonusPurse: Long,
    val hypeDelta: Int,
    val matchupLabel: String,
    val isRival: Boolean,
    val readinessNote: String
)

sealed interface FightWeekDisruption {
    val id: String
    val boutId: String

    data class MissedWeight(
        override val id: String,
        override val boutId: String,
        val fighterId: String,
        val fighterName: String,
        val opponentName: String,
        val weightOverLbs: Double,
        val isTitleFight: Boolean,
        val isChampion: Boolean,
        val cutDifficulty: Int,
        val finePct: Int,
        val fineAmount: Long
    ) : FightWeekDisruption

    data class InjuryWithdrawal(
        override val id: String,
        override val boutId: String,
        val slotLabel: String,
        val withdrawnFighterId: String,
        val withdrawnFighterName: String,
        val opponentFighterId: String,
        val opponentName: String,
        val injuryReason: String,
        val recoveryWeeks: Int,
        val boutDiscipline: Discipline,
        val isTitleFight: Boolean,
        val eligibleReplacements: List<ReplacementCandidate>
    ) : FightWeekDisruption
}

data class FightWeekLogEntry(
    val day: FightWeekDay,
    val tag: String,
    val message: String,
    val isAlert: Boolean = false
)

data class FightWeekSession(
    val eventId: String,
    val eventTitle: String,
    val currentDay: FightWeekDay = FightWeekDay.MONDAY,
    val activeDisruption: FightWeekDisruption? = null,
    val logs: List<FightWeekLogEntry> = emptyList(),
    val disruptionsTriggered: Int = 0,
    val hypeDeltaTotal: Int = 0,
    val readyForBroadcast: Boolean = false,
    val injuryHandled: Boolean = false,
    val weighInHandled: Boolean = false
)
