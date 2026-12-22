package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.PressConferenceSession
import com.example.domain.model.PressOption
import com.example.ui.components.BroadcastCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun PressConferenceModal(
    conference: PressConferenceSession,
    onSelectOption: (PressOption) -> Unit,
    onDismiss: () -> Unit
) {
    val activeQ = conference.questions.getOrNull(conference.currentIndex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(16.dp),
            color = Slate950,
            border = BorderStroke(1.dp, Amber500.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = Amber400, modifier = Modifier.size(22.dp))
                        Column {
                            Text("POST-FIGHT PRESS CONFERENCE", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                            Text("${conference.eventTitle} • Q${(conference.currentIndex + 1).coerceAtMost(conference.questions.size)}/${conference.questions.size}", style = MaterialTheme.typography.labelSmall, color = Amber400)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_presser_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Press Conference", tint = Slate400)
                    }
                }

                LinearProgressIndicator(
                    progress = {
                        if (conference.completed) 1f else (conference.currentIndex.toFloat() / conference.questions.size.coerceAtLeast(1))
                    },
                    color = Amber400,
                    trackColor = Slate800,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                )

                if (conference.completed) {
                    BroadcastCard(borderColor = Emerald400.copy(alpha = 0.55f), containerColor = Emerald950.copy(alpha = 0.3f)) {
                        Text("PRESSER WRAPPED — VIRAL RECAP", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                        Spacer(Modifier.height(4.dp))
                        Text(conference.lastOutcomeNote, style = MaterialTheme.typography.bodyMedium, color = Slate50)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile(
                            "Next PPV Hype",
                            "${if (conference.totalHypeDelta >= 0) "+" else ""}${conference.totalHypeDelta}",
                            if (conference.totalHypeDelta >= 0) Amber400 else Rose400,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            "Fan Sentiment",
                            "${if (conference.totalSentimentDelta >= 0) "+" else ""}${conference.totalSentimentDelta}%",
                            if (conference.totalSentimentDelta >= 0) Emerald400 else Rose400,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            "Morale",
                            "${if (conference.totalMoraleDelta >= 0) "+" else ""}${conference.totalMoraleDelta}",
                            if (conference.totalMoraleDelta >= 0) Sky400 else Rose400,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("finish_presser_button")
                    ) {
                        Text("DONE — CHECK SOCIAL BUZZ", fontWeight = FontWeight.Bold)
                    }
                } else if (activeQ != null) {
                    if (conference.lastOutcomeNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate900,
                            border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Last answer: ${conference.lastOutcomeNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald400,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    BroadcastCard(borderColor = Sky500.copy(alpha = 0.45f), containerColor = Slate900) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(activeQ.outlet, Sky400, Sky950)
                            StatusBadge(activeQ.topicTag, Amber400, Amber950)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(activeQ.journalistName, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Slate400)
                        Spacer(Modifier.height(4.dp))
                        Text(activeQ.questionText, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = Slate50)
                    }

                    Text("CHOOSE YOUR RESPONSE", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    activeQ.options.forEach { opt ->
                        val (accent, bg) = when (opt.tone) {
                            "PROMOTER_HYPE" -> Amber400 to Amber950.copy(alpha = 0.35f)
                            "DIPLOMATIC" -> Sky400 to Sky950.copy(alpha = 0.35f)
                            else -> Rose400 to Rose950.copy(alpha = 0.35f)
                        }
                        OutlinedButton(
                            onClick = { onSelectOption(opt) },
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = bg, contentColor = Slate50),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("press_opt_${opt.tone.lowercase()}")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(opt.toneLabel.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                                    Text(
                                        "Hype ${fmtDelta(opt.hypeDelta)} • Sent ${fmtDelta(opt.sentimentDelta)} • Mor ${fmtDelta(opt.moraleDelta)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Slate200
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text("\"${opt.responseText}\"", style = MaterialTheme.typography.bodyMedium, color = Slate50)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun fmtDelta(v: Int) = if (v > 0) "+$v" else v.toString()
