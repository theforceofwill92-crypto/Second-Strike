package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt

enum class InstituteDepartment(
    val title: String,
    val shortTitle: String,
    val tagline: String
) {
    NUTRITION(
        title = "Weight-Cut Nutrition Lab",
        shortTitle = "Nutrition Lab",
        tagline = "Reduces fighter WeightCutDifficulty by 5% per level and lowers fight-week weight misses."
    ),
    REHAB(
        title = "Sports Science & Rehab Clinic",
        shortTitle = "Rehab Clinic",
        tagline = "Shortens medical suspensions by 10% per level and prevents camp injury withdrawals."
    ),
    ANTI_DOPING(
        title = "Anti-Doping & Compliance Unit",
        shortTitle = "Anti-Doping Unit",
        tagline = "Shields promotion reputation and reduces sudden main-event drug test cancellations."
    ),
    PRODUCTION(
        title = "Global Production & Marketing Studio",
        shortTitle = "Production Studio",
        tagline = "Multiplies baseline PPV buyrates and boosts social hype across every event card."
    )
}

object PerformanceInstituteEngine {

    const val MAX_LEVEL = 5

    fun levelOf(state: PerformanceInstituteState, dept: InstituteDepartment): Int = when (dept) {
        InstituteDepartment.NUTRITION -> state.nutritionLabLevel
        InstituteDepartment.REHAB -> state.rehabClinicLevel
        InstituteDepartment.ANTI_DOPING -> state.antiDopingLevel
        InstituteDepartment.PRODUCTION -> state.productionStudioLevel
    }.coerceIn(1, MAX_LEVEL)

    fun upgradeCostForNextLevel(currentLevel: Int): Long? = when (currentLevel) {
        1 -> 350_000L
        2 -> 750_000L
        3 -> 1_500_000L
        4 -> 3_000_000L
        else -> null
    }

    fun activeEffectLabel(state: PerformanceInstituteState, dept: InstituteDepartment): String = when (dept) {
        InstituteDepartment.NUTRITION -> {
            val lvl = state.nutritionLabLevel
            "-${lvl * 5}% Cut Difficulty • -${lvl * 10}% Weight-Miss Risk"
        }
        InstituteDepartment.REHAB -> {
            val lvl = state.rehabClinicLevel
            "-${lvl * 10}% Med Hold Days • -${lvl * 12}% Injury Withdrawals"
        }
        InstituteDepartment.ANTI_DOPING -> {
            val lvl = state.antiDopingLevel
            "-${lvl * 14}% PED Cancellations • +${(lvl - 1) * 2} Rep Shield"
        }
        InstituteDepartment.PRODUCTION -> {
            val lvl = state.productionStudioLevel
            "+${(lvl - 1) * 12}% PPV Buyrate • +${(lvl - 1) * 3} Card Hype"
        }
    }

    fun nextEffectPreview(currentLevel: Int, dept: InstituteDepartment): String {
        if (currentLevel >= MAX_LEVEL) return "MAX TIER REACHED"
        val next = currentLevel + 1
        return when (dept) {
            InstituteDepartment.NUTRITION -> "Next: -${next * 5}% Cut Difficulty • -${next * 10}% Miss Risk"
            InstituteDepartment.REHAB -> "Next: -${next * 10}% Med Hold Days • -${next * 12}% Camp Injuries"
            InstituteDepartment.ANTI_DOPING -> "Next: -${next * 14}% PED Pullouts • +${(next - 1) * 2} Rep Shield"
            InstituteDepartment.PRODUCTION -> "Next: +${(next - 1) * 12}% PPV Buyrate • +${(next - 1) * 3} Card Hype"
        }
    }

    fun weightMissChanceMultiplier(inst: PerformanceInstituteState): Double =
        (1.0 - inst.nutritionLabLevel * 0.10).coerceIn(0.45, 0.90)

    fun injuryWithdrawalMultiplier(inst: PerformanceInstituteState): Double =
        (1.0 - inst.rehabClinicLevel * 0.12).coerceIn(0.35, 0.88)

