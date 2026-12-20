package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun FinanceBroadcastScreen(
    state: GameState,
    onUpgradeBroadcast: () -> Unit
) {
    val currentTier = BroadcastTier.entries.firstOrNull { it.name == state.promotion.broadcastTier } ?: BroadcastTier.REGIONAL
    val nextTier = BroadcastTier.entries.getOrNull(currentTier.ordinal + 1)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("FINANCE & BROADCAST", style = MaterialTheme.typography.headlineMedium, color = Slate50)
            Text("Treasury economics, media rights & event ledger", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Cash", DynastyEngine.formatMoneyShort(state.finances.cashBalance), if (state.finances.cashBalance >= 0) Emerald400 else Rose400, modifier = Modifier.weight(1f))
                KpiTile("Revenue", DynastyEngine.formatMoneyShort(state.finances.totalRevenue), Sky400, modifier = Modifier.weight(1f))
                KpiTile("Expenses", DynastyEngine.formatMoneyShort(state.finances.totalExpenses), Rose400, modifier = Modifier.weight(1f))
            }
        }

        // Broadcast Tier Card
        item {
            BroadcastCard(borderColor = Sky500.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACTIVE BROADCAST PARTNER", style = MaterialTheme.typography.labelSmall, color = Sky400)
                        Text(currentTier.label, style = MaterialTheme.typography.headlineSmall, color = Slate50)
                        Text(
                            "Rights: ${DynastyEngine.formatMoneyShort(currentTier.rightsPerEvent)}/card • PPV Mult: x${currentTier.ppvMultiplier}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                        Text(
                            "PPV Price: $${state.promotion.ppvPriceDollars} • Fan Base: ${DynastyEngine.formatCompact(state.promotion.fanBase)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400
                        )
                    }
                    if (nextTier != null) {
                        Button(
                            onClick = onUpgradeBroadcast,
                            colors = ButtonDefaults.buttonColors(containerColor = Sky500, contentColor = Slate950),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("upgrade_broadcast_button")
                        ) {
                            Text("UPGRADE\n${DynastyEngine.formatMoneyShort(nextTier.upgradeCost)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        StatusBadge("MAX TIER", Amber400, Amber950)
                    }
                }
            }
        }

        item {
            BroadcastCard {
                Text("EVENT REVENUE VS EXPENSES", style = MaterialTheme.typography.labelSmall, color = Slate400)
                Spacer(Modifier.height(10.dp))
                val snaps = state.finances.eventSnapshots.takeLast(6)
                if (snaps.isNotEmpty()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        val maxVal = snaps.maxOf { maxOf(it.revenue, it.expenses) }.coerceAtLeast(1L).toFloat()
                        val groupW = size.width / snaps.size
                        val barW = (groupW * 0.28f).coerceAtMost(24f)
                        snaps.forEachIndexed { idx, s ->
                            val xCenter = idx * groupW + groupW / 2f
                            val revH = (s.revenue / maxVal) * size.height * 0.9f
                            val expH = (s.expenses / maxVal) * size.height * 0.9f
                            drawRect(color = Emerald500, topLeft = Offset(xCenter - barW - 2f, size.height - revH), size = Size(barW, revH))
                            drawRect(color = Rose500, topLeft = Offset(xCenter + 2f, size.height - expH), size = Size(barW, expH))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatusBadge("REVENUE", Emerald400, Emerald950)
                        StatusBadge("EXPENSES", Rose400, Rose950)
                    }
                }
            }
        }

        item {
            BroadcastCard {
                Text("LIFETIME BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = Slate400)
                Spacer(Modifier.height(8.dp))
                FinanceLine("Gate Receipts", state.finances.gateRevenueTotal, true)
                FinanceLine("PPV Distribution", state.finances.ppvRevenueTotal, true)
                FinanceLine("Broadcast Rights", state.finances.broadcastRevenueTotal, true)
                FinanceLine("Sponsorships", state.finances.sponsorRevenueTotal, true)
                HorizontalDivider(color = Slate800, modifier = Modifier.padding(vertical = 6.dp))
                FinanceLine("Fighter Purses", state.finances.purseExpenseTotal, false)
                FinanceLine("Ops & Commission", state.finances.opsExpenseTotal, false)
            }
        }

        item { SectionHeader(title = "Recent Ledger Entries") }
        items(state.finances.transactions.take(15), key = { it.id }) { tx ->
            val isRev = tx.type == TransactionType.REVENUE.name
            BroadcastCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.label, style = MaterialTheme.typography.titleSmall, color = Slate50)
                        Text("WK ${tx.week} • ${tx.category}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                    Text(
                        text = (if (isRev) "+" else "-") + DynastyEngine.formatMoneyShort(tx.amount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isRev) Emerald400 else Rose400
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun LegacyArchiveScreen(
    state: GameState,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetDynasty: () -> Unit
) {
    var section by remember { mutableStateOf(0) } // 0=Titles, 1=Bout Archive, 2=Save/Data
    var showResetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("LEGACY ARCHIVES", style = MaterialTheme.typography.headlineMedium, color = Slate50)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BroadcastFilterChip("TITLES (${state.history.titleLineage.size})", section == 0, Amber400) { section = 0 }
                BroadcastFilterChip("BOUTS (${state.history.boutResults.size})", section == 1, Emerald400) { section = 1 }
                BroadcastFilterChip("SAVE / RESET", section == 2, Sky400) { section = 2 }
            }
        }

        when (section) {
            0 -> {
                item { SectionHeader(title = "Dynasty Milestones") }
                items(state.history.milestones) { milestone ->
                    BroadcastCard(borderColor = Amber500.copy(alpha = 0.35f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Amber400, modifier = Modifier.size(18.dp))
                            Text(milestone, style = MaterialTheme.typography.bodyMedium, color = Slate50)
                        }
                    }
                }
                item { SectionHeader(title = "Championship Lineage (12 Divisions)") }
                items(state.history.titleLineage) { entry ->
                    val disc = Discipline.entries.firstOrNull { it.name == entry.discipline } ?: Discipline.MMA
                    BroadcastCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                DisciplineBadge(disc)
                                Column {
                                    Text(entry.divisionName, style = MaterialTheme.typography.titleSmall, color = Slate50)
                                    Text("Champion: ${entry.championName}", style = MaterialTheme.typography.labelSmall, color = Amber400)
                                }
                            }
                            Text("${entry.defenses} DEF", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                    }
                }
            }
            1 -> {
                item { SectionHeader(title = "Completed Bout Archive") }
                items(state.history.boutResults.take(25), key = { it.id }) { res ->
                    val disc = Discipline.entries.firstOrNull { it.name == res.discipline } ?: Discipline.MMA
                    BroadcastCard(borderColor = if (res.isTitleFight) Amber500.copy(alpha = 0.45f) else Slate800) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                DisciplineBadge(disc)
                                Text(res.eventTitle, style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                            StatusBadge(res.method, Emerald400, Emerald950)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${res.redFighterName} vs. ${res.blueFighterName}", style = MaterialTheme.typography.titleSmall, color = Slate50)
                        Text(
                            "Winner: ${res.winnerName} • R${res.finishRound} (${res.finishClock}) ${if (res.bonusTag.isNotEmpty()) "• ${res.bonusTag}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                }
            }
            2 -> {
                item {
                    val formattedTime = remember(state.savedAtMillis) {
                        SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(state.savedAtMillis))
                    }
                    BroadcastCard(borderColor = Sky500.copy(alpha = 0.45f)) {
                        Text("LOCAL PERSISTENCE ENGINE (SCHEMA V${state.schemaVersion})", style = MaterialTheme.typography.labelSmall, color = Sky400)
                        Spacer(Modifier.height(4.dp))
                        Text(state.promotion.name, style = MaterialTheme.typography.headlineSmall, color = Slate50)
                        Text("Auto-saved: $formattedTime", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
                        Spacer(Modifier.height(4.dp))
                        Text("${state.roster.size} fighters • ${state.divisions.size} divisions • ${state.events.size} events", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                    }
                }
                item {
                    Button(
                        onClick = onExportJson,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_json_button")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("EXPORT DYNASTY JSON", fontWeight = FontWeight.Bold)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onImportJson,
                        border = BorderStroke(1.dp, Sky400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("import_json_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("IMPORT DYNASTY JSON", fontWeight = FontWeight.Bold)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        border = BorderStroke(1.dp, Rose500),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("reset_dynasty_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("RESET CAMPAIGN", fontWeight = FontWeight.Bold)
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
            title = { Text("Reset Combat Dynasty?") },
            text = { Text("This clears your current local autosave and restarts Week 1 with the full 48-fighter 4-discipline roster. Export JSON first if you want a backup.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    onResetDynasty()
                }) { Text("RESET", color = Rose400, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("CANCEL", color = Slate200) }
            }
        )
    }
}

@Composable
private fun FinanceLine(label: String, amount: Long, positive: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Slate200)
        Text(
            text = (if (positive) "+" else "-") + DynastyEngine.formatMoneyShort(amount),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (positive) Emerald400 else Rose400
        )
    }
}
