package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.*
import com.example.ui.components.BroadcastCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun TelemetryDuelBar(label: String, red: Int, blue: Int) {
    val total = (red + blue).coerceAtLeast(1)
    val redFrac = red.toFloat() / total
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(red.toString(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Rose400)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate400)
            Text(blue.toString(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Sky400)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Slate800)
        ) {
            Box(modifier = Modifier.fillMaxHeight().weight(redFrac.coerceAtLeast(0.05f)).background(Rose500))
            Spacer(Modifier.width(2.dp))
            Box(modifier = Modifier.fillMaxHeight().weight((1f - redFrac).coerceAtLeast(0.05f)).background(Sky500))
        }
    }
}

@Composable
internal fun FighterVitalBars(
    redName: String,
    blueName: String,
    redHealth: Int,
    blueHealth: Int,
    redStamina: Int,
    blueStamina: Int,
    doctorAlert: Boolean
) {
    BroadcastCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CORNER VITALS", style = MaterialTheme.typography.labelSmall, color = Slate400)
            if (doctorAlert) {
                StatusBadge("CUT CHECK", Amber400, Amber950)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            VitalCornerColumn(
                name = redName,
                health = redHealth,
                stamina = redStamina,
                accent = Rose400,
                alignEnd = false,
                modifier = Modifier.weight(1f)
            )
            VitalCornerColumn(
                name = blueName,
                health = blueHealth,
                stamina = blueStamina,
                accent = Sky400,
                alignEnd = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun VitalCornerColumn(
    name: String,
    health: Int,
    stamina: Int,
    accent: Color,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    val hpFrac by animateFloatAsState(targetValue = (health / 100f).coerceIn(0f, 1f), label = "hp")
    val stFrac by animateFloatAsState(targetValue = (stamina / 100f).coerceIn(0f, 1f), label = "st")
    val hpColor = when {
        health <= 32 -> Rose500
        health <= 60 -> Amber400
        else -> Emerald400
    }
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = name.substringAfterLast(' ').uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("HP", style = MaterialTheme.typography.labelSmall, color = Slate500)
            Text("$health%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = hpColor)
        }
        Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(Slate800)) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(hpFrac)
                    .align(if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(hpColor)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("STM", style = MaterialTheme.typography.labelSmall, color = Slate500)
            Text("$stamina%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = Slate200)
        }
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Slate800)) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(stFrac)
                    .align(if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(Sky400)
            )
        }
    }
}

@Composable
internal fun FinishProbabilityPanel(probs: FinishProbabilities, discipline: Discipline) {
    BroadcastCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("LIVE FINISH PROBABILITY", style = MaterialTheme.typography.labelSmall, color = Slate400)
            StatusBadge(discipline.shortCode, Slate200, Slate800)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (discipline) {
                Discipline.WRESTLING -> {
                    StatusBadge("NO STRIKES", Slate200, Slate800)
                    StatusBadge("NO SUBS", Slate200, Slate800)
                    StatusBadge("TECH FALL: +10 PTS", Violet400, Violet950)
                    StatusBadge("PINFALL LEGAL", Amber400, Amber950)
                }
                Discipline.SUMO -> {
                    StatusBadge("NO CLOCK", Cyan400, Cyan950)
                    StatusBadge("DOHYO OPENWEIGHT", Amber400, Amber950)
                    StatusBadge("RING-OUT / TOUCH-DOWN", Emerald400, Emerald950)
                }
                Discipline.BARE_KNUCKLE -> {
                    ProbabilityTile("KO / TKO", probs.koTkoPct, Orange400, true, Modifier.weight(1f))
                    ProbabilityTile("2.4× CUT STOP", probs.doctorStopPct, Rose400, true, Modifier.weight(1f))
                    ProbabilityTile("HAND RISK", ((probs.koTkoPct + probs.doctorStopPct) / 3).coerceIn(10, 45), Amber400, true, Modifier.weight(1f))
                }
                Discipline.COMBAT_SAMBO -> {
                    ProbabilityTile("KO / TKO", probs.koTkoPct, Rose400, true, Modifier.weight(1f))
                    ProbabilityTile("LEG LOCK / SUB", probs.submissionPct, Teal400, true, Modifier.weight(1f))
                    ProbabilityTile("TOTAL VIC", ((probs.koTkoPct + probs.submissionPct) / 3).coerceIn(10, 50), Amber400, true, Modifier.weight(1f))
                }
                else -> {
                    ProbabilityTile("KO / TKO", probs.koTkoPct, Rose400, discipline != Discipline.GRAPPLING, Modifier.weight(1f))
                    ProbabilityTile("SUBMISSION", probs.submissionPct, Violet400, discipline == Discipline.MMA || discipline == Discipline.GRAPPLING, Modifier.weight(1f))
                    ProbabilityTile("DOC STOP", probs.doctorStopPct, Amber400, discipline != Discipline.GRAPPLING, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ProbabilityTile(
    label: String,
    pct: Int,
    color: Color,
    legal: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Slate950)
            .border(1.dp, if (legal) color.copy(alpha = 0.35f) else Slate800, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (legal) Slate400 else Slate500, maxLines = 1)
        Text(
            text = if (legal) "$pct%" else "N/A",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
            color = if (legal) color else Slate500
        )
        Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Slate800)) {
            if (legal) {
                Box(modifier = Modifier.fillMaxHeight().fillMaxWidth((pct / 100f).coerceIn(0f, 1f)).background(color))
            }
        }
    }
}

