package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.max
import kotlin.random.Random

internal object DynastyOperationsEngine {

    fun advanceWeek(state: GameState, seed: Long = System.currentTimeMillis()): Pair<GameState, String> {
        val rng = Random(seed)
        val newWeek = state.promotion.week + 1
        val newYear = state.promotion.year + if ((newWeek - 1) / 52 > (state.promotion.week - 1) / 52) 1 else 0

        // Heal injuries & tick suspensions
        val expiredSuspensions = mutableListOf<String>()
        val updatedSuspensions = state.commission.activeSuspensions.mapNotNull { susp ->
            if (susp.weeksRemaining <= 1) {
                expiredSuspensions += susp.fighterId
                null
            } else {
                susp.copy(weeksRemaining = susp.weeksRemaining - 1)
            }
        }
        val updatedRoster = state.roster.map { f ->
            when {
                f.id in expiredSuspensions -> f.copy(
                    status = FighterStatus.ACTIVE.name,
                    recoveryWeeks = 0,
                    medicalSuspensionDays = 0,
                    drugSuspensionMonths = 0,
                    statusNote = "Cleared by Commission"
                )
                f.medicalSuspensionDays > 0 || (f.statusEnum == FighterStatus.INJURED && f.recoveryWeeks > 0) -> {
                    val leftDays = (f.medicalSuspensionDays - 7).coerceAtLeast(0)
                    val leftWks = if (leftDays == 0) 0 else max(0, f.recoveryWeeks - 1)
                    if (leftDays == 0 && leftWks == 0 && f.drugSuspensionMonths == 0) {
                        f.copy(status = FighterStatus.ACTIVE.name, recoveryWeeks = 0, medicalSuspensionDays = 0, statusNote = "Medically cleared")
                    } else f.copy(recoveryWeeks = leftWks, medicalSuspensionDays = leftDays)
                }
                f.statusEnum == FighterStatus.SUSPENDED && f.recoveryWeeks > 0 -> {
                    val left = f.recoveryWeeks - 1
                    val leftMo = if (left % 4 == 0 && f.drugSuspensionMonths > 0) f.drugSuspensionMonths - 1 else f.drugSuspensionMonths
                    f.copy(recoveryWeeks = left, drugSuspensionMonths = leftMo)
                }
                else -> f.copy(morale = (f.morale + if (f.morale < 75) 1 else 0).coerceIn(20, 100))
            }
        }

        // Weekly sponsor cashflow
        val sponsorIncome = state.finances.weeklySponsorIncome + (state.promotion.reputation * 750L)
        val opsOverhead = 38_000L
        val netDelta = sponsorIncome - opsOverhead
        val newTx = listOf(
            FinancialTransaction(DynastyEngine.uid("tx"), newWeek, "Weekly Sponsorship Distribution", "Sponsor", sponsorIncome, TransactionType.REVENUE.name),
            FinancialTransaction(DynastyEngine.uid("tx"), newWeek, "Training Center & Broadcast Retainer", "Operations", opsOverhead, TransactionType.EXPENSE.name)
        )

        val newFinances = state.finances.copy(
            cashBalance = state.finances.cashBalance + netDelta,
            totalRevenue = state.finances.totalRevenue + sponsorIncome,
            totalExpenses = state.finances.totalExpenses + opsOverhead,
            sponsorRevenueTotal = state.finances.sponsorRevenueTotal + sponsorIncome,
            opsExpenseTotal = state.finances.opsExpenseTotal + opsOverhead,
            mediaDealYearsLeft = if (newYear > state.promotion.year) max(0, state.finances.mediaDealYearsLeft - 1) else state.finances.mediaDealYearsLeft,
            transactions = (newTx + state.finances.transactions).take(60)
        )

        // Generate a random crisis occasionally if unresolved < 3
        val unresolvedCount = state.crises.count { !it.resolved }
        val activeFighter = updatedRoster.filter { it.statusEnum == FighterStatus.ACTIVE }.randomOrNull(rng)
        val newCrises = state.crises.toMutableList()
        var toastMsg = "Week $newWeek begins • Net cashflow +$${DynastyEngine.formatMoneyShort(netDelta)}"

        if (unresolvedCount < 3 && rng.nextDouble() < 0.62) {
            val crisis = CrisisEventEngine.pickNextPart1Crisis(state, newWeek, rng)
            if (crisis != null) {
                val uniqueCrisis = crisis.copy(id = DynastyEngine.uid("cr"))
                newCrises.add(0, uniqueCrisis)
                toastMsg = "Week $newWeek • Crisis: ${uniqueCrisis.title}"
            }
        }

        // Ensure there's always at least 2 upcoming events
        val updatedEvents = state.events.toMutableList()
        val upcoming = updatedEvents.filter { !it.completed }
        if (upcoming.size < 2) {
            val nextDisc = Discipline.entries[(state.promotion.totalEventsHeld + upcoming.size) % Discipline.entries.size]
            updatedEvents += DynastyEventEngine.buildGeneratedEvent(newWeek + 2, nextDisc, state.promotion.broadcastTier, state.promotion.totalEventsHeld + upcoming.size + 14)
        }

        val updatedHeadlines = if (expiredSuspensions.isNotEmpty()) {
            val reinstatedNames = updatedRoster.filter { it.id in expiredSuspensions }.joinToString { it.name }
            listOf(
                Headline(
                    DynastyEngine.uid("hd"), newWeek, "COMMISSION",
                    "$reinstatedNames Cleared for Active Competition",
                    "The athletic commission lifted the suspension following clean follow-up lab results."
                )
            ) + state.media.headlines
        } else {
            state.media.headlines
        }

        val baseState = state.copy(
            promotion = state.promotion.copy(week = newWeek, year = newYear),
            roster = updatedRoster,
            events = updatedEvents,
            commission = state.commission.copy(activeSuspensions = updatedSuspensions),
            finances = newFinances,
            crises = newCrises.take(20),
            media = state.media.copy(headlines = updatedHeadlines.take(30)),
            savedAtMillis = System.currentTimeMillis()
        )
        val feederState = if (newWeek % 4 == 0) {
            val (fedState, fedMsg) = FeederLeagueEngine.simulateFeederMonth(baseState, seed + 41L)
            toastMsg = "$toastMsg • $fedMsg"
            fedState
        } else {
            FeederLeagueEngine.ensureInitialized(baseState)
        }
        val isDecember = ((newWeek - 1) % 52) >= 48
        val awardsState = if (isDecember && feederState.history.annualAwards.none { it.year == state.promotion.year }) {
            val (awdState, ceremony) = AwardsAndHofEngine.triggerDecemberAwards(feederState, state.promotion.year)
            toastMsg = "DECEMBER GALA! ${state.promotion.year} Grade ${ceremony.reportCard.grade} • Perk: ${ceremony.reportCard.perkTitle}"
            awdState
        } else {
            feederState
        }
        val updatedState = if (newYear > state.promotion.year) {
            val (agedState, report) = UniverseLifecycleEngine.processYearEnd(awardsState, newYear, seed + 99L)
            val retText = if (report.retirements.isNotEmpty()) " • ${report.retirements.size} retired" else ""
            toastMsg = "JANUARY YR $newYear! +${report.prospectsGrown} grew, ${report.veteransDeclined} declined$retText • ${report.newgens.size} Newgens!"
            agedState
        } else {
            awardsState
        }
        val (monthlyState, monthlyNote) = if ((newWeek - 1) % 4 == 0) {
            SponsorshipAndBroadcastEngine.processMonthlyRecurringIfDue(updatedState)
        } else updatedState to null
        if (monthlyNote != null) toastMsg = "$toastMsg • $monthlyNote"
        return AutomatedRankingEngine.applyInactivityDecay(monthlyState) to toastMsg
    }

