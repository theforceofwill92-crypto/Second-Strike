package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.FinanceBroadcastEngine
import com.example.domain.engine.RivalPoachingBid
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun FinanceBroadcastScreen(
    state: GameState,
    onSignMediaDeal: (String) -> Unit,
    onCounterRivalBid: (RivalPoachingBid) -> Unit,
    onSignSponsor: (String, Int) -> Unit = { _, _ -> },
    onTerminateSponsor: (SponsorSlotType) -> Unit = {},
    onRunMonthlySettlement: () -> Unit = {},
    onSignTvOffer: (com.example.domain.engine.TvNegotiationOffer, Int) -> Unit = { _, _ -> },
    onTerminateTv: () -> Unit = {}
) {
    var section by remember { mutableStateOf(0) } // 0=Media Deals, 1=Event P&L, 2=Rivals, 3=Sponsors
    var showTvDrawer by remember { mutableStateOf(false) }
    val avgStar = remember(state.roster) { FinanceBroadcastEngine.topStarPowerAverage(state) }
    val rivalBids = remember(state.roster, state.contracts) { FinanceBroadcastEngine.buildRivalWatchlist(state) }
    val clauseCompliant = avgStar >= state.finances.mediaDealMinStarPower

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("FINANCE & BROADCAST", style = MaterialTheme.typography.headlineMedium, color = Slate50)
            Text("Multi-year media deals, event P&L & rival poaching monitor", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { BroadcastFilterChip("MEDIA DEALS", section == 0, Sky400) { section = 0 } }
                item { BroadcastFilterChip("SPONSORS (${state.recurringDeals.sponsors.size}/3)", section == 3, Amber400) { section = 3 } }
                item { BroadcastFilterChip("EVENT P&L", section == 1, Emerald400) { section = 1 } }
                item { BroadcastFilterChip("RIVALS (${rivalBids.size})", section == 2, Rose400) { section = 2 } }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Cash", DynastyEngine.formatMoneyShort(state.finances.cashBalance), if (state.finances.cashBalance >= 0) Emerald400 else Rose400, modifier = Modifier.weight(1f))
                KpiTile("Revenue", DynastyEngine.formatMoneyShort(state.finances.totalRevenue), Sky400, modifier = Modifier.weight(1f))
                KpiTile("Star Avg", "$avgStar", if (clauseCompliant) Emerald400 else Amber400, modifier = Modifier.weight(1f))
            }
        }

        when (section) {
            // MULTI-YEAR TV / STREAMING RIGHTS DEALS
            0 -> {
                item {
                    BroadcastCard(borderColor = if (clauseCompliant) Sky400.copy(alpha = 0.6f) else Amber400) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.LiveTv, contentDescription = null, tint = Sky400, modifier = Modifier.size(18.dp))
                                Text("ACTIVE RIGHTS CONTRACT", style = MaterialTheme.typography.labelSmall, color = Sky400)
                            }
                            StatusBadge(
                                text = if (clauseCompliant) "CLAUSE OK" else "STAR RISK",
                                color = if (clauseCompliant) Emerald400 else Amber400,
                                backgroundColor = Slate950
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(state.finances.mediaDealLabel, style = MaterialTheme.typography.headlineSmall, color = Slate50)
                        Text(
                            "${state.finances.mediaDealYearsLeft} yrs remaining • Min Top-5 StarPower: ${state.finances.mediaDealMinStarPower} (Current: $avgStar)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                        Spacer(Modifier.height(6.dp))
                        StatBarRow("Roster StarPower Clause", (avgStar * 100 / state.finances.mediaDealMinStarPower.coerceAtLeast(1)).coerceIn(0, 100), if (clauseCompliant) Emerald400 else Amber400)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showTvDrawer = true },
                            border = BorderStroke(1.dp, Sky400),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("negotiate_tv_rights_button")
                        ) {
                            Text("NEGOTIATE MONTHLY TV / STREAMING RIGHTS", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                item { SectionHeader(title = "Multi-Year Broadcast Offers", subtitle = "Must meet minimum Top-5 StarPower clause to sign") }
                items(FinanceBroadcastEngine.mediaDealCatalog, key = { it.id }) { deal ->
                    val isActive = state.finances.activeMediaDealId == deal.id
                    val meetsClause = avgStar >= deal.minStarPowerAvg
                    BroadcastCard(borderColor = if (isActive) Emerald400 else if (meetsClause) Sky500.copy(alpha = 0.45f) else Slate800) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(deal.partnerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                    StatusBadge("${deal.termYears} YR", Sky400, Sky950)
                                }
                                Text(
                                    "Bonus ${DynastyEngine.formatMoneyShort(deal.signingBonus)} • ${DynastyEngine.formatMoneyShort(deal.rightsPerEvent)}/card • PPV x${deal.ppvMultiplier}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald400
                                )
                                Text(deal.clauseSummary, style = MaterialTheme.typography.labelSmall, color = if (meetsClause) Slate400 else Amber400)
                            }
                            Spacer(Modifier.width(8.dp))
                            if (isActive) {
                                StatusBadge("ACTIVE", Slate950, Emerald400)
                            } else {
                                Button(
                                    onClick = { onSignMediaDeal(deal.id) },
                                    enabled = meetsClause,
                                    colors = ButtonDefaults.buttonColors(containerColor = Sky500, contentColor = Slate950),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("sign_deal_${deal.id}")
                                ) {
                                    Text(if (meetsClause) "SIGN" else "LOCKED", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                item {
                    BroadcastCard {
                        Text("EVENT REVENUE VS EXPENSES", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        Spacer(Modifier.height(10.dp))
                        val snaps = state.finances.eventSnapshots.takeLast(6)
                        if (snaps.isNotEmpty()) {
                            Canvas(modifier = Modifier.fillMaxWidth().height(125.dp)) {
                                val maxVal = snaps.maxOf { maxOf(it.revenue, it.expenses) }.coerceAtLeast(1L).toFloat()
                                val groupW = size.width / snaps.size
                                val barW = (groupW * 0.28f).coerceAtMost(24f)
                                snaps.forEachIndexed { idx, s ->
                                    val xCenter = idx * groupW + groupW / 2f
                                    val revH = (s.revenue / maxVal) * size.height * 0.9f
                                    val expH = (s.expenses / maxVal) * size.height * 0.9f
                                    drawRect(color = Emerald500, topLeft = Offset(xCenter - barW - 2f, size.height - revH), size = Size(barW, revH))
                                    drawRect(color = Rose500, topLeft = Offset(xCenter + 2f, size.height - expH), size = Size(barW, expH))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatusBadge("REVENUE", Emerald400, Emerald950)
                                StatusBadge("EXPENSES", Rose400, Rose950)
                            }
                        }
                    }
                }
            }

            // EVENT P&L STATEMENTS & LEDGER
            1 -> {
                item {
                    BroadcastCard {
                        Text("LIFETIME TREASURY BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        Spacer(Modifier.height(8.dp))
                        FinanceLine("Gate Receipts", state.finances.gateRevenueTotal, true)
                        FinanceLine("PPV Distribution", state.finances.ppvRevenueTotal, true)
                        FinanceLine("Broadcast Rights", state.finances.broadcastRevenueTotal, true)
                        FinanceLine("Sponsorships", state.finances.sponsorRevenueTotal, true)
                        HorizontalDivider(color = Slate800, modifier = Modifier.padding(vertical = 6.dp))
                        FinanceLine("Fighter Purses & Bonuses", state.finances.purseExpenseTotal, false)
                        FinanceLine("Ops, Site Fees & Production", state.finances.opsExpenseTotal, false)
                    }
                }

                item { SectionHeader(title = "Event P&L Statements (${state.finances.eventSnapshots.size})") }
                items(state.finances.eventSnapshots.reversed()) { snap ->
                    val net = snap.revenue - snap.expenses
                    val margin = if (snap.revenue > 0L) (net * 100 / snap.revenue).toInt() else 0
                    BroadcastCard(borderColor = if (net >= 0L) Emerald400.copy(alpha = 0.45f) else Rose400.copy(alpha = 0.5f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.eventTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                Text("WK ${snap.week} • Margin $margin%", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                            StatusBadge(
                                text = (if (net >= 0) "+" else "") + DynastyEngine.formatMoneyShort(net),
                                color = if (net >= 0) Emerald400 else Rose400,
                                backgroundColor = Slate950
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        if (snap.gateRevenue > 0L || snap.purses > 0L) {
                            FinanceLine("Ticket Gate", snap.gateRevenue, true)
                            FinanceLine("PPV Revenue", snap.ppvRevenue, true)
                            FinanceLine("Broadcast Rights", snap.broadcastRevenue, true)
                            HorizontalDivider(color = Slate800, modifier = Modifier.padding(vertical = 4.dp))
                            FinanceLine("Fighter Purses", snap.purses, false)
                            FinanceLine("Fight Night Bonuses", snap.bonuses, false)
                            FinanceLine("Venue Site Fee", snap.siteFee, false)
                            FinanceLine("Production & Commission", snap.productionCost, false)
                        } else {
                            FinanceLine("Total Revenue", snap.revenue, true)
                            FinanceLine("Total Expenses", snap.expenses, false)
                        }
                    }
                }

                item { SectionHeader(title = "Recent Ledger Entries") }
                items(state.finances.transactions.take(12), key = { it.id }) { tx ->
                    val isRev = tx.type == TransactionType.REVENUE.name
                    BroadcastCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.label, style = MaterialTheme.typography.titleSmall, color = Slate50)
                                Text("WK ${tx.week} • ${tx.category}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            }
                            Text((if (isRev) "+" else "-") + DynastyEngine.formatMoneyShort(tx.amount), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (isRev) Emerald400 else Rose400)
                        }
                    }
                }
            }

            // RIVAL PROMOTIONS WATCHLIST
            2 -> {
                item {
                    SectionHeader(
                        title = "Rival Promotion Poaching Alerts",
                        subtitle = "Titan Cage FC, Iron Ring Boxing & Zenith Strike GP monitoring your market"
                    )
                }
                if (rivalBids.isEmpty()) {
                    item {
                        EmptyBroadcastState(Icons.Filled.Shield, "Roster Secured", "No competing syndicates are targeting free agents or expiring deals right now.")
                    }
                } else {
                    items(rivalBids, key = { it.id }) { bid ->
                        BroadcastCard(borderColor = Rose500.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusBadge(bid.urgencyLabel, if (bid.isFreeAgent) Amber400 else Rose400, Slate950)
                                        DisciplineBadge(bid.fighter.disciplineEnum)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(bid.fighter.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                                    Text(
                                        "${bid.rivalPromotion} offers ${DynastyEngine.formatMoneyShort(bid.offerPurse)} • OVR ${bid.fighter.overall} • Star ${bid.fighter.drawPower}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onCounterRivalBid(bid) },
                                    border = BorderStroke(1.dp, Emerald400),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("counter_bid_${bid.fighter.id}")
                                ) {
                                    Text("COUNTER\n${DynastyEngine.formatMoneyShort(bid.counterCost)}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // CORPORATE SPONSORSHIPS & MONTHLY RECURRING REVENUE
            3 -> sponsorshipSectionItems(
                state = state,
                onSignSponsor = onSignSponsor,
                onTerminateSponsor = onTerminateSponsor,
                onRunMonthlySettlement = onRunMonthlySettlement,
                onOpenTvNegotiation = { showTvDrawer = true },
                onTerminateTv = onTerminateTv
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showTvDrawer) {
        TvNegotiationDrawer(
            state = state,
            onDismiss = { showTvDrawer = false },
            onSignOffer = onSignTvOffer
        )
    }
}
