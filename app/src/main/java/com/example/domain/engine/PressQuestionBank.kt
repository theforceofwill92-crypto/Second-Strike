package com.example.domain.engine

import com.example.domain.model.*

/**
 * Expanded Post-Fight Press Conference Question Bank.
 * 18 distinct context-triggered journalist questions spanning all 8 disciplines,
 * plus missed-weight catchweights, short-notice upsets, and teammate split bonuses.
 * Every question includes 3 distinct commissioner responses (Promoter Hype,
 * Diplomatic / Commission-Safe, Brutal Honesty) shifting morale, hype, sentiment, & commission trust.
 */
object PressQuestionBank {

    data class ContextTemplate(
        val key: String,
        val disciplineTag: String,
        val topicTag: String,
        val journalist: String,
        val outlet: String,
        val promptBuilder: (fighterA: String, fighterB: String, eventTitle: String) -> String,
        val hypeLine: String,
        val diploLine: String,
        val brutalLine: String,
        val hypeDeltas: IntArray,   // morale, hype, sentiment, commission, heat
        val diploDeltas: IntArray,
        val brutalDeltas: IntArray
    )

    val all18Templates: List<ContextTemplate> = listOf(
        // BARE_KNUCKLE (3)
        ContextTemplate(
            "BK_CUT_STOPPAGE", "BARE_KNUCKLE", "0OZ DOCTOR STOPPAGE", "Maya Okonkwo", "RingSide Daily",
            { a, b, _ -> "\"$a split $b wide open with bare knuckles and the doctor stopped it. Should the commission allow tighter eye-check leniency in 0oz bouts?\"" },
            "Blood draws eyeballs! That's the raw DNA of Bare-Knuckle — give them a rematch under lights!",
            "Fighter vision comes first. We back the ringside physician's call 100%.",
            "If you don't want stitches, stay in 10oz pillow-glove boxing.",
            intArrayOf(2, 10, 2, -5, 10), intArrayOf(4, 1, 5, 8, 1), intArrayOf(-6, 7, -3, -6, 9)
        ),
        ContextTemplate(
            "BK_BROKEN_HAND", "BARE_KNUCKLE", "BROKEN HAND LAYOFF", "Tomasz Nowak", "Combat Insider",
            { a, _, _ -> "\"$a may face a 30–90 day broken-hand medical suspension after throwing naked knuckles all night. How do you keep the division moving?\"" },
            "Warriors wear casts like medals! We'll build an interim fire-fight right away.",
            "Medical protocols stay strict until X-rays clear both metacarpals.",
            "That's the tax you pay for throwing blind haymakers at a granite forehead.",
            intArrayOf(1, 8, 2, -2, 6), intArrayOf(6, 0, 5, 7, 0), intArrayOf(-7, 4, -2, -1, 5)
        ),
        ContextTemplate(
            "BK_DIRTY_BOXING", "BARE_KNUCKLE", "COLLAR-TIE WAR", "Chloe Sterling", "PPV Pulse",
            { a, b, _ -> "\"The circular ring stayed locked in dirty-boxing clinch wars between $a and $b. Fans loved the uppercuts — book more clinch brawlers?\"" },
            "Collar-tie carnage is pure PPV gold! We're signing every bare-knuckle shark alive.",
            "We balance technical boxers with inside fighters to keep safety standards sharp.",
            "Half those fighters forgot how to jab — footwork matters even without gloves.",
            intArrayOf(4, 9, 4, -2, 7), intArrayOf(2, 2, 4, 5, 1), intArrayOf(-5, 3, -1, 2, 4)
        ),
        // SUMO (3)
        ContextTemplate(
            "SUMO_KADOBAN", "SUMO", "KADOBAN PRESSURE", "Kenji Takahashi", "Dohyo Wire",
            { a, _, _ -> "\"Ozeki $a sits on kadoban demotion pressure after struggling on the clay. Is the championship rank slipping away?\"" },
            "Pressure makes Yokozuna! Watch them explode out of the tachiai next Basho!",
            "The Banzuke rules are sacred and equal for every rikishi in the division.",
            "If you can't win 8 bouts in 15 days, hand the Ozeki sash back to Sekiwake.",
            intArrayOf(6, 9, 3, 1, 8), intArrayOf(2, 1, 5, 6, 0), intArrayOf(-8, 6, -3, 2, 9)
        ),
        ContextTemplate(
            "SUMO_KETTEI_SEN", "SUMO", "KETTEI-SEN PLAYOFF", "Kenji Takahashi", "Dohyo Wire",
            { a, b, _ -> "\"A deadlocked 15-day Basho leading to a kettei-sen playoff between $a and $b is electric. Should sudden-death Sumo headline a stadium card?\"" },
            "Pack 65,000 fans around the clay dohyo — instant global mega-event!",
            "Traditional Basho calendars govern playoff placement with full council approval.",
            "Nobody should need Day 16 — close the deal in regulation like a real Yokozuna.",
            intArrayOf(5, 11, 6, 0, 10), intArrayOf(3, 3, 6, 6, 1), intArrayOf(-4, 5, -2, 1, 6)
        ),
        ContextTemplate(
            "SUMO_YOKOZUNA_PRESSURE", "SUMO", "MUSUBI-NO-ICHIBAN", "Maya Okonkwo", "RingSide Daily",
            { a, b, _ -> "\"After $a and $b closed out the dohyo in the musubi-no-ichiban slot, is the Yokozuna Deliberation Council watching retirement warnings closely?\"" },
            "The clay never lies — legends shine brightest with their heels on the tawara!",
            "Council reviews follow strict multi-Basho metrics, not one emotional night.",
            "Two straight losing Bashos is embarrassing at the top rung. Retire before the fall.",
            intArrayOf(4, 8, 3, 0, 7), intArrayOf(4, 0, 6, 7, 0), intArrayOf(-9, 6, -4, 3, 8)
        ),
        // COMBAT_SAMBO (2)
        ContextTemplate(
            "SAMBO_JACKET_THROW", "COMBAT_SAMBO", "KURTKA 4-PT THROW", "Tomasz Nowak", "Combat Insider",
            { a, b, _ -> "\"$a launched $b with a monstrous 4-point kurtka jacket throw! Does Combat Sambo deserve a bigger prime-time PPV push?\"" },
            "High-amplitude throws on prime time? We're tripling the Sambo budget tomorrow!",
            "Every discipline earns marquee slots through consistent ratings and clean tests.",
            "Great throw, now let's see if they can fill a 20,000-seat arena without crossover help.",
            intArrayOf(7, 10, 5, 1, 8), intArrayOf(3, 3, 4, 4, 1), intArrayOf(-6, 4, -3, 1, 5)
        ),
        ContextTemplate(
            "SAMBO_MMA_CROSSOVER", "COMBAT_SAMBO", "SAMBO → MMA PIPELINE", "Ariel Vance", "CageWire Live",
            { a, _, _ -> "\"Rumors say $a wants to trade the kurtka jacket for 4oz MMA gloves next quarter. Will you greenlight the Sambo-to-MMA crossover?\"" },
            "Book it immediately! Throw a top-5 MMA contender across from them and watch fireworks!",
            "Athletes can transition once camp testing and commission licensing are complete.",
            "Ditching the jacket exposes weak boxing fast — stay in Sambo if you want easy gold.",
            intArrayOf(6, 12, 5, 0, 12), intArrayOf(3, 3, 5, 6, 2), intArrayOf(-7, 6, -2, 2, 9)
        ),
        // WRESTLING (2)
        ContextTemplate(
            "WRESTLING_TECH_FALL", "WRESTLING", "10-PT TECH FALL", "Ariel Vance", "CageWire Live",
            { a, b, _ -> "\"$a ran a 10-point technical fall clinic over $b in two 3-minute periods. Are elite wrestlers outgrowing the open mat?\"" },
            "Unstoppable mat violence! Give them a killer super-match or an MMA title eliminator!",
            "Freestyle super-matches showcase Olympic-level athleticism cleanly and safely.",
            "If you win 10-0 in three minutes, the matchmaking looked lopsided — demand tougher foes.",
            intArrayOf(6, 9, 4, 1, 7), intArrayOf(4, 2, 5, 6, 0), intArrayOf(-5, 4, -2, 2, 6)
        ),
        ContextTemplate(
            "WRESTLING_CROSSOVER", "WRESTLING", "WRESTLER CROSSOVER", "Chloe Sterling", "PPV Pulse",
            { a, _, _ -> "\"$a teased an immediate 'Transition to MMA' move right on the mic. How fast do you rush Olympic wrestlers into main events?\"" },
            "Day one! World-class wrestling with small gloves is a nightmare for every champion!",
            "We ease crossovers in with proper striking sparring checks and medical oversight.",
            "Wrestlers freeze the first time an elbow lands flush. Start on the prelims.",
            intArrayOf(5, 10, 4, 0, 9), intArrayOf(3, 2, 5, 6, 1), intArrayOf(-7, 5, -2, 2, 7)
        ),
        // GRAPPLING (2)
        ContextTemplate(
            "GRAPPLING_LEG_LOCK", "GRAPPLING", "HEEL HOOK / LEG LOCK", "Maya Okonkwo", "RingSide Daily",
            { a, b, _ -> "\"$a snapped up a lightning leg-lock finish against $b. Are heel hooks getting too dangerous for ligament longevity?\"" },
            "Snap city sells replays! Tap early or take the highlight ride!",
            "Strict referee attentiveness keeps knee-safety thresholds where they belong.",
            "Nobody is forced to eat a heel hook — learn to tap before your ego ruins a career.",
            intArrayOf(3, 9, 2, -4, 8), intArrayOf(5, 2, 5, 7, 0), intArrayOf(-4, 5, 0, 1, 5)
        ),
        ContextTemplate(
            "GRAPPLING_OT_ESCAPE", "GRAPPLING", "OT ESCAPE CLOCK", "Tomasz Nowak", "Combat Insider",
            { a, b, _ -> "\"$a vs $b hit the Submission Grappling overtime escape clock. Do casual fans love the stopwatch drama or demand more aggression?\"" },
            "Sudden-death overtime adrenaline is pure theater — double the bonus pool!",
            "Fastest-escape rules reward precise back defense without reckless fouls.",
            "Ten minutes without a finish puts arenas to sleep. Push forward or lose your spot.",
            intArrayOf(4, 7, 3, 1, 5), intArrayOf(3, 1, 4, 5, 0), intArrayOf(-7, 5, -3, 0, 6)
        ),
        // BOXING & KICKBOXING (2)
        ContextTemplate(
            "BOXING_KNOCKDOWN_RULE", "BOXING", "10-COUNT DRAMA", "Chloe Sterling", "PPV Pulse",
            { a, b, _ -> "\"$a survived a heavy knockdown before storming back under the 10-count rule against $b. Should referees wave bouts faster in boxing?\"" },
            "Heart of a champion! Never rob fans of a Rocky comeback!",
            "Our referees monitor eye contact and stability carefully during every 8-count.",
            "Taking extra punishment just to save pride shaves years off a fighter's chin.",
            intArrayOf(6, 10, 4, -3, 8), intArrayOf(3, 1, 5, 8, 0), intArrayOf(-4, 4, 1, 5, 3)
        ),
        ContextTemplate(
            "KICKBOXING_3KD", "KICKBOXING", "3-KNOCKDOWN RULE", "Ariel Vance", "CageWire Live",
            { a, b, _ -> "\"Under the 8oz 3-knockdown rule, $a blew through $b in explosive standup fashion. Is Kickboxing your highest-ROI TV product right now?\"" },
            "Pure electricity from bell to bell! Expect back-to-back Kickboxing specials!",
            "Balanced multi-discipline programming keeps every broadcast partner thriving.",
            "Three knockdowns means defense was missing — some of these strikers need gym work.",
            intArrayOf(6, 9, 5, 1, 7), intArrayOf(4, 2, 5, 4, 0), intArrayOf(-6, 3, -2, 1, 5)
        ),
        // CARD EVENTS (4)
        ContextTemplate(
            "MISSED_WEIGHT_CATCHWEIGHT", "ALL", "MISSED-WEIGHT CATCHWEIGHT", "Maya Okonkwo", "RingSide Daily",
            { a, _, _ -> "\"Catchweight drama rocked fight week after $a missed the scale. Are 20% purse fines enough, or should repeat offenders be forced up a weight class?\"" },
            "Missed weight sparks instant hatred — fans tune in just to watch them pay!",
            "Commission hydration checks and our Nutrition Lab enforce safer weight cuts.",
            "Missing weight is unprofessional theft. Next time, you're moving up or staying home.",
            intArrayOf(-3, 7, -4, -6, 11), intArrayOf(4, 1, 6, 8, 0), intArrayOf(-6, 5, 2, 5, 6)
        ),
        ContextTemplate(
            "SHORT_NOTICE_UPSET", "ALL", "SHORT-NOTICE UPSET", "Chloe Sterling", "PPV Pulse",
            { a, b, _ -> "\"Short-notice underdog $a shocked $b tonight! Does this rewrite the entire contender queue overnight?\"" },
            "Cinderella chaos! Throw the underdog straight into a title eliminator while the iron is hot!",
            "Rankings respect both tonight's upset and strength-of-schedule metrics.",
            "The favorite got caught overlooking a hungry backup — no excuses, back to the end of the line.",
            intArrayOf(7, 11, 6, 0, 9), intArrayOf(3, 3, 5, 5, 1), intArrayOf(-5, 6, -1, 1, 7)
        ),
        ContextTemplate(
            "TEAMMATE_SPLIT_BONUS", "ALL", "TEAMMATE SPLIT BONUS", "Ariel Vance", "CageWire Live",
            { a, b, _ -> "\"You paid the +50% Teammate Split Bonus to make $a vs $b happen despite shared camp ties. Was disrupting their gym worth the PPV heat?\"" },
            "Every dollar bought pure betrayal theater — the fans got a classic!",
            "Both athletes willingly signed under full compensation and commission oversight.",
            "Loyalty ends where the championship starts. If they won't fight, split the gym.",
            intArrayOf(-2, 11, 1, -1, 14), intArrayOf(5, 2, 4, 5, 2), intArrayOf(-8, 7, -3, 0, 11)
        ),
        ContextTemplate(
            "MMA_TITLE_CONTENDER", "MMA", "TITLE PICTURE", "Tomasz Nowak", "Combat Insider",
            { a, _, ev -> "\"After $ev, $a looks unstoppable in the Octagon. Are you guaranteeing the next MMA title shot tonight or making them fight one more time?\"" },
            "Lock the contract tonight — championship war headlines our next global PPV!",
            "We'll confirm the #1 contender once medical suspensions and schedules clear.",
            "Entitlement doesn't earn belts. Stay active and take the toughest name on deck.",
            intArrayOf(6, 10, 5, 0, 8), intArrayOf(3, 2, 5, 5, 0), intArrayOf(-6, 5, -2, 2, 6)
        )
    )

