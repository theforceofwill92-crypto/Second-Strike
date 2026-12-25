package com.example.domain.engine

import com.example.domain.model.*
import java.util.UUID

object DynastyEngine {

    internal fun uid(prefix: String) = "${prefix}_${UUID.randomUUID().toString().take(8)}"

    fun setDisciplineFilter(state: GameState, filter: String): GameState =
        state.copy(promotion = state.promotion.copy(activeDisciplineFilter = filter))

    fun advanceWeek(state: GameState, seed: Long = System.currentTimeMillis()): Pair<GameState, String> =
        DynastyOperationsEngine.advanceWeek(state, seed)

    fun applyFightNightResults(state: GameState, session: LiveFightNightSession): Pair<GameState, FightNightSummary> =
        DynastyEventEngine.applyFightNightResults(state, session)

    fun bookBout(
        state: GameState,
        eventId: String,
        redFighterId: String,
        blueFighterId: String,
        isTitleFight: Boolean,
        slot: BoutSlot,
        boutDiscipline: Discipline? = null,
        teammateResolution: TeammateBookingResolution = TeammateBookingResolution.NONE
    ): Pair<GameState, String> =
        MatchmakingEngine.bookBout(state, eventId, redFighterId, blueFighterId, isTitleFight, slot, boutDiscipline, teammateResolution)

    fun moveBoutSlot(state: GameState, eventId: String, boutId: String, newSlot: BoutSlot): Pair<GameState, String> =
        MatchmakingEngine.moveBoutSlot(state, eventId, boutId, newSlot)

    fun reorderBoutSlotStep(state: GameState, eventId: String, boutId: String, moveUp: Boolean): Pair<GameState, String> =
        MatchmakingEngine.reorderBoutSlotStep(state, eventId, boutId, moveUp)

    fun toggleBoutTitleFight(state: GameState, eventId: String, boutId: String): Pair<GameState, String> =
        MatchmakingEngine.toggleBoutTitleFight(state, eventId, boutId)

    fun removeBout(state: GameState, eventId: String, boutId: String): GameState =
        DynastyEventEngine.removeBout(state, eventId, boutId)

    fun createNewEvent(
        state: GameState,
        title: String,
        discipline: Discipline,
        city: String,
        venue: String
    ): Pair<GameState, String> =
        DynastyEventEngine.createNewEvent(state, title, discipline, city, venue)

    fun createConfiguredEvent(
        state: GameState,
        title: String,
        eventType: EventType,
        cityPreset: HostCityPreset,
        primaryDiscipline: Discipline,
        isMixedRules: Boolean
    ): Pair<GameState, String> =
        MatchmakingEngine.createConfiguredEvent(state, title, eventType, cityPreset, primaryDiscipline, isMixedRules)

    fun signFreeAgent(state: GameState, fighterId: String, showPurse: Long, winBonus: Long, fights: Int): Pair<GameState, String> =
        DynastyOperationsEngine.signFreeAgent(state, fighterId, showPurse, winBonus, fights)

    fun renewContract(state: GameState, fighterId: String, showPurse: Long, winBonus: Long, fights: Int, ppvPoints: Double): Pair<GameState, String> =
        DynastyOperationsEngine.renewContract(state, fighterId, showPurse, winBonus, fights, ppvPoints)

    fun releaseFighter(state: GameState, fighterId: String): GameState =
        DynastyOperationsEngine.releaseFighter(state, fighterId)

    fun finalizeNegotiatedContract(
        state: GameState,
        fighterId: String,
        isFreeAgent: Boolean,
        offer: NegotiationOffer
    ): Pair<GameState, String> =
        ContractNegotiationEngine.applyAcceptedDeal(state, fighterId, isFreeAgent, offer)

    fun recordWalkAwayMorale(state: GameState, fighterId: String): Pair<GameState, String> =
        ContractNegotiationEngine.applyWalkAwayMorale(state, fighterId)

    fun resolveCrisis(state: GameState, crisisId: String, optionId: String): Pair<GameState, String> =
        DynastyOperationsEngine.resolveCrisis(state, crisisId, optionId)

    fun updateTestingPolicy(state: GameState, policy: TestingPolicy): GameState =
        DynastyOperationsEngine.updateTestingPolicy(state, policy)

    fun updateRefStrictness(state: GameState, level: Int): GameState =
        DynastyOperationsEngine.updateRefStrictness(state, level)

    fun submitSuspensionAppeal(state: GameState, fighterId: String): Pair<GameState, String> =
        DynastyOperationsEngine.submitSuspensionAppeal(state, fighterId)

    fun orderRandomDrugTest(state: GameState, fighterId: String): Pair<GameState, String> =
        DynastyOperationsEngine.orderRandomDrugTest(state, fighterId)

    fun launchPressTour(state: GameState, eventId: String): Pair<GameState, String> =
        DynastyOperationsEngine.launchPressTour(state, eventId)

    fun boostRivalry(state: GameState, rivalryId: String): Pair<GameState, String> =
        DynastyOperationsEngine.boostRivalry(state, rivalryId)

    fun upgradeBroadcastTier(state: GameState): Pair<GameState, String> =
        DynastyOperationsEngine.upgradeBroadcastTier(state)

    fun formatMoneyShort(amount: Long): String {
        val sign = if (amount < 0) "-" else ""
        val absVal = kotlin.math.abs(amount)
        return when {
            absVal >= 1_000_000L -> "${sign}$${String.format("%.2f", absVal / 1_000_000.0)}M"
            absVal >= 1_000L -> "${sign}$${absVal / 1_000L}K"
            else -> "${sign}$$absVal"
        }
    }

    fun formatCompact(value: Long): String = when {
        value >= 1_000_000L -> "${String.format("%.2f", value / 1_000_000.0)}M"
        value >= 1_000L -> "${value / 1_000L}K"
        else -> value.toString()
    }
}