    fun medicalSuspensionMultiplier(inst: PerformanceInstituteState): Double =
        (1.0 - inst.rehabClinicLevel * 0.10).coerceIn(0.50, 0.90)

    fun drugCancellationMultiplier(inst: PerformanceInstituteState): Double =
        (1.0 - inst.antiDopingLevel * 0.14).coerceIn(0.25, 0.86)

    fun ppvBuyrateMultiplier(inst: PerformanceInstituteState): Double =
        1.0 + (inst.productionStudioLevel - 1) * 0.12

    fun hypeBonus(inst: PerformanceInstituteState): Int =
        (inst.productionStudioLevel - 1) * 3

    fun upgradeDepartment(state: GameState, dept: InstituteDepartment): Pair<GameState, String> {
        val inst = state.performanceInstitute
        val currentLevel = levelOf(inst, dept)
        if (currentLevel >= MAX_LEVEL) return state to "${dept.shortTitle} is already at MAX Level $MAX_LEVEL."
        val cost = upgradeCostForNextLevel(currentLevel) ?: return state to "Already at max level."
        if (state.finances.cashBalance < cost) {
            return state to "Need ${DynastyEngine.formatMoneyShort(cost)} cash to upgrade ${dept.shortTitle}."
        }
        val nextLevel = currentLevel + 1
        val nextInst = when (dept) {
            InstituteDepartment.NUTRITION -> inst.copy(nutritionLabLevel = nextLevel)
            InstituteDepartment.REHAB -> inst.copy(rehabClinicLevel = nextLevel)
            InstituteDepartment.ANTI_DOPING -> inst.copy(antiDopingLevel = nextLevel)
            InstituteDepartment.PRODUCTION -> inst.copy(productionStudioLevel = nextLevel)
        }
        // Nutrition Lab physically reduces every roster fighter's weightCutDifficulty by 5% on upgrade
        val updatedRoster = if (dept == InstituteDepartment.NUTRITION) {
            state.roster.map { f ->
                val reduced = (f.attributes.weightCutDifficulty * 0.95).roundToInt().coerceIn(10, 95)
                f.copy(attributes = f.attributes.copy(weightCutDifficulty = reduced))
            }
        } else state.roster

        // Anti-Doping upgrade grants immediate commission standing & reputation boost
        val repDelta = if (dept == InstituteDepartment.ANTI_DOPING) 2 else 1
        val standDelta = if (dept == InstituteDepartment.ANTI_DOPING) 4 else 0
        val tx = FinancialTransaction(
            DynastyEngine.uid("tx"), state.promotion.week,
            "${dept.title} Upgrade (Lv $nextLevel)", "Facilities", cost, TransactionType.EXPENSE.name
        )
        val hd = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "BUSINESS",
            "Institute Upgrade: ${dept.shortTitle} Reaches Level $nextLevel",
            "Promotion invested ${DynastyEngine.formatMoneyShort(cost)} • ${activeEffectLabel(nextInst, dept)}."
        )
        return state.copy(
            promotion = state.promotion.copy(
                reputation = (state.promotion.reputation + repDelta).coerceIn(10, 100),
                commissionStanding = (state.promotion.commissionStanding + standDelta).coerceIn(0, 100)
            ),
            roster = updatedRoster,
            performanceInstitute = nextInst,
            finances = state.finances.copy(
                cashBalance = state.finances.cashBalance - cost,
                totalExpenses = state.finances.totalExpenses + cost,
                opsExpenseTotal = state.finances.opsExpenseTotal + cost,
                transactions = (listOf(tx) + state.finances.transactions).take(60)
            ),
            media = state.media.copy(
                hypeMultiplier = (state.media.hypeMultiplier + if (dept == InstituteDepartment.PRODUCTION) 0.06 else 0.0).coerceAtMost(1.8),
                headlines = (listOf(hd) + state.media.headlines).take(30)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "${dept.shortTitle} upgraded to Level $nextLevel! (${activeEffectLabel(nextInst, dept)})"
    }
}