    fun questionBankCount(): Int = all18Templates.size

    fun coveredDisciplines(): Set<Discipline> = Discipline.entries.filter { d ->
        all18Templates.any { it.disciplineTag == d.name }
    }.toSet()

    fun selectContextualQuestions(state: GameState, session: LiveFightNightSession, count: Int = 4): List<PressQuestion> {
        val bouts = session.simulatedBouts
        val main = bouts.lastOrNull()
        val discsPresent = bouts.map { it.bout.disciplineEnum }.toSet()
        val methodsPresent = bouts.map { it.method }.toSet()

        val scored = all18Templates.map { tpl ->
            var priority = 1
            if (tpl.disciplineTag in discsPresent.map { it.name }) priority += 12
            if (tpl.key == "BK_CUT_STOPPAGE" && FinishMethod.DOCTOR_STOP in methodsPresent) priority += 14
            if (tpl.key == "BK_BROKEN_HAND" && Discipline.BARE_KNUCKLE in discsPresent) priority += 10
            if (tpl.key == "SUMO_KADOBAN" && state.roster.any { it.sumoRank?.kadoban == true }) priority += 14
            if (tpl.key == "SUMO_KETTEI_SEN" && state.tournaments.any { it.isBasho && (it.bashoPlayoffActive || it.bashoYushoTieIds.isNotEmpty()) }) priority += 16
            if (tpl.key == "SUMO_YOKOZUNA_PRESSURE" && state.roster.any { it.sumoRank?.retirementReviewWarning == true }) priority += 14
            if (tpl.key == "SAMBO_JACKET_THROW" && FinishMethod.TOTAL_VICTORY in methodsPresent) priority += 14
            if (tpl.key == "WRESTLING_TECH_FALL" && (FinishMethod.TECH_FALL in methodsPresent || FinishMethod.PINFALL in methodsPresent)) priority += 14
            if (tpl.key == "GRAPPLING_LEG_LOCK" && FinishMethod.SUBMISSION in methodsPresent && Discipline.GRAPPLING in discsPresent) priority += 14
            if (tpl.key == "SHORT_NOTICE_UPSET" && main != null && main.winnerId != null) {
                val winOvr = if (main.winnerId == main.redFighter.id) main.redFighter.overall else main.blueFighter.overall
                val loseOvr = if (main.winnerId == main.redFighter.id) main.blueFighter.overall else main.redFighter.overall
                if (loseOvr - winOvr >= 4) priority += 15
            }
            if (tpl.key == "TEAMMATE_SPLIT_BONUS" && bouts.any { it.redFighter.gymAffiliation.isNotBlank() && it.redFighter.gymAffiliation == it.blueFighter.gymAffiliation }) {
                priority += 18
            }
            if (tpl.key == "MISSED_WEIGHT_CATCHWEIGHT" && state.media.socialFeed.any { it.category == "WEIGH_IN" && it.week == state.promotion.week }) {
                priority += 14
            }
            priority to tpl
        }.sortedByDescending { it.first }

        val picked = scored.take(count.coerceIn(3, 6)).map { it.second }
        return picked.map { tpl ->
            val relevantBout = bouts.firstOrNull { tpl.disciplineTag == "ALL" || it.bout.discipline == tpl.disciplineTag } ?: main
            val fighterA = relevantBout?.winnerName?.ifBlank { relevantBout.redFighter.name } ?: (state.roster.firstOrNull()?.name ?: "The Contender")
            val fighterB = relevantBout?.let { if (it.winnerId == it.redFighter.id) it.blueFighter.name else it.redFighter.name } ?: "the rival"
            toPressQuestion(tpl, fighterA, fighterB, session.event.title, relevantBout?.winnerId)
        }
    }

