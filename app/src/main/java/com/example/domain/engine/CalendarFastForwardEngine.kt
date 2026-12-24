package com.example.domain.engine

import com.example.domain.model.FighterStatus
import com.example.domain.model.GameState

enum class FastForwardPauseType(val label: String) {
    CRISIS("CRISIS EVENT"),
    CONTRACT("CONTRACT EXPIRING"),
    INJURY("INJURY ALERT"),
    WEIGH_IN("FIGHT-WEEK WEIGH-IN"),
    YEAR_ROLLOVER("NEW YEAR REPORT"),
    EVENT_ARRIVED("NEXT EVENT READY")
}

data class FastForwardPauseSummary(
    val type: FastForwardPauseType,
    val title: String,
    val detail: String,
    val daysAdvanced: Int,
    val weeksAdvanced: Int,
    val eventId: String? = null,
    val crisisId: String? = null,
    val actionLabel: String
)

object CalendarFastForwardEngine {

    private val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val monthLengths = listOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    fun formatGameDate(year: Int, week: Int, dayOfWeek: Int): String {
        val dayOfYear = (((week - 1) % 52) * 7 + (dayOfWeek.coerceIn(1, 7) - 1)).coerceIn(0, 364)
        var rem = dayOfYear
        var mIdx = 0
        while (mIdx < 11 && rem >= monthLengths[mIdx]) {
            rem -= monthLengths[mIdx]
            mIdx++
        }
        return "${monthNames[mIdx]} ${rem + 1}, $year"
    }

    fun formatShortDate(week: Int, dayOfWeek: Int): String = "W$week • D${dayOfWeek.coerceIn(1, 7)}"

    fun advanceOneDay(state: GameState): Pair<GameState, FastForwardPauseSummary?> {
        val curDay = state.promotion.dayOfWeek.coerceIn(1, 7)
        if (curDay < 7) {
            val nextDay = curDay + 1
            val updated = state.copy(
                promotion = state.promotion.copy(dayOfWeek = nextDay),
                savedAtMillis = System.currentTimeMillis()
            )
            // Check mid-week weigh-in alert if an event is live this week on Day 5 (Friday)
            val weighInEvent = if (nextDay == 5) {
                updated.events.firstOrNull { !it.completed && it.week == updated.promotion.week && it.bouts.isNotEmpty() }
            } else null
            val alert = weighInEvent?.let { ev ->
                FastForwardPauseSummary(
                    type = FastForwardPauseType.WEIGH_IN,
                    title = "Fight-Week Weigh-In: ${ev.title}",
                    detail = "Friday scale check is ready for ${ev.bouts.size} scheduled bout(s) at ${ev.venue}.",
                    daysAdvanced = 1,
                    weeksAdvanced = 0,
                    eventId = ev.id,
                    actionLabel = "OPEN FIGHT WEEK"
                )
            }
            return updated to alert
        }
        val (nextState, summary) = advanceOneWeek(state, daysAdvanced = 1)
        return nextState to summary
    }

    fun advanceOneWeek(state: GameState, daysAdvanced: Int = 7): Pair<GameState, FastForwardPauseSummary?> {
        val (rawNext, _) = DynastyEngine.advanceWeek(state)
        val updated = rawNext.copy(promotion = rawNext.promotion.copy(dayOfWeek = 1))
        val alert = detectPauseTrigger(before = state, after = updated, daysAdvanced = daysAdvanced, weeksAdvanced = 1)
        return updated to alert
    }

    fun simToNextEvent(state: GameState, maxWeeks: Int = 16): Pair<GameState, FastForwardPauseSummary> {
        var cur = state
        var totalDays = 0
        var totalWeeks = 0
        val targetEvent = cur.events.filter { !it.completed }.minByOrNull { it.week }

        // If already on fight week with booked bouts, prompt immediately
        if (targetEvent != null && targetEvent.week <= cur.promotion.week && targetEvent.bouts.isNotEmpty()) {
            return cur to FastForwardPauseSummary(
                type = FastForwardPauseType.WEIGH_IN,
                title = "Event Week Active: ${targetEvent.title}",
                detail = "Fight week has arrived at ${targetEvent.venue} (${targetEvent.bouts.size} bout(s)).",
                daysAdvanced = 0,
                weeksAdvanced = 0,
                eventId = targetEvent.id,
                actionLabel = "OPEN FIGHT WEEK"
            )
        }

        val weeksToRun = if (targetEvent != null) {
            (targetEvent.week - cur.promotion.week).coerceIn(1, maxWeeks)
        } else {
            1
        }

        repeat(weeksToRun) {
            val daysLeftThisWeek = (8 - cur.promotion.dayOfWeek.coerceIn(1, 7)).coerceIn(1, 7)
            val (rawNext, _) = DynastyEngine.advanceWeek(cur, System.currentTimeMillis() + totalWeeks * 97L)
            val next = rawNext.copy(promotion = rawNext.promotion.copy(dayOfWeek = 1))
            totalDays += daysLeftThisWeek
            totalWeeks += 1

            val trigger = detectPauseTrigger(before = cur, after = next, daysAdvanced = totalDays, weeksAdvanced = totalWeeks)
            cur = next
            if (trigger != null) return cur to trigger
        }

        val arrivedEv = cur.events.firstOrNull { !it.completed && it.week <= cur.promotion.week }
            ?: cur.events.filter { !it.completed }.minByOrNull { it.week }
        return cur to FastForwardPauseSummary(
            type = if (arrivedEv != null && arrivedEv.bouts.isNotEmpty()) FastForwardPauseType.WEIGH_IN else FastForwardPauseType.EVENT_ARRIVED,
            title = arrivedEv?.let { "Arrived at ${it.title}" } ?: "Fast-Forward Complete",
            detail = "Advanced $totalDays day(s) ($totalWeeks week(s)) to ${formatGameDate(cur.promotion.year, cur.promotion.week, cur.promotion.dayOfWeek)}." +
                (arrivedEv?.let { " ${it.bouts.size} bout(s) scheduled." } ?: ""),
            daysAdvanced = totalDays,
            weeksAdvanced = totalWeeks,
            eventId = arrivedEv?.id,
            actionLabel = if (arrivedEv != null && arrivedEv.bouts.isNotEmpty()) "OPEN FIGHT WEEK" else "CONTINUE"
        )
    }

