package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.FightWeekDisruption
import com.example.domain.engine.ReplacementCandidate
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReplacementDrawerSheet(
    disruption: FightWeekDisruption.InjuryWithdrawal,
    cashBalance: Long,
    onDismiss: () -> Unit,
    onSelectReplacement: (ReplacementCandidate) -> Unit,
    onCancelBout: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        contentColor = Slate50
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = Rose400)
                Column {
                    Text("SHORT-NOTICE REPLACEMENT", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                    Text(
                        "${disruption.slotLabel} • ${disruption.withdrawnFighterName} OUT vs. ${disruption.opponentName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Rose400
                    )
                }
            }

            BroadcastCard(borderColor = Rose500.copy(alpha = 0.45f), containerColor = Rose950.copy(alpha = 0.35f)) {
                Text("MEDICAL REPORT", style = MaterialTheme.typography.labelSmall, color = Rose400)
                Text(
                    "${disruption.injuryReason} (${disruption.recoveryWeeks} wks out). Select an unbooked fighter willing to step in on 48 hours' notice.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate50
                )
                Spacer(Modifier.height(4.dp))
                Text("Available Cash: ${DynastyEngine.formatMoneyShort(cashBalance)}", style = MaterialTheme.typography.labelSmall, color = Emerald400)
            }

            if (disruption.eligibleReplacements.isEmpty()) {
                EmptyBroadcastState(
                    title = "No Eligible Replacements",
                    message = "No healthy unbooked fighters fit this ruleset. Cancel the bout to proceed to Fight Night."
                )
            } else {
                disruption.eligibleReplacements.forEach { cand ->
                    val f = cand.fighter
                    val hypeColor = if (cand.hypeDelta >= 0) Emerald400 else Amber400
                    val hypeText = "${if (cand.hypeDelta >= 0) "+" else ""}${cand.hypeDelta} HYPE"
                    BroadcastCard(
                        borderColor = if (cand.isRival) Rose400 else Slate700,
                        modifier = Modifier.testTag("replacement_card_${f.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FighterMonogramAvatar(f, sizeDp = 44)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        f.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Slate50,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (cand.isRival) StatusBadge("RIVAL", Rose400, Rose950)
                                }
                                Text(
                                    "${f.record.display} • ${f.archetype} • OVR ${f.overall}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400
                                )
                                Text(
                                    "${cand.matchupLabel} • ${cand.readinessNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Sky400
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge("BONUS ${DynastyEngine.formatMoneyShort(cand.bonusPurse)}", Amber400, Amber950)
                                StatusBadge(hypeText, hypeColor, Slate950)
                            }
                            Button(
                                onClick = { onSelectReplacement(cand) },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp).testTag("pick_replacement_${f.id}")
                            ) {
                                Text("STEP IN", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onCancelBout,
                border = BorderStroke(1.dp, Rose500),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cancel_injured_bout_button")
            ) {
                Text("CANCEL BOUT (NO REPLACEMENT • -14 HYPE)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
