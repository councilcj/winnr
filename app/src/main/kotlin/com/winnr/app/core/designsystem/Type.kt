package com.winnr.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private const val TNUM = "tnum, lnum"
private val base = Typography()

val WinnrTypography = base.copy(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-1).sp),
    displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
)

/** Tabular lining figures so digits never jitter as seconds tick. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TNUM)

object WinnrText {
    val TimerHero = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 44.sp,
        lineHeight = 50.sp, letterSpacing = (-0.5).sp, fontFeatureSettings = TNUM,
    )
    val TimerMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp,
        lineHeight = 34.sp, fontFeatureSettings = TNUM,
    )
    val StatValue = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp,
        lineHeight = 28.sp, fontFeatureSettings = TNUM,
    )
    val Money = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp,
        lineHeight = 26.sp, fontFeatureSettings = TNUM,
    )
    val Countdown = TextStyle(
        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 14.sp,
        lineHeight = 20.sp, fontFeatureSettings = TNUM,
    )
    /** Expressive editorial italic for "Why I quit" and motivational callouts. */
    val Editorial = TextStyle(
        fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium,
        fontSize = 18.sp, lineHeight = 26.sp,
    )
}
