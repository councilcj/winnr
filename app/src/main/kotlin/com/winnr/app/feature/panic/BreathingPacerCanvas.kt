package com.winnr.app.feature.panic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.winnr.app.core.designsystem.BreathPhase
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.WinnrText
import com.winnr.app.core.designsystem.pressScale
import com.winnr.app.core.designsystem.rememberPressMorphShape
import com.winnr.app.core.designsystem.tabular
import com.winnr.app.core.designsystem.toFittedPath
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil

enum class BreathProtocol(val label: String, val blurb: String) {
    SIGH("Physiological Sigh", "Two quick inhales, one long exhale. The fastest way to settle your nervous system."),
    BOX("Box Breathing", "Four equal sides: in, hold, out, hold."),
    CALM_478("4-7-8 Calm", "Inhale 4, hold 7, exhale 8 for deep calm."),
    CUSTOM("Custom", "Set your own cadence."),
}

private data class BreathStep(val phase: BreathPhase, val seconds: Float, val target: Float, val cue: String)

private const val SMALL = 0.55f

private fun stepsFor(protocol: BreathProtocol, inhale: Float, holdIn: Float, exhale: Float, holdOut: Float): List<BreathStep> =
    when (protocol) {
        BreathProtocol.SIGH -> listOf(
            BreathStep(BreathPhase.INHALE, 2f, 0.82f, "Inhale through your nose"),
            BreathStep(BreathPhase.INHALE, 1.5f, 1f, "Sip a little more air on top"),
            BreathStep(BreathPhase.EXHALE, 8f, SMALL, "Long, slow exhale through your mouth"),
        )
        BreathProtocol.BOX -> listOf(
            BreathStep(BreathPhase.INHALE, 4f, 1f, "Inhale"),
            BreathStep(BreathPhase.HOLD, 4f, 1f, "Hold"),
            BreathStep(BreathPhase.EXHALE, 4f, SMALL, "Exhale"),
            BreathStep(BreathPhase.HOLD, 4f, SMALL, "Hold empty"),
        )
        BreathProtocol.CALM_478 -> listOf(
            BreathStep(BreathPhase.INHALE, 4f, 1f, "Inhale quietly through your nose"),
            BreathStep(BreathPhase.HOLD, 7f, 1f, "Hold"),
            BreathStep(BreathPhase.EXHALE, 8f, SMALL, "Exhale fully with a whoosh"),
        )
        BreathProtocol.CUSTOM -> buildList {
            if (inhale > 0f) add(BreathStep(BreathPhase.INHALE, inhale, 1f, "Inhale"))
            if (holdIn > 0f) add(BreathStep(BreathPhase.HOLD, holdIn, 1f, "Hold"))
            if (exhale > 0f) add(BreathStep(BreathPhase.EXHALE, exhale, SMALL, "Exhale"))
            if (holdOut > 0f) add(BreathStep(BreathPhase.HOLD, holdOut, SMALL, "Hold empty"))
        }
    }

