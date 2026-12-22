package com.example.domain.engine

import com.example.domain.model.*
import kotlin.random.Random

object MediaHubEngine {

    private val journalists = listOf(
        Triple("Ariel Vance", "CageWire Live", "@ArielVanceMMA"),
        Triple("Maya Okonkwo", "RingSide Daily", "@MayaRingside"),
        Triple("Tomasz Nowak", "Combat Insider", "@NowakCombat"),
        Triple("Chloe Sterling", "PPV Pulse", "@SterlingPPV")
    )

    fun ensureSeededFeed(state: GameState): GameState {
        if (state.media.socialFeed.isNotEmpty()) return state
        val seeded = mutableListOf<SocialPost>()
        val champs = state.roster.filter { it.isChampion }
        val topRiv = state.media.rivalries.sortedByDescending { it.heat }.take(2)
        val wk = state.promotion.week

        // Dynamic callout posts from rivals
        topRiv.forEachIndexed { idx, riv ->
            val a = state.roster.firstOrNull { it.id == riv.fighterAId }
            val b = state.roster.firstOrNull { it.id == riv.fighterBId }
            if (a != null && b != null) {
                val handleA = "@${a.name.replace(" ", "").replace("'", "").replace("’", "")}"
                val handleB = "@${b.name.replace(" ", "").replace("'", "").replace("’", "")}"
                seeded += SocialPost(
                    id = DynastyEngine.uid("soc"),
                    handle = handleA,
                    displayName = a.name,
                    verified = true,
                    timestampLabel = "${idx * 2 + 1}h ago",
                    category = "CALLOUT",
                    body = "Stop ducking me $handleB. Sign the contract, step into the ${a.disciplineEnum.arenaType}, and settle this before the fans lose patience. #CombatDynasty",
                    likes = 14_200 + riv.heat * 310,
                    reposts = 3_100 + riv.heat * 95,
                    week = wk,
                    relatedFighterId = a.id,
                    taggedFighterId = b.id,
                    isCallout = true,
                    rivalryHeat = riv.heat
                )
            }
        }

        // Cross-discipline champion buzz
        if (champs.size >= 2) {
            val c1 = champs[0]
            val c2 = champs[1]
            seeded += SocialPost(
                id = DynastyEngine.uid("soc"),
                handle = "@CageWireLive",
                displayName = "CageWire Live",
                verified = true,
                timestampLabel = "4h ago",
                category = "FINISH",
                body = "Sources tell us fans are demanding a ${c1.disciplineEnum.shortCode} vs ${c2.disciplineEnum.shortCode} super-fight: ${c1.name} vs ${c2.name}. Does the commissioner pull the trigger?",
                likes = 48_900,
                reposts = 11_400,
                week = wk,
                relatedFighterId = c1.id,
                taggedFighterId = c2.id,
                isCallout = true,
                rivalryHeat = 88
            )
        }

        // Weigh-in & Commission buzz
        val hardCut = state.roster.maxByOrNull { it.attributes.weightCutDifficulty }
        if (hardCut != null) {
            seeded += SocialPost(
                id = DynastyEngine.uid("soc"),
                handle = "@DrMMAWatch",
                displayName = "Commission Beat",
                verified = true,
                timestampLabel = "6h ago",
                category = "WEIGH_IN",
                body = "Word from camp: ${hardCut.name}'s cut difficulty is trending red (${hardCut.attributes.weightCutDifficulty}%). Athletic commission monitors will be watching Friday morning scales closely.",
                likes = 9_650,
                reposts = 1_840,
                week = wk,
                relatedFighterId = hardCut.id
            )
        }

        seeded += SocialPost(
            id = DynastyEngine.uid("soc"),
            handle = "@PPVPulse",
            displayName = "PPV Pulse",
            verified = true,
            timestampLabel = "9h ago",
            category = "PRESS",
            body = "${state.promotion.name} social sentiment is holding at ${state.media.socialSentiment}% heading into Week $wk. Stacked cards are moving serious needle.",
            likes = 6_420,
            reposts = 890,
            week = wk
        )

        return state.copy(media = state.media.copy(socialFeed = seeded))
    }

