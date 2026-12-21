package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.CardFinancialProjection
import com.example.domain.engine.DynastyEngine
import com.example.ui.components.BroadcastCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
internal fun EventProjectionCard(
    projection: CardFinancialProjection,
    isMixedRules: Boolean
) {
    val hypeFraction by animateFloatAsState(
        targetValue = (projection.projectedHype / 100f).coerceIn(0f, 1f),
        label = "proj_hype"
    )
    val chemFraction by animateFloatAsState(
        targetValue = (projection.cardChemistry / 100f).coerceIn(0f, 1f),
        label = "proj_chem"
    )
    val chemColor = when {
        projection.cardChemistry >= 85 -> Amber400
        projection.cardChemistry >= 72 -> Emerald400
        projection.cardChemistry >= 55 -> Sky400
        else -> Rose400
    }
    val profitColor = if (projection.projectedNetProfit >= 0L) Emerald400 else Rose400

    BroadcastCard(
        borderColor = chemColor.copy(alpha = 0.45f),
        containerColor = Slate850,
        modifier = Modifier.testTag("projection_calculator_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("PROJECTED FINANCIALS & HYPE", style = MaterialTheme.typography.labelSmall, color = chemColor)
                Text(
                    "Live calculator • rankings, rivalries & styles",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Slate400
                )
            }
            StatusBadge(projection.chemistryGrade, chemColor, Slate950)
        }

        Spacer(Modifier.height(10.dp))

        // Dual Animated Gauges: Hype & Card Chemistry
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProjectionGauge("PROJECTED HYPE", projection.projectedHype, hypeFraction, Amber400, Modifier.weight(1f))
            ProjectionGauge("CARD CHEMISTRY", projection.cardChemistry, chemFraction, chemColor, Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))

        // Driver Breakdown Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { StatusBadge("RANK +${projection.rankingScore}", Sky400, Slate950) }
            item { StatusBadge("RIVALRY HEAT ${projection.rivalryScore}", Rose400, Slate950) }
            item { StatusBadge("STYLES +${projection.styleScore}", Emerald400, Slate950) }
            if (isMixedRules || projection.mixedRulesBonus > 0) {
                item { StatusBadge("MIXED +${projection.mixedRulesBonus}", Amber400, Slate950) }
            }
            if (projection.isCoPromoted) {
                item {
                    StatusBadge(
                        "CO-PROMO +${projection.coPromoBuyrateBonusPct}% PPV (${projection.ppvSplitPct}/${100 - projection.ppvSplitPct})",
                        Violet400,
                        Violet950
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Revenue Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiTile(
                "Gate (${projection.attendancePct}%)",
                DynastyEngine.formatMoneyShort(projection.ticketGate),
                Emerald400,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                "PPV (${DynastyEngine.formatCompact(projection.ppvBuys)})",
                DynastyEngine.formatMoneyShort(projection.ppvRevenue),
                Amber400,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                "Broadcast",
                DynastyEngine.formatMoneyShort(projection.broadcastRevenue),
                Sky400,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        // Cost & Profit Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiTile(
                "Purses",
                DynastyEngine.formatMoneyShort(projection.estimatedPurses),
                Rose400,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                "Site Fee",
                DynastyEngine.formatMoneyShort(projection.siteFee),
                Rose400,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                "Est. Profit",
                DynastyEngine.formatMoneyShort(projection.projectedNetProfit),
                profitColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ProjectionGauge(
    label: String,
    value: Int,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate400)
            Text(
                "$value%",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = color
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Slate950)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}