    fun signFreeAgent(state: GameState, fighterId: String, showPurse: Long, winBonus: Long, fights: Int): Pair<GameState, String> {
        val fighter = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Fighter not found."
        val signingBonus = showPurse / 2
        if (state.finances.cashBalance < signingBonus) return state to "Insufficient funds for signing bonus."
        val updatedRoster = state.roster.map {
            if (it.id == fighterId) it.copy(status = FighterStatus.ACTIVE.name, statusNote = "Newly Signed", morale = 90)
            else it
        }
        val newContract = Contract(
            id = DynastyEngine.uid("ct"),
            fighterId = fighterId,
            discipline = fighter.primaryDiscipline,
            fightsRemaining = fights,
            totalFights = fights,
            showPurse = showPurse,
            winBonus = winBonus,
            ppvPointsPct = 0.0,
            exclusive = true,
            signedWeek = state.promotion.week,
            signingBonus = signingBonus,
            buyoutClause = showPurse * 3,
            sponsorSplitPct = 65
        )
        return state.copy(
            roster = updatedRoster,
            contracts = state.contracts + newContract,
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - signingBonus,
                totalExpenses = state.finances.totalExpenses + signingBonus,
                opsExpenseTotal = state.finances.opsExpenseTotal + signingBonus,
                transactions = (listOf(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "Signing Bonus: ${fighter.name}", "Contracts", signingBonus, TransactionType.EXPENSE.name)) + state.finances.transactions).take(60)
            ),
            media = state.media.copy(
                headlines = (listOf(Headline(DynastyEngine.uid("hd"), state.promotion.week, "BUSINESS", "${state.promotion.name} Signs ${fighter.name}", "Free agent joins the ${fighter.disciplineEnum.shortCode} division on a $fights-fight deal.", fighter.primaryDiscipline)) + state.media.headlines).take(30)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "Signed ${fighter.name} ($fights fights)"
    }

