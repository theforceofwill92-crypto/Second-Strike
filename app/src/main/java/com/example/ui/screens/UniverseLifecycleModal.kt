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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun UniverseLifecycleModal(
    report: AnnualLifecycleReport,
    onInspectFighter: (String) -> Unit,
    onInductHof: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var discFilter by remember { mutableStateOf("ALL") }
    var genderFilter by remember { mutableStateOf("ALL") }

    val filteredNewgens = remember(report.newgens, discFilter, genderFilter) {
        report.newgens.filter {
            (discFilter == "ALL" || it.discipline == discFilter) &&
                (genderFilter == "ALL" || it.gender.equals(genderFilter, ignoreCase = true))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(18.dp),
            color = Slate950,
            border = BorderStroke(1.5.dp, Emerald500.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate900)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge("JANUARY • YEAR ${report.year}", Slate950, Emerald400)
                            StatusBadge("${report.newgens.size} NEWGENS", Slate950, Sky400)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "UNIVERSE PROGRESSION REPORT",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = Slate50,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            report.headlineSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_lifecycle_report_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close report", tint = Slate200)
                    }
                }

                // Body
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // KPI Summary Strip
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KpiTile("Grown", "+${report.prospectsGrown}", Emerald400, modifier = Modifier.weight(1f))
                            KpiTile("Prime", "${report.primeMaintained}", Sky400, modifier = Modifier.weight(1f))
                            KpiTile("Declined", "${report.veteransDeclined}", Amber400, modifier = Modifier.weight(1f))
                            KpiTile("KO Drop", "${report.acceleratedKoDeclines}", Rose400, modifier = Modifier.weight(1f))
                        }
                    }

                    // Retirements & HOF Queue
                    item {
                        SectionHeader(
                            title = "Retirements & HOF Queue (${report.retirements.size})",
                            subtitle = "Age 36+ or 34+ on a 3-fight skid evaluated at year-end"
                        )
                    }
                    if (report.retirements.isEmpty()) {
                        item {
                            BroadcastCard(borderColor = Slate800) {
                                Text(
                                    "No veterans retired this January — every contender returns for Year ${report.year}.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400
                                )
                            }
                        }
                    } else {
                        items(report.retirements, key = { it.fighterId }) { ret ->
                            val disc = Discipline.entries.firstOrNull { it.name == ret.discipline } ?: Discipline.MMA
                            BroadcastCard(borderColor = if (ret.hofQueued) Amber400.copy(alpha = 0.65f) else Rose500.copy(alpha = 0.45f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            DisciplineBadge(disc)
                                            StatusBadge("RETIRED", Rose400, Rose950)
                                            if (ret.hofQueued) StatusBadge("HOF QUEUE", Slate950, Amber400)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text("${ret.name} (${ret.recordDisplay})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                        Text(ret.reason, style = MaterialTheme.typography.labelSmall, color = Slate400)
                                    }
                                    if (ret.hofQueued) {
                                        Button(
                                            onClick = { onInductHof(ret.fighterId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("lifecycle_induct_${ret.fighterId}")
                                        ) {
                                            Text("INDUCT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 16 AI Newgen Prospect Class
                    item {
                        Spacer(Modifier.height(4.dp))
                        SectionHeader(
                            title = "Year ${report.year} AI Newgen Class (${filteredNewgens.size}/${report.newgens.size})",
                            subtitle = "20–23yo prospects added to Free Agency across all 5 disciplines"
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item { BroadcastFilterChip("ALL", genderFilter == "ALL", Emerald400) { genderFilter = "ALL" } }
                            item { BroadcastFilterChip("MEN", genderFilter == "Men", Sky400) { genderFilter = "Men" } }
                            item { BroadcastFilterChip("WOMEN", genderFilter == "Women", Violet400) { genderFilter = "Women" } }
                            item { BroadcastFilterChip("ALL DISC", discFilter == "ALL", Amber400) { discFilter = "ALL" } }
                            items(Discipline.entries) { d ->
                                BroadcastFilterChip(d.shortCode, discFilter == d.name, disciplineAccent(d)) {
                                    discFilter = if (discFilter == d.name) "ALL" else d.name
                                }
                            }
                        }
                    }

                    items(filteredNewgens, key = { it.fighterId }) { ng ->
                        val disc = Discipline.entries.firstOrNull { it.name == ng.discipline } ?: Discipline.MMA
                        BroadcastCard(borderColor = disciplineAccent(disc).copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        DisciplineBadge(disc)
                                        if (ng.gender.equals("Women", ignoreCase = true)) StatusBadge("W", Violet400, Violet950)
                                        StatusBadge("AGE ${ng.age}", Slate200, Slate800)
                                        StatusBadge("POT ${ng.hiddenPotentialTier}", Amber400, Amber950)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(ng.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                    Text(
                                        "${ng.weightClass} • ${ng.nationality} • ${ng.archetype}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate200
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = Emerald400, modifier = Modifier.size(12.dp))
                                        Text(ng.gymAffiliation, style = MaterialTheme.typography.labelSmall, color = Emerald400)
                                        Text("• OVR ${ng.overall}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = Sky400)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onInspectFighter(ng.fighterId) },
                                    border = BorderStroke(1.dp, Emerald400),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("inspect_newgen_${ng.fighterId}")
                                ) {
                                    Text("SCOUT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Footer Button
                Surface(color = Slate900, modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .height(50.dp)
                            .testTag("confirm_lifecycle_report_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ENTER YEAR ${report.year} SEASON", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
