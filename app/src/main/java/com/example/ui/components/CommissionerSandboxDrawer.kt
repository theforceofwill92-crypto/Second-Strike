package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DisciplineAuditReport
import com.example.domain.engine.SandboxDebugEngine
import com.example.domain.model.FighterStatus
import com.example.domain.model.GameState
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommissionerSandboxDrawer(
    state: GameState,
    onDismiss: () -> Unit,
    onTriggerCrisis: (Int) -> Unit,
    onTriggerWeighInMiss: () -> Unit,
    onTriggerMainEventInjury: () -> Unit,
    onTriggerPedHearing: (String) -> Unit,
    onOpenPressConference: () -> Unit,
    onOpenAwardsGala: () -> Unit,
    onOpenHofInduction: () -> Unit,
    onInjectBudget: () -> Unit,
    onClearMedicals: () -> Unit,
    onMaxMorale: () -> Unit,
    onAdvance30Days: () -> Unit,
    onRunYearEnd: () -> Unit = {},
    auditReport: DisciplineAuditReport? = null,
    onRunDisciplineAudit: () -> Unit = {},
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    val allCrises = remember(state.promotion.week, state.roster.size) { SandboxDebugEngine.listAllCrises(state) }
    var selectedCrisisIdx by remember { mutableStateOf(0) }
    var crisisMenuOpen by remember { mutableStateOf(false) }

    val activeFighters = remember(state.roster) {
        state.roster.filter { it.statusEnum != FighterStatus.RETIRED }.sortedByDescending { it.isChampion }
    }
    var selectedFighterId by remember(activeFighters) { mutableStateOf(activeFighters.firstOrNull()?.id ?: "") }
    var fighterMenuOpen by remember { mutableStateOf(false) }
    val selectedFighter = activeFighters.firstOrNull { it.id == selectedFighterId }
    val selectedCrisis = allCrises.getOrNull(selectedCrisisIdx)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Slate950,
        contentColor = Slate50
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = Amber400, modifier = Modifier.size(22.dp))
                    Column {
                        Text("COMMISSIONER SANDBOX", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = Amber400)
                        Text("Safe Live Event & Debug Tester • ${state.roster.size} FTR / ${state.divisions.size} DIV", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                }
                StatusBadge("DEBUG", Slate950, Amber400)
            }

            // 1. Crisis & Regulatory Triggers
            BroadcastCard(borderColor = Rose500.copy(alpha = 0.5f)) {
                Text("1. CRISIS & REGULATORY TRIGGERS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Rose400)
                Spacer(Modifier.height(6.dp))

                // 24-Crisis Dropdown Selector
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { crisisMenuOpen = true },
                        border = BorderStroke(1.dp, Slate700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sandbox_crisis_dropdown")
                    ) {
                        Text(
                            text = selectedCrisis?.let { "#${selectedCrisisIdx + 1}: ${it.title}" } ?: "Select Crisis (1–24)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate50,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pick crisis", tint = Slate200)
                    }
                    DropdownMenu(
                        expanded = crisisMenuOpen,
                        onDismissRequest = { crisisMenuOpen = false },
                        modifier = Modifier.background(Slate900).heightIn(max = 320.dp)
                    ) {
                        allCrises.forEachIndexed { idx, c ->
                            DropdownMenuItem(
                                text = {
                                    Text("#${idx + 1} [${c.category}] ${c.title}", fontSize = 12.sp, color = if (idx == selectedCrisisIdx) Amber400 else Slate200, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                onClick = { selectedCrisisIdx = idx; crisisMenuOpen = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                SandboxActionButton(
                    label = "TRIGGER SELECTED CRISIS NOW",
                    icon = Icons.Filled.Warning,
                    accent = Rose500,
                    testTag = "sandbox_trigger_crisis_button",
                    modifier = Modifier.fillMaxWidth()
                ) { onTriggerCrisis(selectedCrisisIdx) }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SandboxActionButton("WEIGH-IN MISS", Icons.Filled.MonitorWeight, Amber500, "sandbox_weigh_in_miss_button", Modifier.weight(1f), onTriggerWeighInMiss)
                    SandboxActionButton("MAIN INJURY", Icons.Filled.MedicalServices, Rose400, "sandbox_main_injury_button", Modifier.weight(1f), onTriggerMainEventInjury)
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1.2f)) {
                        OutlinedButton(
                            onClick = { fighterMenuOpen = true },
                            border = BorderStroke(1.dp, Slate700),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sandbox_ped_fighter_dropdown")
                        ) {
                            Text(selectedFighter?.name ?: "Fighter", style = MaterialTheme.typography.labelSmall, color = Slate50, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pick fighter", tint = Slate200)
                        }
                        DropdownMenu(
                            expanded = fighterMenuOpen,
                            onDismissRequest = { fighterMenuOpen = false },
                            modifier = Modifier.background(Slate900).heightIn(max = 280.dp)
                        ) {
                            activeFighters.forEach { f ->
                                DropdownMenuItem(
                                    text = { Text("${f.name} (${f.gender} • ${f.disciplineEnum.shortCode})", fontSize = 12.sp, color = Slate200) },
                                    onClick = { selectedFighterId = f.id; fighterMenuOpen = false }
                                )
                            }
                        }
                    }
                    SandboxActionButton("PED HEARING", Icons.Filled.Gavel, Violet400, "sandbox_ped_hearing_button", Modifier.weight(1f)) {
                        if (selectedFighterId.isNotEmpty()) onTriggerPedHearing(selectedFighterId)
                    }
                }
            }

            // 2. Ceremony & Media Triggers
            BroadcastCard(borderColor = Amber500.copy(alpha = 0.5f)) {
                Text("2. CEREMONY & MEDIA TRIGGERS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Amber400)
                Spacer(Modifier.height(6.dp))
                SandboxActionButton("POST-FIGHT PRESS CONFERENCE", Icons.Filled.Mic, Sky400, "sandbox_presser_button", Modifier.fillMaxWidth(), onOpenPressConference)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SandboxActionButton("AWARDS GALA", Icons.Filled.EmojiEvents, Amber400, "sandbox_awards_gala_button", Modifier.weight(1f), onOpenAwardsGala)
                    SandboxActionButton("HOF INDUCTION", Icons.Filled.WorkspacePremium, Emerald400, "sandbox_hof_button", Modifier.weight(1f), onOpenHofInduction)
                }
            }

            // 3. Economy & Roster Controls
            BroadcastCard(borderColor = Emerald500.copy(alpha = 0.5f)) {
                Text("3. ECONOMY & ROSTER CONTROLS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Emerald400)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SandboxActionButton("+$5M BUDGET", Icons.Filled.AttachMoney, Emerald500, "sandbox_add_budget_button", Modifier.weight(1f), onInjectBudget)
                    SandboxActionButton("CLEAR MEDICALS", Icons.Filled.Healing, Sky400, "sandbox_clear_medicals_button", Modifier.weight(1f), onClearMedicals)
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SandboxActionButton("MAX MORALE", Icons.Filled.SentimentVerySatisfied, Amber400, "sandbox_max_morale_button", Modifier.weight(1f), onMaxMorale)
                    SandboxActionButton("ADVANCE 30D", Icons.Filled.FastForward, Violet400, "sandbox_advance_30d_button", Modifier.weight(1f), onAdvance30Days)
                }
                Spacer(Modifier.height(6.dp))
                SandboxActionButton("RUN NEW YEAR (AGE + 16 NEWGENS)", Icons.Filled.AutoAwesome, Emerald400, "sandbox_new_year_button", Modifier.fillMaxWidth(), onRunYearEnd)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExportJson,
                        border = BorderStroke(1.dp, Emerald400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sandbox_export_json_button")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("EXPORT JSON", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onImportJson,
                        border = BorderStroke(1.dp, Sky400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sandbox_import_json_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("IMPORT JSON", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 4. 8-Discipline Union Audit
            BroadcastCard(borderColor = Sky400.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "4. 8-DISCIPLINE UNION AUDIT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Sky400
                    )
                    if (auditReport != null) {
                        StatusBadge(
                            text = "${auditReport.passedCount}/${auditReport.totalChecks} PASS",
                            color = if (auditReport.allPassed) Emerald400 else Rose400,
                            backgroundColor = if (auditReport.allPassed) Emerald950 else Rose950
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                SandboxActionButton(
                    label = "RUN 8-DISCIPLINE UNION AUDIT",
                    icon = Icons.Filled.Verified,
                    accent = Sky400,
                    testTag = "sandbox_run_audit_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRunDisciplineAudit
                )
                if (auditReport != null) {
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        auditReport.checks.forEach { check ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Slate900.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = check.module,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Slate50,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = check.detail,
                                        fontSize = 10.sp,
                                        color = Slate400,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusBadge(
                                    text = if (check.passed) "PASS" else "FAIL",
                                    color = if (check.passed) Emerald400 else Rose400,
                                    backgroundColor = if (check.passed) Emerald950 else Rose950
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SandboxActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.2f), contentColor = accent),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = modifier.heightIn(min = 48.dp).testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
