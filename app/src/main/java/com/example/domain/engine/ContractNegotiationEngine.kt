package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class NegotiationOffer(
    val fights: Int,
    val showPurse: Long,
    val winBonus: Long,
    val ppvPointsPct: Double,
    val exclusive: Boolean
)

data class FighterDemand(
    val targetFights: Int,
    val targetShowPurse: Long,
    val targetWinBonus: Long,
    val targetPpvPointsPct: Double,
    val prefersExclusive: Boolean,
    val managerName: String,
    val leverageLabel: String,
    val openingStatement: String
)

data class NegotiationLogEntry(
    val round: Int,
    val speaker: String,
    val message: String,
    val satisfactionPct: Int? = null
)

data class NegotiationSession(
    val fighter: Fighter,
    val isFreeAgent: Boolean,
    val currentContract: Contract?,
    val demand: FighterDemand,
    val offer: NegotiationOffer,
    val counterOffer: NegotiationOffer? = null,
    val patience: Int,
    val maxPatience: Int = 100,
    val round: Int = 1,
    val lastSatisfactionPct: Int = 0,
    val feedback: String,
    val logs: List<NegotiationLogEntry>,
    val accepted: Boolean = false,
    val walkedAway: Boolean = false
)

object ContractNegotiationEngine {

    private val managerNames = listOf(
        "Carlos Vega", "Elena Morozova", "Tariq Al-Mansoor", "Marcus Vance Sr.",
        "Hana Watanabe", "Liam Gallagher", "Rafael Mendes", "Victor Sterling"
    )

    fun createSession(fighter: Fighter, currentContract: Contract?, demandMultiplier: Double = 1.0): NegotiationSession {
        val isFreeAgent = currentContract == null || fighter.statusEnum == FighterStatus.FREE_AGENT
        val manager = managerNames[abs(fighter.id.hashCode()) % managerNames.size]
        val hasCrossover = fighter.secondaryDiscipline != null
        val isHighDraw = fighter.starPower >= 82 || fighter.isChampion

        val leverageLabel = when {
            fighter.isChampion && fighter.starPower >= 90 -> "Superstar Champion • Maximum Leverage"
            fighter.isChampion -> "Reigning Champion • High Leverage"
            fighter.ranking in 1..2 -> "Top Contender • Strong Leverage"
            isFreeAgent && fighter.overall >= 84 -> "Hot Free Agent • Multiple Suitors"
            else -> "Roster Athlete • Standard Leverage"
        }

        val baselineShow = currentContract?.showPurse
            ?: (((55_000L + fighter.overall * 1_200L + fighter.starPower * 900L) / 10_000L) * 10_000L)
        val champBump = if (fighter.isChampion && isFreeAgent) 1.25 else if (fighter.isChampion) 1.12 else 1.08
        val targetShow = roundToStep((baselineShow * champBump * demandMultiplier).toLong(), 10_000L).coerceAtLeast(40_000L)
        val baseWin = currentContract?.winBonus ?: roundToStep((targetShow * 0.60).toLong(), 10_000L)
        val targetWin = roundToStep((baseWin * if (fighter.isChampion) 1.1 else 1.05).toLong(), 10_000L).coerceAtLeast(20_000L)
        val targetPpv = when {
            fighter.isChampion && fighter.starPower >= 92 -> 5.0
            fighter.isChampion -> 3.0
            fighter.starPower >= 86 -> 2.0
            fighter.ranking == 1 && fighter.starPower >= 78 -> 1.0
            else -> 0.0
        }
        val targetFights = if (fighter.age >= 32 || fighter.isChampion) 3 else 4
        val prefersExclusive = !hasCrossover && !isHighDraw

        val startingShow = currentContract?.showPurse ?: roundToStep((targetShow * 0.85).toLong(), 10_000L)
        val startingWin = currentContract?.winBonus ?: roundToStep((targetWin * 0.85).toLong(), 10_000L)
        val startingOffer = NegotiationOffer(
            fights = currentContract?.totalFights ?: 4,
            showPurse = startingShow,
            winBonus = startingWin,
            ppvPointsPct = currentContract?.ppvPointsPct ?: 0.0,
            exclusive = currentContract?.exclusive ?: true
        )

        val startingPatience = when {
            fighter.morale >= 85 -> 100
            fighter.morale >= 65 -> 88
            else -> 74
        }

        val openingQuote = when {
            fighter.isChampion && hasCrossover ->
                "${fighter.name} commands ${DynastyEngine.formatMoneyShort(targetShow)} show, ${targetPpv}% PPV, and freedom for crossover bouts."
            fighter.isChampion ->
                "A reigning champion expects ${DynastyEngine.formatMoneyShort(targetShow)}/${DynastyEngine.formatMoneyShort(targetWin)} with ${targetPpv}% PPV points."
            isFreeAgent ->
                "Other promotions are calling. Start near ${DynastyEngine.formatMoneyShort(targetShow)} show on a $targetFights-fight deal."
            else ->
                "We want respect on this renewal: ${DynastyEngine.formatMoneyShort(targetShow)} show and ${DynastyEngine.formatMoneyShort(targetWin)} win bonus."
        }

        val demand = FighterDemand(
            targetFights = targetFights,
            targetShowPurse = targetShow,
            targetWinBonus = targetWin,
            targetPpvPointsPct = targetPpv,
            prefersExclusive = prefersExclusive,
            managerName = manager,
            leverageLabel = leverageLabel,
            openingStatement = openingQuote
        )

        return NegotiationSession(
            fighter = fighter,
            isFreeAgent = isFreeAgent,
            currentContract = currentContract,
            demand = demand,
            offer = startingOffer,
            patience = startingPatience,
            maxPatience = startingPatience,
            lastSatisfactionPct = evaluateSatisfaction(fighter, demand, startingOffer),
            feedback = openingQuote,
            logs = listOf(NegotiationLogEntry(0, manager, openingQuote))
        )
    }

