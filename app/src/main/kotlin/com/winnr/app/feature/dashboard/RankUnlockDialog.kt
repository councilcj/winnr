package com.winnr.app.feature.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.winnr.app.core.designsystem.RankCrests
import com.winnr.app.core.designsystem.WinnrMotion
import com.winnr.app.core.designsystem.WinnrText
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RankUnlockDialog(unlock: RankUnlockUi, onDismiss: () -> Unit) {
    val burst = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        shown = true
        burst.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    val crestScale by animateFloatAsState(if (shown) 1f else 0f, WinnrMotion.bouncy(), label = "crestScale")
    val particleColor = MaterialTheme.colorScheme.tertiary
    val accentColor = MaterialTheme.colorScheme.primary

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(32.dp)).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val count = 20
                    val progress = burst.value
                    for (i in 0 until count) {
                        val angle = Math.toRadians(i * 360.0 / count)
                        val radius = 60.dp.toPx() + progress * 48.dp.toPx()
                        val center = Offset(size.width / 2 + (cos(angle) * radius).toFloat(), size.height / 2 + (sin(angle) * radius).toFloat())
                        drawCircle(
                            color = if (i % 2 == 0) particleColor else accentColor,
                            radius = 5.dp.toPx() * (1f - progress * 0.6f),
                            center = center,
                            alpha = (1f - progress).coerceIn(0f, 1f),
                        )
                    }
                }
                Box(
                    Modifier.size(110.dp).scale(crestScale)
                        .background(MaterialTheme.colorScheme.primary, RankCrests.shapeFor(unlock.rank.index)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${unlock.rank.index + 1}", style = WinnrText.TimerHero, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Text("Rank unlocked", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
            Text(unlock.rank.name, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            Text(unlock.habitName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(unlock.rank.lore, style = WinnrText.Editorial, textAlign = TextAlign.Center)
            Button(onClick = onDismiss) { Text("Keep going") }
        }
    }
}
