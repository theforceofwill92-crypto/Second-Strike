package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.FastForwardPauseSummary
import com.example.domain.engine.FastForwardPauseType
import com.example.ui.theme.*

@Composable
fun FastForwardAlertDialog(
    summary: FastForwardPauseSummary,
    onAction: () -> Unit,
    onDismiss: () -> Unit
) {
    val (accent, icon) = when (summary.type) {
        FastForwardPauseType.CRISIS -> Rose400 to Icons.Filled.Warning
        FastForwardPauseType.INJURY -> Rose400 to Icons.Filled.MedicalServices
        FastForwardPauseType.CONTRACT -> Amber400 to Icons.Filled.AssignmentLate
        FastForwardPauseType.WEIGH_IN -> Emerald400 to Icons.Filled.MonitorWeight
        FastForwardPauseType.YEAR_ROLLOVER -> Sky400 to Icons.Filled.AutoAwesome
        FastForwardPauseType.EVENT_ARRIVED -> Emerald400 to Icons.Filled.EventAvailable
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        titleContentColor = Slate50,
        textContentColor = Slate200,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(icon, contentDescription = summary.type.label, tint = accent, modifier = Modifier.size(28.dp))
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBadge(summary.type.label, Slate950, accent)
                Text(summary.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Slate50)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(summary.detail, style = MaterialTheme.typography.bodyMedium, color = Slate200)
                if (summary.daysAdvanced > 0 || summary.weeksAdvanced > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, Slate800),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Sim paused after +${summary.daysAdvanced} day(s) (${summary.weeksAdvanced} wk)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Slate950),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("ff_alert_action_button")
            ) {
                Text(summary.actionLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("ff_alert_dismiss_button")
            ) {
                Text("DISMISS", color = Slate400, fontWeight = FontWeight.Bold)
            }
        }
    )
}
