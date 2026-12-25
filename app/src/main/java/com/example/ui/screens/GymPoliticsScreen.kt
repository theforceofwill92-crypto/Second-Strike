package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.GymPoliticsEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymPoliticsScreen(
    state: GameState,
    onInvestGoodwill: (String) -> Unit,
    onScoutProspect: (String) -> Unit,
    onSwitchFighterGym: (String, String) -> Unit,
    onInspectFighter: (String) -> Unit
) {
    val gyms = remember(state.gyms) { state.gyms.ifEmpty { GymPoliticsEngine.buildDefaultGyms() } }
    var selectedGymId by remember(gyms) { mutableStateOf(gyms.firstOrNull()?.id) }
    var switchTargetFighter by remember { mutableStateOf<Fighter?>(null) }

    val selectedGym = gyms.firstOrNull { it.id == selectedGymId } ?: gyms.first()
    val avgRel = remember(gyms) { if (gyms.isEmpty()) 0 else gyms.sumOf { it.relationship } / gyms.size }
    val campFighters = remember(state.roster, selectedGym) {
        state.roster.filter {
            it.statusEnum != FighterStatus.RETIRED && it.gymAffiliation.equals(selectedGym.name, ignoreCase = true)
        }.sortedByDescending { it.overall }
    }
    val holdoutCount = remember(state.roster) {
        state.roster.count { it.statusNote.contains("holdout", ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BroadcastCard(borderColor = Amber500.copy(alpha = 0.55f), containerColor = Slate850) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GYMS & CAMP POLITICS", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                        Text(
                            "8 iconic fighting camps, specialty buffs, teammate booking politics & prospect pipelines",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                    StatusBadge("${gyms.size} CAMPS", Amber400, Amber950)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile("Avg Rel", "$avgRel / 100", if (avgRel >= 70) Emerald400 else Amber400, modifier = Modifier.weight(1f))
                    KpiTile("Allies ≥70", "${gyms.count { it.relationship >= 70 }}/${gyms.size}", Sky400, modifier = Modifier.weight(1f))
                    KpiTile("Holdouts", holdoutCount.toString(), if (holdoutCount > 0) Rose400 else Emerald400, modifier = Modifier.weight(0.9f))
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(gyms, key = { it.id }) { g ->
                    val relColor = when {
                        g.relationship >= 80 -> Emerald400
                        g.relationship >= 60 -> Sky400
                        g.relationship >= 40 -> Amber400
                        else -> Rose400
                    }
                    BroadcastFilterChip(
                        label = "${g.shortCode} (${g.relationship})",
                        selected = g.id == selectedGym.id,
                        accent = relColor,
                        onClick = { selectedGymId = g.id }
                    )
                }
            }
        }

        item {
            val relColor = when {
                selectedGym.relationship >= 80 -> Emerald400
                selectedGym.relationship >= 60 -> Sky400
                selectedGym.relationship >= 40 -> Amber400
                else -> Rose400
            }
            val discountText = when {
                selectedGym.contractDiscountPct < 0 -> "${selectedGym.contractDiscountPct}% DEMANDS"
                selectedGym.contractDiscountPct > 0 -> "+${selectedGym.contractDiscountPct}% PENALTY"
                else -> "STANDARD TERMS"
            }
            val star = selectedGym.starFighterId?.let { id -> state.roster.firstOrNull { it.id == id } }

            BroadcastCard(borderColor = relColor.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedGym.name.uppercase(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Slate50)
                        Text("${selectedGym.location} • Focus: ${selectedGym.disciplineFocus.replace("_", " ")}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                    StatusBadge(selectedGym.moodLabel.uppercase(), relColor, Slate950)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CAMP RELATIONSHIP", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    Text("${selectedGym.relationship} / 100", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = relColor)
                }
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)).background(Slate800)) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((selectedGym.relationship / 100f).coerceIn(0f, 1f))
                            .background(relColor)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(selectedGym.specialtyLabel, Amber400, Amber950)
                    StatusBadge(discountText, if (selectedGym.contractDiscountPct <= 0) Emerald400 else Rose400, Slate950)
                }
                if (star != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Flagship Star: ${star.name} (${star.overall} OVR) — cutting triggers teammate holdouts & -22 relationship!", style = MaterialTheme.typography.labelSmall, color = Slate200)
                }
                if (selectedGym.lastIncidentNote.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Last Event: ${selectedGym.lastIncidentNote}", style = MaterialTheme.typography.labelSmall, color = Sky400)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onInvestGoodwill(selectedGym.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("gym_goodwill_button")
                    ) {
                        Icon(Icons.Filled.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GOODWILL $35K", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }
                    Button(
                        onClick = { onScoutProspect(selectedGym.id) },
                        enabled = selectedGym.canScoutProspect,
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("gym_scout_prospect_button")
                    ) {
                        Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (selectedGym.canScoutProspect) "PROSPECT $20K" else "REQ REL ≥ 70", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Camp Roster (${campFighters.size})",
                subtitle = "Teammates refuse to fight without +50% Split Bonus or Betrayal. 2-loss streak unlocks camp switch."
            )
        }

        if (campFighters.isEmpty()) {
            item {
                EmptyBroadcastState(
                    icon = Icons.Filled.FitnessCenter,
                    title = "No Active Fighters",
                    message = "Sign fighters or scout an early amateur prospect once relationship reaches 70+."
                )
            }
        } else {
            items(campFighters, key = { it.id }) { f ->
                val canSwitch = f.streak <= -2
                val isHoldout = f.statusNote.contains("holdout", ignoreCase = true)
                BroadcastCard(
                    onClick = { onInspectFighter(f.id) },
                    borderColor = if (isHoldout) Rose500 else if (canSwitch) Amber400 else Slate800
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FighterMonogramAvatar(fighter = f, sizeDp = 42)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(f.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                DisciplineBadge(f.disciplineEnum)
                            }
                            Text(
                                "${f.record.display} • OVR ${f.overall} • Streak ${if (f.streak > 0) "+${f.streak}" else f.streak}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (f.streak <= -2) Rose400 else Slate400
                            )
                            if (isHoldout) {
                                Text(f.statusNote, style = MaterialTheme.typography.labelSmall, color = Rose400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (canSwitch) {
                            OutlinedButton(
                                onClick = { switchTargetFighter = f },
                                border = BorderStroke(1.dp, Amber400),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp).testTag("switch_camp_${f.id}")
                            ) {
                                Text("SWITCH", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    val switching = switchTargetFighter
    if (switching != null) {
        ModalBottomSheet(onDismissRequest = { switchTargetFighter = null }, containerColor = Slate900, contentColor = Slate50) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("SWITCH CAMP: ${switching.name.uppercase()}", style = MaterialTheme.typography.headlineSmall, color = Amber400)
                Text("After losing 2+ in a row, ${switching.name} can leave ${switching.gymAffiliation} for a fresh training camp and specialty stat buff.", style = MaterialTheme.typography.bodySmall, color = Slate200)
                gyms.filter { !it.name.equals(switching.gymAffiliation, true) }.forEach { dest ->
                    BroadcastCard(onClick = {
                        onSwitchFighterGym(switching.id, dest.id)
                        switchTargetFighter = null
                    }, borderColor = Slate700) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dest.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                Text(dest.specialtyLabel, style = MaterialTheme.typography.labelSmall, color = Emerald400)
                            }
                            StatusBadge(dest.shortCode, Amber400, Amber950)
                        }
                    }
                }
            }
        }
    }
}
