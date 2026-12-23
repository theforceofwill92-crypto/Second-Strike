package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.engine.ArenaTier
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.GlobalArena
import com.example.domain.engine.VenueBookingEngine
import com.example.domain.model.FightEvent
import com.example.domain.model.GameState
import com.example.ui.components.BroadcastCard
import com.example.ui.components.BroadcastFilterChip
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun VenueBookingModal(
    state: GameState,
    activeEvent: FightEvent?,
    onDismiss: () -> Unit,
    onConfirmBooking: (eventId: String?, arena: GlobalArena, targetWeek: Int, avgTicket: Int, vipPackage: Int) -> Unit
) {
    var tab by remember { mutableStateOf(0) } // 0=Calendar, 1=Arenas, 2=Ticket Gate
    var tierFilter by remember { mutableStateOf<ArenaTier?>(null) }
    var selectedArena by remember {
        mutableStateOf(
            VenueBookingEngine.arenas12.firstOrNull { it.name == activeEvent?.venue }
                ?: VenueBookingEngine.arenas12.first { it.tier == ArenaTier.MAJOR_PPV }
        )
    }
    var targetWeek by remember {
        mutableStateOf(
            (activeEvent?.week ?: (state.promotion.week + 6))
                .coerceIn(state.promotion.week + 4, state.promotion.week + 16)
        )
    }
    var avgTicketPrice by remember { mutableStateOf(225f) }
    var vipPackagePrice by remember { mutableStateOf(1800f) }

    val calendarSlots = remember(state.promotion.week, state.events) { VenueBookingEngine.buildCalendar16Weeks(state) }
    val filteredArenas = remember(tierFilter) {
        VenueBookingEngine.arenas12.filter { tierFilter == null || it.tier == tierFilter }
    }
    val gateSim = remember(state, selectedArena, activeEvent, targetWeek, avgTicketPrice, vipPackagePrice) {
        VenueBookingEngine.simulateGate(state, selectedArena, activeEvent, targetWeek, avgTicketPrice.roundToInt(), vipPackagePrice.roundToInt())
    }
    val mainStar = remember(state, activeEvent) { VenueBookingEngine.estimateMainEventStarPower(state, activeEvent) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 12.dp, vertical = 16.dp),
            shape = RoundedCornerShape(18.dp),
            color = Slate950,
            border = BorderStroke(1.5.dp, Sky500.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate900)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Stadium, contentDescription = null, tint = Sky400, modifier = Modifier.size(22.dp))
                        Column {
                            Text("VENUE & CALENDAR BOOKING", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = Slate50)
                            Text(
                                "${activeEvent?.title ?: "New Card"} • WK $targetWeek • ${selectedArena.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Sky400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_venue_modal_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Venue Booking", tint = Slate200)
                    }
                }

                // Section Chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { BroadcastFilterChip("CALENDAR (16W)", tab == 0, Sky400) { tab = 0 } }
                    item { BroadcastFilterChip("ARENAS (12)", tab == 1, Amber400) { tab = 1 } }
                    item { BroadcastFilterChip("TICKET GATE", tab == 2, Emerald400) { tab = 2 } }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (gateSim.rivalClashPenaltyApplied) {
                        BroadcastCard(borderColor = Rose500, containerColor = Rose950.copy(alpha = 0.35f)) {
                            Text("RIVAL PPV CLASH DETECTED (WEEK $targetWeek)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Rose400)
                            Text(
                                "${VenueBookingEngine.rivalPpvTitleForWeek(targetWeek)} airs the same night — -25% PPV buyrate penalty applies!",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate200
                            )
                        }
                    }

                    when (tab) {
                        0 -> PromotionCalendarGrid(calendarSlots, targetWeek) { targetWeek = it }
                        1 -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item { BroadcastFilterChip("ALL TIERS", tierFilter == null, Slate200) { tierFilter = null } }
                                items(ArenaTier.entries) { t ->
                                    BroadcastFilterChip(t.shortLabel, tierFilter == t, if (t == ArenaTier.STADIUM) Amber400 else Sky400) { tierFilter = t }
                                }
                            }
                            filteredArenas.forEach { arena ->
                                val isSel = arena.id == selectedArena.id
                                val starShort = arena.minMainEventStarPower > 0 && mainStar < arena.minMainEventStarPower && activeEvent != null && activeEvent.bouts.isNotEmpty()
                                BroadcastCard(
                                    borderColor = when {
                                        isSel -> Amber400
                                        arena.tier == ArenaTier.STADIUM -> Violet400.copy(alpha = 0.55f)
                                        else -> Slate800
                                    },
                                    modifier = Modifier.clickable { selectedArena = arena }.testTag("arena_card_${arena.id}")
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                StatusBadge(arena.tier.shortLabel, if (arena.tier == ArenaTier.STADIUM) Amber400 else Sky400, Slate950)
                                                if (isSel) StatusBadge("SELECTED", Emerald400, Emerald950)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(arena.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                            Text("${arena.city} • Cap ${DynastyEngine.formatCompact(arena.capacity.toLong())} • Demand ${(arena.marketDemand * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            if (arena.hostCitySiteFee > 0L) {
                                                Text("+${DynastyEngine.formatMoneyShort(arena.hostCitySiteFee)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily), color = Emerald400)
                                                Text("SITE FEE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Emerald400)
                                            } else {
                                                Text("-${DynastyEngine.formatMoneyShort(arena.rentalCost)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily), color = Rose400)
                                                Text("RENTAL", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Slate500)
                                            }
                                        }
                                    }
                                    if (arena.minMainEventStarPower > 0) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Min Main-Event StarPower: ${arena.minMainEventStarPower}" + if (starShort) " (Current: $mainStar — Too Low)" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (starShort) Rose400 else Amber400
                                        )
                                    }
                                }
                            }
                        }
                        2 -> {
                            BroadcastCard(borderColor = if (gateSim.isOverpricedWarning) Rose500 else Emerald500.copy(alpha = 0.55f)) {
                                Text("DYNAMIC TICKET PRICING & GATE SIMULATOR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Emerald400)
                                Spacer(Modifier.height(8.dp))
                                Text("Average Ticket Price: $${avgTicketPrice.roundToInt()}", style = MaterialTheme.typography.labelMedium, color = Slate50)
                                Slider(
                                    value = avgTicketPrice,
                                    onValueChange = { avgTicketPrice = it },
                                    valueRange = 50f..1500f,
                                    colors = SliderDefaults.colors(thumbColor = Emerald400, activeTrackColor = Emerald400),
                                    modifier = Modifier.testTag("ticket_price_slider")
                                )
                                Spacer(Modifier.height(6.dp))
                                Text("VIP Ringside Package: $${vipPackagePrice.roundToInt()} (${gateSim.vipSeats} seats)", style = MaterialTheme.typography.labelMedium, color = Slate50)
                                Slider(
                                    value = vipPackagePrice,
                                    onValueChange = { vipPackagePrice = it },
                                    valueRange = 500f..6000f,
                                    colors = SliderDefaults.colors(thumbColor = Amber400, activeTrackColor = Amber400),
                                    modifier = Modifier.testTag("vip_package_slider")
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KpiTile("Sell-Through", "${gateSim.sellThroughPct}%", if (gateSim.isOverpricedWarning) Rose400 else Emerald400, modifier = Modifier.weight(1f))
                                KpiTile("Attendance", DynastyEngine.formatCompact(gateSim.projectedAttendance.toLong()), Sky400, modifier = Modifier.weight(1f))
                                KpiTile("Live Gate", DynastyEngine.formatMoneyShort(gateSim.totalGateRevenue), Amber400, modifier = Modifier.weight(1f))
                            }

                            if (gateSim.isOverpricedWarning) {
                                BroadcastCard(borderColor = Rose500, containerColor = Rose950.copy(alpha = 0.35f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Rose400, modifier = Modifier.size(20.dp))
                                        Text(
                                            "OVERPRICED WARNING: Only ${gateSim.sellThroughPct}% projected fill! Half-empty seats hurt TV optics & fan morale — lower ticket price.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Rose400
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Footer CTA
                Row(
                    modifier = Modifier.fillMaxWidth().background(Slate900).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Slate700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.8f).height(48.dp)
                    ) { Text("CANCEL", color = Slate200, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                    Button(
                        onClick = {
                            onConfirmBooking(activeEvent?.id, selectedArena, targetWeek, avgTicketPrice.roundToInt(), vipPackagePrice.roundToInt())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.6f).height(48.dp).testTag("confirm_venue_booking_button")
                    ) {
                        Text(
                            if (activeEvent != null) "APPLY TO EVENT (WK $targetWeek)" else "SCHEDULE NEW CARD (WK $targetWeek)",
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