    fun generatePostsForEvent(state: GameState, session: LiveFightNightSession): List<SocialPost> {
        val wk = state.promotion.week
        val posts = mutableListOf<SocialPost>()
        val bouts = session.simulatedBouts
        val topFinish = bouts
            .filter { it.method in listOf(FinishMethod.KO, FinishMethod.TKO, FinishMethod.SUBMISSION, FinishMethod.DOCTOR_STOP) }
            .maxByOrNull { it.excitementScore }
        if (topFinish != null) {
            posts += SocialPost(
                id = DynastyEngine.uid("soc"),
                handle = "@CageWireLive",
                displayName = "CageWire Live",
                verified = true,
                timestampLabel = "Just now",
                category = "FINISH",
                body = "UNBELIEVABLE! ${topFinish.winnerName} stops the fight via ${topFinish.method.label} in Round ${topFinish.finishRound} (${topFinish.finishClock}) at ${session.event.title}! Arena went NUCLEAR!",
                likes = 54_000 + topFinish.excitementScore * 450,
                reposts = 16_200 + topFinish.excitementScore * 120,
                week = wk,
                relatedFighterId = topFinish.winnerId
            )
        }

        val splitDec = bouts.firstOrNull { it.method in listOf(FinishMethod.SPLIT_DEC, FinishMethod.MAJORITY_DEC) }
        if (splitDec != null) {
            posts += SocialPost(
                id = DynastyEngine.uid("soc"),
                handle = "@NowakCombat",
                displayName = "Tomasz Nowak",
                verified = true,
                timestampLabel = "2m ago",
                category = "DECISION",
                body = "ROBBERY TALK? ${splitDec.winnerName} edges a razor-close ${splitDec.method.label} (${splitDec.scorecardStrings.joinToString(" / ")}). Half of fight social media is screaming for an immediate rematch!",
                likes = 38_700,
                reposts = 9_450,
                week = wk,
                relatedFighterId = splitDec.winnerId,
                taggedFighterId = if (splitDec.winnerId == splitDec.redFighter.id) splitDec.blueFighter.id else splitDec.redFighter.id
            )
        }

        val main = bouts.lastOrNull()
        val winner = main?.let { m -> state.roster.firstOrNull { it.id == m.winnerId } }
        if (winner != null) {
            val rivalId = winner.rivals.firstOrNull()
            val rival = state.roster.firstOrNull { it.id == rivalId }
                ?: state.roster.firstOrNull { it.id != winner.id && it.isChampion && it.weightClass == winner.weightClass }
            if (rival != null) {
                val rHandle = "@${rival.name.replace(" ", "").replace("'", "").replace("’", "")}"
                posts += SocialPost(
                    id = DynastyEngine.uid("soc"),
                    handle = "@${winner.name.replace(" ", "").replace("'", "").replace("’", "")}",
                    displayName = winner.name,
                    verified = true,
                    timestampLabel = "5m ago",
                    category = "CALLOUT",
                    body = "Just handled business at ${session.event.title}. Now give me $rHandle next — ${winner.disciplineEnum.shortCode} or crossover rules, I don't care. Send the bout agreement!",
                    likes = 44_300,
                    reposts = 12_800,
                    week = wk,
                    relatedFighterId = winner.id,
                    taggedFighterId = rival.id,
                    isCallout = true,
                    rivalryHeat = 91
                )
            }
        }
        return posts
    }

    fun postWeighInMiss(state: GameState, fighterName: String, fighterId: String?, lbsOver: Double): GameState {
        val post = SocialPost(
            id = DynastyEngine.uid("soc"),
            handle = "@ScaleWatchMMA",
            displayName = "Scale Watch Official",
            verified = true,
            timestampLabel = "Just now",
            category = "WEIGH_IN",
            body = "SCALE DRAMA: $fighterName missed championship weight by ${String.format("%.1f", lbsOver)} lbs! Purse fines and title eligibility now on the commissioner's desk.",
            likes = 27_400,
            reposts = 8_910,
            week = state.promotion.week,
            relatedFighterId = fighterId
        )
        return state.copy(media = state.media.copy(socialFeed = (listOf(post) + state.media.socialFeed).take(40)))
    }

