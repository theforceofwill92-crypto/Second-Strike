package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt

object CustomFighterLabEngine {

    val weightClasses: List<String> = listOf(
        "Heavyweight",
        "Middleweight",
        "Welterweight",
        "Lightweight",
        "Featherweight"
    )

    val presetNationalities: List<String> = listOf(
        "USA", "Brazil", "Russia", "UK", "Ireland", "Mexico", "Japan", "Thailand", "Netherlands", "Nigeria", "Canada", "France"
    )

    fun presetForArchetype(archetype: Archetype, discipline: Discipline): CustomFighterDraft {
        val arr = when (archetype) {
            Archetype.KNOCKOUT_ARTIST -> intArrayOf(92, 58, 62, 74, 76, 82, 80, 78, 48)
            Archetype.PRESSURE_BOXER -> intArrayOf(88, 56, 60, 72, 86, 84, 88, 72, 44)
            Archetype.DAGESTANI_WRESTLER -> intArrayOf(70, 86, 94, 86, 88, 78, 84, 74, 54)
            Archetype.BJJ_WIZARD -> intArrayOf(64, 94, 78, 74, 80, 74, 82, 66, 38)
            Archetype.DUTCH_KICKBOXER -> intArrayOf(91, 56, 60, 86, 82, 78, 80, 75, 42)
            Archetype.COUNTER_STRIKER -> intArrayOf(90, 62, 64, 68, 80, 78, 78, 84, 46)
            Archetype.LEG_LOCK_SPECIALIST -> intArrayOf(58, 95, 76, 68, 84, 72, 82, 68, 47)
            Archetype.ALL_ROUNDER -> intArrayOf(78, 76, 76, 74, 78, 76, 78, 68, 46)
        }
        return CustomFighterDraft(
            discipline = discipline,
            archetype = archetype,
            striking = arr[0],
            grappling = arr[1],
            wrestling = arr[2],
            clinch = arr[3],
            cardio = arr[4],
            chin = arr[5],
            heart = arr[6],
            starPower = arr[7],
            weightCutDifficulty = arr[8]
        ).let { draft ->
            // Guarantee total <= 650
            if (draft.totalPointsUsed <= CustomFighterDraft.MAX_POINT_POOL) draft
            else draft.copy(weightCutDifficulty = (draft.weightCutDifficulty - (draft.totalPointsUsed - 650)).coerceAtLeast(15))
        }
    }

    fun resolveDivisionFor(state: GameState, discipline: Discipline, weightClass: String): Division {
        val discDivs = state.divisions.filter { it.disciplineEnum == discipline }
        if (discDivs.isEmpty()) return state.divisions.first()
        val kw = weightClass.lowercase()
        val matched = discDivs.firstOrNull { d ->
            val dn = d.name.lowercase()
            when (kw) {
                "heavyweight" -> "heavy" in dn || "open" in dn || d.weightLimitLbs >= 220
                "middleweight" -> "middle" in dn || d.weightLimitLbs in 175..205
                "welterweight" -> "welter" in dn || d.weightLimitLbs in 160..179
                "lightweight" -> "light" in dn || d.weightLimitLbs in 135..159
                "featherweight" -> "feather" in dn || "light" in dn || d.weightLimitLbs <= 155
                else -> false
            }
        }
        return matched ?: discDivs.first()
    }

