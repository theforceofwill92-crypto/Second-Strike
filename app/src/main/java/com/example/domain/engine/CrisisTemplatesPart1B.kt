package com.example.domain.engine

import com.example.domain.model.*

internal object CrisisTemplatesPart1B {

    fun build(
        week: Int,
        a: Fighter,
        b: Fighter,
        event: FightEvent?
    ): List<Crisis> = listOf(
        // 7. CROSSOVER BOXING CALLOUT — Heavyweight Ring Crash
        Crisis(
            id = "cr_cross_ring_${week}",
            week = week,
            title = "Crossover Callout: Boxing Champ Crashes the Cage",
            description = "Unannounced in ringside VIP, an undefeated boxing champion steps past security right after the lights drop, grabs a mic, and challenges ${a.name} to a $20M crossover spectacle next quarter.",
            severity = CrisisSeverity.HIGH.name,
            category = "CROSSOVER",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "CENTER ARENA • VIP MIC",
            dialogue = listOf(
                "BOXING CHAMPION: \"Four-ounce gloves, ten-ounce gloves — pick your poison! Tell ${a.name} to stop ducking a real payday!\"",
                "${a.name}: \"You wouldn't survive ninety seconds inside my ruleset. Step past the ropes and find out right now!\"",
                "NETWORK EVP: \"Twitter just crashed. If we lean in, this crossover breaks every combat sports buy-rate on earth.\"",
                "COMMISSIONER LIAISON: \"Cross-sanctioning takes paperwork — do not promise a bout you aren't licensed to regulate.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "cx1_greenlight_talks",
                    label = "Fast-Track Mixed-Rules Negotiation ($80K Legal)",
                    consequenceHint = "-$80K • +20 Hype • +22 Heat • +7 Rep • +4 Trust",
                    cashDelta = -80_000L,
                    reputationDelta = 7,
                    commissionDelta = 4,
                    hypeDelta = 20,
                    moraleDelta = 12,
                    rivalryHeatDelta = 22,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "${a.name}: \"First time in history a promoter listened to the fans! Get the contracts ready!\"",
                    resolutionSummary = "Joint exploratory talks electrified global media and instantly lifted the promotion's flagship valuation."
                ),
                CrisisOption(
                    id = "cx1_escort_out",
                    label = "Escort Boxing Champ Out & Protect Title Line",
                    consequenceHint = "+9 Trust • +10 Morale • -6 Hype • +3 Rep",
                    cashDelta = 0L,
                    reputationDelta = 3,
                    commissionDelta = 9,
                    hypeDelta = -6,
                    moraleDelta = 10,
                    rivalryHeatDelta = 5,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "${b.name}: \"Thank you for respecting the rankings. He can wait behind real contenders.\"",
                    resolutionSummary = "Security smoothly cleared the interloper, preserving championship integrity and earning strong commissioner applause."
                ),
                CrisisOption(
                    id = "cx1_exhibition_deal",
                    label = "Announce Special Broadcast Teaser & Sponsor Pitch",
                    consequenceHint = "+$95K sponsor • +14 Hype • +16 Heat • -3 Trust",
                    cashDelta = 95_000L,
                    reputationDelta = 4,
                    commissionDelta = -3,
                    hypeDelta = 14,
                    moraleDelta = 8,
                    rivalryHeatDelta = 16,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "SPONSOR REP: \"Our brand wants exclusive logo rights the second those two step on the same stage.\"",
                    resolutionSummary = "Capitalizing on the viral stunt locked in a lucrative sponsorship option while keeping fans guessing."
                )
            )
        ),

