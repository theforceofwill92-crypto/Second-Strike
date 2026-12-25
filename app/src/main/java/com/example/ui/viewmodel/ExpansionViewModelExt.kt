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

fun CombatViewModel.generateSumoBasho() {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.BashoScheduler.generate15DayBasho(cur)
    commitExternal(updated, msg)
}

fun CombatViewModel.simulateRemainingBasho(tournamentId: String) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.BashoScheduler.simulateRemainingBasho(cur, tournamentId)
    commitExternal(updated, msg)
}

fun CombatViewModel.signSponsorDeal(brandId: String, termMonths: Int = 6) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.SponsorshipAndBroadcastEngine.signSponsor(cur, brandId, termMonths)
    commitExternal(updated, msg)
}

fun CombatViewModel.terminateSponsorDeal(slot: com.example.domain.model.SponsorSlotType) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.SponsorshipAndBroadcastEngine.terminateSponsor(cur, slot)
    commitExternal(updated, msg)
}

fun CombatViewModel.signTvOffer(offer: com.example.domain.engine.TvNegotiationOffer, termMonths: Int) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.SponsorshipAndBroadcastEngine.signTvContract(cur, offer, termMonths)
    commitExternal(updated, msg)
}

fun CombatViewModel.terminateTvOffer() {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.SponsorshipAndBroadcastEngine.terminateTvContract(cur)
    commitExternal(updated, msg)
}

fun CombatViewModel.runMonthlyRecurringSettlement() {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.SponsorshipAndBroadcastEngine.processMonthlyRecurringIfDue(cur, forceNow = true)
    commitExternal(updated, msg ?: "No active recurring sponsors or TV contracts to settle.")
}

