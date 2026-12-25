package com.example.ui.viewmodel

import com.example.data.persistence.SaveSlotSummary
import com.example.domain.engine.CrisisOutcomeSummary
import com.example.domain.engine.FastForwardPauseSummary
import com.example.domain.engine.FightWeekSession
import com.example.domain.engine.PendingDrugHearing
import com.example.domain.model.AnnualAwardsCeremony
import com.example.domain.model.AnnualLifecycleReport
import com.example.domain.model.Crisis
import com.example.domain.model.GameState
import com.example.domain.model.HofInductionPreview
import com.example.domain.model.LiveFightNightSession
import com.example.domain.model.PressConferenceSession

enum class DynastyTab(val label: String) {
    DASHBOARD("Dashboard"),
    ROSTER("Roster & Rankings"),
    MATCHMAKING("Matchmaking"),
    TOURNAMENTS("Grand Prix"),
    SANDLOT("Sandlot"),
    INSTITUTE("Facilities"),
    GYMS("Gyms"),
    MEDIA("Media Hub"),
    FEEDER("Feeder Series"),
    COMMISSION("Commission Desk"),
    FINANCE("Finance & Broadcast"),
    LEGACY("Legacy Archives")
}

data class CombatUiState(
    val isLoading: Boolean = true,
    val gameState: GameState? = null,
    val selectedTab: DynastyTab = DynastyTab.DASHBOARD,
    val selectedOpsSection: Int = 0, // 0=Crises, 1=Commission, 2=Media
    val selectedRosterSection: Int = 0, // 0=Divisions, 1=P4P, 2=Roster, 3=Free Agents
    val selectedEventId: String? = null,
    val liveSession: LiveFightNightSession? = null,
    val fightWeekSession: FightWeekSession? = null,
    val pendingHearing: PendingDrugHearing? = null,
    val showHearingModal: Boolean = false,
    val activeCrisisModal: Crisis? = null,
    val crisisOutcome: CrisisOutcomeSummary? = null,
    val activePressConference: PressConferenceSession? = null,
    val prefillGrudgeMatchPair: Pair<String, String>? = null,
    val showFighterLabDrawer: Boolean = false,
    val showCoPromoSummit: Boolean = false,
    val showAwardsGalaModal: AnnualAwardsCeremony? = null,
    val activeHofInductionPreview: HofInductionPreview? = null,
    val activeLifecycleReport: AnnualLifecycleReport? = null,
    val fastForwardAlert: FastForwardPauseSummary? = null,
    val saveSlots: List<SaveSlotSummary> = emptyList(),
    val activeSlotId: String = "slot_1",
    val showSandboxDrawer: Boolean = false,
    val disciplineAuditReport: com.example.domain.engine.DisciplineAuditReport? = null,
    val inspectFighterId: String? = null,
    val toastMessage: String? = null
)
