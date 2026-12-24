package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DivisionRankingView
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.P4PRankingEntry
import com.example.domain.model.Contract
import com.example.domain.model.Division
import com.example.domain.model.Fighter
import com.example.domain.model.FighterStatus
import com.example.domain.model.RankingLedger
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
internal fun DivisionRankingsCard(
    view: DivisionRankingView,
    contracts: List<Contract>,
    rankingLedger: RankingLedger = RankingLedger(),
    scheduledBoutsCount: Int = -1,
    onBookMatch: () -> Unit = {},
    onInspectFighter: (String) -> Unit
) {
    val div = view.division
    val disc = div.disciplineEnum
    val accent = disciplineAccent(disc)

    BroadcastCard(
        borderColor = accent.copy(alpha = 0.45f),
        modifier = Modifier.testTag("division_card_${div.id}")
    ) {
        // Division Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                DisciplineBadge(disc)
                Column {
                    Text(
                        text = div.name.uppercase(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp),
                        color = Slate50,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${div.weightLimitLbs} lbs • ${disc.arenaType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                }
            }
            StatusBadge(
                text = "${view.contenders.size}/${view.maxSlots} RANKED",
                color = accent,
                backgroundColor = Slate950
            )
        }

        Spacer(Modifier.height(10.dp))

        // Champion Crown Row
        val champ = view.champion
        if (champ != null) {
            TitleHolderBanner(
                roleLabel = "CHAMPION",
                detailLabel = "${div.titleDefenses} Defenses",
                fighter = champ,
                contract = contracts.firstOrNull { it.fighterId == champ.id },
                isInterim = false,
                onClick = { onInspectFighter(champ.id) }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Rose950.copy(alpha = 0.55f))
                    .border(1.dp, Rose500.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text("VACANT WORLD TITLE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Rose400)
            }
        }

        // Interim Champion Row (when applicable)
        val interim = view.interimChampion
        if (interim != null) {
            Spacer(Modifier.height(8.dp))
            TitleHolderBanner(
                roleLabel = "INTERIM CHAMPION",
                detailLabel = "Unification Eligible",
                fighter = interim,
                contract = contracts.firstOrNull { it.fighterId == interim.id },
                isInterim = true,
                onClick = { onInspectFighter(interim.id) }
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("TOP 15 CONTENDERS", style = MaterialTheme.typography.labelSmall, color = Slate400)
            Text("TAP FIGHTER FOR DOSSIER", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate500)
        }
        Spacer(Modifier.height(6.dp))

        view.contenders.forEachIndexed { idx, contender ->
            RankedContenderRow(
                rank = idx + 1,
                fighter = contender,
                contract = contracts.firstOrNull { it.fighterId == contender.id },
                delta = rankingLedger.divRankDeltaByFighter[contender.id] ?: 0,
                isNew = contender.id in rankingLedger.divNewBadges,
                onClick = { onInspectFighter(contender.id) }
            )
            if (idx < view.contenders.lastIndex) {
                HorizontalDivider(color = Slate800.copy(alpha = 0.7f), thickness = 1.dp)
            }
        }

        if (view.contenders.size < view.maxSlots) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ranks #${view.contenders.size + 1}–#${view.maxSlots} open • Sign free agents to deepen this weight class.",
                style = MaterialTheme.typography.labelSmall,
                color = Slate500
            )
        }
        if (scheduledBoutsCount == 0) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Slate950.copy(alpha = 0.75f))
                    .border(1.dp, Amber400.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.EventBusy, contentDescription = null, tint = Amber400, modifier = Modifier.size(16.dp))
                    Text(
                        "No bouts scheduled for ${div.shortName} yet",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate200
                    )
                }
                TextButton(
                    onClick = onBookMatch,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("empty_div_book_${div.id}")
                ) {
                    Text("BOOK", color = Emerald400, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun TitleHolderBanner(
    roleLabel: String,
    detailLabel: String,
    fighter: Fighter,
    contract: Contract?,
    isInterim: Boolean,
    onClick: () -> Unit
) {
    val accent = if (isInterim) Sky400 else Amber400
    val bgStart = if (isInterim) Sky950.copy(alpha = 0.75f) else Amber950.copy(alpha = 0.75f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.horizontalGradient(listOf(bgStart, Slate950)))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .testTag("title_holder_${fighter.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FighterMonogramAvatar(fighter = fighter, sizeDp = 42)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isInterim) Icons.Filled.MilitaryTech else Icons.Filled.EmojiEvents,
                    contentDescription = roleLabel,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(roleLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                Text("• $detailLabel", style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1)
            }
            Text(
                text = fighter.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Slate50,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${fighter.record.display} • ${fighter.archetype}" +
                    (contract?.let { " • ${it.fightsRemaining}F left" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = Slate200.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = fighter.overall.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily, fontSize = 20.sp),
                color = accent
            )
            Text("OVR", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate500)
        }
    }
}

@Composable
private fun RankedContenderRow(
    rank: Int,
    fighter: Fighter,
    contract: Contract?,
    delta: Int = 0,
    isNew: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp)
            .testTag("ranked_row_${fighter.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "#$rank",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
            color = if (rank <= 3) Emerald400 else Slate400,
            modifier = Modifier.width(30.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = fighter.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Slate50,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                RankMovementBadge(delta = delta, isNew = isNew)
                if (fighter.statusEnum != FighterStatus.ACTIVE) {
                    StatusBadge(
                        text = if (fighter.statusEnum == FighterStatus.SUSPENDED) "SUSP" else "INJ",
                        color = Rose400,
                        backgroundColor = Rose950
                    )
                }
                if (contract != null && contract.fightsRemaining <= 1) {
                    StatusBadge(text = "EXP", color = Amber400, backgroundColor = Amber950)
                }
            }
            Text(
                text = "${fighter.record.display} • ${fighter.archetype} • Chin ${fighter.attributes.chin}",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = fighter.overall.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = Emerald400
            )
            Text(
                text = contract?.let { DynastyEngine.formatMoneyShort(it.showPurse) } ?: "-",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Slate500
            )
        }
    }
}

