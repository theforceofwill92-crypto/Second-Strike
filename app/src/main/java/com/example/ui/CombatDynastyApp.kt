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
import com.example.ui.components.CombatModalsHost
import com.example.ui.components.StatusBadge
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.CombatViewModel
import com.example.ui.viewmodel.DynastyTab
import com.example.ui.viewmodel.applyVenueBooking
import com.example.ui.viewmodel.transitionWrestlerToMma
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
                BroadcastTopBar(
                    promotionName = state.promotion.name,
                    week = state.promotion.week,
                    year = state.promotion.year,
                    cash = state.finances.cashBalance,
                    rosterCount = state.roster.size,
                    crisisCount = unresolvedCrisesCount,
                    onCrisisClick = { viewModel.selectOpsSection(0); viewModel.selectTab(DynastyTab.COMMISSION) },
                    quickMenu = {
                        com.example.ui.components.CommissionerQuickActionMenu(
                            onAdvanceWeek = viewModel::advanceWeek,
                            onOpenFighterLab = viewModel::openFighterLabDrawer,
                            onOpenCoPromoSummit = viewModel::openCoPromoSummit,
                            onSelectTab = viewModel::selectTab
                        )
                    }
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
                    onTransitionToMma = viewModel::transitionWrestlerToMma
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
                    onSignDevelopment = viewModel::signDevelopmentContract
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
                    onCounterRivalBid = viewModel::counterRivalBid
                )
                DynastyTab.LEGACY -> LegacyArchiveScreen(
                    state = state,
                    onOpenHofInduction = viewModel::openHofInductionModal,
                    onRunAwardsGala = viewModel::runAwardsGalaNow,
                    onExportJson = { exportLauncher.launch("combat_dynasty_wk${state.promotion.week}.json") },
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
        onExportJson = { exportLauncher.launch("combat_dynasty_wk${state.promotion.week}.json") },
        onImportJson = { importLauncher.launch(arrayOf("application/json", "text/plain")) }
    )
}

@Composable
private fun BroadcastTopBar(
    promotionName: String,
    week: Int,
    year: Int,
    cash: Long,
    rosterCount: Int,
    crisisCount: Int,
    onCrisisClick: () -> Unit,
    quickMenu: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("COMBAT DYNASTY", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp, letterSpacing = 0.6.sp), color = Slate50, maxLines = 1)
                StatusBadge(text = "WK $week", color = Emerald400, backgroundColor = Emerald950)
                StatusBadge(text = "$rosterCount FTR", color = Sky400, backgroundColor = Sky950)
            }
            Text("$promotionName • $year • 4 Disciplines", style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(DynastyEngine.formatMoneyShort(cash), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (cash >= 0) Emerald400 else Rose400)
            if (crisisCount > 0) {
                IconButton(onClick = onCrisisClick, modifier = Modifier.testTag("topbar_crisis_button")) {
                    Icon(Icons.Filled.Warning, contentDescription = "View active crises", tint = Rose400, modifier = Modifier.size(20.dp))
                }
            }
            quickMenu()
        }
    }
}

@Composable
private fun TopNavigationShell(
    selectedTab: DynastyTab,
    crisisCount: Int,
    onSelectTab: (DynastyTab) -> Unit,
    onOpenFighterLab: () -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(Slate950.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(DynastyTab.entries) { tab ->
            val selected = selectedTab == tab
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("top_nav_${tab.name.lowercase()}"),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) Emerald950 else Slate900,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) Emerald400 else Slate800
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = null,
                        tint = if (selected) Emerald400 else Slate400,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tab.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) Emerald400 else Slate200,
                        maxLines = 1
                    )
                    if (tab == DynastyTab.COMMISSION && crisisCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Rose500)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = crisisCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Slate50
                            )
                        }
                    }
                }
            }
        }
        item {
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenFighterLab() }
                    .testTag("top_nav_fighter_lab"),
                shape = RoundedCornerShape(10.dp),
                color = Violet950,
                border = BorderStroke(1.dp, Violet400)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = Violet400, modifier = Modifier.size(16.dp))
                    Text(
                        text = "FIGHTER LAB",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Violet400,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun tabIcon(tab: DynastyTab, selected: Boolean) = when (tab) {
    DynastyTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    DynastyTab.ROSTER -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
    DynastyTab.MATCHMAKING -> if (selected) Icons.Filled.SportsMma else Icons.Outlined.SportsMma
    DynastyTab.MEDIA -> if (selected) Icons.Filled.Forum else Icons.Outlined.Forum
    DynastyTab.FEEDER -> if (selected) Icons.Filled.Radar else Icons.Outlined.Radar
    DynastyTab.COMMISSION -> if (selected) Icons.Filled.Gavel else Icons.Outlined.Gavel
    DynastyTab.FINANCE -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    DynastyTab.LEGACY -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
}
