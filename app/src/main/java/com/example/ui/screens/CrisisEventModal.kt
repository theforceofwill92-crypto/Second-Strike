package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.engine.CrisisOutcomeSummary
import com.example.domain.engine.DynastyEngine
import com.example.domain.model.Crisis
import com.example.domain.model.CrisisSeverity
import com.example.ui.components.BroadcastCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun CrisisEventModal(
    crisis: Crisis,
    outcome: CrisisOutcomeSummary?,
    onSelectOption: (crisisId: String, optionId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sevColor = when (crisis.severityEnum) {
        CrisisSeverity.HIGH -> Rose400
        CrisisSeverity.MEDIUM -> Amber400
        CrisisSeverity.LOW -> Sky400
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 22.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, if (outcome != null) Emerald400.copy(alpha = 0.7f) else sevColor.copy(alpha = 0.75f), RoundedCornerShape(18.dp)),
            color = Slate950
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (outcome == null) {
                    // Header Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = sevColor, modifier = Modifier.size(18.dp))
                            StatusBadge(crisis.severityEnum.label.uppercase(), Slate950, sevColor)
                            StatusBadge(crisis.category, Slate200, Slate800)
                        }
                        Text("WK ${crisis.week}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = Slate500)
                    }

                    // Scene Title & Summary
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (crisis.speakerTag.isNotBlank()) {
                            Text(crisis.speakerTag, style = MaterialTheme.typography.labelSmall, color = Amber400)
                        }
                        Text(crisis.title, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp), color = Slate50)
                        Text(crisis.description, style = MaterialTheme.typography.bodyMedium, color = Slate200)
                    }

                    // Full Back-and-Forth Dialogue Transcript
                    if (crisis.dialogue.isNotEmpty()) {
                        BroadcastCard(borderColor = Slate700, containerColor = Slate900) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Forum, contentDescription = null, tint = Sky400, modifier = Modifier.size(15.dp))
                                Text("LIVE TRANSCRIPT", style = MaterialTheme.typography.labelSmall, color = Sky400)
                            }
                            Spacer(Modifier.height(6.dp))
                            crisis.dialogue.forEachIndexed { idx, line ->
                                val speaker = line.substringBefore(":", "")
                                val speech = if (line.contains(":")) line.substringAfter(":").trim() else line
                                Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                    if (speaker.isNotBlank()) {
                                        Text(speaker, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (idx % 2 == 0) Amber400 else Sky400)
                                    }
                                    Text(speech, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontStyle = FontStyle.Italic), color = Slate50)
                                }
                            }
                        }
                    }

                    // 3 Distinct Commissioner Choices
                    Text("COMMISSIONER RULING (${crisis.options.size} CHOICES)", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                    crisis.options.forEach { opt ->
                        val toneColor = when (opt.toneTag.uppercase()) {
                            "HARDLINE" -> Rose400
                            "SHOWMAN" -> Amber400
                            "DIPLOMATIC" -> Sky400
                            "CASH OUT" -> Emerald400
                            else -> Violet400
                        }
                        Surface(
                            onClick = { onSelectOption(crisis.id, opt.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = Slate900,
                            border = BorderStroke(1.dp, toneColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("modal_crisis_opt_${opt.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(opt.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50, modifier = Modifier.weight(1f))
                                    if (opt.toneTag.isNotBlank()) {
                                        Spacer(Modifier.width(6.dp))
                                        StatusBadge(opt.toneTag, toneColor, Slate950)
                                    }
                                }
                                DeltaPillRow(
                                    cashDelta = opt.cashDelta,
                                    moraleDelta = opt.moraleDelta,
                                    rivalryHeatDelta = opt.rivalryHeatDelta,
                                    commissionDelta = opt.commissionDelta,
                                    hypeDelta = opt.hypeDelta
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End).height(48.dp).testTag("crisis_defer_button")
                    ) {
                        Text("DEFER TO INBOX", color = Slate400)
                    }
                } else {
                    // Outcome Resolution View
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Emerald400, modifier = Modifier.size(22.dp))
                        Text("RULING ENFORCED", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp), color = Emerald400)
                    }
                    Text(outcome.crisisTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                    StatusBadge("DECISION: ${outcome.chosenLabel}", Slate950, Emerald400)
                    Text(outcome.resolutionSummary, style = MaterialTheme.typography.bodyMedium, color = Slate200)

                    if (outcome.outcomeDialogue.isNotBlank()) {
                        BroadcastCard(borderColor = Amber400.copy(alpha = 0.5f), containerColor = Amber950.copy(alpha = 0.30f)) {
                            Text("AFTERMATH", style = MaterialTheme.typography.labelSmall, color = Amber400)
                            Spacer(Modifier.height(4.dp))
                            Text(outcome.outcomeDialogue, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = Slate50)
                        }
                    }

                    DeltaPillRow(
                        cashDelta = outcome.cashDelta,
                        moraleDelta = outcome.moraleDelta,
                        rivalryHeatDelta = outcome.rivalryHeatDelta,
                        commissionDelta = outcome.commissionDelta,
                        hypeDelta = outcome.hypeDelta
                    )

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("crisis_ack_button")
                    ) {
                        Text("ACKNOWLEDGE & CONTINUE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeltaPillRow(
    cashDelta: Long,
    moraleDelta: Int,
    rivalryHeatDelta: Int,
    commissionDelta: Int,
    hypeDelta: Int
) {
    val pills = buildList<Triple<String, Color, Color>> {
        if (cashDelta != 0L) {
            val s = (if (cashDelta > 0) "+" else "") + DynastyEngine.formatMoneyShort(cashDelta)
            add(Triple(s, if (cashDelta > 0) Emerald400 else Rose400, Slate950))
        }
        if (moraleDelta != 0) add(Triple("MOR ${if (moraleDelta > 0) "+" else ""}$moraleDelta", if (moraleDelta > 0) Emerald400 else Rose400, Slate950))
        if (rivalryHeatDelta != 0) add(Triple("HEAT ${if (rivalryHeatDelta > 0) "+" else ""}$rivalryHeatDelta", Amber400, Amber950))
        if (commissionDelta != 0) add(Triple("TRUST ${if (commissionDelta > 0) "+" else ""}$commissionDelta", if (commissionDelta > 0) Sky400 else Rose400, Slate950))
        if (hypeDelta != 0) add(Triple("HYPE ${if (hypeDelta > 0) "+" else ""}$hypeDelta", if (hypeDelta > 0) Violet400 else Slate400, Slate950))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
        pills.take(4).forEach { (txt, fg, bg) ->
            StatusBadge(txt, fg, bg)
        }
    }
}
