package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DynastyEngine
import com.example.domain.model.Contract
import com.example.domain.model.Division
import com.example.domain.model.Fighter
import com.example.domain.model.FighterStatus
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FighterDossierSheet(
    fighter: Fighter,
    allFighters: List<Fighter>,
    division: Division?,
    contract: Contract?,
    onDismiss: () -> Unit,
    onOpenNegotiation: () -> Unit,
    onRelease: () -> Unit,
    onDrugTest: () -> Unit,
    onTransitionToMma: () -> Unit = {}
) {
    val isInterim = division?.interimChampionId == fighter.id && !fighter.isChampion
    val finishPct = if (fighter.record.wins > 0) {
        ((fighter.record.koWins + fighter.record.subWins) * 100) / fighter.record.wins
    } else 0
    val chinStatus = when {
        fighter.attributes.chin >= 90 -> "IRON" to Emerald400
        fighter.attributes.chin >= 82 -> "SOLID" to Sky400
        fighter.attributes.chin >= 74 -> "TESTED" to Amber400
        else -> "CRACKED" to Rose400
    }
    val medicalLabel = when {
        fighter.statusEnum == FighterStatus.SUSPENDED -> "SUSPENDED (${fighter.recoveryWeeks}w)"
        fighter.statusEnum == FighterStatus.INJURED -> "INJURED (${fighter.recoveryWeeks}w)"
        fighter.medicalSuspensionDays > 0 -> "MED HOLD (${fighter.medicalSuspensionDays}d)"
        else -> "CLEARED TO FIGHT"
    }
    val medicalColor = if (fighter.statusEnum == FighterStatus.ACTIVE && fighter.medicalSuspensionDays == 0) Emerald400 else Rose400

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
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Identity Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FighterMonogramAvatar(fighter, sizeDp = 60)
                Column(modifier = Modifier.weight(1f)) {
                    Text(fighter.name.uppercase(), style = MaterialTheme.typography.headlineMedium, color = Slate50)
                    Text(
                        "\"${fighter.nickname}\" • ${fighter.nationality} • Age ${fighter.age} • ${fighter.stance}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate400
                    )
                    if (fighter.gymAffiliation.isNotBlank()) {
                        Text(
                            "Gym: ${fighter.gymAffiliation}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DisciplineBadge(fighter.disciplineEnum)
                        fighter.secondaryDisciplineEnum?.let { StatusBadge("+${it.shortCode}", Sky400, Sky950) }
                        if (isInterim) StatusBadge("INTERIM", Sky400, Sky950) else FighterStatusBadge(fighter)
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusBadge("ARCHETYPE: ${fighter.archetype}", Amber400, Amber950)
                        StatusBadge(
                            fighter.careerPhase.uppercase(),
                            when (fighter.careerPhase) {
                                "Rising Prospect" -> Emerald400
                                "Peak Prime" -> Sky400
                                "Seasoned Veteran" -> Amber400
                                "Retired Legend" -> Violet400
                                else -> Rose400
                            },
                            Slate950
                        )
                    }
                }
            }

            // Career Record Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Record", fighter.record.display, Slate50, modifier = Modifier.weight(1f))
                KpiTile("KO/SUB/DEC", "${fighter.record.koWins}/${fighter.record.subWins}/${fighter.record.decWins}", Amber400, modifier = Modifier.weight(1.25f))
                val hidePot = fighter.id.startsWith("ng_") && fighter.statusEnum == FighterStatus.FREE_AGENT
                KpiTile("OVR / POT", "${fighter.overall}/${if (hidePot) "???" else fighter.effectivePotential}", Emerald400, modifier = Modifier.weight(1f))
                KpiTile("Finish %", "$finishPct%", Sky400, modifier = Modifier.weight(0.85f))
            }

            // Chin, Wear & Medical / Injury Status Card
            BroadcastCard(borderColor = medicalColor.copy(alpha = 0.45f), containerColor = Slate850) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("CHIN & MEDICAL STATUS", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    StatusBadge(medicalLabel, medicalColor, Slate950)
                }
                Spacer(Modifier.height(8.dp))
                StatBarRow("Chin", fighter.attributes.chin, chinStatus.second)
                Spacer(Modifier.height(4.dp))
                Text("Durability Rating: ${chinStatus.first} • Career Wear: ${fighter.wear}% • Morale: ${fighter.morale}%", style = MaterialTheme.typography.labelSmall, color = Slate200)
                Spacer(Modifier.height(6.dp))
                StatBarRow(
                    "Cut Risk",
                    fighter.attributes.weightCutDifficulty,
                    when {
                        fighter.attributes.weightCutDifficulty >= 65 -> Rose400
                        fighter.attributes.weightCutDifficulty >= 45 -> Amber400
                        else -> Emerald400
                    }
                )
                if (fighter.statusNote.isNotBlank() || fighter.drugFlags > 0 || fighter.drugSuspensionMonths > 0 || fighter.lastResultNote.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    if (fighter.statusNote.isNotBlank()) {
                        Text("Note: ${fighter.statusNote}", style = MaterialTheme.typography.labelSmall, color = Amber400)
                    }
                    if (fighter.drugSuspensionMonths > 0 || fighter.drugFlags > 0) {
                        Text(
                            "Drug Panel Flags: ${fighter.drugFlags} • Suspension Term: ${fighter.drugSuspensionMonths} mo",
                            style = MaterialTheme.typography.labelSmall,
                            color = Rose400
                        )
                    }
                    if (fighter.lastResultNote.isNotBlank()) {
                        Text("Last Bout: ${fighter.lastResultNote}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                }
            }

            // Contract Details Card
            BroadcastCard(
                borderColor = when {
                    fighter.statusEnum == FighterStatus.FREE_AGENT -> Sky400.copy(alpha = 0.6f)
                    contract != null && contract.fightsRemaining <= 1 -> Amber400.copy(alpha = 0.6f)
                    else -> Emerald500.copy(alpha = 0.45f)
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("CONTRACT DETAILS", style = MaterialTheme.typography.labelSmall, color = if (contract == null) Sky400 else Emerald400)
                    if (contract != null) {
                        StatusBadge(
                            text = if (contract.exclusive) "EXCLUSIVE" else "NON-EXCLUSIVE",
                            color = if (contract.exclusive) Emerald400 else Sky400,
                            backgroundColor = Slate950
                        )
                    } else {
                        StatusBadge("FREE AGENT", Sky400, Sky950)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (contract != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("Fights Left", "${contract.fightsRemaining}/${contract.totalFights}", if (contract.fightsRemaining <= 1) Amber400 else Slate50, modifier = Modifier.weight(1f))
                        KpiTile("Show", DynastyEngine.formatMoneyShort(contract.showPurse), Emerald400, modifier = Modifier.weight(1f))
                        KpiTile("Win Bonus", DynastyEngine.formatMoneyShort(contract.winBonus), Sky400, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "PPV Points: ${contract.ppvPointsPct}% • Sponsor Split: ${contract.sponsorSplitPct}% • Buyout: ${DynastyEngine.formatMoneyShort(contract.buyoutClause)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate200
                    )
                    if (contract.moraleImpactNote.isNotBlank()) {
                        Text(contract.moraleImpactNote, style = MaterialTheme.typography.labelSmall, color = Sky400)
                    }
                } else {
                    Text(
                        "Currently unsigned. Open the Contract Negotiation table to pitch fight count, show/win purses, PPV points, and discipline exclusivity.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate200
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onOpenNegotiation,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_negotiation_button")
                ) {
                    Icon(Icons.Filled.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (fighter.statusEnum == FighterStatus.FREE_AGENT) "NEGOTIATE SIGNING" else "NEGOTIATE CONTRACT",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Combat Attributes Breakdown
            BroadcastCard {
                Text("COMBAT ATTRIBUTES", style = MaterialTheme.typography.labelSmall, color = Slate400)
                Spacer(Modifier.height(8.dp))
                StatBarRow("Striking", fighter.attributes.striking, Rose400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Grappling", fighter.attributes.grappling, Emerald400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Wrestling", fighter.attributes.wrestling, Sky400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Clinch", fighter.attributes.clinch, Amber400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Power", fighter.attributes.power, Rose400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Speed", fighter.attributes.speed, Sky400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Cardio", fighter.attributes.cardio, Emerald400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Heart", fighter.attributes.heart, Rose400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Fight IQ", fighter.attributes.fightIq, Violet400)
                Spacer(Modifier.height(5.dp))
                StatBarRow("Star Pwr", fighter.starPower, Amber400)
            }

            // Active Rivalries
            if (fighter.rivals.isNotEmpty()) {
                BroadcastCard(borderColor = Rose500.copy(alpha = 0.4f)) {
                    Text("ACTIVE RIVALRIES (+HYPE MULTIPLIER)", style = MaterialTheme.typography.labelSmall, color = Rose400)
                    Spacer(Modifier.height(6.dp))
                    fighter.rivals.forEach { rid ->
                        val rival = allFighters.firstOrNull { it.id == rid }
                        Text(
                            text = "• vs. ${rival?.name ?: rid}" + (rival?.let { " (${it.disciplineEnum.shortCode} • OVR ${it.overall})" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate50
                        )
                    }
                }
            }

            val canTransitionToMma = fighter.disciplineEnum == com.example.domain.model.Discipline.WRESTLING ||
                fighter.disciplineEnum == com.example.domain.model.Discipline.COMBAT_SAMBO
            if (canTransitionToMma && fighter.statusEnum != FighterStatus.RETIRED) {
                val isSambo = fighter.disciplineEnum == com.example.domain.model.Discipline.COMBAT_SAMBO
                val accent = if (isSambo) Teal400 else Violet400
                val container = if (isSambo) Teal950 else Violet950
                BroadcastCard(borderColor = accent.copy(alpha = 0.65f), containerColor = container.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CROSS-DISCIPLINE PIPELINE", style = MaterialTheme.typography.labelSmall, color = accent)
                        StatusBadge(if (isSambo) "SMBO → MMA" else "WRE → MMA", accent, Slate950)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isSambo) {
                            "Transition ${fighter.name} from Combat Sambo into the matching MMA division while retaining kurtka throw grappling (${fighter.attributes.grappling}) and ground-strike power (${fighter.attributes.power})."
                        } else {
                            "Move ${fighter.name} into the matching MMA division while keeping elite wrestling (${fighter.attributes.wrestling}) and clinch (${fighter.attributes.clinch}) ratings intact."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate200
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onTransitionToMma,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("transition_to_mma_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("TRANSITION TO MMA", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (fighter.statusEnum != FighterStatus.FREE_AGENT) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDrugTest,
                        border = BorderStroke(1.dp, Sky400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("random_test_button")
                    ) {
                        Text("TEST ($18K)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRelease,
                        border = BorderStroke(1.dp, Rose500),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("release_fighter_button")
                    ) {
                        Text("RELEASE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
