package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt

enum class ArenaTier(val label: String, val shortLabel: String) {
    CLUB("Club / Theater", "CLUB"),
    REGIONAL("Regional Arena", "REGIONAL"),
    MAJOR_PPV("Major PPV Arena", "MAJOR PPV"),
    STADIUM("International Stadium", "STADIUM")
}

data class GlobalArena(
    val id: String,
    val name: String,
    val city: String,
    val country: String,
    val tier: ArenaTier,
    val capacity: Int,
    val rentalCost: Long,          // Expense paid to rent club/regional/major
    val hostCitySiteFee: Long,     // Lucrative $2M-$5M site fee paid TO promotion for stadiums
    val marketDemand: Double,      // 0.85 .. 1.35 local fight-market demand multiplier
    val minMainEventStarPower: Int // Strict minimum for stadiums
)

data class CalendarWeekSlot(
    val weekNumber: Int,
    val weeksAhead: Int,
    val monthIndex: Int, // 1..4
    val bookedEvents: List<FightEvent>,
    val rivalPpvTitle: String?,
    val broadcastDeadlineLabel: String?
)

data class GateSimulationResult(
    val sellThroughPct: Int,
    val projectedAttendance: Int,
    val vipSeats: Int,
    val generalGateRevenue: Long,
    val vipGateRevenue: Long,
    val totalGateRevenue: Long,
    val isOverpricedWarning: Boolean,
    val rivalClashPenaltyApplied: Boolean,
    val netVenueCashImpact: Long // hostCitySiteFee - rentalCost
)

object VenueBookingEngine {

    /**
     * 12 distinct global arenas across 4 tiers:
     * Club/Theater (2,500), Regional (10,000), Major PPV (20,000), International Stadium (65,000+).
     */
    val arenas12: List<GlobalArena> = listOf(
        // Club / Theater (3)
        GlobalArena("club_vegas", "Apex Fight Lab", "Las Vegas, NV", "USA", ArenaTier.CLUB, 2_500, 35_000L, 0L, 1.05, 0),
        GlobalArena("club_miami", "Wynwood Boxing Hall", "Miami, FL", "USA", ArenaTier.CLUB, 2_400, 28_000L, 0L, 0.96, 0),
        GlobalArena("club_dublin", "Emerald Ballroom", "Dublin, IE", "Ireland", ArenaTier.CLUB, 2_600, 32_000L, 0L, 1.08, 0),

        // Regional Arena (3)
        GlobalArena("reg_austin", "Moody Combat Center", "Austin, TX", "USA", ArenaTier.REGIONAL, 10_000, 140_000L, 0L, 1.04, 45),
        GlobalArena("reg_toronto", "Scotiabank Annex", "Toronto, ON", "Canada", ArenaTier.REGIONAL, 10_500, 165_000L, 0L, 1.10, 50),
        GlobalArena("reg_bangkok", "Lumpinee Arena", "Bangkok, TH", "Thailand", ArenaTier.REGIONAL, 9_500, 95_000L, 0L, 1.02, 45),

        // Major PPV Arena (3)
        GlobalArena("maj_vegas", "T-Mobile Arena", "Las Vegas, NV", "USA", ArenaTier.MAJOR_PPV, 20_000, 380_000L, 0L, 1.32, 72),
        GlobalArena("maj_london", "The O2 Arena", "London, UK", "UK", ArenaTier.MAJOR_PPV, 20_000, 410_000L, 0L, 1.28, 72),
        GlobalArena("maj_tokyo", "Saitama Super Arena", "Tokyo, JP", "Japan", ArenaTier.MAJOR_PPV, 22_000, 440_000L, 0L, 1.22, 70),

        // International Stadium (3) — $2M to $5M host-city site fees + strict star minimums
        GlobalArena("std_london", "Wembley Stadium", "London, UK", "UK", ArenaTier.STADIUM, 72_000, 0L, 2_400_000L, 1.30, 86),
        GlobalArena("std_riyadh", "Kingdom Mega-Stadium", "Riyadh, SA", "Saudi Arabia", ArenaTier.STADIUM, 65_000, 0L, 4_800_000L, 1.35, 88),
        GlobalArena("std_mexico", "Estadio Azteca Annex", "Mexico City, MX", "Mexico", ArenaTier.STADIUM, 68_000, 0L, 2_900_000L, 1.26, 84)
    )

