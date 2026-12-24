package com.example.domain.model

data class CommentaryLine(
    val round: Int,
    val clock: String,
    val text: String,
    val tag: String, // STRIKE, GRAPPLE, KNOCKDOWN, SUB, CLINCH, DOCTOR, FINISH, JUDGE, CORNER
    val favorsRed: Boolean? = null
)

data class FinishProbabilities(
    val koTkoPct: Int,
    val submissionPct: Int,
    val doctorStopPct: Int
)

data class JudgeProfile(
    val id: String,
    val name: String,
    val biasLabel: String,
    val damageWeight: Double,
    val controlWeight: Double,
    val volumeWeight: Double
)

data class JudgeScorecard(
    val judge: JudgeProfile,
    val redRoundScores: List<Int>,
    val blueRoundScores: List<Int>,
    val redTotal: Int,
    val blueTotal: Int
) {
    val summary: String get() = "$redTotal-$blueTotal"
    val favoredCorner: Int
        get() = when {
            redTotal > blueTotal -> 1
            blueTotal > redTotal -> -1
            else -> 0
        }
}

data class RoundStats(
    val roundNumber: Int,
    val redSigStrikes: Int,
    val blueSigStrikes: Int,
    val redTakedowns: Int,
    val blueTakedowns: Int,
    val redControlSeconds: Int,
    val blueControlSeconds: Int,
    val redKnockdowns: Int,
    val blueKnockdowns: Int,
    val redSubAttempts: Int,
    val blueSubAttempts: Int,
    val judgeScoresRed: List<Int>,
    val judgeScoresBlue: List<Int>,
    val commentary: List<CommentaryLine>,
    val redHealth: Int = 100,
    val blueHealth: Int = 100,
    val redStamina: Int = 100,
    val blueStamina: Int = 100,
    val redPoints: Int = 0,
    val bluePoints: Int = 0,
    val doctorCheck: Boolean = false,
    val finishProbabilities: FinishProbabilities = FinishProbabilities(0, 0, 0)
)

data class SimulatedBout(
    val bout: Bout,
    val redFighter: Fighter,
    val blueFighter: Fighter,
    val rounds: List<RoundStats>,
    val winnerId: String?, // null = draw
    val winnerName: String,
    val method: FinishMethod,
    val finishRound: Int,
    val finishClock: String,
    val scorecardStrings: List<String>,
    val excitementScore: Int,
    val isOvertime: Boolean = false,
    val overtimeNote: String = "",
    val judgeScorecards: List<JudgeScorecard> = emptyList(),
    val cutSeverityRed: Int = 0,
    val cutSeverityBlue: Int = 0
)

data class FightNightSummary(
    val eventId: String,
    val eventTitle: String,
    val discipline: Discipline,
    val attendance: Int,
    val gateRevenue: Long,
    val ppvBuys: Long,
    val ppvRevenue: Long,
    val broadcastRevenue: Long,
    val totalPurses: Long,
    val commissionFee: Long,
    val testingFee: Long,
    val bonusesTotal: Long,
    val netProfit: Long,
    val fotnLabel: String,
    val potnLabel: String,
    val headlineSummary: String
)

data class LiveFightNightSession(
    val event: FightEvent,
    val simulatedBouts: List<SimulatedBout>,
    val currentBoutIndex: Int = 0,
    val currentRoundIndex: Int = -1, // -1 = Walkouts / Tale of the Tape
    val autoPlaying: Boolean = false,
    val finishedEvent: Boolean = false,
    val summary: FightNightSummary? = null,
    val isExhibition: Boolean = false
) {
    val activeSimBout: SimulatedBout? get() = simulatedBouts.getOrNull(currentBoutIndex)
    val isBoutFinished: Boolean
        get() {
            val bout = activeSimBout ?: return false
            return currentRoundIndex >= bout.rounds.lastIndex
        }
    val hasNextBout: Boolean get() = currentBoutIndex < simulatedBouts.lastIndex
}