@Composable
internal fun JudgeScorecardMatrix(cards: List<JudgeScorecard>, redName: String, blueName: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("OFFICIAL 3-JUDGE SCORECARDS", style = MaterialTheme.typography.labelSmall, color = Slate400)
        cards.forEach { card ->
            val winnerTag = when (card.favoredCorner) {
                1 -> redName.substringAfterLast(' ').uppercase()
                -1 -> blueName.substringAfterLast(' ').uppercase()
                else -> "EVEN"
            }
            val tagColor = when (card.favoredCorner) {
                1 -> Rose400
                -1 -> Sky400
                else -> Slate200
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Slate950.copy(alpha = 0.72f))
                    .border(1.dp, Slate800, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(card.judge.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                    Text("Bias: ${card.judge.biasLabel}", style = MaterialTheme.typography.labelSmall, color = Amber400)
                }
                Text(
                    text = card.redRoundScores.indices.joinToString(" ") { idx ->
                        "${card.redRoundScores[idx]}-${card.blueRoundScores[idx]}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(card.summary, style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Slate50)
                    Text(winnerTag, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = tagColor)
                }
            }
        }
    }
}

@Composable
internal fun RoundByRoundBreakdown(rounds: List<RoundStats>, discipline: Discipline) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val isMatOnly = discipline == Discipline.GRAPPLING || discipline == Discipline.WRESTLING || discipline == Discipline.SUMO
        val hasGrapple = discipline == Discipline.MMA || discipline == Discipline.COMBAT_SAMBO || isMatOnly
        val rdPrefix = when (discipline) {
            Discipline.WRESTLING -> "P"
            Discipline.SUMO -> "B"
            else -> "R"
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Text(if (discipline == Discipline.WRESTLING) "PD" else if (discipline == Discipline.SUMO) "BT" else "RD", style = MaterialTheme.typography.labelSmall, color = Slate500, modifier = Modifier.width(30.dp))
            if (!isMatOnly) {
                Text("STRIKES", style = MaterialTheme.typography.labelSmall, color = Slate500, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text("KD", style = MaterialTheme.typography.labelSmall, color = Slate500, textAlign = TextAlign.Center, modifier = Modifier.width(46.dp))
            }
            if (hasGrapple) {
                Text(if (discipline == Discipline.SUMO) "EXCH / CTRL" else "TD / CTRL", style = MaterialTheme.typography.labelSmall, color = Slate500, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
            if (isMatOnly || discipline == Discipline.COMBAT_SAMBO) {
                Text("PTS", style = MaterialTheme.typography.labelSmall, color = Slate500, textAlign = TextAlign.End, modifier = Modifier.width(54.dp))
            }
        }
        rounds.forEach { rd ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Slate950)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$rdPrefix${rd.roundNumber}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = Amber400, modifier = Modifier.width(30.dp))
                if (!isMatOnly) {
                    Text("${rd.redSigStrikes} - ${rd.blueSigStrikes}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = Slate50, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    Text("${rd.redKnockdowns}-${rd.blueKnockdowns}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = if (rd.redKnockdowns + rd.blueKnockdowns > 0) Amber400 else Slate500, textAlign = TextAlign.Center, modifier = Modifier.width(46.dp))
                }
                if (hasGrapple) {
                    Text("${rd.redTakedowns}/${rd.redControlSeconds}s - ${rd.blueTakedowns}/${rd.blueControlSeconds}s", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = Sky400, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1)
                }
                if (isMatOnly || discipline == Discipline.COMBAT_SAMBO) {
                    Text("${rd.redPoints}-${rd.bluePoints}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = Emerald400, textAlign = TextAlign.End, modifier = Modifier.width(54.dp))
                }
            }
        }
    }
}

