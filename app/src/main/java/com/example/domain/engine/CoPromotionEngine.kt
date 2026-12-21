package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.roundToInt

data class RivalChampionPreset(
    val id: String,
    val name: String,
    val nickname: String,
    val promotion: String,
    val discipline: Discipline,
    val weightClass: String,
    val archetype: Archetype,
    val nationality: String,
    val age: Int,
    val record: FighterRecord,
    val striking: Int,
    val grappling: Int,
    val wrestling: Int,
    val clinch: Int,
    val cardio: Int,
    val chin: Int,
    val heart: Int,
    val starPower: Int,
    val minAcceptableSplitForUs: Int,
    val preferredRuleset: CoPromoRuleset
)

data class NeutralVenueOption(
    val id: String,
    val label: String,
    val city: String,
    val venue: String,
    val capacity: Int,
    val siteFee: Long
)

data class CoPromoAcceptance(
    val score: Int, // 0..100
    val accepted: Boolean,
    val statusText: String
)

object CoPromotionEngine {

    const val CO_PROMO_BUYRATE_MULTIPLIER = 1.45 // +45% PPV Buyrate boost

    val rivalChampions: List<RivalChampionPreset> = listOf(
        RivalChampionPreset(
            id = "rival_box_hw_tyson",
            name = "Anthony Thorne",
            nickname = "The British Cannon",
            promotion = "Iron Ring Boxing",
            discipline = Discipline.BOXING,
            weightClass = "Heavyweight",
            archetype = Archetype.KNOCKOUT_ARTIST,
            nationality = "UK",
            age = 31,
            record = FighterRecord(30, 1, 0, 27, 0, 3),
            striking = 96, grappling = 46, wrestling = 48, clinch = 80,
            cardio = 85, chin = 88, heart = 92, starPower = 96,
            minAcceptableSplitForUs = 60,
            preferredRuleset = CoPromoRuleset.STANDARD_BOXING
        ),
        RivalChampionPreset(
            id = "rival_mma_hw_kane",
            name = "Dante Kowalski",
            nickname = "Iron Titan",
            promotion = "Titan Cage FC",
            discipline = Discipline.MMA,
            weightClass = "Heavyweight",
            archetype = Archetype.DAGESTANI_WRESTLER,
            nationality = "Poland",
            age = 29,
            record = FighterRecord(21, 0, 0, 12, 6, 3),
            striking = 84, grappling = 92, wrestling = 95, clinch = 90,
            cardio = 88, chin = 91, heart = 93, starPower = 90,
            minAcceptableSplitForUs = 62,
            preferredRuleset = CoPromoRuleset.STANDARD_MMA
        ),
        RivalChampionPreset(
            id = "rival_kb_mw_riko",
            name = "Riko Vermeer",
            nickname = "Dutch Thunder",
            promotion = "Zenith Strike GP",
            discipline = Discipline.KICKBOXING,
            weightClass = "Middleweight",
            archetype = Archetype.DUTCH_KICKBOXER,
            nationality = "Netherlands",
            age = 28,
            record = FighterRecord(38, 3, 0, 26, 0, 12),
            striking = 95, grappling = 52, wrestling = 55, clinch = 91,
            cardio = 93, chin = 87, heart = 92, starPower = 89,
            minAcceptableSplitForUs = 65,
            preferredRuleset = CoPromoRuleset.HYBRID_4OZ_BOXING
        ),
        RivalChampionPreset(
            id = "rival_box_lw_javier",
            name = "Javier Morales",
            nickname = "El Relámpago",
            promotion = "Crown Ring Promotions",
            discipline = Discipline.BOXING,
            weightClass = "Lightweight",
            archetype = Archetype.COUNTER_STRIKER,
            nationality = "Mexico",
            age = 27,
            record = FighterRecord(26, 0, 0, 20, 0, 6),
            striking = 95, grappling = 44, wrestling = 45, clinch = 74,
            cardio = 94, chin = 90, heart = 94, starPower = 93,
            minAcceptableSplitForUs = 60,
            preferredRuleset = CoPromoRuleset.STANDARD_BOXING
        )
    )

