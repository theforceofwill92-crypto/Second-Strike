package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DynastyEngine
import com.example.domain.engine.InstituteDepartment
import com.example.domain.engine.PerformanceInstituteEngine
import com.example.domain.model.GameState
import com.example.ui.components.BroadcastCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun PerformanceInstituteScreen(
    state: GameState,
    onUpgradeDepartment: (InstituteDepartment) -> Unit
) {
    val inst = state.performanceInstitute
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Slate950),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BroadcastCard(borderColor = Emerald500.copy(alpha = 0.5f), containerColor = Slate850) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PERFORMANCE INSTITUTE", style = MaterialTheme.typography.headlineSmall, color = Slate50)
                        Text(
                            "Facilities & Staff • Upgrade departments from Level 1 to Level 5",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                    StatusBadge("LV ${inst.totalLevel}/20", Emerald400, Emerald950)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile("Cash", DynastyEngine.formatMoneyShort(state.finances.cashBalance), Emerald400, modifier = Modifier.weight(1f))
                    KpiTile("PPV Mult", "${(PerformanceInstituteEngine.ppvBuyrateMultiplier(inst) * 100).toInt()}%", Amber400, modifier = Modifier.weight(1f))
                    KpiTile("Cut Shield", "-${inst.nutritionLabLevel * 5}%", Sky400, modifier = Modifier.weight(1f))
                }
            }
        }

        items(InstituteDepartment.entries) { dept ->
            val level = PerformanceInstituteEngine.levelOf(inst, dept)
            val cost = PerformanceInstituteEngine.upgradeCostForNextLevel(level)
            val canAfford = cost != null && state.finances.cashBalance >= cost
            val (icon, accent, container) = when (dept) {
                InstituteDepartment.NUTRITION -> Triple(Icons.Filled.LocalDining, Sky400, Sky950)
                InstituteDepartment.REHAB -> Triple(Icons.Filled.MedicalServices, Emerald400, Emerald950)
                InstituteDepartment.ANTI_DOPING -> Triple(Icons.Filled.VerifiedUser, Violet400, Violet950)
                InstituteDepartment.PRODUCTION -> Triple(Icons.Filled.LiveTv, Amber400, Amber950)
            }

            BroadcastCard(borderColor = accent.copy(alpha = 0.45f), containerColor = Slate900) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = container,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                        Column {
                            Text(dept.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
                            Text("LEVEL $level / ${PerformanceInstituteEngine.MAX_LEVEL}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                        }
                    }
                    StatusBadge(if (level >= 5) "MAX" else "LV $level", accent, container)
                }

                Spacer(Modifier.height(8.dp))
                Text(dept.tagline, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = Slate200)
                Spacer(Modifier.height(8.dp))

                // Level 1..5 Tier Progress Pips
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..PerformanceInstituteEngine.MAX_LEVEL) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (i <= level) accent else Slate800)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "Active: ${PerformanceInstituteEngine.activeEffectLabel(inst, dept)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Emerald400
                )
                Text(
                    PerformanceInstituteEngine.nextEffectPreview(level, dept),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400
                )

                Spacer(Modifier.height(10.dp))
                if (cost != null) {
                    Button(
                        onClick = { onUpgradeDepartment(dept) },
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) accent else Slate800,
                            contentColor = if (canAfford) Slate950 else Slate400
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upgrade_dept_${dept.name.lowercase()}")
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "UPGRADE TO LV ${level + 1} (${DynastyEngine.formatMoneyShort(cost)})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Emerald950,
                        border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Emerald400, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WORLD-CLASS MAXIMUM TIER", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Emerald400)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}