    fun postDrugFailure(state: GameState, fighterName: String, fighterId: String?, source: String): GameState {
        val post = SocialPost(
            id = DynastyEngine.uid("soc"),
            handle = "@CommissionAlert",
            displayName = "Athletic Commission Wire",
            verified = true,
            timestampLabel = "Just now",
            category = "PED_TEST",
            body = "BREAKING: $fighterName flagged on $source PED panel. Formal disciplinary hearing pending — sponsors and fans awaiting the commissioner's ruling.",
            likes = 61_200,
            reposts = 22_400,
            week = state.promotion.week,
            relatedFighterId = fighterId
        )
        return state.copy(
            media = state.media.copy(
                socialSentiment = (state.media.socialSentiment - 4).coerceIn(15, 100),
                socialFeed = (listOf(post) + state.media.socialFeed).take(40)
            )
        )
    }

    fun sparkRandomCallout(state: GameState, seed: Long = System.currentTimeMillis()): Pair<GameState, String> {
        val rng = Random(seed)
        val active = state.roster.filter { it.statusEnum == FighterStatus.ACTIVE && it.starPower >= 65 }
        val caller = active.sortedByDescending { it.starPower }.take(14).randomOrNull(rng)
            ?: return state to "Not enough active stars to spark a callout."
        val target = caller.rivals.firstNotNullOfOrNull { rid -> active.firstOrNull { it.id == rid } }
            ?: active.firstOrNull { it.id != caller.id && (it.isChampion || it.primaryDiscipline != caller.primaryDiscipline) }
            ?: return state to "No valid rival target found."

        val cHandle = "@${caller.name.replace(" ", "").replace("'", "").replace("’", "")}"
        val tHandle = "@${target.name.replace(" ", "").replace("'", "").replace("’", "")}"
        val lines = listOf(
            "Everyone knows $tHandle doesn't want smoke with a real ${caller.archetype}. Book it for the next PPV!",
            "Cross-discipline super-fight? $tHandle keeps talking from the sidelines. Let's settle it in prime time.",
            "Give the fans what they actually paid for: ${caller.name} vs $tHandle. Zero excuses."
        )
        val existingRiv = state.media.rivalries.firstOrNull {
            (it.fighterAId == caller.id && it.fighterBId == target.id) || (it.fighterAId == target.id && it.fighterBId == caller.id)
        }
        val newHeat = ((existingRiv?.heat ?: 74) + 8).coerceIn(60, 100)
        val updatedRivs = if (existingRiv != null) {
            state.media.rivalries.map { if (it.id == existingRiv.id) it.copy(heat = newHeat) else it }
        } else {
            listOf(
                Rivalry(
                    DynastyEngine.uid("riv"), caller.id, target.id, caller.primaryDiscipline, newHeat,
                    "Viral Callout: ${caller.name} targets ${target.name}", true
                )
            ) + state.media.rivalries
        }
        val post = SocialPost(
            id = DynastyEngine.uid("soc"),
            handle = cHandle,
            displayName = caller.name,
            verified = true,
            timestampLabel = "Just now",
            category = "CALLOUT",
            body = lines.random(rng),
            likes = rng.nextInt(18_000, 62_000),
            reposts = rng.nextInt(4_200, 16_000),
            week = state.promotion.week,
            relatedFighterId = caller.id,
            taggedFighterId = target.id,
            isCallout = true,
            rivalryHeat = newHeat
        )
        val updated = state.copy(
            media = state.media.copy(
                rivalries = updatedRivs.take(15),
                socialFeed = (listOf(post) + state.media.socialFeed).take(40),
                socialSentiment = (state.media.socialSentiment + 2).coerceIn(10, 100),
                hypeMultiplier = (state.media.hypeMultiplier + 0.02).coerceAtMost(1.85)
            ),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to "${caller.name} called out ${target.name}! (Feud Heat $newHeat%)"
    }

    fun toggleLikePost(state: GameState, postId: String): GameState {
        val updatedFeed = state.media.socialFeed.map { post ->
            if (post.id == postId) {
                val nowLiked = !post.userLiked
                post.copy(userLiked = nowLiked, likes = post.likes + if (nowLiked) 1 else -1)
            } else post
        }
        return state.copy(media = state.media.copy(socialFeed = updatedFeed))
    }

    fun topRivalries(state: GameState): List<Rivalry> =
        state.media.rivalries.filter { it.active }.sortedByDescending { it.heat }.take(5)

    fun buildPressConference(state: GameState, session: LiveFightNightSession): PressConferenceSession {
        val bouts = session.simulatedBouts
        val main = bouts.lastOrNull()
        val split = bouts.firstOrNull { it.method in listOf(FinishMethod.SPLIT_DEC, FinishMethod.MAJORITY_DEC) } ?: main
        val loser = main?.let { m -> if (m.winnerId == m.redFighter.id) m.blueFighter else m.redFighter }
        val winner = main?.let { m -> if (m.winnerId == m.redFighter.id) m.redFighter else m.blueFighter }
        val crossStar = state.roster.firstOrNull { it.id != winner?.id && it.isChampion && it.primaryDiscipline != winner?.primaryDiscipline }

        val q1 = PressQuestion(
            id = DynastyEngine.uid("pq"),
            journalistName = journalists[0].first,
            outlet = journalists[0].second,
            topicTag = if (split?.method in listOf(FinishMethod.SPLIT_DEC, FinishMethod.MAJORITY_DEC)) "CONTROVERSIAL DECISION" else "REMATCH DEMAND",
            questionText = if (split != null && split.method in listOf(FinishMethod.SPLIT_DEC, FinishMethod.MAJORITY_DEC)) {
                "\"Fans online are furious after ${split.winnerName}'s ${split.method.label}. Are you booking an immediate rematch?\""
            } else {
                "\"After tonight's fireworks at ${session.event.title}, does the co-main or main event deserve an instant run-back?\""
            },
            relatedFighterId = split?.winnerId,
            options = listOf(
                PressOption(DynastyEngine.uid("po"), "PROMOTER_HYPE", "Promoter Hype", "Run it back — double the stakes, headline the next PPV!", -1, 10, 4, 10, "Fans erupted! Next card PPV hype surged +10."),
                PressOption(DynastyEngine.uid("po"), "DIPLOMATIC", "Diplomatic / Safe", "We respect the judges' cards and will review footage with the commission.", 3, 2, 5, 2, "Commission praised your restraint (+5 Sentiment, +3 Morale)."),
                PressOption(DynastyEngine.uid("po"), "BRUTAL_HONESTY", "Brutal Honesty", "Never leave it in the judges' hands. Both fighters need to chase finishes.", -4, 6, 1, 8, "Clip went viral! Tough quote spiked hype +6 but ruffled morale.")
            )
        )

        val q2 = PressQuestion(
            id = DynastyEngine.uid("pq"),
            journalistName = journalists[1].first,
            outlet = journalists[1].second,
            topicTag = "CAREER FUTURE",
            questionText = if (loser != null) {
                "\"${loser.name} (age ${loser.age}) took heavy damage tonight. Should they step away and consider retirement?\""
            } else {
                "\"Several veterans looked a step slower tonight. How aggressively will you cycle younger prospects into main cards?\""
            },
            relatedFighterId = loser?.id,
            options = listOf(
                PressOption(DynastyEngine.uid("po"), "PROMOTER_HYPE", "Promoter Hype", "Legends never quit early — one more marquee redemption bout awaits!", 6, 6, 2, 4, "Locker room loved the loyalty (+6 Morale, +6 Hype)."),
                PressOption(DynastyEngine.uid("po"), "DIPLOMATIC", "Diplomatic / Safe", "Health comes first. We'll sit down privately after medical clearances.", 5, 0, 7, 0, "Classy answer won over media & sponsors (+7 Sentiment)."),
                PressOption(DynastyEngine.uid("po"), "BRUTAL_HONESTY", "Brutal Honesty", "The tape doesn't lie — it might be time to pass the torch to the Feeder Series kids.", -8, 4, -2, 6, "Shocking soundbite rattled veterans (-8 Morale, +4 Buzz).")
            )
        )

        val q3 = PressQuestion(
            id = DynastyEngine.uid("pq"),
            journalistName = journalists[3].first,
            outlet = journalists[3].second,
            topicTag = "SUPER-FIGHT CALLOUT",
            questionText = if (winner != null && crossStar != null) {
                "\"${winner.name} just sparked massive buzz calling out ${crossStar.disciplineEnum.shortCode} champ ${crossStar.name}. Will you book that crossover super-fight?\""
            } else {
                "\"Are you ready to open the checkbook for a cross-discipline champion vs champion super-fight next quarter?\""
            },
            relatedFighterId = winner?.id,
            options = listOf(
                PressOption(DynastyEngine.uid("po"), "PROMOTER_HYPE", "Promoter Hype", "CONSIDER IT DONE. Biggest crossover fight in combat sports history!", 5, 12, 6, 14, "Internet broke! Massive +12 Hype & +14 Rivalry Heat."),
                PressOption(DynastyEngine.uid("po"), "DIPLOMATIC", "Diplomatic / Safe", "If the commission approves a fair ruleset and split, our door is open.", 2, 4, 4, 4, "Measured tease kept negotiations healthy (+4 Hype, +4 Sentiment)."),
                PressOption(DynastyEngine.uid("po"), "BRUTAL_HONESTY", "Brutal Honesty", "Gimmick fights sell tickets, but real contenders earn the belt in their own lane.", -3, -2, 3, -4, "Purists nodded while casual fans groaned (-2 Hype, +3 Sentiment).")
            )
        )

        return PressConferenceSession(
            id = DynastyEngine.uid("pc"),
            eventTitle = session.event.title,
            week = state.promotion.week,
            questions = listOf(q1, q2, q3)
        )
    }

    fun answerPressQuestion(
        state: GameState,
        session: PressConferenceSession,
        option: PressOption
    ): Pair<GameState, PressConferenceSession> {
        val currentQ = session.questions.getOrNull(session.currentIndex) ?: return state to session
        val nextEvents = state.events.mapIndexed { idx, ev ->
            val firstUpcomingIdx = state.events.indexOfFirst { !it.completed }
            if (idx == firstUpcomingIdx) ev.copy(hype = (ev.hype + option.hypeDelta).coerceIn(25, 100)) else ev
        }
        val nextRoster = state.roster.map { f ->
            if (currentQ.relatedFighterId == null || f.id == currentQ.relatedFighterId) {
                f.copy(morale = (f.morale + option.moraleDelta).coerceIn(15, 100))
            } else f
        }
        val nextRivalries = if (option.rivalryHeatDelta != 0 && state.media.rivalries.isNotEmpty()) {
            state.media.rivalries.mapIndexed { idx, riv ->
                if (idx == 0) riv.copy(heat = (riv.heat + option.rivalryHeatDelta).coerceIn(10, 100)) else riv
            }
        } else state.media.rivalries

        val quotePost = SocialPost(
            id = DynastyEngine.uid("soc"),
            handle = "@${state.promotion.name.replace(" ", "")}",
            displayName = "${state.promotion.name} Presser",
            verified = true,
            timestampLabel = "Just now",
            category = "PRESS",
            body = "POST-FIGHT (${option.toneLabel.uppercase()}): \"${option.responseText}\"",
            likes = (12_000 + option.hypeDelta * 2_400 + option.sentimentDelta * 900).coerceAtLeast(4_000),
            reposts = (2_500 + option.hypeDelta * 620).coerceAtLeast(800),
            week = state.promotion.week,
            relatedFighterId = currentQ.relatedFighterId
        )

        val updatedState = state.copy(
            events = nextEvents,
            roster = nextRoster,
            media = state.media.copy(
                socialSentiment = (state.media.socialSentiment + option.sentimentDelta).coerceIn(10, 100),
                hypeMultiplier = (state.media.hypeMultiplier + option.hypeDelta * 0.008).coerceIn(0.8, 1.9),
                rivalries = nextRivalries,
                socialFeed = (listOf(quotePost) + state.media.socialFeed).take(40)
            ),
            savedAtMillis = System.currentTimeMillis()
        )

        val updatedQuestions = session.questions.mapIndexed { i, q ->
            if (i == session.currentIndex) q.copy(answeredOptionId = option.id) else q
        }
        val nextIdx = session.currentIndex + 1
        val updatedSession = session.copy(
            questions = updatedQuestions,
            currentIndex = nextIdx.coerceAtMost(session.questions.lastIndex),
            completed = nextIdx >= session.questions.size,
            totalHypeDelta = session.totalHypeDelta + option.hypeDelta,
            totalSentimentDelta = session.totalSentimentDelta + option.sentimentDelta,
            totalMoraleDelta = session.totalMoraleDelta + option.moraleDelta,
            lastOutcomeNote = option.outcomeSummary
        )
        return updatedState to updatedSession
    }
}
