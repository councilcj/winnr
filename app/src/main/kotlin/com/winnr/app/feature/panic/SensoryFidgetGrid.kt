package com.winnr.app.feature.panic

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.WinnrMotion
import com.winnr.app.core.designsystem.WinnrText
import kotlinx.coroutines.delay

private const val COLS = 6
private const val ROWS = 8

@Composable
fun SensoryFidgetGrid(onStarted: () -> Unit, onPop: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHaptics.current
    val popped = remember { mutableStateListOf<Boolean>().apply { repeat(COLS * ROWS) { add(false) } } }
    var total by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }

    val allPopped = popped.all { it }
    LaunchedEffect(allPopped) {
        if (allPopped) {
            delay(500)
            for (i in popped.indices) popped[i] = false
        }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Pop them all. Give your hands something to do.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$total", style = WinnrText.StatValue)
        }
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            for (r in 0 until ROWS) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until COLS) {
                        val index = r * COLS + c
                        Bubble(
                            popped = popped[index],
                            onPop = {
                                if (!started) { started = true; onStarted() }
                                popped[index] = true
                                total++
                                haptics?.bubblePop()
                                onPop()
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
        FilledTonalButton(
            onClick = { for (i in popped.indices) popped[i] = false },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Reset bubbles") }
    }
}

@Composable
private fun Bubble(popped: Boolean, onPop: () -> Unit, modifier: Modifier) {
    val scale by animateFloatAsState(if (popped) 0.58f else 1f, WinnrMotion.bouncy(), label = "bubbleScale")
    val corner by animateFloatAsState(if (popped) 18f else 50f, WinnrMotion.bouncy(), label = "bubbleCorner")
    val color by animateColorAsState(
        if (popped) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer,
        label = "bubbleColor",
    )
    val currentPopped by rememberUpdatedState(popped)
    val currentOnPop by rememberUpdatedState(onPop)
    Box(
        modifier
            .padding(3.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(color, RoundedCornerShape(corner.coerceIn(0f, 50f).toInt()))
            .pointerInput(Unit) {
                detectTapGestures(onPress = { if (!currentPopped) currentOnPop() })
            },
    )
}