    fun evaluateSatisfaction(fighter: Fighter, demand: FighterDemand, offer: NegotiationOffer): Int {
        val showRatio = (offer.showPurse.toDouble() / demand.targetShowPurse.coerceAtLeast(10_000L)).coerceIn(0.25, 1.35)
        val winRatio = (offer.winBonus.toDouble() / demand.targetWinBonus.coerceAtLeast(10_000L)).coerceIn(0.25, 1.35)

        val ppvScore = if (demand.targetPpvPointsPct > 0.0) {
            (offer.ppvPointsPct / demand.targetPpvPointsPct).coerceIn(0.0, 1.35)
        } else {
            1.0 + (offer.ppvPointsPct * 0.08)
        }

        val hasCrossover = fighter.secondaryDiscipline != null
        val exclusivityDelta = when {
            !offer.exclusive && hasCrossover -> 0.14
            !offer.exclusive -> 0.08
            offer.exclusive && hasCrossover && fighter.starPower >= 82 -> -0.14
            offer.exclusive && !demand.prefersExclusive -> -0.07
            else -> 0.0
        }

        val fightsDelta = when {
            offer.fights == demand.targetFights -> 0.03
            offer.fights > demand.targetFights + 1 && fighter.isChampion -> -0.08
            offer.fights > demand.targetFights -> -0.04
            offer.fights < demand.targetFights -> 0.02
            else -> 0.0
        }

        val weighted = (showRatio * 0.50) + (winRatio * 0.22) + (ppvScore * 0.20) + 0.08 + exclusivityDelta + fightsDelta
        return (weighted * 90.0).roundToInt().coerceIn(5, 100)
    }

