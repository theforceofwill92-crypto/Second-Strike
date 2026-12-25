package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ContractNegotiationEngine
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.NegotiationOffer
import com.example.domain.model.Contract
import com.example.domain.model.Fighter
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContractNegotiationSheet(
    fighter: Fighter,
    currentContract: Contract?,
    cashBalance: Long,
    demandMultiplier: Double = 1.0,
    onDismiss: () -> Unit,
    onDealAccepted: (isFreeAgent: Boolean, offer: NegotiationOffer) -> Unit,
    onWalkAway: () -> Unit
) {
    var session by remember(fighter.id, demandMultiplier) {
        mutableStateOf(ContractNegotiationEngine.createSession(fighter, currentContract, demandMultiplier))
    }
    var draftOffer by remember(fighter.id) { mutableStateOf(session.offer) }

    val previewSatisfaction = remember(draftOffer, session.demand) {
        ContractNegotiationEngine.evaluateSatisfaction(fighter, session.demand, draftOffer)
    }
    val patienceFraction by animateFloatAsState(
        targetValue = (session.patience.toFloat() / session.maxPatience.coerceAtLeast(1)).coerceIn(0f, 1f),
        label = "patience_meter"
    )
    val patienceColor = when {
        session.patience >= 65 -> Emerald400
        session.patience >= 35 -> Amber400
        else -> Rose400
    }
    val satisfactionColor = when {
        previewSatisfaction >= 90 -> Emerald400
        previewSatisfaction >= 72 -> Amber400
        else -> Rose400
    }
    val purseStep = if (session.demand.targetShowPurse >= 500_000L) 50_000L else 20_000L
    val guaranteedTotal = draftOffer.showPurse * draftOffer.fights
    val signingBonusDue = if (session.isFreeAgent) draftOffer.showPurse / 2 else 0L

    ModalBottomSheet(
        onDismissRequest = {
            if (session.walkedAway) onWalkAway() else onDismiss()
        },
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
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FighterMonogramAvatar(fighter, sizeDp = 50)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONTRACT NEGOTIATION",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Slate50
                    )
                    Text(
                        text = "${fighter.name} • Rep: ${session.demand.managerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate400
                    )
                    Text(
                        text = session.demand.leverageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber400
                    )
                }
            }

            // Dynamic Patience Meter & Round Status
            BroadcastCard(borderColor = patienceColor.copy(alpha = 0.5f), containerColor = Slate850) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("CAMP PATIENCE METER", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    Text(
                        text = "${session.patience}% • ROUND ${session.round}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = patienceColor
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Slate950)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(patienceFraction)
                            .clip(RoundedCornerShape(5.dp))
                            .background(patienceColor)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "\"${session.feedback}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate50
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge("EST. DEAL FIT: $previewSatisfaction%", satisfactionColor, Slate950)
                    Text(
                        text = "Cash: ${DynastyEngine.formatMoneyShort(cashBalance)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                }
            }

            if (session.accepted) {
                BroadcastCard(borderColor = Emerald400, containerColor = Emerald950.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Emerald400)
                        Text("TERMS ACCEPTED!", style = MaterialTheme.typography.headlineSmall, color = Emerald400)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${draftOffer.fights} Fights • ${DynastyEngine.formatMoneyShort(draftOffer.showPurse)}/${DynastyEngine.formatMoneyShort(draftOffer.winBonus)} • ${draftOffer.ppvPointsPct}% PPV • ${if (draftOffer.exclusive) "Exclusive" else "Non-Exclusive"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate50
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onDealAccepted(session.isFreeAgent, draftOffer) },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("finalize_contract_button")
                    ) {
                        Text("SIGN & LOCK CONTRACT", fontWeight = FontWeight.Bold)
                    }
                }
            } else if (session.walkedAway) {
                BroadcastCard(borderColor = Rose500, containerColor = Rose950.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Cancel, contentDescription = null, tint = Rose400)
                        Text("TALKS COLLAPSED", style = MaterialTheme.typography.headlineSmall, color = Rose400)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${session.demand.managerName} ended negotiations. Morale dropped slightly. Re-open talks later with a stronger offer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate200
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onWalkAway,
                        border = BorderStroke(1.dp, Rose400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("close_walkaway_button")
                    ) {
                        Text("CLOSE TABLE", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Interactive Negotiation Terms
                BroadcastCard {
                    Text("FIGHT COUNT", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2, 3, 4, 5, 6).forEach { count ->
                            BroadcastFilterChip(
                                label = "${count}F",
                                selected = draftOffer.fights == count,
                                accent = Amber400,
                                onClick = { draftOffer = draftOffer.copy(fights = count) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    NegotiationStepperRow(
                        label = "BASE SHOW PURSE",
                        valueText = DynastyEngine.formatMoneyShort(draftOffer.showPurse),
                        valueColor = Emerald400,
                        stepLabel = DynastyEngine.formatMoneyShort(purseStep),
                        onMinus = { draftOffer = draftOffer.copy(showPurse = (draftOffer.showPurse - purseStep).coerceAtLeast(25_000L)) },
                        onPlus = { draftOffer = draftOffer.copy(showPurse = draftOffer.showPurse + purseStep) }
                    )

                    Spacer(Modifier.height(10.dp))
                    NegotiationStepperRow(
                        label = "WIN BONUS",
                        valueText = DynastyEngine.formatMoneyShort(draftOffer.winBonus),
                        valueColor = Sky400,
                        stepLabel = DynastyEngine.formatMoneyShort(purseStep),
                        onMinus = { draftOffer = draftOffer.copy(winBonus = (draftOffer.winBonus - purseStep).coerceAtLeast(10_000L)) },
                        onPlus = { draftOffer = draftOffer.copy(winBonus = draftOffer.winBonus + purseStep) }
                    )

                    Spacer(Modifier.height(10.dp))
                    NegotiationStepperRow(
                        label = "PPV POINTS",
                        valueText = "${draftOffer.ppvPointsPct}%",
                        valueColor = Amber400,
                        stepLabel = "0.5%",
                        onMinus = {
                            val next = ((draftOffer.ppvPointsPct - 0.5) * 2.0).roundToInt() / 2.0
                            draftOffer = draftOffer.copy(ppvPointsPct = next.coerceAtLeast(0.0))
                        },
                        onPlus = {
                            val next = ((draftOffer.ppvPointsPct + 0.5) * 2.0).roundToInt() / 2.0
                            draftOffer = draftOffer.copy(ppvPointsPct = next.coerceAtMost(8.0))
                        }
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Discipline Exclusivity", style = MaterialTheme.typography.titleSmall, color = Slate50)
                            Text(
                                text = if (draftOffer.exclusive) "Locked to ${fighter.disciplineEnum.shortCode} only"
                                else "Allows crossover fights (boosts camp interest!)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (draftOffer.exclusive) Slate400 else Sky400
                            )
                        }
                        Switch(
                            checked = draftOffer.exclusive,
                            onCheckedChange = { draftOffer = draftOffer.copy(exclusive = it) },
                            modifier = Modifier.testTag("exclusivity_switch")
                        )
                    }
                }

                // Contract Summary Strip
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile("Total Base", DynastyEngine.formatMoneyShort(guaranteedTotal), Slate50, modifier = Modifier.weight(1f))
                    KpiTile(
                        if (session.isFreeAgent) "Bonus Due" else "Buyout",
                        DynastyEngine.formatMoneyShort(if (session.isFreeAgent) signingBonusDue else guaranteedTotal),
                        if (session.isFreeAgent) Amber400 else Sky400,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Submit / Counter Buttons
                session.counterOffer?.let { counter ->
                    OutlinedButton(
                        onClick = {
                            draftOffer = counter
                            session = ContractNegotiationEngine.submitOffer(session, counter)
                        },
                        border = BorderStroke(1.dp, Amber400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_counter_button")
                    ) {
                        Text(
                            "ACCEPT COUNTER (${counter.fights}F • ${DynastyEngine.formatMoneyShort(counter.showPurse)}/${DynastyEngine.formatMoneyShort(counter.winBonus)})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate200),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) { Text("PAUSE") }
                    Button(
                        onClick = { session = ContractNegotiationEngine.submitOffer(session, draftOffer) },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("submit_offer_button")
                    ) {
                        Text("SUBMIT OFFER", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // History Log
            if (session.logs.size > 1) {
                BroadcastCard(containerColor = Slate950) {
                    Text("NEGOTIATION LOG", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    Spacer(Modifier.height(6.dp))
                    session.logs.take(6).forEach { entry ->
                        Text(
                            text = "${entry.speaker}: ${entry.message}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.speaker == "You") Sky400 else Slate200,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NegotiationStepperRow(
    label: String,
    valueText: String,
    valueColor: androidx.compose.ui.graphics.Color,
    stepLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate400)
            Text(
                valueText,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = valueColor
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = onMinus,
                border = BorderStroke(1.dp, Slate700),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(48.dp)
            ) { Text("-$stepLabel", fontSize = 12.sp, color = Slate200) }
            OutlinedButton(
                onClick = onPlus,
                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(48.dp)
            ) { Text("+$stepLabel", fontSize = 12.sp, color = Emerald400) }
        }
    }
}
