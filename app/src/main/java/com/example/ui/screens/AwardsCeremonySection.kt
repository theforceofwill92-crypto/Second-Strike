package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.AnnualAwardsCeremony
import com.example.domain.model.Discipline
import com.example.ui.components.BroadcastCard
import com.example.ui.components.BroadcastFilterChip
import com.example.ui.components.DisciplineBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.disciplineAccent
import com.example.ui.theme.*

@Composable
fun AwardsCeremonySection(
    ceremony: AnnualAwardsCeremony,
    archivedCeremonies: List<AnnualAwardsCeremony>,
    activePrestigePerk: String,
    isCurrentYearHeld: Boolean,
    onRunAwardsGala: () -> Unit
) {
    var selectedYear by remember(ceremony.year, archivedCeremonies.size) { mutableStateOf(ceremony.year) }
    val displayed = archivedCeremonies.firstOrNull { it.year == selectedYear } ?: ceremony

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Active Prestige Perk Banner
        if (activePrestigePerk.isNotBlank()) {
            BroadcastCard(borderColor = Amber400, containerColor = Amber950.copy(alpha = 0.28f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = "Active Prestige Perk", tint = Amber400, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACTIVE PRESTIGE PERK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Amber400)
                        Text(activePrestigePerk, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate50)
                    }
                }
            }
        }

        // Action Bar & Year Archive Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${displayed.year} COMBAT AWARDS GALA", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                Text(
                    if (archivedCeremonies.any { it.year == displayed.year }) "Official Ceremony • Week ${displayed.weekHeld}" else "Live Season Projections (Auto-hosts every Dec)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrentYearHeld) Emerald400 else Amber400
                )
            }
            Button(
                onClick = onRunAwardsGala,
                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag("run_awards_gala_button")
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isCurrentYearHeld) "RE-HOST" else "HOST GALA", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }

        if (archivedCeremonies.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(archivedCeremonies, key = { it.id }) { arch ->
                    BroadcastFilterChip("YR ${arch.year} (${arch.reportCard.grade})", selectedYear == arch.year, Amber400) {
                        selectedYear = arch.year
                    }
                }
            }
        }

        // Promoter & Broadcast Report Card
        ReportCardBlock(displayed)

        // Fighter of the Year across all 4 disciplines
        SectionHeader(title = "Fighter of the Year", subtitle = "Weighted by title defenses, finish rate & rank")
        displayed.disciplineAwards.forEach { award ->
            val disc = Discipline.entries.firstOrNull { it.name == award.discipline } ?: Discipline.MMA
            BroadcastCard(borderColor = disciplineAccent(disc).copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        DisciplineBadge(disc)
                        Column {
                            Text(award.winnerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                            Text(award.detail, style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                    }
                    StatusBadge(award.scoreLabel, disciplineAccent(disc), Slate950)
                }
            }
        }

        // Headline Annual Trophies
        SectionHeader(title = "Annual Honor Roll", subtitle = "Top moments across the combat calendar")
        HonorTrophyCard(Icons.Filled.LocalFireDepartment, "FIGHT OF THE YEAR", displayed.fightOfTheYear, displayed.fightOfTheYearDetail, Rose400)
        HonorTrophyCard(Icons.Filled.FlashOn, "KNOCKOUT OF THE YEAR", displayed.koOfTheYear, displayed.koOfTheYearDetail, Amber400)
        HonorTrophyCard(Icons.Filled.SportsMartialArts, "SUBMISSION OF THE YEAR", displayed.submissionOfTheYear, displayed.submissionOfTheYearDetail, Sky400)
        HonorTrophyCard(Icons.Filled.TrendingUp, "UPSET OF THE YEAR", displayed.upsetOfTheYear, displayed.upsetOfTheYearDetail, Violet400)
    }
}