    private val rivalShows = listOf(
        "Apex Rival PPV: Titans IV",
        "Crown Global Boxing Night",
        "Iron Ring Mega-Card",
        "Valor MMA World Final"
    )

    fun rivalPpvTitleForWeek(week: Int): String? {
        // Deterministic rival PPV mega-cards every ~5 weeks (offset by 3)
        if (week > 0 && week % 5 == 3) {
            return rivalShows[(week / 5) % rivalShows.size]
        }
        return null
    }

    fun hasRivalPpvConflict(currentWeek: Int, eventWeek: Int): Boolean =
        eventWeek >= currentWeek && rivalPpvTitleForWeek(eventWeek) != null

    fun broadcastDeadlineForWeek(week: Int): String? =
        if (week > 0 && week % 4 == 0) "Broadcast Quota Review" else null

    /**
     * Builds the rolling 16-week (4-month) interactive promotion calendar.
     */
    fun buildCalendar16Weeks(state: GameState): List<CalendarWeekSlot> {
        val base = state.promotion.week
        return (1..16).map { offset ->
            val wk = base + offset
            CalendarWeekSlot(
                weekNumber = wk,
                weeksAhead = offset,
                monthIndex = ((offset - 1) / 4) + 1,
                bookedEvents = state.events.filter { !it.completed && it.week == wk },
                rivalPpvTitle = rivalPpvTitleForWeek(wk),
                broadcastDeadlineLabel = broadcastDeadlineForWeek(wk)
            )
        }
    }

    fun estimateCardStarPower(state: GameState, event: FightEvent?): Int {
        if (event == null || event.bouts.isEmpty()) return 62
        val stars = event.bouts.flatMap { b ->
            listOfNotNull(
                state.roster.firstOrNull { it.id == b.redFighterId }?.starPower,
                state.roster.firstOrNull { it.id == b.blueFighterId }?.starPower
            )
        }
        return stars.average().takeIf { !it.isNaN() }?.roundToInt() ?: 62
    }

    fun estimateMainEventStarPower(state: GameState, event: FightEvent?): Int {
        val main = event?.bouts?.firstOrNull { it.slotEnum == BoutSlot.MAIN_EVENT } ?: event?.bouts?.firstOrNull()
        if (main == null) return 0
        val r = state.roster.firstOrNull { it.id == main.redFighterId }?.starPower ?: 0
        val b = state.roster.firstOrNull { it.id == main.blueFighterId }?.starPower ?: 0
        return maxOf(r, b)
    }

    /**
     * Real-time Ticket Pricing & Live Gate Simulator.
     */
    fun simulateGate(
        state: GameState,
        arena: GlobalArena,
        event: FightEvent?,
        targetWeek: Int,
        avgTicketPrice: Int,
        vipPackagePrice: Int
    ): GateSimulationResult {
        val cardStar = estimateCardStarPower(state, event)
        val titleCount = event?.bouts?.count { it.isTitleFight } ?: 0
        val demandIndex = ((cardStar * 0.55) + (titleCount * 9.0) + (state.promotion.reputation * 0.35)) * arena.marketDemand

        // Fair expected ticket price scales with demand & arena tier
        val fairPrice = when (arena.tier) {
            ArenaTier.CLUB -> 95.0
            ArenaTier.REGIONAL -> 145.0
            ArenaTier.MAJOR_PPV -> 290.0
            ArenaTier.STADIUM -> 240.0
        } * (demandIndex / 72.0).coerceIn(0.65, 1.85)

        val priceRatio = avgTicketPrice.coerceIn(50, 1500) / fairPrice.coerceAtLeast(60.0)
        val rawFill = when {
            priceRatio <= 0.85 -> 0.98
            priceRatio <= 1.0 -> 0.92 - (priceRatio - 0.85) * 0.45
            else -> (0.85 - (priceRatio - 1.0) * 0.58)
        }
        val tierPenalty = if (arena.tier == ArenaTier.STADIUM && estimateMainEventStarPower(state, event) < arena.minMainEventStarPower) -0.18 else 0.0
        val fillPct = ((rawFill + tierPenalty) * 100.0).roundToInt().coerceIn(18, 100)
        val attendance = (arena.capacity * (fillPct / 100.0)).roundToInt()

        val vipSeats = (attendance * 0.04).roundToInt().coerceAtLeast(if (attendance > 0) 20 else 0)
        val generalSeats = (attendance - vipSeats).coerceAtLeast(0)
        val generalGate = generalSeats.toLong() * avgTicketPrice.toLong()
        val vipGate = vipSeats.toLong() * vipPackagePrice.toLong()
        val totalGate = generalGate + vipGate

        return GateSimulationResult(
            sellThroughPct = fillPct,
            projectedAttendance = attendance,
            vipSeats = vipSeats,
            generalGateRevenue = generalGate,
            vipGateRevenue = vipGate,
            totalGateRevenue = totalGate,
            isOverpricedWarning = fillPct < 55,
            rivalClashPenaltyApplied = hasRivalPpvConflict(state.promotion.week, targetWeek),
            netVenueCashImpact = arena.hostCitySiteFee - arena.rentalCost
        )
    }

