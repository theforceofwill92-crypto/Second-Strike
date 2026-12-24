package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import com.example.ui.viewmodel.DynastyTab

@Composable
internal fun CommissionerQuickActionMenu(
    onAdvanceWeek: () -> Unit,
    onOpenFighterLab: () -> Unit,
    onOpenCoPromoSummit: () -> Unit,
    onSelectTab: (DynastyTab) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("quick_action_menu_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Apps,
                contentDescription = "Quick actions menu",
                tint = Slate200,
                modifier = Modifier.size(22.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Slate900
        ) {
            DropdownMenuItem(
                text = { Text("Advance Week", color = Emerald400) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Emerald400) },
                onClick = { expanded = false; onAdvanceWeek() },
                modifier = Modifier.testTag("quick_advance_week")
            )
            DropdownMenuItem(
                text = { Text("Open Fighter Lab", color = Violet400) },
                leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = Violet400) },
                onClick = { expanded = false; onOpenFighterLab() },
                modifier = Modifier.testTag("quick_fighter_lab")
            )
            DropdownMenuItem(
                text = { Text("Co-Promo Summit", color = Amber400) },
                leadingIcon = { Icon(Icons.Filled.Handshake, contentDescription = null, tint = Amber400) },
                onClick = { expanded = false; onOpenCoPromoSummit() },
                modifier = Modifier.testTag("quick_copromo_summit")
            )
            HorizontalDivider(color = Slate800)
            DropdownMenuItem(
                text = { Text("Grand Prix Brackets", color = Amber400) },
                leadingIcon = { Icon(Icons.Filled.AccountTree, contentDescription = null, tint = Amber400) },
                onClick = { expanded = false; onSelectTab(DynastyTab.TOURNAMENTS) },
                modifier = Modifier.testTag("quick_tournaments")
            )
            DropdownMenuItem(
                text = { Text("Facilities & Staff", color = Emerald400) },
                leadingIcon = { Icon(Icons.Filled.Business, contentDescription = null, tint = Emerald400) },
                onClick = { expanded = false; onSelectTab(DynastyTab.INSTITUTE) },
                modifier = Modifier.testTag("quick_institute")
            )
            DropdownMenuItem(
                text = { Text("Media Hub", color = Rose400) },
                leadingIcon = { Icon(Icons.Filled.Forum, contentDescription = null, tint = Rose400) },
                onClick = { expanded = false; onSelectTab(DynastyTab.MEDIA) }
            )
            DropdownMenuItem(
                text = { Text("Feeder Series", color = Sky400) },
                leadingIcon = { Icon(Icons.Filled.Radar, contentDescription = null, tint = Sky400) },
                onClick = { expanded = false; onSelectTab(DynastyTab.FEEDER) }
            )
            DropdownMenuItem(
                text = { Text("Finance & Broadcast", color = Slate200) },
                leadingIcon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = Slate400) },
                onClick = { expanded = false; onSelectTab(DynastyTab.FINANCE) }
            )
            DropdownMenuItem(
                text = { Text("Legacy Archives", color = Slate200) },
                leadingIcon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Amber400) },
                onClick = { expanded = false; onSelectTab(DynastyTab.LEGACY) }
            )
        }
    }
}
