package com.example.domain.engine

import com.example.domain.model.*

internal object CrisisTemplatesPart1A {

    fun build(
        week: Int,
        a: Fighter,
        b: Fighter,
        event: FightEvent?
    ): List<Crisis> = listOf(
        // 1. PRESS CONFERENCE BRAWL — Mic Toss & Stage Chaos
        Crisis(
            id = "cr_pc_brawl_mic_${week}",
            week = week,
            title = "Press Conference Brawl: Flying Mic & Chairs",
            description = "During the live global Q&A, ${a.name} hurls a steel microphone across the dais toward ${b.name}. Chairs topple, two security guards hit the floor, and millions watch the stream clip explode.",
            severity = CrisisSeverity.HIGH.name,
            category = "PRESS BRAWL",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "MAIN STAGE • LIVE BROADCAST",
            dialogue = listOf(
                "${b.name}: \"You've been ducking real competition since last summer. Sign the line or hand over the spotlight.\"",
                "${a.name}: \"Keep my camp's name out of your mouth! Say one more word and we don't wait for Saturday.\"",
                "HEAD OF SECURITY: \"Commissioner, both camps just rushed center stage — local police are asking if we want charges filed.\"",
                "COMMISSION DELEGATE: \"Your response sets the precedent. Let this slide and the sanctioning board will hang us out to dry.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "pc1_fine_zero",
                    label = "Fine Both Camps $75K & Double Security",
                    consequenceHint = "+$150K fines • +10 Trust • -10 Morale • +8 Hype",
                    cashDelta = 150_000L,
                    reputationDelta = 4,
                    commissionDelta = 10,
                    hypeDelta = 8,
                    moraleDelta = -10,
                    fineAmount = 75_000L,
                    rivalryHeatDelta = 12,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "${a.name}: \"Fine me whatever you want — you just sold another hundred thousand buys.\"",
                    resolutionSummary = "Both fighters accepted heavy commission fines while extra steel barricades stabilized fight week."
                ),
                CrisisOption(
                    id = "pc1_promo_spin",
                    label = "Loop the Viral Brawl Into PPV Promos",
                    consequenceHint = "-$35K PR edit • +18 Hype • +22 Heat • -12 Trust",
                    cashDelta = -35_000L,
                    reputationDelta = -2,
                    commissionDelta = -12,
                    hypeDelta = 18,
                    moraleDelta = 6,
                    rivalryHeatDelta = 22,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "NETWORK EXEC: \"Ten million views in ninety minutes. Keep the camera crew locked to both locker rooms.\"",
                    resolutionSummary = "The brawl became the defining trailer of the year, pushing PPV interest sky-high despite a formal commission rebuke."
                ),
                CrisisOption(
                    id = "pc1_separate_presser",
                    label = "Split Media Days & Mandatory Apology",
                    consequenceHint = "-$20K logistics • +6 Trust • -4 Hype • +2 Rep",
                    cashDelta = -20_000L,
                    reputationDelta = 2,
                    commissionDelta = 6,
                    hypeDelta = -4,
                    moraleDelta = -2,
                    rivalryHeatDelta = 4,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${b.name}: \"Fine, I'll talk to the press separately. But tell ${a.name} there's nowhere to hide in the cage.\"",
                    resolutionSummary = "Separated press windows cooled tempers and preserved clean regulatory standing without canceling media week."
                )
            )
        ),

