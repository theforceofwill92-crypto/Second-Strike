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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.engine.DynastyEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun OfficeScreen(
    state: GameState,
    onAdvanceWeek: () -> Unit,
    onOpenEvents: (String) -> Unit,
    onLaunchFightNight: (String) -> Unit,
    onOpenCrises: () -> Unit,
    onSetDisciplineFilter: (String) -> Unit,
    onUpgradeBroadcast: () -> Unit,
    onOpenLedger: () -> Unit
) {
    val activeFilter = state.promotion.activeDisciplineFilter
    val upcomingEvents = state.events.filter { !it.completed }.sortedBy { it.week }
    val featuredEvent = upcomingEvents.firstOrNull {
        activeFilter == "ALL" || it.discipline == activeFilter
    } ?: upcomingEvents.firstOrNull()
    val unresolvedCrises = state.crises.filter { !it.resolved }
    val broadcastTier = BroadcastTier.entries.firstOrNull { it.name == state.promotion.broadcastTier } ?: BroadcastTier.REGIONAL

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Multi-Discipline Filter Bar
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    BroadcastFilterChip(
                        label = "ALL",
                        selected = activeFilter == "ALL",
                        accent = Emerald400,
                        onClick = { onSetDisciplineFilter("ALL") }
                    )
                }
                items(Discipline.entries) { disc ->
                    BroadcastFilterChip(
                        label = disc.shortCode,
                        selected = activeFilter == disc.name,
                        accent = disciplineAccent(disc),
                        onClick = { onSetDisciplineFilter(disc.name) }
                    )
                }
            }
        }

        // Featured Next Event Hero Banner
        if (featuredEvent != null) {
            val disc = featuredEvent.disciplineEnum
            val accent = disciplineAccent(disc)
            item {
                ArenaHeroBanner(
                    imageRes = disciplineBannerRes(disc),
                    eyebrow = "WK ${featuredEvent.week} • ${disc.arenaType}",
                    title = featuredEvent.title,
                    subtitle = "${featuredEvent.venue}, ${featuredEvent.city} • ${disc.gloveSpec}",
                    accentColor = accent,
                    badgeContent = {
                        StatusBadge(
                            text = "HYPE ${featuredEvent.hype}%",
                            color = Amber400,
                            backgroundColor = Slate950.copy(alpha = 0.8f)
                        )
                    },
                    footerContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onLaunchFightNight(featuredEvent.id) },
                                enabled = featuredEvent.bouts.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = Slate950
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("launch_fight_night_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("FIGHT NIGHT", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenEvents(featuredEvent.id) },
                                border = BorderStroke(1.dp, Slate200.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate50),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("manage_card_button")
                            ) {
                                Text("CARD (${featuredEvent.bouts.size})", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                )
            }
        }

        // Core KPI Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiTile(
                    label = "Treasury",
                    value = DynastyEngine.formatMoneyShort(state.finances.cashBalance),
                    valueColor = if (state.finances.cashBalance >= 0) Emerald400 else Rose400,
                    icon = Icons.Filled.AccountBalanceWallet,
                    modifier = Modifier.weight(1f).clickable { onOpenLedger() }
                )
                KpiTile(
                    label = "Reputation",
                    value = "${state.promotion.reputation}/100",
                    valueColor = Amber400,
                    icon = Icons.Filled.Star,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = "Fan Base",
                    value = DynastyEngine.formatCompact(state.promotion.fanBase),
                    valueColor = Sky400,
                    icon = Icons.Filled.Groups,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Advance Week Command Bar
        item {
            BroadcastCard(borderColor = Slate700, containerColor = Slate850) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SEASON ${state.promotion.year} • WEEK ${state.promotion.week}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400
                        )
                        Text(
                            text = "Commission Standing: ${state.promotion.commissionStanding}/100",
                            style = MaterialTheme.typography.titleSmall,
                            color = Slate50
                        )
                        Text(
                            text = "Broadcast: ${broadcastTier.label}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = Slate400
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onAdvanceWeek,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("advance_week_button")
                    ) {
                        Text("NEXT WK", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Active Crisis Alert Banner
        if (unresolvedCrises.isNotEmpty()) {
            val topCrisis = unresolvedCrises.first()
            item {
                BroadcastCard(
                    borderColor = Rose500.copy(alpha = 0.65f),
                    containerColor = Rose950.copy(alpha = 0.6f),
                    onClick = onOpenCrises,
                    modifier = Modifier.testTag("crisis_alert_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = "Crisis alert",
                            tint = Rose400,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadge(
                                    text = "${unresolvedCrises.size} ACTION NEEDED",
                                    color = Rose400,
                                    backgroundColor = Slate950.copy(alpha = 0.7f)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = topCrisis.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Slate50,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topCrisis.description,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = Slate200.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Rose400)
                    }
                }
            }
        }

        // Broadcast Tier Upgrade Card
        val nextTier = BroadcastTier.entries.getOrNull(broadcastTier.ordinal + 1)
        if (nextTier != null) {
            item {
                BroadcastCard(borderColor = Sky500.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("BROADCAST DEAL", style = MaterialTheme.typography.labelSmall, color = Sky400)
                            Text(
                                text = "Upgrade → ${nextTier.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Slate50
                            )
                            Text(
                                text = "${DynastyEngine.formatMoneyShort(nextTier.rightsPerEvent)}/event • Rep ${nextTier.minReputation}+",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate400
                            )
                        }
                        OutlinedButton(
                            onClick = onUpgradeBroadcast,
                            border = BorderStroke(1.dp, Sky400),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(DynastyEngine.formatMoneyShort(nextTier.upgradeCost), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Multi-Discipline Calendar Strip
        item {
            SectionHeader(
                title = "Upcoming Fight Calendar",
                subtitle = "${upcomingEvents.size} sanctioned cards scheduled"
            )
        }
        items(upcomingEvents) { event ->
            val disc = event.disciplineEnum
            val mainBout = event.bouts.firstOrNull { it.slotEnum == BoutSlot.MAIN_EVENT } ?: event.bouts.firstOrNull()
            val red = mainBout?.let { b -> state.roster.firstOrNull { it.id == b.redFighterId } }
            val blue = mainBout?.let { b -> state.roster.firstOrNull { it.id == b.blueFighterId } }
            BroadcastCard(
                onClick = { onOpenEvents(event.id) },
                borderColor = disciplineAccent(disc).copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DisciplineBadge(disc)
                        Text(
                            text = "WK ${event.week}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate400
                        )
                    }
                    StatusBadge(
                        text = "${event.bouts.size} BOUTS",
                        color = Slate200,
                        backgroundColor = Slate800
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = event.title.uppercase(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp),
                    color = Slate50
                )
                Text(
                    text = if (red != null && blue != null) "${red.name} vs. ${blue.name}" else event.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate200.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${disc.arenaType} • ${disc.gloveSpec} • ${disc.standardRounds}/${disc.titleRounds}x${disc.roundMinutes}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400
                )
            }
        }

        // Championship Belt Highlight Strip
        item {
            SectionHeader(
                title = "Reigning Champions",
                subtitle = "${state.divisions.count { it.championId != null }} active crowns"
            )
            Spacer(Modifier.height(6.dp))
            ArenaHeroBanner(
                imageRes = R.drawable.img_belt_gold,
                eyebrow = "UNIFIED TITLE LINEAGE",
                title = "${state.divisions.size} Sanctioned Divisions",
                subtitle = "MMA • Boxing • Kickboxing/Muay Thai • Submission Grappling",
                accentColor = Amber400
            )
        }

        // Latest Press Headlines
        item {
            SectionHeader(
                title = "Broadcast Wire",
                subtitle = state.media.trendingTopic
            )
        }
        items(state.media.headlines.take(3)) { headline ->
            BroadcastCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        text = headline.category,
                        color = when (headline.category) {
                            "FIGHT" -> Rose400
                            "RIVALRY" -> Amber400
                            "COMMISSION" -> Sky400
                            else -> Emerald400
                        },
                        backgroundColor = Slate800
                    )
                    Text("WK ${headline.week}", style = MaterialTheme.typography.labelSmall, color = Slate500)
                }
                Spacer(Modifier.height(6.dp))
                Text(headline.title, style = MaterialTheme.typography.titleSmall, color = Slate50)
                Spacer(Modifier.height(2.dp))
                Text(headline.body, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
