package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.model.FightNightSummary
import com.example.domain.model.FinishMethod
import com.example.domain.model.SimulatedBout
import com.example.ui.components.BroadcastCard
import com.example.ui.components.KpiTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
internal fun EventCompleteSummary(
    summary: FightNightSummary,
    bouts: List<SimulatedBout>,
    onClose: () -> Unit
) {
    val fotnBout = bouts.maxByOrNull { it.excitementScore }
    val potnBout = bouts
        .filter { it.method in listOf(FinishMethod.KO, FinishMethod.TKO, FinishMethod.SUBMISSION, FinishMethod.DOCTOR_STOP, FinishMethod.TECH_FALL, FinishMethod.PINFALL) }
        .maxByOrNull { it.excitementScore }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BroadcastCard(borderColor = Emerald400, containerColor = Emerald950.copy(alpha = 0.45f)) {
                Text("EVENT FINALIZED • POST-FIGHT RECAP", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                Spacer(Modifier.height(2.dp))
                Text(summary.eventTitle.uppercase(), style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp), color = Slate50)
                Spacer(Modifier.height(4.dp))
                Text(summary.headlineSummary, style = MaterialTheme.typography.bodyMedium, color = Slate200)
            }
        }

        // Dedicated Post-Fight Bonus Spotlights
        item {
            SectionHeader(title = "Post-Fight Bonus Awards", subtitle = "Commission-approved performance payouts")
        }
        item {
            BroadcastCard(borderColor = Amber400, containerColor = Amber950.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Amber400, modifier = Modifier.size(18.dp))
                        Text("FIGHT OF THE NIGHT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Amber400)
                    }
                    StatusBadge("$100,000 BONUS", Slate950, Amber400)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = fotnBout?.let { "${it.redFighter.name} vs ${it.blueFighter.name}" } ?: summary.fotnLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Slate50
                )
                if (fotnBout != null) {
                    val totalStrikes = fotnBout.rounds.sumOf { it.redSigStrikes + it.blueSigStrikes }
                    val totalKds = fotnBout.rounds.sumOf { it.redKnockdowns + it.blueKnockdowns }
                    Text(
                        text = "${fotnBout.bout.disciplineEnum.shortCode} • Rating ${fotnBout.excitementScore}/99 • ${fotnBout.rounds.size} rds • $totalStrikes strikes • $totalKds KD",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate200
                    )
                }
            }
        }
        item {
            BroadcastCard(borderColor = Violet400, containerColor = Slate900) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Violet400, modifier = Modifier.size(18.dp))
                        Text("PERFORMANCE OF THE NIGHT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Violet400)
                    }
                    StatusBadge("$50,000 BONUS", Violet400, Violet950)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = potnBout?.winnerName ?: "No Stoppage Awarded",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Slate50
                )
                Text(
                    text = potnBout?.let { "Stopped via ${it.method.label} in Round ${it.finishRound} (${it.finishClock}) • ${it.bout.disciplineEnum.shortCode}" }
                        ?: "All bouts went to the judges' scorecards tonight.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate200
                )
            }
        }

        // Box Office & Financial Recap
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Gate", DynastyEngine.formatMoneyShort(summary.gateRevenue), Emerald400, modifier = Modifier.weight(1f))
                KpiTile("PPV (${DynastyEngine.formatCompact(summary.ppvBuys)})", DynastyEngine.formatMoneyShort(summary.ppvRevenue), Amber400, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Purses + Bonus", DynastyEngine.formatMoneyShort(summary.totalPurses + summary.bonusesTotal), Rose400, modifier = Modifier.weight(1f))
                KpiTile("Net Profit", DynastyEngine.formatMoneyShort(summary.netProfit), if (summary.netProfit >= 0) Emerald400 else Rose400, modifier = Modifier.weight(1f))
            }
        }

        // Official Card Results
        item {
            SectionHeader(title = "Official Card Results", subtitle = "${bouts.size} bouts finalized")
        }
        items(bouts) { sim ->
            val isFotn = sim.bout.id == fotnBout?.bout?.id
            val isPotn = sim.bout.id == potnBout?.bout?.id
            BroadcastCard(borderColor = if (isFotn) Amber400.copy(alpha = 0.65f) else if (isPotn) Violet400.copy(alpha = 0.65f) else Slate800) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${sim.redFighter.name} vs ${sim.blueFighter.name}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Slate50,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(sim.method.label, Emerald400, Emerald950)
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${sim.bout.disciplineEnum.shortCode} • Winner: ${sim.winnerName} (R${sim.finishRound} ${sim.finishClock})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                    if (isFotn || isPotn) {
                        StatusBadge(
                            text = if (isFotn) "FOTN" else "POTN",
                            color = if (isFotn) Amber400 else Violet400,
                            backgroundColor = Slate950
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("return_office_button")
            ) {
                Text("POST-FIGHT PRESS CONFERENCE", fontWeight = FontWeight.Bold)
            }
        }
    }
}