    fun injectCustomFighter(state: GameState, draft: CustomFighterDraft): Pair<GameState, String> {
        val cleanName = draft.name.trim()
        if (cleanName.length < 2) return state to "Enter a fighter name (at least 2 characters)."
        if (draft.totalPointsUsed > CustomFighterDraft.MAX_POINT_POOL) {
            return state to "Attribute pool exceeds ${CustomFighterDraft.MAX_POINT_POOL} pts (${draft.totalPointsUsed} used)."
        }
        val cleanNick = draft.nickname.trim().ifBlank { "The Prospect" }
        val cleanNat = draft.nationality.trim().ifBlank { "USA" }
        val targetDiv = resolveDivisionFor(state, draft.discipline, draft.weightClass)
        val fighterId = DynastyEngine.uid("caf")

        val power = ((draft.striking * 0.65 + draft.clinch * 0.35)).roundToInt().coerceIn(48, 99)
        val speed = ((draft.striking * 0.45 + draft.cardio * 0.35 + (100 - draft.weightCutDifficulty) * 0.20))
            .roundToInt().coerceIn(48, 99)
        val fightIq = ((draft.heart * 0.4 + draft.grappling * 0.3 + draft.striking * 0.3))
            .roundToInt().coerceIn(48, 99)

        val validRivals = draft.rivalIds.filter { rid -> state.roster.any { it.id == rid } }.distinct()
        val isLegend = draft.starPower >= 82 || draft.age >= 30
        val wins = if (isLegend) 14 + (draft.starPower % 7) else 4 + (draft.age - 18).coerceAtLeast(0)
        val losses = if (isLegend) 1 + (draft.age % 3) else 0
        val kos = if (draft.striking >= draft.grappling) (wins * 0.72).roundToInt() else (wins * 0.25).roundToInt()
        val subs = if (draft.grappling > draft.striking) (wins * 0.62).roundToInt() else (wins * 0.12).roundToInt()
        val decs = (wins - kos - subs).coerceAtLeast(0)
        val nextRank = (targetDiv.contenderIds.size + 1).coerceAtMost(15)

        val newFighter = Fighter(
            id = fighterId,
            name = cleanName,
            nickname = cleanNick,
            nationality = cleanNat,
            age = draft.age.coerceIn(18, 42),
            stance = if (draft.striking % 2 == 0) "Orthodox" else "Southpaw",
            styleLabel = draft.archetype.label,
            primaryDiscipline = draft.discipline.name,
            secondaryDiscipline = if (draft.discipline == Discipline.MMA) Discipline.BOXING.name else null,
            divisionId = targetDiv.id,
            weightClass = draft.weightClass,
            status = FighterStatus.ACTIVE.name,
            statusNote = "Custom Fighter Lab Signee",
            ranking = nextRank,
            isChampion = false,
            record = FighterRecord(wins, losses, 0, kos, subs, decs),
            attributes = FighterAttributes(
                striking = draft.striking.coerceIn(30, 99),
                grappling = draft.grappling.coerceIn(30, 99),
                wrestling = draft.wrestling.coerceIn(30, 99),
                clinch = draft.clinch.coerceIn(30, 99),
                power = power,
                speed = speed,
                cardio = draft.cardio.coerceIn(30, 99),
                chin = draft.chin.coerceIn(30, 99),
                heart = draft.heart.coerceIn(30, 99),
                fightIq = fightIq,
                weightCutDifficulty = draft.weightCutDifficulty.coerceIn(10, 95)
            ),
            drawPower = draft.starPower.coerceIn(20, 99),
            morale = 94,
            wear = if (isLegend) 22 else 6,
            streak = wins.coerceAtMost(6),
            campQuality = 86,
            archetype = draft.archetype.label,
            rivals = validRivals
        )

        val updatedRoster = state.roster.map { existing ->
            if (existing.id in validRivals && fighterId !in existing.rivals) {
                existing.copy(rivals = existing.rivals + fighterId)
            } else existing
        } + newFighter

        val updatedDivs = state.divisions.map { div ->
            if (div.id == targetDiv.id) div.copy(contenderIds = (div.contenderIds + fighterId).distinct()) else div
        }

        val showPurse = ((newFighter.overall * 700L + newFighter.starPower * 600L) / 5_000L) * 5_000L
        val starterContract = Contract(
            id = DynastyEngine.uid("ct"),
            fighterId = fighterId,
            discipline = draft.discipline.name,
            fightsRemaining = 4,
            totalFights = 4,
            showPurse = showPurse.coerceAtLeast(20_000L),
            winBonus = showPurse.coerceAtLeast(20_000L),
            ppvPointsPct = if (newFighter.starPower >= 85) 2.0 else 0.0,
            exclusive = true,
            signedWeek = state.promotion.week,
            signingBonus = 0L,
            buyoutClause = showPurse * 3,
            sponsorSplitPct = 70
        )

        val newRivalries = validRivals.mapNotNull { rivalId ->
            val rival = state.roster.firstOrNull { it.id == rivalId } ?: return@mapNotNull null
            Rivalry(
                id = DynastyEngine.uid("riv"),
                fighterAId = fighterId,
                fighterBId = rivalId,
                discipline = draft.discipline.name,
                heat = 86,
                tagline = "Lab Rivalries: '$cleanNick' vs ${rival.name}",
                active = true
            )
        }

        val rivalNames = validRivals.mapNotNull { rid -> state.roster.firstOrNull { it.id == rid }?.name }
        val headline = Headline(
            id = DynastyEngine.uid("hd"),
            week = state.promotion.week,
            category = "SIGNING",
            title = "BLOCKBUSTER SIGNING: $cleanName ('$cleanNick') Joins ${targetDiv.shortName}",
            body = if (rivalNames.isEmpty()) {
                "${draft.archetype.label} (${newFighter.overall} OVR) enters the ${draft.discipline.shortCode} ranks."
            } else {
                "Enters with instant bad blood against ${rivalNames.joinToString()}!"
            },
            discipline = draft.discipline.name
        )

        return state.copy(
            roster = updatedRoster,
            divisions = updatedDivs,
            contracts = state.contracts + starterContract,
            media = state.media.copy(
                rivalries = newRivalries + state.media.rivalries,
                headlines = (listOf(headline) + state.media.headlines).take(30)
            ),
            savedAtMillis = System.currentTimeMillis()
        ) to "Injected $cleanName (${newFighter.overall} OVR) into ${targetDiv.shortName}!"
    }
}
