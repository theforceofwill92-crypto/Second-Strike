package com.example.domain.engine

import com.example.domain.model.*

internal object CrisisTemplatesPart2B {

    fun build(
        week: Int,
        a: Fighter,
        b: Fighter,
        event: FightEvent?
    ): List<Crisis> = listOf(
        // 19. JUDGE CORRUPTION ALLEGATION — Viral Dinner Photo
        Crisis(
            id = "cr_judge_dinner_${week}",
            week = week,
            title = "Judge Scandal: Dinner Photo With Manager",
            description = "A ringside reporter snaps a photo of an assigned main-event judge laughing over steaks with ${a.name}'s longtime manager 24 hours before walkouts. ${b.name} demands immediate replacement.",
            severity = CrisisSeverity.HIGH.name,
            category = "JUDGE SCANDAL",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "ETHICS BOARD • EMERGENCY CALL",
            dialogue = listOf(
                "${b.name}: \"I'm not leaving my career in the hands of a guy eating surf-and-turf with the other corner!\"",
                "${a.name}'s MANAGER: \"They were old gym buddies saying hello for five minutes — total nothing-burger.\"",
                "ETHICS CHAIR: \"Even the appearance of bias wrecks credibility. How do we handle Saturday's judging panel?\""
            ),
            options = listOf(
                CrisisOption(
                    id = "jg1_recuse_judge",
                    label = "Recuse Judge & Fly In Independent Official",
                    consequenceHint = "-$35K travel • +15 Trust • +10 Morale • +7 Rep",
                    cashDelta = -35_000L,
                    reputationDelta = 7,
                    commissionDelta = 15,
                    hypeDelta = 6,
                    moraleDelta = 10,
                    rivalryHeatDelta = 8,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "${b.name}: \"Appreciate the integrity. Now let's settle this clean in the center of the canvas.\"",
                    resolutionSummary = "Replacing the official overnight defused the scandal completely and cemented gold-standard trust."
                ),
                CrisisOption(
                    id = "jg1_open_audit",
                    label = "Keep Official Under Public Score Transparency",
                    consequenceHint = "$0 cash • -12 Trust • +12 Heat • -14 Morale",
                    cashDelta = 0L,
                    reputationDelta = -6,
                    commissionDelta = -12,
                    hypeDelta = 12,
                    moraleDelta = -14,
                    rivalryHeatDelta = 16,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "PRESS ROW: \"Every round card gets tweeted live — fans are watching that judge under a microscope.\"",
                    resolutionSummary = "Refusing to blink sparked heated controversy and drove massive ratings, but bruised commission faith."
                ),
                CrisisOption(
                    id = "jg1_mutual_panel",
                    label = "Let Both Camps Co-Approve Backup Judge",
                    consequenceHint = "-$20K fees • +10 Trust • +6 Morale • +5 Rep",
                    cashDelta = -20_000L,
                    reputationDelta = 5,
                    commissionDelta = 10,
                    hypeDelta = 4,
                    moraleDelta = 6,
                    rivalryHeatDelta = 4,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "ETHICS CHAIR: \"Signed approval from both corners eliminates every excuse after the final bell.\"",
                    resolutionSummary = "Jointly approving the replacement turned a PR landmine into a textbook regulatory showcase."
                )
            )
        ),

        // 20. JUDGE CORRUPTION ALLEGATION — Suspicious Betting Pattern
        Crisis(
            id = "cr_judge_scoring_${week}",
            week = week,
            title = "Judge Scandal: Split-Decision Betting Alert",
            description = "An integrity monitor flags unusual prop bets placed on a 'Split Decision' outcome tied to a judge who scored two controversial cards for ${b.name}'s camp this year.",
            severity = CrisisSeverity.HIGH.name,
            category = "JUDGE SCANDAL",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "GAMING INTEGRITY DESK",
            dialogue = listOf(
                "INTEGRITY MONITOR: \"Sportsbooks paused decision props ten minutes ago pending your regulatory statement.\"",
                "${a.name}: \"I'm knocking him out so the judges stay unemployed anyway — just keep clean eyes ringside!\"",
                "CHIEF REGULATOR: \"If we don't act visibly, state gaming boards could hold up licensing next quarter.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "jg2_suspend_probe",
                    label = "Suspend Judge & Open Independent Audit ($45K)",
                    consequenceHint = "-$45K • +16 Trust • +8 Rep • +4 Morale",
                    cashDelta = -45_000L,
                    reputationDelta = 8,
                    commissionDelta = 16,
                    hypeDelta = 5,
                    moraleDelta = 4,
                    rivalryHeatDelta = 6,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "GAMING BOARD: \"Markets reopened immediately. Zero tolerance earned full regulatory protection.\"",
                    resolutionSummary = "A decisive external audit calmed sportsbooks and elevated the league's integrity rating nationwide."
                ),
                CrisisOption(
                    id = "jg2_fine_ban_books",
                    label = "Reassign Judge & Fine Internal Compliance $50K",
                    consequenceHint = "+$50K penalty • +9 Trust • -4 Rep • +8 Heat",
                    cashDelta = 50_000L,
                    reputationDelta = -4,
                    commissionDelta = 9,
                    hypeDelta = 4,
                    moraleDelta = -4,
                    rivalryHeatDelta = 8,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "SPOKESPERSON: \"Internal oversight rules updated immediately — clean panel seated for Saturday.\"",
                    resolutionSummary = "Keeping the review internal saved time and collected fines, though journalists pressed for deeper answers."
                ),
                CrisisOption(
                    id = "jg2_live_open_scoring",
                    label = "Approve Experimental Live Open Scoring",
                    consequenceHint = "-$15K display • +14 Hype • +6 Trust • +10 Heat",
                    cashDelta = -15_000L,
                    reputationDelta = 6,
                    commissionDelta = 6,
                    hypeDelta = 14,
                    moraleDelta = 8,
                    rivalryHeatDelta = 10,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "CROWD MIC: \"Reading scores after every round lit up the arena — corners know exactly when to push!\"",
                    resolutionSummary = "Transparent round-by-round open scoring became an instant fan sensation and silenced corruption talk."
                )
            )
        ),

