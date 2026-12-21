package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.CustomFighterLabEngine
import com.example.domain.model.*
import com.example.ui.components.BroadcastCard
import com.example.ui.components.BroadcastFilterChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.disciplineAccent
import com.example.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomFighterLabDrawer(
    state: GameState,
    onDismiss: () -> Unit,
    onInjectFighter: (CustomFighterDraft) -> Unit
) {
    var draft by remember { mutableStateOf(CustomFighterDraft()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val poolColor = when {
        draft.pointsRemaining >= 80 -> Emerald400
        draft.pointsRemaining >= 0 -> Amber400
        else -> Rose400
    }
    val rivalCandidates = remember(state.roster, draft.discipline) {
        state.roster
            .filter { it.statusEnum == FighterStatus.ACTIVE }
            .sortedWith(
                compareByDescending<Fighter> { it.primaryDiscipline == draft.discipline.name }
                    .thenByDescending { it.isChampion }
                    .thenByDescending { it.starPower }
            )
            .take(16)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Slate950,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Slate700) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 16.dp)
        ) {
            // Drawer Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CUSTOM FIGHTER LAB", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                    Text(
                        "Create-A-Fighter • 650-point attribute pool",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                }
                StatusBadge(
                    text = "${draft.totalPointsUsed}/${CustomFighterDraft.MAX_POINT_POOL} PTS",
                    color = poolColor,
                    backgroundColor = Slate900
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_fighter_lab_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Fighter Lab", tint = Slate400)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // Identity Block
                item {
                    BroadcastCard(borderColor = Slate800, containerColor = Slate900) {
                        Text("IDENTITY", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draft.name,
                            onValueChange = { draft = draft.copy(name = it) },
                            label = { Text("Fighter Name") },
                            placeholder = { Text("e.g. Dante Vega") },
                            singleLine = true,
                            colors = labFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("caf_name_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.nickname,
                                onValueChange = { draft = draft.copy(nickname = it) },
                                label = { Text("Nickname") },
                                placeholder = { Text("The Nightmare") },
                                singleLine = true,
                                colors = labFieldColors(),
                                modifier = Modifier.weight(1f).testTag("caf_nickname_input")
                            )
                            OutlinedTextField(
                                value = draft.nationality,
                                onValueChange = { draft = draft.copy(nationality = it) },
                                label = { Text("Nationality") },
                                singleLine = true,
                                colors = labFieldColors(),
                                modifier = Modifier.weight(0.85f).testTag("caf_nationality_input")
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AGE", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            Text("${draft.age} YRS", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Slate50)
                        }
                        Slider(
                            value = draft.age.toFloat(),
                            onValueChange = { draft = draft.copy(age = it.roundToInt().coerceIn(18, 42)) },
                            valueRange = 18f..42f,
                            colors = SliderDefaults.colors(thumbColor = Emerald400, activeTrackColor = Emerald500)
                        )
                    }
                }

                // Discipline, Weight Class & Archetype
                item {
                    BroadcastCard(borderColor = Slate800, containerColor = Slate900) {
                        Text("DISCIPLINE", style = MaterialTheme.typography.labelSmall, color = Sky400)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(Discipline.entries) { disc ->
                                BroadcastFilterChip(
                                    label = disc.shortCode,
                                    selected = draft.discipline == disc,
                                    accent = disciplineAccent(disc),
                                    onClick = { draft = draft.copy(discipline = disc) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("WEIGHT CLASS", style = MaterialTheme.typography.labelSmall, color = Amber400)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CustomFighterLabEngine.weightClasses) { wc ->
                                BroadcastFilterChip(
                                    label = wc,
                                    selected = draft.weightClass == wc,
                                    accent = Amber400,
                                    onClick = { draft = draft.copy(weightClass = wc) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ARCHETYPE (TAP FOR PRESET)", style = MaterialTheme.typography.labelSmall, color = Violet400)
                            TextButton(
                                onClick = {
                                    draft = CustomFighterLabEngine.presetForArchetype(draft.archetype, draft.discipline)
                                        .copy(name = draft.name, nickname = draft.nickname, nationality = draft.nationality, age = draft.age, weightClass = draft.weightClass, rivalIds = draft.rivalIds)
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Violet400)
                                Spacer(Modifier.width(4.dp))
                                Text("RESET", color = Violet400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(Archetype.entries) { arch ->
                                BroadcastFilterChip(
                                    label = arch.label,
                                    selected = draft.archetype == arch,
                                    accent = Violet400,
                                    onClick = {
                                        draft = CustomFighterLabEngine.presetForArchetype(arch, draft.discipline).copy(
                                            name = draft.name,
                                            nickname = draft.nickname,
                                            nationality = draft.nationality,
                                            age = draft.age,
                                            weightClass = draft.weightClass,
                                            rivalIds = draft.rivalIds
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // 650-Point Attribute Allocation Sliders
                item {
                    BroadcastCard(borderColor = poolColor.copy(alpha = 0.45f), containerColor = Slate900) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("650-PT ATTRIBUTE SLIDER POOL", style = MaterialTheme.typography.labelSmall, color = poolColor)
                            Text(
                                "${draft.pointsRemaining} LEFT",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = poolColor
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        val clampUpdate: (Int, Int) -> Int = { current, requested ->
                            val maxAllowed = (current + draft.pointsRemaining).coerceIn(30, 99)
                            requested.coerceIn(30, maxAllowed)
                        }
                        LabAttrSlider("Striking", draft.striking, Rose400) { v -> draft = draft.copy(striking = clampUpdate(draft.striking, v)) }
                        LabAttrSlider("Grappling", draft.grappling, Sky400) { v -> draft = draft.copy(grappling = clampUpdate(draft.grappling, v)) }
                        LabAttrSlider("Wrestling", draft.wrestling, Emerald400) { v -> draft = draft.copy(wrestling = clampUpdate(draft.wrestling, v)) }
                        LabAttrSlider("Clinch", draft.clinch, Amber400) { v -> draft = draft.copy(clinch = clampUpdate(draft.clinch, v)) }
                        LabAttrSlider("Cardio", draft.cardio, Emerald400) { v -> draft = draft.copy(cardio = clampUpdate(draft.cardio, v)) }
                        LabAttrSlider("Chin", draft.chin, Sky400) { v -> draft = draft.copy(chin = clampUpdate(draft.chin, v)) }
                        LabAttrSlider("Heart", draft.heart, Violet400) { v -> draft = draft.copy(heart = clampUpdate(draft.heart, v)) }
                        LabAttrSlider("StarPower", draft.starPower, Amber400) { v -> draft = draft.copy(starPower = clampUpdate(draft.starPower, v)) }
                        LabAttrSlider("WeightCutDifficulty", draft.weightCutDifficulty, Rose400) { v -> draft = draft.copy(weightCutDifficulty = clampUpdate(draft.weightCutDifficulty, v)) }
                    }
                }

                // Custom Rivalry Links
                item {
                    BroadcastCard(borderColor = Rose500.copy(alpha = 0.4f), containerColor = Slate900) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CUSTOM RIVALRY LINKS (${draft.rivalIds.size})", style = MaterialTheme.typography.labelSmall, color = Rose400)
                            Text("Heat 86 instant feud", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate400)
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(rivalCandidates, key = { it.id }) { star ->
                                val linked = star.id in draft.rivalIds
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (linked) Rose950 else Slate850,
                                    border = BorderStroke(1.dp, if (linked) Rose400 else Slate700),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            draft = draft.copy(
                                                rivalIds = if (linked) draft.rivalIds - star.id else draft.rivalIds + star.id
                                            )
                                        }
                                        .testTag("caf_rival_${star.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            if (linked) Icons.Filled.AddCircle else Icons.Filled.PersonAdd,
                                            contentDescription = null,
                                            tint = if (linked) Rose400 else Slate400,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Column {
                                            Text(star.name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (linked) Rose400 else Slate200, maxLines = 1)
                                            Text("${star.disciplineEnum.shortCode} • ${if (star.isChampion) "CHAMP" else "STR ${star.starPower}"}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Slate400)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Inject CTA
            Button(
                onClick = { onInjectFighter(draft) },
                enabled = draft.name.trim().length >= 2 && draft.pointsRemaining >= 0,
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp, top = 6.dp)
                    .height(50.dp)
                    .testTag("caf_inject_button")
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("INJECT INTO ACTIVE ROSTER", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LabAttrSlider(
    label: String,
    value: Int,
    accent: Color,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate200)
            Text(
                value.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 30f..99f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Slate800
            ),
            modifier = Modifier.height(34.dp)
        )
    }
}

@Composable
private fun labFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Slate50,
    unfocusedTextColor = Slate200,
    focusedBorderColor = Emerald400,
    unfocusedBorderColor = Slate700,
    focusedLabelColor = Emerald400,
    unfocusedLabelColor = Slate400,
    cursorColor = Emerald400
)
