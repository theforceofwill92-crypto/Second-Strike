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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ExhibitionPresets
import com.example.domain.engine.ExhibitionSandlotEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ExhibitionSandlotScreen(
    state: GameState,
    onLaunchLiveBout: (red: Fighter, blue: Fighter, rules: CustomRulesetConfig, primeStats: Boolean, equalizeWeight: Boolean) -> Unit
) {
    val pickerPool = remember(state.roster, state.history.hallOfFame) {
        ExhibitionPresets.buildPickerPool(state)
    }
    var redOpt by remember(pickerPool) { mutableStateOf(pickerPool.firstOrNull()) }
    var blueOpt by remember(pickerPool) { mutableStateOf(pickerPool.getOrNull(1) ?: pickerPool.firstOrNull()) }
    var rules by remember { mutableStateOf(CustomRulesetConfig.fromPreset(SandlotPreset.PRIDE_RULES)) }
    var primeStats by remember { mutableStateOf(true) }
    var equalizeWeight by remember { mutableStateOf(false) }
    var showRulesBuilder by remember { mutableStateOf(true) }
    var pickerTargetCorner by remember { mutableStateOf<Int?>(null) } // 0=Red, 1=Blue
    var batchResult by remember { mutableStateOf<MonteCarloBatchResult?>(null) }

    val redPreview = remember(redOpt, blueOpt, primeStats, equalizeWeight) {
        redOpt?.fighter?.let { ExhibitionSandlotEngine.applyModifiers(it, primeStats, equalizeWeight, blueOpt?.fighter) }
    }
    val bluePreview = remember(blueOpt, redOpt, primeStats, equalizeWeight) {
        blueOpt?.fighter?.let { ExhibitionSandlotEngine.applyModifiers(it, primeStats, equalizeWeight, redOpt?.fighter) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner
        item {
            BroadcastCard(borderColor = Violet400.copy(alpha = 0.65f), containerColor = Violet950.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusBadge("ISOLATED SCRATCH STATE", Slate950, Violet400)
                        Spacer(Modifier.height(4.dp))
                        Text("EXHIBITION SANDLOT", style = MaterialTheme.typography.headlineMedium, color = Slate50)
                        Text(
                            "Dream fights & custom rulesets — zero impact on records, finances, rankings, or injuries.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200
                        )
                    }
                    Icon(Icons.Filled.Whatshot, contentDescription = null, tint = Amber400, modifier = Modifier.size(30.dp))
                }
            }
        }

        // Unrestricted Red vs Blue Corners
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SandlotCornerCard(
                    cornerLabel = "RED CORNER",
                    option = redOpt,
                    effectiveFighter = redPreview,
                    accent = Rose400,
                    testTag = "sandlot_pick_red",
                    modifier = Modifier.weight(1f)
                ) { pickerTargetCorner = 0 }

                IconButton(
                    onClick = { val tmp = redOpt; redOpt = blueOpt; blueOpt = tmp; batchResult = null },
                    modifier = Modifier.testTag("sandlot_swap_corners")
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap corners", tint = Amber400)
                }

                SandlotCornerCard(
                    cornerLabel = "BLUE CORNER",
                    option = blueOpt,
                    effectiveFighter = bluePreview,
                    accent = Sky400,
                    testTag = "sandlot_pick_blue",
                    modifier = Modifier.weight(1f)
                ) { pickerTargetCorner = 1 }
            }
        }

        // Prime Stats & Equalize Weight Toggles
        item {
            BroadcastCard(borderColor = Slate800) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PRIME STATS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Emerald400)
                            Text("Peak chin/cardio/spd", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Slate400)
                        }
                        Switch(
                            checked = primeStats,
                            onCheckedChange = { primeStats = it; batchResult = null },
                            colors = SwitchDefaults.colors(checkedThumbColor = Slate950, checkedTrackColor = Emerald400),
                            modifier = Modifier.testTag("sandlot_prime_toggle")
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("EQ. WEIGHT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Amber400)
                            Text("Openweight parity", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Slate400)
                        }
                        Switch(
                            checked = equalizeWeight,
                            onCheckedChange = { equalizeWeight = it; batchResult = null },
                            colors = SwitchDefaults.colors(checkedThumbColor = Slate950, checkedTrackColor = Amber400),
                            modifier = Modifier.testTag("sandlot_equalize_toggle")
                        )
                    }
                }
            }
        }

        // Ruleset Presets Strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("RULESET PRESETS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Amber400)
                TextButton(onClick = { showRulesBuilder = !showRulesBuilder }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (showRulesBuilder) "HIDE BUILDER" else "CUSTOMIZE", color = Violet400, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SandlotPreset.entries.filter { it != SandlotPreset.CUSTOM }) { preset ->
                    BroadcastFilterChip(preset.label, rules.preset == preset, Amber400) {
                        rules = CustomRulesetConfig.fromPreset(preset)
                        batchResult = null
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Active: ${rules.activeSummary}", style = MaterialTheme.typography.labelSmall, color = Sky400)
        }

        // Expandable Custom Ruleset Builder
        if (showRulesBuilder) {
            item {
                CustomRulesetBuilderCard(rules = rules) {
                    rules = it
                    batchResult = null
                }
            }
        }

        // Action Buttons: Single Live Play-by-Play + Monte Carlo 100x
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val r = redOpt?.fighter
                        val b = blueOpt?.fighter
                        if (r != null && b != null) onLaunchLiveBout(r, b, rules, primeStats, equalizeWeight)
                    },
                    enabled = redOpt != null && blueOpt != null,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f).height(52.dp).testTag("sandlot_live_sim_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("LIVE PLAY-BY-PLAY", fontWeight = FontWeight.Black, fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val r = redOpt?.fighter
                        val b = blueOpt?.fighter
                        if (r != null && b != null) {
                            batchResult = ExhibitionSandlotEngine.runMonteCarloBatch(r, b, rules, primeStats, equalizeWeight, runs = 100)
                        }
                    },
                    enabled = redOpt != null && blueOpt != null,
                    border = BorderStroke(1.dp, Amber400),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("sandlot_batch_sim_button")
                ) {
                    Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SIMULATE 100X", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        // Monte Carlo Batch Results Card
        batchResult?.let { res ->
            item { MonteCarloResultCard(res) }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }

    pickerTargetCorner?.let { corner ->
        UnrestrictedFighterPickerSheet(
            pool = pickerPool,
            cornerLabel = if (corner == 0) "RED CORNER" else "BLUE CORNER",
            onSelect = { picked ->
                if (corner == 0) redOpt = picked else blueOpt = picked
                batchResult = null
                pickerTargetCorner = null
            },
            onDismiss = { pickerTargetCorner = null }
        )
    }
}

@Composable
private fun SandlotCornerCard(
    cornerLabel: String,
    option: SandlotFighterOption?,
    effectiveFighter: Fighter?,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onPick: () -> Unit
) {
    BroadcastCard(borderColor = accent.copy(alpha = 0.55f), containerColor = Slate900, modifier = modifier, onClick = onPick) {
        Text(cornerLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = accent)
        Spacer(Modifier.height(4.dp))
        if (option != null && effectiveFighter != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                DisciplineBadge(effectiveFighter.disciplineEnum)
                StatusBadge(option.sourceTag, Slate950, accent)
            }
            Spacer(Modifier.height(4.dp))
            Text(effectiveFighter.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${effectiveFighter.weightClass} • Age ${effectiveFighter.age}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("OVR ${effectiveFighter.overall} • CHN ${effectiveFighter.attributes.chin}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 10.sp), color = Emerald400)
        } else {
            Text("Tap to select", style = MaterialTheme.typography.labelSmall, color = Slate500)
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = onPick,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(testTag)
        ) {
            Text("CHANGE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}