        // 2. PRESS CONFERENCE BRAWL — Belt Snatch Melee
        Crisis(
            id = "cr_pc_brawl_belt_${week}",
            week = week,
            title = "Stage Ambush: Championship Belt Snatched",
            description = "${b.name} sprints behind ${a.name}'s podium mid-interview, yanks the gold belt off the table, and dares security to touch him. The room erupts into a full-scale tug-of-war on live television.",
            severity = CrisisSeverity.HIGH.name,
            category = "PRESS BRAWL",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "MEDIA THEATER • PHOTO-OP",
            dialogue = listOf(
                "${b.name}: \"Feels heavy, doesn't it? Too bad it looks ten times better over my shoulder.\"",
                "${a.name}: \"Put that down before I drop you on concrete right here! Clear the stage!\"",
                "BROADCAST PRODUCER: \"Keep rolling? Legal is screaming in my headset about an injury lawsuit if someone hits the edge of the desk.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "pc2_suspend_b",
                    label = "Issue 4-Week Warning & $50K Conduct Fine",
                    consequenceHint = "+$50K fine • +8 Trust • -14 Morale • +10 Heat",
                    cashDelta = 50_000L,
                    reputationDelta = 3,
                    commissionDelta = 8,
                    hypeDelta = 6,
                    moraleDelta = -14,
                    fineAmount = 50_000L,
                    rivalryHeatDelta = 10,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "${b.name}: \"Charge me fifty grand to carry my own future around? Worth every dollar.\"",
                    resolutionSummary = "A swift conduct fine returned the belt to the champion and satisfied the arena safety board."
                ),
                CrisisOption(
                    id = "pc2_stage_staredown",
                    label = "Order Emergency Security Line & Hold Staredown",
                    consequenceHint = "-$15K guards • +15 Hype • +18 Heat • -6 Trust",
                    cashDelta = -15_000L,
                    reputationDelta = 2,
                    commissionDelta = -6,
                    hypeDelta = 15,
                    moraleDelta = 8,
                    rivalryHeatDelta = 18,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "${a.name}: \"Photograph this moment, because it's the last time his hands touch real gold.\"",
                    resolutionSummary = "Six armored guards created an iconic poster shot as the staredown lit up every combat feed."
                ),
                CrisisOption(
                    id = "pc2_reimburse_champ",
                    label = "Replace Damaged Belt & Gift Champ $25K",
                    consequenceHint = "-$40K • +10 Morale • +5 Trust • +3 Rep",
                    cashDelta = -40_000L,
                    reputationDelta = 5,
                    commissionDelta = 5,
                    hypeDelta = 4,
                    moraleDelta = 10,
                    rivalryHeatDelta = 6,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${a.name}: \"Appreciate you respecting the strap. Saturday night I make him pay interest.\"",
                    resolutionSummary = "The champion stayed calm and focused while the promotion avoided bad press with sponsors."
                )
            )
        ),

        // 3. WEIGH-IN SHOVE — Sprained Neck Scare
        Crisis(
            id = "cr_wi_shove_glass_${week}",
            week = week,
            title = "Ceremonial Weigh-In Shove: Backdrop Collision",
            description = "Locked forehead-to-forehead on the ceremonial scale, ${a.name} erupts with a two-handed shove that sends ${b.name} stumbling backward into the LED backdrop. ${b.name}'s camp demands an immediate medical evaluation.",
            severity = CrisisSeverity.HIGH.name,
            category = "WEIGH-IN SHOVE",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "OFFICIAL WEIGH-IN STAGE",
            dialogue = listOf(
                "${b.name}'s COACH: \"That was a cheap shot on a dehydrated athlete! Look at his shoulder — he clipped the steel frame!\"",
                "${a.name}: \"He stepped on my toes and breathed fire in my face. Don't start crying before the bell rings.\"",
                "RINGSIDE DOCTOR: \"Range of motion looks workable right now, Commissioner, but we need an official call on clearing him.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "wi1_purse_fine",
                    label = "Dock 20% Purse ($60K) & Grant Full Medical Check",
                    consequenceHint = "+$60K fine • +11 Trust • +10 Hype • -12 Morale",
                    cashDelta = 60_000L,
                    reputationDelta = 4,
                    commissionDelta = 11,
                    hypeDelta = 10,
                    moraleDelta = -12,
                    fineAmount = 60_000L,
                    rivalryHeatDelta = 16,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "RINGSIDE DOCTOR: \"Cleared to compete. ${b.name} has zero structural damage — bout remains intact.\"",
                    resolutionSummary = "Independent doctors cleared the opponent while a heavy purse penalty made headlines for fighter safety."
                ),
                CrisisOption(
                    id = "wi1_delay_clear",
                    label = "Compensate Victim $45K & Keep Bout Intact",
                    consequenceHint = "-$45K • +14 Hype • +20 Heat • +2 Trust",
                    cashDelta = -45_000L,
                    reputationDelta = 3,
                    commissionDelta = 2,
                    hypeDelta = 14,
                    moraleDelta = 6,
                    rivalryHeatDelta = 20,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "${b.name}: \"Keep the apology. Write the check, lock the door, and let me hurt him legally.\"",
                    resolutionSummary = "Compensation calmed ${b.name}'s camp instantly and turned the shove into nuclear fight-night tension."
                ),
                CrisisOption(
                    id = "wi1_pull_precaution",
                    label = "Pull Injured Fighter for 2-Week Recovery",
                    consequenceHint = "-$85K ticket refunds • +14 Trust • -14 Hype",
                    cashDelta = -85_000L,
                    reputationDelta = 6,
                    commissionDelta = 14,
                    hypeDelta = -14,
                    moraleDelta = 4,
                    injureFighterWeeks = 2,
                    rivalryHeatDelta = 8,
                    toneTag = "SAFE PLAY",
                    outcomeDialogue = "COMMISSION CHAIR: \"Hard call for the box office, Commissioner, but athlete welfare always wins our respect.\"",
                    resolutionSummary = "The bout was postponed for precautionary care, earning massive trust from regulators at a box-office cost."
                )
            )
        ),

        // 4. WEIGH-IN SHOVE — Entourage Collision
        Crisis(
            id = "cr_wi_shove_entourage_${week}",
            week = week,
            title = "Scale-Side Entourage Shoving Match",
            description = "Moments after stepping off the scale, ${b.name}'s brother bumps shoulders with ${a.name}'s wrestling coach. Both entourages pour onto the ramp, forcing the athletic commissioner to step backward off the platform.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "WEIGH-IN SHOVE",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "SCALE RAMP • ARENA FLOOR",
            dialogue = listOf(
                "COMMISSION INSPECTOR: \"That's it — nobody touches an official during a weigh-in! Clear the floor right now!\"",
                "${a.name}'s MANAGER: \"Tell their crew to stay ten feet behind the tape or we're walking back to the hotel.\"",
                "${b.name}: \"They started talking crazy as soon as the cameras swung left. Nobody on my side backs down.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "wi2_ban_entourage",
                    label = "Revoke Entourage Credentials for Fight Night",
                    consequenceHint = "+9 Trust • +3 Rep • -8 Morale • +8 Heat",
                    cashDelta = 0L,
                    reputationDelta = 3,
                    commissionDelta = 9,
                    hypeDelta = 4,
                    moraleDelta = -8,
                    rivalryHeatDelta = 8,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "COMMISSION INSPECTOR: \"Only two licensed cornermen per fighter tomorrow. Cleanest locker room we've run all year.\"",
                    resolutionSummary = "Stripping floor credentials restored immediate order across the weigh-in hall and arena tunnels."
                ),
                CrisisOption(
                    id = "wi2_hire_guards",
                    label = "Deploy Private Perimeter Security ($30K)",
                    consequenceHint = "-$30K • +7 Trust • +5 Morale • +6 Hype",
                    cashDelta = -30_000L,
                    reputationDelta = 4,
                    commissionDelta = 7,
                    hypeDelta = 6,
                    moraleDelta = 5,
                    rivalryHeatDelta = 10,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${a.name}'s MANAGER: \"Fair enough. With uniformed barriers between both camps, we're ready to put on a clinic.\"",
                    resolutionSummary = "A heavy private buffer kept both camps calm and satisfied VIP sponsors watching backstage."
                ),
                CrisisOption(
                    id = "wi2_no_penalty_hype",
                    label = "Dismiss With Verbal Warning & Air Raw Footage",
                    consequenceHint = "+14 Hype • +18 Heat • -10 Trust • -2 Rep",
                    cashDelta = 0L,
                    reputationDelta = -2,
                    commissionDelta = -10,
                    hypeDelta = 14,
                    moraleDelta = 4,
                    rivalryHeatDelta = 18,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "PODCAST HOST: \"Pure chaos at the weigh-ins — that clip just doubled the trending chart overnight!\"",
                    resolutionSummary = "Raw hallway footage drove massive buzz, though the commission logged a formal warning on the promotion's file."
                )
            )
        ),

        // 5. CONTRACT HOLDOUT — PPV Points Ultimatum
        Crisis(
            id = "cr_holdout_ppv_${week}",
            week = week,
            title = "Contract Holdout: Locker Room Ultimatum",
            description = "Ten days before fight night, ${a.name}'s manager refuses to board the charter flight unless the promotion immediately pays a $120K appearance kicker and bumps PPV backend upside.",
            severity = CrisisSeverity.HIGH.name,
            category = "HOLDOUT",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "EXECUTIVE WAR ROOM • PHONE LINE",
            dialogue = listOf(
                "${a.name}'s AGENT: \"You're selling out the arena off my client's name. Pay $120K up front or start warming up a replacement.\"",
                "CFO: \"Our margins can absorb a restructuring bonus, Commissioner, or we can call their bluff and invoke exclusivity.\"",
                "${b.name}: \"Tell him stop hiding behind his lawyer and get on the plane. I didn't train ten weeks for a no-show.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "co1_pay_bonus",
                    label = "Wire $120K Appearance Kicker Now",
                    consequenceHint = "-$120K • +16 Morale • +10 Hype • +3 Rep",
                    cashDelta = -120_000L,
                    reputationDelta = 3,
                    commissionDelta = 2,
                    hypeDelta = 10,
                    moraleDelta = 16,
                    rivalryHeatDelta = 6,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "${a.name}: \"Wheels up in twenty. Thanks for stepping up like a real promoter.\"",
                    resolutionSummary = "Paying the restructure locked in the main event and thrilled the locker room — though agents took note."
                ),
                CrisisOption(
                    id = "co1_compromise",
                    label = "Offer $50K Performance Bonus Escalator",
                    consequenceHint = "-$50K • +6 Morale • +6 Hype • +4 Trust",
                    cashDelta = -50_000L,
                    reputationDelta = 4,
                    commissionDelta = 4,
                    hypeDelta = 6,
                    moraleDelta = 6,
                    rivalryHeatDelta = 8,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${a.name}'s AGENT: \"Fifty guaranteed if he delivers a finish. We accept — he's boarding the flight.\"",
                    resolutionSummary = "A smart incentive bridge protected cashflow while keeping the headliner motivated for a finish."
                ),
                CrisisOption(
                    id = "co1_enforce_contract",
                    label = "Enforce Exclusivity & Threaten 6-Wk Freeze",
                    consequenceHint = "$0 cash • -18 Morale • -8 Hype • -4 Rep",
                    cashDelta = 0L,
                    reputationDelta = -4,
                    commissionDelta = 3,
                    hypeDelta = -8,
                    moraleDelta = -18,
                    suspendFighterWeeks = 2,
                    rivalryHeatDelta = 10,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "${a.name}: \"You win this round on paper. Just remember fighters talk — and free agency comes fast.\"",
                    resolutionSummary = "Legal held the contract line cleanly, saving six figures but chilling roster relations."
                )
            )
        ),

        // 6. CONTRACT HOLDOUT — Open-Workout Walkout
        Crisis(
            id = "cr_holdout_walkout_${week}",
            week = week,
            title = "Open-Workout Walkout & Media Blackout",
            description = "${b.name} abruptly walks off the open-workout stage in front of 2,000 fans, citing unequal promotion vs. ${a.name} and demanding renegotiated win-bonus parity before signing bout posters.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "HOLDOUT",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "OPEN WORKOUT PLAZA",
            dialogue = listOf(
                "${b.name}: \"Every billboard has his face in giant print while I carry half the ticket sales. Treat me like a headliner or find another dance partner.\"",
                "MARKETING DIRECTOR: \"Sponsors just called — the VIP signing booth is packed with empty chairs and frustrated fans.\"",
                "LEGAL COUNSEL: \"Media appearance obligations are explicitly written into Paragraph 7 of his promotional agreement.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "co2_parity_promo",
                    label = "Fund Co-Headliner Billboard Blitz ($45K)",
                    consequenceHint = "-$45K • +14 Morale • +12 Hype • +5 Rep",
                    cashDelta = -45_000L,
                    reputationDelta = 5,
                    commissionDelta = 3,
                    hypeDelta = 12,
                    moraleDelta = 14,
                    rivalryHeatDelta = 12,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "${b.name}: \"Now that's how you market a world-class contender. Grab a mic — let's sell out the building.\"",
                    resolutionSummary = "Fresh digital posters and a quick $45K ad buy turned a potential PR headache into dual-star momentum."
                ),
                CrisisOption(
                    id = "co2_dock_fee",
                    label = "Invoke Media Fine ($25K) & Run Fan Q&A",
                    consequenceHint = "+$25K fine • -12 Morale • -5 Hype • +5 Trust",
                    cashDelta = 25_000L,
                    reputationDelta = -1,
                    commissionDelta = 5,
                    hypeDelta = -5,
                    moraleDelta = -12,
                    fineAmount = 25_000L,
                    rivalryHeatDelta = 6,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "${b.name}: \"Take the twenty-five out of my purse. I'll do my talking when the bell sounds.\"",
                    resolutionSummary = "Contract enforcement protected sponsor obligations, though ${b.name} retreated into cold silence for the week."
                ),
                CrisisOption(
                    id = "co2_fan_refund",
                    label = "Upgrade Opponent Merch Split & Free Fan Photos",
                    consequenceHint = "-$18K • +8 Morale • +6 Hype • +6 Rep",
                    cashDelta = -18_000L,
                    reputationDelta = 6,
                    commissionDelta = 2,
                    hypeDelta = 6,
                    moraleDelta = 8,
                    rivalryHeatDelta = 4,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "FAN SECTION: \"Chants echoed through the plaza once ${b.name} walked back out signing gloves for an hour straight.\"",
                    resolutionSummary = "Sharing merch revenue turned an awkward walkout into a beloved fan moment with soaring goodwill."
                )
            )
        )
    )
}
