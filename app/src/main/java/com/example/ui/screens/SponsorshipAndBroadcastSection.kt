package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Payments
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
import com.example.domain.engine.SponsorshipAndBroadcastEngine
import com.example.domain.engine.TvNegotiationOffer
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

fun LazyListScope.sponsorshipSectionItems(
    state: GameState,
    onSignSponsor: (String, Int) -> Unit,
    onTerminateSponsor: (SponsorSlotType) -> Unit,
    onRunMonthlySettlement: () -> Unit,
    onOpenTvNegotiation: () -> Unit,
    onTerminateTv: () -> Unit
) {
    val rd = state.recurringDeals
    val avgStar = SponsorshipAndBroadcastEngine.avgRosterStarPower(state)
    val totalMonthlySponsors = rd.sponsors.sumOf { it.monthlyRetainer }
    val tvMonthly = rd.activeTvContract?.monthlyBaseFee ?: 0L

    item {
        BroadcastCard(borderColor = Emerald500.copy(alpha = 0.5f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Payments, contentDescription = null, tint = Emerald400, modifier = Modifier.size(18.dp))
                    Text("MONTHLY RECURRING ENGINE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Emerald400)
                }
                StatusBadge("1ST OF MONTH", Amber400, Amber950)
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Sponsors/mo", DynastyEngine.formatMoneyShort(totalMonthlySponsors), Emerald400, modifier = Modifier.weight(1f))
                KpiTile("TV Base/mo", DynastyEngine.formatMoneyShort(tvMonthly), Sky400, modifier = Modifier.weight(1f))
                KpiTile("Events/mo", "${rd.eventsThisMonth}", Amber400, modifier = Modifier.weight(0.8f))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Avg Roster StarPower: $avgStar • Prestige: ${state.promotion.reputation} • Disciplines this mo: ${rd.disciplinesThisMonth.distinct().size}",
                fontSize = 10.sp,
                color = Slate400
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenTvNegotiation,
                    colors = ButtonDefaults.buttonColors(containerColor = Sky500, contentColor = Slate950),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("open_tv_negotiation_button")
                ) {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("NEGOTIATE TV", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onRunMonthlySettlement,
                    border = BorderStroke(1.dp, Emerald400),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("run_monthly_settlement_button")
                ) {
                    Text("SETTLE MONTH", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }

    // Active Recurring TV Deal Summary Card
    rd.activeTvContract?.let { tv ->
        item {
            BroadcastCard(borderColor = Sky400.copy(alpha = 0.6f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("RECURRING TV CONTRACT • ${tv.typeEnum.shortCode}", fontSize = 10.sp, color = Sky400, fontWeight = FontWeight.Bold)
                        Text(tv.partnerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                        Text(
                            "${DynastyEngine.formatMoneyShort(tv.monthlyBaseFee)}/mo + ${tv.ppvSharePct}% PPV • ${tv.monthsRemaining}/${tv.totalMonths} mo left",
                            fontSize = 11.sp, color = Emerald400
                        )
                        Text(
                            "Quota: ${rd.eventsThisMonth}/${tv.monthlyEventQuota} ev • Star ≥ ${tv.minMainEventStarPower} • Discs ${rd.disciplinesThisMonth.distinct().size}/${tv.requiredDisciplinesPerMonth}",
                            fontSize = 10.sp, color = Slate400
                        )
                    }
                    OutlinedButton(
                        onClick = onTerminateTv,
                        border = BorderStroke(1.dp, Rose400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(48.dp).testTag("terminate_tv_button")
                    ) {
                        Text("EXIT", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    item {
        SectionHeader(
            title = "Corporate Sponsor Slots (3 Slots • 8 Brands)",
            subtitle = "Breaching a compliance clause cuts that month's payout by 50%"
        )
    }

    items(SponsorSlotType.entries) { slot ->
        val active = rd.sponsors.firstOrNull { it.slotEnum == slot }
        val slotBrands = SponsorshipAndBroadcastEngine.sponsorCatalog.filter { it.slotType == slot }
        BroadcastCard(borderColor = if (active != null) Emerald500.copy(alpha = 0.5f) else Slate800) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Handshake, contentDescription = null, tint = Amber400, modifier = Modifier.size(16.dp))
                    Text(slot.label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Amber400)
                }
                if (active != null) {
                    StatusBadge(
                        if (active.lastPayoutStatus == "PENALTY_50") "-50% PENALTY" else "${active.monthsRemaining} MO LEFT",
                        if (active.lastPayoutStatus == "PENALTY_50") Rose400 else Emerald400,
                        Slate950
                    )
                } else {
                    StatusBadge("OPEN SLOT", Slate400, Slate950)
                }
            }
            if (active != null) {
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(active.brandName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                        Text("${DynastyEngine.formatMoneyShort(active.monthlyRetainer)}/mo • ${active.clauseLabel}", fontSize = 10.sp, color = Emerald400)
                    }
                    TextButton(
                        onClick = { onTerminateSponsor(slot) },
                        modifier = Modifier.height(48.dp).testTag("end_sponsor_${slot.name.lowercase()}")
                    ) {
                        Text("DROP", color = Rose400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                slotBrands.forEach { brand ->
                    val scaled = SponsorshipAndBroadcastEngine.scaledRetainer(state, brand)
                    val eligible = state.promotion.reputation >= brand.minPrestige
                    val isCurrent = active?.brandId == brand.id
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, if (isCurrent) Emerald400 else Slate800),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(brand.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate50, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${DynastyEngine.formatMoneyShort(scaled)}/mo • ${brand.clauseLabel}", fontSize = 9.sp, color = if (eligible) Slate400 else Amber400, maxLines = 2)
                                if (!eligible) Text("Requires Prestige ≥ ${brand.minPrestige}", fontSize = 9.sp, color = Rose400)
                            }
                            if (isCurrent) {
                                StatusBadge("SIGNED", Slate950, Emerald400)
                            } else {
                                Button(
                                    onClick = { onSignSponsor(brand.id, 6) },
                                    enabled = eligible,
                                    colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(48.dp).testTag("sign_sponsor_${brand.id}")
                                ) {
                                    Text(if (eligible) "SIGN" else "LOCK", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (rd.monthlyLogs.isNotEmpty()) {
        item { SectionHeader(title = "Monthly Payout Audit Log") }
        items(rd.monthlyLogs.take(5)) { log ->
            BroadcastCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${log.year} • Month ${log.month}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                        Text(log.notes, fontSize = 10.sp, color = Slate400)
                    }
                    Text(
                        "+${DynastyEngine.formatMoneyShort(log.sponsorNet + log.tvBasePaid + log.renewalBonusPaid)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Emerald400
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvNegotiationDrawer(
    state: GameState,
    onDismiss: () -> Unit,
    onSignOffer: (TvNegotiationOffer, Int) -> Unit
) {
    var selectedTerm by remember { mutableIntStateOf(6) }
    val offers = remember(state.promotion.reputation, state.roster, selectedTerm) {
        SponsorshipAndBroadcastEngine.buildTvNegotiationOffers(state, selectedTerm)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Slate950, contentColor = Slate50) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("TV & STREAMING NEGOTIATIONS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = Sky400)
            Text("Multi-month recurring rights scaled by Prestige (${state.promotion.reputation}) & Top-5 StarPower.", fontSize = 11.sp, color = Slate400)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 6, 12).forEach { mo ->
                    BroadcastFilterChip("$mo MO TERM", selectedTerm == mo, Sky400) { selectedTerm = mo }
                }
            }
            offers.forEach { offer ->
                BroadcastCard(borderColor = Sky500.copy(alpha = 0.55f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(offer.partnerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                        StatusBadge(offer.type.shortCode, Sky400, Sky950)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${DynastyEngine.formatMoneyShort(offer.monthlyBaseFee)}/mo base • +${offer.ppvSharePct}% PPV share", fontSize = 12.sp, color = Emerald400, fontWeight = FontWeight.Bold)
                    Text(offer.summary, fontSize = 10.sp, color = Slate200)
                    Text(
                        "Renewal Bonus: +${DynastyEngine.formatMoneyShort(offer.renewalBonus)} • Exit Penalty: -${DynastyEngine.formatMoneyShort(offer.earlyTerminationPenalty)}",
                        fontSize = 10.sp, color = Amber400
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onSignOffer(offer, selectedTerm); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = Sky500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_tv_offer_${offer.id}")
                    ) {
                        Text("SIGN ${selectedTerm}-MO DEAL (${DynastyEngine.formatMoneyShort(offer.monthlyBaseFee)}/MO)", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
