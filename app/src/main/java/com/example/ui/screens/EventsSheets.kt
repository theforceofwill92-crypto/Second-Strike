package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.EventProjectionEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
internal fun RuleChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Slate900)
            .border(1.dp, Slate800, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Slate500)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Slate50,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookBoutBottomSheet(
    state: GameState,
    event: FightEvent,
    initialSlot: BoutSlot,
    prefillRedId: String? = null,
    prefillBlueId: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (redId: String, blueId: String, isTitle: Boolean, slot: BoutSlot, boutDisc: Discipline, resolution: TeammateBookingResolution) -> Unit
) {
    val initialDisc = remember(prefillRedId, event.id) {
        prefillRedId?.let { id -> state.roster.firstOrNull { it.id == id }?.disciplineEnum } ?: event.disciplineEnum
    }
    val initialGender = remember(prefillRedId) {
        prefillRedId?.let { id -> state.roster.firstOrNull { it.id == id }?.gender } ?: "Men"
    }
    var boutDisc by remember { mutableStateOf(initialDisc) }
    var genderFilter by remember { mutableStateOf(initialGender) }
    var weightFilter by remember { mutableStateOf("ALL") }
    val weightOptions = remember(state.divisions, boutDisc, genderFilter) {
        com.example.domain.engine.RankingsEngine.getWeightClassesFor(state.divisions, boutDisc.name, genderFilter)
            .ifEmpty { ExpandedWeightClasses.forGender(genderFilter) }
    }
    LaunchedEffect(genderFilter, boutDisc) {
        if (weightFilter != "ALL" && weightFilter !in weightOptions) weightFilter = "ALL"
    }
    val eligible = remember(state.roster, boutDisc, genderFilter, weightFilter, prefillRedId, prefillBlueId) {
        state.roster.filter {
            val genderOk = it.gender.equals(genderFilter, ignoreCase = true)
            val weightOk = weightFilter == "ALL" || it.weightClass.equals(weightFilter, ignoreCase = true)
            (it.canCompeteIn(boutDisc) && it.isAvailableToFight && genderOk && weightOk) ||
                it.id == prefillRedId || it.id == prefillBlueId
        }.sortedWith(compareByDescending<Fighter> { it.id == prefillRedId || it.id == prefillBlueId }.thenByDescending { it.isChampion }.thenByDescending { it.overall })
    }
    var redId by remember(boutDisc, genderFilter, weightFilter, prefillRedId) { mutableStateOf(prefillRedId?.takeIf { id -> eligible.any { it.id == id } } ?: eligible.getOrNull(0)?.id ?: "") }
    var blueId by remember(boutDisc, genderFilter, weightFilter, prefillBlueId) { mutableStateOf(prefillBlueId?.takeIf { id -> eligible.any { it.id == id } } ?: eligible.getOrNull(1)?.id ?: "") }
    var slot by remember { mutableStateOf(initialSlot) }
    var isTitle by remember { mutableStateOf(initialSlot == BoutSlot.MAIN_EVENT) }
    var teammateResolution by remember(redId, blueId) { mutableStateOf(TeammateBookingResolution.NONE) }

    val redFighter = eligible.firstOrNull { it.id == redId }
    val blueFighter = eligible.firstOrNull { it.id == blueId }
    val previewChem = remember(redFighter, blueFighter, isTitle, state.media.rivalries) {
        if (redFighter != null && blueFighter != null && redFighter.id != blueFighter.id) {
            EventProjectionEngine.calculateBoutChemistry(
                redFighter,
                blueFighter,
                state.divisions.firstOrNull { it.id == redFighter.divisionId },
                state.media.rivalries,
                isTitleFight = isTitle
            )
        } else null
    }
    val roundsLabel = when {
        isTitle -> "${boutDisc.titleRounds} × ${if (boutDisc == Discipline.GRAPPLING) 15 else boutDisc.roundMinutes} min (Title)"
        slot == BoutSlot.MAIN_EVENT && boutDisc == Discipline.MMA -> "5 × 5 min (Main Event)"
        else -> "${boutDisc.standardRounds} × ${boutDisc.roundMinutes} min"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        contentColor = Slate50
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (event.isMixedRules) "BOOK SUPERCARD BOUT" else "BOOK ${boutDisc.shortCode} BOUT",
                style = MaterialTheme.typography.headlineSmall,
                color = Slate50
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GenderTogglePill(
                    selectedGender = genderFilter,
                    includeAll = false,
                    onSelect = { genderFilter = it }
                )
                Spacer(Modifier.width(8.dp))
                WeightClassDropdown(
                    selectedWeight = weightFilter,
                    weightClasses = weightOptions,
                    onSelect = { weightFilter = it }
                )
            }
            if (event.isMixedRules) {
                Text("RULESET / DISCIPLINE", style = MaterialTheme.typography.labelSmall, color = Amber400)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Discipline.entries) { d ->
                        BroadcastFilterChip(d.shortCode, d == boutDisc, disciplineAccent(d)) { boutDisc = d }
                    }
                }
            }
            val lockedCount = remember(state.roster, boutDisc) {
                state.roster.count { it.canCompeteIn(boutDisc) && !it.isAvailableToFight && it.statusEnum != FighterStatus.FREE_AGENT }
            }
            Text(
                "${boutDisc.arenaType} • ${boutDisc.gloveSpec} • $roundsLabel",
                style = MaterialTheme.typography.labelSmall,
                color = disciplineAccent(boutDisc)
            )
            if (lockedCount > 0) {
                Text(
                    "$lockedCount fighter(s) locked out by medical or commission suspension.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber400
                )
            }

            Text("RED CORNER", style = MaterialTheme.typography.labelSmall, color = Rose400)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(eligible) { f ->
                    val tag = if (f.isChampion) "C " else if (f.ranking > 0) "#${f.ranking} " else ""
                    BroadcastFilterChip(
                        label = "$tag${f.name.substringAfterLast(" ")} (${f.overall})",
                        selected = f.id == redId,
                        accent = Rose400,
                        onClick = { redId = f.id }
                    )
                }
            }

            Text("BLUE CORNER", style = MaterialTheme.typography.labelSmall, color = Sky400)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(eligible.filter { it.id != redId }) { f ->
                    val tag = if (f.isChampion) "C " else if (f.ranking > 0) "#${f.ranking} " else ""
                    BroadcastFilterChip(
                        label = "$tag${f.name.substringAfterLast(" ")} (${f.overall})",
                        selected = f.id == blueId,
                        accent = Sky400,
                        onClick = { blueId = f.id }
                    )
                }
            }

            if (previewChem != null && redFighter != null && blueFighter != null) {
                BroadcastCard(
                    borderColor = if (previewChem.isRivalry) Rose400 else Emerald500.copy(alpha = 0.5f),
                    containerColor = Slate850
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(previewChem.matchupLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = Amber400)
                        StatusBadge("CHEM ${previewChem.chemistryScore}%", Emerald400, Slate950)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${redFighter.archetype} vs. ${blueFighter.archetype}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate50
                    )
                    if (previewChem.isRivalry) {
                        Spacer(Modifier.height(4.dp))
                        StatusBadge("RIVALRY HEAT ${previewChem.rivalryHeat} • HYPE SURGE", Rose400, Rose950)
                    }
                }
                FighterComparisonOverlay(red = redFighter, blue = blueFighter)
            }

            Text("CARD SLOT", style = MaterialTheme.typography.labelSmall, color = Slate400)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BoutSlot.entries) { s ->
                    BroadcastFilterChip(s.label, s == slot, Amber400) { slot = s }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Championship Title Fight", style = MaterialTheme.typography.titleSmall, color = Slate50)
                    Text(roundsLabel, style = MaterialTheme.typography.labelSmall, color = Amber400)
                }
                Switch(checked = isTitle, onCheckedChange = { isTitle = it }, modifier = Modifier.testTag("title_fight_switch"))
            }

            val isTeammates = remember(state, redId, blueId) {
                redId.isNotEmpty() && blueId.isNotEmpty() && redId != blueId &&
                    com.example.domain.engine.GymPoliticsEngine.areTeammates(state, redId, blueId)
            }
            if (isTeammates && redFighter != null && blueFighter != null) {
                val splitBonus = com.example.domain.engine.GymPoliticsEngine.teammateSplitBonusAmount(state, redId, blueId)
                BroadcastCard(borderColor = Rose500, containerColor = Rose950.copy(alpha = 0.55f)) {
                    Text("TEAMMATE REFUSAL (${redFighter.gymAffiliation.uppercase()})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Rose400)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${redFighter.name} and ${blueFighter.name} refuse to fight their training partner. Choose a resolution to unlock booking:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate200
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BroadcastFilterChip(
                            label = "SPLIT +${DynastyEngine.formatMoneyShort(splitBonus)}",
                            selected = teammateResolution == TeammateBookingResolution.SPLIT_BONUS,
                            accent = Emerald400,
                            onClick = { teammateResolution = TeammateBookingResolution.SPLIT_BONUS }
                        )
                        BroadcastFilterChip(
                            label = "BETRAYAL (HEAT 92)",
                            selected = teammateResolution == TeammateBookingResolution.BETRAYAL,
                            accent = Rose400,
                            onClick = { teammateResolution = TeammateBookingResolution.BETRAYAL }
                        )
                    }
                }
            }

            val canConfirm = redId.isNotEmpty() && blueId.isNotEmpty() && redId != blueId &&
                (!isTeammates || teammateResolution != TeammateBookingResolution.NONE)
            Button(
                onClick = { onConfirm(redId, blueId, isTitle, slot, boutDisc, teammateResolution) },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_book_bout_button")
            ) {
                Text(
                    if (isTeammates && teammateResolution == TeammateBookingResolution.NONE) "RESOLVE TEAMMATE CONFLICT"
                    else "CONFIRM MATCHUP",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateEventBottomSheet(
    onDismiss: () -> Unit,
    onCreate: (title: String, eventType: EventType, city: HostCityPreset, disc: Discipline, isMixed: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var eventType by remember { mutableStateOf(EventType.PPV_MEGA_CARD) }
    var cityPreset by remember { mutableStateOf(HostCityPresets.all.first()) }
    var discipline by remember { mutableStateOf(Discipline.MMA) }
    var isMixedRules by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        contentColor = Slate50
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("BUILD UPCOMING EVENT", style = MaterialTheme.typography.headlineSmall, color = Slate50)

            // Event Type Picker
            Text("EVENT FORMAT", style = MaterialTheme.typography.labelSmall, color = Amber400)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EventType.entries) { type ->
                    BroadcastFilterChip(type.shortLabel, type == eventType, Amber400) { eventType = type }
                }
            }
            Text(eventType.description, style = MaterialTheme.typography.labelSmall, color = Slate400)

            // Host City & Site Fee Picker
            Text("HOST CITY & SITE FEE", style = MaterialTheme.typography.labelSmall, color = Sky400)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HostCityPresets.all, key = { it.id }) { preset ->
                    BroadcastFilterChip(
                        label = "${preset.city.substringBefore(",")} • ${DynastyEngine.formatMoneyShort(preset.siteFee)}",
                        selected = preset.id == cityPreset.id,
                        accent = Sky400,
                        onClick = { cityPreset = preset }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Venue", cityPreset.venue, Slate50, modifier = Modifier.weight(1.3f))
                KpiTile("Capacity", DynastyEngine.formatCompact(cityPreset.capacity.toLong()), Emerald400, modifier = Modifier.weight(0.8f))
                KpiTile("Site Fee", DynastyEngine.formatMoneyShort(cityPreset.siteFee), Rose400, modifier = Modifier.weight(0.9f))
            }

            // Discipline or Mixed-Rules Supercard Picker
            Text("RULESET FORMAT", style = MaterialTheme.typography.labelSmall, color = Emerald400)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    BroadcastFilterChip(
                        label = "MIXED-RULES SUPERCARD",
                        selected = isMixedRules,
                        accent = Amber400,
                        onClick = { isMixedRules = true }
                    )
                }
                items(Discipline.entries) { d ->
                    BroadcastFilterChip(
                        label = d.shortCode,
                        selected = !isMixedRules && d == discipline,
                        accent = disciplineAccent(d),
                        onClick = {
                            isMixedRules = false
                            discipline = d
                        }
                    )
                }
            }
            Text(
                if (isMixedRules) "Allows MMA, Boxing, Kickboxing & Grappling bouts on one stacked supercard (+Mixed Bonus)."
                else "${discipline.arenaType} • ${discipline.gloveSpec} • ${discipline.allowedTechniques}",
                style = MaterialTheme.typography.labelSmall,
                color = if (isMixedRules) Amber400 else disciplineAccent(discipline)
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Event Title (Optional)") },
                placeholder = { Text(if (isMixedRules) "e.g. Global Supercard 1" else "e.g. Dynasty Showdown 15") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("event_title_input")
            )

            Button(
                onClick = { onCreate(title, eventType, cityPreset, discipline, isMixedRules) },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_create_event_button")
            ) {
                Text("CREATE ${eventType.shortLabel}", fontWeight = FontWeight.Bold)
            }
        }
    }
}
