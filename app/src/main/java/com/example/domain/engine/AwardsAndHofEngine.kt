package com.example.domain.engine

import com.example.domain.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object AwardsAndHofEngine {

    fun isRetirementFlagged(f: Fighter): Boolean =
        f.statusEnum != FighterStatus.RETIRED && (f.age >= 36 || f.consecutiveKoLosses >= 3)

    fun isHofEligibleLegend(state: GameState, f: Fighter): Boolean {
        val peakStar = max(f.drawPower, f.peakStarPower)
        val divDefenses = state.divisions.firstOrNull { it.championId == f.id }?.titleDefenses ?: 0
        val totalDefenses = max(f.careerTitleDefenses, divDefenses)
        return totalDefenses >= 3 || peakStar >= 85 || f.isChampion || f.record.wins >= 18
    }

    fun calculateAnnualCeremony(state: GameState, year: Int): AnnualAwardsCeremony {
        val results = state.history.boutResults
        val discWinners = Discipline.entries.map { disc ->
            val pool = state.roster.filter { it.disciplineEnum == disc && it.statusEnum != FighterStatus.RETIRED }
            val best = pool.maxByOrNull { fighterAwardScore(state, it) }
            val defs = best?.let { f -> max(f.careerTitleDefenses, state.divisions.firstOrNull { it.championId == f.id }?.titleDefenses ?: 0) } ?: 0
            val finishPct = if (best != null && best.record.wins > 0) {
                ((best.record.koWins + best.record.subWins) * 100) / best.record.wins
            } else 0
            AwardWinnerEntry(
                category = "Fighter of the Year",
                discipline = disc.name,
                winnerName = best?.name ?: "TBD",
                detail = if (best != null) "${best.record.display} • $defs Defenses • $finishPct% Finish Rate" else "No active contenders",
                scoreLabel = if (best != null) "${fighterAwardScore(state, best)} PTS" else "—"
            )
        }

        // Fight of the Year
        val fotyBout = results.maxByOrNull { it.excitementScore }
        val foty = fotyBout?.let { "${it.redFighterName} vs ${it.blueFighterName}" }
            ?: run {
                val c = state.roster.filter { it.isChampion }.take(2)
                if (c.size == 2) "${c[0].name} vs ${c[1].name} (Projected Classic)" else "Season Showcase Pending"
            }
        val fotyDetail = fotyBout?.let {
            "${it.eventTitle} • Excitement ${it.excitementScore}/99 • ${it.method} (R${it.finishRound})"
        } ?: "Complete live Fight Night cards to crown Fight of the Year"

        // Knockout of the Year
        val koBout = results.filter { it.method in setOf("KO", "TKO") }.maxByOrNull { it.excitementScore }
        val koName = koBout?.winnerName ?: state.roster.maxByOrNull { it.record.koWins }?.name ?: "TBD"
        val koDetail = koBout?.let {
            "${it.method} over ${if (it.winnerId == it.redFighterId) it.blueFighterName else it.redFighterName} • R${it.finishRound} (${it.finishClock})"
        } ?: "Leading KO artist on roster"

        // Submission of the Year
        val subBout = results.filter { it.method == "SUBMISSION" }.maxByOrNull { it.excitementScore }
        val subName = subBout?.winnerName ?: state.roster.maxByOrNull { it.record.subWins }?.name ?: "TBD"
        val subDetail = subBout?.let {
            "SUB over ${if (it.winnerId == it.redFighterId) it.blueFighterName else it.redFighterName} • R${it.finishRound} (${it.finishClock})"
        } ?: "Leading submission specialist on roster"

        // Upset of the Year (biggest ranking gap or overall delta)
        val upsetBout = results.filter { it.winnerId != null }.maxByOrNull { r ->
            val w = state.roster.firstOrNull { it.id == r.winnerId }
            val lId = if (r.winnerId == r.redFighterId) r.blueFighterId else r.redFighterId
            val l = state.roster.firstOrNull { it.id == lId }
            if (w != null && l != null) (w.ranking - l.ranking) + (l.overall - w.overall) else 0
        }
        val upsetName = upsetBout?.winnerName ?: "No Major Upset Logged Yet"
        val upsetDetail = upsetBout?.let {
            val lName = if (it.winnerId == it.redFighterId) it.blueFighterName else it.redFighterName
            "Shocked $lName via ${it.method} (R${it.finishRound}) at ${it.eventTitle}"
        } ?: "Book rank mismatches to crown the year's biggest underdog"

        val reportCard = buildReportCard(state, year)
        return AnnualAwardsCeremony(
            id = DynastyEngine.uid("awd"),
            year = year,
            weekHeld = state.promotion.week,
            disciplineAwards = discWinners,
            fightOfTheYear = foty,
            fightOfTheYearDetail = fotyDetail,
            koOfTheYear = koName,
            koOfTheYearDetail = koDetail,
            submissionOfTheYear = subName,
            submissionOfTheYearDetail = subDetail,
            upsetOfTheYear = upsetName,
            upsetOfTheYearDetail = upsetDetail,
            reportCard = reportCard
        )
    }

    private fun buildReportCard(state: GameState, year: Int): PromoterReportCard {
        val net = state.finances.totalRevenue - state.finances.totalExpenses
        val profitScore = when {
            net >= 2_500_000L -> 98
            net >= 1_200_000L -> 90
            net >= 400_000L -> 80
            net >= 0L -> 70
            net >= -500_000L -> 55
            else -> 38
        }
        val totalCards = max(1, state.events.size)
        val doneCards = state.events.count { it.completed }
        val compScore = ((doneCards.toDouble() / totalCards.toDouble()) * 75.0 + state.promotion.commissionStanding * 0.25)
            .roundToInt().coerceIn(35, 99)
        val avgMorale = state.roster.filter { it.statusEnum == FighterStatus.ACTIVE }
            .map { it.morale }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 75
        val satScore = ((avgMorale * 0.65) + (state.media.socialSentiment * 0.35)).roundToInt().coerceIn(30, 99)
        val avg = ((profitScore + compScore + satScore) / 3.0).roundToInt()
        val (grade, perkTitle, perkDesc) = when {
            avg >= 93 -> Triple("S+", "Sovereign Dynasty Aura", "+12% PPV buyrate & +8% sponsor bonus for Year ${year + 1}")
            avg >= 86 -> Triple("S", "Golden Era Syndicate", "+8% PPV buyrate & +5 locker-room morale boost")
            avg >= 80 -> Triple("A+", "Prime-Time Powerhouse", "+$25K weekly broadcast sponsor bonus")
            avg >= 74 -> Triple("A", "Rising Global Brand", "+5% ticket gate demand across all cities")
            avg >= 66 -> Triple("B", "Steady Matchmaker", "+3 Commission Standing & solid renewal terms")
            avg >= 58 -> Triple("C", "Development Year", "No penalty — tighten event P&L margins next season")
            avg >= 48 -> Triple("D", "Restructuring Warning", "Board demands profitable PPV cards next year")
            else -> Triple("F", "Probation Mandate", "Emergency cuts recommended — improve morale & profits")
        }
        return PromoterReportCard(year, grade, profitScore, compScore, satScore, perkTitle, perkDesc)
    }

    fun triggerDecemberAwards(state: GameState, year: Int = state.promotion.year): Pair<GameState, AnnualAwardsCeremony> {
        val ceremony = calculateAnnualCeremony(state, year)
        val repBonus = when (ceremony.reportCard.grade) {
            "S+", "S" -> 5
            "A+", "A" -> 3
            "B" -> 1
            else -> 0
        }
        val weeklyBonus = if (ceremony.reportCard.grade in setOf("S+", "S", "A+")) 25_000L else 0L
        val headline = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "AWARDS",
            "$year Combat Awards Gala: Grade ${ceremony.reportCard.grade} (${ceremony.reportCard.perkTitle})",
            "Fight of the Year: ${ceremony.fightOfTheYear} • Unlocked perk: ${ceremony.reportCard.perkDescription}"
        )
        val updated = state.copy(
            promotion = state.promotion.copy(reputation = (state.promotion.reputation + repBonus).coerceIn(10, 100)),
            finances = state.finances.copy(weeklySponsorIncome = state.finances.weeklySponsorIncome + weeklyBonus),
            history = state.history.copy(
                annualAwards = (listOf(ceremony) + state.history.annualAwards.filterNot { it.year == year }).take(10),
                activePrestigePerk = "${ceremony.reportCard.perkTitle}: ${ceremony.reportCard.perkDescription}",
                milestones = (listOf("YR $year Awards Grade ${ceremony.reportCard.grade} — ${ceremony.reportCard.perkTitle}") + state.history.milestones).take(30)
            ),
            media = state.media.copy(headlines = (listOf(headline) + state.media.headlines).take(35)),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to ceremony
    }

    fun buildHofPreview(state: GameState, fighter: Fighter): HofInductionPreview {
        val div = state.divisions.firstOrNull { it.id == fighter.divisionId }
        val peakStar = max(fighter.drawPower, fighter.peakStarPower)
        val divDefs = state.divisions.firstOrNull { it.championId == fighter.id }?.titleDefenses ?: 0
        val totalDefs = max(fighter.careerTitleDefenses, divDefs)
        val titlesLabel = when {
            fighter.isChampion -> "${div?.shortName ?: fighter.weightClass} Champion ($totalDefs DEF)"
            totalDefs > 0 -> "Former Champion ($totalDefs DEF)"
            state.history.titleLineage.any { it.championName == fighter.name } -> "Former World Champion"
            else -> "Iconic ${fighter.disciplineEnum.shortCode} Legend"
        }
        val sigWins = state.history.boutResults
            .filter { it.winnerId == fighter.id }
            .sortedByDescending { it.excitementScore }
            .take(4)
            .map {
                val foe = if (it.redFighterId == fighter.id) it.blueFighterName else it.redFighterName
                "def. $foe — ${it.method} (R${it.finishRound}, ${it.eventTitle})"
            }
            .ifEmpty {
                listOf(
                    "${fighter.record.koWins} career KO/TKO stoppages across ${fighter.disciplineEnum.shortCode}",
                    "${fighter.record.subWins} career submission victories • Peak StarPower $peakStar"
                )
            }
        val lineage = state.history.titleLineage
            .filter { it.championName == fighter.name }
            .map { "WK ${it.wonWeek}: ${it.divisionName} (${it.defenses} Defenses)" }
            .ifEmpty { listOf(if (fighter.isChampion) "Reigning ${div?.name ?: fighter.weightClass} Champion" else "Ranked contender & headline draw") }
        val timeline = listOf(
            "Debuted as ${fighter.archetype} out of ${fighter.nationality}",
            "Reached career peak StarPower $peakStar (${fighter.overall} OVR)",
            "Career tally: ${fighter.record.display} (${fighter.record.koWins} KO • ${fighter.record.subWins} SUB)",
            if (fighter.statusEnum == FighterStatus.RETIRED) "Officially retired at age ${fighter.age}" else "Age ${fighter.age} — ${fighter.careerPhase}"
        )
        val defaultQuote = "For unforgettable wars, $totalDefs title defenses, and ${fighter.record.display} excellence in ${fighter.disciplineEnum.displayName}, \"${fighter.nickname}\" ${fighter.name} is enshrined forever."
        return HofInductionPreview(fighter, titlesLabel, timeline, sigWins, lineage, defaultQuote)
    }

    fun inductWithCustomPlaque(state: GameState, fighterId: String, customTribute: String): Pair<GameState, String> {
        val fighter = state.roster.firstOrNull { it.id == fighterId } ?: return state to "Fighter not found."
        if (state.history.hallOfFame.any { it.fighterId == fighterId }) return state to "${fighter.name} is already inducted."
        val preview = buildHofPreview(state, fighter)
        val quote = customTribute.trim().ifBlank { preview.defaultTribute }
        val peakStar = max(fighter.drawPower, fighter.peakStarPower)
        val divDefs = state.divisions.firstOrNull { it.championId == fighter.id }?.titleDefenses ?: 0
        val totalDefs = max(fighter.careerTitleDefenses, divDefs)
        val entry = HallOfFameEntry(
            id = DynastyEngine.uid("hof"),
            fighterId = fighter.id,
            fighterName = fighter.name,
            nickname = fighter.nickname,
            discipline = fighter.primaryDiscipline,
            recordDisplay = fighter.record.display,
            titlesLabel = preview.titlesLabel,
            inductedWeek = state.promotion.week,
            inductionQuote = quote,
            careerPeakStarPower = peakStar,
            titleDefensesCount = totalDefs,
            signatureWins = preview.signatureWins
        )
        val headline = Headline(
            DynastyEngine.uid("hd"), state.promotion.week, "LEGACY",
            "HALL OF FAME: ${fighter.name} Enshrined!",
            quote
        )
        val updated = state.copy(
            promotion = state.promotion.copy(reputation = (state.promotion.reputation + 5).coerceIn(10, 100)),
            history = state.history.copy(
                hallOfFame = listOf(entry) + state.history.hallOfFame,
                hofInductionQueue = state.history.hofInductionQueue.filterNot { it == fighterId },
                milestones = (listOf("WK ${state.promotion.week}: ${fighter.name} enshrined in Hall of Fame!") + state.history.milestones).take(35)
            ),
            media = state.media.copy(headlines = (listOf(headline) + state.media.headlines).take(35)),
            savedAtMillis = System.currentTimeMillis()
        )
        return updated to "${fighter.name} permanently enshrined in the Hall of Fame (+5 Rep)!"
    }

    private fun fighterAwardScore(state: GameState, f: Fighter): Int {
        val defs = max(f.careerTitleDefenses, state.divisions.firstOrNull { it.championId == f.id }?.titleDefenses ?: 0)
        val finRate = if (f.record.wins > 0) ((f.record.koWins + f.record.subWins) * 100) / f.record.wins else 0
        val rankBonus = if (f.isChampion) 30 else (18 - f.ranking.coerceIn(1, 16))
        return defs * 22 + (finRate / 3) + rankBonus + (f.overall / 2) + max(0, f.streak) * 8 + (f.drawPower / 5)
    }
}
