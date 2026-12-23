package com.example.ui.viewmodel

import com.example.domain.engine.AwardsAndHofEngine
import com.example.domain.engine.SandboxDebugEngine
import com.example.domain.model.FighterStatus

fun CombatViewModel.sandboxTriggerCrisis(index: Int) {
    val cur = uiState.value.gameState ?: return
    val (updated, crisis) = SandboxDebugEngine.triggerCrisisAt(cur, index)
    if (crisis != null) {
        updateUi { it.copy(showSandboxDrawer = false, activeCrisisModal = crisis, crisisOutcome = null) }
        commitExternal(updated, "SANDBOX CRISIS: ${crisis.title}")
    }
}

fun CombatViewModel.sandboxTriggerWeighInMiss() {
    val cur = uiState.value.gameState ?: return
    val session = SandboxDebugEngine.triggerRandomWeighInMiss(cur)
    if (session != null) {
        updateUi { it.copy(showSandboxDrawer = false, fightWeekSession = session, liveSession = null) }
        showToast("SANDBOX: Weigh-In Miss triggered on ${session.eventTitle}")
    } else showToast("No upcoming event with booked bouts.")
}

fun CombatViewModel.sandboxTriggerMainEventInjury() {
    val cur = uiState.value.gameState ?: return
    val session = SandboxDebugEngine.triggerMainEventInjury(cur)
    if (session != null) {
        updateUi { it.copy(showSandboxDrawer = false, fightWeekSession = session, liveSession = null) }
        showToast("SANDBOX: Main Event Injury triggered on ${session.eventTitle}")
    } else showToast("No upcoming event with booked bouts.")
}

fun CombatViewModel.sandboxTriggerPedHearing(fighterId: String) {
    val cur = uiState.value.gameState ?: return
    val (hearing, msg) = SandboxDebugEngine.triggerDrugHearing(cur, fighterId)
    if (hearing != null) {
        updateUi { it.copy(showSandboxDrawer = false, pendingHearing = hearing, showHearingModal = true) }
    }
    showToast(msg)
}

fun CombatViewModel.sandboxForcePressConference() {
    val cur = uiState.value.gameState ?: return
    val conf = SandboxDebugEngine.buildSandboxPressConference(cur)
    updateUi { it.copy(showSandboxDrawer = false, activePressConference = conf) }
}

fun CombatViewModel.sandboxOpenAwardsGala() {
    updateUi { it.copy(showSandboxDrawer = false) }
    runAwardsGalaNow()
}

fun CombatViewModel.sandboxOpenHofInduction() {
    val cur = uiState.value.gameState ?: return
    val inducted = cur.history.hallOfFame.map { it.fighterId }.toSet()
    val candidate = cur.roster.firstOrNull { it.id !in inducted && it.statusEnum == FighterStatus.RETIRED }
        ?: cur.roster.firstOrNull { it.id !in inducted && it.isChampion }
        ?: cur.roster.firstOrNull { it.id !in inducted }
    if (candidate != null) {
        updateUi {
            it.copy(
                showSandboxDrawer = false,
                activeHofInductionPreview = AwardsAndHofEngine.buildHofPreview(cur, candidate)
            )
        }
    } else showToast("All roster fighters already inducted into Hall of Fame.")
}

fun CombatViewModel.sandboxInjectBudget() {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = SandboxDebugEngine.injectBudget(cur)
    commitExternal(updated, msg)
}

fun CombatViewModel.sandboxClearMedicals() {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = SandboxDebugEngine.clearAllMedicalSuspensions(cur)
    commitExternal(updated, msg)
}

fun CombatViewModel.sandboxMaxMorale() {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = SandboxDebugEngine.maxMoraleAllFighters(cur)
    commitExternal(updated, msg)
}

fun CombatViewModel.sandboxAdvance30Days() {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = SandboxDebugEngine.advance30Days(cur)
    val newCeremony = updated.history.annualAwards.firstOrNull()?.takeIf { c -> cur.history.annualAwards.none { it.year == c.year } }
    if (newCeremony != null) {
        updateUi { it.copy(showSandboxDrawer = false, showAwardsGalaModal = newCeremony) }
    }
    commitExternal(updated, msg)
}

fun CombatViewModel.applyVenueBooking(
    eventId: String?,
    arena: com.example.domain.engine.GlobalArena,
    targetWeek: Int,
    avgTicket: Int,
    vipPackage: Int
) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.VenueBookingEngine.applyBookingToEvent(
        cur, eventId, arena, targetWeek, avgTicket, vipPackage
    )
    commitExternal(updated, msg)
}

fun CombatViewModel.transitionWrestlerToMma(fighterId: String) {
    val cur = uiState.value.gameState ?: return
    val (updated, msg) = com.example.domain.engine.WrestlingBoutSimulator.transitionToMma(cur, fighterId)
    commitExternal(updated, msg)
}