    fun toPressQuestion(
        tpl: ContextTemplate,
        fighterA: String,
        fighterB: String,
        eventTitle: String,
        relatedFighterId: String? = null
    ): PressQuestion = PressQuestion(
        id = DynastyEngine.uid("pq"),
        journalistName = tpl.journalist,
        outlet = tpl.outlet,
        topicTag = tpl.topicTag,
        questionText = tpl.promptBuilder(fighterA, fighterB, eventTitle),
        relatedFighterId = relatedFighterId,
        disciplineTag = tpl.disciplineTag,
        options = listOf(
            buildOption("PROMOTER_HYPE", "Promoter Hype", tpl.hypeLine, tpl.hypeDeltas, "Fans erupted! Hype surged."),
            buildOption("DIPLOMATIC", "Diplomatic / Safe", tpl.diploLine, tpl.diploDeltas, "Commission & sponsors backed your poise."),
            buildOption("BRUTAL_HONESTY", "Brutal Honesty", tpl.brutalLine, tpl.brutalDeltas, "Viral soundbite shook the locker room.")
        )
    )

    private fun buildOption(tone: String, label: String, text: String, d: IntArray, summary: String): PressOption =
        PressOption(
            id = DynastyEngine.uid("po"),
            tone = tone,
            toneLabel = label,
            responseText = text,
            moraleDelta = d[0],
            hypeDelta = d[1],
            sentimentDelta = d[2],
            commissionDelta = d[3],
            rivalryHeatDelta = d[4],
            outcomeSummary = "$summary (Hype ${fmt(d[1])}, Comm ${fmt(d[3])}, Mor ${fmt(d[0])})"
        )

    private fun fmt(v: Int) = if (v > 0) "+$v" else v.toString()
}