    /**
     * Applies arena, week (4..16 ahead), and dynamic ticket pricing to the selected event
     * or schedules a brand-new card.
     */
    fun applyBookingToEvent(
        state: GameState,
        eventId: String?,
        arena: GlobalArena,
        targetWeek: Int,
        avgTicketPrice: Int,
        vipPackagePrice: Int
    ): Pair<GameState, String> {
        val clampedWeek = targetWeek.coerceIn(state.promotion.week + 4, state.promotion.week + 16)
        val existing = eventId?.let { id -> state.events.firstOrNull { it.id == id && !it.completed } }
        val mainStar = estimateMainEventStarPower(state, existing)
        if (arena.tier == ArenaTier.STADIUM && existing != null && existing.bouts.isNotEmpty() && mainStar < arena.minMainEventStarPower) {
            return state to "${arena.name} requires main-event StarPower ≥ ${arena.minMainEventStarPower} (current: $mainStar)."
        }

        val siteFeeExpense = if (arena.hostCitySiteFee > 0L) 0L else arena.rentalCost
        val netCityBonus = arena.hostCitySiteFee
        val clash = hasRivalPpvConflict(state.promotion.week, clampedWeek)
        val optWarning = if (clash) " • WARNING: Rival PPV clash (-25% PPV buyrate)" else ""

        if (existing != null) {
            val updatedEvents = state.events.map { ev ->
                if (ev.id == existing.id) {
                    ev.copy(
                        week = clampedWeek,
                        venue = arena.name,
                        city = arena.city,
                        arenaCapacity = arena.capacity,
                        siteFee = siteFeeExpense
                    )
                } else ev
            }
            val nextCash = state.finances.cashBalance + netCityBonus
            val tx = if (netCityBonus > 0L) listOf(
                FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "Host-City Site Fee: ${arena.name}", "Site Fee", netCityBonus, TransactionType.REVENUE.name)
            ) else emptyList()
            val updated = state.copy(
                events = updatedEvents,
                finances = state.finances.copy(
                    cashBalance = nextCash,
                    totalRevenue = state.finances.totalRevenue + netCityBonus,
                    transactions = (tx + state.finances.transactions).take(60)
                ),
                savedAtMillis = System.currentTimeMillis()
            )
            return updated to "Booked ${existing.title} at ${arena.name} (WK $clampedWeek • Avg $$avgTicketPrice / VIP $$vipPackagePrice)$optWarning"
        }

        val newEvent = FightEvent(
            id = DynastyEngine.uid("ev"),
            title = "${arena.city.substringBefore(",")} Fight Night",
            subtitle = "${arena.tier.label} • ${arena.name}",
            discipline = Discipline.MMA.name,
            week = clampedWeek,
            venue = arena.name,
            city = arena.city,
            arenaCapacity = arena.capacity,
            broadcastTier = state.promotion.broadcastTier,
            hype = if (arena.tier == ArenaTier.STADIUM) 80 else 62,
            marketingSpend = 0L,
            completed = false,
            eventType = when (arena.tier) {
                ArenaTier.STADIUM -> EventType.INTERNATIONAL_STADIUM.name
                ArenaTier.MAJOR_PPV -> EventType.PPV_MEGA_CARD.name
                else -> EventType.BROADCAST_FIGHT_NIGHT.name
            },
            siteFee = siteFeeExpense,
            bouts = emptyList()
        )
        return state.copy(
            events = state.events + newEvent,
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance + netCityBonus,
                totalRevenue = state.finances.totalRevenue + netCityBonus
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "Scheduled ${newEvent.title} at ${arena.name} (WK $clampedWeek)$optWarning"
    }
}
