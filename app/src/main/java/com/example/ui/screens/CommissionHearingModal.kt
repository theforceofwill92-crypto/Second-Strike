package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.engine.CommissionHearingRuling
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.PendingDrugHearing
import com.example.domain.engine.SponsorFalloutChoice
import com.example.ui.components.BroadcastCard
import com.example.ui.components.BroadcastFilterChip
import com.example.ui.components.DisciplineBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun CommissionHearingModal(
    hearing: PendingDrugHearing,
    onDismiss: () -> Unit,
    onIssueRuling: (CommissionHearingRuling) -> Unit
) {
    val hasTitle = hearing.isChampion || hearing.isInterimChampion
    var months by remember(hearing.id) { mutableStateOf(if (hearing.priorFlags > 0) 18 else 12) }
    var stripTitle by remember(hearing.id) { mutableStateOf(hasTitle) }
    var overturnWin by remember(hearing.id) { mutableStateOf(hearing.recentWinBoutId != null) }
    var fallout by remember(hearing.id) { mutableStateOf(SponsorFalloutChoice.TRANSPARENT_STATEMENT) }

    val durationOptions = listOf(6, 9, 12, 18, 24)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, Rose500.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
            color = Slate950
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = Rose400, modifier = Modifier.size(22.dp))
                        Text("COMMISSION HEARING", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp), color = Slate50)
                    }
                    StatusBadge("ADVERSE PED", Slate50, Rose500)
                }

                // Adverse Finding Card
                BroadcastCard(borderColor = Rose500.copy(alpha = 0.5f), containerColor = Rose950.copy(alpha = 0.35f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        DisciplineBadge(hearing.discipline)
                        if (hasTitle) StatusBadge(if (hearing.isChampion) "CHAMPION" else "INTERIM", Amber400, Amber950)
                        if (hearing.priorFlags > 0) StatusBadge("REPEAT (${hearing.priorFlags})", Rose400, Slate950)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(hearing.fighterName.uppercase(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Slate50)
                    Text(hearing.source.label, style = MaterialTheme.typography.labelSmall, color = Amber400)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Rose400, modifier = Modifier.size(15.dp))
                        Text("Substance: ${hearing.substance}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate200)
                    }
                }

                // 1. Suspension Term (6 to 24 months)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("1. SUSPENSION TERM", style = MaterialTheme.typography.labelSmall, color = Sky400)
                        Text("$months Months (${months * 4} wks)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Rose400)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        durationOptions.forEach { m ->
                            BroadcastFilterChip(
                                label = "${m}M",
                                selected = months == m,
                                accent = Rose400,
                                onClick = { months = m }
                            )
                        }
                    }
                }

                // 2. Title & Record Sanctions
                BroadcastCard {
                    Text("2. CHAMPIONSHIP & RECORD SANCTIONS", style = MaterialTheme.typography.labelSmall, color = Amber400)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Strip Championship Title", style = MaterialTheme.typography.titleSmall, color = if (hasTitle) Slate50 else Slate500)
                            Text(if (hasTitle) "Vacate belt immediately upon ruling" else "Athlete does not hold a title", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                        Switch(
                            checked = stripTitle && hasTitle,
                            onCheckedChange = { if (hasTitle) stripTitle = it },
                            enabled = hasTitle,
                            modifier = Modifier.testTag("hearing_strip_switch")
                        )
                    }
                    HorizontalDivider(color = Slate800, modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Overturn Recent Win to NC", style = MaterialTheme.typography.titleSmall, color = if (hearing.recentWinBoutId != null) Slate50 else Slate500)
                            Text(
                                hearing.recentWinLabel ?: "No recent eligible victory in archive",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400
                            )
                        }
                        Switch(
                            checked = overturnWin && hearing.recentWinBoutId != null,
                            onCheckedChange = { if (hearing.recentWinBoutId != null) overturnWin = it },
                            enabled = hearing.recentWinBoutId != null,
                            modifier = Modifier.testTag("hearing_nc_switch")
                        )
                    }
                }

                // 3. Sponsor & Media Fallout Response
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("3. SPONSOR & MEDIA FALLOUT", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                    SponsorFalloutChoice.entries.forEach { choice ->
                        val selected = choice == fallout
                        Surface(
                            onClick = { fallout = choice },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Sky950 else Slate900,
                            border = BorderStroke(1.dp, if (selected) Sky400 else Slate800),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(choice.label, style = MaterialTheme.typography.titleSmall, color = if (selected) Sky400 else Slate50)
                                    Text(
                                        text = (if (choice.cashDelta >= 0) "+" else "") + DynastyEngine.formatMoneyShort(choice.cashDelta),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (choice.cashDelta >= 0) Emerald400 else Rose400
                                    )
                                }
                                Text(choice.hint, style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                        }
                    }
                }

                // Action buttons
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate200),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("hearing_defer_button")
                    ) {
                        Text("DEFER")
                    }
                    Button(
                        onClick = {
                            onIssueRuling(
                                CommissionHearingRuling(
                                    suspensionMonths = months,
                                    stripTitle = stripTitle && hasTitle,
                                    overturnRecentWin = overturnWin && hearing.recentWinBoutId != null,
                                    falloutChoice = fallout
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = Slate50),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("issue_ruling_button")
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ISSUE RULING", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
