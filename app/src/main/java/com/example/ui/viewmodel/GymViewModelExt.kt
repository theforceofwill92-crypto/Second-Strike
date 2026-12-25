package com.example.ui.viewmodel

import com.example.domain.engine.GymPoliticsEngine
import com.example.domain.engine.TournamentEngine

fun CombatViewModel.investGymGoodwill(gymId: String) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = GymPoliticsEngine.investGoodwill(cur, gymId)
    commitExternal(updated, msg)
}

fun CombatViewModel.scoutGymProspect(gymId: String) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = GymPoliticsEngine.scoutEarlyProspect(cur, gymId)
    commitExternal(updated, msg)
}

fun CombatViewModel.switchFighterGym(fighterId: String, newGymId: String) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = GymPoliticsEngine.switchFighterCamp(cur, fighterId, newGymId)
    commitExternal(updated, msg)
}

fun CombatViewModel.simulateBashoDay(tournamentId: String) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = TournamentEngine.simulateBashoDay(cur, tournamentId)
    commitExternal(updated, msg)
}
