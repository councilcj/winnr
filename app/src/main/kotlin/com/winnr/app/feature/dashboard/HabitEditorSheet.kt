package com.winnr.app.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.winnr.app.core.database.HabitEntity
import com.winnr.app.core.database.HabitPresetEntity
import com.winnr.app.core.designsystem.HeroShape
import com.winnr.app.domain.repository.HabitDraft

private val AccentChoices = listOf(
    0xFF5BE3A4, 0xFF6CB6FF, 0xFFFF8A65, 0xFFC2A8FF, 0xFFFFC857, 0xFF7FD6E0, 0xFFE8A8C8, 0xFFB0B7C3,
).map { it.toInt() }

private fun String.toMoney(): Double = replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    editor: EditorState,
    existing: HabitEntity?,
    presets: List<HabitPresetEntity>,
    onSave: (HabitDraft) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val startPreset = presets.firstOrNull { it.presetKey == (existing?.presetKey ?: editor.presetKey) }
        ?: presets.firstOrNull { it.presetKey == "CUSTOM" }

    var presetKey by remember(editor) { mutableStateOf(existing?.presetKey ?: startPreset?.presetKey ?: "CUSTOM") }
    var name by remember(editor) { mutableStateOf(existing?.name ?: startPreset?.name.orEmpty().takeIf { startPreset?.presetKey != "CUSTOM" }.orEmpty()) }
    var icon by remember(editor) { mutableStateOf(existing?.iconSymbol ?: startPreset?.iconSymbol ?: "\u2B50") }
    var why by remember(editor) { mutableStateOf(existing?.whyStatement.orEmpty()) }
    var regret by remember(editor) { mutableStateOf(existing?.regretStatement.orEmpty()) }
    var currency by remember(editor) { mutableStateOf(existing?.currencySymbol ?: "$") }
    var cost by remember(editor) { mutableStateOf((existing?.dailyCost ?: startPreset?.defaultDailyCost ?: 0.0).let { if (it == 0.0) "" else it.toString() }) }
    var minutes by remember(editor) { mutableStateOf((existing?.dailyMinutesWasted ?: startPreset?.defaultDailyMinutes ?: 0).let { if (it == 0) "" else it.toString() }) }
    var startedDays by remember(editor) { mutableStateOf("0") }
    var shapeKey by remember(editor) { mutableStateOf(existing?.shapeKey ?: startPreset?.shapeKey ?: HeroShape.SQUIRCLE.name) }
    var accent by remember(editor) { mutableIntStateOf(existing?.accentArgb ?: startPreset?.accentArgb ?: AccentChoices.first()) }
    var rewardName by remember(editor) { mutableStateOf(existing?.rewardName.orEmpty()) }
    var rewardCost by remember(editor) { mutableStateOf(existing?.rewardCost?.toString().orEmpty()) }
    var supportName by remember(editor) { mutableStateOf(existing?.supportContactName.orEmpty()) }
    var supportPhone by remember(editor) { mutableStateOf(existing?.supportContactPhone.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun applyPreset(p: HabitPresetEntity) {
        presetKey = p.presetKey
        name = if (p.presetKey == "CUSTOM") "" else p.name
        icon = p.iconSymbol
        cost = if (p.defaultDailyCost == 0.0) "" else p.defaultDailyCost.toString()
        minutes = if (p.defaultDailyMinutes == 0) "" else p.defaultDailyMinutes.toString()
        shapeKey = p.shapeKey
        accent = p.accentArgb
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (existing == null) "New habit" else "Edit habit", style = MaterialTheme.typography.headlineSmall)

            if (existing == null) {
                Text("Start from a template", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets, key = { it.presetKey }) { p ->
                        FilterChip(
                            selected = presetKey == p.presetKey,
                            onClick = { applyPreset(p) },
                            label = { Text("${p.iconSymbol} ${p.name}") },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = icon, onValueChange = { icon = it.take(4) }, label = { Text("Icon") },
                    singleLine = true, modifier = Modifier.width(88.dp),
                )
                OutlinedTextField(
                    value = name, onValueChange = { name = it }, label = { Text("Name") },
                    singleLine = true, modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = why, onValueChange = { why = it }, label = { Text("Why I'm quitting") },
                modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4,
            )
            OutlinedTextField(
                value = regret, onValueChange = { regret = it },
                label = { Text("How I feel after a relapse (for Panic Mode)") },
                modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = currency, onValueChange = { currency = it.take(3) }, label = { Text("Currency") },
                    singleLine = true, modifier = Modifier.width(96.dp),
                )
                OutlinedTextField(
                    value = cost, onValueChange = { cost = it }, label = { Text("Spent per day") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = minutes, onValueChange = { minutes = it.filter(Char::isDigit) }, label = { Text("Minutes lost per day") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                if (existing == null) {
                    OutlinedTextField(
                        value = startedDays, onValueChange = { startedDays = it.filter(Char::isDigit).take(5) },
                        label = { Text("Already clean (days)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text("Card shape", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroShape.entries.forEach { s ->
                    FilterChip(selected = shapeKey == s.name, onClick = { shapeKey = s.name }, label = { Text(s.label) })
                }
            }
            Text("Accent colour", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccentChoices.forEach { argb ->
                    Box(
                        Modifier.size(34.dp).background(Color(argb), CircleShape)
                            .then(if (accent == argb) Modifier.border(BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface), CircleShape) else Modifier)
                            .clickable { accent = argb },
                    )
                }
            }

            Text("Savings goal (optional)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = rewardName, onValueChange = { rewardName = it }, label = { Text("Reward") },
                    singleLine = true, modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = rewardCost, onValueChange = { rewardCost = it }, label = { Text("Cost") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(110.dp),
                )
            }

            Text("Accountability partner (optional)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = supportName, onValueChange = { supportName = it }, label = { Text("Name") },
                    singleLine = true, modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = supportPhone, onValueChange = { supportPhone = it }, label = { Text("Phone") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                if (existing != null) {
                    TextButton(onClick = { confirmDelete = true }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text("Delete")
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSave(
                            HabitDraft(
                                id = existing?.id, name = name, presetKey = presetKey, iconSymbol = icon.ifBlank { "\u2B50" },
                                shapeKey = shapeKey, accentArgb = accent, whyStatement = why, regretStatement = regret,
                                currencySymbol = currency, dailyCost = cost.toMoney(), dailyMinutesWasted = minutes.toIntOrNull() ?: 0,
                                startedDaysAgo = startedDays.toIntOrNull() ?: 0,
                                rewardName = rewardName.ifBlank { null }, rewardCost = rewardCost.toMoney().takeIf { it > 0 },
                                supportContactName = supportName.ifBlank { null }, supportContactPhone = supportPhone.ifBlank { null },
                                customTriggers = existing?.customTriggers.orEmpty(),
                            )
                        )
                    },
                ) { Text("Save") }
            }
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${existing.name}?") },
            text = { Text("This permanently deletes the habit and its history from this device.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(existing.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
        )
    }
}
