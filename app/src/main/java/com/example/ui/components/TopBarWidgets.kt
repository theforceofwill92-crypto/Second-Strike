package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.CalendarFastForwardEngine
import com.example.domain.engine.DynastyEngine
import com.example.ui.theme.*
import com.example.ui.viewmodel.DynastyTab

@Composable
fun BroadcastTopBar(
    promotionName: String,
    week: Int,
    dayOfWeek: Int,
    year: Int,
    cash: Long,
    rosterCount: Int,
    crisisCount: Int,
    onCrisisClick: () -> Unit,
    quickMenu: @Composable () -> Unit
) {
    val dateLabel = CalendarFastForwardEngine.formatGameDate(year, week, dayOfWeek)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "COMBAT DYNASTY",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 16.sp, letterSpacing = 0.5.sp),
                    color = Slate50,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusBadge(text = "W$week•D$dayOfWeek", color = Emerald400, backgroundColor = Emerald950)
                StatusBadge(text = "$rosterCount FTR", color = Sky400, backgroundColor = Sky950)
            }
            Text(
                "$promotionName • $dateLabel",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                DynastyEngine.formatMoneyShort(cash),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (cash >= 0) Emerald400 else Rose400
            )
            if (crisisCount > 0) {
                IconButton(onClick = onCrisisClick, modifier = Modifier.testTag("topbar_crisis_button")) {
                    Icon(Icons.Filled.Warning, contentDescription = "View active crises", tint = Rose400, modifier = Modifier.size(20.dp))
                }
            }
            quickMenu()
        }
    }
}

@Composable
fun TimeControlBar(
    week: Int,
    dayOfWeek: Int,
    nextEventTitle: String?,
    nextEventWeek: Int?,
    onAdvanceDay: () -> Unit,
    onAdvanceWeek: () -> Unit,
    onSimToNextEvent: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Slate950.copy(alpha = 0.85f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact Next Event Indicator
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (nextEventWeek != null) "NEXT: WK $nextEventWeek" else "CALENDAR",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = Amber400,
                maxLines = 1
            )
            Text(
                text = nextEventTitle ?: "No upcoming event booked",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Slate200,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        TimeActionChip("+1D", Icons.Filled.Today, Sky400, "time_advance_1d", onAdvanceDay)
        TimeActionChip("+1W", Icons.Filled.DateRange, Emerald400, "time_advance_1w", onAdvanceWeek)
        TimeActionChip("NEXT EV", Icons.Filled.FastForward, Amber400, "time_sim_next_event", onSimToNextEvent)
    }
}

@Composable
private fun TimeActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(9.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TopNavigationShell(
    selectedTab: DynastyTab,
    crisisCount: Int,
    onSelectTab: (DynastyTab) -> Unit,
    onOpenFighterLab: () -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(Slate950.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(DynastyTab.entries) { tab ->
            val selected = selectedTab == tab
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("top_nav_${tab.name.lowercase()}"),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) Emerald950 else Slate900,
                border = BorderStroke(width = 1.dp, color = if (selected) Emerald400 else Slate800)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = null,
                        tint = if (selected) Emerald400 else Slate400,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tab.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                        color = if (selected) Emerald400 else Slate200,
                        maxLines = 1
                    )
                    if (tab == DynastyTab.COMMISSION && crisisCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Rose500)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = crisisCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Slate50
                            )
                        }
                    }
                }
            }
        }
        item {
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenFighterLab() }
                    .testTag("top_nav_fighter_lab"),
                shape = RoundedCornerShape(10.dp),
                color = Violet950,
                border = BorderStroke(1.dp, Violet400)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = Violet400, modifier = Modifier.size(16.dp))
                    Text(
                        text = "FIGHTER LAB",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Violet400,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun tabIcon(tab: DynastyTab, selected: Boolean) = when (tab) {
    DynastyTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    DynastyTab.ROSTER -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
    DynastyTab.MATCHMAKING -> if (selected) Icons.Filled.SportsMma else Icons.Outlined.SportsMma
    DynastyTab.TOURNAMENTS -> Icons.Filled.AccountTree
    DynastyTab.SANDLOT -> if (selected) Icons.Filled.Whatshot else Icons.Outlined.Whatshot
    DynastyTab.INSTITUTE -> if (selected) Icons.Filled.Business else Icons.Outlined.Business
    DynastyTab.GYMS -> Icons.Filled.FitnessCenter
    DynastyTab.MEDIA -> if (selected) Icons.Filled.Forum else Icons.Outlined.Forum
    DynastyTab.FEEDER -> if (selected) Icons.Filled.Radar else Icons.Outlined.Radar
    DynastyTab.COMMISSION -> if (selected) Icons.Filled.Gavel else Icons.Outlined.Gavel
    DynastyTab.FINANCE -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    DynastyTab.LEGACY -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
}