    fun renewContract(state: GameState, fighterId: String, showPurse: Long, winBonus: Long, fights: Int, ppvPoints: Double): Pair<GameState, String> {
        val fighter = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Fighter not found."
        val updatedContracts = state.contracts.map {
            if (it.fighterId == fighterId) it.copy(
                showPurse = showPurse, winBonus = winBonus, fightsRemaining = fights, totalFights = fights,
                ppvPointsPct = ppvPoints, signedWeek = state.promotion.week
            ) else it
        }
        val updatedRoster = state.roster.map {
            if (it.id == fighterId) it.copy(morale = (it.morale + 14).coerceIn(0, 100)) else it
        }
        return state.copy(roster = updatedRoster, contracts = updatedContracts, savedAtMillis = System.currentTimeMillis()) to
            "Extended ${fighter.name} for $fights fights"
    }

    fun releaseFighter(state: GameState, fighterId: String): GameState {
        val target = state.roster.firstOrNull { it.id == fighterId }
        val updatedRoster = state.roster.map {
            if (it.id == fighterId) it.copy(status = FighterStatus.FREE_AGENT.name, isChampion = false, statusNote = "Released to free agency")
            else it
        }
        val updatedDivs = state.divisions.map {
            if (it.championId == fighterId) it.copy(championId = null) else it.copy(contenderIds = it.contenderIds.filterNot { id -> id == fighterId })
        }
        val next = state.copy(
            roster = updatedRoster,
            divisions = updatedDivs,
            contracts = state.contracts.filterNot { it.fighterId == fighterId },
            savedAtMillis = System.currentTimeMillis()
        )
        return if (target != null) GymPoliticsEngine.onFighterReleased(next, target) else next
    }

    fun resolveCrisis(state: GameState, crisisId: String, optionId: String): Pair<GameState, String> {
        val (updated, _, msg) = CrisisEventEngine.resolveCrisisWithOutcome(state, crisisId, optionId)
        return updated to msg
    }

