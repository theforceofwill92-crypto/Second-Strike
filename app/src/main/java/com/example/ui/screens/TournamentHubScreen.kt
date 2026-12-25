package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.RankingsEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentHubScreen(
    state: GameState,
    onCreateTournament: (String, TournamentFormat, Discipline, String, String, Long) -> Unit,
    onSimulateMatchup: (String, String) -> Unit,
    onSimulateRound: (String) -> Unit,
    onSimulateBashoDay: (String) -> Unit = {},
    onSimulateRemainingBasho: (String) -> Unit = {},
    onGenerateSumoBasho: () -> Unit = {}
) {
    var selectedTourneyId by remember(state.tournaments) {
        mutableStateOf(state.tournaments.firstOrNull()?.id)
    }
    var showCreateSheet by remember { mutableStateOf(false) }
    val activeTourney = state.tournaments.firstOrNull { it.id == selectedTourneyId }
        ?: state.tournaments.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BroadcastCard(borderColor = Amber500.copy(alpha = 0.55f), containerColor = Slate850) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GRAND PRIX & WORLD CUP", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                        Text(
                            "4-Fighter One-Night, 8-Fighter Grand Prix, 16-Fighter World Cups & 15-Day Sumo Basho across 8 disciplines",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                    StatusBadge("${state.tournaments.size} BRACKETS", Amber400, Amber950)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile("Active", state.tournaments.count { !it.completed }.toString(), Emerald400, modifier = Modifier.weight(1f))
                    KpiTile("Crowned", state.tournaments.count { it.completed }.toString(), Amber400, modifier = Modifier.weight(1f))
                    KpiTile("Disciplines", "8", Sky400, modifier = Modifier.weight(0.8f))
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showCreateSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.1f).height(48.dp).testTag("create_tournament_button")
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CREATE BRACKET", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onGenerateSumoBasho,
                        border = BorderStroke(1.dp, Cyan400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("generate_sumo_basho_button")
                    ) {
                        Text("15-DAY BASHO", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }

        if (state.tournaments.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.tournaments, key = { it.id }) { t ->
                        BroadcastFilterChip(
                            label = if (t.completed) "★ ${t.name.take(18)}" else t.name.take(18),
                            selected = activeTourney?.id == t.id,
                            accent = if (t.completed) Amber400 else disciplineAccent(t.disciplineEnum),
                            onClick = { selectedTourneyId = t.id }
                        )
                    }
                }
            }
        }

        if (activeTourney == null) {
            item {
                EmptyBroadcastState(
                    icon = Icons.Filled.AccountTree,
                    title = "No Active Tournaments",
                    message = "Create a 4-Fighter One-Night, 8-Fighter Grand Prix, or 16-Fighter World Cup bracket to crown a tournament champion."
                )
            }
        } else {
            item {
                val accent = disciplineAccent(activeTourney.disciplineEnum)
                BroadcastCard(borderColor = if (activeTourney.completed) Amber400 else accent.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            DisciplineBadge(activeTourney.disciplineEnum)
                            StatusBadge(activeTourney.gender.uppercase(), if (activeTourney.gender.equals("Women", true)) Violet400 else Sky400, Slate950)
                            StatusBadge(activeTourney.weightClass, Slate200, Slate800)
                        }
                        if (activeTourney.isOneNight) {
                            StatusBadge("1-NIGHT FATIGUE", Rose400, Rose950)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(activeTourney.name.uppercase(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Slate50)
                    Text(
                        "${activeTourney.formatEnum.label} • Prize Pool: ${DynastyEngine.formatMoneyShort(activeTourney.prizePool)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber400
                    )
                    if (activeTourney.completed) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Amber950.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Amber400),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Amber400)
                                Column {
                                    Text("GRAND PRIX CHAMPION", style = MaterialTheme.typography.labelSmall, color = Amber400)
                                    Text(activeTourney.championName.uppercase(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                }
                            }
                        }
                    } else if (activeTourney.isBasho) {
                        Spacer(Modifier.height(10.dp))
                        val isPlayoff = activeTourney.bashoPlayoffActive
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSimulateBashoDay(activeTourney.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isPlayoff) Rose500 else Cyan400,
                                    contentColor = if (isPlayoff) Slate50 else Slate950
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.1f).height(48.dp).testTag("sim_basho_day_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (isPlayoff) "RUN KETTEI-SEN" else "SIM DAY ${activeTourney.bashoDay + 1}",
                                    fontWeight = FontWeight.Bold, fontSize = 11.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { onSimulateRemainingBasho(activeTourney.id) },
                                border = BorderStroke(1.dp, Amber400),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("sim_basho_remaining_button")
                            ) {
                                Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SIM REMAINING", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    } else {
                        val readyCount = activeTourney.matchups.count { it.roundIndex == activeTourney.currentRoundIndex && it.isReady }
                        if (readyCount > 0) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onSimulateRound(activeTourney.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sim_tournament_round_button")
                            ) {
                                Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SIMULATE CURRENT ROUND ($readyCount BOUTS)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (activeTourney.isBasho) {
                item {
                    BashoScheduleCard(tournament = activeTourney)
                }
            } else {
                // Interactive Horizontal Visual Bracket
                item {
                    val roundsGrouped = activeTourney.matchups.groupBy { it.roundIndex }.toSortedMap()
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        roundsGrouped.forEach { (_, roundMatchups) ->
                            val label = roundMatchups.firstOrNull()?.roundLabel ?: "RD"
                            Column(
                                modifier = Modifier.width(230.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (label == "FINAL") Amber950 else Slate850,
                                    border = BorderStroke(1.dp, if (label == "FINAL") Amber400 else Slate700),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = when (label) {
                                            "R16" -> "ROUND OF 16"
                                            "QF" -> "QUARTERFINALS"
                                            "SF" -> "SEMIFINALS"
                                            else -> "CHAMPIONSHIP FINAL"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (label == "FINAL") Amber400 else Slate200,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                roundMatchups.sortedBy { it.slotIndex }.forEach { m ->
                                    BracketMatchupCard(
                                        matchup = m,
                                        tournament = activeTourney,
                                        onSimulate = { onSimulateMatchup(activeTourney.id, m.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showCreateSheet) {
        CreateTournamentSheet(
            state = state,
            onDismiss = { showCreateSheet = false },
            onCreate = { n, fmt, disc, g, wc, pool ->
                onCreateTournament(n, fmt, disc, g, wc, pool)
                showCreateSheet = false
            }
        )
    }
}

@Composable
private fun BracketMatchupCard(
    matchup: TournamentMatchup,
    tournament: Tournament,
    onSimulate: () -> Unit
) {
    val redWon = matchup.winnerId != null && matchup.winnerId == matchup.redFighterId
    val blueWon = matchup.winnerId != null && matchup.winnerId == matchup.blueFighterId
    val redFatigue = matchup.redFighterId?.let { tournament.fighterFatigue[it] ?: 0 } ?: 0
    val blueFatigue = matchup.blueFighterId?.let { tournament.fighterFatigue[it] ?: 0 } ?: 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Slate900)
            .border(
                1.dp,
                when {
                    matchup.isComplete -> Emerald500.copy(alpha = 0.55f)
                    matchup.isReady -> Amber400.copy(alpha = 0.6f)
                    else -> Slate800
                },
                RoundedCornerShape(12.dp)
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        BracketSlotRow(matchup.redFighterName, redWon, if (tournament.isOneNight) redFatigue else 0, Rose400)
        HorizontalDivider(color = Slate800)
        BracketSlotRow(matchup.blueFighterName, blueWon, if (tournament.isOneNight) blueFatigue else 0, Sky400)

        if (matchup.isComplete) {
            Text(
                "WIN: ${matchup.methodLabel}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = Emerald400
            )
        } else if (matchup.isReady) {
            Button(
                onClick = onSimulate,
                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sim_matchup_${matchup.id}")
            ) {
                Text("SIM BOUT", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun BracketSlotRow(name: String, isWinner: Boolean, fatigue: Int, accent: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal),
            color = if (isWinner) Emerald400 else if (name == "TBD") Slate500 else Slate50,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (fatigue > 0 && name != "TBD") {
            StatusBadge("FTG $fatigue%", Rose400, Rose950)
        } else if (isWinner) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Winner", tint = accent, modifier = Modifier.size(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateTournamentSheet(
    state: GameState,
    onDismiss: () -> Unit,
    onCreate: (String, TournamentFormat, Discipline, String, String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(TournamentFormat.GRAND_PRIX_8) }
    var discipline by remember { mutableStateOf(Discipline.MMA) }
    var gender by remember { mutableStateOf("Men") }
    val weights = remember(state.divisions, discipline, gender) {
        RankingsEngine.getWeightClassesFor(state.divisions, discipline.name, gender).ifEmpty { listOf("Openweight") }
    }
    var weightClass by remember(weights) { mutableStateOf(weights.first()) }
    var prizeMillions by remember { mutableFloatStateOf(1.0f) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Slate900, contentColor = Slate50) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("NEW TOURNAMENT BRACKET", style = MaterialTheme.typography.headlineSmall, color = Amber400)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tournament Name (Optional)") },
                placeholder = { Text("e.g., World Heavyweight Grand Prix") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tournament_name_input")
            )
            Text("FORMAT", style = MaterialTheme.typography.labelSmall, color = Slate400)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TournamentFormat.entries) { fmt ->
                    BroadcastFilterChip(fmt.shortLabel, format == fmt, Amber400) { format = fmt }
                }
            }
            Text("DISCIPLINE", style = MaterialTheme.typography.labelSmall, color = Slate400)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Discipline.entries) { disc ->
                    BroadcastFilterChip(disc.shortCode, discipline == disc, disciplineAccent(disc)) { discipline = disc }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                GenderTogglePill(selectedGender = gender, includeAll = false, onSelect = { gender = it })
                WeightClassDropdown(selectedWeight = weightClass, weightClasses = weights, onSelect = { weightClass = it })
            }
            val prizePool = (prizeMillions * 1_000_000L).toLong()
            Text("PRIZE POOL BONUS: ${DynastyEngine.formatMoneyShort(prizePool)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Emerald400)
            Slider(
                value = prizeMillions,
                onValueChange = { prizeMillions = it },
                valueRange = 0.25f..5.0f,
                steps = 18,
                colors = SliderDefaults.colors(thumbColor = Amber400, activeTrackColor = Amber400)
            )
            Button(
                onClick = { onCreate(name, format, discipline, gender, weightClass, prizePool) },
                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_create_tournament_button")
            ) {
                Text("LAUNCH ${format.shortLabel}", fontWeight = FontWeight.Bold)
            }
        }
    }
}
