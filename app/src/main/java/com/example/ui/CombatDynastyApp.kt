package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.DynastyEngine
import com.example.ui.components.BroadcastTopBar
import com.example.ui.components.CombatModalsHost
import com.example.ui.components.TimeControlBar
import com.example.ui.components.TopNavigationShell
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.*
import kotlinx.coroutines.launch

@Composable
fun CombatDynastyApp(viewModel: CombatViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.getExportJsonString()
                if (json != null) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.onSuccess {
                        viewModel.showToast("Exported Combat Dynasty save JSON.")
                    }.onFailure {
                        viewModel.showToast("Failed to write JSON file.")
                    }
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Empty file")
                }.onSuccess { raw ->
                    viewModel.importJsonString(raw)
                }.onFailure {
                    viewModel.showToast("Failed to read selected JSON file.")
                }
            }
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearToast()
        }
    }

    val state = uiState.gameState
    if (uiState.isLoading || state == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(Slate950),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = Emerald500)
                Text("LOADING COMBAT DYNASTY (48 FIGHTERS)", style = MaterialTheme.typography.labelMedium, color = Slate400)
            }
        }
        return
    }

    val liveSession = uiState.liveSession
    if (liveSession != null) {
        BackHandler { viewModel.closeLiveFightNight() }
        LiveFightNightScreen(
            session = liveSession,
            onStep = viewModel::stepLiveFightNight,
            onSkipFinish = viewModel::skipToBoutFinish,
            onQuickSimPrelims = viewModel::quickSimPrelims,
            onToggleAutoPlay = viewModel::toggleAutoPlay,
            onFinishEvent = viewModel::completeLiveEvent,
            onClose = viewModel::closeLiveFightNight
        )
        return
    }

    val fightWeek = uiState.fightWeekSession
    if (fightWeek != null) {
        BackHandler { viewModel.closeFightWeek() }
        FightWeekScreen(
            state = state,
            session = fightWeek,
            onAdvanceDay = viewModel::advanceFightWeekDay,
            onResolveMissedWeight = viewModel::resolveMissedWeight,
            onResolveInjury = viewModel::resolveInjuryReplacement,
            onLaunchBroadcast = viewModel::launchBroadcastFromFightWeek,
            onClose = viewModel::closeFightWeek
        )
        return
    }

    val unresolvedCrisesCount = state.crises.count { !it.resolved }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Slate950,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate900)
                    .border(width = 1.dp, color = Slate800)
            ) {
                val nextUpcoming = state.events.filter { !it.completed }.minByOrNull { it.week }
                BroadcastTopBar(
                    promotionName = state.promotion.name,
                    week = state.promotion.week,
                    dayOfWeek = state.promotion.dayOfWeek,
                    year = state.promotion.year,
                    cash = state.finances.cashBalance,
                    rosterCount = state.roster.size,
                    crisisCount = unresolvedCrisesCount,
                    onCrisisClick = { viewModel.selectOpsSection(0); viewModel.selectTab(DynastyTab.COMMISSION) },
                    quickMenu = {
                        com.example.ui.components.CommissionerQuickActionMenu(
                            onAdvanceWeek = viewModel::advanceOneWeekSmart,
                            onOpenFighterLab = viewModel::openFighterLabDrawer,
                            onOpenCoPromoSummit = viewModel::openCoPromoSummit,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                )
                TimeControlBar(
                    week = state.promotion.week,
                    dayOfWeek = state.promotion.dayOfWeek,
                    nextEventTitle = nextUpcoming?.title,
                    nextEventWeek = nextUpcoming?.week,
                    onAdvanceDay = viewModel::advanceOneDay,
                    onAdvanceWeek = viewModel::advanceOneWeekSmart,
                    onSimToNextEvent = viewModel::simToNextEvent
                )
                TopNavigationShell(
                    selectedTab = uiState.selectedTab,
                    crisisCount = unresolvedCrisesCount,
                    onSelectTab = viewModel::selectTab,
                    onOpenFighterLab = viewModel::openFighterLabDrawer
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                DynastyTab.DASHBOARD -> OfficeScreen(
                    state = state,
                    onAdvanceWeek = viewModel::advanceWeek,
                    onOpenEvents = { eventId ->
                        viewModel.selectEvent(eventId)
                        viewModel.selectTab(DynastyTab.MATCHMAKING)
                    },
                    onLaunchFightNight = viewModel::launchFightNight,
                    onOpenCrises = {
                        viewModel.selectOpsSection(0)
                        viewModel.selectTab(DynastyTab.COMMISSION)
                    },
                    onSetDisciplineFilter = viewModel::setDisciplineFilter,
                    onUpgradeBroadcast = viewModel::upgradeBroadcastTier,
                    onOpenLedger = { viewModel.selectTab(DynastyTab.FINANCE) }
                )
                DynastyTab.ROSTER -> RosterScreen(
                    state = state,
                    selectedSection = uiState.selectedRosterSection,
                    onSelectSection = viewModel::selectRosterSection,
                    inspectFighterId = uiState.inspectFighterId,
                    onInspectFighter = viewModel::inspectFighter,
                    onFinalizeContract = viewModel::finalizeNegotiatedContract,
                    onNegotiationWalkAway = viewModel::recordNegotiationWalkAway,
                    onReleaseFighter = viewModel::releaseFighter,
                    onOrderDrugTest = viewModel::orderRandomDrugTest,
                    onTransitionToMma = viewModel::transitionWrestlerToMma,
                    onScoutFreeAgents = viewModel::scoutMoreFreeAgents,
                    onOpenMatchmaking = { viewModel.selectTab(DynastyTab.MATCHMAKING) }
                )
                DynastyTab.MATCHMAKING -> EventsScreen(
                    state = state,
                    selectedEventId = uiState.selectedEventId,
                    onSelectEvent = viewModel::selectEvent,
                    onBookBout = viewModel::bookBout,
                    onMoveBoutSlot = viewModel::moveBoutSlot,
                    onReorderBoutStep = viewModel::reorderBoutSlotStep,
                    onToggleBoutTitle = viewModel::toggleBoutTitleFight,
                    onRemoveBout = viewModel::removeBout,
                    onCreateConfiguredEvent = viewModel::createConfiguredEvent,
                    onLaunchFightNight = viewModel::launchFightNight,
                    onLaunchPressTour = viewModel::launchPressTour,
                    onInspectFighter = { id ->
                        viewModel.inspectFighter(id)
                        viewModel.selectTab(DynastyTab.ROSTER)
                    },
                    onOpenCoPromoSummit = viewModel::openCoPromoSummit,
                    onApplyVenueBooking = viewModel::applyVenueBooking,
                    prefillGrudgePair = uiState.prefillGrudgeMatchPair,
                    onConsumePrefillPair = viewModel::clearPrefillGrudgeMatch
                )
                DynastyTab.TOURNAMENTS -> TournamentHubScreen(
                    state = state, onCreateTournament = viewModel::createTournament,
                    onSimulateMatchup = viewModel::simulateTournamentMatchup, onSimulateRound = viewModel::simulateTournamentRound,
                    onSimulateBashoDay = viewModel::simulateBashoDay,
                    onSimulateRemainingBasho = viewModel::simulateRemainingBasho,
                    onGenerateSumoBasho = viewModel::generateSumoBasho
                )
                DynastyTab.SANDLOT -> ExhibitionSandlotScreen(
                    state = state,
                    onLaunchLiveBout = viewModel::launchExhibitionBout
                )
                DynastyTab.INSTITUTE -> PerformanceInstituteScreen(state = state, onUpgradeDepartment = viewModel::upgradeInstituteDepartment)
                DynastyTab.GYMS -> GymPoliticsScreen(
                    state = state,
                    onInvestGoodwill = viewModel::investGymGoodwill,
                    onScoutProspect = viewModel::scoutGymProspect,
                    onSwitchFighterGym = viewModel::switchFighterGym,
                    onInspectFighter = { id ->
                        viewModel.inspectFighter(id)
                        viewModel.selectTab(DynastyTab.ROSTER)
                    }
                )
                DynastyTab.MEDIA -> MediaHubScreen(
                    state = state,
                    onLikePost = viewModel::toggleLikePost,
                    onSparkCallout = viewModel::sparkRandomCallout,
                    onBoostRivalry = viewModel::boostRivalry,
                    onBookGrudgeMatch = viewModel::bookGrudgeMatchInMatchmaking
                )
                DynastyTab.FEEDER -> FeederSeriesScreen(
                    state = state,
                    onSimulateMonth = viewModel::simulateFeederMonth,
                    onAddBudget = viewModel::addScoutingBudget,
                    onScoutProspect = viewModel::scoutProspect,
                    onSignDevelopment = viewModel::signDevelopmentContract,
                    onScoutFreeAgents = viewModel::scoutMoreFreeAgents
                )
                DynastyTab.COMMISSION -> OpsScreen(
                    state = state,
                    selectedSection = uiState.selectedOpsSection,
                    pendingHearing = uiState.pendingHearing,
                    onSelectSection = viewModel::selectOpsSection,
                    onResolveCrisis = viewModel::resolveCrisis,
                    onOpenCrisisModal = viewModel::openCrisisModal,
                    onTriggerCrisis = viewModel::triggerRandomCrisis,
                    onUpdateTestingPolicy = viewModel::updateTestingPolicy,
                    onUpdateRefStrictness = viewModel::updateRefStrictness,
                    onSubmitAppeal = viewModel::submitSuspensionAppeal,
                    onRunOocPanel = viewModel::runOocDrugPanel,
                    onOpenHearing = viewModel::openHearingModal,
                    onRequestMedicalClearance = viewModel::requestMedicalClearance,
                    onBoostRivalry = viewModel::boostRivalry
                )
                DynastyTab.FINANCE -> FinanceBroadcastScreen(
                    state = state,
                    onSignMediaDeal = viewModel::signMediaDeal,
                    onCounterRivalBid = viewModel::counterRivalBid,
                    onSignSponsor = viewModel::signSponsorDeal,
                    onTerminateSponsor = viewModel::terminateSponsorDeal,
                    onRunMonthlySettlement = viewModel::runMonthlyRecurringSettlement,
                    onSignTvOffer = viewModel::signTvOffer,
                    onTerminateTv = viewModel::terminateTvOffer
                )
                DynastyTab.LEGACY -> LegacyArchiveScreen(
                    state = state,
                    saveSlots = uiState.saveSlots,
                    activeSlotId = uiState.activeSlotId,
                    onSwitchSlot = viewModel::switchSaveSlot,
                    onSaveToSlot = viewModel::saveCurrentToSlot,
                    onRenameSlot = viewModel::renameSaveSlot,
                    onDeleteSlot = viewModel::deleteSaveSlot,
                    onOpenHofInduction = viewModel::openHofInductionModal,
                    onRunAwardsGala = viewModel::runAwardsGalaNow,
                    onOpenLifecycleReport = viewModel::openLifecycleReport,
                    onExportJson = { exportLauncher.launch("combat_dynasty_${uiState.activeSlotId}_wk${state.promotion.week}.json") },
                    onImportJson = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                    onResetDynasty = viewModel::resetDynasty
                )
            }
            // Subtle floating wrench icon in bottom-right for Commissioner Sandbox / Debug Drawer
            SmallFloatingActionButton(
                onClick = viewModel::openSandboxDrawer,
                containerColor = Slate900.copy(alpha = 0.88f),
                contentColor = Amber400,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
                    .size(48.dp)
                    .border(1.dp, Amber400.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .testTag("sandbox_wrench_fab")
            ) {
                Icon(Icons.Filled.Build, contentDescription = "Open Commissioner Sandbox", modifier = Modifier.size(20.dp))
            }
        }
    }

    CombatModalsHost(
        state = state,
        uiState = uiState,
        viewModel = viewModel,
        onExportJson = { exportLauncher.launch("combat_dynasty_${uiState.activeSlotId}_wk${state.promotion.week}.json") },
        onImportJson = { importLauncher.launch(arrayOf("application/json", "text/plain")) }
    )
}