    fun submitOffer(session: NegotiationSession, offer: NegotiationOffer): NegotiationSession {
        if (session.accepted || session.walkedAway) return session

        val satisfaction = evaluateSatisfaction(session.fighter, session.demand, offer)
        val manager = session.demand.managerName
        val nextRound = session.round + 1

        if (satisfaction >= 90) {
            val winMsg = "Done deal! ${session.fighter.name} is ready to sign for ${offer.fights} fights at ${DynastyEngine.formatMoneyShort(offer.showPurse)}/${DynastyEngine.formatMoneyShort(offer.winBonus)}."
            return session.copy(
                offer = offer,
                lastSatisfactionPct = satisfaction,
                round = nextRound,
                feedback = winMsg,
                accepted = true,
                counterOffer = null,
                logs = listOf(
                    NegotiationLogEntry(session.round, manager, winMsg, satisfaction),
                    NegotiationLogEntry(session.round, "You", summarizeOffer(offer))
                ) + session.logs
            )
        }

        val patienceDrop = when {
            satisfaction >= 78 -> 12
            satisfaction >= 64 -> 22
            satisfaction >= 48 -> 32
            else -> 42
        }
        val newPatience = (session.patience - patienceDrop).coerceAtLeast(0)

        if (newPatience <= 0) {
            val walkMsg = "We're done here. That offer insulted ${session.fighter.name}'s camp — talks are off for now."
            return session.copy(
                offer = offer,
                patience = 0,
                lastSatisfactionPct = satisfaction,
                round = nextRound,
                feedback = walkMsg,
                walkedAway = true,
                counterOffer = null,
                logs = listOf(
                    NegotiationLogEntry(session.round, manager, walkMsg, satisfaction),
                    NegotiationLogEntry(session.round, "You", summarizeOffer(offer))
                ) + session.logs
            )
        }

        val counterShow = roundToStep(
            ((offer.showPurse * 0.35) + (session.demand.targetShowPurse * 0.65)).toLong().coerceAtLeast(offer.showPurse),
            10_000L
        )
        val counterWin = roundToStep(
            ((offer.winBonus * 0.35) + (session.demand.targetWinBonus * 0.65)).toLong().coerceAtLeast(offer.winBonus),
            10_000L
        )
        val counterPpv = ((max(offer.ppvPointsPct, session.demand.targetPpvPointsPct * 0.85) * 2.0).roundToInt() / 2.0)
            .coerceAtLeast(offer.ppvPointsPct)
        val counterExcl = if (session.fighter.secondaryDiscipline != null && session.fighter.starPower >= 82) false else offer.exclusive
        val counter = NegotiationOffer(
            fights = session.demand.targetFights,
            showPurse = counterShow,
            winBonus = counterWin,
            ppvPointsPct = counterPpv,
            exclusive = counterExcl
        )

        val reaction = when {
            satisfaction >= 78 ->
                "We're close! Bump the package to ${DynastyEngine.formatMoneyShort(counterShow)}/${DynastyEngine.formatMoneyShort(counterWin)}" +
                    (if (counterPpv > 0) " + ${counterPpv}% PPV" else "") + " and we'll sign today."
            satisfaction >= 64 ->
                "Not enough yet. ${session.fighter.name} draws real eyeballs — come up to ${DynastyEngine.formatMoneyShort(counterShow)} show" +
                    (if (!counterExcl && offer.exclusive) " or allow non-exclusive crossover bouts." else ".")
            else ->
                "That's way below market value! My fighter isn't signing for peanuts. Patience is wearing thin."
        }

        return session.copy(
            offer = offer,
            counterOffer = counter,
            patience = newPatience,
            lastSatisfactionPct = satisfaction,
            round = nextRound,
            feedback = reaction,
            logs = listOf(
                NegotiationLogEntry(session.round, manager, reaction, satisfaction),
                NegotiationLogEntry(session.round, "You", summarizeOffer(offer))
            ) + session.logs
        )
    }

