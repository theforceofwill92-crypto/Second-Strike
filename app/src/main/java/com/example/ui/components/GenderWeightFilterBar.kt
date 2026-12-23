package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun GenderTogglePill(
    selectedGender: String, // "ALL", "Men", "Women"
    includeAll: Boolean = true,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = if (includeAll) listOf("ALL", "Men", "Women") else listOf("Men", "Women")
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Slate900,
        border = BorderStroke(1.dp, Slate800),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEach { opt ->
                val selected = selectedGender == opt
                val accent = when (opt) {
                    "Women" -> Violet400
                    "Men" -> Sky400
                    else -> Emerald400
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) accent.copy(alpha = 0.22f) else Slate900)
                        .clickable { onSelect(opt) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("gender_pill_${opt.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = opt.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp
                        ),
                        color = if (selected) accent else Slate400,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun WeightClassDropdown(
    selectedWeight: String,
    weightClasses: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (selectedWeight == "ALL") Slate700 else Sky400),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Slate900,
                contentColor = if (selectedWeight == "ALL") Slate200 else Sky400
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("weight_class_dropdown_button")
        ) {
            Text(
                text = if (selectedWeight == "ALL") "All Weights" else selectedWeight,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select weight class", modifier = Modifier.size(18.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Slate900)
        ) {
            DropdownMenuItem(
                text = { Text("All Weights", color = if (selectedWeight == "ALL") Emerald400 else Slate200, fontWeight = FontWeight.Bold) },
                onClick = { expanded = false; onSelect("ALL") }
            )
            weightClasses.forEach { wc ->
                DropdownMenuItem(
                    text = { Text(wc, color = if (selectedWeight == wc) Sky400 else Slate200) },
                    onClick = { expanded = false; onSelect(wc) }
                )
            }
        }
    }
}