@Composable
private fun ReportCardBlock(ceremony: AnnualAwardsCeremony) {
    val rc = ceremony.reportCard
    val gradeColor = when {
        rc.grade.startsWith("S") -> Amber400
        rc.grade.startsWith("A") -> Emerald400
        rc.grade == "B" -> Sky400
        rc.grade == "C" -> Slate200
        else -> Rose400
    }
    BroadcastCard(borderColor = gradeColor.copy(alpha = 0.7f), containerColor = Slate900) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("PROMOTER & BROADCAST REPORT CARD", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = gradeColor)
                Spacer(Modifier.height(2.dp))
                Text(rc.perkTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                Text(rc.perkDescription, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate200)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate950,
                border = BorderStroke(2.dp, gradeColor),
                modifier = Modifier.padding(start = 10.dp)
            ) {
                Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Text(rc.grade, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black, fontFamily = MonoFontFamily), color = gradeColor)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        MetricBarRow("Profitability", rc.profitabilityScore, Emerald400)
        Spacer(Modifier.height(6.dp))
        MetricBarRow("Card Completion", rc.cardCompletionScore, Sky400)
        Spacer(Modifier.height(6.dp))
        MetricBarRow("Fighter Satisfaction", rc.satisfactionScore, Amber400)
    }
}

@Composable
private fun MetricBarRow(label: String, score: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate400)
            Text("$score / 100", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = color)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = Slate800,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun HonorTrophyCard(icon: ImageVector, tag: String, winner: String, detail: String, accent: Color) {
    BroadcastCard(borderColor = accent.copy(alpha = 0.45f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = tag, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(tag, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                Text(winner, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                Text(detail, style = MaterialTheme.typography.labelSmall, color = Slate400)
            }
        }
    }
}

@Composable
fun AnnualAwardsGalaDialog(
    ceremony: AnnualAwardsCeremony,
    activePrestigePerk: String,
    onViewLegacy: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = Slate950,
            border = BorderStroke(1.5.dp, Amber400)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Amber950.copy(alpha = 0.4f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Amber400, modifier = Modifier.size(24.dp))
                        Column {
                            Text("DECEMBER AWARDS GALA", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = Amber400)
                            Text("Year ${ceremony.year} Official Ceremony & Report Card", style = MaterialTheme.typography.labelSmall, color = Slate200)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_awards_gala_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Awards Gala", tint = Slate200)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReportCardBlock(ceremony)
                    if (activePrestigePerk.isNotBlank()) {
                        BroadcastCard(borderColor = Emerald400.copy(alpha = 0.55f), containerColor = Emerald950.copy(alpha = 0.25f)) {
                            Text("PERK UNLOCKED FOR YEAR ${ceremony.year + 1}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Emerald400)
                            Text(activePrestigePerk, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate50)
                        }
                    }
                    SectionHeader(title = "Fighter of the Year Winners")
                    ceremony.disciplineAwards.forEach { a ->
                        val disc = Discipline.entries.firstOrNull { it.name == a.discipline } ?: Discipline.MMA
                        BroadcastCard(borderColor = disciplineAccent(disc).copy(alpha = 0.45f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    DisciplineBadge(disc)
                                    Column {
                                        Text(a.winnerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                        Text(a.detail, style = MaterialTheme.typography.labelSmall, color = Slate400)
                                    }
                                }
                                StatusBadge(a.scoreLabel, disciplineAccent(disc), Slate950)
                            }
                        }
                    }
                    SectionHeader(title = "Annual Honor Roll")
                    HonorTrophyCard(Icons.Filled.LocalFireDepartment, "FIGHT OF THE YEAR", ceremony.fightOfTheYear, ceremony.fightOfTheYearDetail, Rose400)
                    HonorTrophyCard(Icons.Filled.FlashOn, "KNOCKOUT OF THE YEAR", ceremony.koOfTheYear, ceremony.koOfTheYearDetail, Amber400)
                    HonorTrophyCard(Icons.Filled.SportsMartialArts, "SUBMISSION OF THE YEAR", ceremony.submissionOfTheYear, ceremony.submissionOfTheYearDetail, Sky400)
                    HonorTrophyCard(Icons.Filled.TrendingUp, "UPSET OF THE YEAR", ceremony.upsetOfTheYear, ceremony.upsetOfTheYearDetail, Violet400)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().background(Slate900).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onViewLegacy,
                        border = BorderStroke(1.dp, Amber400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("awards_open_legacy_button")
                    ) {
                        Text("LEGACY WING", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("awards_continue_button")
                    ) {
                        Text("ACCEPT PERK", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