    fun applyAcceptedDeal(state: GameState, fighterId: String, isFreeAgent: Boolean, offer: NegotiationOffer): Pair<GameState, String> {
        val fighter = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Fighter not found."
        val signingBonus = if (isFreeAgent) offer.showPurse / 2 else 0L
        if (isFreeAgent && state.finances.cashBalance < signingBonus) {
            return state to "Insufficient cash for ${DynastyEngine.formatMoneyShort(signingBonus)} signing bonus."
        }

        val updatedRoster = state.roster.map { f ->
            if (f.id == fighterId) {
                f.copy(
                    status = if (isFreeAgent) FighterStatus.ACTIVE.name else f.status,
                    statusNote = if (isFreeAgent) "Newly Signed" else "Contract Extended",
                    morale = (f.morale + if (offer.exclusive) 10 else 16).coerceIn(0, 100)
                )
            } else f
        }

        val deal = Contract(
            id = state.contracts.firstOrNull { it.fighterId == fighterId }?.id ?: DynastyEngine.uid("ct"),
            fighterId = fighterId,
            discipline = fighter.primaryDiscipline,
            fightsRemaining = offer.fights,
            totalFights = offer.fights,
            showPurse = offer.showPurse,
            winBonus = offer.winBonus,
            ppvPointsPct = offer.ppvPointsPct,
            exclusive = offer.exclusive,
            signedWeek = state.promotion.week,
            signingBonus = if (isFreeAgent) signingBonus else (state.contracts.firstOrNull { it.fighterId == fighterId }?.signingBonus ?: 0L),
            buyoutClause = offer.showPurse * offer.fights,
            sponsorSplitPct = if (fighter.isChampion) 80 else if (offer.exclusive) 70 else 65,
            moraleImpactNote = if (offer.exclusive) "Exclusive contract" else "Non-exclusive crossover clause"
        )

        val updatedContracts = if (state.contracts.any { it.fighterId == fighterId }) {
            state.contracts.map { if (it.fighterId == fighterId) deal else it }
        } else {
            state.contracts + deal
        }

        val updatedFinances = if (signingBonus > 0L) {
            state.finances.copy(
                cashBalance = state.finances.cashBalance - signingBonus,
                totalExpenses = state.finances.totalExpenses + signingBonus,
                opsExpenseTotal = state.finances.opsExpenseTotal + signingBonus,
                transactions = (listOf(
                    FinancialTransaction(DynastyEngine.uid("tx"), state.promotion.week, "Signing Bonus: ${fighter.name}", "Contracts", signingBonus, TransactionType.EXPENSE.name)
                ) + state.finances.transactions).take(60)
            )
        } else state.finances

        val headline = Headline(
            id = DynastyEngine.uid("hd"),
            week = state.promotion.week,
            category = "BUSINESS",
            title = "${fighter.name} ${if (isFreeAgent) "Signs" else "Re-Signs"} ${offer.fights}-Fight Deal",
            body = "Agreed to ${DynastyEngine.formatMoneyShort(offer.showPurse)}/${DynastyEngine.formatMoneyShort(offer.winBonus)} + ${offer.ppvPointsPct}% PPV (${if (offer.exclusive) "Exclusive" else "Non-Exclusive"}).",
            discipline = fighter.primaryDiscipline
        )

        return state.copy(
            roster = updatedRoster,
            contracts = updatedContracts,
            finances = updatedFinances,
            media = state.media.copy(headlines = (listOf(headline) + state.media.headlines).take(30)),
            savedAtMillis = System.currentTimeMillis()
        ) to "${fighter.name} signed! ${offer.fights}F • ${DynastyEngine.formatMoneyShort(offer.showPurse)}/${DynastyEngine.formatMoneyShort(offer.winBonus)}"
    }

    fun applyWalkAwayMorale(state: GameState, fighterId: String): Pair<GameState, String> {
        val fighter = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Talks ended."
        val updatedRoster = state.roster.map {
            if (it.id == fighterId) it.copy(morale = (it.morale - 6).coerceIn(15, 100)) else it
        }
        return state.copy(roster = updatedRoster, savedAtMillis = System.currentTimeMillis()) to
            "${fighter.name}'s camp walked away (-6 morale)."
    }

    private fun summarizeOffer(offer: NegotiationOffer): String =
        "${offer.fights}F • ${DynastyEngine.formatMoneyShort(offer.showPurse)}/${DynastyEngine.formatMoneyShort(offer.winBonus)} • ${offer.ppvPointsPct}% PPV • ${if (offer.exclusive) "Excl." else "Non-Excl."}"

    private fun roundToStep(value: Long, step: Long): Long = ((value + step / 2) / step) * step
}