    val neutralVenues: List<NeutralVenueOption> = listOf(
        NeutralVenueOption("vegas_neutral", "Las Vegas Neutral Mega", "Las Vegas, NV", "Allegiant Sphere", 32_000, 650_000L),
        NeutralVenueOption("tokyo_neutral", "Tokyo Crossover Dome", "Tokyo, JP", "Saitama Dome", 38_000, 850_000L),
        NeutralVenueOption("london_neutral", "London Wembley Super-Show", "London, UK", "Wembley Stadium", 68_000, 1_200_000L),
        NeutralVenueOption("riyadh_neutral", "Riyadh Sovereign Arena", "Riyadh, SA", "Kingdom Arena", 26_000, 1_500_000L)
    )

    fun evaluateDealAcceptance(
        ourPpvSplitPct: Int,
        ruleset: CoPromoRuleset,
        venue: NeutralVenueOption,
        ourFighter: Fighter,
        rival: RivalChampionPreset
    ): CoPromoAcceptance {
        var score = 62
        // More generous split to rival boosts acceptance dramatically
        score += when {
            ourPpvSplitPct <= 50 -> 26
            ourPpvSplitPct <= 55 -> 18
            ourPpvSplitPct <= 60 -> 8
            ourPpvSplitPct <= 65 -> -6
            else -> -18
        }
        // Ruleset compromise check
        score += when {
            ruleset == rival.preferredRuleset -> 18
            ruleset == CoPromoRuleset.HYBRID_4OZ_BOXING -> 10
            else -> -10
        }
        // Neutral venue site fee appeal
        score += when {
            venue.siteFee >= 1_200_000L -> 12
            venue.siteFee >= 850_000L -> 6
            else -> 0
        }
        // Star power leverage from our fighter
        score += ((ourFighter.starPower - rival.starPower) * 0.45).roundToInt()

        val clamped = score.coerceIn(10, 99)
        val accepted = clamped >= 60
        val text = when {
            clamped >= 85 -> "${rival.promotion} enthusiastically approves — contract ready!"
            clamped >= 60 -> "${rival.promotion} accepts compromise terms (+45% PPV buyrate locked)."
            ourPpvSplitPct > 62 -> "Split too greedy (${ourPpvSplitPct}/${100 - ourPpvSplitPct}) — offer closer to 50/50."
            ruleset != rival.preferredRuleset -> "Try Hybrid 4oz-Glove Boxing or ${rival.preferredRuleset.label} to close."
            else -> "Upgrade neutral venue fee to reach 60% acceptance."
        }
        return CoPromoAcceptance(clamped, accepted, text)
    }

