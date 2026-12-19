package com.winnr.app.feature.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.winnr.app.core.database.PledgeEntity
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.WinnrMotion
import com.winnr.app.core.designsystem.tabular
import com.winnr.app.domain.repository.PledgeDuration
import com.winnr.app.domain.usecase.TimerFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

/**
 * M3E-style split button: [ Hold to Pledge 24h ] | [ v ].
 * The leading half needs a deliberate 1.5 s hold with escalating haptic ticks and a radial ring;
 * the trailing half picks the pledge duration.
 */
@Composable
fun HoldToPledgeSplitButton(
    duration: PledgeDuration,
    onDurationChange: (PledgeDuration) -> Unit,
    activePledge: PledgeEntity?,
    now: Instant,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (activePledge != null) {
        val left = Duration.between(now, activePledge.expiresAt)
        Row(
            modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                "Pledge active \u2022 ${TimerFormatter.compact(left)} left",
                style = MaterialTheme.typography.titleMedium.tabular(),
            )
        }
        return
    }

    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val commit by rememberUpdatedState(onCommit)
    var menuOpen by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f)

    Row(modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            Modifier
                .weight(1f).fillMaxHeight()
                .clip(RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp, topEnd = 8.dp, bottomEnd = 8.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .drawBehind { drawRect(primary.copy(alpha = 0.30f), size = Size(size.width * progress.value, size.height)) }
                .semantics {
                    contentDescription = "Hold for one and a half seconds to make a ${duration.label}"
                    customActions = listOf(CustomAccessibilityAction("Make pledge") { commit(); true })
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown()
                        val job = scope.launch {
                            haptics?.pledgeRamp()
                            progress.animateTo(1f, tween(WinnrMotion.PLEDGE_HOLD_MS.toInt(), easing = LinearEasing))
                            haptics?.pledgeConfirm()
                            commit()
                            delay(400)
                            progress.snapTo(0f)
                        }
                        waitForUpOrCancellation()
                        if (progress.value < 1f) {
                            job.cancel()
                            haptics?.cancel()
                            scope.launch { progress.animateTo(0f, WinnrMotion.bouncy()) }
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        val inset = stroke.width / 2
                        val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
                        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = stroke)
                        drawArc(primary, -90f, 360f * progress.value, false, Offset(inset, inset), arcSize, style = stroke)
                    }
                    Icon(Icons.Rounded.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = primary)
                }
                Text(
                    "Hold to Pledge ${duration.shortLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Box(
            Modifier
                .width(56.dp).fillMaxHeight()
                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 32.dp, bottomEnd = 32.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable { menuOpen = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.ArrowDropDown, contentDescription = "Choose pledge length",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                PledgeDuration.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = { onDurationChange(option); menuOpen = false },
                    )
                }
            }
        }
    }
}
