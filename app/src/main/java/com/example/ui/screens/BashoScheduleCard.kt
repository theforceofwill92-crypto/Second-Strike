package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BashoEntry
import com.example.domain.model.BashoScheduledBout
import com.example.domain.model.Tournament
import com.example.ui.components.BroadcastCard
import com.example.ui.components.BroadcastFilterChip
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun BashoScheduleCard(tournament: Tournament) {
    val defaultDay = when {
        tournament.bashoPlayoffActive || tournament.bashoPlayoffBouts.isNotEmpty() -> 16
        tournament.bashoDay <= 0 -> 1
        tournament.bashoDay >= 15 -> 15
        else -> tournament.bashoDay + 1
    }
    var selectedDay by remember(tournament.id, tournament.bashoDay, tournament.bashoPlayoffActive) {
        mutableIntStateOf(defaultDay)
    }

    val dayBouts = remember(tournament.bashoSchedule, tournament.bashoPlayoffBouts, selectedDay) {
        if (selectedDay == 16) tournament.bashoPlayoffBouts
        else tournament.bashoSchedule.filter { it.day == selectedDay }.sortedBy { it.orderIndex }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Daily Torikumi Schedule
        BroadcastCard(borderColor = Amber500.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (selectedDay == 16) "KETTEI-SEN PLAYOFF" else "TORIKUMI — DAY $selectedDay / 15",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Amber400
                    )
                    Text(
                        when {
                            selectedDay == 16 -> "Sudden-death tiebreaker for the Emperor's Cup"
                            selectedDay == 15 -> "Final Day • Musubi-no-ichiban Yokozuna vs top challenger"
                            selectedDay >= 11 -> "Senshuraku Title Race • Dynamic leader pairings"
                            else -> "East vs West adjacent Banzuke rungs • No repeats"
                        },
                        fontSize = 10.sp,
                        color = Slate400
                    )
                }
                StatusBadge("D${tournament.bashoDay}/15", Cyan400, Slate950)
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items((1..15).toList()) { d ->
                    val label = if (d == 15) "D15★" else "D$d"
                    val accent = when {
                        d == 15 -> Amber400
                        d >= 11 -> Rose400
                        d <= tournament.bashoDay -> Emerald400
                        else -> Cyan400
                    }
                    BroadcastFilterChip(label, selectedDay == d, accent) { selectedDay = d }
                }
                if (tournament.bashoPlayoffActive || tournament.bashoPlayoffBouts.isNotEmpty()) {
                    item {
                        BroadcastFilterChip("PLAYOFF", selectedDay == 16, Rose400) { selectedDay = 16 }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (dayBouts.isEmpty()) {
                Text("Matchups will lock once earlier days conclude.", style = MaterialTheme.typography.labelSmall, color = Slate400)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayBouts.forEach { bout ->
                        BashoBoutRow(bout)
                    }
                }
            }
        }

        // Live Standings Table
        BroadcastCard(borderColor = Cyan400.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LIVE BASHO STANDINGS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Cyan400)
                StatusBadge("${tournament.bashoEntries.size} RIKISHI", Amber400, Amber950)
            }
            Spacer(Modifier.height(8.dp))
            tournament.bashoEntries
                .sortedWith(compareByDescending<BashoEntry> { it.wins }.thenBy { it.losses }.thenBy { it.rankOrderIndex })
                .forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Slate950)
                            .border(
                                1.dp,
                                when {
                                    entry.kyujo -> Rose500.copy(alpha = 0.45f)
                                    entry.isKachiKoshi -> Emerald500.copy(alpha = 0.45f)
                                    else -> Slate800
                                },
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.fighterName, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Slate50, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(entry.rankTitle, fontSize = 10.sp, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (entry.kimariteWins.isNotEmpty()) {
                                    Text("• ${entry.kimariteWins.last().uppercase()}", fontSize = 9.sp, color = Cyan400, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (entry.kyujo) {
                                StatusBadge("KYUJO", Rose400, Rose950)
                            } else if (entry.isKachiKoshi) {
                                StatusBadge(if (entry.promoted) "PROMOTED" else "8+ WIN", Emerald400, Emerald950)
                            }
                            Text(
                                entry.recordDisplay,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = if (entry.kyujo) Rose400 else if (entry.isKachiKoshi) Emerald400 else Slate200
                            )
                        }
                    }
                }
            if (tournament.bashoLog.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("RECENT DOHYO RESULTS", style = MaterialTheme.typography.labelSmall, color = Slate400)
                Spacer(Modifier.height(4.dp))
                tournament.bashoLog.take(6).forEach { line ->
                    Text("• $line", fontSize = 10.sp, color = Slate200, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun BashoBoutRow(bout: BashoScheduledBout) {
    val border = when {
        bout.isPlayoff -> Rose400.copy(alpha = 0.7f)
        bout.isMusubiNoIchiban -> Amber400.copy(alpha = 0.8f)
        bout.completed -> Emerald500.copy(alpha = 0.4f)
        else -> Slate800
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Slate950,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (bout.isPlayoff || bout.isMusubiNoIchiban) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (bout.isPlayoff) StatusBadge("KETTEI-SEN PLAYOFF", Rose400, Rose950)
                    if (bout.isMusubiNoIchiban && !bout.isPlayoff) StatusBadge("MUSUBI-NO-ICHIBAN", Amber400, Amber950)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        bout.redFighterName,
                        fontSize = 12.sp,
                        fontWeight = if (bout.winnerId == bout.redFighterId) FontWeight.Black else FontWeight.SemiBold,
                        color = if (bout.winnerId == bout.redFighterId) Emerald400 else Slate50,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(bout.redRankLabel, fontSize = 9.sp, color = Slate400, maxLines = 1)
                }
                Text("vs", fontSize = 10.sp, color = Slate500, modifier = Modifier.padding(horizontal = 6.dp))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        bout.blueFighterName,
                        fontSize = 12.sp,
                        fontWeight = if (bout.winnerId == bout.blueFighterId) FontWeight.Black else FontWeight.SemiBold,
                        color = if (bout.winnerId == bout.blueFighterId) Emerald400 else Slate50,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(bout.blueRankLabel, fontSize = 9.sp, color = Slate400, maxLines = 1)
                }
            }
            if (bout.completed && bout.kimarite.isNotBlank()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("WIN: ${bout.winnerName}", fontSize = 10.sp, color = Emerald400, fontWeight = FontWeight.Bold)
                    StatusBadge(bout.kimarite.uppercase(), if (bout.kimarite == "fusen") Rose400 else Cyan400, Slate900)
                }
            }
        }
    }
}
