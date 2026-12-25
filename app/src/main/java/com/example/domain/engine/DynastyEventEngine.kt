package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.max
import kotlin.random.Random

internal object DynastyEventEngine {

    fun applyFightNightResults(state: GameState, session: LiveFightNightSession): Pair<GameState, FightNightSummary> {
        val event = session.event
        val discipline = event.disciplineEnum
        val broadcastTier = event.broadcastEnum
        val testingPolicy = state.commission.testingEnum

        val proj = EventProjectionEngine.projectEvent(state, event)
        val attendance = proj.attendance
        val gateRev = proj.ticketGate
        val ppvBuys = proj.ppvBuys
        val ppvRev = proj.ppvRevenue
        val broadcastRev = proj.broadcastRevenue

        var totalPurses = 0L
        val updatedContracts = state.contracts.toMutableList()
        val updatedRoster = state.roster.toMutableList()
        val updatedDivisions = state.divisions.toMutableList()
        val newResults = mutableListOf<BoutResultRecord>()
        val newHeadlines = mutableListOf<Headline>()
        val newLineage = state.history.titleLineage.toMutableList()
        val newMedSuspensions = mutableListOf<SuspensionEntry>()
        val newAuditLogs = mutableListOf<CommissionPolicyLog>()

        val fotnBout = session.simulatedBouts.maxByOrNull { it.excitementScore }
        val potnBout = session.simulatedBouts
            .filter { it.method in listOf(FinishMethod.KO, FinishMethod.TKO, FinishMethod.SUBMISSION, FinishMethod.DOCTOR_STOP, FinishMethod.TECH_FALL, FinishMethod.PINFALL, FinishMethod.RING_OUT, FinishMethod.TOUCH_DOWN, FinishMethod.TOTAL_VICTORY) }
            .maxByOrNull { it.excitementScore }
        val bonusTotal = (if (fotnBout != null) 100_000L else 0L) + (if (potnBout != null) 50_000L else 0L)

        session.simulatedBouts.forEach { sim ->
            val winnerId = sim.winnerId

            // Contract payout & fight count decrement
            totalPurses += applyContractPayout(updatedContracts, sim.redFighter.id, winnerId, ppvRev)
            totalPurses += applyContractPayout(updatedContracts, sim.blueFighter.id, winnerId, ppvRev)

            // Update fighter records, morale, wear, streaks & automatic 30-180 day medical suspensions
            applyFighterBoutResult(updatedRoster, sim.redFighter.id, winnerId, sim, true, state.promotion.week, newMedSuspensions, newAuditLogs, state.performanceInstitute)
            applyFighterBoutResult(updatedRoster, sim.blueFighter.id, winnerId, sim, false, state.promotion.week, newMedSuspensions, newAuditLogs, state.performanceInstitute)

            // Title fight logic
            if (sim.bout.isTitleFight && winnerId != null) {
                val divIdx = updatedDivisions.indexOfFirst { it.id == sim.bout.divisionId }
                if (divIdx >= 0) {
                    val div = updatedDivisions[divIdx]
                    val newChamp = updatedRoster.firstOrNull { it.id == winnerId }
                    val prevChampId = div.championId
                    if (prevChampId == winnerId) {
                        updatedDivisions[divIdx] = div.copy(
                            titleDefenses = div.titleDefenses + 1,
                            interimChampionId = if (div.interimChampionId == sim.redFighter.id || div.interimChampionId == sim.blueFighter.id) null else div.interimChampionId
                        )
                        val cIdx = updatedRoster.indexOfFirst { it.id == winnerId }
                        if (cIdx >= 0) updatedRoster[cIdx] = updatedRoster[cIdx].copy(careerTitleDefenses = updatedRoster[cIdx].careerTitleDefenses + 1)
                        newHeadlines += Headline(
                            DynastyEngine.uid("hd"), state.promotion.week, "FIGHT",
                            "${newChamp?.name ?: "Champion"} Retains ${div.shortName} Title",
                            "A statement ${sim.method.label} victory in Round ${sim.finishRound} at ${event.title}.",
                            discipline.name
                        )
                    } else {
                        updatedDivisions[divIdx] = div.copy(
                            championId = winnerId,
                            interimChampionId = if (div.interimChampionId == winnerId) null else div.interimChampionId,
                            titleDefenses = 0,
                            contenderIds = (listOfNotNull(prevChampId) + div.contenderIds.filter { it != winnerId && it != prevChampId })
                        )
                        updatedRoster.forEachIndexed { idx, f ->
                            if (f.id == prevChampId) updatedRoster[idx] = f.copy(isChampion = false, ranking = 1)
                            if (f.id == winnerId) updatedRoster[idx] = f.copy(isChampion = true, ranking = 0)
                        }
                        if (newChamp != null) {
                            newLineage.add(
                                0,
                                TitleLineageEntry(div.id, div.name, div.discipline, newChamp.name, state.promotion.week, 0)
                            )
                            newHeadlines += Headline(
                                DynastyEngine.uid("hd"), state.promotion.week, "FIGHT",
                                "AND NEW! ${newChamp.name} Captures ${div.name} Crown",
                                "Stunned the arena at ${event.title} via ${sim.method.label} (${sim.finishClock}).",
                                discipline.name
                            )
                        }
                    }
                }
            }

            val bonusTag = when {
                sim.bout.id == fotnBout?.bout?.id -> "Fight of the Night"
                sim.bout.id == potnBout?.bout?.id -> "Performance Bonus"
                else -> ""
            }
            newResults += BoutResultRecord(
                id = DynastyEngine.uid("res"),
                eventId = event.id,
                eventTitle = event.title,
                week = state.promotion.week,
                discipline = sim.bout.discipline,
                divisionId = sim.bout.divisionId,
                redFighterId = sim.redFighter.id,
                redFighterName = sim.redFighter.name,
                blueFighterId = sim.blueFighter.id,
                blueFighterName = sim.blueFighter.name,
                winnerId = winnerId,
                winnerName = sim.winnerName,
                method = sim.method.name,
                finishRound = sim.finishRound,
                finishClock = sim.finishClock,
                scorecards = sim.scorecardStrings,
                isTitleFight = sim.bout.isTitleFight,
                excitementScore = sim.excitementScore,
                bonusTag = bonusTag
            )
        }

        val commissionFee = ((gateRev + broadcastRev) * state.commission.sanctioningFeePct).toLong()
        val testingFee = testingPolicy.costPerEvent
        val siteFee = event.siteFee
        val totalRevenue = gateRev + ppvRev + broadcastRev
        val totalExpenses = totalPurses + commissionFee + testingFee + bonusTotal + siteFee
        val netProfit = totalRevenue - totalExpenses

        val summary = FightNightSummary(
            eventId = event.id,
            eventTitle = event.title,
            discipline = discipline,
            attendance = attendance,
            gateRevenue = gateRev,
            ppvBuys = ppvBuys,
            ppvRevenue = ppvRev,
            broadcastRevenue = broadcastRev,
            totalPurses = totalPurses,
            commissionFee = commissionFee,
            testingFee = testingFee,
            bonusesTotal = bonusTotal,
            netProfit = netProfit,
            fotnLabel = fotnBout?.let { "${it.redFighter.name} vs ${it.blueFighter.name}" } ?: "N/A",
            potnLabel = potnBout?.winnerName ?: "N/A",
            headlineSummary = "${event.title} drew $attendance fans and ${DynastyEngine.formatCompact(ppvBuys)} PPV buys."
        )

        val updatedEvents = state.events.map {
            if (it.id == event.id) it.copy(
                completed = true,
                actualGateRevenue = gateRev,
                actualPpvBuys = ppvBuys,
                actualPpvRevenue = ppvRev,
                actualTotalPayout = totalPurses + bonusTotal,
                attendance = attendance,
                bouts = it.bouts.map { b -> b.copy(completed = true) }
            ) else it
        }.toMutableList()

        // Ensure another event in this discipline gets queued soon
        val upcomingSame = updatedEvents.count { !it.completed && it.discipline == discipline.name }
        if (upcomingSame == 0) {
            updatedEvents += buildGeneratedEvent(
                week = state.promotion.week + 6,
                discipline = discipline,
                broadcastTier = state.promotion.broadcastTier,
                number = state.promotion.totalEventsHeld + 14
            )
        }

        val txEntries = buildList {
            add(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "${event.title} Gate & Tickets", "Gate", gateRev, TransactionType.REVENUE.name))
            add(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "${event.title} PPV Share", "PPV", ppvRev, TransactionType.REVENUE.name))
            add(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "${event.title} Broadcast Rights", "Broadcast", broadcastRev, TransactionType.REVENUE.name))
            add(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "${event.title} Fighter Purses & Bonuses", "Purses", totalPurses + bonusTotal, TransactionType.EXPENSE.name))
            add(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "${event.title} Commission & Testing", "Commission", commissionFee + testingFee, TransactionType.EXPENSE.name))
            if (siteFee > 0L) {
                add(FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "${event.title} Venue Site Fee", "Site Fee", siteFee, TransactionType.EXPENSE.name))
            }
        }

        val newAvgExcite = session.simulatedBouts.map { it.excitementScore }.average().takeIf { !it.isNaN() } ?: 75.0
        val repDelta = ((newAvgExcite - 70.0) / 6.0).toInt().coerceIn(-2, 6)
        val fanGain = (attendance * 1.4 + ppvBuys * 0.65).toLong()

        val updatedState = state.copy(
            promotion = state.promotion.copy(
                reputation = (state.promotion.reputation + repDelta).coerceIn(10, 100),
                fanBase = state.promotion.fanBase + fanGain,
                totalEventsHeld = state.promotion.totalEventsHeld + 1,
                commissionStanding = (state.promotion.commissionStanding + testingPolicy.commissionBonus / 2).coerceIn(0, 100)
            ),
            roster = updatedRoster,
            divisions = updatedDivisions,
            events = updatedEvents,
            contracts = updatedContracts,
            commission = state.commission.copy(
                activeSuspensions = (newMedSuspensions + state.commission.activeSuspensions.filterNot { existing -> newMedSuspensions.any { it.fighterId == existing.fighterId } }),
                auditLogs = (newAuditLogs + state.commission.auditLogs).take(30)
            ),
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance + netProfit,
                totalRevenue = state.finances.totalRevenue + totalRevenue,
                totalExpenses = state.finances.totalExpenses + totalExpenses,
                gateRevenueTotal = state.finances.gateRevenueTotal + gateRev,
                ppvRevenueTotal = state.finances.ppvRevenueTotal + ppvRev,
                broadcastRevenueTotal = state.finances.broadcastRevenueTotal + broadcastRev,
                purseExpenseTotal = state.finances.purseExpenseTotal + totalPurses + bonusTotal,
                opsExpenseTotal = state.finances.opsExpenseTotal + commissionFee + testingFee,
                transactions = (txEntries + state.finances.transactions).take(60),
                eventSnapshots = (state.finances.eventSnapshots + EventFinanceSnapshot(
                    eventTitle = event.title,
                    week = state.promotion.week,
                    revenue = totalRevenue,
                    expenses = totalExpenses,
                    gateRevenue = gateRev,
                    ppvRevenue = ppvRev,
                    broadcastRevenue = broadcastRev,
                    siteFee = siteFee,
                    purses = totalPurses,
                    bonuses = bonusTotal,
                    productionCost = commissionFee + testingFee
                )).takeLast(10)
            ),
            media = state.media.copy(
                socialSentiment = (state.media.socialSentiment + repDelta).coerceIn(20, 100),
                trendingTopic = "#${event.title.replace(" ", "")}",
                headlines = (newHeadlines + Headline(
                    DynastyEngine.uid("hd"), state.promotion.week, "BUSINESS",
                    "${event.title} Delivers ${DynastyEngine.formatMoneyShort(netProfit)} Net Profit",
                    "Gate attendance hit $attendance fans with ${DynastyEngine.formatCompact(ppvBuys)} PPV buys across ${broadcastTier.label}.",
                    discipline.name
                ) + state.media.headlines).take(30)
            ),
            history = state.history.copy(
                boutResults = (newResults + state.history.boutResults).take(100),
                titleLineage = newLineage.take(30)
            ),
            savedAtMillis = System.currentTimeMillis()
        )
        return AutomatedRankingEngine.recalculateAfterEvent(updatedState, newResults) to summary
    }

    private fun applyContractPayout(
        contracts: MutableList<Contract>,
        fighterId: String,
        winnerId: String?,
        ppvRev: Long
    ): Long {
        val contractIdx = contracts.indexOfFirst { it.fighterId == fighterId }
        return if (contractIdx >= 0) {
            val c = contracts[contractIdx]
            val payout = c.showPurse + (if (winnerId == c.fighterId) c.winBonus else 0L) + ((ppvRev * (c.ppvPointsPct / 100.0)).toLong())
            contracts[contractIdx] = c.copy(fightsRemaining = max(0, c.fightsRemaining - 1))
            payout
        } else {
            30_000L
        }
    }

    private fun applyFighterBoutResult(
        roster: MutableList<Fighter>,
        fighterId: String,
        winnerId: String?,
        sim: SimulatedBout,
        isRedCorner: Boolean,
        week: Int,
        newMedSuspensions: MutableList<SuspensionEntry>,
        newAuditLogs: MutableList<CommissionPolicyLog>,
        institute: PerformanceInstituteState = PerformanceInstituteState()
    ) {
        val idx = roster.indexOfFirst { it.id == fighterId }
        if (idx < 0) return
        val isWin = winnerId == fighterId
        val isDraw = winnerId == null
        val fighter = roster[idx]
        val (rawMedDays, medReason) = CommissionRegulatoryEngine.computePostFightMedicalSuspension(sim, isWin, isRedCorner)
        val medDays = if (rawMedDays > 0) (rawMedDays * PerformanceInstituteEngine.medicalSuspensionMultiplier(institute)).toInt().coerceAtLeast(14) else 0
        val chinDrop = when {
            !isWin && sim.method == FinishMethod.KO -> 2
            !isWin && sim.method == FinishMethod.TKO -> 1
            else -> 0
        }
        val medWeeks = if (medDays > 0) CommissionRegulatoryEngine.daysToWeeks(medDays) else 0
        if (medDays > 0) {
            newMedSuspensions += SuspensionEntry(
                fighterId = fighter.id,
                fighterName = fighter.name,
                reason = "Medical: $medReason",
                weeksRemaining = medWeeks,
                fineAmount = 0L,
                appealSubmitted = false
            )
            newAuditLogs += CommissionPolicyLog(
                DynastyEngine.uid("log"), week,
                "Medical Suspension: ${fighter.name}",
                medReason, false
            )
        }
        val newDraw = (fighter.drawPower + if (isWin) 3 else -1).coerceIn(25, 99)
        val koLoss = !isWin && !isDraw && sim.method in setOf(FinishMethod.KO, FinishMethod.TKO)
        roster[idx] = CareerProgressionEngine.applyPostFightGrowth(
            fighter.copy(
                record = updateRecord(fighter.record, isWin, isDraw, sim.method),
                attributes = fighter.attributes.copy(chin = (fighter.attributes.chin - chinDrop).coerceAtLeast(50)),
                streak = when {
                    isDraw -> 0
                    isWin -> if (fighter.streak > 0) fighter.streak + 1 else 1
                    else -> if (fighter.streak < 0) fighter.streak - 1 else -1
                },
                consecutiveKoLosses = if (koLoss) fighter.consecutiveKoLosses + 1 else 0,
                peakStarPower = max(max(fighter.peakStarPower, fighter.drawPower), newDraw),
                morale = (fighter.morale + if (isWin) 9 else -8).coerceIn(25, 100),
                wear = (fighter.wear + if (isWin) 2 else 5).coerceIn(0, 100),
                drawPower = newDraw,
                status = if (medDays > 0) FighterStatus.INJURED.name else fighter.status,
                recoveryWeeks = max(fighter.recoveryWeeks, medWeeks),
                medicalSuspensionDays = max(fighter.medicalSuspensionDays, medDays),
                statusNote = if (medDays > 0) medReason else fighter.statusNote,
                lastResultNote = "${if (isWin) "W" else if (isDraw) "D" else "L"} via ${sim.method.label} (R${sim.finishRound})" + if (chinDrop > 0) " • Chin -$chinDrop" else ""
            ),
            isWin = isWin
        )
    }

    fun bookBout(
        state: GameState,
        eventId: String,
        redFighterId: String,
        blueFighterId: String,
        isTitleFight: Boolean,
        slot: BoutSlot
    ): Pair<GameState, String> {
        val event = state.events.firstOrNull { it.id == eventId && !it.completed }
            ?: return state to "Event not found or completed."
        if (redFighterId == blueFighterId) return state to "Select two different fighters."
        val red = state.roster.firstOrNull { it.id == redFighterId } ?: return state to "Red corner fighter missing."
        val blue = state.roster.firstOrNull { it.id == blueFighterId } ?: return state to "Blue corner fighter missing."
        val disc = event.disciplineEnum
        val rounds = if (isTitleFight) disc.titleRounds else disc.standardRounds
        val mins = if (disc == Discipline.GRAPPLING && isTitleFight) 15 else disc.roundMinutes

        val newBout = Bout(
            id = DynastyEngine.uid("bout"),
            divisionId = red.divisionId,
            discipline = disc.name,
            redFighterId = red.id,
            blueFighterId = blue.id,
            slot = slot.name,
            isTitleFight = isTitleFight,
            rounds = rounds,
            roundMinutes = mins,
            gender = red.gender
        )
        val isRivalry = red.isRivalWith(blue.id) || blue.isRivalWith(red.id)
        val hypeGain = (((red.drawPower + blue.drawPower) / 22.0) + (if (isTitleFight) 7 else 3) + (if (isRivalry) 14 else 0)).toInt()
        val updatedEvents = state.events.map {
            if (it.id == eventId) it.copy(
                bouts = it.bouts + newBout,
                hype = (it.hype + hypeGain).coerceIn(20, 100)
            ) else it
        }
        return state.copy(events = updatedEvents, savedAtMillis = System.currentTimeMillis()) to
            "Booked ${red.name} vs. ${blue.name} (${disc.shortCode})" + if (isRivalry) " • RIVALRY HYPE +$hypeGain!" else ""
    }

    fun removeBout(state: GameState, eventId: String, boutId: String): GameState {
        val updated = state.events.map { ev ->
            if (ev.id == eventId && !ev.completed) ev.copy(bouts = ev.bouts.filterNot { it.id == boutId })
            else ev
        }
        return state.copy(events = updated, savedAtMillis = System.currentTimeMillis())
    }

    fun createNewEvent(state: GameState, title: String, discipline: Discipline, city: String, venue: String): Pair<GameState, String> {
        val newEvent = FightEvent(
            id = DynastyEngine.uid("ev"),
            title = title.ifBlank { "${discipline.shortCode} Fight Night" },
            subtitle = "${discipline.arenaType} • ${discipline.gloveSpec}",
            discipline = discipline.name,
            week = state.promotion.week + 2,
            venue = venue.ifBlank { "Apex Center" },
            city = city.ifBlank { "Las Vegas, NV" },
            arenaCapacity = when (discipline) {
                Discipline.BOXING -> 17_500
                Discipline.MMA -> 16_000
                Discipline.KICKBOXING -> 12_500
                Discipline.GRAPPLING -> 7_500
                Discipline.WRESTLING -> 14_000
                Discipline.BARE_KNUCKLE -> 11_000
                Discipline.SUMO -> 13_000
                Discipline.COMBAT_SAMBO -> 12_000
            },
            broadcastTier = state.promotion.broadcastTier,
            hype = 55,
            marketingSpend = 0L,
            completed = false,
            bouts = emptyList()
        )
        return state.copy(events = state.events + newEvent, savedAtMillis = System.currentTimeMillis()) to
            "Scheduled ${newEvent.title} (${discipline.shortCode})"
    }

    private fun updateRecord(rec: FighterRecord, win: Boolean, draw: Boolean, method: FinishMethod): FighterRecord = when {
        draw -> rec.copy(draws = rec.draws + 1)
        win -> rec.copy(
            wins = rec.wins + 1,
            koWins = rec.koWins + if (method in listOf(FinishMethod.KO, FinishMethod.TKO, FinishMethod.DOCTOR_STOP)) 1 else 0,
            subWins = rec.subWins + if (method in listOf(FinishMethod.SUBMISSION, FinishMethod.TECH_FALL, FinishMethod.PINFALL, FinishMethod.RING_OUT, FinishMethod.TOUCH_DOWN, FinishMethod.TOTAL_VICTORY)) 1 else 0,
            decWins = rec.decWins + if (method in listOf(FinishMethod.UNANIMOUS_DEC, FinishMethod.SPLIT_DEC, FinishMethod.MAJORITY_DEC, FinishMethod.OVERTIME_WIN)) 1 else 0
        )
        else -> rec.copy(losses = rec.losses + 1)
    }

    fun buildGeneratedEvent(week: Int, discipline: Discipline, broadcastTier: String, number: Int): FightEvent =
        FightEvent(
            id = DynastyEngine.uid("ev"),
            title = when (discipline) {
                Discipline.MMA -> "Apex Dynasty $number"
                Discipline.BOXING -> "Crown Boxing $number"
                Discipline.KICKBOXING -> "Eight Limbs $number"
                Discipline.GRAPPLING -> "Sub Dynasty $number"
                Discipline.WRESTLING -> "Mat Dynasty $number"
                Discipline.BARE_KNUCKLE -> "Knuckle Dynasty $number"
                Discipline.SUMO -> "Grand Basho $number"
                Discipline.COMBAT_SAMBO -> "Sambo Dynasty $number"
            },
            subtitle = "${discipline.arenaType} • ${discipline.gloveSpec}",
            discipline = discipline.name,
            week = week,
            venue = when (discipline) {
                Discipline.MMA -> "MGM Arena"
                Discipline.BOXING -> "Wembley Hall"
                Discipline.KICKBOXING -> "Bangkok Stadium"
                Discipline.GRAPPLING -> "Miami Fight Lab"
                Discipline.WRESTLING -> "Carver Arena"
                Discipline.BARE_KNUCKLE -> "Ice Arena"
                Discipline.SUMO -> "Ryogoku Kokugikan"
                Discipline.COMBAT_SAMBO -> "Kaspiysk Arena"
            },
            city = when (discipline) {
                Discipline.MMA -> "Las Vegas, NV"
                Discipline.BOXING -> "London, UK"
                Discipline.KICKBOXING -> "Bangkok, TH"
                Discipline.GRAPPLING -> "Miami, FL"
                Discipline.WRESTLING -> "Iowa City, IA"
                Discipline.BARE_KNUCKLE -> "Miami, FL"
                Discipline.SUMO -> "Tokyo, JP"
                Discipline.COMBAT_SAMBO -> "Makhachkala, RU"
            },
            arenaCapacity = if (discipline == Discipline.GRAPPLING) 8_000 else 16_500,
            broadcastTier = broadcastTier,
            hype = 58,
            marketingSpend = 0L,
            completed = false,
            bouts = emptyList()
        )
}
