package com.example.domain.engine

import com.example.domain.model.*

internal object MatchmakingEngine {

    fun createConfiguredEvent(
        state: GameState,
        title: String,
        eventType: EventType,
        cityPreset: HostCityPreset,
        primaryDiscipline: Discipline,
        isMixedRules: Boolean
    ): Pair<GameState, String> {
        val defaultTitle = when {
            isMixedRules -> "Dynasty Supercard ${state.promotion.totalEventsHeld + 1}"
            eventType == EventType.PPV_MEGA_CARD -> "${primaryDiscipline.shortCode} PPV ${state.promotion.totalEventsHeld + 1}"
            eventType == EventType.INTERNATIONAL_STADIUM -> "${cityPreset.city.substringBefore(",")} Stadium Show"
            else -> "${primaryDiscipline.shortCode} Fight Night ${state.promotion.totalEventsHeld + 1}"
        }
        val subtitle = if (isMixedRules) {
            "Mixed-Rules Supercard • ${eventType.shortLabel}"
        } else {
            "${eventType.shortLabel} • ${primaryDiscipline.arenaType}"
        }
        val newEvent = FightEvent(
            id = DynastyEngine.uid("ev"),
            title = title.ifBlank { defaultTitle },
            subtitle = subtitle,
            discipline = primaryDiscipline.name,
            week = state.promotion.week + 2,
            venue = cityPreset.venue,
            city = cityPreset.city,
            arenaCapacity = cityPreset.capacity,
            broadcastTier = state.promotion.broadcastTier,
            hype = eventType.minHype + (if (isMixedRules) 6 else 0),
            marketingSpend = 0L,
            completed = false,
            bouts = emptyList(),
            eventType = eventType.name,
            siteFee = cityPreset.siteFee,
            isMixedRules = isMixedRules
        )
        return state.copy(events = state.events + newEvent, savedAtMillis = System.currentTimeMillis()) to
            "Created ${newEvent.title} (${cityPreset.city} • Site Fee ${DynastyEngine.formatMoneyShort(cityPreset.siteFee)})"
    }

    fun bookBout(
        state: GameState,
        eventId: String,
        redFighterId: String,
        blueFighterId: String,
        isTitleFight: Boolean,
        slot: BoutSlot,
        boutDiscipline: Discipline? = null,
        teammateResolution: TeammateBookingResolution = TeammateBookingResolution.NONE
    ): Pair<GameState, String> {
        val event = state.events.firstOrNull { it.id == eventId && !it.completed }
            ?: return state to "Event not found or completed."
        if (redFighterId == blueFighterId) return state to "Select two different fighters."
        val red = state.roster.firstOrNull { it.id == redFighterId } ?: return state to "Red corner fighter missing."
        val blue = state.roster.firstOrNull { it.id == blueFighterId } ?: return state to "Blue corner fighter missing."
        if (!red.isAvailableToFight) return state to "${red.name} is locked from matchmaking (${red.statusNote.ifBlank { "Suspended/Injured" }})."
        if (!blue.isAvailableToFight) return state to "${blue.name} is locked from matchmaking (${blue.statusNote.ifBlank { "Suspended/Injured" }})."

        var workingState = state
        var teammateNote = ""
        if (GymPoliticsEngine.areTeammates(workingState, redFighterId, blueFighterId)) {
            if (teammateResolution == TeammateBookingResolution.NONE) {
                return workingState to "TEAMMATE REFUSAL: ${red.name} & ${blue.name} train at ${red.gymAffiliation}. Pay Split Bonus (+50%) or trigger Betrayal."
            }
            val (postGym, msg) = GymPoliticsEngine.applyTeammateBookingResolution(workingState, redFighterId, blueFighterId, teammateResolution)
            if (postGym === workingState) return workingState to msg
            workingState = postGym
            teammateNote = " • $msg"
        }

        val disc = if (event.isMixedRules && boutDiscipline != null) boutDiscipline else event.disciplineEnum
        val effectiveTitle = isTitleFight
        val rounds = when {
            effectiveTitle && slot == BoutSlot.MAIN_EVENT && disc == Discipline.MMA -> 5
            effectiveTitle -> disc.titleRounds
            slot == BoutSlot.MAIN_EVENT && disc == Discipline.MMA -> 5
            else -> disc.standardRounds
        }
        val mins = if (disc == Discipline.GRAPPLING && effectiveTitle) 15 else disc.roundMinutes

        val newBout = Bout(
            id = DynastyEngine.uid("bout"),
            divisionId = red.divisionId,
            discipline = disc.name,
            redFighterId = red.id,
            blueFighterId = blue.id,
            slot = slot.name,
            isTitleFight = effectiveTitle,
            rounds = rounds,
            roundMinutes = mins,
            gender = red.gender
        )
        val chem = EventProjectionEngine.calculateBoutChemistry(
            red, blue, workingState.divisions.firstOrNull { it.id == red.divisionId }, workingState.media.rivalries, newBout.id, effectiveTitle
        )
        val updatedEvents = workingState.events.map { ev ->
            if (ev.id == eventId) {
                val withBout = ev.copy(bouts = ev.bouts + newBout)
                val projected = EventProjectionEngine.projectEvent(workingState, withBout)
                withBout.copy(hype = projected.projectedHype)
            } else ev
        }
        return workingState.copy(events = updatedEvents, savedAtMillis = System.currentTimeMillis()) to
            "Booked ${red.name} vs. ${blue.name} (${slot.label})" +
            (if (chem.isRivalry) " • RIVALRY HEAT ${chem.rivalryHeat}!" else " • ${chem.matchupLabel}") + teammateNote
    }

