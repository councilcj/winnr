package com.winnr.app

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.winnr.app.core.designsystem.WinnrLoadingScreen
import com.winnr.app.feature.onboarding.OnboardingScreen
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.winnr.app.core.datastore.AppSettings
import com.winnr.app.core.datastore.DarkModePref
import com.winnr.app.core.datastore.SettingsRepository
import com.winnr.app.core.designsystem.HapticFeedbackManager
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.WinnrTheme
import com.winnr.app.navigation.WinnrNavGraph
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** FragmentActivity (not ComponentActivity) so BiometricPrompt works in Phase 7. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var haptics: HapticFeedbackManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val loaded by remember { settingsRepository.settings }.collectAsStateWithLifecycle(initialValue = null)
            val current = loaded
            val settings = current ?: AppSettings()
            val systemDark = isSystemInDarkTheme()
            val dark = when (settings.darkMode) {
                DarkModePref.SYSTEM -> systemDark
                DarkModePref.LIGHT -> false
                DarkModePref.DARK -> true
            }
            val scope = rememberCoroutineScope()

            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            LaunchedEffect(settings.secureScreen) {
                if (settings.secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            LaunchedEffect(settings.hapticsEnabled) { haptics.enabled = settings.hapticsEnabled }

            val phase = when {
                current == null -> AppPhase.LOADING
                !current.onboardingComplete -> AppPhase.ONBOARDING
                else -> AppPhase.APP
            }

            CompositionLocalProvider(LocalHaptics provides haptics) {
                WinnrTheme(
                    palette = settings.palette,
                    useDynamicColor = settings.useDynamicColor,
                    darkTheme = dark,
                    pureBlack = settings.pureBlack,
                ) {
                    AnimatedContent(
                        targetState = phase,
                        transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                        label = "phase",
                    ) { target ->
                        when (target) {
                            AppPhase.LOADING -> WinnrLoadingScreen()
                            AppPhase.ONBOARDING -> OnboardingScreen(
                                onFinish = { scope.launch { settingsRepository.update { it.copy(onboardingComplete = true) } } },
                            )
                            AppPhase.APP -> WinnrNavGraph()
                        }
                    }
                }
            }
        }
    }
}

private enum class AppPhase { LOADING, ONBOARDING, APP }
