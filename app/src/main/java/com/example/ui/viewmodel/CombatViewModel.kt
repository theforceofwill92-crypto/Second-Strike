package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.persistence.GameRepository
import com.example.domain.engine.*
import com.example.domain.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CombatViewModel(application: Application) : AndroidViewModel(application) {

    internal val repository = GameRepository(application)
    private val _uiState = MutableStateFlow(CombatUiState())
    val uiState: StateFlow<CombatUiState> = _uiState.asStateFlow()

    private var autoPlayJob: Job? = null
    private var pendingPressConference: PressConferenceSession? = null

    init {
        viewModelScope.launch {
            val loaded = AutomatedRankingEngine.ensureInitialized(
                MediaHubEngine.ensureSeededFeed(FeederLeagueEngine.ensureInitialized(repository.loadOrCreate()))
            )
            val slots = repository.listSaveSlots()
            val activeId = repository.getActiveSlotId()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    gameState = loaded,
                    saveSlots = slots,
                    activeSlotId = activeId,
                    selectedEventId = loaded.events.firstOrNull { ev -> !ev.completed }?.id
                )
            }
        }
    }

    private fun commit(newState: GameState, message: String? = null) {
        _uiState.update {
            it.copy(
                gameState = newState,
                toastMessage = message ?: it.toastMessage,
                selectedEventId = it.selectedEventId?.takeIf { id -> newState.events.any { e -> e.id == id } }
                    ?: newState.events.firstOrNull { e -> !e.completed }?.id
            )
        }
        viewModelScope.launch {
            repository.save(newState)
            val slots = repository.listSaveSlots()
            _uiState.update { it.copy(saveSlots = slots, activeSlotId = repository.getActiveSlotId()) }
        }
    }

    fun selectTab(tab: DynastyTab) = _uiState.update { it.copy(selectedTab = tab) }
    fun selectOpsSection(section: Int) = _uiState.update { it.copy(selectedOpsSection = section) }
    fun selectRosterSection(section: Int) = _uiState.update { it.copy(selectedRosterSection = section) }
    fun selectEvent(eventId: String) = _uiState.update { it.copy(selectedEventId = eventId) }
    fun inspectFighter(fighterId: String?) = _uiState.update { it.copy(inspectFighterId = fighterId) }
    fun clearToast() = _uiState.update { it.copy(toastMessage = null) }
    fun showToast(msg: String) = _uiState.update { it.copy(toastMessage = msg) }
    fun openFighterLabDrawer() = _uiState.update { it.copy(showFighterLabDrawer = true) }
    fun closeFighterLabDrawer() = _uiState.update { it.copy(showFighterLabDrawer = false) }
    fun openCoPromoSummit() = _uiState.update { it.copy(showCoPromoSummit = true) }
    fun closeCoPromoSummit() = _uiState.update { it.copy(showCoPromoSummit = false) }
    fun openSandboxDrawer() = _uiState.update { it.copy(showSandboxDrawer = true) }
    fun closeSandboxDrawer() = _uiState.update { it.copy(showSandboxDrawer = false) }
    internal fun commitExternal(newState: GameState, msg: String? = null) = commit(newState, msg)
    internal fun updateUi(transform: (CombatUiState) -> CombatUiState) = _uiState.update(transform)

    private inline fun applyPair(block: (GameState) -> Pair<GameState, String>) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = block(current)
        commit(updated, msg)
    }

    fun setDisciplineFilter(filter: String) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.setDisciplineFilter(current, filter))
    }

    fun advanceWeek() {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.advanceWeek(current)
        val newCrisis = updated.crises.firstOrNull { c -> !c.resolved && current.crises.none { it.id == c.id } }
        val rngHit = _uiState.value.pendingHearing == null && kotlin.random.Random.nextDouble() < updated.commission.testingEnum.catchChance * 0.7 * com.example.domain.engine.PerformanceInstituteEngine.drugCancellationMultiplier(updated.performanceInstitute)
        if (rngHit) {
            val (tested, hearing, testMsg) = CommissionRegulatoryEngine.runOutOfCompetitionPanel(updated)
            if (hearing != null) {
                _uiState.update { it.copy(pendingHearing = hearing, showHearingModal = true) }
                commit(tested, testMsg); return
            }
        }
        val newLifecycle = updated.history.annualLifecycleReports.firstOrNull()?.takeIf { r -> current.history.annualLifecycleReports.none { it.year == r.year } }
        val newCeremony = updated.history.annualAwards.firstOrNull()?.takeIf { c -> current.history.annualAwards.none { it.year == c.year } }
        val newRetiredLegend = updated.roster.firstOrNull { f ->
            f.statusEnum == FighterStatus.RETIRED && current.roster.any { old -> old.id == f.id && old.statusEnum != FighterStatus.RETIRED } &&
                updated.history.hallOfFame.none { it.fighterId == f.id } && AwardsAndHofEngine.isHofEligibleLegend(updated, f)
        }
        when {
            newLifecycle != null -> _uiState.update { it.copy(activeLifecycleReport = newLifecycle) }
            newCeremony != null -> _uiState.update { it.copy(showAwardsGalaModal = newCeremony) }
            newRetiredLegend != null && _uiState.value.activeHofInductionPreview == null -> _uiState.update { it.copy(activeHofInductionPreview = AwardsAndHofEngine.buildHofPreview(updated, newRetiredLegend)) }
            newCrisis != null && newCrisis.dialogue.isNotEmpty() && _uiState.value.activeCrisisModal == null -> _uiState.update { it.copy(activeCrisisModal = newCrisis, crisisOutcome = null) }
        }
        commit(updated, msg)
    }

    fun bookBout(
        eventId: String,
        redFighterId: String,
        blueFighterId: String,
        isTitleFight: Boolean,
        slot: BoutSlot,
        boutDiscipline: Discipline? = null,
        teammateResolution: TeammateBookingResolution = TeammateBookingResolution.NONE
    ) = applyPair { DynastyEngine.bookBout(it, eventId, redFighterId, blueFighterId, isTitleFight, slot, boutDiscipline, teammateResolution) }
    fun moveBoutSlot(eventId: String, boutId: String, newSlot: BoutSlot) = applyPair { DynastyEngine.moveBoutSlot(it, eventId, boutId, newSlot) }
    fun reorderBoutSlotStep(eventId: String, boutId: String, moveUp: Boolean) = applyPair { DynastyEngine.reorderBoutSlotStep(it, eventId, boutId, moveUp) }
    fun toggleBoutTitleFight(eventId: String, boutId: String) = applyPair { DynastyEngine.toggleBoutTitleFight(it, eventId, boutId) }
    fun removeBout(eventId: String, boutId: String) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.removeBout(current, eventId, boutId), "Bout removed from card.")
    }

    fun createNewEvent(title: String, discipline: Discipline, city: String, venue: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.createNewEvent(current, title, discipline, city, venue)
        _uiState.update { it.copy(selectedEventId = updated.events.lastOrNull()?.id) }
        commit(updated, msg)
    }
    fun createConfiguredEvent(title: String, eventType: EventType, cityPreset: HostCityPreset, primaryDiscipline: Discipline, isMixedRules: Boolean) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.createConfiguredEvent(current, title, eventType, cityPreset, primaryDiscipline, isMixedRules)
        _uiState.update { it.copy(selectedEventId = updated.events.lastOrNull()?.id) }
        commit(updated, msg)
    }

    fun signFreeAgent(fighterId: String, showPurse: Long, winBonus: Long, fights: Int) = applyPair { DynastyEngine.signFreeAgent(it, fighterId, showPurse, winBonus, fights) }
    fun renewContract(fighterId: String, showPurse: Long, winBonus: Long, fights: Int, ppvPoints: Double) = applyPair { DynastyEngine.renewContract(it, fighterId, showPurse, winBonus, fights, ppvPoints) }
    fun releaseFighter(fighterId: String) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.releaseFighter(current, fighterId), "Fighter released to free agency.")
        _uiState.update { it.copy(inspectFighterId = null) }
    }
    fun finalizeNegotiatedContract(fighterId: String, isFreeAgent: Boolean, offer: NegotiationOffer) = applyPair { DynastyEngine.finalizeNegotiatedContract(it, fighterId, isFreeAgent, offer) }
    fun recordNegotiationWalkAway(fighterId: String) = applyPair { DynastyEngine.recordWalkAwayMorale(it, fighterId) }

    // EXPANSION: CUSTOM FIGHTER LAB, FEEDER SERIES & CO-PROMOTION SUMMIT
    fun injectCustomFighter(draft: CustomFighterDraft) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = CustomFighterLabEngine.injectCustomFighter(current, draft)
        if (updated !== current) _uiState.update { it.copy(showFighterLabDrawer = false, selectedTab = DynastyTab.ROSTER) }
        commit(updated, msg)
    }
    fun simulateFeederMonth() = applyPair { FeederLeagueEngine.simulateFeederMonth(it) }
    fun addScoutingBudget(amount: Long) = applyPair { FeederLeagueEngine.transferToScoutingBudget(it, amount) }
    fun scoutProspect(prospectId: String) = applyPair { FeederLeagueEngine.scoutProspect(it, prospectId) }
    fun signDevelopmentContract(prospectId: String) = applyPair { FeederLeagueEngine.signDevelopmentContract(it, prospectId) }
    fun signCoPromotionDeal(ourFighterId: String, rival: RivalChampionPreset, splitPct: Int, ruleset: CoPromoRuleset, venue: NeutralVenueOption) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = CoPromotionEngine.signCoPromotionDeal(current, ourFighterId, rival, splitPct, ruleset, venue)
        if (updated !== current) {
            _uiState.update { it.copy(showCoPromoSummit = false, selectedEventId = updated.events.lastOrNull()?.id) }
        }
        commit(updated, msg)
    }

    // MEDIA HUB, CALLOUTS & POST-FIGHT PRESS CONFERENCES
    fun toggleLikePost(postId: String) { val cur = _uiState.value.gameState ?: return; commit(MediaHubEngine.toggleLikePost(cur, postId)) }
    fun sparkRandomCallout() = applyPair { MediaHubEngine.sparkRandomCallout(it) }
    fun bookGrudgeMatchInMatchmaking(fighterAId: String, fighterBId: String) {
        val nextEv = _uiState.value.gameState?.events?.firstOrNull { !it.completed }?.id
        _uiState.update { it.copy(selectedTab = DynastyTab.MATCHMAKING, selectedEventId = nextEv ?: it.selectedEventId, prefillGrudgeMatchPair = fighterAId to fighterBId) }
    }
    fun clearPrefillGrudgeMatch() = _uiState.update { it.copy(prefillGrudgeMatchPair = null) }
    fun answerPressQuestion(option: PressOption) {
        val current = _uiState.value.gameState ?: return
        val conf = _uiState.value.activePressConference ?: return
        val (updatedState, updatedConf) = MediaHubEngine.answerPressQuestion(current, conf, option)
        _uiState.update { it.copy(activePressConference = updatedConf) }
        commit(updatedState)
    }
    fun dismissPressConference() = _uiState.update {
        it.copy(activePressConference = null, showHearingModal = it.pendingHearing != null, selectedTab = DynastyTab.MEDIA)
    }

    fun resolveCrisis(crisisId: String, optionId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, outcome, msg) = CrisisEventEngine.resolveCrisisWithOutcome(current, crisisId, optionId)
        _uiState.update { it.copy(crisisOutcome = if (it.activeCrisisModal?.id == crisisId) outcome else it.crisisOutcome) }
        commit(updated, msg)
    }
    fun openCrisisModal(crisis: Crisis) = _uiState.update { it.copy(activeCrisisModal = crisis, crisisOutcome = null) }
    fun dismissCrisisModal() = _uiState.update { it.copy(activeCrisisModal = null, crisisOutcome = null) }
    fun triggerRandomCrisis() {
        val current = _uiState.value.gameState ?: return
        val (updated, crisis) = CrisisEventEngine.triggerNewCrisisModal(current)
        if (crisis != null) {
            _uiState.update { it.copy(activeCrisisModal = crisis, crisisOutcome = null) }
            commit(updated, "BREAKING CRISIS: ${crisis.title}")
        }
    }

    fun updateTestingPolicy(policy: TestingPolicy) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.updateTestingPolicy(current, policy), "Drug testing policy: ${policy.label}")
    }
    fun updateRefStrictness(level: Int) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.updateRefStrictness(current, level), "Referee stoppage strictness set to $level/3.")
    }
    fun submitSuspensionAppeal(fighterId: String) = applyPair { DynastyEngine.submitSuspensionAppeal(it, fighterId) }
    fun orderRandomDrugTest(fighterId: String) = applyPair { DynastyEngine.orderRandomDrugTest(it, fighterId) }
    fun runOocDrugPanel() {
        val current = _uiState.value.gameState ?: return
        val (updated, hearing, msg) = CommissionRegulatoryEngine.runOutOfCompetitionPanel(current)
        if (hearing != null) _uiState.update { it.copy(pendingHearing = hearing, showHearingModal = true) }
        commit(updated, msg)
    }
    fun openHearingModal() { if (_uiState.value.pendingHearing != null) _uiState.update { it.copy(showHearingModal = true) } }
    fun dismissHearingModal() = _uiState.update { it.copy(showHearingModal = false) }
    fun issueCommissionRuling(ruling: CommissionHearingRuling) {
        val current = _uiState.value.gameState ?: return
        val hearing = _uiState.value.pendingHearing ?: return
        val (updated, msg) = CommissionRegulatoryEngine.issueCommissionRuling(current, hearing, ruling)
        _uiState.update { it.copy(pendingHearing = null, showHearingModal = false) }
        commit(updated, msg)
    }
    fun requestMedicalClearance(fighterId: String) = applyPair { CommissionRegulatoryEngine.requestMedicalClearance(it, fighterId) }
    fun launchPressTour(eventId: String) = applyPair { DynastyEngine.launchPressTour(it, eventId) }
    fun boostRivalry(rivalryId: String) = applyPair { DynastyEngine.boostRivalry(it, rivalryId) }
    fun upgradeBroadcastTier() = applyPair { DynastyEngine.upgradeBroadcastTier(it) }
    fun signMediaDeal(dealId: String) = applyPair { FinanceBroadcastEngine.signMediaDeal(it, dealId) }
    fun counterRivalBid(bid: RivalPoachingBid) = applyPair { FinanceBroadcastEngine.counterRivalBid(it, bid) }
    fun inductHallOfFame(fighterId: String) = openHofInductionModal(fighterId)
    fun runAwardsGalaNow() {
        val current = _uiState.value.gameState ?: return
        val (updated, ceremony) = AwardsAndHofEngine.triggerDecemberAwards(current, current.promotion.year)
        _uiState.update { it.copy(showAwardsGalaModal = ceremony) }
        commit(updated, "${ceremony.year} Awards Gala held • Grade ${ceremony.reportCard.grade} (${ceremony.reportCard.perkTitle})!")
    }
    fun dismissAwardsGala() = _uiState.update { it.copy(showAwardsGalaModal = null) }
    fun openHofInductionModal(fighterId: String) {
        val current = _uiState.value.gameState ?: return
        val fighter = current.roster.firstOrNull { it.id == fighterId } ?: return
        _uiState.update { it.copy(activeHofInductionPreview = AwardsAndHofEngine.buildHofPreview(current, fighter)) }
    }
    fun dismissHofInductionModal() = _uiState.update { it.copy(activeHofInductionPreview = null) }
    fun confirmHofInduction(fighterId: String, customTribute: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = AwardsAndHofEngine.inductWithCustomPlaque(current, fighterId, customTribute)
        _uiState.update { it.copy(activeHofInductionPreview = null) }
        commit(updated, msg)
    }

    // FIGHT WEEK & LIVE FIGHT NIGHT FLOW
    fun launchFightNight(eventId: String) {
        val current = _uiState.value.gameState ?: return
        val fw = FightWeekEngine.startFightWeek(current, eventId)
        if (fw == null) {
            showToast("Book at least one bout before entering Fight Week.")
            return
        }
        autoPlayJob?.cancel()
        _uiState.update { it.copy(fightWeekSession = fw, liveSession = null) }
    }

    fun advanceFightWeekDay() {
        val current = _uiState.value.gameState ?: return
        val session = _uiState.value.fightWeekSession ?: return
        val (updated, nextSession) = FightWeekEngine.advanceDay(current, session)
        _uiState.update { it.copy(fightWeekSession = nextSession) }
        if (updated != current) commit(updated)
    }

    fun resolveMissedWeight(action: MissedWeightAction) {
        val current = _uiState.value.gameState ?: return
        val session = _uiState.value.fightWeekSession ?: return
        val disruption = session.activeDisruption as? FightWeekDisruption.MissedWeight ?: return
        val (updated, nextSession, msg) = FightWeekEngine.resolveMissedWeight(current, session, disruption, action)
        val withBuzz = MediaHubEngine.postWeighInMiss(updated, disruption.fighterName, disruption.fighterId, disruption.weightOverLbs)
        _uiState.update { it.copy(fightWeekSession = nextSession) }
        commit(withBuzz, msg)
    }

    fun resolveInjuryReplacement(candidate: ReplacementCandidate?) {
        val current = _uiState.value.gameState ?: return
        val session = _uiState.value.fightWeekSession ?: return
        val disruption = session.activeDisruption as? FightWeekDisruption.InjuryWithdrawal ?: return
        val (updated, nextSession, msg) = FightWeekEngine.resolveInjuryWithdrawal(current, session, disruption, candidate)
        _uiState.update { it.copy(fightWeekSession = nextSession) }
        commit(updated, msg)
    }

    fun launchBroadcastFromFightWeek() {
        val current = _uiState.value.gameState ?: return
        val fw = _uiState.value.fightWeekSession ?: return
        val event = current.events.firstOrNull { it.id == fw.eventId && !it.completed } ?: return
        if (event.bouts.isEmpty()) {
            _uiState.update { it.copy(fightWeekSession = null) }
            showToast("All bouts cancelled — Fight Week closed.")
            return
        }
        autoPlayJob?.cancel()
        val live = FightSimulator.simulateEvent(current, event)
        _uiState.update { it.copy(fightWeekSession = null, liveSession = live) }
    }

    fun closeFightWeek() {
        _uiState.update { it.copy(fightWeekSession = null) }
    }

    fun stepLiveFightNight() {
        val session = _uiState.value.liveSession ?: return
        val res = LiveSessionCursor.step(session) ?: return
        if (res.shouldCompleteEvent) {
            completeLiveEvent()
            return
        }
        if (res.stopAutoPlay) autoPlayJob?.cancel()
        _uiState.update { it.copy(liveSession = res.session) }
    }

    fun skipToBoutFinish() {
        val session = _uiState.value.liveSession ?: return
        val next = LiveSessionCursor.skipToFinish(session) ?: return
        autoPlayJob?.cancel()
        _uiState.update { it.copy(liveSession = next) }
    }

    fun quickSimPrelims() {
        val session = _uiState.value.liveSession ?: return
        val next = LiveSessionCursor.quickSimPrelims(session) ?: return
        autoPlayJob?.cancel()
        _uiState.update { it.copy(liveSession = next, toastMessage = "Prelims quick-simmed — Main Card live!") }
    }

    fun toggleAutoPlay() {
        val session = _uiState.value.liveSession ?: return
        if (session.finishedEvent) return
        val next = !session.autoPlaying
        _uiState.update { it.copy(liveSession = session.copy(autoPlaying = next)) }
        if (next) {
            autoPlayJob?.cancel()
            autoPlayJob = viewModelScope.launch {
                while (_uiState.value.liveSession?.autoPlaying == true) {
                    delay(1250L)
                    val cur = _uiState.value.liveSession ?: break
                    val bout = cur.activeSimBout ?: break
                    if (cur.currentRoundIndex < bout.rounds.lastIndex) {
                        stepLiveFightNight()
                    } else {
                        _uiState.update { it.copy(liveSession = cur.copy(autoPlaying = false)) }
                        break
                    }
                }
            }
        } else {
            autoPlayJob?.cancel()
        }
    }

    fun completeLiveEvent() {
        val session = _uiState.value.liveSession ?: return
        if (session.finishedEvent) return
        autoPlayJob?.cancel()
        if (session.isExhibition) {
            _uiState.update { it.copy(liveSession = null, toastMessage = "Exhibition bout finished — zero career stats affected.") }
            return
        }
        val state = _uiState.value.gameState ?: return
        val (baseUpdated, summary) = DynastyEngine.applyFightNightResults(state, session)
        val eventPosts = MediaHubEngine.generatePostsForEvent(baseUpdated, session)
        var updatedState = SponsorshipAndBroadcastEngine.recordCompletedEvent(
            baseUpdated.copy(
                media = baseUpdated.media.copy(socialFeed = (eventPosts + baseUpdated.media.socialFeed).take(40))
            ),
            session
        )
        val postHearing = if (_uiState.value.pendingHearing == null) {
            CommissionRegulatoryEngine.rollPostFightDrugTest(updatedState, session.simulatedBouts)
        } else null
        if (postHearing != null) {
            updatedState = MediaHubEngine.postDrugFailure(updatedState, postHearing.fighterName, postHearing.fighterId, postHearing.source.label)
        }
        pendingPressConference = MediaHubEngine.buildPressConference(updatedState, session)
        _uiState.update {
            it.copy(
                gameState = updatedState,
                liveSession = session.copy(autoPlaying = false, finishedEvent = true, summary = summary),
                pendingHearing = postHearing ?: it.pendingHearing,
                toastMessage = if (postHearing != null) "Event Complete • ALERT: ${postHearing.fighterName} failed post-fight PED test!" else "Event Complete! Net ${DynastyEngine.formatMoneyShort(summary.netProfit)}"
            )
        }
        viewModelScope.launch { repository.save(updatedState) }
    }

    fun closeLiveFightNight() {
        autoPlayJob?.cancel()
        val wasExhibition = _uiState.value.liveSession?.isExhibition == true
        if (wasExhibition) {
            _uiState.update { it.copy(liveSession = null) }
            return
        }
        val nextPresser = pendingPressConference
        pendingPressConference = null
        _uiState.update {
            it.copy(
                liveSession = null,
                activePressConference = nextPresser ?: it.activePressConference,
                showHearingModal = nextPresser == null && it.pendingHearing != null,
                selectedEventId = it.gameState?.events?.firstOrNull { e -> !e.completed }?.id
            )
        }
    }

    // JSON EXPORT / IMPORT / RESET
    suspend fun getExportJsonString(): String? = _uiState.value.gameState?.let { repository.exportJson(it) }
    fun importJsonString(rawJson: String) {
        viewModelScope.launch {
            repository.importJson(rawJson)
                .onSuccess { imp ->
                    _uiState.update { it.copy(gameState = imp, selectedEventId = imp.events.firstOrNull { e -> !e.completed }?.id, toastMessage = "Imported ${imp.promotion.name} (Week ${imp.promotion.week})") }
                }
                .onFailure { err -> showToast("Import failed: ${err.message ?: "Invalid JSON"}") }
        }
    }
    fun resetDynasty() {
        viewModelScope.launch {
            val fresh = repository.resetDynasty()
            val slots = repository.listSaveSlots()
            _uiState.update { it.copy(gameState = fresh, saveSlots = slots, liveSession = null, selectedEventId = fresh.events.firstOrNull { e -> !e.completed }?.id, toastMessage = "Started a fresh Combat Dynasty campaign.") }
        }
    }
    override fun onCleared() { super.onCleared(); autoPlayJob?.cancel() }
}
