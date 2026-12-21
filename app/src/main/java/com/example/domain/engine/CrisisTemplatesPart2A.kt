package com.example.domain.engine

import com.example.domain.model.*

internal object CrisisTemplatesPart2A {

    fun build(
        week: Int,
        a: Fighter,
        b: Fighter,
        event: FightEvent?
    ): List<Crisis> = listOf(
        // 13. BROADCAST PARTNER MAIN-EVENT QUOTA — Star Power Demand
        Crisis(
            id = "cr_bc_quota_star_${week}",
            week = week,
            title = "Broadcast Quota: Network Demands Championship Main",
            description = "Your flagship broadcast partner threatens to slash the rights check by $110K unless the upcoming main event carries a championship label or adds a top-star promotion push featuring ${a.name}.",
            severity = CrisisSeverity.HIGH.name,
            category = "BROADCAST",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "NETWORK UPFRONT • RIGHTS DESK",
            dialogue = listOf(
                "NETWORK EVP: \"Our ad buyers paid premium rates for a marquee headliner. Give us championship stakes or eat the makeup credit.\"",
                "MATCHMAKER: \"We can print an interim strap, fund an emergency ad blitz, or stand our ground and protect belt legitimacy.\"",
                "${a.name}: \"Don't sell the fans fake gold — back me with real marketing and I'll shatter your rating ceiling anyway.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "bc1_interim_belt",
                    label = "Fast-Track Interim Title Stakes",
                    consequenceHint = "+$85K rights • +14 Hype • -8 Trust • +10 Heat",
                    cashDelta = 85_000L,
                    reputationDelta = -2,
                    commissionDelta = -8,
                    hypeDelta = 14,
                    moraleDelta = 10,
                    rivalryHeatDelta = 10,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "NETWORK EVP: \"Gold on the poster sells commercials. Consider the full rights payout wired Monday.\"",
                    resolutionSummary = "Interim championship branding saved the full network payout, though purists grumbled about belt dilution."
                ),
                CrisisOption(
                    id = "bc1_ad_blitz",
                    label = "Co-Fund Prime-Time Ad Blitz ($60K)",
                    consequenceHint = "-$60K • +16 Hype • +6 Rep • +4 Trust",
                    cashDelta = -60_000L,
                    reputationDelta = 6,
                    commissionDelta = 4,
                    hypeDelta = 16,
                    moraleDelta = 8,
                    rivalryHeatDelta = 8,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "${a.name}: \"Now every sports bar in the country knows my name. I'll deliver the ratings myself.\"",
                    resolutionSummary = "Co-funded television spots lifted live projections while keeping championship lineage pure."
                ),
                CrisisOption(
                    id = "bc1_hold_line",
                    label = "Reject Quota & Accept $45K Rights Rebate",
                    consequenceHint = "-$45K • +9 Trust • +5 Rep • -5 Hype",
                    cashDelta = -45_000L,
                    reputationDelta = 5,
                    commissionDelta = 9,
                    hypeDelta = -5,
                    moraleDelta = 4,
                    rivalryHeatDelta = 4,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "SPORTS WRITER: \"Rare spine in fight promotion — championship integrity stayed completely untouched.\"",
                    resolutionSummary = "Absorbing the small rebate preserved title prestige and won strong praise from the athletic board."
                )
            )
        ),

