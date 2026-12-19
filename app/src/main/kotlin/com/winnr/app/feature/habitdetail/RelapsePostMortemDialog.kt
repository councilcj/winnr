package com.winnr.app.feature.habitdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.winnr.app.core.database.HabitEntity
import com.winnr.app.core.designsystem.WinnrText
import com.winnr.app.domain.repository.PostMortem
import com.winnr.app.domain.repository.SlipResolution

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelapsePostMortemDialog(
    habit: HabitEntity,
    presetTriggers: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (SlipResolution, PostMortem?) -> Unit,
) {
    var resolution by remember { mutableStateOf(SlipResolution.FULL_RESET) }
    var trigger by remember { mutableStateOf<String?>(null) }
    var location by remember { mutableStateOf("") }
    var emotion by remember { mutableStateOf("") }
    var missedSigns by remember { mutableStateOf("") }
    var adjustment by remember { mutableStateOf("") }
    val shieldsLeft = habit.shieldsAvailable
    val triggers = (presetTriggers + habit.customTriggers).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log a slip") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "A slip is data, not a verdict. Your best streak and total clean days stay on record either way.",
                    style = WinnrText.Editorial.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                )

                ResolutionRow(
                    selected = resolution == SlipResolution.FULL_RESET,
                    title = "Full reset",
                    body = "Archive this streak and start the timer again from zero.",
                    enabled = true,
                    onClick = { resolution = SlipResolution.FULL_RESET },
                )
                ResolutionRow(
                    selected = resolution == SlipResolution.SPEND_SHIELD,
                    title = "Spend a Streak Shield ($shieldsLeft left)",
                    body = "Keep the streak. Today is marked as a Shielded Slip on your calendar so the record stays honest.",
                    enabled = shieldsLeft > 0,
                    onClick = { resolution = SlipResolution.SPEND_SHIELD },
                )

                Text("What happened? (optional)", style = MaterialTheme.typography.labelLarge)
                if (triggers.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        triggers.forEach { t ->
                            FilterChip(selected = trigger == t, onClick = { trigger = if (trigger == t) null else t }, label = { Text(t) })
                        }
                    }
                }
                OutlinedTextField(location, { location = it }, label = { Text("Where / context") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(emotion, { emotion = it }, label = { Text("What I was feeling before") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(missedSigns, { missedSigns = it }, label = { Text("Warning signs I missed") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                OutlinedTextField(adjustment, { adjustment = it }, label = { Text("One change for tomorrow") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
            }
        },
        confirmButton = {
            Button(onClick = {
                val any = listOf(trigger.orEmpty(), location, emotion, missedSigns, adjustment).any { it.isNotBlank() }
                onConfirm(
                    resolution,
                    if (any) PostMortem(trigger, location, emotion, missedSigns, adjustment) else null,
                )
            }) { Text(if (resolution == SlipResolution.FULL_RESET) "Reset and save" else "Use shield") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ResolutionRow(selected: Boolean, title: String, body: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RadioButton(selected = selected, onClick = onClick, enabled = enabled)
        Column(Modifier.padding(top = 10.dp)) {
            Text(
                title, style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            )
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
