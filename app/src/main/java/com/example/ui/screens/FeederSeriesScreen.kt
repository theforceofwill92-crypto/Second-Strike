package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun FeederSeriesScreen(
    state: GameState,
    onSimulateMonth: () -> Unit,
    onAddBudget: (Long) -> Unit,
    onScoutProspect: (String) -> Unit,
    onSignDevelopment: (String) -> Unit,
    onScoutFreeAgents: (String, String) -> Unit = { _, _ -> }
) {
    val feeder = state.feederLeague
    var discFilter by remember { mutableStateOf("ALL") }
    var genderFilter by remember { mutableStateOf("ALL") }
    val filteredProspects = remember(feeder.prospects, discFilter, genderFilter) {
        feeder.prospects.filter {
            (discFilter == "ALL" || it.discipline == discFilter) &&
                (genderFilter == "ALL" || it.gender.equals(genderFilter, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Budget Card
        item {
            BroadcastCard(borderColor = Sky500.copy(alpha = 0.45f), containerColor = Slate850) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CONTENDER FEEDER LEAGUE", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                        Text(
                            "Month ${feeder.monthNumber} • Regional amateurs & rising prospects (ages 19–24)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                    StatusBadge("6 PROSPECTS", Sky400, Sky950)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile("Scouting Budget", DynastyEngine.formatMoneyShort(feeder.scoutingBudget), Sky400, modifier = Modifier.weight(1f))
                    KpiTile("Dev Contract", "\$15K / \$15K", Emerald400, modifier = Modifier.weight(1f))
                    KpiTile("Signed", "${feeder.prospects.count { it.signed }} / ${feeder.prospects.size}", Amber400, modifier = Modifier.weight(0.8f))
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSimulateMonth,
                        colors = ButtonDefaults.buttonColors(containerColor = Sky500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("feeder_simulate_month_button")
                    ) {
                        Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SIM MONTH", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onAddBudget(50_000L) },
                        border = BorderStroke(1.dp, Emerald400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("feeder_add_budget_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("\$50K FUND", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onScoutFreeAgents(discFilter, genderFilter) },
                    border = BorderStroke(1.dp, Amber400),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("feeder_scout_free_agents_button")
                ) {
                    Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SCOUT 3 NEW FREE AGENTS (\$25K)", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Gender + Discipline Filter Bar
        item {
            GenderTogglePill(selectedGender = genderFilter, includeAll = true, onSelect = { genderFilter = it })
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    BroadcastFilterChip(
                        label = "ALL (${feeder.prospects.size})",
                        selected = discFilter == "ALL",
                        accent = Sky400,
                        onClick = { discFilter = "ALL" }
                    )
                }
                items(Discipline.entries) { disc ->
                    BroadcastFilterChip(
                        label = disc.shortCode,
                        selected = discFilter == disc.name,
                        accent = disciplineAccent(disc),
                        onClick = { discFilter = disc.name }
                    )
                }
            }
        }

        // Prospect Cards
        items(filteredProspects, key = { it.id }) { prospect ->
            ProspectScoutCard(
                prospect = prospect,
                canAffordScout = feeder.scoutingBudget >= prospect.scoutCost,
                onScout = { onScoutProspect(prospect.id) },
                onSignDev = { onSignDevelopment(prospect.id) }
            )
        }

        // Recent Monthly Feeder Bout Highlights
        if (feeder.recentBouts.isNotEmpty()) {
            item {
                Text(
                    "RECENT FEEDER SERIES HIGHLIGHTS",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Amber400,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(feeder.recentBouts.take(8), key = { it.id }) { log ->
                val disc = Discipline.entries.firstOrNull { it.name == log.discipline } ?: Discipline.MMA
                BroadcastCard(borderColor = Slate800, containerColor = Slate900) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge("MO ${log.monthNumber}", Slate200, Slate800)
                            DisciplineBadge(disc)
                        }
                        Text(log.highlight, style = MaterialTheme.typography.labelSmall, color = Amber400)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${log.winnerName} def. ${log.loserName}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Slate50
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ProspectScoutCard(
    prospect: FeederProspect,
    canAffordScout: Boolean,
    onScout: () -> Unit,
    onSignDev: () -> Unit
) {
    val gradeColor = when {
        prospect.scoutingGrade.startsWith("A") -> Emerald400
        prospect.scoutingGrade.startsWith("B") -> Amber400
        else -> Sky400
    }
    BroadcastCard(
        borderColor = if (prospect.signed) Emerald500.copy(alpha = 0.6f) else gradeColor.copy(alpha = 0.4f),
        containerColor = Slate900
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    DisciplineBadge(prospect.disciplineEnum)
                    if (prospect.gender.equals("Women", true)) StatusBadge("W", Violet400, Violet950)
                    StatusBadge("GRADE ${prospect.scoutingGrade}", gradeColor, Slate950)
                    if (prospect.signed) StatusBadge("SIGNED", Emerald400, Emerald950)
                }
                Spacer(Modifier.height(6.dp))
                Text(prospect.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                Text(
                    "\"${prospect.nickname}\" • ${prospect.nationality} • Age ${prospect.age} • ${prospect.weightClass}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    prospect.amateurRecord,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                    color = Slate50
                )
                Text(
                    if (prospect.scouted) "POT ${prospect.hiddenPotentialCeiling}" else "POT ???",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                    color = if (prospect.scouted) Amber400 else Slate500
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Amber400, modifier = Modifier.size(14.dp))
            Text(
                "${prospect.archetype} • Highlight: ${prospect.highlightFinish}",
                style = MaterialTheme.typography.labelSmall,
                color = Slate200
            )
        }

        Spacer(Modifier.height(8.dp))
        if (prospect.scouted) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatChip("STR", prospect.striking, Rose400, Modifier.weight(1f))
                StatChip("GRP", prospect.grappling, Sky400, Modifier.weight(1f))
                StatChip("WRE", prospect.wrestling, Emerald400, Modifier.weight(1f))
                StatChip("CRD", prospect.cardio, Amber400, Modifier.weight(1f))
                StatChip("CHN", prospect.chin, Violet400, Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatChip("CLN", prospect.clinch, Amber400, Modifier.weight(1f))
                StatChip("HRT", prospect.heart, Emerald400, Modifier.weight(1f))
                StatChip("STAR", prospect.starPower, Sky400, Modifier.weight(1f))
                StatChip("CUT", prospect.weightCutDifficulty, Rose400, Modifier.weight(1f))
            }
        } else {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Slate950,
                border = BorderStroke(1.dp, Slate800),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = Slate500, modifier = Modifier.size(16.dp))
                    Text(
                        "Exact stats & hidden ceiling locked — spend scouting budget to reveal.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Slate400
                    )
                }
            }
        }

        if (!prospect.signed) {
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!prospect.scouted) {
                    OutlinedButton(
                        onClick = onScout,
                        enabled = canAffordScout,
                        border = BorderStroke(1.dp, if (canAffordScout) Sky400 else Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("scout_prospect_${prospect.id}")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SCOUT ${DynastyEngine.formatMoneyShort(prospect.scoutCost)}", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Button(
                    onClick = onSignDev,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sign_dev_${prospect.id}")
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("DEV \$15K/\$15K", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: Int, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Slate950,
        border = BorderStroke(1.dp, Slate800),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Slate400)
            Text(
                value.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}
