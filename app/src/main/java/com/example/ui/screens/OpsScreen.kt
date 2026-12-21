package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.PendingDrugHearing
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun OpsScreen(
    state: GameState,
    selectedSection: Int,
    pendingHearing: PendingDrugHearing?,
    onSelectSection: (Int) -> Unit,
    onResolveCrisis: (crisisId: String, optionId: String) -> Unit,
    onOpenCrisisModal: (Crisis) -> Unit,
    onTriggerCrisis: () -> Unit,
    onUpdateTestingPolicy: (TestingPolicy) -> Unit,
    onUpdateRefStrictness: (Int) -> Unit,
    onSubmitAppeal: (String) -> Unit,
    onRunOocPanel: () -> Unit,
    onOpenHearing: () -> Unit,
    onRequestMedicalClearance: (String) -> Unit,
    onBoostRivalry: (String) -> Unit
) {
    val unresolvedCrises = state.crises.filter { !it.resolved }
    val resolvedCrises = state.crises.filter { it.resolved }
    val medicalHolds = state.roster.filter { it.medicalSuspensionDays > 0 }.sortedByDescending { it.medicalSuspensionDays }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("OPERATIONS & COMMISSION", style = MaterialTheme.typography.headlineMedium, color = Slate50)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BroadcastFilterChip("CRISES (${unresolvedCrises.size})", selectedSection == 0, Rose400) { onSelectSection(0) }
                BroadcastFilterChip("COMMISSION", selectedSection == 1, Sky400) { onSelectSection(1) }
                BroadcastFilterChip("MEDIA (${state.media.rivalries.size})", selectedSection == 2, Amber400) { onSelectSection(2) }
            }
        }

        // Urgent Commission Hearing Banner visible across Ops tabs
        if (pendingHearing != null) {
            item {
                BroadcastCard(borderColor = Rose500, containerColor = Rose950.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusBadge("HEARING PENDING", Slate50, Rose500)
                            Spacer(Modifier.height(4.dp))
                            Text(pendingHearing.fighterName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                            Text("Failed ${pendingHearing.source.label}", style = MaterialTheme.typography.labelSmall, color = Amber400)
                        }
                        Button(
                            onClick = onOpenHearing,
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = Slate50),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("open_hearing_button")
                        ) {
                            Text("CONVENE", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                item {
                    OutlinedButton(
                        onClick = onTriggerCrisis,
                        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Amber950.copy(alpha = 0.25f), contentColor = Amber400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("trigger_crisis_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("DRAW CRISIS EVENT (24)", fontWeight = FontWeight.Bold)
                    }
                }
                if (unresolvedCrises.isEmpty()) {
                    item {
                        EmptyBroadcastState(Icons.Filled.Verified, "All Clear", "No active crises requiring commissioner action right now.")
                    }
                } else {
                    items(unresolvedCrises, key = { it.id }) { crisis ->
                        val sevColor = when (crisis.severityEnum) {
                            CrisisSeverity.HIGH -> Rose400
                            CrisisSeverity.MEDIUM -> Amber400
                            CrisisSeverity.LOW -> Sky400
                        }
                        BroadcastCard(borderColor = sevColor.copy(alpha = 0.55f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(crisis.severityEnum.label, sevColor, Slate950)
                                    StatusBadge(crisis.category, Slate200, Slate800)
                                    Text("WK ${crisis.week}", style = MaterialTheme.typography.labelSmall, color = Slate500)
                                }
                                TextButton(onClick = { onOpenCrisisModal(crisis) }, modifier = Modifier.height(48.dp).testTag("open_crisis_modal_${crisis.id}")) {
                                    Text("OPEN BRIEF", color = Amber400, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(crisis.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                            Spacer(Modifier.height(3.dp))
                            Text(crisis.description, style = MaterialTheme.typography.bodyMedium, color = Slate200)
                            Spacer(Modifier.height(8.dp))
                            crisis.options.forEach { opt ->
                                OutlinedButton(
                                    onClick = { onResolveCrisis(crisis.id, opt.id) },
                                    border = BorderStroke(1.dp, Slate700),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Slate850, contentColor = Slate50),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).heightIn(min = 52.dp).testTag("crisis_option_${opt.id}")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(opt.label, style = MaterialTheme.typography.titleSmall, color = Slate50)
                                        Text(opt.consequenceHint, style = MaterialTheme.typography.labelSmall, color = Emerald400)
                                    }
                                }
                            }
                        }
                    }
                }
                if (resolvedCrises.isNotEmpty()) {
                    item { SectionHeader(title = "Resolved Rulings") }
                    items(resolvedCrises.take(5), key = { it.id }) { cr ->
                        BroadcastCard(containerColor = Slate900.copy(alpha = 0.6f)) {
                            Text(cr.title, style = MaterialTheme.typography.titleSmall, color = Slate200)
                            Text(cr.resolvedSummary, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
                        }
                    }
                }
            }

            // COMMISSION OVERSIGHT & REGULATORY DESK
            1 -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("Standing", "${state.promotion.commissionStanding}/100", Emerald400, modifier = Modifier.weight(1f))
                        KpiTile("Transparency", "${state.commission.transparencyScore}%", Sky400, modifier = Modifier.weight(1f))
                        KpiTile("Med Holds", "${medicalHolds.size}", if (medicalHolds.isEmpty()) Emerald400 else Amber400, modifier = Modifier.weight(1f))
                    }
                }

                item {
                    BroadcastCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ANTI-DOPING TESTING POLICY", style = MaterialTheme.typography.labelSmall, color = Sky400)
                            StatusBadge("CATCH ${(state.commission.testingEnum.catchChance * 100).toInt()}%", Amber400, Amber950)
                        }
                        Spacer(Modifier.height(8.dp))
                        TestingPolicy.entries.forEach { policy ->
                            val selected = state.commission.testingEnum == policy
                            Surface(
                                onClick = { onUpdateTestingPolicy(policy) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Sky950 else Slate850,
                                border = BorderStroke(1.dp, if (selected) Sky400 else Slate800),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(policy.label, style = MaterialTheme.typography.titleSmall, color = if (selected) Sky400 else Slate50)
                                        Text(policy.description, style = MaterialTheme.typography.labelSmall, color = Slate400)
                                    }
                                    Text(DynastyEngine.formatMoneyShort(policy.costPerEvent), style = MaterialTheme.typography.labelMedium, color = Amber400)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onRunOocPanel,
                            colors = ButtonDefaults.buttonColors(containerColor = Sky500, contentColor = Slate950),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_ooc_panel_button")
                        ) {
                            Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("RUN RANDOM OOC PED PANEL", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    BroadcastCard {
                        Text("REFEREE STOPPAGE STRICTNESS", style = MaterialTheme.typography.labelSmall, color = Amber400)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1 to "Lenient", 2 to "Balanced", 3 to "Protective").forEach { (lvl, lbl) ->
                                BroadcastFilterChip(lbl, state.commission.refStrictness == lvl, Amber400) { onUpdateRefStrictness(lvl) }
                            }
                        }
                    }
                }

                // Medical Suspensions (30–180 days) locked from matchmaking
                item { SectionHeader(title = "Medical Holds (${medicalHolds.size})", subtitle = "Locked from matchmaking until cleared") }
                if (medicalHolds.isEmpty()) {
                    item {
                        EmptyBroadcastState(Icons.Filled.MedicalServices, "No Medical Holds", "All active fighters passed post-fight medical clearance.")
                    }
                } else {
                    items(medicalHolds, key = { it.id }) { fighter ->
                        val eligibleMri = fighter.medicalSuspensionDays <= 30
                        BroadcastCard(borderColor = Amber400.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fighter.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                    Text(fighter.statusNote.ifBlank { "Post-fight medical suspension" }, style = MaterialTheme.typography.labelSmall, color = Slate400)
                                    Text("${fighter.medicalSuspensionDays} days left • Locked", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Amber400)
                                }
                                OutlinedButton(
                                    onClick = { onRequestMedicalClearance(fighter.id) },
                                    border = BorderStroke(1.dp, if (eligibleMri) Emerald400 else Slate700),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (eligibleMri) Emerald400 else Slate500),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("mri_clear_${fighter.id}")
                                ) {
                                    Text(if (eligibleMri) "MRI $15K" else "LOCKED", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                item { SectionHeader(title = "Active Suspensions (${state.commission.activeSuspensions.size})") }
                if (state.commission.activeSuspensions.isEmpty()) {
                    item {
                        EmptyBroadcastState(Icons.Filled.Gavel, "No Active Suspensions", "Every licensed fighter is cleared for competition.")
                    }
                } else {
                    items(state.commission.activeSuspensions, key = { it.fighterId }) { susp ->
                        BroadcastCard(borderColor = Rose500.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(susp.fighterName, style = MaterialTheme.typography.titleSmall, color = Slate50)
                                    Text(susp.reason, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
                                    Text("${susp.weeksRemaining} wks left • Fine ${DynastyEngine.formatMoneyShort(susp.fineAmount)}", style = MaterialTheme.typography.labelSmall, color = Rose400)
                                }
                                if (!susp.appealSubmitted) {
                                    OutlinedButton(
                                        onClick = { onSubmitAppeal(susp.fighterId) },
                                        border = BorderStroke(1.dp, Sky400),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("APPEAL", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    StatusBadge("APPEALED", Sky400, Sky950)
                                }
                            }
                        }
                    }
                }

                item { SectionHeader(title = "Regulatory Audit Log") }
                items(state.commission.auditLogs.take(10), key = { it.id }) { log ->
                    BroadcastCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(if (log.positive) "OK" else "NOTE", if (log.positive) Emerald400 else Rose400, Slate800)
                            Text("WK ${log.week}", style = MaterialTheme.typography.labelSmall, color = Slate500)
                            Text(log.title, style = MaterialTheme.typography.titleSmall, color = Slate50)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(log.detail, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
                    }
                }
            }

            2 -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("Sentiment", "${state.media.socialSentiment}%", Emerald400, modifier = Modifier.weight(1f))
                        KpiTile("PPV Mult", "x${String.format("%.2f", state.media.hypeMultiplier)}", Amber400, modifier = Modifier.weight(1f))
                    }
                }
                item { SectionHeader(title = "Active Rivalries") }
                items(state.media.rivalries, key = { it.id }) { riv ->
                    val a = state.roster.firstOrNull { it.id == riv.fighterAId }
                    val b = state.roster.firstOrNull { it.id == riv.fighterBId }
                    val disc = Discipline.entries.firstOrNull { it.name == riv.discipline } ?: Discipline.MMA
                    BroadcastCard(borderColor = disciplineAccent(disc).copy(alpha = 0.4f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                DisciplineBadge(disc)
                                StatusBadge("HEAT ${riv.heat}", Rose400, Rose950)
                            }
                            OutlinedButton(
                                onClick = { onBoostRivalry(riv.id) },
                                border = BorderStroke(1.dp, Amber400),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("PROMO $25K", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${a?.name ?: "Fighter A"} vs. ${b?.name ?: "Fighter B"}", style = MaterialTheme.typography.titleMedium, color = Slate50)
                        Text(riv.tagline, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
                        Spacer(Modifier.height(6.dp))
                        StatBarRow("Feud Heat", riv.heat, Rose400)
                    }
                }
                item { SectionHeader(title = "Latest Press Headlines") }
                items(state.media.headlines.take(10), key = { it.id }) { hd ->
                    BroadcastCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(hd.category, Sky400, Sky950)
                            Text("WK ${hd.week}", style = MaterialTheme.typography.labelSmall, color = Slate500)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(hd.title, style = MaterialTheme.typography.titleSmall, color = Slate50)
                        Text(hd.body, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
