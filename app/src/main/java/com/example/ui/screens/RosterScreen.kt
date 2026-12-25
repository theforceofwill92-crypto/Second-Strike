package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.NegotiationOffer
import com.example.domain.engine.RankingsEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun RosterScreen(
    state: GameState,
    selectedSection: Int,
    onSelectSection: (Int) -> Unit,
    inspectFighterId: String?,
    onInspectFighter: (String?) -> Unit,
    onFinalizeContract: (fighterId: String, isFreeAgent: Boolean, offer: NegotiationOffer) -> Unit,
    onNegotiationWalkAway: (fighterId: String) -> Unit,
    onReleaseFighter: (String) -> Unit,
    onOrderDrugTest: (String) -> Unit,
    onTransitionToMma: (String) -> Unit = {},
    onScoutFreeAgents: (String, String) -> Unit = { _, _ -> },
    onOpenMatchmaking: () -> Unit = {}
) {
    var genderFilter by remember { mutableStateOf("ALL") } // "ALL", "Men", "Women"
    var discFilter by remember { mutableStateOf("ALL") }
    var weightFilter by remember { mutableStateOf("ALL") }
    var negotiatingFighterId by remember { mutableStateOf<String?>(null) }

    val availableWeightClasses = remember(state.divisions, discFilter, genderFilter) {
        RankingsEngine.getWeightClassesFor(state.divisions, discFilter, genderFilter)
    }

    LaunchedEffect(discFilter, genderFilter) {
        if (weightFilter != "ALL" && weightFilter !in availableWeightClasses) {
            weightFilter = "ALL"
        }
    }

    val scheduledByDiv = remember(state.events) {
        state.events.filter { !it.completed }
            .flatMap { it.bouts }
            .groupingBy { it.divisionId }
            .eachCount()
    }
    val divisionViews = remember(state.divisions, state.roster, genderFilter, discFilter, weightFilter) {
        state.divisions
            .filter {
                (genderFilter == "ALL" || it.gender.equals(genderFilter, ignoreCase = true)) &&
                    (discFilter == "ALL" || it.discipline == discFilter) &&
                    RankingsEngine.divisionMatchesWeightClass(it, weightFilter)
            }
            .map { RankingsEngine.getDivisionRankings(it, state.roster) }
    }

    val p4pRankings = remember(state.roster, state.divisions, genderFilter) {
        val pool = if (genderFilter == "ALL") state.roster else state.roster.filter { it.gender.equals(genderFilter, ignoreCase = true) }
        RankingsEngine.computeP4PRankings(pool, state.divisions, limit = 15)
    }

    val signedFighters = remember(state.roster, genderFilter, discFilter, weightFilter) {
        state.roster.filter {
            it.statusEnum != FighterStatus.FREE_AGENT &&
                (genderFilter == "ALL" || it.gender.equals(genderFilter, ignoreCase = true)) &&
                (discFilter == "ALL" || it.primaryDiscipline == discFilter) &&
                (weightFilter == "ALL" || it.weightClass.equals(weightFilter, ignoreCase = true) ||
                    (weightFilter == "-185 lbs" && it.divisionId == "div_bjj_mw") ||
                    (weightFilter == "-155 lbs" && it.divisionId == "div_bjj_lw"))
        }.sortedWith(compareByDescending<Fighter> { it.isChampion }.thenByDescending { it.overall })
    }

    val freeAgents = remember(state.roster, genderFilter, discFilter) {
        state.roster.filter {
            it.statusEnum == FighterStatus.FREE_AGENT &&
                (genderFilter == "ALL" || it.gender.equals(genderFilter, ignoreCase = true)) &&
                (discFilter == "ALL" || it.primaryDiscipline == discFilter)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("ROSTER, RANKINGS & DEALS", style = MaterialTheme.typography.headlineMedium, color = Slate50)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    BroadcastFilterChip("DIVISIONS (${state.divisions.size})", selectedSection == 0, Amber400) { onSelectSection(0) }
                }
                item {
                    BroadcastFilterChip("P4P TOP 15", selectedSection == 1, Emerald400) { onSelectSection(1) }
                }
                item {
                    BroadcastFilterChip(
                        "ROSTER (${state.roster.count { it.statusEnum != FighterStatus.FREE_AGENT }})",
                        selectedSection == 2, Sky400
                    ) { onSelectSection(2) }
                }
                item {
                    BroadcastFilterChip(
                        "FREE AGENTS (${state.roster.count { it.statusEnum == FighterStatus.FREE_AGENT }})",
                        selectedSection == 3, Rose400
                    ) { onSelectSection(3) }
                }
            }
        }

        // Men / Women Toggle Pill + Weight Class Dropdown
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GenderTogglePill(
                    selectedGender = genderFilter,
                    includeAll = true,
                    onSelect = { genderFilter = it }
                )
                if (selectedSection == 0 || selectedSection == 2) {
                    Spacer(Modifier.width(8.dp))
                    WeightClassDropdown(
                        selectedWeight = weightFilter,
                        weightClasses = availableWeightClasses,
                        onSelect = { weightFilter = it }
                    )
                }
            }
        }

        // Discipline Filter Row (hidden only on global P4P view)
        if (selectedSection != 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        BroadcastFilterChip("ALL", discFilter == "ALL", Emerald400) { discFilter = "ALL" }
                    }
                    items(Discipline.entries) { disc ->
                        BroadcastFilterChip(disc.shortCode, discFilter == disc.name, disciplineAccent(disc)) { discFilter = disc.name }
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                if (discFilter == Discipline.SUMO.name) {
                    item(key = "sumo_banzuke") {
                        SumoBanzukeSheet(
                            roster = state.roster,
                            onInspectFighter = { onInspectFighter(it) }
                        )
                    }
                } else if (divisionViews.isEmpty()) {
                    item {
                        EmptyBroadcastState(
                            icon = Icons.Filled.Info,
                            title = "No Divisions Match Filters",
                            message = "Adjust the Men/Women, discipline, or weight class filters to inspect rankings."
                        )
                    }
                } else {
                    items(divisionViews, key = { it.division.id }) { view ->
                        DivisionRankingsCard(
                            view = view,
                            contracts = state.contracts,
                            rankingLedger = state.rankingLedger,
                            scheduledBoutsCount = scheduledByDiv[view.division.id] ?: 0,
                            onBookMatch = onOpenMatchmaking,
                            onInspectFighter = { onInspectFighter(it) }
                        )
                    }
                }
            }
            1 -> {
                item {
                    BroadcastCard(borderColor = Amber500.copy(alpha = 0.5f), containerColor = Slate850) {
                        Text("GLOBAL POUND-FOR-POUND INDEX", style = MaterialTheme.typography.labelSmall, color = Amber400)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Cross-discipline rankings weighted by overall skill, title status, win rate, finish percentage, active streak, and star power.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = Slate200
                        )
                    }
                }
                items(p4pRankings, key = { it.fighter.id }) { entry ->
                    P4PRankingsCard(
                        entry = entry,
                        divisions = state.divisions,
                        rankingLedger = state.rankingLedger,
                        onInspectFighter = { onInspectFighter(it) }
                    )
                }
            }
            2 -> {
                items(signedFighters, key = { it.id }) { fighter ->
                    val contract = state.contracts.firstOrNull { it.fighterId == fighter.id }
                    FighterRowCard(fighter, contract) { onInspectFighter(fighter.id) }
                }
            }
            3 -> {
                if (freeAgents.isEmpty()) {
                    item {
                        EmptyBroadcastState(
                            icon = Icons.Filled.PersonSearch,
                            title = "Market Quiet",
                            message = "No unsigned free agents match these filters. Send scouts out to discover fresh fighters across all disciplines, genders & weight classes."
                        )
                    }
                } else {
                    items(freeAgents, key = { it.id }) { fighter ->
                        FighterRowCard(fighter, null) { onInspectFighter(fighter.id) }
                    }
                }
                item {
                    Button(
                        onClick = { onScoutFreeAgents(discFilter, genderFilter) },
                        colors = ButtonDefaults.buttonColors(containerColor = Sky500, contentColor = Slate950),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("scout_free_agents_button")
                    ) {
                        Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("SCOUT 3 MORE FREE AGENTS (\$25K)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    val inspected = state.roster.firstOrNull { it.id == inspectFighterId }
    if (inspected != null && negotiatingFighterId == null) {
        FighterDossierSheet(
            fighter = inspected,
            allFighters = state.roster,
            division = state.divisions.firstOrNull { it.id == inspected.divisionId },
            contract = state.contracts.firstOrNull { it.fighterId == inspected.id },
            onDismiss = { onInspectFighter(null) },
            onOpenNegotiation = { negotiatingFighterId = inspected.id },
            onRelease = { onReleaseFighter(inspected.id) },
            onDrugTest = { onOrderDrugTest(inspected.id) },
            onTransitionToMma = { onTransitionToMma(inspected.id) }
        )
    }

    val negotiatingFighter = state.roster.firstOrNull { it.id == negotiatingFighterId }
    if (negotiatingFighter != null) {
        ContractNegotiationSheet(
            fighter = negotiatingFighter,
            currentContract = state.contracts.firstOrNull { it.fighterId == negotiatingFighter.id },
            cashBalance = state.finances.cashBalance,
            demandMultiplier = com.example.domain.engine.GymPoliticsEngine.contractDemandMultiplier(state, negotiatingFighter),
            onDismiss = { negotiatingFighterId = null },
            onDealAccepted = { isFreeAgent, offer ->
                onFinalizeContract(negotiatingFighter.id, isFreeAgent, offer)
                negotiatingFighterId = null
            },
            onWalkAway = {
                onNegotiationWalkAway(negotiatingFighter.id)
                negotiatingFighterId = null
            }
        )
    }
}

@Composable
private fun FighterRowCard(
    fighter: Fighter,
    contract: Contract?,
    onClick: () -> Unit
) {
    BroadcastCard(
        onClick = onClick,
        borderColor = if (fighter.isChampion) Amber500.copy(alpha = 0.55f) else Slate800,
        modifier = Modifier.testTag("fighter_card_${fighter.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FighterMonogramAvatar(fighter = fighter, sizeDp = 46)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = fighter.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Slate50,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    FighterStatusBadge(fighter)
                }
                Text(
                    text = "\"${fighter.nickname}\" • ${fighter.archetype} • ${fighter.weightClass}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DisciplineBadge(fighter.disciplineEnum)
                    if (fighter.gender.equals("Women", ignoreCase = true)) {
                        StatusBadge("W", Violet400, Violet950)
                    }
                    fighter.secondaryDisciplineEnum?.let {
                        StatusBadge("+${it.shortCode}", Slate200, Slate800)
                    }
                    Text(
                        text = fighter.record.display,
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate200
                    )
                    if (contract != null) {
                        Text(
                            text = "${contract.fightsRemaining}F • ${DynastyEngine.formatMoneyShort(contract.showPurse)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (contract.fightsRemaining <= 1) Amber400 else Slate400
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = fighter.overall.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily, fontSize = 22.sp),
                    color = Emerald400
                )
                Text("OVR", style = MaterialTheme.typography.labelSmall, color = Slate500)
            }
        }
    }
}
