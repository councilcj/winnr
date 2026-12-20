package com.winnr.app.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.winnr.app.feature.dashboard.DashboardScreen
import com.winnr.app.feature.panic.PanicModeScreen
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object PanicRoute

@Composable
fun WinnrNavGraph() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = DashboardRoute) {
        composable<DashboardRoute> {
            DashboardScreen(onOpenPanic = { navController.navigate(PanicRoute) })
        }
        composable<PanicRoute>(
            enterTransition = { fadeIn(tween(300)) + scaleIn(tween(350), initialScale = 0.92f) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(250)) + scaleOut(tween(300), targetScale = 0.92f) },
        ) {
            PanicModeScreen(onClose = { navController.popBackStack() })
        }
    }
}