@Composable
internal fun P4PRankingsCard(
    entry: P4PRankingEntry,
    divisions: List<Division>,
    rankingLedger: RankingLedger = RankingLedger(),
    onInspectFighter: (String) -> Unit
) {
    val fighter = entry.fighter
    val divName = divisions.firstOrNull { it.id == fighter.divisionId }?.shortName ?: fighter.weightClass
    val isKing = entry.rank == 1
    val borderColor = when {
        isKing -> Amber400
        entry.rank <= 3 -> Emerald500.copy(alpha = 0.65f)
        else -> Slate800
    }
    val containerColor = if (isKing) Amber950.copy(alpha = 0.28f) else Slate900

    BroadcastCard(
        borderColor = borderColor,
        containerColor = containerColor,
        onClick = { onInspectFighter(fighter.id) },
        modifier = Modifier.testTag("p4p_card_${entry.rank}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isKing) Amber400 else if (entry.rank <= 3) Emerald950 else Slate850)
                    .border(1.dp, if (isKing) Amber400 else Slate700, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${entry.rank}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily, fontSize = 18.sp),
                    color = if (isKing) Slate950 else if (entry.rank <= 3) Emerald400 else Slate200
                )
            }
            FighterMonogramAvatar(fighter = fighter, sizeDp = 44)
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
                    when {
                        fighter.isChampion -> StatusBadge("CHAMP", Amber400, Amber950)
                        entry.isInterimChampion -> StatusBadge("INTERIM", Sky400, Sky950)
                    }
                    RankMovementBadge(
                        delta = rankingLedger.p4pDeltaByFighter[fighter.id] ?: 0,
                        isNew = fighter.id in rankingLedger.p4pNewBadges
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    DisciplineBadge(fighter.disciplineEnum)
                    Text("$divName • ${fighter.record.display}", style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1)
                }
                Text(
                    text = "${fighter.archetype} • Finish ${entry.finishRatePct}% • Streak ${if (fighter.streak > 0) "W${fighter.streak}" else "L${-fighter.streak}"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format("%.1f", entry.score),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                    color = if (isKing) Amber400 else Emerald400
                )
                Text("P4P IDX", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate500)
            }
        }
    }
}

@Composable
internal fun RankMovementBadge(delta: Int, isNew: Boolean) {
    when {
        isNew -> StatusBadge(text = "NEW", color = Slate950, backgroundColor = Amber400)
        delta > 0 -> StatusBadge(text = "▲ +$delta", color = Emerald400, backgroundColor = Emerald950)
        delta < 0 -> StatusBadge(text = "▼ $delta", color = Rose400, backgroundColor = Rose950)
    }
}