    fun signCoPromotionDeal(
        state: GameState,
        ourFighterId: String,
        rivalPreset: RivalChampionPreset,
        ourPpvSplitPct: Int,
        ruleset: CoPromoRuleset,
        venue: NeutralVenueOption
    ): Pair<GameState, String> {
        val ourFighter = state.roster.firstOrNull { it.id == ourFighterId }
            ?: return state to "Select one of your active fighters first."
        val acceptance = evaluateDealAcceptance(ourPpvSplitPct, ruleset, venue, ourFighter, rivalPreset)
        if (!acceptance.accepted) return state to acceptance.statusText

        val split = ourPpvSplitPct.coerceIn(50, 70)
        val guestId = rivalPreset.id
        val guestDiv = CustomFighterLabEngine.resolveDivisionFor(state, ruleset.discipline, rivalPreset.weightClass)

        val updatedRoster = if (state.roster.any { it.id == guestId }) {
            state.roster.map {
                if (it.id == guestId) it.copy(
                    status = FighterStatus.ACTIVE.name,
                    recoveryWeeks = 0,
                    medicalSuspensionDays = 0,
                    drugSuspensionMonths = 0,
                    rivals = (it.rivals + ourFighterId).distinct()
                ) else if (it.id == ourFighterId) {
                    it.copy(rivals = (it.rivals + guestId).distinct())
                } else it
            }
        } else {
            val guest = Fighter(
                id = guestId,
                name = rivalPreset.name,
                nickname = rivalPreset.nickname,
                nationality = rivalPreset.nationality,
                age = rivalPreset.age,
                stance = "Orthodox",
                styleLabel = "${rivalPreset.promotion} Champ",
                primaryDiscipline = rivalPreset.discipline.name,
                secondaryDiscipline = ruleset.discipline.name,
                divisionId = guestDiv.id,
                weightClass = rivalPreset.weightClass,
                status = FighterStatus.ACTIVE.name,
                statusNote = "One-Off Co-Promo • ${rivalPreset.promotion}",
                ranking = 1,
                isChampion = false,
                record = rivalPreset.record,
                attributes = FighterAttributes(
                    striking = rivalPreset.striking,
                    grappling = rivalPreset.grappling,
                    wrestling = rivalPreset.wrestling,
                    clinch = rivalPreset.clinch,
                    power = (rivalPreset.striking * 0.92).roundToInt(),
                    speed = (rivalPreset.cardio * 0.90).roundToInt(),
                    cardio = rivalPreset.cardio,
                    chin = rivalPreset.chin,
                    heart = rivalPreset.heart,
                    fightIq = 88,
                    weightCutDifficulty = 32
                ),
                drawPower = rivalPreset.starPower,
                morale = 92,
                wear = 10,
                streak = 6,
                campQuality = 90,
                archetype = rivalPreset.archetype.label,
                rivals = listOf(ourFighterId)
            )
            state.roster.map {
                if (it.id == ourFighterId) it.copy(rivals = (it.rivals + guestId).distinct()) else it
            } + guest
        }

        val superBout = Bout(
            id = DynastyEngine.uid("bt"),
            divisionId = guestDiv.id,
            discipline = ruleset.discipline.name,
            redFighterId = ourFighterId,
            blueFighterId = guestId,
            slot = BoutSlot.MAIN_EVENT.name,
            isTitleFight = false,
            rounds = if (ruleset == CoPromoRuleset.STANDARD_MMA) 5 else 10,
            roundMinutes = if (ruleset == CoPromoRuleset.STANDARD_MMA) 5 else 3,
            purseBonus = 250_000L
        )

        val eventId = DynastyEngine.uid("ev_co")
        val coEvent = FightEvent(
            id = eventId,
            title = "SUMMIT: ${ourFighter.name.substringAfterLast(' ').uppercase()} vs ${rivalPreset.name.substringAfterLast(' ').uppercase()}",
            subtitle = "Co-Promoted w/ ${rivalPreset.promotion} • ${ruleset.label}",
            discipline = ruleset.discipline.name,
            week = state.promotion.week + 2,
            venue = venue.venue,
            city = venue.city,
            arenaCapacity = venue.capacity,
            broadcastTier = state.promotion.broadcastTier,
            hype = 94,
            marketingSpend = 150_000L,
            completed = false,
            bouts = listOf(superBout),
            eventType = EventType.PPV_MEGA_CARD.name,
            siteFee = venue.siteFee,
            isMixedRules = true,
            isCoPromoted = true,
            coPromoPartner = rivalPreset.promotion,
            ppvSplitPct = split,
            coPromoRuleset = ruleset.label,
            coPromoBuyrateMultiplier = CO_PROMO_BUYRATE_MULTIPLIER
        )

        val rivalry = Rivalry(
            id = DynastyEngine.uid("riv"),
            fighterAId = ourFighterId,
            fighterBId = guestId,
            discipline = ruleset.discipline.name,
            heat = 95,
            tagline = "CROSSOVER: ${state.promotion.name} vs ${rivalPreset.promotion}",
            active = true
        )
        val headline = Headline(
            id = DynastyEngine.uid("hd"),
            week = state.promotion.week,
            category = "CO-PROMO",
            title = "HISTORIC SUMMIT SIGNED: ${ourFighter.name} vs ${rivalPreset.name}",
            body = "${ruleset.label} in ${venue.city} • PPV split $split/${100 - split} • +45% PPV buyrate surge confirmed!",
            discipline = ruleset.discipline.name
        )

        val updated = state.copy(
            roster = updatedRoster,
            events = state.events + coEvent,
            media = state.media.copy(
                rivalries = listOf(rivalry) + state.media.rivalries,
                headlines = (listOf(headline) + state.media.headlines).take(30),
                hypeMultiplier = (state.media.hypeMultiplier + 0.08).coerceAtMost(1.85)
            ),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to "Signed Co-Promo Super-Fight! (+45% PPV Buyrate • $split/${100 - split} split)"
    }
}
