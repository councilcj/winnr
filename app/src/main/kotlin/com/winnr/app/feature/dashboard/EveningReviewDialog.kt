package com.winnr.app.feature.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.winnr.app.core.designsystem.WinnrText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EveningReviewDialog(
    habitName: String,
    onDismiss: () -> Unit,
    onSubmit: (difficulty: Int, nearMisses: Int, winNote: String?) -> Unit,
) {
    var difficulty by remember { mutableIntStateOf(3) }
    var nearMisses by remember { mutableIntStateOf(0) }
    var win by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Evening review") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("$habitName pledge complete. How did it go?", style = MaterialTheme.typography.bodyMedium)
                Text("How hard was it? (1 easy \u2013 5 brutal)", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    (1..5).forEach { i ->
                        SegmentedButton(
                            selected = difficulty == i,
                            onClick = { difficulty = i },
                            shape = SegmentedButtonDefaults.itemShape(index = i - 1, count = 5),
                        ) { Text("$i") }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Near-misses", style = MaterialTheme.typography.labelLarge)
                        Text("Urges you resisted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { nearMisses = (nearMisses - 1).coerceAtLeast(0) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Fewer")
                    }
                    Text("$nearMisses", style = WinnrText.StatValue)
                    IconButton(onClick = { nearMisses = (nearMisses + 1).coerceAtMost(20) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "More")
                    }
                }
                OutlinedTextField(
                    value = win, onValueChange = { win = it }, label = { Text("One win from today") },
                    modifier = Modifier.fillMaxWidth(), maxLines = 3,
                )
            }
        },
        confirmButton = { Button(onClick = { onSubmit(difficulty, nearMisses, win.ifBlank { null }) }) { Text("Close pledge") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Later") } },
    )
}
