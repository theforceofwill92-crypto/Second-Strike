package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Fighter
import com.example.ui.components.BroadcastCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
internal fun FighterComparisonOverlay(
    red: Fighter,
    blue: Fighter
) {
    BroadcastCard(
        borderColor = Amber500.copy(alpha = 0.45f),
        containerColor = Slate950,
        modifier = Modifier.testTag("matchmaking_comparison_overlay")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("TALE OF THE TAPE COMPARISON", style = MaterialTheme.typography.labelSmall, color = Amber400)
            StatusBadge("H2H EDGE", Slate50, Slate800)
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(red.name.substringAfterLast(" "), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Rose400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${red.record.display} • ${red.age}yo", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate400)
                Text(red.careerPhase, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Slate500, maxLines = 1)
            }
            Text("VS", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Slate500, modifier = Modifier.padding(horizontal = 6.dp))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(blue.name.substringAfterLast(" "), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Sky400, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
                Text("${blue.record.display} • ${blue.age}yo", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate400)
                Text(blue.careerPhase, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Slate500, maxLines = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        CompareBar("OVR", red.overall, blue.overall)
        CompareBar("STR", red.attributes.striking, blue.attributes.striking)
        CompareBar("GRP", red.attributes.grappling, blue.attributes.grappling)
        CompareBar("WRE", red.attributes.wrestling, blue.attributes.wrestling)
        CompareBar("CRD", red.attributes.cardio, blue.attributes.cardio)
        CompareBar("CHN", red.attributes.chin, blue.attributes.chin)
        CompareBar("HRT", red.attributes.heart, blue.attributes.heart)
        CompareBar("STAR", red.starPower, blue.starPower)
    }
}

@Composable
private fun CompareBar(label: String, redVal: Int, blueVal: Int) {
    val total = (redVal + blueVal).coerceAtLeast(1).toFloat()
    val redFrac = (redVal / total).coerceIn(0.15f, 0.85f)
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                redVal.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = if (redVal >= blueVal) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 10.sp
                ),
                color = if (redVal > blueVal) Rose400 else Slate400
            )
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Slate500)
            Text(
                blueVal.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = if (blueVal >= redVal) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 10.sp
                ),
                color = if (blueVal > redVal) Sky400 else Slate400
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Slate800)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(redFrac)
                    .background(if (redVal > blueVal) Rose400 else Rose950)
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f - redFrac)
                    .background(if (blueVal > redVal) Sky400 else Sky950)
            )
        }
    }
}
