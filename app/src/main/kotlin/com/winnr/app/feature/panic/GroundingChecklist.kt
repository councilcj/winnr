package com.winnr.app.feature.panic

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.WinnrText
import kotlinx.coroutines.delay

private data class GroundingStep(val count: Int, val sense: String, val prompt: String)

private val groundingSteps = listOf(
    GroundingStep(5, "see", "Name 5 things you can see"),
    GroundingStep(4, "feel", "Notice 4 things you can physically feel"),
    GroundingStep(3, "hear", "Listen for 3 sounds"),
    GroundingStep(2, "smell", "Find 2 things you can smell"),
    GroundingStep(1, "taste", "Notice 1 thing you can taste"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroundingChecklist(onStarted: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHaptics.current
    var step by remember { mutableIntStateOf(0) }
    val ticks = remember { mutableStateListOf(0, 0, 0, 0, 0) }
    var started by remember { mutableStateOf(false) }
    val finished = step >= groundingSteps.size

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Bring your attention back to the room. Tap once each time you notice something.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        val stepProgress: Float =
            if (finished) groundingSteps.size.toFloat() else step + ticks[step] / groundingSteps[step].count.toFloat()
        LinearWavyProgressIndicator(
            progress = { stepProgress / groundingSteps.size },
            modifier = Modifier.fillMaxWidth(),
        )

        if (finished) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("You are here.", style = MaterialTheme.typography.headlineMedium)
                    Text("Notice how your body feels now compared to a minute ago.", style = WinnrText.Editorial, textAlign = TextAlign.Center)
                    TextButton(onClick = { step = 0; for (i in ticks.indices) ticks[i] = 0 }) { Text("Go again") }
                }
            }
        } else {
            val current = groundingSteps[step]
            Text(current.prompt, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(current.count) { i ->
                    val done = i < ticks[step]
                    FilledIconToggleButton(
                        checked = done,
                        onCheckedChange = {
                            if (!started) { started = true; onStarted() }
                            if (it && i == ticks[step]) {
                                ticks[step] = ticks[step] + 1
                                haptics?.tick()
                            }
                        },
                        modifier = Modifier.size(64.dp),
                    ) {
                        if (done) Icon(Icons.Rounded.Check, contentDescription = "Noticed") else Text("${i + 1}", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            LaunchedEffect(step, ticks[step]) {
                if (ticks[step] >= current.count) {
                    delay(450)
                    step++
                }
            }
            Text("Step ${step + 1} of ${groundingSteps.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(24.dp))
    }
}