        // 21. RIVAL PROMOTION POACHING — Secret Hotel Offer
        Crisis(
            id = "cr_poach_secret_${week}",
            week = week,
            title = "Rival Poaching: Secret $400K Hotel Pitch",
            description = "Fight-week security spots a rival promoter slipping a confidential $400K guarantee packet under ${a.name}'s hotel room door before contract renewal talks even begin.",
            severity = CrisisSeverity.HIGH.name,
            category = "POACHING",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "FIGHTER HOTEL • LOBBY CAM",
            dialogue = listOf(
                "${a.name}: \"I'm not leaving behind your back — I'm just telling you what the market thinks I'm worth now.\"",
                "RIVAL SCOUT (leaked text): \"One signature when your option closes and you headline Dubai for double.\"",
                "CFO: \"Counter with an upfront extension bonus, enforce tampering injunctions, or call their bluff.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "po1_match_bonus",
                    label = "Sign Immediate $110K Retention Bonus",
                    consequenceHint = "-$110K • +18 Morale • +10 Hype • +6 Rep",
                    cashDelta = -110_000L,
                    reputationDelta = 6,
                    commissionDelta = 4,
                    hypeDelta = 10,
                    moraleDelta = 18,
                    rivalryHeatDelta = 6,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "${a.name}: \"Loyalty runs both ways. I'm finishing my legacy right under this banner!\"",
                    resolutionSummary = "Locking in your marquee star stunned the rival syndicate and electrified locker-room confidence."
                ),
                CrisisOption(
                    id = "po1_tampering_suit",
                    label = "File Anti-Tampering Injunction (+$65K Settlement)",
                    consequenceHint = "+$65K • +9 Trust • -12 Morale • +4 Rep",
                    cashDelta = 65_000L,
                    reputationDelta = 4,
                    commissionDelta = 9,
                    hypeDelta = 2,
                    moraleDelta = -12,
                    rivalryHeatDelta = 10,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "LEGAL COUNSEL: \"Rival promoter backed off with a signed settlement check by 5 PM.\"",
                    resolutionSummary = "Tough legal defense turned tampering into cash profit, though contract negotiations turned frostier."
                ),
                CrisisOption(
                    id = "po1_public_bid_war",
                    label = "Tease Open Bidding & Promote 'Franchise Loyalty'",
                    consequenceHint = "$0 cash • +14 Hype • +14 Heat • -5 Trust",
                    cashDelta = 0L,
                    reputationDelta = -2,
                    commissionDelta = -5,
                    hypeDelta = 14,
                    moraleDelta = 6,
                    rivalryHeatDelta = 14,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "SOCIAL FEED: \"Will ${a.name} stay or defect? The entire combat world is locked to Saturday's post-fight mic!\"",
                    resolutionSummary = "Turning free-agency drama into public theater sent post-fight interview ratings through the roof."
                )
            )
        ),

        // 22. RIVAL PROMOTION POACHING — Package Deal Threat
        Crisis(
            id = "cr_poach_mass_${week}",
            week = week,
            title = "Rival Poaching: 3-Fighter Package Raid",
            description = "A super-agent representing ${b.name} and two rising contenders warns they'll walk together to a venture-backed startup league unless you improve baseline show purses across the card.",
            severity = CrisisSeverity.MEDIUM.name,
            category = "POACHING",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "AGENT SUMMIT • CONFERENCE ROOM",
            dialogue = listOf(
                "SUPER-AGENT: \"Three ranked draws, one negotiation table. Match the rival's startup purses or build from scratch.\"",
                "${b.name}: \"All we want is respect that matches the stadium gates we help fill every quarter.\"",
                "CFO: \"A selective roster raise stabilizes morale without wrecking payroll forecasts.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "po2_roster_raise",
                    label = "Fund $90K Tiered Purse Escalator Pool",
                    consequenceHint = "-$90K • +16 Morale • +8 Rep • +6 Trust",
                    cashDelta = -90_000L,
                    reputationDelta = 8,
                    commissionDelta = 6,
                    hypeDelta = 8,
                    moraleDelta = 16,
                    rivalryHeatDelta = 6,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "SUPER-AGENT: \"Every client signed for four more bouts. Best meeting we've had all year.\"",
                    resolutionSummary = "Upgrading fighter incentives cemented long-term roster stability and earned rave industry headlines."
                ),
                CrisisOption(
                    id = "po2_split_agent",
                    label = "Keep ${b.name} ($50K) & Let Others Test Market",
                    consequenceHint = "-$50K • +4 Morale • -4 Rep • +4 Trust",
                    cashDelta = -50_000L,
                    reputationDelta = -4,
                    commissionDelta = 4,
                    hypeDelta = 3,
                    moraleDelta = 4,
                    rivalryHeatDelta = 8,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "${b.name}: \"Glad we got my deal locked — let's keep stacking headliners.\"",
                    resolutionSummary = "Targeting your anchor star protected cash reserves while risking minor depth turnover."
                ),
                CrisisOption(
                    id = "po2_call_bluff",
                    label = "Call the Bluff & Stand Firm on Payroll",
                    consequenceHint = "$0 cash • -16 Morale • -6 Rep • +3 Trust",
                    cashDelta = 0L,
                    reputationDelta = -6,
                    commissionDelta = 3,
                    hypeDelta = -4,
                    moraleDelta = -16,
                    rivalryHeatDelta = 10,
                    toneTag = "HARDLINE",
                    outcomeDialogue = "SUPER-AGENT: \"We'll remember this door stayed closed the moment exclusivity ends.\"",
                    resolutionSummary = "Holding payroll discipline saved immediate cash, though unrest rippled through the mid-card."
                )
            )
        ),

        // 23. FAILED PRE-FIGHT MEDICAL SCAN — Retinal Shadow MRI
        Crisis(
            id = "cr_med_mri_${week}",
            week = week,
            title = "Medical Scan Alert: Inconclusive Retinal Shadow",
            description = "Seventy-two hours out, routine pre-fight MRI imaging flags a faint retinal shadow on ${a.name}. The ringside specialist recommends an urgent second opinion before clearing him to strike.",
            severity = CrisisSeverity.HIGH.name,
            category = "MEDICAL SCAN",
            relatedFighterId = a.id,
            relatedOpponentId = b.id,
            relatedEventId = event?.id,
            speakerTag = "DIAGNOSTIC LAB • EMERGENCY ALERT",
            dialogue = listOf(
                "OPHTHALMOLOGIST: \"Could be harmless scan artifact, could be early detachment. I cannot sign clearance without a repeat scan.\"",
                "${a.name}: \"My vision is 20/15 — I'm seeing jab feints clear across the room! Don't yank my purse!\"",
                "COMMISSION DOCTOR: \"Put safety first and you earn lifelong trust. Rush this and the liability is catastrophic.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "md1_rush_specialist",
                    label = "Fly In Top Eye Specialist ($45K Rush Scan)",
                    consequenceHint = "-$45K • +12 Trust • +10 Morale • +8 Hype",
                    cashDelta = -45_000L,
                    reputationDelta = 6,
                    commissionDelta = 12,
                    hypeDelta = 8,
                    moraleDelta = 10,
                    rivalryHeatDelta = 6,
                    toneTag = "CASH OUT",
                    outcomeDialogue = "SPECIALIST: \"High-res follow-up came back completely clean — minor motion artifact only. Cleared!\"",
                    resolutionSummary = "Investing in elite diagnostics verified clean eyesight and kept the bout alive safely."
                ),
                CrisisOption(
                    id = "md1_hold_out",
                    label = "Place on 4-Week Precautionary Medical Hold",
                    consequenceHint = "-$70K refunds • +16 Trust • +7 Rep • -12 Hype",
                    cashDelta = -70_000L,
                    reputationDelta = 7,
                    commissionDelta = 16,
                    hypeDelta = -12,
                    moraleDelta = -4,
                    injureFighterWeeks = 4,
                    rivalryHeatDelta = 8,
                    toneTag = "SAFE PLAY",
                    outcomeDialogue = "COMMISSION CHAIR: \"Textbook ethical leadership. We'll prioritize your future licensing every time.\"",
                    resolutionSummary = "Pulling the fighter protected long-term health and earned towering praise from every state regulator."
                ),
                CrisisOption(
                    id = "md1_waiver_gamble",
                    label = "Lobby For Signed Waiver & Proceed",
                    consequenceHint = "+$25K save • -18 Trust • -8 Rep • +10 Hype",
                    cashDelta = 25_000L,
                    reputationDelta = -8,
                    commissionDelta = -18,
                    hypeDelta = 10,
                    moraleDelta = -8,
                    rivalryHeatDelta = 12,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "COMMISSION DOCTOR: \"I'm putting my formal objection on the permanent record right now.\"",
                    resolutionSummary = "The bout stayed on for short-term revenue, but regulators slapped the promotion with intense scrutiny."
                )
            )
        ),

        // 24. FAILED PRE-FIGHT MEDICAL SCAN — Irregular EKG Spike
        Crisis(
            id = "cr_med_ekg_${week}",
            week = week,
            title = "Medical Scan Alert: Irregular Pre-Fight EKG",
            description = "During mandatory final physicals, ${b.name}'s resting EKG shows a brief cardiac arrhythmia spike linked to aggressive dehydration. Doctors demand immediate clearance action before weigh-ins.",
            severity = CrisisSeverity.HIGH.name,
            category = "MEDICAL SCAN",
            relatedFighterId = b.id,
            relatedOpponentId = a.id,
            relatedEventId = event?.id,
            speakerTag = "COMMISSION CLINIC • CODE YELLOW",
            dialogue = listOf(
                "CARDIOLOGIST: \"Electrolyte depletion can trigger false spikes — or real danger. Do we rehydrate and retest, or shut him down?\"",
                "${b.name}: \"I'm dizzy from cutting twenty pounds since Monday, doc. Give me IV clearance or let me rest.\"",
                "${a.name}: \"Hope he's healthy — I want to beat him at 100%, never with something scary happening ringside.\""
            ),
            options = listOf(
                CrisisOption(
                    id = "md2_iv_retest",
                    label = "Supervised Rehydration & Catchweight Retest ($38K)",
                    consequenceHint = "-$38K • +11 Trust • +12 Morale • +5 Rep",
                    cashDelta = -38_000L,
                    reputationDelta = 5,
                    commissionDelta = 11,
                    hypeDelta = 4,
                    moraleDelta = 12,
                    rivalryHeatDelta = 6,
                    toneTag = "DIPLOMATIC",
                    outcomeDialogue = "CARDIOLOGIST: \"Normal sinus rhythm restored after fluids! Approved safely at catchweight.\"",
                    resolutionSummary = "Medical-first rehydration stabilized the athlete cleanly and won respect from both corners."
                ),
                CrisisOption(
                    id = "md2_cancel_medical",
                    label = "Cancel Bout & Grant 3-Week Cardiac Hold",
                    consequenceHint = "-$65K refunds • +17 Trust • +8 Rep • -14 Hype",
                    cashDelta = -65_000L,
                    reputationDelta = 8,
                    commissionDelta = 17,
                    hypeDelta = -14,
                    moraleDelta = 4,
                    injureFighterWeeks = 3,
                    rivalryHeatDelta = 4,
                    toneTag = "SAFE PLAY",
                    outcomeDialogue = "${b.name}: \"Tough pill financially, but thank you for putting my life over a fight card.\"",
                    resolutionSummary = "Pulling the bout set the gold standard for athlete health across the entire combat industry."
                ),
                CrisisOption(
                    id = "md2_private_doc",
                    label = "Hire Fast-Track Private Clearance ($25K)",
                    consequenceHint = "-$25K • -14 Trust • +10 Hype • -6 Rep",
                    cashDelta = -25_000L,
                    reputationDelta = -6,
                    commissionDelta = -14,
                    hypeDelta = 10,
                    moraleDelta = -6,
                    rivalryHeatDelta = 10,
                    toneTag = "SHOWMAN",
                    outcomeDialogue = "PRESS ROW: \"Critics are asking why the card refused to pause for an independent hospital panel.\"",
                    resolutionSummary = "Keeping the fight alive salvaged PPV revenue, though press backlash lingered over medical haste."
                )
            )
        )
    )
}