    fun updateTestingPolicy(state: GameState, policy: TestingPolicy): GameState =
        state.copy(
            commission = state.commission.copy(
                testingPolicy = policy.name,
                transparencyScore = (state.commission.transparencyScore + policy.commissionBonus).coerceIn(20, 100),
                auditLogs = (listOf(CommissionPolicyLog(DynastyEngine.uid("log"), state.promotion.week, "Drug Testing Updated", "Switched to ${policy.label}.", policy.commissionBonus >= 0)) + state.commission.auditLogs).take(30)
            ),
            promotion = state.promotion.copy(
                commissionStanding = (state.promotion.commissionStanding + policy.commissionBonus).coerceIn(10, 100)
            ),
            savedAtMillis = System.currentTimeMillis()
        )

    fun updateRefStrictness(state: GameState, level: Int): GameState =
        state.copy(
            commission = state.commission.copy(
                refStrictness = level.coerceIn(1, 3),
                auditLogs = (listOf(CommissionPolicyLog(DynastyEngine.uid("log"), state.promotion.week, "Referee Standard Changed", "Stoppage strictness set to level $level/3.", true)) + state.commission.auditLogs).take(30)
            ),
            savedAtMillis = System.currentTimeMillis()
        )

    fun submitSuspensionAppeal(state: GameState, fighterId: String): Pair<GameState, String> {
        val susp = state.commission.activeSuspensions.firstOrNull { it.fighterId == fighterId }
            ?: return state to "Suspension not found."
        val fee = 15_000L
        if (state.finances.cashBalance < fee) return state to "Need $15K for appeal filing fee."
        val reduced = max(1, susp.weeksRemaining - 2)
        val updatedSusp = state.commission.activeSuspensions.map {
            if (it.fighterId == fighterId) it.copy(weeksRemaining = reduced, appealSubmitted = true) else it
        }
        return state.copy(
            commission = state.commission.copy(
                activeSuspensions = updatedSusp,
                auditLogs = (listOf(CommissionPolicyLog(DynastyEngine.uid("log"), state.promotion.week, "Appeal Granted", "${susp.fighterName}'s suspension reduced to $reduced weeks.", true)) + state.commission.auditLogs).take(30)
            ),
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - fee,
                totalExpenses = state.finances.totalExpenses + fee
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "${susp.fighterName}'s suspension reduced to $reduced weeks."
    }

    fun orderRandomDrugTest(state: GameState, fighterId: String): Pair<GameState, String> {
        val fighter = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Fighter missing."
        val cost = 18_000L
        if (state.finances.cashBalance < cost) return state to "Insufficient cash ($18K needed)."
        val caught = Random.nextDouble() < state.commission.testingEnum.catchChance
        return if (caught) {
            val updatedRoster = state.roster.map {
                if (it.id == fighterId) it.copy(status = FighterStatus.SUSPENDED.name, recoveryWeeks = 6, drugFlags = it.drugFlags + 1, statusNote = "Flagged in random test") else it
            }
            val newSusp = SuspensionEntry(fighter.id, fighter.name, "Random Lab Panel Violation", 6, 35_000L, false)
            state.copy(
                roster = updatedRoster,
                commission = state.commission.copy(
                    activeSuspensions = state.commission.activeSuspensions + newSusp,
                    auditLogs = (listOf(CommissionPolicyLog(DynastyEngine.uid("log"), state.promotion.week, "Random Test Positive", "${fighter.name} flagged and suspended 6 weeks.", false)) + state.commission.auditLogs).take(30)
                ),
                finances = state.finances.copy(cashBalance = state.finances.cashBalance - cost, totalExpenses = state.finances.totalExpenses + cost),
                savedAtMillis = System.currentTimeMillis()
            ) to "FLAGGED: ${fighter.name} failed test & suspended 6 weeks."
        } else {
            state.copy(
                promotion = state.promotion.copy(commissionStanding = (state.promotion.commissionStanding + 3).coerceIn(0, 100)),
                commission = state.commission.copy(
                    auditLogs = (listOf(CommissionPolicyLog(DynastyEngine.uid("log"), state.promotion.week, "Clean Random Test", "${fighter.name} passed all panels (+3 Standing).", true)) + state.commission.auditLogs).take(30)
                ),
                finances = state.finances.copy(cashBalance = state.finances.cashBalance - cost, totalExpenses = state.finances.totalExpenses + cost),
                savedAtMillis = System.currentTimeMillis()
            ) to "CLEAN: ${fighter.name} passed (+3 Commission Standing)."
        }
    }

    fun launchPressTour(state: GameState, eventId: String): Pair<GameState, String> {
        val cost = 55_000L
        if (state.finances.cashBalance < cost) return state to "Need $55K for global media tour."
        val ev = state.events.firstOrNull { it.id == eventId && !it.completed } ?: return state to "Event unavailable."
        val updatedEvents = state.events.map {
            if (it.id == eventId) it.copy(hype = (it.hype + 11).coerceIn(0, 100), marketingSpend = it.marketingSpend + cost) else it
        }
        return state.copy(
            events = updatedEvents,
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - cost,
                totalExpenses = state.finances.totalExpenses + cost,
                opsExpenseTotal = state.finances.opsExpenseTotal + cost,
                transactions = (listOf(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "Media Tour: ${ev.title}", "Marketing", cost, TransactionType.EXPENSE.name)) + state.finances.transactions).take(60)
            ),
            media = state.media.copy(
                socialSentiment = (state.media.socialSentiment + 4).coerceIn(0, 100),
                hypeMultiplier = (state.media.hypeMultiplier + 0.04).coerceIn(0.8, 1.75),
                headlines = (listOf(Headline(DynastyEngine.uid("hd"), state.promotion.week, "RUMOR", "Viral Face-Off Boosts ${ev.title} Buzz", "Press tour clips topped combat sports feeds with a massive PPV uptick.", ev.discipline)) + state.media.headlines).take(30)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "${ev.title} hype surged +11!"
    }

    fun boostRivalry(state: GameState, rivalryId: String): Pair<GameState, String> {
        val cost = 25_000L
        if (state.finances.cashBalance < cost) return state to "Need $25K for rivalry promo."
        val updatedRivs = state.media.rivalries.map {
            if (it.id == rivalryId) it.copy(heat = (it.heat + 12).coerceIn(0, 100)) else it
        }
        return state.copy(
            finances = state.finances.copy(cashBalance = state.finances.cashBalance - cost, totalExpenses = state.finances.totalExpenses + cost),
            media = state.media.copy(rivalries = updatedRivs, hypeMultiplier = (state.media.hypeMultiplier + 0.03).coerceIn(0.8, 1.75)),
            savedAtMillis = System.currentTimeMillis()
        ) to "Rivalry promo aired (+12 Heat)."
    }

    fun upgradeBroadcastTier(state: GameState): Pair<GameState, String> {
        val current = BroadcastTier.entries.firstOrNull { it.name == state.promotion.broadcastTier } ?: BroadcastTier.REGIONAL
        val nextIdx = current.ordinal + 1
        if (nextIdx >= BroadcastTier.entries.size) return state to "Already at flagship Global PPV tier."
        val next = BroadcastTier.entries[nextIdx]
        if (state.promotion.reputation < next.minReputation) return state to "Requires ${next.minReputation} Reputation."
        if (state.finances.cashBalance < next.upgradeCost) return state to "Requires ${DynastyEngine.formatMoneyShort(next.upgradeCost)} cash."
        return state.copy(
            promotion = state.promotion.copy(broadcastTier = next.name),
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - next.upgradeCost,
                totalExpenses = state.finances.totalExpenses + next.upgradeCost,
                transactions = (listOf(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "Broadcast Upgrade: ${next.label}", "Broadcast", next.upgradeCost, TransactionType.EXPENSE.name)) + state.finances.transactions).take(60)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "Upgraded to ${next.label}!"
    }

}
