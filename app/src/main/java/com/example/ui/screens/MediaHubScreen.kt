package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.MediaHubEngine
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun MediaHubScreen(
    state: GameState,
    onLikePost: (String) -> Unit,
    onSparkCallout: () -> Unit,
    onBoostRivalry: (String) -> Unit,
    onBookGrudgeMatch: (fighterAId: String, fighterBId: String) -> Unit
) {
    var section by remember { mutableIntStateOf(0) } // 0=Social Feed, 1=Hottest Rivalries, 2=Wire Headlines
    val topRivalries = remember(state.media.rivalries) { MediaHubEngine.topRivalries(state) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BroadcastCard(borderColor = Amber500.copy(alpha = 0.45f), containerColor = Slate850) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MEDIA & SOCIAL BUZZ HUB", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                        Text("Live callouts, fan sentiment & hottest feuds", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                    StatusBadge(state.media.trendingTopic, Amber400, Amber950)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile("Fan Sentiment", "${state.media.socialSentiment}%", Emerald400, modifier = Modifier.weight(1f))
                    KpiTile("PPV Mult", "x${String.format("%.2f", state.media.hypeMultiplier)}", Amber400, modifier = Modifier.weight(1f))
                    KpiTile("Top Feuds", "${topRivalries.size}", Rose400, modifier = Modifier.weight(0.75f))
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { BroadcastFilterChip("SOCIAL FEED (${state.media.socialFeed.size})", section == 0, Sky400) { section = 0 } }
                item { BroadcastFilterChip("RIVALRIES (${topRivalries.size})", section == 1, Rose400) { section = 1 } }
                item { BroadcastFilterChip("WIRE (${state.media.headlines.size})", section == 2, Amber400) { section = 2 } }
                item { BroadcastFilterChip("Q&A BANK (${com.example.domain.engine.PressQuestionBank.questionBankCount()})", section == 3, Emerald400) { section = 3 } }
            }
        }

        when (section) {
            0 -> {
                item {
                    Button(
                        onClick = onSparkCallout,
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("spark_callout_button")
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("SPARK FIGHTER CALLOUT THREAD", fontWeight = FontWeight.Bold)
                    }
                }
                items(state.media.socialFeed, key = { it.id }) { post ->
                    SocialBuzzCard(
                        post = post,
                        onLike = { onLikePost(post.id) },
                        onBookCallout = {
                            if (post.relatedFighterId != null && post.taggedFighterId != null) {
                                onBookGrudgeMatch(post.relatedFighterId, post.taggedFighterId)
                            }
                        }
                    )
                }
            }
            1 -> {
                item {
                    SectionHeader(title = "Hottest Rivalries (Top 5)", subtitle = "One-click booking sends both fighters to Matchmaking")
                }
                items(topRivalries, key = { it.id }) { riv ->
                    val a = state.roster.firstOrNull { it.id == riv.fighterAId }
                    val b = state.roster.firstOrNull { it.id == riv.fighterBId }
                    val disc = Discipline.entries.firstOrNull { it.name == riv.discipline } ?: Discipline.MMA
                    BroadcastCard(borderColor = Rose500.copy(alpha = 0.5f), containerColor = Slate900) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                DisciplineBadge(disc)
                                StatusBadge("HEAT ${riv.heat}%", Rose400, Rose950)
                            }
                            Text("${riv.heat}/100", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = Rose400)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("${a?.name ?: "Fighter A"} vs ${b?.name ?: "Fighter B"}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                        Text(riv.tagline, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
                        Spacer(Modifier.height(6.dp))
                        StatBarRow("Feud Heat", riv.heat, Rose400)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onBoostRivalry(riv.id) },
                                border = BorderStroke(1.dp, Amber400),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.85f).height(48.dp).testTag("promo_rivalry_${riv.id}")
                            ) {
                                Text("PROMO \$25K", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                            }
                            Button(
                                onClick = { onBookGrudgeMatch(riv.fighterAId, riv.fighterBId) },
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = Slate50),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.15f).height(48.dp).testTag("book_grudge_${riv.id}")
                            ) {
                                Icon(Icons.Filled.SportsMma, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("BOOK GRUDGE", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            2 -> {
                items(state.media.headlines.take(15), key = { it.id }) { hd ->
                    BroadcastCard(borderColor = Slate800, containerColor = Slate900) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(hd.category, Sky400, Sky950)
                            Text("WK ${hd.week}", style = MaterialTheme.typography.labelSmall, color = Slate500)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(hd.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                        Text(hd.body, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate400)
                    }
                }
            }
            3 -> {
                item {
                    SectionHeader(
                        title = "Post-Fight Press Q&A Bank (${com.example.domain.engine.PressQuestionBank.questionBankCount()} Context Prompts)",
                        subtitle = "Triggered dynamically by card finishes, injuries, kadoban, kettei-sen & teammate bonuses"
                    )
                }
                items(com.example.domain.engine.PressQuestionBank.all18Templates, key = { it.key }) { tpl ->
                    BroadcastCard(borderColor = Slate800, containerColor = Slate900) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge(tpl.disciplineTag, Emerald400, Emerald950)
                                StatusBadge(tpl.topicTag, Amber400, Amber950)
                            }
                            Text(tpl.outlet, fontSize = 10.sp, color = Slate500)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(tpl.promptBuilder("[Winner]", "[Opponent]", "Fight Night"), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate50)
                        Spacer(Modifier.height(4.dp))
                        Text("3 tones: Promoter Hype • Diplomatic / Safe • Brutal Honesty", fontSize = 10.sp, color = Sky400)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SocialBuzzCard(
    post: SocialPost,
    onLike: () -> Unit,
    onBookCallout: () -> Unit
) {
    val (catColor, catBg) = when (post.category) {
        "CALLOUT" -> Rose400 to Rose950
        "FINISH" -> Emerald400 to Emerald950
        "DECISION" -> Amber400 to Amber950
        "PED_TEST" -> Rose400 to Rose950
        "WEIGH_IN" -> Amber400 to Amber950
        else -> Sky400 to Sky950
    }
    BroadcastCard(borderColor = if (post.isCallout) Rose500.copy(alpha = 0.55f) else Slate800, containerColor = Slate900) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(catBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        post.displayName.take(2).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = catColor
                    )
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(post.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Slate50)
                        if (post.verified) Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = Sky400, modifier = Modifier.size(14.dp))
                    }
                    Text("${post.handle} • ${post.timestampLabel}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Slate500)
                }
            }
            StatusBadge(post.category.replace("_", " "), catColor, catBg)
        }
        Spacer(Modifier.height(8.dp))
        Text(post.body, style = MaterialTheme.typography.bodyMedium, color = Slate200)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onLike() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("like_post_${post.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (post.userLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Like post",
                        tint = if (post.userLiked) Rose400 else Slate400,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(DynastyEngine.formatCompact(post.likes.toLong()), style = MaterialTheme.typography.labelSmall, color = if (post.userLiked) Rose400 else Slate400)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Repeat, contentDescription = null, tint = Slate500, modifier = Modifier.size(16.dp))
                    Text(DynastyEngine.formatCompact(post.reposts.toLong()), style = MaterialTheme.typography.labelSmall, color = Slate400)
                }
            }
            if (post.isCallout && post.relatedFighterId != null && post.taggedFighterId != null) {
                TextButton(onClick = onBookCallout, modifier = Modifier.height(48.dp).testTag("callout_book_${post.id}")) {
                    Text("BOOK FIGHT", color = Rose400, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}
