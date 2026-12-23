package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.domain.engine.CalendarWeekSlot
import com.example.ui.components.BroadcastCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
internal fun PromotionCalendarGrid(
    slots: List<CalendarWeekSlot>,
    selectedWeek: Int,
    onSelectWeek: (Int) -> Unit
) {
    val months = slots.groupBy { it.monthIndex }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BroadcastCard(borderColor = Sky500.copy(alpha = 0.45f)) {
            Text("16-WEEK PROMOTION CALENDAR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Sky400)
            Text("Select target week (4–16 wks out). Rival PPV nights carry a -25% buyrate penalty.", style = MaterialTheme.typography.labelSmall, color = Slate400)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge("BOOKED", Emerald400, Emerald950)
                StatusBadge("RIVAL PPV (-25%)", Rose400, Rose950)
                StatusBadge("DEADLINE", Sky400, Sky950)
            }
        }

        months.forEach { (monthIdx, monthSlots) ->
            Text("MONTH $monthIdx (WKS ${monthSlots.first().weekNumber}–${monthSlots.last().weekNumber})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Slate200)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                monthSlots.forEach { slot ->
                    val selectable = slot.weeksAhead in 4..16
                    val isSelected = slot.weekNumber == selectedWeek
                    val hasRival = slot.rivalPpvTitle != null
                    val hasBooked = slot.bookedEvents.isNotEmpty()
                    val border = when {
                        isSelected -> Amber400
                        hasRival -> Rose500.copy(alpha = 0.65f)
                        hasBooked -> Emerald500.copy(alpha = 0.6f)
                        slot.broadcastDeadlineLabel != null -> Sky500.copy(alpha = 0.5f)
                        else -> Slate800
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Amber950.copy(alpha = 0.4f) else Slate900,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 78.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = selectable) { onSelectWeek(slot.weekNumber) }
                            .testTag("calendar_week_${slot.weekNumber}")
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "W${slot.weekNumber}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Amber400 else if (selectable) Slate50 else Slate500
                                )
                                if (!selectable) {
                                    Text("LOCK", fontSize = 8.sp, color = Slate500)
                                }
                            }
                            if (hasBooked) {
                                Text(
                                    slot.bookedEvents.first().title.take(10),
                                    fontSize = 9.sp,
                                    color = Emerald400,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (hasRival) {
                                Text("RIVAL PPV", fontSize = 8.sp, color = Rose400, fontWeight = FontWeight.Bold, maxLines = 1)
                            } else if (slot.broadcastDeadlineLabel != null) {
                                Text("QUOTA", fontSize = 8.sp, color = Sky400, fontWeight = FontWeight.Bold, maxLines = 1)
                            } else if (!hasBooked) {
                                Text(if (selectable) "OPEN" else "SOON", fontSize = 8.sp, color = Slate500)
                            }
                        }
                    }
                }
            }
        }
    }
}
