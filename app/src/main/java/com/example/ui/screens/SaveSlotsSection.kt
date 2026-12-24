package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import com.example.data.persistence.SaveSlotSummary
import com.example.domain.engine.CalendarFastForwardEngine
import com.example.domain.engine.DynastyEngine
import com.example.domain.model.GameState
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SaveSlotsSection(
    state: GameState,
    saveSlots: List<SaveSlotSummary>,
    activeSlotId: String,
    onSwitchSlot: (String) -> Unit,
    onSaveToSlot: (String) -> Unit,
    onRenameSlot: (String, String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRequestResetUniverse: () -> Unit
) {
    var renameTarget by remember { mutableStateOf<SaveSlotSummary?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<SaveSlotSummary?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BroadcastCard(borderColor = Sky500.copy(alpha = 0.45f)) {
            Text(
                "3-SLOT CAREER SAVE MANAGER (SCHEMA V${state.schemaVersion})",
                style = MaterialTheme.typography.labelSmall,
                color = Sky400
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Maintain up to 3 independent Combat Dynasty timelines with automatic local saves, renameable promotions, and portable .json backups.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = Slate200
            )
        }

        saveSlots.forEach { slot ->
            val isCurrent = slot.slotId == activeSlotId
            val timeStr = if (slot.updatedAtMillis > 0L) {
                remember(slot.updatedAtMillis) {
                    SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(slot.updatedAtMillis))
                }
            } else "Never saved"

            BroadcastCard(
                borderColor = when {
                    isCurrent -> Emerald400
                    !slot.isEmpty -> Sky400.copy(alpha = 0.45f)
                    else -> Slate800
                },
                containerColor = if (isCurrent) Emerald950.copy(alpha = 0.25f) else Slate900
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge("SLOT ${slot.slotNumber}", Slate950, if (isCurrent) Emerald400 else Sky400)
                        if (isCurrent) StatusBadge("ACTIVE", Emerald400, Emerald950)
                        if (slot.isEmpty) StatusBadge("EMPTY", Slate200, Slate800)
                    }
                    if (!slot.isEmpty) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = {
                                    renameTarget = slot
                                    renameText = slot.promotionName
                                },
                                modifier = Modifier.testTag("rename_${slot.slotId}")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Rename career", tint = Slate200, modifier = Modifier.size(18.dp))
                            }
                            if (!isCurrent) {
                                IconButton(
                                    onClick = { deleteTarget = slot },
                                    modifier = Modifier.testTag("delete_${slot.slotId}")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear slot", tint = Rose400, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    slot.promotionName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (slot.isEmpty) Slate400 else Slate50,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!slot.isEmpty) {
                    val dateLabel = CalendarFastForwardEngine.formatGameDate(slot.year, slot.week, slot.dayOfWeek)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KpiTile("Date", "W${slot.week}•D${slot.dayOfWeek}", Sky400, modifier = Modifier.weight(1f))
                        KpiTile("Treasury", DynastyEngine.formatMoneyShort(slot.cashBalance), Emerald400, modifier = Modifier.weight(1.1f))
                        KpiTile("Champs", "${slot.activeChampionsCount}", Amber400, modifier = Modifier.weight(0.8f))
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "$dateLabel • ${slot.rosterCount} fighters • Saved $timeStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                } else {
                    Text(
                        "Start a fresh promotion or save a backup snapshot of your current universe here.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isCurrent) {
                        Button(
                            onClick = { onSwitchSlot(slot.slotId) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (slot.isEmpty) Violet400 else Emerald500, contentColor = Slate950),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("load_${slot.slotId}")
                        ) {
                            Text(if (slot.isEmpty) "NEW CAREER" else "LOAD", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { onSaveToSlot(slot.slotId) },
                            border = BorderStroke(1.dp, Sky400),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("copy_${slot.slotId}")
                        ) {
                            Text("SAVE HERE", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    } else {
                        Button(
                            onClick = { onSaveToSlot(slot.slotId) },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_${slot.slotId}")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("FORCE SAVE NOW", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // JSON Backup & Reset Universe Guard
        SectionHeader(title = "Portable Backups & Reset Guard")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onExportJson,
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_json_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("EXPORT .JSON", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onImportJson,
                border = BorderStroke(1.dp, Sky400),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("import_json_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("IMPORT .JSON", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
        OutlinedButton(
            onClick = onRequestResetUniverse,
            border = BorderStroke(1.dp, Rose500),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("reset_dynasty_button")
        ) {
            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("RESET UNIVERSE (ACTIVE SLOT)", fontWeight = FontWeight.Bold)
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Slate900,
            titleContentColor = Slate50,
            title = { Text("Rename Career Slot ${target.slotNumber}") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(30) },
                    label = { Text("Promotion Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_slot_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = { onRenameSlot(target.slotId, renameText); renameTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950)
                ) { Text("SAVE NAME", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("CANCEL", color = Slate400) }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Slate900,
            titleContentColor = Slate50,
            textContentColor = Slate200,
            title = { Text("Clear Save Slot ${target.slotNumber}?") },
            text = { Text("This removes \"${target.promotionName}\" from Slot ${target.slotNumber}. Export a .json backup first if you want to keep it.") },
            confirmButton = {
                TextButton(onClick = { onDeleteSlot(target.slotId); deleteTarget = null }) {
                    Text("CLEAR SLOT", color = Rose400, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("CANCEL", color = Slate200) }
            }
        )
    }
}
