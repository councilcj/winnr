package com.winnr.app.core.designsystem

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

object WinnrMotion {
    const val BOUNCY_DAMPING = 0.65f
    const val BOUNCY_STIFFNESS = 420f

    /** Signature bouncy M3E spring: spring(dampingRatio = 0.65f, stiffness = 420f). */
    fun <T> bouncy(): FiniteAnimationSpec<T> = spring(dampingRatio = BOUNCY_DAMPING, stiffness = BOUNCY_STIFFNESS)

    fun <T> gentle(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)

    fun <T> snappy(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

    const val BREATH_FRAME_MS = 16L
    const val PLEDGE_HOLD_MS = 1500L
}

/** Scales content down on press with a bouncy spring. */
fun Modifier.pressScale(interactionSource: InteractionSource, pressedScale: Float = 0.94f): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, WinnrMotion.bouncy(), label = "pressScale")
    graphicsLayer { scaleX = scale; scaleY = scale }
}
