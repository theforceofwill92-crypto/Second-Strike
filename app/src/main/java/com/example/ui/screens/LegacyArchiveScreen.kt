package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.AwardsAndHofEngine
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.LegacyRecordsEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LegacyArchiveScreen(
    state: GameState,
    saveSlots: List<com.example.data.persistence.SaveSlotSummary> = emptyList(),
    activeSlotId: String = "slot_1",
    onSwitchSlot: (String) -> Unit = {},
    onSaveToSlot: (String) -> Unit = {},
    onRenameSlot: (String, String) -> Unit = { _, _ -> },
    onDeleteSlot: (String) -> Unit = {},
    onOpenHofInduction: (String) -> Unit,
    onRunAwardsGala: () -> Unit,
    onOpenLifecycleReport: (AnnualLifecycleReport) -> Unit = {},
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetDynasty: () -> Unit
) {
    var section by remember { mutableStateOf(0) } // 0=HOF, 1=Lineage, 2=Records, 3=Data, 4=Awards Gala, 5=Universe Log
    var disciplineFilter by remember { mutableStateOf<Discipline?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    val hofCandidates = remember(state.roster, state.history.hallOfFame) { LegacyRecordsEngine.eligibleHofCandidates(state) }
    val timelines = remember(state.divisions, state.history.titleLineage, disciplineFilter) {
        LegacyRecordsEngine.buildDivisionTimelines(state, disciplineFilter)
    }
    val fastest = remember(state.history.boutResults) { LegacyRecordsEngine.fastestFinishes(state) }
    val longestReigns = remember(state.divisions, state.history.titleLineage, state.roster) { LegacyRecordsEngine.longestTitleReigns(state) }
    val topPpvs = remember(state.events) { LegacyRecordsEngine.highestGrossingPpvs(state) }
    val liveCeremony = remember(state.roster, state.history.boutResults, state.finances, state.promotion.year) {
        state.history.annualAwards.firstOrNull { it.year == state.promotion.year }
            ?: AwardsAndHofEngine.calculateAnnualCeremony(state, state.promotion.year)
    }
    val isCurrentYearHeld = state.history.annualAwards.any { it.year == state.promotion.year }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("LEGACY ARCHIVES", style = MaterialTheme.typography.headlineMedium, color = Slate50)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { BroadcastFilterChip("AWARDS GALA", section == 4, Amber400) { section = 4 } }
                item { BroadcastFilterChip("HALL OF FAME (${state.history.hallOfFame.size})", section == 0, Amber400) { section = 0 } }
                item { BroadcastFilterChip("UNIVERSE LOG (${state.history.annualLifecycleReports.size})", section == 5, Emerald400) { section = 5 } }
                item { BroadcastFilterChip("TITLE LINEAGE", section == 1, Emerald400) { section = 1 } }
                item { BroadcastFilterChip("RECORD BOOK", section == 2, Violet400) { section = 2 } }
                item { BroadcastFilterChip("SAVE / DATA", section == 3, Sky400) { section = 3 } }
            }
        }

        when (section) {
            // PERMANENT HALL OF FAME
            0 -> {
                item { SectionHeader(title = "Hall of Fame Legends (${state.history.hallOfFame.size})") }
                if (state.history.hallOfFame.isEmpty()) {
                    item {
                        EmptyBroadcastState(Icons.Filled.EmojiEvents, "First Class Pending", "Induct era-defining champions and icons below to enshrine them permanently.")
                    }
                } else {
                    items(state.history.hallOfFame, key = { it.id }) { hof ->
                        val disc = Discipline.entries.firstOrNull { it.name == hof.discipline } ?: Discipline.MMA
                        BroadcastCard(borderColor = Amber400, containerColor = Amber950.copy(alpha = 0.25f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    DisciplineBadge(disc)
                                    StatusBadge("INDUCTED WK ${hof.inductedWeek}", Slate950, Amber400)
                                }
                                Text(hof.recordDisplay, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = Amber400)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("${hof.fighterName} \"${hof.nickname}\"", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                            Text("${hof.titlesLabel} • Peak Star ${hof.careerPeakStarPower} • ${hof.titleDefensesCount} DEF", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                            Spacer(Modifier.height(4.dp))
                            Text("\"${hof.inductionQuote}\"", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic), color = Slate200)
                            if (hof.signatureWins.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Signature: ${hof.signatureWins.first()}", style = MaterialTheme.typography.labelSmall, color = Amber400.copy(alpha = 0.85f))
                            }
                        }
                    }
                }

                item { SectionHeader(title = "Eligible Nominees", subtitle = "Champions, icons, retiring legends (36+ or 3 KO skid)") }
                items(hofCandidates, key = { it.id }) { f ->
                    val retiringFlag = AwardsAndHofEngine.isRetirementFlagged(f)
                    val isQueued = f.id in state.history.hofInductionQueue
                    BroadcastCard(borderColor = if (isQueued) Amber400.copy(alpha = 0.75f) else if (retiringFlag) Rose400.copy(alpha = 0.5f) else Slate800) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    DisciplineBadge(f.disciplineEnum)
                                    if (isQueued) StatusBadge("HOF QUEUE", Slate950, Amber400)
                                    if (f.isChampion) StatusBadge("CHAMP", Amber400, Amber950)
                                    if (retiringFlag) StatusBadge(if (f.consecutiveKoLosses >= 3) "3 KO SKID" else "RETIRING", Rose400, Rose950)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(f.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                Text("${f.record.display} • Age ${f.age} • Star ${f.drawPower} • ${f.careerTitleDefenses} DEF", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                            Button(
                                onClick = { onOpenHofInduction(f.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("induct_hof_${f.id}")
                            ) {
                                Text("INDUCT", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // CHRONOLOGICAL TITLE LINEAGE TIMELINES
            1 -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { BroadcastFilterChip("ALL BELTS", disciplineFilter == null, Amber400) { disciplineFilter = null } }
                        items(Discipline.entries) { d ->
                            BroadcastFilterChip(d.shortCode, disciplineFilter == d, disciplineAccent(d)) { disciplineFilter = d }
                        }
                    }
                }
                items(timelines, key = { it.division.id }) { group ->
                    val disc = group.division.disciplineEnum
                    val currentChamp = state.roster.firstOrNull { it.id == group.division.championId }
                    BroadcastCard(borderColor = disciplineAccent(disc).copy(alpha = 0.45f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                DisciplineBadge(disc)
                                Text(group.division.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                            }
                            StatusBadge("${group.division.weightLimitLbs} LBS", Slate200, Slate800)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (group.entries.isEmpty()) {
                            Text("Reigning: ${currentChamp?.name ?: "VACANT"} (${group.division.titleDefenses} Defenses)", style = MaterialTheme.typography.labelSmall, color = Amber400)
                        } else {
                            group.entries.forEachIndexed { idx, entry ->
                                val isCurrent = entry.championName == currentChamp?.name && idx == group.entries.lastIndex
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                                    Box(
                                        modifier = Modifier.size(10.dp).clip(CircleShape)
                                            .background(if (isCurrent) Amber400 else Slate700)
                                            .border(1.dp, if (isCurrent) Slate50 else Slate500, CircleShape)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("WK ${entry.wonWeek}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = Slate500, modifier = Modifier.width(52.dp))
                                    Text(entry.championName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal), color = if (isCurrent) Amber400 else Slate200, modifier = Modifier.weight(1f))
                                    Text("${entry.defenses} DEF", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                            }
                        }
                    }
                }
            }

            // ALL-TIME RECORD BOOK
            2 -> {
                item { SectionHeader(title = "Fastest Finishes", subtitle = "Shortest stoppages in promotion history") }
                if (fastest.isEmpty()) {
                    item {
                        BroadcastCard { Text("Complete live Fight Night bouts to log fastest finishes.", style = MaterialTheme.typography.labelSmall, color = Slate400) }
                    }
                } else {
                    items(fastest, key = { it.bout.id }) { rec ->
                        BroadcastCard(borderColor = Rose400.copy(alpha = 0.45f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rec.bout.winnerName} (${rec.bout.method})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                    Text("${rec.bout.eventTitle} • R${rec.bout.finishRound} (${rec.bout.finishClock})", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                                StatusBadge("${rec.totalSeconds}s", Rose400, Rose950)
                            }
                        }
                    }
                }

                item { SectionHeader(title = "Longest Title Reigns", subtitle = "Ranked by successful championship defenses") }
                items(longestReigns) { reign ->
                    BroadcastCard(borderColor = if (reign.isActive) Amber400.copy(alpha = 0.5f) else Slate800) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                DisciplineBadge(reign.discipline)
                                Column {
                                    Text(reign.championName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                    Text("${reign.divisionName} • Won WK ${reign.wonWeek}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                            }
                            StatusBadge("${reign.defenses} DEF${if (reign.isActive) " *" else ""}", if (reign.isActive) Amber400 else Slate200, Slate950)
                        }
                    }
                }

                item { SectionHeader(title = "Highest-Grossing PPVs", subtitle = "Combined PPV + live ticket gate") }
                if (topPpvs.isEmpty()) {
                    item {
                        BroadcastCard { Text("Host PPV events to populate the all-time box office leaderboard.", style = MaterialTheme.typography.labelSmall, color = Slate400) }
                    }
                } else {
                    items(topPpvs, key = { it.id }) { ev ->
                        BroadcastCard(borderColor = Emerald400.copy(alpha = 0.45f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                    Text("${DynastyEngine.formatCompact(ev.actualPpvBuys)} buys • Gate ${DynastyEngine.formatMoneyShort(ev.actualGateRevenue)}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                                StatusBadge(DynastyEngine.formatMoneyShort(ev.actualPpvRevenue + ev.actualGateRevenue), Emerald400, Emerald950)
                            }
                        }
                    }
                }
            }

            // 3-SLOT SAVE MANAGER / EXPORT / RESET
            3 -> {
                item {
                    SaveSlotsSection(
                        state = state,
                        saveSlots = saveSlots,
                        activeSlotId = activeSlotId,
                        onSwitchSlot = onSwitchSlot,
                        onSaveToSlot = onSaveToSlot,
                        onRenameSlot = onRenameSlot,
                        onDeleteSlot = onDeleteSlot,
                        onExportJson = onExportJson,
                        onImportJson = onImportJson,
                        onRequestResetUniverse = { showResetDialog = true }
                    )
                }
            }

            // ANNUAL COMBAT AWARDS GALA
            4 -> {
                item {
                    AwardsCeremonySection(
                        ceremony = liveCeremony,
                        archivedCeremonies = state.history.annualAwards,
                        activePrestigePerk = state.history.activePrestigePerk,
                        isCurrentYearHeld = isCurrentYearHeld,
                        onRunAwardsGala = onRunAwardsGala
                    )
                }
            }

            // JANUARY UNIVERSE PROGRESSION & NEWGEN ARCHIVE
            5 -> {
                item {
                    SectionHeader(
                        title = "Annual Universe Rollovers (${state.history.annualLifecycleReports.size})",
                        subtitle = "Aging curves, KO-accelerated decline, retirements & 16-Newgen classes"
                    )
                }
                if (state.history.annualLifecycleReports.isEmpty()) {
                    item {
                        EmptyBroadcastState(
                            Icons.Filled.AutoAwesome,
                            "First January Rollover Pending",
                            "At the end of every calendar year (or via Commissioner Sandbox), every fighter ages, veterans evaluate retirement, and 16 new prospects debut."
                        )
                    }
                } else {
                    items(state.history.annualLifecycleReports, key = { it.id }) { report ->
                        BroadcastCard(borderColor = Emerald500.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusBadge("YEAR ${report.year}", Slate950, Emerald400)
                                        StatusBadge("${report.newgens.size} NEWGENS", Slate950, Sky400)
                                        if (report.retirements.isNotEmpty()) StatusBadge("${report.retirements.size} RETIRED", Rose400, Rose950)
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(report.headlineSummary, style = MaterialTheme.typography.bodyMedium, color = Slate200)
                                }
                                Button(
                                    onClick = { onOpenLifecycleReport(report) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("open_lifecycle_${report.year}")
                                ) {
                                    Text("VIEW", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = Slate900,
            titleContentColor = Slate50,
            textContentColor = Slate200,
            title = { Text("Reset Universe (${activeSlotId.replace("_", " ").uppercase()})?") },
            text = { Text("This wipes your active career slot and restarts Week 1 with the full 5-discipline roster across Men's and Women's divisions. Your other 2 save slots stay untouched — export a .json backup first if needed.") },
            confirmButton = {
                TextButton(onClick = { showResetDialog = false; onResetDynasty() }) { Text("RESET UNIVERSE", color = Rose400, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("CANCEL", color = Slate200) }
            }
        )
    }
}