        // 14. BROADCAST PARTNER MAIN-EVENT QUOTA — Runtime Squeeze
        Crisis(
            id = "cr_bc_quota_runtime_${week}",
            week = week,
            title = "Broadcast Quota: Sudden 30-Minute Slot Squeeze",
            description = "An overtime playoff game pushes your prime-time broadcast back by 30 minutes. Network producers order you to trim walkouts, shorten intermissions, or bump a prelim featuring ${b.name}'s teammate off TV.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "BROADCAST",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "PRODUCTION TRUCK • LIVE FEED",
            dialogue = listOf(
                "LINE PRODUCER: \"We hit our hard satellite cutoff at 11:30 sharp. If the main runs long, the feed goes black mid-round.\"",
                "${b.name}: \"You shorten my locker room warm-up and my whole camp's timing gets scrambled before bell one.\"",
                "DIGITAL LEAD: \"We can simulcast the cut prelim free on streaming to save fan goodwill — it'll cost $25K in backup crew.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "bc2_simulcast",
                    label = "Pay $25K Satellite Extension & Simulcast",
                    consequenceHint = "-$25K • +10 Morale • +8 Hype • +5 Rep",
                    cashDelta = -25_000L,
                    reputationDelta = 5,
                    commissionDelta = 4,
                    hypeDelta = 8,
                    moraleDelta = 10,
                    rivalryHeatDelta = 4,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "DIGITAL LEAD: \"Zero fights cut and streaming traffic hit an all-time high during the spillover!\"",
                    resolutionSummary = "Extra satellite bandwidth delivered every bout uninterrupted and kept fighters calm."
                ),
                CrisisOption(
                    id = "bc2_trim_walkouts",
                    label = "Cut Walkouts & Compress Intermissions",
                    consequenceHint = "+$20K save • -10 Morale • -4 Hype • +2 Trust",
                    cashDelta = 20_000L,
                    reputationDelta = -1,
                    commissionDelta = 2,
                    hypeDelta = -4,
                    moraleDelta = -10,
                    rivalryHeatDelta = 6,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "${b.name}: \"Felt rushed from tunnel to canvas. Good thing we stay locked in under chaos.\"",
                    resolutionSummary = "Fast-paced transitions beat the cutoff clock with zero missed main-event minutes."
                ),
                CrisisOption(
                    id = "bc2_air_grudge_clip",
                    label = "Drop Filler Package & Promote Live Grudge",
                    consequenceHint = "$0 cash • +11 Hype • +14 Heat • -3 Trust",
                    cashDelta = 0L,
                    reputationDelta = 2,
                    commissionDelta = -3,
                    hypeDelta = 11,
                    moraleDelta = 3,
                    rivalryHeatDelta = 14,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "COMMENTATOR: \"Back-to-back fireworks with zero dead air — fans are loving the non-stop pacing!\"",
                    resolutionSummary = "Stripping studio fluff turned the tight slot into an electric rapid-fire fight night."
                )
            )
        ),

        // 15. LAST-MINUTE RULE DISPUTE — Elbow & Grounded Knee Ban
        Crisis(
            id = "cr_rule_elbows_${week}",
            week = week,
            title = "Rule Dispute: Sudden Local Elbow & Knee Ban",
            description = "Forty-eight hours before fight night, the host commission chair enforces an obscure municipal rule banning all 12-to-6 elbows and standing clinch knees — gutting ${a.name}'s signature weapon.",
            severity = CrisisSeverity.HIGH.name,
            category = "RULE DISPUTE",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "COMMISSION BOARDROOM • EMERGENCY",
            dialogue = listOf(
                "${a.name}'s COACH: \"Ten weeks drilling elbows off the fence and you move the goalposts on Thursday? Unacceptable!\"",
                "${b.name}: \"Sign the modified ruleset and stop crying. A real champion adjusts on the fly.\"",
                "MUNICIPAL ATTORNEY: \"Host the card under our ordinance, file for a state waiver, or move the bout next door.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "rd1_file_waiver",
                    label = "File Emergency State Waiver ($40K Legal)",
                    consequenceHint = "-$40K • +10 Trust • +10 Morale • +8 Hype",
                    cashDelta = -40_000L,
                    reputationDelta = 4,
                    commissionDelta = 10,
                    hypeDelta = 8,
                    moraleDelta = 10,
                    rivalryHeatDelta = 8,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "STATE CHAIR: \"Unified ruleset confirmed via emergency variance — full toolkit stays legal Saturday night.\"",
                    resolutionSummary = "Fast legal footwork protected unified rules and impressed both camps and national media."
                ),
                CrisisOption(
                    id = "rd1_accept_ban",
                    label = "Accept Modified Rules & Offer $20K Bonus",
                    consequenceHint = "-$20K • +8 Trust • -12 Morale • +12 Heat",
                    cashDelta = -20_000L,
                    reputationDelta = 1,
                    commissionDelta = 8,
                    hypeDelta = 4,
                    moraleDelta = -12,
                    rivalryHeatDelta = 12,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "${a.name}: \"Fine. Take away my elbows — I'll still drop him with straight punches.\"",
                    resolutionSummary = "Complying smoothly kept the event license spotless while adding spicy grudge tension."
                ),
                CrisisOption(
                    id = "rd1_threaten_reloc",
                    label = "Publicly Threaten Next-Year Venue Pullout",
                    consequenceHint = "$0 cash • +12 Hype • +16 Heat • -14 Trust",
                    cashDelta = 0L,
                    reputationDelta = -3,
                    commissionDelta = -14,
                    hypeDelta = 12,
                    moraleDelta = 8,
                    rivalryHeatDelta = 16,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "CITY MAYOR: \"Whoa, calm down — we'll meet the commission tomorrow morning before losing this tax base.\"",
                    resolutionSummary = "Hardball publicity rallied fans behind the fighters but sparked chilly friction with regulators."
                )
            )
        ),

        // 16. LAST-MINUTE RULE DISPUTE — Arena Ring/Cage Size
        Crisis(
            id = "cr_rule_ring_size_${week}",
            week = week,
            title = "Rule Dispute: Undersized Ring / Cage Protest",
            description = "During arena walk-throughs, ${b.name}'s camp whips out a measuring tape and accuses your venue crew of installing a compact 20-foot ring that favors pressure brawlers over outside movement.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "RULE DISPUTE",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "ARENA FLOOR • REHEARSAL",
            dialogue = listOf(
                "${b.name}: \"This thing is practically a phone booth! You trying to gift ${a.name} a clinch-fest?\"",
                "${a.name}: \"I'll fight him on a tabletop if I have to. Stop whining about inches and lace up.\"",
                "OPS MANAGER: \"We can truck in our regulation 28-foot deck overnight for $50K — or prove this setup meets statutory minimums.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "rd2_ship_deck",
                    label = "Overnight Regulation Full-Size Deck ($50K)",
                    consequenceHint = "-$50K • +11 Trust • +12 Morale • +6 Rep",
                    cashDelta = -50_000L,
                    reputationDelta = 6,
                    commissionDelta = 11,
                    hypeDelta = 5,
                    moraleDelta = 12,
                    rivalryHeatDelta = 6,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "${b.name}: \"Now that's a fair battlefield. See you under the lights, no excuses.\"",
                    resolutionSummary = "Flying in the regulation deck erased every complaint and signaled gold-standard professionalism."
                ),
                CrisisOption(
                    id = "rd2_certify_current",
                    label = "Have Commission Certify Legal Minimum",
                    consequenceHint = "$0 cash • +6 Trust • -10 Morale • +12 Heat",
                    cashDelta = 0L,
                    reputationDelta = 1,
                    commissionDelta = 6,
                    hypeDelta = 4,
                    moraleDelta = -10,
                    rivalryHeatDelta = 12,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "INSPECTOR: \"Canvas measures 20-foot-2 — inside regulatory tolerance. Bout proceeds as built.\"",
                    resolutionSummary = "Paper certification saved $50K and instantly fired up predictions of a phone-booth war."
                ),
                CrisisOption(
                    id = "rd2_market_war",
                    label = "Brand Event 'NO ESCAPE' Compact Edition",
                    consequenceHint = "-$12K graphics • +15 Hype • +18 Heat • -6 Trust",
                    cashDelta = -12_000L,
                    reputationDelta = 2,
                    commissionDelta = -6,
                    hypeDelta = 15,
                    moraleDelta = 4,
                    rivalryHeatDelta = 18,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "PROMO LEAD: \"Fans are obsessed with the smaller floor — odds for a Round 1 knockout just plummeted.\"",
                    resolutionSummary = "Turning the ring protest into a marketing hook fueled record social buzz ahead of walkouts."
                )
            )
        ),

        // 17. LEAKED SPARRING FOOTAGE — Grappling Tap Clip
        Crisis(
            id = "cr_leak_submission_${week}",
            week = week,
            title = "Leaked Footage: Star Grappler Taps in Practice",
            description = "A bootleg cell-phone video surfaces online showing ${a.name} tapping quickly to an unfamiliar training partner's heel hook. Sportsbooks freeze prop markets while rival camps mock him mercilessly.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "LEAKED FOOTAGE",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "ONLINE FORUM • VIRAL LEAK",
            dialogue = listOf(
                "${a.name}: \"I was drilling bad-position escapes from flat on my back! Some scrub snuck a phone through the curtains!\"",
                "${b.name}: \"Funny how the tape always shows the truth. His ankles are already shaking before Saturday.\"",
                "COMPLIANCE LEAD: \"Draft a strict privacy injunction, counter-program with live training footage, or shrug it off?\""
            ),
            options = listOf(
                CrisisOption(
                    id = "lk1_takedown_legal",
                    label = "DMCA Takedown & Ban Filming From Camps",
                    consequenceHint = "+$20K fine • +8 Trust • +6 Morale • -3 Hype",
                    cashDelta = 20_000L,
                    reputationDelta = 3,
                    commissionDelta = 8,
                    hypeDelta = -3,
                    moraleDelta = 6,
                    rivalryHeatDelta = 6,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "COMPLIANCE LEAD: \"Primary uploads scrubbed within three hours; closed-door camp protocol tightened.\"",
                    resolutionSummary = "Fast legal cleanup restored betting integrity and protected the athlete's preparation window."
                ),
                CrisisOption(
                    id = "lk1_open_drill",
                    label = "Host Live Open-Mat Demo & Press Q&A ($22K)",
                    consequenceHint = "-$22K • +14 Hype • +14 Heat • +8 Morale",
                    cashDelta = -22_000L,
                    reputationDelta = 5,
                    commissionDelta = 3,
                    hypeDelta = 14,
                    moraleDelta = 8,
                    rivalryHeatDelta = 14,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "${a.name}: \"Watch closely — I escaped that same position three times in sixty seconds right on camera.\"",
                    resolutionSummary = "Owning the narrative live wiped away panic and doubled anticipation for the grappling exchanges."
                ),
                CrisisOption(
                    id = "lk1_no_comment",
                    label = "Keep Quiet & Let Odds Settle Organically",
                    consequenceHint = "$0 cash • -6 Morale • +4 Hype • -2 Rep",
                    cashDelta = 0L,
                    reputationDelta = -2,
                    commissionDelta = 1,
                    hypeDelta = 4,
                    moraleDelta = -6,
                    rivalryHeatDelta = 10,
                    toneTag = "SAFE PLAY",
                    outcomeDialogue = "ODDSMAKER: \"Sharp money swung heavily after twenty-four hours of rumor mill silence.\"",
                    resolutionSummary = "Staying silent avoided Streisand-effect amplification, though ${a.name} wished for stronger backing."
                )
            )
        ),

        // 18. LEAKED SPARRING FOOTAGE — Tactical Pad-Work Reel
        Crisis(
            id = "cr_leak_gameplan_${week}",
            week = week,
            title = "Leaked Footage: Ex-Intern Posts Full Gameplan",
            description = "A fired production intern uploads raw B-roll audio of ${b.name}'s corner dissecting their exact Round 1 counter-plan against ${a.name}. Both camps threaten lawsuits against your media arm.",
            severity = CrisisSeverity.HIGH.name,
            category = "LEAKED FOOTAGE",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "MEDIA DEPT • INTERNAL BREACH",
            dialogue = listOf(
                "${b.name}'s COACH: \"Your own crew burned three months of film study! Who is covering our emergency camp reset?\"",
                "GENERAL COUNSEL: \"We can settle cleanly with NDA enforcement, pay for a replacement analyst, or turn it into a deception angle.\"",
                "${a.name}: \"Already watched it twice in slow motion. Tell him thanks for saving my team homework.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "lk2_settle_nda",
                    label = "Settle Breach ($55K) & Audit Crew NDAs",
                    consequenceHint = "-$55K • +11 Trust • +10 Morale • +4 Rep",
                    cashDelta = -55_000L,
                    reputationDelta = 4,
                    commissionDelta = 11,
                    hypeDelta = 3,
                    moraleDelta = 10,
                    rivalryHeatDelta = 8,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${b.name}'s COACH: \"Fair recovery — we appreciate the fast accountability and extra security locks.\"",
                    resolutionSummary = "Compensating the harmed camp stopped a lawsuit cold and rebuilt locker-room media trust."
                ),
                CrisisOption(
                    id = "lk2_sue_intern",
                    label = "Prosecute Leak & Recover $45K Bond",
                    consequenceHint = "+$45K recovery • +8 Trust • -10 Morale • +6 Heat",
                    cashDelta = 45_000L,
                    reputationDelta = 1,
                    commissionDelta = 8,
                    hypeDelta = 4,
                    moraleDelta = -10,
                    rivalryHeatDelta = 6,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "GENERAL COUNSEL: \"Judgment secured swiftly — nobody leaks internal camp audio again.\"",
                    resolutionSummary = "Aggressive enforcement recovered losses and set a sharp warning for every freelance camera operator."
                ),
                CrisisOption(
                    id = "lk2_spin_decoy",
                    label = "Air 'Decoy Tactics' Promo Special",
                    consequenceHint = "-$10K edit • +15 Hype • +18 Heat • -7 Trust",
                    cashDelta = -10_000L,
                    reputationDelta = 2,
                    commissionDelta = -7,
                    hypeDelta = 15,
                    moraleDelta = 4,
                    rivalryHeatDelta = 18,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "ANALYST: \"Fans can't tell what's real and what's a chess trap — everyone's tuning in just for Round 1!\"",
                    resolutionSummary = "Spinning the breach into mind-game theater sent viewer curiosity through the roof."
                )
            )
        )
    )
}
