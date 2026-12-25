package com.example.domain.engine

import com.example.domain.model.*

/**
 * Compatibility facade delegating 15-Day Grand Sumo Basho creation and daily simulation
 * directly to [BashoScheduler].
 */
object SumoBashoEngine {

    fun createBasho(
        state: GameState,
        tourneyId: String,
        cleanName: String,
        gender: String,
        divisionId: String,
        format: TournamentFormat,
        prizePool: Long,
        seeded: List<Fighter>,
        invitedFighters: List<Fighter>,
        invitedContracts: List<Contract>,
        missingCount: Int
    ): Pair<GameState, String> {
        val base = state.copy(
            roster = state.roster + invitedFighters,
            contracts = state.contracts + invitedContracts
        )
        return BashoScheduler.generate15DayBasho(base, customName = cleanName, prizePool = prizePool)
    }

    fun simulateBashoDay(
        state: GameState,
        tournamentId: String,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, String> = BashoScheduler.simulateOneBashoDay(state, tournamentId, seed)

    fun simulateRemainingBasho(
        state: GameState,
        tournamentId: String,
        seed: Long = System.currentTimeMillis()
    ): Pair<GameState, String> = BashoScheduler.simulateRemainingBasho(state, tournamentId, seed)
}
