package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.*
import com.example.domain.model.*
import com.example.ui.components.BroadcastCard
import com.example.ui.components.BroadcastFilterChip
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoPromotionSummitModal(
    state: GameState,
    onDismiss: () -> Unit,
    onSignDeal: (ourFighterId: String, rival: RivalChampionPreset, splitPct: Int, ruleset: CoPromoRuleset, venue: NeutralVenueOption) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ourCandidates = remember(state.roster) {
        state.roster
            .filter { it.statusEnum == FighterStatus.ACTIVE && it.isAvailableToFight && !it.id.startsWith("rival_") }
            .sortedWith(compareByDescending<Fighter> { it.isChampion }.thenByDescending { it.starPower })
            .take(12)
    }

    var selectedOurId by remember { mutableStateOf(ourCandidates.firstOrNull()?.id ?: "") }
    var selectedRival by remember { mutableStateOf(CoPromotionEngine.rivalChampions.first()) }
    var ourSplitPct by remember { mutableIntStateOf(55) } // 50..70
    var selectedRuleset by remember { mutableStateOf(CoPromoRuleset.HYBRID_4OZ_BOXING) }
    var selectedVenue by remember { mutableStateOf(CoPromotionEngine.neutralVenues.first()) }

    val ourFighter = ourCandidates.firstOrNull { it.id == selectedOurId }
    val acceptance = remember(ourFighter, selectedRival, ourSplitPct, selectedRuleset, selectedVenue) {
        ourFighter?.let {
            CoPromotionEngine.evaluateDealAcceptance(ourSplitPct, selectedRuleset, selectedVenue, it, selectedRival)
        }
    }
    val acceptColor = when {
        (acceptance?.score ?: 0) >= 80 -> Emerald400
        (acceptance?.score ?: 0) >= 60 -> Amber400
        else -> Rose400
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CO-PROMOTION SUMMIT", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                    Text(
                        "Cross-promotion super-fights • +45% PPV buyrate surge",
                        style = MaterialTheme.typography.labelSmall,
                        color = Violet400
                    )
                }
                StatusBadge("+45% PPV", Violet400, Violet950)
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_copromo_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Co-Promotion Summit", tint = Slate400)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                // Step 1: Select Our Champion / Star
                item {
                    BroadcastCard(borderColor = Emerald500.copy(alpha = 0.4f), containerColor = Slate900) {
                        Text("1. SELECT OUR HEADLINER", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ourCandidates, key = { it.id }) { fighter ->
                                val selected = fighter.id == selectedOurId
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Emerald950 else Slate850,
                                    border = BorderStroke(1.dp, if (selected) Emerald400 else Slate700),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedOurId = fighter.id }
                                        .testTag("copromo_our_${fighter.id}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Text(
                                            fighter.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) Emerald400 else Slate50,
                                            maxLines = 1
                                        )
                                        Text(
                                            "${fighter.disciplineEnum.shortCode} ${fighter.weightClass} • ${if (fighter.isChampion) "CHAMP" else "STR ${fighter.starPower}"}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Slate400
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 2: Select Rival Champion
                item {
                    BroadcastCard(borderColor = Violet400.copy(alpha = 0.45f), containerColor = Slate900) {
                        Text("2. SELECT RIVAL CHAMPION", style = MaterialTheme.typography.labelSmall, color = Violet400)
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CoPromotionEngine.rivalChampions.forEach { rival ->
                                val selected = rival.id == selectedRival.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Violet950 else Slate850,
                                    border = BorderStroke(1.dp, if (selected) Violet400 else Slate700),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedRival = rival
                                            selectedRuleset = rival.preferredRuleset
                                        }
                                        .testTag("copromo_rival_${rival.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rival.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (selected) Slate50 else Slate200)
                                            Text("${rival.promotion} • ${rival.discipline.shortCode} ${rival.weightClass} • ${rival.record.display}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                        }
                                        StatusBadge("STR ${rival.starPower}", Amber400, Slate950)
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 3: PPV Split Slider (50/50 to 70/30)
                item {
                    BroadcastCard(borderColor = Amber500.copy(alpha = 0.45f), containerColor = Slate900) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("3. PPV REVENUE SPLIT", style = MaterialTheme.typography.labelSmall, color = Amber400)
                            Text(
                                "YOU $ourSplitPct% / RIVAL ${100 - ourSplitPct}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = Amber400
                            )
                        }
                        Slider(
                            value = ourSplitPct.toFloat(),
                            onValueChange = { ourSplitPct = it.roundToInt().coerceIn(50, 70) },
                            valueRange = 50f..70f,
                            steps = 3,
                            colors = SliderDefaults.colors(thumbColor = Amber400, activeTrackColor = Amber500, inactiveTrackColor = Slate800),
                            modifier = Modifier.testTag("copromo_split_slider")
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("50/50 (Easiest Deal)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Emerald400)
                            Text("70/30 (Aggressive)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Rose400)
                        }
                    }
                }

                // Step 4: Ruleset Compromise
                item {
                    BroadcastCard(borderColor = Sky500.copy(alpha = 0.45f), containerColor = Slate900) {
                        Text("4. RULESET COMPROMISE", style = MaterialTheme.typography.labelSmall, color = Sky400)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CoPromoRuleset.entries) { rule ->
                                BroadcastFilterChip(
                                    label = rule.label,
                                    selected = selectedRuleset == rule,
                                    accent = Sky400,
                                    onClick = { selectedRuleset = rule }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(selectedRuleset.detail, style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                }

                // Step 5: Neutral Venue Site Fee
                item {
                    BroadcastCard(borderColor = Slate800, containerColor = Slate900) {
                        Text("5. NEUTRAL VENUE SITE FEE", style = MaterialTheme.typography.labelSmall, color = Slate200)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CoPromotionEngine.neutralVenues, key = { it.id }) { venue ->
                                val selected = venue.id == selectedVenue.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Sky950 else Slate850,
                                    border = BorderStroke(1.dp, if (selected) Sky400 else Slate700),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedVenue = venue }
                                        .testTag("copromo_venue_${venue.id}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Text(venue.city, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (selected) Sky400 else Slate200)
                                        Text("Fee ${DynastyEngine.formatMoneyShort(venue.siteFee)} • ${DynastyEngine.formatCompact(venue.capacity.toLong())} cap", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate400)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Acceptance Meter
                if (acceptance != null) {
                    item {
                        BroadcastCard(borderColor = acceptColor.copy(alpha = 0.6f), containerColor = Slate850) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("PARTNER ACCEPTANCE", style = MaterialTheme.typography.labelSmall, color = acceptColor)
                                Text(
                                    "${acceptance.score}% (${if (acceptance.accepted) "READY" else "NEEDS >= 60%"})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = acceptColor
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (acceptance.score / 100f).coerceIn(0f, 1f) },
                                color = acceptColor,
                                trackColor = Slate950,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(acceptance.statusText, style = MaterialTheme.typography.labelSmall, color = Slate200)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (ourFighter != null) {
                        onSignDeal(ourFighter.id, selectedRival, ourSplitPct, selectedRuleset, selectedVenue)
                    }
                },
                enabled = acceptance?.accepted == true && ourFighter != null,
                colors = ButtonDefaults.buttonColors(containerColor = Violet400, contentColor = Slate950),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp, top = 6.dp)
                    .height(50.dp)
                    .testTag("copromo_sign_button")
            ) {
                Icon(Icons.Filled.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("SIGN SUPER-FIGHT (+45% PPV)", fontWeight = FontWeight.Bold)
            }
        }
    }
}
