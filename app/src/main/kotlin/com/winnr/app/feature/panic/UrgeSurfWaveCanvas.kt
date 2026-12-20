package com.winnr.app.feature.panic

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winnr.app.core.designsystem.WinnrText
import com.winnr.app.core.designsystem.tabular
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val SURF_TOTAL_MS = 10 * 60 * 1000L

private enum class SurfPhase { SETUP, RUNNING, FINISH, DONE }

/** Typical craving curve: it climbs quickly, peaks, then falls if you do not feed it. Value 0..1 over normalized time. */
private fun urgeCurve(t: Float): Float {
    val x = (t - 0.22f) / 0.26f
    return exp(-x * x).toFloat().coerceIn(0f, 1f) * 0.9f + 0.05f
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrgeSurfWaveCanvas(
    isCurrentPage: Boolean,
    onStarted: () -> Unit,
    onUrgeStart: (Int) -> Unit,
    onUrgeMid: (Int) -> Unit,
    onUrgeEnd: (Int) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var phaseName by rememberSaveable { mutableStateOf(SurfPhase.SETUP.name) }
    val phase = SurfPhase.valueOf(phaseName)
    var startRealtime by rememberSaveable { mutableStateOf(0L) }
    var elapsedMs by rememberSaveable { mutableStateOf(0L) }
    var urgeStart by rememberSaveable { mutableStateOf(7f) }
    var urgeMid by rememberSaveable { mutableStateOf(5f) }
    var urgeEnd by rememberSaveable { mutableStateOf(3f) }
    var midRecorded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(phase) {
        if (phase != SurfPhase.RUNNING) return@LaunchedEffect
        while (true) {
            elapsedMs = SystemClock.elapsedRealtime() - startRealtime
            if (elapsedMs >= SURF_TOTAL_MS) {
                elapsedMs = SURF_TOTAL_MS
                phaseName = SurfPhase.FINISH.name
                break
            }
            delay(250)
        }
    }

    val progress = (elapsedMs.toFloat() / SURF_TOTAL_MS).coerceIn(0f, 1f)
    val remaining = ((SURF_TOTAL_MS - elapsedMs) / 1000L).coerceAtLeast(0)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outlineVariant
    val drift = rememberInfiniteTransition(label = "wave")
    val wavePhase = drift.animateFloat(
        initialValue = 0f, targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            "A craving is a wave. It rises, peaks and passes in 10 to 15 minutes if you do not feed it. You do not have to fight it. Just ride it.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )

        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            CircularWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxSize())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("%d:%02d".format(remaining / 60, remaining % 60), style = WinnrText.TimerHero)
                Text(
                    when (phase) {
                        SurfPhase.SETUP -> "10 minute wave"
                        SurfPhase.RUNNING -> "Keep riding"
                        SurfPhase.FINISH -> "You made it"
                        SurfPhase.DONE -> "Complete"
                    },
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Canvas(Modifier.fillMaxWidth().height(170.dp)) {
            val w = size.width
            val h = size.height
            val shift = wavePhase.value
            // Ocean layers (decorative).
            for (layer in 0 until 3) {
                val path = Path()
                val amp = h * (0.07f + layer * 0.025f)
                val base = h * (0.62f + layer * 0.08f)
                path.moveTo(0f, h)
                var x = 0f
                while (x <= w) {
                    val y = base + amp * sin((x / w) * 2f * PI.toFloat() * (1.4f + layer * 0.5f) + shift * (1 + layer) * (if (layer % 2 == 0) 1 else -1))
                    path.lineTo(x, y)
                    x += 6f
                }
                path.lineTo(w, h)
                path.close()
                drawPath(
                    path,
                    Brush.verticalGradient(
                        listOf((if (layer == 1) secondary else primary).copy(alpha = 0.35f - layer * 0.07f), primary.copy(alpha = 0.05f)),
                        startY = base - amp, endY = h,
                    ),
                )
            }
            // Craving trajectory with a marker at the current moment.
            val curve = Path()
            var cx = 0f
            while (cx <= w) {
                val t = cx / w
                val y = h * 0.55f - urgeCurve(t) * h * 0.5f
                if (cx == 0f) curve.moveTo(cx, y) else curve.lineTo(cx, y)
                cx += 4f
            }
            drawPath(curve, outline, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            if (phase != SurfPhase.SETUP) {
                val mx = w * progress
                val my = h * 0.55f - urgeCurve(progress) * h * 0.5f
                drawCircle(primary, 9.dp.toPx(), Offset(mx, my))
                drawCircle(primary.copy(alpha = 0.25f), 16.dp.toPx(), Offset(mx, my))
            }
        }

        when (phase) {
            SurfPhase.SETUP -> {
                UrgeSlider("How strong is the urge right now?", urgeStart) { urgeStart = it }
                Button(
                    onClick = {
                        onUrgeStart(urgeStart.toInt())
                        onStarted()
                        startRealtime = SystemClock.elapsedRealtime()
                        elapsedMs = 0
                        midRecorded = false
                        phaseName = SurfPhase.RUNNING.name
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) { Text("Start surfing", style = MaterialTheme.typography.titleMedium) }
            }
            SurfPhase.RUNNING -> {
                if (progress >= 0.5f && !midRecorded) {
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            UrgeSlider("Halfway. How strong is it now?", urgeMid) { urgeMid = it }
                            FilledTonalButton(onClick = { onUrgeMid(urgeMid.toInt()); midRecorded = true }) { Text("Save") }
                        }
                    }
                } else {
                    Text("Breathe slowly and watch the wave without acting on it.", style = WinnrText.Editorial, textAlign = TextAlign.Center)
                }
                TextButton(onClick = { phaseName = SurfPhase.SETUP.name; elapsedMs = 0 }) { Text("Stop early") }
            }
            SurfPhase.FINISH -> {
                UrgeSlider("Ten minutes done. How strong is the urge now?", urgeEnd) { urgeEnd = it }
                Button(
                    onClick = { onUrgeEnd(urgeEnd.toInt()); onCompleted(); phaseName = SurfPhase.DONE.name },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) { Text("Save result", style = MaterialTheme.typography.titleMedium) }
            }
            SurfPhase.DONE -> {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${urgeStart.toInt()}  \u2192  ${urgeEnd.toInt()}", style = WinnrText.TimerHero)
                        val drop = urgeStart.toInt() - urgeEnd.toInt()
                        Text(
                            if (drop > 0) "The urge dropped by $drop without you giving in. That is proof it passes."
                            else "You rode it out. Even when the number stays high, you did not act on it.",
                            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = { phaseName = SurfPhase.SETUP.name; elapsedMs = 0 }) { Text("Surf again") }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun UrgeSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("$label  ${value.toInt()}/10", style = MaterialTheme.typography.titleSmall.tabular())
        Slider(value = value, onValueChange = { onChange(Math.round(it).toFloat()) }, valueRange = 1f..10f, steps = 8)
    }
}
