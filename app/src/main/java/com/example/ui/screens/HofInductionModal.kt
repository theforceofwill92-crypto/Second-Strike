package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.engine.AwardsAndHofEngine
import com.example.domain.model.FighterStatus
import com.example.domain.model.HofInductionPreview
import com.example.ui.components.BroadcastCard
import com.example.ui.components.DisciplineBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import kotlin.math.max

@Composable
fun HofInductionModal(
    preview: HofInductionPreview,
    onConfirmInduction: (fighterId: String, customTribute: String) -> Unit,
    onDismiss: () -> Unit
) {
    val fighter = preview.fighter
    var customQuote by remember(fighter.id) { mutableStateOf(preview.defaultTribute) }
    val peakStar = max(fighter.drawPower, fighter.peakStarPower)
    val isRetiringFlag = AwardsAndHofEngine.isRetirementFlagged(fighter)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = Slate950,
            border = BorderStroke(1.5.dp, Amber400)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Amber950.copy(alpha = 0.45f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Amber400, modifier = Modifier.size(24.dp))
                        Column {
                            Text("HALL OF FAME INDUCTION", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = Amber400)
                            Text("Permanent Tribute Plaque & Career Archive", style = MaterialTheme.typography.labelSmall, color = Slate200)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_hof_modal_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Hall of Fame Modal", tint = Slate200)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Legend Spotlight Card
                    BroadcastCard(borderColor = Amber400, containerColor = Amber950.copy(alpha = 0.25f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                DisciplineBadge(fighter.disciplineEnum)
                                when {
                                    fighter.statusEnum == FighterStatus.RETIRED -> StatusBadge("RETIRED", Slate950, Amber400)
                                    isRetiringFlag -> StatusBadge("RETIRING WATCH", Rose400, Rose950)
                                    fighter.isChampion -> StatusBadge("CHAMP", Slate950, Emerald400)
                                }
                            }
                            Text(fighter.record.display, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Amber400)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("${fighter.name} \"${fighter.nickname}\"", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black), color = Slate50)
                        Text("${preview.titlesLabel} • Peak StarPower $peakStar • Age ${fighter.age}", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                    }

                    // Career Timeline
                    BroadcastCard(borderColor = Sky500.copy(alpha = 0.4f)) {
                        Text("CAREER TIMELINE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Sky400)
                        Spacer(Modifier.height(6.dp))
                        preview.careerTimeline.forEach { step ->
                            Text("• $step", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate200, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }

                    // Signature Wins
                    BroadcastCard(borderColor = Emerald500.copy(alpha = 0.4f)) {
                        Text("SIGNATURE VICTORIES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Emerald400)
                        Spacer(Modifier.height(6.dp))
                        preview.signatureWins.forEach { win ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 2.dp)) {
                                Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = Emerald400, modifier = Modifier.size(16.dp))
                                Text(win, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate50)
                            }
                        }
                    }

                    // Belt Lineage
                    BroadcastCard(borderColor = Violet400.copy(alpha = 0.45f)) {
                        Text("CHAMPIONSHIP BELT LINEAGE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Violet400)
                        Spacer(Modifier.height(6.dp))
                        preview.beltLineage.forEach { line ->
                            Text("• $line", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate200, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }

                    // Custom Commissioner Tribute Plaque Editor
                    BroadcastCard(borderColor = Amber400.copy(alpha = 0.6f)) {
                        Text("COMMISSIONER TRIBUTE PLAQUE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Amber400)
                        Spacer(Modifier.height(4.dp))
                        Text("Inscribe the permanent quote displayed on this legend's Hall of Fame plaque.", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customQuote,
                            onValueChange = { if (it.length <= 240) customQuote = it },
                            label = { Text("Tribute Inscription") },
                            minLines = 3,
                            maxLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Amber400,
                                unfocusedBorderColor = Slate700,
                                focusedTextColor = Slate50,
                                unfocusedTextColor = Slate200,
                                focusedLabelColor = Amber400,
                                unfocusedLabelColor = Slate400
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("hof_tribute_input")
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Preview: \"${customQuote.ifBlank { preview.defaultTribute }}\"",
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = Amber400.copy(alpha = 0.9f)
                        )
                    }
                }

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth().background(Slate900).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate200),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("hof_defer_button")
                    ) {
                        Text("DEFER", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onConfirmInduction(fighter.id, customQuote) },
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("confirm_hof_induction_button")
                    ) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ENSHRINE LEGEND", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