        // 8. CROSSOVER BOXING CALLOUT — Viral Podcast Certified Check
        Crisis(
            id = "cr_cross_viral_${week}",
            week = week,
            title = "Viral Callout: Crossover Star Waves $5M Check",
            description = "On the world's top combat podcast, a brash undefeated crossover boxer flashes a certified check demanding ${b.name} leave your promotion for a one-off boxing blockbuster.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "CROSSOVER",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "VIRAL PODCAST • TRENDING #1",
            dialogue = listOf(
                "CROSSOVER STAR: \"Your league pays pennies and traps athletes in exclusivity. Break free and earn real boxing money.\"",
                "${b.name}: \"I'm loyal to the banner, boss — but don't expect me to ignore five million waving in my face.\"",
                "AGENT: \"Give us a counter-clause or a co-promoted boxing appearance, or watch this rumor poison camp focus.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "cx2_copromote",
                    label = "Grant Co-Promoted Boxing Option ($50K Retainer)",
                    consequenceHint = "-$50K • +16 Morale • +15 Hype • +6 Rep",
                    cashDelta = -50_000L,
                    reputationDelta = 6,
                    commissionDelta = 2,
                    hypeDelta = 15,
                    moraleDelta = 16,
                    rivalryHeatDelta = 18,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "${b.name}: \"Respect! Now I'm shutting down every rival inside this ring first, then taking his check next.\"",
                    resolutionSummary = "Offering a structured co-promotion pathway kept your star thrilled and doubled crossover headlines."
                ),
                CrisisOption(
                    id = "cx2_loyalty_bonus",
                    label = "Match With $70K Loyalty Extension Bonus",
                    consequenceHint = "-$70K • +12 Morale • +8 Trust • +4 Rep",
                    cashDelta = -70_000L,
                    reputationDelta = 4,
                    commissionDelta = 8,
                    hypeDelta = 4,
                    moraleDelta = 12,
                    rivalryHeatDelta = 6,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "${b.name}: \"This is home. Tell the podcasters I'm staying right where real champions fight.\"",
                    resolutionSummary = "Swift investment ended poaching chatter overnight and reinforced locker-room faith in your leadership."
                ),
                CrisisOption(
                    id = "cx2_cease_desist",
                    label = "Issue Cease-and-Desist for Tampering",
                    consequenceHint = "+$40K settlement • +6 Trust • -10 Morale • -4 Hype",
                    cashDelta = 40_000L,
                    reputationDelta = 1,
                    commissionDelta = 6,
                    hypeDelta = -4,
                    moraleDelta = -10,
                    rivalryHeatDelta = 10,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "LEGAL COUNSEL: \"The podcast pulled the tampering clip within two hours. Exclusivity remains airtight.\"",
                    resolutionSummary = "Attorneys neutralized the poaching attempt cleanly, though ${b.name} wished for bigger crossover upside."
                )
            )
        ),

        // 9. GYM FEUD — Leaked Sparring Knockout Clip
        Crisis(
            id = "cr_gym_leak_${week}",
            week = week,
            title = "Gym Feud: Leaked Sparring KO Video",
            description = "A rival academy leaks a grainy 12-second video showing ${a.name} getting dropped in a closed sparring session two years ago. Fans question his chin, betting odds flip wildly, and gyms declare open war.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "GYM FEUD",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "SOCIAL MEDIA • GYM LEAK",
            dialogue = listOf(
                "${b.name}: \"Twelve seconds tells the whole story — glass jaw! Everybody in that gym already knows what happens Saturday.\"",
                "${a.name}: \"That was an ambush clip with no context after twelve rounds! My coach is ready to drive over there right now.\"",
                "BETTING REGULATOR: \"Sudden line swings triggered an alert. Make sure neither gym escalates before fight night.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "gf1_doc_counter",
                    label = "Film Full Camp Rebuttal Featurette ($30K)",
                    consequenceHint = "-$30K • +12 Morale • +14 Hype • +16 Heat",
                    cashDelta = -30_000L,
                    reputationDelta = 4,
                    commissionDelta = 3,
                    hypeDelta = 14,
                    moraleDelta = 12,
                    rivalryHeatDelta = 16,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "${a.name}: \"Let the world watch me walk through razor-sharp rounds live. Storyline just went nuclear.\"",
                    resolutionSummary = "High-gloss counter-footage restored betting confidence and turned gym drama into must-watch television."
                ),
                CrisisOption(
                    id = "gf1_ban_sparring_cams",
                    label = "Ban Unsanctioned Gym Leaks & Fine Source $35K",
                    consequenceHint = "+$35K fine • +9 Trust • +4 Morale • -2 Hype",
                    cashDelta = 35_000L,
                    reputationDelta = 3,
                    commissionDelta = 9,
                    hypeDelta = -2,
                    moraleDelta = 4,
                    fineAmount = 35_000L,
                    rivalryHeatDelta = 8,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "REGULATOR: \"Crisp enforcement protects athlete privacy and keeps betting markets honest.\"",
                    resolutionSummary = "A strict anti-leak rule calmed gym wars and earned praise from gaming regulators."
                ),
                CrisisOption(
                    id = "gf1_neutral_statement",
                    label = "Release Joint Camp Respect Statement",
                    consequenceHint = "$0 cash • +5 Trust • -6 Hype • -4 Morale",
                    cashDelta = 0L,
                    reputationDelta = 2,
                    commissionDelta = 5,
                    hypeDelta = -6,
                    moraleDelta = -4,
                    rivalryHeatDelta = 2,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "HEAD COACH: \"Both academies agreed to close doors until after the bell. Enough internet circus.\"",
                    resolutionSummary = "Tension subsided quietly with zero financial cost, though fans missed the extra spice."
                )
            )
        ),

        // 10. GYM FEUD — Bitter Defection & Gameplan Allegation
        Crisis(
            id = "cr_gym_split_${week}",
            week = week,
            title = "Gym Feud: Bitter Defection & Insider Leak",
            description = "${b.name} publicly quits his longtime championship academy mid-camp, accusing his former head coach of selling sparring notes and tactical breakdowns to ${a.name}'s corner.",
            severity = CrisisSeverity.HIGH.name,
            category = "GYM FEUD",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "TRAINING CENTER • DISPUTE",
            dialogue = listOf(
                "${b.name}: \"I built that gym's trophy case and he sold me out for a check! I need a new camp immediately.\"",
                "FORMER COACH: \"Zero truth to it — he missed half his recovery days and blames everyone else!\"",
                "PERFORMANCE DIRECTOR: \"Moving camps mid-week risks conditioning issues unless we fund a proper transition team.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "gf2_fund_pi",
                    label = "Open Promotion Performance Lab ($55K)",
                    consequenceHint = "-$55K • +16 Morale • +8 Trust • +6 Hype",
                    cashDelta = -55_000L,
                    reputationDelta = 6,
                    commissionDelta = 8,
                    hypeDelta = 6,
                    moraleDelta = 16,
                    rivalryHeatDelta = 12,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${b.name}: \"Best training mats and recovery staff in the world. No excuses left — watch me shock everybody.\"",
                    resolutionSummary = "Neutral headquarters kept camp peak intact and elevated the promotion's reputation as athlete-first."
                ),
                CrisisOption(
                    id = "gf2_investigate_leak",
                    label = "Launch Formal Integrity Probe (2-Wk Review)",
                    consequenceHint = "-$20K audit • +11 Trust • +14 Heat • -6 Morale",
                    cashDelta = -20_000L,
                    reputationDelta = 4,
                    commissionDelta = 11,
                    hypeDelta = 8,
                    moraleDelta = -6,
                    rivalryHeatDelta = 14,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "INTEGRITY OFFICER: \"Zero bank transfers found, but strict NDAs are now mandatory across all licensed gyms.\"",
                    resolutionSummary = "A transparent probe cleared betting integrity concerns while adding irresistible grudge drama."
                ),
                CrisisOption(
                    id = "gf2_storyline_grudge",
                    label = "Turn Coach Betrayal Into Countdown Episode",
                    consequenceHint = "-$15K crew • +17 Hype • +20 Heat • -8 Trust",
                    cashDelta = -15_000L,
                    reputationDelta = 1,
                    commissionDelta = -8,
                    hypeDelta = 17,
                    moraleDelta = 4,
                    rivalryHeatDelta = 20,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "EXECUTIVE PRODUCER: \"Episode 4 already shattered our record for trailer shares — pure soap-opera fireworks.\"",
                    resolutionSummary = "Putting cameras on the gym split turned casual viewers into passionate PPV buyers."
                )
            )
        ),

        // 11. CORNERMAN ALTERCATION — Backstage Tunnel Clash
        Crisis(
            id = "cr_corner_tunnel_${week}",
            week = week,
            title = "Cornerman Altercation: Backstage Tunnel Clash",
            description = "Two hours before walkouts, rival cornermen collide outside the medical taping room. Punches fly near the ice carts before arena deputies separate four coaches bleeding from split knuckles.",
            severity = CrisisSeverity.HIGH.name,
            category = "CORNER CLASH",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "BACKSTAGE TUNNEL • PRE-FIGHT",
            dialogue = listOf(
                "LEAD CORNERMAN (${a.name}): \"He swung a heavy bag clip at our wrap table! You don't put hands on my fighters' crew!\"",
                "RIVAL CUTMAN (${b.name}): \"Tell him stop barking threats every time we walk down the hallway for ice!\"",
                "ARENA CAPTAIN: \"We can eject both coaches right now, isolate the tunnels, or let the fighters stay focused on business.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "cm1_eject_both",
                    label = "Eject Instigating Coaches & Fine $40K Each",
                    consequenceHint = "+$80K fines • +12 Trust • -14 Morale • +6 Hype",
                    cashDelta = 80_000L,
                    reputationDelta = 5,
                    commissionDelta = 12,
                    hypeDelta = 6,
                    moraleDelta = -14,
                    fineAmount = 40_000L,
                    rivalryHeatDelta = 12,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "ARENA CAPTAIN: \"Tunnels are dead silent. Both athletes are warming up with clean replacement corner leads.\"",
                    resolutionSummary = "Decisive ejections protected staff safety and reinforced ironclad zero-tolerance authority."
                ),
                CrisisOption(
                    id = "cm1_split_routes",
                    label = "Assign Opposite Walkout Tunnels ($18K Ops)",
                    consequenceHint = "-$18K • +6 Trust • +6 Morale • +8 Heat",
                    cashDelta = -18_000L,
                    reputationDelta = 3,
                    commissionDelta = 6,
                    hypeDelta = 6,
                    moraleDelta = 6,
                    rivalryHeatDelta = 8,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${a.name}: \"Glad my head coach stays in my corner. Let's keep the violence strictly inside the canvas.\"",
                    resolutionSummary = "Staggered walkout routes preserved each fighter's corner strategy without further incident."
                ),
                CrisisOption(
                    id = "cm1_broadcast_chaos",
                    label = "Air Tunnel Cam Teaser Ahead of Main Card",
                    consequenceHint = "+16 Hype • +20 Heat • -11 Trust • -3 Rep",
                    cashDelta = 0L,
                    reputationDelta = -3,
                    commissionDelta = -11,
                    hypeDelta = 16,
                    moraleDelta = 2,
                    rivalryHeatDelta = 20,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "COLOR COMMENTATOR: \"Folks, you can feel the electricity through the floorboards — nobody's leaving their seat!\"",
                    resolutionSummary = "The gritty backstage teaser drove peak concurrent viewers, though regulators demanded a formal review."
                )
            )
        ),

        // 12. CORNERMAN ALTERCATION — Post-Bell Cage Rush
        Crisis(
            id = "cr_corner_octagon_${week}",
            week = week,
            title = "Cornerman Altercation: Post-Bell Rush & Taunts",
            description = "Right after an intense face-off rehearsal, ${b.name}'s cornerman vaults the apron railing screaming inches from ${a.name}'s face, nearly triggering a fan spill onto ringside media tables.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "CORNER CLASH",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "RINGSIDE APRON • BROADCAST DESK",
            dialogue = listOf(
                "REFEREE SUPERVISOR: \"Licensed seconds cannot vault the cage or ring apron. Period. Do we revoke his corner card?\"",
                "${b.name}: \"He's got my back since I was seventeen — suspend him and you're shaking up my whole camp.\"",
                "${a.name}: \"Keep him on a leash or I'm swinging on everybody standing in that blue corner.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "cm2_revoke_license",
                    label = "Suspend Cornerman License 90 Days ($30K Fine)",
                    consequenceHint = "+$30K fine • +10 Trust • -10 Morale • +4 Rep",
                    cashDelta = 30_000L,
                    reputationDelta = 4,
                    commissionDelta = 10,
                    hypeDelta = 4,
                    moraleDelta = -10,
                    fineAmount = 30_000L,
                    rivalryHeatDelta = 10,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "REFEREE SUPERVISOR: \"Clear boundary enforced. No fan or cornerman climbs that apron again.\"",
                    resolutionSummary = "Suspending the rogue cornerman prevented future ring-rushes and earned full ringside respect."
                ),
                CrisisOption(
                    id = "cm2_probation_warning",
                    label = "Issue Final Probation & Public Handshake",
                    consequenceHint = "$0 cash • +4 Trust • +5 Morale • +2 Rep",
                    cashDelta = 0L,
                    reputationDelta = 2,
                    commissionDelta = 4,
                    hypeDelta = 2,
                    moraleDelta = 5,
                    rivalryHeatDelta = 4,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${b.name}: \"Appreciate the fair warning. He'll stay planted behind the stool all fight long.\"",
                    resolutionSummary = "Balanced probation kept the fighter's camp intact while putting every corner on notice."
                ),
                CrisisOption(
                    id = "cm2_ringside_security_ring",
                    label = "Add Extra Apron Barricade & Milk the Rivalry",
                    consequenceHint = "-$25K ops • +13 Hype • +16 Heat • -4 Trust",
                    cashDelta = -25_000L,
                    reputationDelta = 1,
                    commissionDelta = -4,
                    hypeDelta = 13,
                    moraleDelta = 6,
                    rivalryHeatDelta = 16,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "PROMO TEAM: \"The crowd roared louder than a main event walkout — ticket resales just spiked 30%.\"",
                    resolutionSummary = "A steel guard perimeter neutralized physical risk while letting the rivalry simmer red-hot."
                )
            )
        )
    )
}
