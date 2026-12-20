package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.example.domain.engine.*
import com.example.domain.model.GameState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun FightWeekScreen(
    state: GameState,
    session: FightWeekSession,
    onAdvanceDay: () -> Unit,
    onResolveMissedWeight: (MissedWeightAction) -> Unit,
    onResolveInjury: (ReplacementCandidate?) -> Unit,
    onLaunchBroadcast: () -> Unit,
    onClose: () -> Unit
) {
    val event = state.events.firstOrNull { it.id == session.eventId }
    var showReplacementDrawer by remember(session.activeDisruption?.id) {
        mutableStateOf(session.activeDisruption is FightWeekDisruption.InjuryWithdrawal)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate900)
                    .border(1.dp, Slate800)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusBadge("FIGHT WEEK", Amber400, Amber950)
                    Column {
                        Text(
                            session.eventTitle.uppercase(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 17.sp),
                            color = Slate50,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${event?.city ?: ""} • ${event?.bouts?.size ?: 0} Bouts • Hype ${event?.hype ?: 0}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_fight_week_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Fight Week", tint = Slate200)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 6-Day Timeline Strip
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FightWeekDay.entries) { day ->
                            val isCurrent = day == session.currentDay
                            val isDone = day.ordinal < session.currentDay.ordinal
                            val color = when {
                                isCurrent && session.activeDisruption != null -> Rose400
                                isCurrent -> Amber400
                                isDone -> Emerald400
                                else -> Slate500
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) color.copy(alpha = 0.16f) else Slate900)
                                    .border(1.dp, if (isCurrent) color else Slate800, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isDone) "✓ ${day.shortLabel}" else day.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = color
                                )
                            }
                        }
                    }
                }

                // Current Day Status Card
                item {
                    BroadcastCard(borderColor = if (session.activeDisruption != null) Rose400 else Amber500.copy(alpha = 0.5f)) {
                        Text(
                            "DAY ${session.currentDay.dayNumber} OF 6 • ${session.currentDay.shortLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (session.activeDisruption != null) Rose400 else Amber400
                        )
                        Text(session.currentDay.title.uppercase(), style = MaterialTheme.typography.headlineMedium, color = Slate50)
                        Text(session.currentDay.subtitle, style = MaterialTheme.typography.bodyMedium, color = Slate200)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiTile("Card Hype", "${event?.hype ?: 0}%", Amber400, modifier = Modifier.weight(1f))
                            KpiTile(
                                "Week Delta",
                                "${if (session.hypeDeltaTotal >= 0) "+" else ""}${session.hypeDeltaTotal}",
                                if (session.hypeDeltaTotal >= 0) Emerald400 else Rose400,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile("Active Bouts", "${event?.bouts?.size ?: 0}", Sky400, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Active Disruption: Missed Weight Crisis
                item {
                    val mw = session.activeDisruption as? FightWeekDisruption.MissedWeight
                    AnimatedVisibility(visible = mw != null) {
                        if (mw != null) {
                            BroadcastCard(borderColor = Rose500, containerColor = Rose950.copy(alpha = 0.4f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Scale, contentDescription = null, tint = Rose400)
                                    Text("OFFICIAL WEIGH-IN CRISIS", style = MaterialTheme.typography.labelSmall, color = Rose400)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "${mw.fighterName} MISSED WEIGHT (+${mw.weightOverLbs} LBS)",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Slate50
                                )
                                Text(
                                    "Cut Difficulty ${mw.cutDifficulty}/100 • Opponent: ${mw.opponentName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Slate200
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onResolveMissedWeight(MissedWeightAction.FINE_CATCHWEIGHT) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Amber400, contentColor = Slate950),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mw_fine_button")
                                ) {
                                    Text(
                                        "FINE ${mw.finePct}% (${DynastyEngine.formatMoneyShort(mw.fineAmount)}) & CATCHWEIGHT",
                                        fontWeight = FontWeight.Bold, fontSize = 12.sp
                                    )
                                }
                                if (mw.isTitleFight) {
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = { onResolveMissedWeight(MissedWeightAction.TITLE_STRIP) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Sky400, contentColor = Slate950),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mw_strip_button")
                                    ) {
                                        Text(
                                            if (mw.isChampion) "STRIP CHAMPION • KEEP FIGHT FOR CHALLENGER"
                                            else "INELIGIBLE FOR BELT • KEEP FIGHT ON",
                                            fontWeight = FontWeight.Bold, fontSize = 12.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onResolveMissedWeight(MissedWeightAction.CANCEL_BOUT) },
                                    border = BorderStroke(1.dp, Rose400),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mw_cancel_button")
                                ) {
                                    Text("CANCEL BOUT (-12 HYPE)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Active Disruption: Injury Withdrawal Card
                item {
                    val inj = session.activeDisruption as? FightWeekDisruption.InjuryWithdrawal
                    AnimatedVisibility(visible = inj != null) {
                        if (inj != null) {
                            BroadcastCard(borderColor = Rose500, containerColor = Rose950.copy(alpha = 0.4f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = Rose400)
                                    Text("${inj.slotLabel} WITHDRAWAL", style = MaterialTheme.typography.labelSmall, color = Rose400)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("${inj.withdrawnFighterName} PULLED FROM CARD", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                                Text(
                                    "${inj.injuryReason} • ${inj.opponentName} awaits a 48-hour replacement.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Slate200
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { showReplacementDrawer = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = Rose400, contentColor = Slate950),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_replacement_drawer_button")
                                ) {
                                    Text("OPEN SHORT-NOTICE REPLACEMENT DRAWER", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Log Feed
                item { SectionHeader(title = "Fight Week Wire", subtitle = "Live backstage & commission updates") }
                items(session.logs) { entry ->
                    BroadcastCard(borderColor = if (entry.isAlert) Rose500.copy(alpha = 0.6f) else Slate800) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(entry.day.shortLabel, Slate200, Slate800)
                            StatusBadge(entry.tag, if (entry.isAlert) Rose400 else Emerald400, Slate950)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(entry.message, style = MaterialTheme.typography.bodyMedium, color = Slate50)
                    }
                }
            }

            // Bottom Action Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate900)
                    .border(1.dp, Slate800)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                val nextDay = FightWeekDay.entries.getOrNull(session.currentDay.ordinal + 1)
                Button(
                    onClick = {
                        if (session.readyForBroadcast) onLaunchBroadcast() else onAdvanceDay()
                    },
                    enabled = session.activeDisruption == null && (event?.bouts?.isNotEmpty() == true),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (session.readyForBroadcast) Amber400 else Emerald500,
                        contentColor = Slate950
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("fight_week_advance_button")
                ) {
                    Text(
                        text = when {
                            session.activeDisruption != null -> "RESOLVE CRISIS TO CONTINUE"
                            session.readyForBroadcast -> "WALK OUT — GO LIVE!"
                            nextDay != null -> "ADVANCE TO ${nextDay.shortLabel} (${nextDay.title.uppercase()})"
                            else -> "GO LIVE"
                        },
                        fontWeight = FontWeight.Bold
                    )
                    if (session.activeDisruption == null) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    val injDisruption = session.activeDisruption as? FightWeekDisruption.InjuryWithdrawal
    if (showReplacementDrawer && injDisruption != null) {
        ReplacementDrawerSheet(
            disruption = injDisruption,
            cashBalance = state.finances.cashBalance,
            onDismiss = { showReplacementDrawer = false },
            onSelectReplacement = { cand ->
                showReplacementDrawer = false
                onResolveInjury(cand)
            },
            onCancelBout = {
                showReplacementDrawer = false
                onResolveInjury(null)
            }
        )
    }
}
