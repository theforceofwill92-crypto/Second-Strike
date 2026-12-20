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

    private val repository = GameRepository(application)
    private val _uiState = MutableStateFlow(CombatUiState())
    val uiState: StateFlow<CombatUiState> = _uiState.asStateFlow()

    private var autoPlayJob: Job? = null

    init {
        viewModelScope.launch {
            val loaded = repository.loadOrCreate()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    gameState = loaded,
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
        }
    }

    fun selectTab(tab: DynastyTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectOpsSection(section: Int) {
        _uiState.update { it.copy(selectedOpsSection = section) }
    }

    fun selectRosterSection(section: Int) {
        _uiState.update { it.copy(selectedRosterSection = section) }
    }

    fun selectEvent(eventId: String) {
        _uiState.update { it.copy(selectedEventId = eventId) }
    }

    fun setDisciplineFilter(filter: String) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.setDisciplineFilter(current, filter))
    }

    fun inspectFighter(fighterId: String?) {
        _uiState.update { it.copy(inspectFighterId = fighterId) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun advanceWeek() {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.advanceWeek(current)
        val rngHit = _uiState.value.pendingHearing == null && kotlin.random.Random.nextDouble() < updated.commission.testingEnum.catchChance * 0.7
        if (rngHit) {
            val (tested, hearing, testMsg) = CommissionRegulatoryEngine.runOutOfCompetitionPanel(updated)
            if (hearing != null) {
                _uiState.update { it.copy(pendingHearing = hearing, showHearingModal = true) }
                commit(tested, testMsg)
                return
            }
        }
        commit(updated, msg)
    }

    fun bookBout(
        eventId: String,
        redFighterId: String,
        blueFighterId: String,
        isTitleFight: Boolean,
        slot: BoutSlot,
        boutDiscipline: Discipline? = null
    ) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.bookBout(current, eventId, redFighterId, blueFighterId, isTitleFight, slot, boutDiscipline)
        commit(updated, msg)
    }

    fun moveBoutSlot(eventId: String, boutId: String, newSlot: BoutSlot) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.moveBoutSlot(current, eventId, boutId, newSlot)
        commit(updated, msg)
    }

    fun reorderBoutSlotStep(eventId: String, boutId: String, moveUp: Boolean) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.reorderBoutSlotStep(current, eventId, boutId, moveUp)
        commit(updated, msg)
    }

    fun toggleBoutTitleFight(eventId: String, boutId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.toggleBoutTitleFight(current, eventId, boutId)
        commit(updated, msg)
    }

    fun removeBout(eventId: String, boutId: String) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.removeBout(current, eventId, boutId), "Bout removed from card.")
    }

    fun createNewEvent(title: String, discipline: Discipline, city: String, venue: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.createNewEvent(current, title, discipline, city, venue)
        val createdId = updated.events.lastOrNull()?.id
        _uiState.update { it.copy(selectedEventId = createdId) }
        commit(updated, msg)
    }

    fun createConfiguredEvent(
        title: String,
        eventType: EventType,
        cityPreset: HostCityPreset,
        primaryDiscipline: Discipline,
        isMixedRules: Boolean
    ) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.createConfiguredEvent(current, title, eventType, cityPreset, primaryDiscipline, isMixedRules)
        val createdId = updated.events.lastOrNull()?.id
        _uiState.update { it.copy(selectedEventId = createdId) }
        commit(updated, msg)
    }

    fun signFreeAgent(fighterId: String, showPurse: Long, winBonus: Long, fights: Int) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.signFreeAgent(current, fighterId, showPurse, winBonus, fights)
        commit(updated, msg)
    }

    fun renewContract(fighterId: String, showPurse: Long, winBonus: Long, fights: Int, ppvPoints: Double) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.renewContract(current, fighterId, showPurse, winBonus, fights, ppvPoints)
        commit(updated, msg)
    }

    fun releaseFighter(fighterId: String) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.releaseFighter(current, fighterId), "Fighter released to free agency.")
        _uiState.update { it.copy(inspectFighterId = null) }
    }

    fun finalizeNegotiatedContract(fighterId: String, isFreeAgent: Boolean, offer: NegotiationOffer) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.finalizeNegotiatedContract(current, fighterId, isFreeAgent, offer)
        commit(updated, msg)
    }

    fun recordNegotiationWalkAway(fighterId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.recordWalkAwayMorale(current, fighterId)
        commit(updated, msg)
    }

    fun resolveCrisis(crisisId: String, optionId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.resolveCrisis(current, crisisId, optionId)
        commit(updated, msg)
    }

    fun updateTestingPolicy(policy: TestingPolicy) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.updateTestingPolicy(current, policy), "Drug testing policy: ${policy.label}")
    }

    fun updateRefStrictness(level: Int) {
        val current = _uiState.value.gameState ?: return
        commit(DynastyEngine.updateRefStrictness(current, level), "Referee stoppage strictness set to $level/3.")
    }

    fun submitSuspensionAppeal(fighterId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.submitSuspensionAppeal(current, fighterId)
        commit(updated, msg)
    }

    fun orderRandomDrugTest(fighterId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.orderRandomDrugTest(current, fighterId)
        commit(updated, msg)
    }

    fun runOocDrugPanel() {
        val current = _uiState.value.gameState ?: return
        val (updated, hearing, msg) = CommissionRegulatoryEngine.runOutOfCompetitionPanel(current)
        if (hearing != null) _uiState.update { it.copy(pendingHearing = hearing, showHearingModal = true) }
        commit(updated, msg)
    }

    fun openHearingModal() {
        if (_uiState.value.pendingHearing != null) _uiState.update { it.copy(showHearingModal = true) }
    }

    fun dismissHearingModal() {
        _uiState.update { it.copy(showHearingModal = false) }
    }

    fun issueCommissionRuling(ruling: CommissionHearingRuling) {
        val current = _uiState.value.gameState ?: return
        val hearing = _uiState.value.pendingHearing ?: return
        val (updated, msg) = CommissionRegulatoryEngine.issueCommissionRuling(current, hearing, ruling)
        _uiState.update { it.copy(pendingHearing = null, showHearingModal = false) }
        commit(updated, msg)
    }

    fun requestMedicalClearance(fighterId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = CommissionRegulatoryEngine.requestMedicalClearance(current, fighterId)
        commit(updated, msg)
    }

    fun launchPressTour(eventId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.launchPressTour(current, eventId)
        commit(updated, msg)
    }

    fun boostRivalry(rivalryId: String) {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.boostRivalry(current, rivalryId)
        commit(updated, msg)
    }

    fun upgradeBroadcastTier() {
        val current = _uiState.value.gameState ?: return
        val (updated, msg) = DynastyEngine.upgradeBroadcastTier(current)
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
        _uiState.update { it.copy(fightWeekSession = nextSession) }
        commit(updated, msg)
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
        val state = _uiState.value.gameState ?: return
        val session = _uiState.value.liveSession ?: return
        if (session.finishedEvent) return
        autoPlayJob?.cancel()
        val (updatedState, summary) = DynastyEngine.applyFightNightResults(state, session)
        val postHearing = if (_uiState.value.pendingHearing == null) {
            CommissionRegulatoryEngine.rollPostFightDrugTest(updatedState, session.simulatedBouts)
        } else null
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
        _uiState.update {
            it.copy(
                liveSession = null,
                showHearingModal = it.pendingHearing != null,
                selectedEventId = it.gameState?.events?.firstOrNull { e -> !e.completed }?.id
            )
        }
    }

    // JSON EXPORT / IMPORT / RESET
    suspend fun getExportJsonString(): String? {
        val state = _uiState.value.gameState ?: return null
        return repository.exportJson(state)
    }

    fun importJsonString(rawJson: String) {
        viewModelScope.launch {
            repository.importJson(rawJson)
                .onSuccess { imported ->
                    _uiState.update {
                        it.copy(
                            gameState = imported,
                            selectedEventId = imported.events.firstOrNull { e -> !e.completed }?.id,
                            toastMessage = "Imported ${imported.promotion.name} (Week ${imported.promotion.week})"
                        )
                    }
                }
                .onFailure { err ->
                    showToast("Import failed: ${err.message ?: "Invalid JSON"}")
                }
        }
    }

    fun resetDynasty() {
        viewModelScope.launch {
            val fresh = repository.resetDynasty()
            _uiState.update {
                it.copy(
                    gameState = fresh,
                    liveSession = null,
                    selectedEventId = fresh.events.firstOrNull { e -> !e.completed }?.id,
                    toastMessage = "Started a fresh Combat Dynasty campaign."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoPlayJob?.cancel()
    }
}