@Composable
internal fun ArenaVisualizerCanvas(
    discipline: Discipline,
    accent: Color,
    roundActive: Boolean,
    winnerCorner: Int
) {
    Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = minOf(size.width, size.height) * 0.44f
        val strokeColor = if (roundActive) accent else Slate700

        when (discipline) {
            Discipline.MMA -> {
                val path = Path()
                for (i in 0 until 8) {
                    val angle = (i * 45.0 + 22.5) * PI / 180.0
                    val x = cx + (radius * 1.15f) * cos(angle).toFloat()
                    val y = cy + radius * sin(angle).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color = Slate950)
                drawPath(path, color = strokeColor, style = Stroke(width = 4f))
            }
            Discipline.BOXING, Discipline.KICKBOXING -> {
                val w = radius * 2.5f
                val h = radius * 1.8f
                drawRect(color = Slate950, topLeft = Offset(cx - w / 2f, cy - h / 2f), size = Size(w, h))
                drawRect(color = strokeColor, topLeft = Offset(cx - w / 2f, cy - h / 2f), size = Size(w, h), style = Stroke(width = 4f))
                drawRect(color = Slate700.copy(alpha = 0.6f), topLeft = Offset(cx - w / 2f + 10f, cy - h / 2f + 10f), size = Size(w - 20f, h - 20f), style = Stroke(width = 1.5f))
            }
            Discipline.GRAPPLING -> {
                drawCircle(color = Slate950, radius = radius * 1.08f, center = Offset(cx, cy))
                drawCircle(color = strokeColor, radius = radius * 1.08f, center = Offset(cx, cy), style = Stroke(width = 4f))
                drawCircle(color = Emerald500.copy(alpha = 0.25f), radius = radius * 0.65f, center = Offset(cx, cy), style = Stroke(width = 2f))
            }
            Discipline.WRESTLING -> {
                drawCircle(color = Slate950, radius = radius * 1.12f, center = Offset(cx, cy))
                drawCircle(color = Rose500.copy(alpha = 0.55f), radius = radius * 1.02f, center = Offset(cx, cy), style = Stroke(width = 10f))
                drawCircle(color = strokeColor, radius = radius * 1.12f, center = Offset(cx, cy), style = Stroke(width = 4f))
                drawCircle(color = Violet400.copy(alpha = 0.45f), radius = radius * 0.55f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
            }
            Discipline.BARE_KNUCKLE -> {
                drawCircle(color = Slate950, radius = radius * 1.14f, center = Offset(cx, cy))
                drawCircle(color = strokeColor, radius = radius * 1.14f, center = Offset(cx, cy), style = Stroke(width = 5f))
                drawCircle(color = Orange400.copy(alpha = 0.45f), radius = radius * 0.96f, center = Offset(cx, cy), style = Stroke(width = 2f))
                drawLine(strokeColor.copy(alpha = 0.45f), Offset(cx - 24f, cy - 10f), Offset(cx + 24f, cy - 10f), strokeWidth = 2.5f)
                drawLine(strokeColor.copy(alpha = 0.45f), Offset(cx - 24f, cy + 10f), Offset(cx + 24f, cy + 10f), strokeWidth = 2.5f)
            }
            Discipline.SUMO -> {
                val side = radius * 2.1f
                drawRect(color = Amber950.copy(alpha = 0.45f), topLeft = Offset(cx - side / 2f, cy - side * 0.46f), size = Size(side, side * 0.92f))
                drawRect(color = Amber400.copy(alpha = 0.28f), topLeft = Offset(cx - side / 2f, cy - side * 0.46f), size = Size(side, side * 0.92f), style = Stroke(width = 2f))
                drawCircle(color = Amber400.copy(alpha = 0.72f), radius = radius * 0.86f, center = Offset(cx, cy), style = Stroke(width = 7f))
                drawLine(Slate50.copy(alpha = 0.65f), Offset(cx - 16f, cy - 12f), Offset(cx - 16f, cy + 12f), strokeWidth = 3f)
                drawLine(Slate50.copy(alpha = 0.65f), Offset(cx + 16f, cy - 12f), Offset(cx + 16f, cy + 12f), strokeWidth = 3f)
            }
            Discipline.COMBAT_SAMBO -> {
                drawCircle(color = Slate950, radius = radius * 1.12f, center = Offset(cx, cy))
                drawCircle(color = Teal400.copy(alpha = 0.55f), radius = radius * 1.0f, center = Offset(cx, cy), style = Stroke(width = 8f))
                drawCircle(color = strokeColor, radius = radius * 1.12f, center = Offset(cx, cy), style = Stroke(width = 4f))
                drawCircle(color = Amber400.copy(alpha = 0.45f), radius = radius * 0.48f, center = Offset(cx, cy), style = Stroke(width = 2f))
            }
        }
        drawCircle(color = Rose500, radius = if (winnerCorner == 1) 14f else 9f, center = Offset(cx - radius * 0.85f, cy))
        drawCircle(color = Sky500, radius = if (winnerCorner == 2) 14f else 9f, center = Offset(cx + radius * 0.85f, cy))
    }
}
