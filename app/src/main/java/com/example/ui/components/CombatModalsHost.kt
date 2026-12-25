package com.example.ui.components

import androidx.compose.runtime.Composable
import com.example.domain.model.GameState
import com.example.ui.screens.AnnualAwardsGalaDialog
import com.example.ui.screens.CoPromotionSummitModal
import com.example.ui.screens.CommissionHearingModal
import com.example.ui.screens.CrisisEventModal
import com.example.ui.screens.CustomFighterLabDrawer
import com.example.ui.screens.HofInductionModal
import com.example.ui.screens.PressConferenceModal
import com.example.ui.screens.UniverseLifecycleModal
import com.example.ui.viewmodel.*

@Composable
fun CombatModalsHost(
    state: GameState,
    uiState: CombatUiState,
    viewModel: CombatViewModel,
    onExportJson: () -> Unit = {},
    onImportJson: () -> Unit = {}
) {
    val activeHearing = uiState.pendingHearing
    if (uiState.showHearingModal && activeHearing != null) {
        CommissionHearingModal(
            hearing = activeHearing,
            onDismiss = viewModel::dismissHearingModal,
            onIssueRuling = viewModel::issueCommissionRuling
        )
    }

    uiState.activeCrisisModal?.let { activeCrisis ->
        CrisisEventModal(
            crisis = activeCrisis,
            outcome = uiState.crisisOutcome,
            onSelectOption = viewModel::resolveCrisis,
            onDismiss = viewModel::dismissCrisisModal
        )
    }

    if (uiState.showFighterLabDrawer) {
        CustomFighterLabDrawer(
            state = state,
            onDismiss = viewModel::closeFighterLabDrawer,
            onInjectFighter = viewModel::injectCustomFighter
        )
    }

    if (uiState.showCoPromoSummit) {
        CoPromotionSummitModal(
            state = state,
            onDismiss = viewModel::closeCoPromoSummit,
            onSignDeal = viewModel::signCoPromotionDeal
        )
    }

    uiState.activePressConference?.let { presser ->
        PressConferenceModal(
            conference = presser,
            onSelectOption = viewModel::answerPressQuestion,
            onDismiss = viewModel::dismissPressConference
        )
    }

    uiState.showAwardsGalaModal?.let { ceremony ->
        AnnualAwardsGalaDialog(
            ceremony = ceremony,
            activePrestigePerk = state.history.activePrestigePerk,
            onViewLegacy = {
                viewModel.dismissAwardsGala()
                viewModel.selectTab(DynastyTab.LEGACY)
            },
            onDismiss = viewModel::dismissAwardsGala
        )
    }

    uiState.activeHofInductionPreview?.let { preview ->
        HofInductionModal(
            preview = preview,
            onConfirmInduction = viewModel::confirmHofInduction,
            onDismiss = viewModel::dismissHofInductionModal
        )
    }

    uiState.activeLifecycleReport?.let { report ->
        UniverseLifecycleModal(
            report = report,
            onInspectFighter = { id ->
                viewModel.dismissLifecycleReport()
                viewModel.inspectFighter(id)
            },
            onInductHof = { id ->
                viewModel.dismissLifecycleReport()
                viewModel.openHofInductionModal(id)
            },
            onDismiss = viewModel::dismissLifecycleReport
        )
    }

    uiState.fastForwardAlert?.let { alert ->
        FastForwardAlertDialog(
            summary = alert,
            onAction = viewModel::handleFastForwardAlertAction,
            onDismiss = viewModel::dismissFastForwardAlert
        )
    }

    if (uiState.showSandboxDrawer) {
        CommissionerSandboxDrawer(
            state = state,
            onDismiss = viewModel::closeSandboxDrawer,
            onTriggerCrisis = viewModel::sandboxTriggerCrisis,
            onTriggerWeighInMiss = viewModel::sandboxTriggerWeighInMiss,
            onTriggerMainEventInjury = viewModel::sandboxTriggerMainEventInjury,
            onTriggerPedHearing = viewModel::sandboxTriggerPedHearing,
            onOpenPressConference = viewModel::sandboxForcePressConference,
            onOpenAwardsGala = viewModel::sandboxOpenAwardsGala,
            onOpenHofInduction = viewModel::sandboxOpenHofInduction,
            onInjectBudget = viewModel::sandboxInjectBudget,
            onClearMedicals = viewModel::sandboxClearMedicals,
            onMaxMorale = viewModel::sandboxMaxMorale,
            onAdvance30Days = viewModel::sandboxAdvance30Days,
            onRunYearEnd = viewModel::sandboxRunYearEnd,
            auditReport = uiState.disciplineAuditReport,
            onRunDisciplineAudit = viewModel::sandboxRunDisciplineAudit,
            onExportJson = onExportJson,
            onImportJson = onImportJson
        )
    }
}
