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
import com.example.domain.engine.BoutChemistry
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.EventProjectionEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    state: GameState,
    selectedEventId: String?,
    onSelectEvent: (String) -> Unit,
    onBookBout: (eventId: String, redId: String, blueId: String, isTitle: Boolean, slot: BoutSlot, boutDisc: Discipline?, resolution: TeammateBookingResolution) -> Unit,
    onMoveBoutSlot: (eventId: String, boutId: String, newSlot: BoutSlot) -> Unit,
    onReorderBoutStep: (eventId: String, boutId: String, moveUp: Boolean) -> Unit,
    onToggleBoutTitle: (eventId: String, boutId: String) -> Unit,
    onRemoveBout: (eventId: String, boutId: String) -> Unit,
    onCreateConfiguredEvent: (title: String, eventType: EventType, city: HostCityPreset, disc: Discipline, isMixed: Boolean) -> Unit,
    onLaunchFightNight: (String) -> Unit,
    onLaunchPressTour: (String) -> Unit,
    onInspectFighter: (String) -> Unit,
    onOpenCoPromoSummit: () -> Unit = {},
    onApplyVenueBooking: (String?, com.example.domain.engine.GlobalArena, Int, Int, Int) -> Unit = { _, _, _, _, _ -> },
    prefillGrudgePair: Pair<String, String>? = null,
    onConsumePrefillPair: () -> Unit = {}
) {
    val upcoming = state.events.filter { !it.completed }.sortedBy { it.week }
    val activeEvent = upcoming.firstOrNull { it.id == selectedEventId } ?: upcoming.firstOrNull()
    var bookSlotTarget by remember { mutableStateOf<BoutSlot?>(null) }
    var activePrefillPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showVenueModal by remember { mutableStateOf(false) }

    LaunchedEffect(prefillGrudgePair) {
        if (prefillGrudgePair != null && activeEvent != null) {
            activePrefillPair = prefillGrudgePair
            bookSlotTarget = BoutSlot.CO_MAIN
            onConsumePrefillPair()
        }
    }

    val projection = remember(state, activeEvent) {
        activeEvent?.let { EventProjectionEngine.projectEvent(state, it) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("EVENT CARD BUILDER", style = MaterialTheme.typography.headlineMedium, color = Slate50)
                    Text(
                        "Matchmaking, supercards & live projections",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = Slate400
                    )
                }
                OutlinedButton(
                    onClick = { showCreateSheet = true },
                    border = BorderStroke(1.dp, Emerald400),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("new_event_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("NEW EVENT", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Co-Promotion Summit & Venue/Calendar Booking CTAs
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Violet950.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Violet400.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).clickable { onOpenCoPromoSummit() }.testTag("copromo_summit_button")
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Handshake, contentDescription = null, tint = Violet400, modifier = Modifier.size(18.dp))
                        Column {
                            Text("CO-PROMO SUMMIT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Slate50, maxLines = 1)
                            Text("+45% PPV boost", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Violet400, maxLines = 1)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Sky950.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Sky400.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).clickable { showVenueModal = true }.testTag("venue_calendar_button")
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Stadium, contentDescription = null, tint = Sky400, modifier = Modifier.size(18.dp))
                        Column {
                            Text("VENUE & CALENDAR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Slate50, maxLines = 1)
                            Text("12 arenas • 16W grid", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Sky400, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Upcoming Events Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(upcoming, key = { it.id }) { ev ->
                    val disc = ev.disciplineEnum
                    val accent = if (ev.isMixedRules) Amber400 else disciplineAccent(disc)
                    BroadcastFilterChip(
                        label = "${ev.cardFormatLabel} • WK${ev.week}",
                        selected = ev.id == activeEvent?.id,
                        accent = accent,
                        onClick = { onSelectEvent(ev.id) }
                    )
                }
            }
        }

        if (activeEvent != null && projection != null) {
            val disc = activeEvent.disciplineEnum
            val accent = if (activeEvent.isMixedRules) Amber400 else disciplineAccent(disc)
            val evType = activeEvent.eventTypeEnum

            item {
                ArenaHeroBanner(
                    imageRes = disciplineBannerRes(disc),
                    eyebrow = "${evType.shortLabel} • WK ${activeEvent.week}",
                    title = activeEvent.title,
                    subtitle = "${activeEvent.venue}, ${activeEvent.city} • Cap ${DynastyEngine.formatCompact(activeEvent.arenaCapacity.toLong())}",
                    accentColor = accent,
                    badgeContent = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (activeEvent.isCoPromoted) StatusBadge("CO-PROMO +45%", Violet400, Violet950)
                            else if (activeEvent.isMixedRules) StatusBadge("MIXED", Amber400, Amber950)
                            else DisciplineBadge(disc)
                        }
                    },
                    footerContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onLaunchFightNight(activeEvent.id) },
                                enabled = activeEvent.bouts.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Slate950),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("start_broadcast_button")
                            ) {
                                Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("GO LIVE", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onLaunchPressTour(activeEvent.id) },
                                border = BorderStroke(1.dp, Amber400),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("press_tour_button")
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("HYPE $55K", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }

            // Live Projected Financials & Hype Calculator
            item {
                EventProjectionCard(projection = projection, isMixedRules = activeEvent.isMixedRules)
            }

            // Event Rule Configuration Strip
            item {
                BroadcastCard(borderColor = accent.copy(alpha = 0.35f), containerColor = Slate900) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RuleChip("FORMAT", evType.shortLabel, Modifier.weight(1f))
                        RuleChip(
                            "RULESET",
                            if (activeEvent.isMixedRules) "Mixed Supercard" else disc.arenaType,
                            Modifier.weight(1f)
                        )
                        RuleChip(
                            "SITE FEE",
                            DynastyEngine.formatMoneyShort(activeEvent.siteFee),
                            Modifier.weight(0.9f)
                        )
                    }
                }
            }

            // Interactive Slot-Based Card Builder Sections
            val orderedSlots = listOf(BoutSlot.MAIN_EVENT, BoutSlot.CO_MAIN, BoutSlot.MAIN_CARD, BoutSlot.PRELIM)
            orderedSlots.forEach { slot ->
                val slotBouts = activeEvent.bouts.filter { it.slotEnum == slot }
                item(key = "header_${slot.name}") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when (slot) {
                                    BoutSlot.MAIN_EVENT -> "MAIN EVENT (CHAMPIONSHIP / 5-RD)"
                                    BoutSlot.CO_MAIN -> "CO-MAIN EVENT"
                                    BoutSlot.MAIN_CARD -> "MAIN CARD (${slotBouts.size})"
                                    BoutSlot.PRELIM -> "PRELIMS (${slotBouts.size})"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (slot == BoutSlot.MAIN_EVENT) Amber400 else Slate200
                            )
                        }
                        TextButton(
                            onClick = { bookSlotTarget = slot },
                            modifier = Modifier.height(48.dp).testTag("add_bout_${slot.name.lowercase()}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Emerald400, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("ADD BOUT", color = Emerald400, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                if (slotBouts.isEmpty()) {
                    item(key = "empty_${slot.name}") {
                        BroadcastCard(
                            borderColor = Slate800,
                            containerColor = Slate900.copy(alpha = 0.55f),
                            onClick = { bookSlotTarget = slot }
                        ) {
                            Text(
                                text = "Tap to book ${slot.label} matchup",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate500
                            )
                        }
                    }
                } else {
                    items(slotBouts, key = { it.id }) { bout ->
                        val red = state.roster.firstOrNull { it.id == bout.redFighterId }
                        val blue = state.roster.firstOrNull { it.id == bout.blueFighterId }
                        val divName = state.divisions.firstOrNull { it.id == bout.divisionId }?.shortName ?: bout.disciplineEnum.shortCode
                        val chem = projection.boutBreakdown[bout.id]
                        BoutBuilderCard(
                            bout = bout,
                            red = red,
                            blue = blue,
                            divName = divName,
                            chem = chem,
                            onMoveUp = { onReorderBoutStep(activeEvent.id, bout.id, true) },
                            onMoveDown = { onReorderBoutStep(activeEvent.id, bout.id, false) },
                            onMoveSlot = { target -> onMoveBoutSlot(activeEvent.id, bout.id, target) },
                            onToggleTitle = { onToggleBoutTitle(activeEvent.id, bout.id) },
                            onRemove = { onRemoveBout(activeEvent.id, bout.id) },
                            onInspectFighter = onInspectFighter
                        )
                    }
                }
            }
        } else {
            item {
                EmptyBroadcastState(
                    icon = Icons.Filled.CalendarMonth,
                    title = "No Upcoming Events Scheduled",
                    message = "Create a new broadcast Fight Night, PPV supercard, or Co-Promotion summit to start booking divisions."
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { showCreateSheet = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_create_event_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CREATE NEW EVENT", fontWeight = FontWeight.Bold)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (bookSlotTarget != null && activeEvent != null) {
        BookBoutBottomSheet(
            state = state,
            event = activeEvent,
            initialSlot = bookSlotTarget!!,
            prefillRedId = activePrefillPair?.first,
            prefillBlueId = activePrefillPair?.second,
            onDismiss = { bookSlotTarget = null; activePrefillPair = null },
            onConfirm = { redId, blueId, isTitle, slot, boutDisc, resolution ->
                onBookBout(activeEvent.id, redId, blueId, isTitle, slot, boutDisc, resolution)
                bookSlotTarget = null
                activePrefillPair = null
            }
        )
    }

    if (showCreateSheet) {
        CreateEventBottomSheet(
            onDismiss = { showCreateSheet = false },
            onCreate = { title, eventType, cityPreset, disc, isMixed ->
                onCreateConfiguredEvent(title, eventType, cityPreset, disc, isMixed)
                showCreateSheet = false
            }
        )
    }

    if (showVenueModal) {
        VenueBookingModal(
            state = state,
            activeEvent = activeEvent,
            onDismiss = { showVenueModal = false },
            onConfirmBooking = { evId, arena, week, avgTicket, vipPkg ->
                onApplyVenueBooking(evId, arena, week, avgTicket, vipPkg)
                showVenueModal = false
            }
        )
    }
}

@Composable
private fun BoutBuilderCard(
    bout: Bout,
    red: Fighter?,
    blue: Fighter?,
    divName: String,
    chem: BoutChemistry?,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveSlot: (BoutSlot) -> Unit,
    onToggleTitle: () -> Unit,
    onRemove: () -> Unit,
    onInspectFighter: (String) -> Unit
) {
    var slotMenuOpen by remember { mutableStateOf(false) }

    BroadcastCard(borderColor = if (bout.isTitleFight) Amber500.copy(alpha = 0.55f) else Slate800) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                DisciplineBadge(bout.disciplineEnum)
                if (bout.isTitleFight) StatusBadge("TITLE", Amber400, Amber950)
                if (chem?.isRivalry == true) StatusBadge("HEAT ${chem.rivalryHeat}", Rose400, Rose950)
                Text("$divName • ${bout.rounds}×${bout.roundMinutes}m", style = MaterialTheme.typography.labelSmall, color = Slate400)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMoveUp, modifier = Modifier.testTag("promote_bout_${bout.id}")) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move bout up", tint = Emerald400, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onMoveDown, modifier = Modifier.testTag("demote_bout_${bout.id}")) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move bout down", tint = Slate400, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.testTag("remove_bout_${bout.id}")) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove bout", tint = Rose400, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).clickable { red?.let { onInspectFighter(it.id) } }) {
                Text(red?.name ?: "TBD", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Rose400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${red?.record?.display ?: "-"} • ${red?.archetype ?: ""}", style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("VS", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 15.sp), color = Slate500, modifier = Modifier.padding(horizontal = 8.dp))
            Column(modifier = Modifier.weight(1f).clickable { blue?.let { onInspectFighter(it.id) } }, horizontalAlignment = Alignment.End) {
                Text(blue?.name ?: "TBD", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Sky400, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${blue?.record?.display ?: "-"} • ${blue?.archetype ?: ""}", style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = chem?.let { "${it.matchupLabel} • Chem ${it.chemistryScore}%" } ?: "Matchup ready",
                style = MaterialTheme.typography.labelSmall,
                color = Emerald400
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box {
                    TextButton(onClick = { slotMenuOpen = true }, modifier = Modifier.height(48.dp)) {
                        Text("SLOT", fontSize = 11.sp, color = Sky400, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(expanded = slotMenuOpen, onDismissRequest = { slotMenuOpen = false }) {
                        BoutSlot.entries.forEach { target ->
                            DropdownMenuItem(
                                text = { Text(target.label) },
                                onClick = {
                                    slotMenuOpen = false
                                    onMoveSlot(target)
                                }
                            )
                        }
                    }
                }
                TextButton(onClick = onToggleTitle, modifier = Modifier.height(48.dp)) {
                    Text(if (bout.isTitleFight) "NON-TITLE" else "MAKE TITLE", fontSize = 11.sp, color = Amber400, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
