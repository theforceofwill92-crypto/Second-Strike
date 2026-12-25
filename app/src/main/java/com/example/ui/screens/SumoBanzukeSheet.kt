package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.BanzukeRung
import com.example.domain.engine.SumoBanzukeEngine
import com.example.domain.model.*
import com.example.ui.components.BroadcastCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

/**
 * Split East / West Grand Sumo Banzuke Sheet.
 * Ordered top-to-bottom: Yokozuna -> Ozeki -> Sekiwake -> Komusubi -> Maegashira 1..12.
 */
@Composable
internal fun SumoBanzukeSheet(
    roster: List<Fighter>,
    onInspectFighter: (String) -> Unit
) {
    val rungs = remember(roster) { SumoBanzukeEngine.buildBanzukeLadder(roster) }
    val activeCount = remember(roster) {
        roster.count { it.disciplineEnum == Discipline.SUMO && it.statusEnum != FighterStatus.RETIRED }
    }

    BroadcastCard(
        borderColor = Cyan400.copy(alpha = 0.65f),
        modifier = Modifier.testTag("sumo_banzuke_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "GRAND SUMO BANZUKE",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 19.sp),
                    color = Amber400
                )
                Text(
                    "East / West Ladder • Kachi-Koshi (8+) Promotes • Ozeki Kadoban Rule",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400
                )
            }
            StatusBadge("$activeCount RIKISHI", Cyan400, Cyan950)
        }

        Spacer(Modifier.height(10.dp))

        // Column Headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Slate950)
                .border(1.dp, Slate800, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "EAST (HIGASHI)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = Rose400,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f)
            )
            Text(
                "RANK",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = Amber400,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(68.dp)
            )
            Text(
                "WEST (NISHI)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = Sky400,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            rungs.forEach { rung ->
                BanzukeRungRow(rung = rung, onInspectFighter = onInspectFighter)
            }
        }
    }
}

@Composable
private fun BanzukeRungRow(
    rung: BanzukeRung,
    onInspectFighter: (String) -> Unit
) {
    val isSanyaku = rung.tier != SumoRankTier.MAEGASHIRA
    val rankAccent = when (rung.tier) {
        SumoRankTier.YOKOZUNA -> Amber400
        SumoRankTier.OZEKI -> Emerald400
        SumoRankTier.SEKIWAKE -> Cyan400
        SumoRankTier.KOMUSUBI -> Violet400
        SumoRankTier.MAEGASHIRA -> Slate400
    }
    val rankCode = if (rung.number != null) "M${rung.number}" else rung.tier.label.uppercase()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        BanzukeSideCell(
            fighter = rung.east,
            alignEnd = false,
            isSanyaku = isSanyaku,
            sideAccent = Rose400,
            onInspect = onInspectFighter,
            modifier = Modifier.weight(1f)
        )

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isSanyaku) Slate850 else Slate950,
            border = BorderStroke(1.dp, rankAccent.copy(alpha = if (isSanyaku) 0.7f else 0.35f)),
            modifier = Modifier.width(68.dp).heightIn(min = 50.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 3.dp, vertical = 6.dp)) {
                Text(
                    text = rankCode,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (rung.tier == SumoRankTier.MAEGASHIRA) 11.sp else 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = MonoFontFamily
                    ),
                    color = rankAccent,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }

        BanzukeSideCell(
            fighter = rung.west,
            alignEnd = true,
            isSanyaku = isSanyaku,
            sideAccent = Sky400,
            onInspect = onInspectFighter,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BanzukeSideCell(
    fighter: Fighter?,
    alignEnd: Boolean,
    isSanyaku: Boolean,
    sideAccent: androidx.compose.ui.graphics.Color,
    onInspect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rank = fighter?.sumoRank
    val borderCol = when {
        rank?.retirementReviewWarning == true -> Rose500
        rank?.kadoban == true -> Amber400
        fighter != null && isSanyaku -> sideAccent.copy(alpha = 0.55f)
        fighter != null -> Slate700
        else -> Slate800.copy(alpha = 0.6f)
    }
    Column(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (fighter != null) Slate900 else Slate950.copy(alpha = 0.45f))
            .border(1.dp, borderCol, RoundedCornerShape(8.dp))
            .then(
                if (fighter != null) {
                    Modifier.clickable { onInspect(fighter.id) }.testTag("banzuke_fighter_${fighter.id}")
                } else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.Center
    ) {
        if (fighter == null) {
            Text(
                "— Vacant —",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Slate500,
                maxLines = 1
            )
        } else {
            Text(
                text = fighter.name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = Slate50,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${fighter.record.display} • OVR ${fighter.overall} • ${if (fighter.bodyWeightLbs > 0) "${fighter.bodyWeightLbs}lb" else "OW"}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = MonoFontFamily),
                color = Slate400,
                maxLines = 1
            )
            if (rank?.retirementReviewWarning == true) {
                Spacer(Modifier.height(2.dp))
                StatusBadge("RET. REVIEW", Rose400, Rose950)
            } else if (rank?.kadoban == true) {
                Spacer(Modifier.height(2.dp))
                StatusBadge("KADOBAN", Amber400, Amber950)
            }
        }
    }
}
