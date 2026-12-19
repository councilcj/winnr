package com.winnr.app.core.designsystem

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun WinnrTheme(
    palette: WinnrPalette = WinnrPalette.EMERALD_RESOLVE,
    useDynamicColor: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val base = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> WinnrColorSchemes.scheme(palette, darkTheme)
    }
    val amoled = darkTheme && pureBlack
    val scheme = remember(base, amoled) { if (amoled) base.toPureBlack() else base }
    val status = remember(scheme, darkTheme) { statusColorsFor(scheme, darkTheme) }

    CompositionLocalProvider(
        LocalStatusColors provides status,
        LocalPureBlack provides amoled,
    ) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = WinnrShapes,
            typography = WinnrTypography,
            content = content,
        )
    }
}

/** 1.dp outlineVariant border applied only in Pure Black mode so tonal cards keep visible depth on OLED. */
@Composable
fun Modifier.amoledBorder(shape: Shape): Modifier =
    if (LocalPureBlack.current) this.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape) else this
