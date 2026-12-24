package com.example.ui.viewmodel

import com.example.domain.engine.FeederLeagueEngine
import com.example.domain.engine.InstituteDepartment
import com.example.domain.engine.PerformanceInstituteEngine
import com.example.domain.engine.TournamentEngine
import com.example.domain.model.Discipline
import com.example.domain.model.TournamentFormat

fun CombatViewModel.scoutMoreFreeAgents(disciplineFilter: String = "ALL", genderFilter: String = "ALL") {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = FeederLeagueEngine.scoutFreeAgents(cur, disciplineFilter, genderFilter)
    commitExternal(updated, msg)
}

fun CombatViewModel.createTournament(
    name: String,
    format: TournamentFormat,
    discipline: Discipline,
    gender: String,
    weightClass: String,
    prizePool: Long
) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = TournamentEngine.createTournament(cur, name, format, discipline, gender, weightClass, prizePool)
    commitExternal(updated, msg)
}

fun CombatViewModel.simulateTournamentMatchup(tournamentId: String, matchupId: String) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = TournamentEngine.simulateMatchup(cur, tournamentId, matchupId)
    commitExternal(updated, msg)
}

fun CombatViewModel.simulateTournamentRound(tournamentId: String) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = TournamentEngine.simulateCurrentRound(cur, tournamentId)
    commitExternal(updated, msg)
}

fun CombatViewModel.upgradeInstituteDepartment(dept: InstituteDepartment) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = PerformanceInstituteEngine.upgradeDepartment(cur, dept)
    commitExternal(updated, msg)
}
