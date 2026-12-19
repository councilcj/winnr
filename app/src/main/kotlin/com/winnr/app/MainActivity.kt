package com.winnr.app

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.winnr.app.core.datastore.AppSettings
import com.winnr.app.core.datastore.DarkModePref
import com.winnr.app.core.datastore.SettingsRepository
import com.winnr.app.core.designsystem.HapticFeedbackManager
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.WinnrTheme
import com.winnr.app.feature.preview.Phase1PreviewScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** FragmentActivity (not ComponentActivity) so BiometricPrompt works in Phase 7. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var haptics: HapticFeedbackManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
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

            CompositionLocalProvider(LocalHaptics provides haptics) {
                WinnrTheme(
                    palette = settings.palette,
                    useDynamicColor = settings.useDynamicColor,
                    darkTheme = dark,
                    pureBlack = settings.pureBlack,
                ) {
                    Phase1PreviewScreen(
                        settings = settings,
                        onUpdateSettings = { transform -> scope.launch { settingsRepository.update(transform) } },
                    )
                }
            }
        }
    }
}
