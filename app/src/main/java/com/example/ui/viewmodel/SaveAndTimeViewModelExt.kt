package com.example.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.domain.engine.CalendarFastForwardEngine
import com.example.domain.engine.FastForwardPauseType
import kotlinx.coroutines.launch

// 3-SLOT SAVE MANAGER EXTENSIONS
fun CombatViewModel.refreshSaveSlots() {
    viewModelScope.launch {
        val slots = repository.listSaveSlots()
        updateUi { it.copy(saveSlots = slots, activeSlotId = repository.getActiveSlotId()) }
    }
}

fun CombatViewModel.switchSaveSlot(slotId: String) {
    viewModelScope.launch {
        val loaded = repository.loadOrCreateSlot(slotId)
        val slots = repository.listSaveSlots()
        updateUi {
            it.copy(
                gameState = loaded,
                saveSlots = slots,
                activeSlotId = slotId,
                liveSession = null,
                fightWeekSession = null,
                fastForwardAlert = null,
                selectedEventId = loaded.events.firstOrNull { e -> !e.completed }?.id,
                toastMessage = "Loaded ${loaded.promotion.name} (${slotId.replace("_", " ").uppercase()})"
            )
        }
    }
}

fun CombatViewModel.saveCurrentToSlot(slotId: String) {
    val cur = uiState.value.gameState ?: return
    viewModelScope.launch {
        repository.saveToSlot(slotId, cur)
        val slots = repository.listSaveSlots()
        updateUi {
            it.copy(
                saveSlots = slots,
                toastMessage = "Saved backup copy to ${slotId.replace("_", " ").uppercase()}."
            )
        }
    }
}

fun CombatViewModel.renameSaveSlot(slotId: String, newName: String) {
    viewModelScope.launch {
        val updated = repository.renameSlot(slotId, newName)
        val slots = repository.listSaveSlots()
        updateUi {
            val isAct = slotId == repository.getActiveSlotId()
            it.copy(
                saveSlots = slots,
                gameState = if (isAct && updated != null) updated else it.gameState,
                toastMessage = if (updated != null) "Renamed slot to \"${updated.promotion.name}\"." else "Enter a valid promotion name."
            )
        }
    }
}

fun CombatViewModel.deleteSaveSlot(slotId: String) {
    viewModelScope.launch {
        if (slotId == repository.getActiveSlotId()) {
            val fresh = repository.resetDynasty(slotId)
            val slots = repository.listSaveSlots()
            updateUi {
                it.copy(
                    gameState = fresh,
                    saveSlots = slots,
                    activeSlotId = slotId,
                    liveSession = null,
                    fightWeekSession = null,
                    selectedEventId = fresh.events.firstOrNull { e -> !e.completed }?.id,
                    toastMessage = "Reset ${slotId.replace("_", " ").uppercase()} to a fresh universe."
                )
            }
        } else {
            repository.deleteSlot(slotId)
            val slots = repository.listSaveSlots()
            updateUi { it.copy(saveSlots = slots, toastMessage = "Cleared ${slotId.replace("_", " ").uppercase()}.") }
        }
    }
}

// SMART CALENDAR FAST-FORWARD CONTROLS
fun CombatViewModel.advanceOneDay() {
    val cur = uiState.value.gameState ?: return
    val (updated, pause) = CalendarFastForwardEngine.advanceOneDay(cur)
    val dateLabel = CalendarFastForwardEngine.formatShortDate(updated.promotion.week, updated.promotion.dayOfWeek)
    val newLifecycle = updated.history.annualLifecycleReports.firstOrNull()?.takeIf { r -> cur.history.annualLifecycleReports.none { it.year == r.year } }
    updateUi {
        it.copy(
            fastForwardAlert = pause,
            activeLifecycleReport = newLifecycle ?: it.activeLifecycleReport
        )
    }
    commitExternal(updated, "Advanced +1 day ($dateLabel)")
}

fun CombatViewModel.advanceOneWeekSmart() {
    val cur = uiState.value.gameState ?: return
    val (updated, pause) = CalendarFastForwardEngine.advanceOneWeek(cur)
    val newLifecycle = updated.history.annualLifecycleReports.firstOrNull()?.takeIf { r -> cur.history.annualLifecycleReports.none { it.year == r.year } }
    updateUi {
        it.copy(
            fastForwardAlert = if (newLifecycle != null) null else pause,
            activeLifecycleReport = newLifecycle ?: it.activeLifecycleReport
        )
    }
    commitExternal(updated, "Advanced +1 week (W${updated.promotion.week})")
}

fun CombatViewModel.simToNextEvent() {
    val cur = uiState.value.gameState ?: return
    val (updated, summary) = CalendarFastForwardEngine.simToNextEvent(cur)
    val newLifecycle = updated.history.annualLifecycleReports.firstOrNull()?.takeIf { r -> cur.history.annualLifecycleReports.none { it.year == r.year } }
    updateUi {
        it.copy(
            fastForwardAlert = if (summary.type == FastForwardPauseType.YEAR_ROLLOVER && newLifecycle != null) null else summary,
            activeLifecycleReport = newLifecycle ?: it.activeLifecycleReport
        )
    }
    commitExternal(updated, "${summary.type.label}: +${summary.daysAdvanced}d")
}

fun CombatViewModel.dismissFastForwardAlert() = updateUi { it.copy(fastForwardAlert = null) }

fun CombatViewModel.handleFastForwardAlertAction() {
    val alert = uiState.value.fastForwardAlert ?: return
    val cur = uiState.value.gameState ?: return
    updateUi { it.copy(fastForwardAlert = null) }
    when (alert.type) {
        FastForwardPauseType.CRISIS -> {
            val crisis = alert.crisisId?.let { id -> cur.crises.firstOrNull { it.id == id } }
            if (crisis != null) openCrisisModal(crisis)
            else { selectOpsSection(0); selectTab(DynastyTab.COMMISSION) }
        }
        FastForwardPauseType.WEIGH_IN -> {
            val evId = alert.eventId ?: cur.events.firstOrNull { !it.completed && it.bouts.isNotEmpty() }?.id
            if (evId != null) launchFightNight(evId) else selectTab(DynastyTab.MATCHMAKING)
        }
        FastForwardPauseType.INJURY, FastForwardPauseType.CONTRACT -> {
            selectRosterSection(2); selectTab(DynastyTab.ROSTER)
        }
        FastForwardPauseType.YEAR_ROLLOVER -> {
            cur.history.annualLifecycleReports.firstOrNull()?.let { openLifecycleReport(it) }
        }
        FastForwardPauseType.EVENT_ARRIVED -> selectTab(DynastyTab.MATCHMAKING)
    }
}

fun CombatViewModel.launchExhibitionBout(
    red: com.example.domain.model.Fighter,
    blue: com.example.domain.model.Fighter,
    rules: com.example.domain.model.CustomRulesetConfig,
    primeStats: Boolean,
    equalizeWeight: Boolean
) {
    val session = com.example.domain.engine.ExhibitionSandlotEngine.buildExhibitionSession(
        redSource = red,
        blueSource = blue,
        rules = rules,
        primeStats = primeStats,
        equalizeWeight = equalizeWeight
    )
    updateUi { it.copy(liveSession = session, fightWeekSession = null) }
}

