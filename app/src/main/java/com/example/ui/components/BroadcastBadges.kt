package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.Discipline
import com.example.domain.model.Fighter
import com.example.domain.model.FighterStatus
import com.example.ui.theme.*

fun disciplineAccent(discipline: Discipline): Color = when (discipline) {
    Discipline.MMA -> Rose400
    Discipline.BOXING -> Sky400
    Discipline.KICKBOXING -> Amber400
    Discipline.GRAPPLING -> Emerald400
    Discipline.WRESTLING -> Violet400
    Discipline.BARE_KNUCKLE -> Orange400
    Discipline.SUMO -> Cyan400
    Discipline.COMBAT_SAMBO -> Teal400
}

fun disciplineContainer(discipline: Discipline): Color = when (discipline) {
    Discipline.MMA -> Rose950
    Discipline.BOXING -> Sky950
    Discipline.KICKBOXING -> Amber950
    Discipline.GRAPPLING -> Emerald950
    Discipline.WRESTLING -> Violet950
    Discipline.BARE_KNUCKLE -> Orange950
    Discipline.SUMO -> Cyan950
    Discipline.COMBAT_SAMBO -> Teal950
}

@DrawableRes
fun disciplineBannerRes(discipline: Discipline): Int = when (discipline) {
    Discipline.MMA -> R.drawable.img_arena_mma
    Discipline.BOXING -> R.drawable.img_arena_boxing
    Discipline.KICKBOXING -> R.drawable.img_arena_boxing
    Discipline.GRAPPLING -> R.drawable.img_belt_gold
    Discipline.WRESTLING -> R.drawable.img_belt_gold
    Discipline.BARE_KNUCKLE -> R.drawable.img_arena_boxing
    Discipline.SUMO -> R.drawable.img_belt_gold
    Discipline.COMBAT_SAMBO -> R.drawable.img_arena_mma
}

@Composable
fun DisciplineBadge(
    discipline: Discipline,
    modifier: Modifier = Modifier
) {
    val fg = disciplineAccent(discipline)
    val bg = disciplineContainer(discipline)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = discipline.shortCode,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun FighterStatusBadge(fighter: Fighter) {
    val (fg, bg, label) = when {
        fighter.isChampion -> Triple(Amber400, Amber950, "CHAMP")
        fighter.statusEnum == FighterStatus.SUSPENDED -> Triple(Rose400, Rose950, "SUSP ${fighter.recoveryWeeks}W")
        fighter.statusEnum == FighterStatus.INJURED -> Triple(Rose400, Rose950, "INJ ${fighter.recoveryWeeks}W")
        fighter.statusEnum == FighterStatus.FREE_AGENT -> Triple(Sky400, Sky950, "FREE AGENT")
        fighter.ranking > 0 -> Triple(Emerald400, Emerald950, "#${fighter.ranking}")
        else -> Triple(Emerald400, Emerald950, "ACTIVE")
    }
    StatusBadge(text = label, color = fg, backgroundColor = bg)
}

@Composable
fun FighterMonogramAvatar(
    fighter: Fighter,
    sizeDp: Int = 44
) {
    val accent = disciplineAccent(fighter.disciplineEnum)
    val bg = disciplineContainer(fighter.disciplineEnum)
    val initials = fighter.name.split(" ")
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), bg)
                )
            )
            .border(
                width = if (fighter.isChampion) 2.dp else 1.dp,
                color = if (fighter.isChampion) Amber400 else accent.copy(alpha = 0.6f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = DisplayFontFamily,
                fontSize = (sizeDp * 0.42f).sp,
                fontWeight = FontWeight.Bold
            ),
            color = Slate50
        )
    }
}

@Composable
fun BroadcastFilterChip(
    label: String,
    selected: Boolean,
    accent: Color = Emerald400,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else Slate900,
        border = BorderStroke(1.dp, if (selected) accent else Slate800)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) accent else Slate400,
                maxLines = 1
            )
        }
    }
}