    private fun detectPauseTrigger(
        before: GameState,
        after: GameState,
        daysAdvanced: Int,
        weeksAdvanced: Int
    ): FastForwardPauseSummary? {
        // 1. New Calendar Year Rollover
        if (after.promotion.year > before.promotion.year) {
            val report = after.history.annualLifecycleReports.firstOrNull { it.year == after.promotion.year }
            return FastForwardPauseSummary(
                type = FastForwardPauseType.YEAR_ROLLOVER,
                title = "Happy New Year ${after.promotion.year}!",
                detail = report?.headlineSummary ?: "Fighters aged 1 year and a new class of prospects arrived.",
                daysAdvanced = daysAdvanced,
                weeksAdvanced = weeksAdvanced,
                actionLabel = "VIEW REPORT"
            )
        }

        // 2. Unresolved Crisis Event Triggered
        val newCrisis = after.crises.firstOrNull { c -> !c.resolved && before.crises.none { it.id == c.id } }
        if (newCrisis != null) {
            return FastForwardPauseSummary(
                type = FastForwardPauseType.CRISIS,
                title = "Paused: ${newCrisis.title}",
                detail = newCrisis.description.take(140),
                daysAdvanced = daysAdvanced,
                weeksAdvanced = weeksAdvanced,
                crisisId = newCrisis.id,
                actionLabel = "RESOLVE CRISIS"
            )
        }

        // 3. New Injury Affecting Booked Upcoming Fighter
        val bookedIds = after.events.filter { !it.completed }.flatMap { ev ->
            ev.bouts.flatMap { listOf(it.redFighterId, it.blueFighterId) }
        }.toSet()
        val newlyInjured = after.roster.firstOrNull { f ->
            f.id in bookedIds && f.statusEnum == FighterStatus.INJURED &&
                before.roster.any { old -> old.id == f.id && old.statusEnum != FighterStatus.INJURED }
        }
        if (newlyInjured != null) {
            return FastForwardPauseSummary(
                type = FastForwardPauseType.INJURY,
                title = "Injury Withdrawal: ${newlyInjured.name}",
                detail = "${newlyInjured.name} suffered an injury (${newlyInjured.recoveryWeeks}w out) while booked on an upcoming card.",
                daysAdvanced = daysAdvanced,
                weeksAdvanced = weeksAdvanced,
                actionLabel = "VIEW ROSTER"
            )
        }

        // 4. Contract Expiration Warning (final fight remaining on a newly expiring deal)
        val expiring = after.contracts.firstOrNull { c ->
            c.fightsRemaining <= 1 && before.contracts.any { old -> old.id == c.id && old.fightsRemaining > 1 }
        }
        if (expiring != null) {
            val fName = after.roster.firstOrNull { it.id == expiring.fighterId }?.name ?: "Signed Athlete"
            return FastForwardPauseSummary(
                type = FastForwardPauseType.CONTRACT,
                title = "Contract Expiring: $fName",
                detail = "$fName has ${expiring.fightsRemaining} fight remaining. Re-sign soon to avoid rival poaching bids.",
                daysAdvanced = daysAdvanced,
                weeksAdvanced = weeksAdvanced,
                actionLabel = "VIEW ROSTER"
            )
        }

        // 5. Fight-Week Weigh-In Arrival
        val fightWeekEv = after.events.firstOrNull { !it.completed && it.week == after.promotion.week && it.bouts.isNotEmpty() }
        if (fightWeekEv != null) {
            return FastForwardPauseSummary(
                type = FastForwardPauseType.WEIGH_IN,
                title = "Fight Week Ready: ${fightWeekEv.title}",
                detail = "Weigh-ins & broadcast prep are unlocked at ${fightWeekEv.venue} (${fightWeekEv.bouts.size} bout(s)).",
                daysAdvanced = daysAdvanced,
                weeksAdvanced = weeksAdvanced,
                eventId = fightWeekEv.id,
                actionLabel = "OPEN FIGHT WEEK"
            )
        }
        return null
    }
}