    fun moveBoutSlot(state: GameState, eventId: String, boutId: String, newSlot: BoutSlot): Pair<GameState, String> {
        val updatedEvents = state.events.map { ev ->
            if (ev.id == eventId && !ev.completed) {
                val updatedBouts = ev.bouts.map { b ->
                    if (b.id == boutId) {
                        val disc = b.disciplineEnum
                        val shouldBe5Rounds = newSlot == BoutSlot.MAIN_EVENT && (b.isTitleFight || disc == Discipline.MMA)
                        val newRounds = when {
                            b.isTitleFight -> disc.titleRounds
                            shouldBe5Rounds -> 5
                            else -> disc.standardRounds
                        }
                        b.copy(slot = newSlot.name, rounds = newRounds)
                    } else b
                }
                val modified = ev.copy(bouts = updatedBouts)
                val proj = EventProjectionEngine.projectEvent(state, modified)
                modified.copy(hype = proj.projectedHype)
            } else ev
        }
        return state.copy(events = updatedEvents, savedAtMillis = System.currentTimeMillis()) to "Moved bout to ${newSlot.label}."
    }

    fun toggleBoutTitleFight(state: GameState, eventId: String, boutId: String): Pair<GameState, String> {
        val updatedEvents = state.events.map { ev ->
            if (ev.id == eventId && !ev.completed) {
                val updatedBouts = ev.bouts.map { b ->
                    if (b.id == boutId) {
                        val nextTitle = !b.isTitleFight
                        val disc = b.disciplineEnum
                        val rounds = when {
                            nextTitle -> disc.titleRounds
                            b.slotEnum == BoutSlot.MAIN_EVENT && disc == Discipline.MMA -> 5
                            else -> disc.standardRounds
                        }
                        val mins = if (disc == Discipline.GRAPPLING && nextTitle) 15 else disc.roundMinutes
                        b.copy(isTitleFight = nextTitle, rounds = rounds, roundMinutes = mins)
                    } else b
                }
                val modified = ev.copy(bouts = updatedBouts)
                modified.copy(hype = EventProjectionEngine.projectEvent(state, modified).projectedHype)
            } else ev
        }
        return state.copy(events = updatedEvents, savedAtMillis = System.currentTimeMillis()) to "Updated championship bout status."
    }

    fun reorderBoutSlotStep(state: GameState, eventId: String, boutId: String, moveUp: Boolean): Pair<GameState, String> {
        val ev = state.events.firstOrNull { it.id == eventId && !it.completed } ?: return state to "Event unavailable."
        val bout = ev.bouts.firstOrNull { it.id == boutId } ?: return state to "Bout not found."
        val order = listOf(BoutSlot.MAIN_EVENT, BoutSlot.CO_MAIN, BoutSlot.MAIN_CARD, BoutSlot.PRELIM)
        val idx = order.indexOf(bout.slotEnum)
        val nextIdx = (idx + if (moveUp) -1 else 1).coerceIn(0, order.lastIndex)
        if (nextIdx == idx) return state to "Already at ${bout.slotEnum.label}."
        return moveBoutSlot(state, eventId, boutId, order[nextIdx])
    }
}
