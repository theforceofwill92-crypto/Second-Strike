package com.example.ui.viewmodel

import com.example.domain.model.LiveFightNightSession

internal object LiveSessionCursor {

    data class StepResult(
        val session: LiveFightNightSession,
        val stopAutoPlay: Boolean = false,
        val shouldCompleteEvent: Boolean = false
    )

    fun step(session: LiveFightNightSession): StepResult? {
        val activeBout = session.activeSimBout ?: return null
        if (session.finishedEvent) return null
        return when {
            session.currentRoundIndex < activeBout.rounds.lastIndex ->
                StepResult(session.copy(currentRoundIndex = session.currentRoundIndex + 1))
            session.hasNextBout ->
                StepResult(
                    session.copy(
                        currentBoutIndex = session.currentBoutIndex + 1,
                        currentRoundIndex = -1,
                        autoPlaying = false
                    ),
                    stopAutoPlay = true
                )
            else -> StepResult(session, stopAutoPlay = true, shouldCompleteEvent = true)
        }
    }

    fun skipToFinish(session: LiveFightNightSession): LiveFightNightSession? {
        val activeBout = session.activeSimBout ?: return null
        return session.copy(
            currentRoundIndex = activeBout.rounds.lastIndex,
            autoPlaying = false
        )
    }
}