private fun frequencyFor(phase: BreathPhase): Double = when (phase) {
    BreathPhase.INHALE -> 440.0
    BreathPhase.HOLD -> 523.25
    BreathPhase.EXHALE -> 349.23
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathingPacerCanvas(
    isCurrentPage: Boolean,
    soundEnabled: Boolean,
    onStarted: () -> Unit,
    onSecondsBreathed: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHaptics.current
    val chime = remember { ChimePlayer() }
    var protocolName by rememberSaveable { mutableStateOf(BreathProtocol.SIGH.name) }
    val protocol = BreathProtocol.valueOf(protocolName)
    var inhale by rememberSaveable { mutableStateOf(4f) }
    var holdIn by rememberSaveable { mutableStateOf(2f) }
    var exhale by rememberSaveable { mutableStateOf(6f) }
    var holdOut by rememberSaveable { mutableStateOf(0f) }
    var wantsRunning by rememberSaveable { mutableStateOf(false) }
    val running = wantsRunning && isCurrentPage

    val scale = remember { Animatable(SMALL) }
    var cue by remember { mutableStateOf("Tap start when you are ready") }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var cycles by remember { mutableIntStateOf(0) }

    val morph = remember { Morph(androidx.compose.material3.MaterialShapes.SoftBoom, androidx.compose.material3.MaterialShapes.Circle) }
    val morphBounds = remember { morph.calculateBounds() }
    val color = MaterialTheme.colorScheme.primary
    val haloColor = MaterialTheme.colorScheme.primaryContainer

    LaunchedEffect(running, protocol, inhale, holdIn, exhale, holdOut, soundEnabled) {
        if (!running) {
            cue = "Tap start when you are ready"
            secondsLeft = 0
            scale.animateTo(SMALL, tween(700, easing = FastOutSlowInEasing))
            return@LaunchedEffect
        }
        val steps = stepsFor(protocol, inhale, holdIn, exhale, holdOut)
        if (steps.isEmpty()) return@LaunchedEffect
        var breathedMs = 0L
        try {
            while (isActive) {
                for (step in steps) {
                    cue = step.cue
                    haptics?.breathe(step.phase)
                    if (soundEnabled) launch { chime.play(frequencyFor(step.phase)) }
                    val durationMs = (step.seconds * 1000).toInt()
                    launch {
                        scale.animateTo(
                            step.target,
                            tween(durationMs, easing = if (step.phase == BreathPhase.HOLD) LinearEasing else FastOutSlowInEasing),
                        )
                    }
                    var elapsed = 0
                    while (elapsed < durationMs) {
                        secondsLeft = ceil((durationMs - elapsed) / 1000f).toInt()
                        delay(100)
                        elapsed += 100
                        breathedMs += 100
                    }
                }
                cycles++
            }
        } finally {
            onSecondsBreathed((breathedMs / 1000).toInt())
        }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(protocol.blurb, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

        Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val s = scale.value
                val progress = ((s - SMALL) / (1f - SMALL)).coerceIn(0f, 1f)
                val halo = size.minDimension * (s + 0.06f).coerceAtMost(1f)
                val haloPath = morph.asCubics(progress).toFittedPath(morphBounds, halo, halo)
                translate((size.width - halo) / 2f, (size.height - halo) / 2f) { drawPath(haloPath, haloColor.copy(alpha = 0.35f)) }
                val side = size.minDimension * s * 0.92f
                val path = morph.asCubics(progress).toFittedPath(morphBounds, side, side)
                translate((size.width - side) / 2f, (size.height - side) / 2f) { drawPath(path, color) }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 56.dp)) {
                Text(
                    cue, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                if (running) {
                    Text("$secondsLeft", style = WinnrText.TimerHero, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        if (running) Text("$cycles cycle${if (cycles == 1) "" else "s"} complete", style = MaterialTheme.typography.labelLarge.tabular())

        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        Button(
            onClick = {
                wantsRunning = !wantsRunning
                if (wantsRunning) onStarted()
            },
            shape = rememberPressMorphShape(pressed, 32.dp, 12.dp),
            interactionSource = source,
            modifier = Modifier.fillMaxWidth().height(60.dp).pressScale(source),
        ) { Text(if (wantsRunning) "Stop" else "Start breathing", style = MaterialTheme.typography.titleMedium) }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BreathProtocol.entries.forEach { p ->
                ToggleButton(checked = protocol == p, onCheckedChange = { if (it) protocolName = p.name }) { Text(p.label) }
            }
        }

        if (protocol == BreathProtocol.CUSTOM) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CadenceSlider("Inhale", inhale) { inhale = it }
                CadenceSlider("Hold", holdIn) { holdIn = it }
                CadenceSlider("Exhale", exhale) { exhale = it }
                CadenceSlider("Hold empty", holdOut) { holdOut = it }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CadenceSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Text("$label: ${value.toInt()}s", style = MaterialTheme.typography.labelLarge.tabular())
        Slider(value = value, onValueChange = { onChange(Math.round(it).toFloat()) }, valueRange = 0f..12f, steps = 11)
    }
}
