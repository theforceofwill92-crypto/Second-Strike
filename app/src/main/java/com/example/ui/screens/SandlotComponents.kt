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
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnrestrictedFighterPickerSheet(
    pool: List<SandlotFighterOption>,
    cornerLabel: String,
    onSelect: (SandlotFighterOption) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var sourceFilter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, HOF, PRESET
    var genderFilter by remember { mutableStateOf("ALL") } // ALL, Men, Women
    var discFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(pool, query, sourceFilter, genderFilter, discFilter) {
        val q = query.trim().lowercase()
        pool.filter { opt ->
            val f = opt.fighter
            val srcOk = when (sourceFilter) {
                "ALL" -> true
                "HOF" -> opt.sourceTag == "HOF" || opt.sourceTag == "RETIRED"
                else -> opt.sourceTag == sourceFilter
            }
            val gOk = genderFilter == "ALL" || f.gender.equals(genderFilter, true)
            val dOk = discFilter == "ALL" || f.primaryDiscipline == discFilter
            val qOk = q.isEmpty() || f.name.lowercase().contains(q) || f.nickname.lowercase().contains(q) || f.weightClass.lowercase().contains(q)
            srcOk && gOk && dOk && qOk
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Slate950, contentColor = Slate50) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("SELECT $cornerLabel", style = MaterialTheme.typography.headlineSmall, color = Amber400)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search name, nickname, or weight class") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("sandlot_picker_search")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { BroadcastFilterChip("ALL", sourceFilter == "ALL", Emerald400) { sourceFilter = "ALL" } }
                item { BroadcastFilterChip("PRESETS", sourceFilter == "PRESET", Violet400) { sourceFilter = "PRESET" } }
                item { BroadcastFilterChip("HOF / RET", sourceFilter == "HOF", Amber400) { sourceFilter = "HOF" } }
                item { BroadcastFilterChip("ACTIVE", sourceFilter == "ACTIVE", Sky400) { sourceFilter = "ACTIVE" } }
                item { BroadcastFilterChip("MEN", genderFilter == "Men", Sky400) { genderFilter = if (genderFilter == "Men") "ALL" else "Men" } }
                item { BroadcastFilterChip("WOMEN", genderFilter == "Women", Violet400) { genderFilter = if (genderFilter == "Women") "ALL" else "Women" } }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { BroadcastFilterChip("ALL DISC", discFilter == "ALL", Emerald400) { discFilter = "ALL" } }
                items(Discipline.entries) { d ->
                    BroadcastFilterChip(d.shortCode, discFilter == d.name, disciplineAccent(d)) {
                        discFilter = if (discFilter == d.name) "ALL" else d.name
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { "${it.sourceTag}_${it.fighter.id}" }) { opt ->
                    val f = opt.fighter
                    BroadcastCard(
                        borderColor = when (opt.sourceTag) {
                            "PRESET" -> Violet400.copy(alpha = 0.6f)
                            "HOF" -> Amber400.copy(alpha = 0.6f)
                            "RETIRED" -> Rose400.copy(alpha = 0.45f)
                            else -> Slate800
                        },
                        onClick = { onSelect(opt) }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    DisciplineBadge(f.disciplineEnum)
                                    if (f.gender.equals("Women", true)) StatusBadge("W", Violet400, Violet950)
                                    StatusBadge(opt.sourceTag, Slate950, when (opt.sourceTag) {
                                        "PRESET" -> Violet400; "HOF" -> Amber400; "RETIRED" -> Rose400; else -> Emerald400
                                    })
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(f.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                Text("${f.weightClass} • Age ${f.age} • ${f.record.display}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                            KpiTile("OVR", "${f.overall}", Emerald400, modifier = Modifier.width(64.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomRulesetBuilderCard(
    rules: CustomRulesetConfig,
    onUpdate: (CustomRulesetConfig) -> Unit
) {
    BroadcastCard(borderColor = Violet400.copy(alpha = 0.45f)) {
        Text("CUSTOM RULESET BUILDER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Violet400)
        Spacer(Modifier.height(8.dp))

        Text("ARENA", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SandlotArena.entries) { a ->
                BroadcastFilterChip(a.label, rules.arena == a, Amber400) {
                    onUpdate(rules.copy(arena = a, preset = SandlotPreset.CUSTOM))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("GLOVE SIZE", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GloveSize.entries) { g ->
                BroadcastFilterChip(g.shortLabel, rules.gloveSize == g, Rose400) {
                    onUpdate(rules.copy(gloveSize = g, preset = SandlotPreset.CUSTOM))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("NO TIME LIMIT (FINISH ONLY)", style = MaterialTheme.typography.labelSmall, color = Slate200)
            Switch(
                checked = rules.noTimeLimit,
                onCheckedChange = { onUpdate(rules.copy(noTimeLimit = it, preset = SandlotPreset.CUSTOM)) },
                colors = SwitchDefaults.colors(checkedThumbColor = Slate950, checkedTrackColor = Rose400),
                modifier = Modifier.testTag("sandlot_ntl_switch")
            )
        }
        if (!rules.noTimeLimit) {
            Text("ROUNDS: ${rules.rounds}", style = MaterialTheme.typography.labelSmall, color = Emerald400)
            Slider(
                value = rules.rounds.toFloat(),
                onValueChange = { onUpdate(rules.copy(rounds = it.toInt(), preset = SandlotPreset.CUSTOM)) },
                valueRange = 1f..15f, steps = 13,
                colors = SliderDefaults.colors(thumbColor = Emerald400, activeTrackColor = Emerald400)
            )
        }

        Text("ROUND LENGTH", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf(2, 3, 5, 10)) { mins ->
                BroadcastFilterChip("${mins}m", rules.roundMinutes == mins, Sky400) {
                    onUpdate(rules.copy(roundMinutes = mins, preset = SandlotPreset.CUSTOM))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ALTERNATING RULES", style = MaterialTheme.typography.labelSmall, color = Slate200)
                Text("Odd rds: Striking only • Even rds: Full MMA", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate400)
            }
            Switch(
                checked = rules.alternatingRules,
                onCheckedChange = { onUpdate(rules.copy(alternatingRules = it, preset = SandlotPreset.CUSTOM)) },
                colors = SwitchDefaults.colors(checkedThumbColor = Slate950, checkedTrackColor = Violet400),
                modifier = Modifier.testTag("sandlot_alt_rules_switch")
            )
        }

        Spacer(Modifier.height(8.dp))
        Text("LEGAL TECHNIQUES", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Spacer(Modifier.height(4.dp))
        val techs = listOf(
            Triple("Punches", rules.allowPunches) { v: Boolean -> rules.copy(allowPunches = v, preset = SandlotPreset.CUSTOM) },
            Triple("Kicks", rules.allowKicks) { v: Boolean -> rules.copy(allowKicks = v, preset = SandlotPreset.CUSTOM) },
            Triple("Elbows", rules.allowElbows) { v: Boolean -> rules.copy(allowElbows = v, preset = SandlotPreset.CUSTOM) },
            Triple("Knees", rules.allowKnees) { v: Boolean -> rules.copy(allowKnees = v, preset = SandlotPreset.CUSTOM) },
            Triple("Soccer Kicks", rules.allowSoccerKicks) { v: Boolean -> rules.copy(allowSoccerKicks = v, preset = SandlotPreset.CUSTOM) },
            Triple("Takedowns", rules.allowTakedowns) { v: Boolean -> rules.copy(allowTakedowns = v, preset = SandlotPreset.CUSTOM) },
            Triple("GnP Strikes", rules.allowGroundStrikes) { v: Boolean -> rules.copy(allowGroundStrikes = v, preset = SandlotPreset.CUSTOM) },
            Triple("Submissions", rules.allowSubmissions) { v: Boolean -> rules.copy(allowSubmissions = v, preset = SandlotPreset.CUSTOM) },
            Triple("Stand-Ups", rules.allowStandUps) { v: Boolean -> rules.copy(allowStandUps = v, preset = SandlotPreset.CUSTOM) }
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(techs) { (label, enabled, updater) ->
                BroadcastFilterChip(label, enabled, Emerald400) { onUpdate(updater(!enabled)) }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("SCORING MODE", style = MaterialTheme.typography.labelSmall, color = Slate400)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SandlotScoring.entries) { mode ->
                BroadcastFilterChip(mode.shortLabel, rules.scoringMode == mode, Amber400) {
                    onUpdate(rules.copy(scoringMode = mode, preset = SandlotPreset.CUSTOM))
                }
            }
        }
    }
}

@Composable
fun MonteCarloResultCard(res: MonteCarloBatchResult) {
    val redPct = (res.redWins * 100f / res.runs.coerceAtLeast(1)).coerceIn(0f, 100f)
    val bluePct = (res.blueWins * 100f / res.runs.coerceAtLeast(1)).coerceIn(0f, 100f)
    val drawPct = (res.draws * 100f / res.runs.coerceAtLeast(1)).coerceIn(0f, 100f)
    val avgDurStr = remember(res.avgDurationMinutes) { String.format(Locale.US, "%.1f min", res.avgDurationMinutes) }

    BroadcastCard(borderColor = Emerald400.copy(alpha = 0.65f), containerColor = Slate900) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("MONTE CARLO RESULTS (${res.runs}X RUNS)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Emerald400)
            StatusBadge("ZERO SAVED", Slate950, Sky400)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${res.redName}: ${redPct.toInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Rose400, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("${res.blueName}: ${bluePct.toInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Sky400, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(5.dp))
        Row(modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Slate800)) {
            if (redPct > 0f) Box(modifier = Modifier.weight(redPct).fillMaxHeight().background(Rose500))
            if (drawPct > 0f) Box(modifier = Modifier.weight(drawPct).fillMaxHeight().background(Amber400))
            if (bluePct > 0f) Box(modifier = Modifier.weight(bluePct).fillMaxHeight().background(Sky500))
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KpiTile("KO/TKO", "${res.koTkoCount}", Rose400, modifier = Modifier.weight(1f))
            KpiTile("SUB", "${res.subCount}", Violet400, modifier = Modifier.weight(1f))
            KpiTile("DEC", "${res.decCount}", Sky400, modifier = Modifier.weight(1f))
            KpiTile("DRAW", "${res.drawCount}", Amber400, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Avg Duration: $avgDurStr", style = MaterialTheme.typography.labelSmall, color = Slate200)
            Text("Avg Excitement: ${res.avgExcitement}/99", style = MaterialTheme.typography.labelSmall, color = Amber400)
        }
        if (res.fastestFinishLabel != "—") {
            Spacer(Modifier.height(3.dp))
            Text("Fastest Finish: ${res.fastestFinishLabel}", style = MaterialTheme.typography.labelSmall, color = Emerald400)
        }
    }
}
