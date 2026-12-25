package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.LiveSessionCursor

@Composable
fun LiveFightNightScreen(
    session: LiveFightNightSession,
    onStep: () -> Unit,
    onSkipFinish: () -> Unit,
    onQuickSimPrelims: () -> Unit = {},
    onToggleAutoPlay: () -> Unit,
    onFinishEvent: () -> Unit,
    onClose: () -> Unit
) {
    val event = session.event
    val simBout = session.activeSimBout
    val discipline = simBout?.bout?.disciplineEnum ?: event.disciplineEnum
    val accent = disciplineAccent(discipline)
    var showRoundTable by remember(session.currentBoutIndex) { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val hasPrelims = remember(session) { LiveSessionCursor.hasPrelimsRemaining(session) }

    // Round-end & finish haptic bell cues
    LaunchedEffect(session.currentBoutIndex, session.currentRoundIndex, session.isBoutFinished) {
        if (session.currentRoundIndex >= 0) {
            haptics.performHapticFeedback(
                if (session.isBoutFinished) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (session.finishedEvent && session.summary != null) {
            EventCompleteSummary(
                summary = session.summary,
                bouts = session.simulatedBouts,
                onClose = onClose
            )
            return@Box
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Live Broadcast Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate900)
                    .border(width = 1.dp, color = Slate800)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusBadge(
                        text = if (session.isExhibition) "EXHIBITION" else "LIVE",
                        color = if (session.isExhibition) Slate950 else Slate50,
                        backgroundColor = if (session.isExhibition) Violet400 else Rose500
                    )
                    Column {
                        Text(
                            text = event.title.uppercase(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 17.sp),
                            color = Slate50,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (session.isExhibition) event.subtitle else "Bout ${session.currentBoutIndex + 1}/${session.simulatedBouts.size} • ${discipline.arenaType} • ${discipline.gloveSpec}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_live_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Fight Night", tint = Slate200)
                }
            }

            if (simBout != null) {
                val red = simBout.redFighter
                val blue = simBout.blueFighter
                val visibleRounds = if (session.currentRoundIndex >= 0) simBout.rounds.take(session.currentRoundIndex + 1) else emptyList()
                val activeRound = visibleRounds.lastOrNull()

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Fight Header Banner with Red vs Blue Tale of the Tape
                    item {
                        BroadcastCard(borderColor = if (simBout.bout.isTitleFight) Amber500 else accent.copy(alpha = 0.55f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(simBout.bout.slotEnum.label, Slate50, Slate800)
                                    StatusBadge(discipline.shortCode, accent, Slate950)
                                    if (simBout.bout.isTitleFight) StatusBadge("TITLE", Amber400, Amber950)
                                }
                                Text(
                                    if (discipline == Discipline.SUMO) "OPENWEIGHT • NO CLOCK"
                                    else "${simBout.bout.rounds}×${simBout.bout.roundMinutes}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Slate400
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("RED CORNER", style = MaterialTheme.typography.labelSmall, color = Rose400)
                                    Text(red.name.uppercase(), style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp), color = Slate50, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${red.record.display} • OVR ${red.overall}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = when {
                                            session.isBoutFinished -> "FINAL"
                                            session.currentRoundIndex < 0 -> if (discipline == Discipline.SUMO) "TACHIAI" else "WALKOUT"
                                            discipline == Discipline.WRESTLING -> "P${session.currentRoundIndex + 1}"
                                            discipline == Discipline.SUMO -> "BURST"
                                            else -> "RD ${session.currentRoundIndex + 1}"
                                        },
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily, fontSize = 15.sp),
                                        color = if (session.isBoutFinished) Emerald400 else Amber400
                                    )
                                    Text("VS", style = MaterialTheme.typography.labelSmall, color = Slate500)
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text("BLUE CORNER", style = MaterialTheme.typography.labelSmall, color = Sky400)
                                    Text(blue.name.uppercase(), style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp), color = Slate50, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
                                    Text("${blue.record.display} • OVR ${blue.overall}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                            }
                        }
                    }

                    // Dynamic Discipline Arena Canvas
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Slate900)
                                .border(1.dp, Slate800, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            ArenaVisualizerCanvas(
                                discipline = discipline,
                                accent = accent,
                                roundActive = session.currentRoundIndex >= 0 && !session.isBoutFinished,
                                winnerCorner = if (session.isBoutFinished) when (simBout.winnerId) { red.id -> 1; blue.id -> 2; else -> 0 } else -1
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(discipline.arenaType.uppercase(), style = MaterialTheme.typography.labelSmall, color = Slate400)
                                Text(
                                    text = when {
                                        session.isBoutFinished && discipline == Discipline.SUMO -> "${simBout.method.label} • DOHYO ${simBout.finishClock}"
                                        session.isBoutFinished -> "${simBout.method.label} • ${if (discipline == Discipline.WRESTLING) "P" else "R"}${simBout.finishRound} ${simBout.finishClock}"
                                        activeRound != null && discipline == Discipline.WRESTLING -> "PERIOD ${activeRound.roundNumber} • ${visibleRounds.sumOf { it.redPoints }}-${visibleRounds.sumOf { it.bluePoints }}"
                                        activeRound != null && discipline == Discipline.SUMO -> "NO CLOCK • TACHIAI CLASH"
                                        activeRound != null -> "ROUND ${activeRound.roundNumber} IN PROGRESS"
                                        else -> "RULES: ${discipline.allowedTechniques.uppercase().take(32)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = if (session.isBoutFinished) Emerald400 else Slate50,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Live Health/Stamina Vitals & Dynamic Finish Odds
                    item {
                        FighterVitalBars(
                            redName = red.name,
                            blueName = blue.name,
                            redHealth = activeRound?.redHealth ?: 100,
                            blueHealth = activeRound?.blueHealth ?: 100,
                            redStamina = activeRound?.redStamina ?: 100,
                            blueStamina = activeRound?.blueStamina ?: 100,
                            doctorAlert = activeRound?.doctorCheck == true
                        )
                    }

                    if (activeRound != null && !session.isBoutFinished) {
                        item {
                            FinishProbabilityPanel(probs = activeRound.finishProbabilities, discipline = discipline)
                        }
                    }

                    // Official Decision & 3-Judge Scorecard Matrix when finished
                    item {
                        AnimatedVisibility(visible = session.isBoutFinished) {
                            BroadcastCard(borderColor = Emerald400, containerColor = Emerald950.copy(alpha = 0.50f)) {
                                Text("OFFICIAL RESULT", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (simBout.winnerId != null) "${simBout.winnerName.uppercase()} WINS" else "MAJORITY DRAW",
                                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                                    color = Slate50
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${simBout.method.label} • Round ${simBout.finishRound} (${simBout.finishClock})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Emerald400
                                    )
                                    StatusBadge("RATING ${simBout.excitementScore}", Amber400, Amber950)
                                }
                                if ((discipline == Discipline.GRAPPLING || discipline == Discipline.WRESTLING) && simBout.overtimeNote.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    StatusBadge(simBout.overtimeNote, if (discipline == Discipline.WRESTLING) Violet400 else Sky400, Slate950)
                                } else if (simBout.judgeScorecards.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    JudgeScorecardMatrix(simBout.judgeScorecards, red.name, blue.name)
                                }
                            }
                        }
                    }

                    // Live Discipline-Specific Telemetry (Totals vs By Round Toggle)
                    if (visibleRounds.isNotEmpty()) {
                        item {
                            BroadcastCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("FIGHT TELEMETRY", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(
                                            selected = !showRoundTable,
                                            onClick = { showRoundTable = false },
                                            label = { Text("TOTALS", fontSize = 11.sp) },
                                            modifier = Modifier.testTag("stats_totals_chip")
                                        )
                                        FilterChip(
                                            selected = showRoundTable,
                                            onClick = { showRoundTable = true },
                                            label = { Text("ROUNDS", fontSize = 11.sp) },
                                            modifier = Modifier.testTag("stats_rounds_chip")
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                if (!showRoundTable) {
                                    val isMatOnly = discipline == Discipline.GRAPPLING || discipline == Discipline.WRESTLING || discipline == Discipline.SUMO
                                    val hasGrapple = discipline == Discipline.MMA || discipline == Discipline.COMBAT_SAMBO || isMatOnly
                                    if (!isMatOnly) {
                                        TelemetryDuelBar("SIG STRIKES", visibleRounds.sumOf { it.redSigStrikes }, visibleRounds.sumOf { it.blueSigStrikes })
                                        Spacer(Modifier.height(8.dp))
                                        TelemetryDuelBar("KNOCKDOWNS", visibleRounds.sumOf { it.redKnockdowns }, visibleRounds.sumOf { it.blueKnockdowns })
                                    }
                                    if (hasGrapple) {
                                        if (!isMatOnly) Spacer(Modifier.height(8.dp))
                                        TelemetryDuelBar(if (discipline == Discipline.SUMO) "BELT PUSHES" else "TAKEDOWNS", visibleRounds.sumOf { it.redTakedowns }, visibleRounds.sumOf { it.blueTakedowns })
                                        Spacer(Modifier.height(8.dp))
                                        TelemetryDuelBar("CONTROL (S)", visibleRounds.sumOf { it.redControlSeconds }, visibleRounds.sumOf { it.blueControlSeconds })
                                        if (discipline != Discipline.WRESTLING && discipline != Discipline.SUMO) {
                                            Spacer(Modifier.height(8.dp))
                                            TelemetryDuelBar("SUB ATTEMPTS", visibleRounds.sumOf { it.redSubAttempts }, visibleRounds.sumOf { it.blueSubAttempts })
                                        }
                                    }
                                    if (isMatOnly || discipline == Discipline.COMBAT_SAMBO) {
                                        Spacer(Modifier.height(8.dp))
                                        TelemetryDuelBar(if (discipline == Discipline.WRESTLING) "TECH POINTS" else "POINTS", visibleRounds.sumOf { it.redPoints }, visibleRounds.sumOf { it.bluePoints })
                                    }
                                } else {
                                    RoundByRoundBreakdown(visibleRounds, discipline)
                                }
                            }
                        }
                    }

                    // Play-by-Play Commentary Stream
                    item {
                        SectionHeader(
                            title = "Play-by-Play Feed",
                            subtitle = if (session.currentRoundIndex < 0) "Press Start Fight to begin live broadcast" else "Rounds 1–${session.currentRoundIndex + 1}"
                        )
                    }
                    val allComments = visibleRounds.flatMap { it.commentary }.reversed()
                    items(allComments) { line ->
                        val tagColor = when (line.tag) {
                            "FINISH" -> Emerald400
                            "KNOCKDOWN", "DOCTOR", "EXPOSURE", "TACHIAI" -> Amber400
                            "SUB", "PUSHOUT", "SAVE" -> Rose400
                            "TAKEDOWN", "REVERSAL", "THROW" -> Teal400
                            else -> Sky400
                        }
                        BroadcastCard(borderColor = if (line.tag in listOf("FINISH", "KNOCKDOWN", "DOCTOR", "SUB", "EXPOSURE", "TACHIAI", "THROW")) tagColor else Slate800) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge("${if (discipline == Discipline.WRESTLING) "P" else if (discipline == Discipline.SUMO) "B" else "R"}${line.round} ${line.clock}", Slate200, Slate800)
                                StatusBadge(line.tag, tagColor, Slate950)
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(line.text, style = MaterialTheme.typography.bodyMedium, color = Slate50)
                        }
                    }
                }
            }

            // Broadcast Playback Control Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate900)
                    .border(1.dp, Slate800)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasPrelims) {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onQuickSimPrelims()
                        },
                        border = BorderStroke(1.dp, Amber400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("sim_prelims_button")
                    ) {
                        Text("SIM PRELIMS", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }
                } else if (!session.isBoutFinished) {
                    OutlinedButton(
                        onClick = onToggleAutoPlay,
                        border = BorderStroke(1.dp, if (session.autoPlaying) Amber400 else Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (session.autoPlaying) Amber400 else Slate200),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("autoplay_button")
                    ) {
                        Icon(if (session.autoPlaying) Icons.Filled.Pause else Icons.Filled.FastForward, contentDescription = "Auto Play", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = onSkipFinish,
                        border = BorderStroke(1.dp, Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate200),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("skip_round_button")
                    ) {
                        Text("DECISION", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }
                }
                Button(
                    onClick = { if (session.isBoutFinished && !session.hasNextBout) onFinishEvent() else onStep() },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("live_step_button")
                ) {
                    Text(
                        text = when {
                            session.isBoutFinished && session.hasNextBout -> "NEXT BOUT"
                            session.isBoutFinished -> "POST-FIGHT BONUSES"
                            session.currentRoundIndex < 0 -> if (discipline == Discipline.WRESTLING) "START MATCH" else "START FIGHT"
                            discipline == Discipline.WRESTLING -> "NEXT PERIOD"
                            else -> "NEXT ROUND"
                        },
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
