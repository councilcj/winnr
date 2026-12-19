package com.winnr.app.feature.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winnr.app.core.designsystem.HeroShape
import com.winnr.app.core.designsystem.WinnrMotion
import com.winnr.app.core.designsystem.WinnrText
import com.winnr.app.core.designsystem.pressScale
import com.winnr.app.core.designsystem.rememberPressMorphShape
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val title: String,
    val body: String,
    val bullets: List<String>,
    val icon: ImageVector,
    val shape: HeroShape,
)

private val pages = listOf(
    OnboardingPage(
        title = "Welcome to Winnr",
        body = "A private companion for breaking a habit and staying free of it. Track as many habits as you want and watch your progress in real time.",
        bullets = emptyList(),
        icon = Icons.Rounded.Spa,
        shape = HeroShape.COOKIE9,
    ),
    OnboardingPage(
        title = "Progress that never shames you",
        body = "",
        bullets = listOf(
            "A live timer, money saved and time reclaimed for every habit",
            "Hold-to-pledge commitments with an evening review",
            "Earn a Streak Shield every 14 clean days",
            "A slip is logged honestly and your history is never deleted",
        ),
        icon = Icons.Rounded.Shield,
        shape = HeroShape.SOFT_BURST,
    ),
    OnboardingPage(
        title = "Yours alone",
        body = "",
        bullets = listOf(
            "No account, no ads, no tracking, and no internet permission",
            "Everything is stored on this phone only",
            "Panic Mode, CBT tools, insights and backups arrive in upcoming updates",
        ),
        icon = Icons.Rounded.Lock,
        shape = HeroShape.CLOVER,
    ),
    OnboardingPage(
        title = "",
        body = "",
        bullets = emptyList(),
        icon = Icons.Rounded.Info,
        shape = HeroShape.BURST,
    ),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pages.lastIndex

    // Surface supplies the default content colour; without it plain Text renders black on black.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pagerState.currentPage < last) {
                    TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(last) } }) { Text("Skip") }
                }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
                PageContent(index)
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pages.indices.forEach { i ->
                    val width by animateDpAsState(if (i == pagerState.currentPage) 28.dp else 10.dp, WinnrMotion.bouncy(), label = "dot")
                    Box(
                        Modifier.padding(horizontal = 4.dp).height(10.dp).width(width).background(
                            if (i == pagerState.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            CircleShape,
                        ),
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pagerState.currentPage > 0) {
                    OutlinedButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        modifier = Modifier.height(56.dp),
                    ) { Text("Back") }
                }
                val source = remember { MutableInteractionSource() }
                val pressed by source.collectIsPressedAsState()
                Button(
                    onClick = {
                        if (pagerState.currentPage < last) scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        else onFinish()
                    },
                    shape = rememberPressMorphShape(pressed, restingCorner = 28.dp, pressedCorner = 10.dp),
                    interactionSource = source,
                    modifier = Modifier.weight(1f).height(56.dp).pressScale(source),
                ) {
                    Text(
                        if (pagerState.currentPage < last) "Next" else "I understand \u2013 Get started",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpinningBadge(page: OnboardingPage, size: androidx.compose.ui.unit.Dp) {
    val transition = rememberInfiniteTransition(label = "spin")
    val rotation = transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart),
        label = "rotation",
    )
    val shape = remember(page.shape) { page.shape.shape }
    val container = MaterialTheme.colorScheme.primaryContainer
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        // Rotation is read inside graphicsLayer so each frame only redraws the layer; nothing recomposes.
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { rotationZ = rotation.value }
                .background(container, shape),
        )
        Icon(
            page.icon, contentDescription = null,
            modifier = Modifier.size(size * 0.36f), tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun PageContent(index: Int) {
    val page = pages[index]
    val isLast = index == pages.lastIndex
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        SpinningBadge(page, if (isLast) 120.dp else 180.dp)

        if (isLast) {
            DisclaimerContent()
        } else {
            Text(
                page.title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (page.body.isNotBlank()) {
                Text(page.body, style = WinnrText.Editorial, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                page.bullets.forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.padding(top = 9.dp).size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        Text(line, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }
        }
    }
}

@Composable
private fun DisclaimerContent() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(32.dp))
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "This is", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                "NOT Winnr", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onTertiaryContainer, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
            )
        }
        Text(
            "This app is an unofficial, personal Android copy inspired by Winnr. It is not made by, affiliated with, or endorsed by the creators of Winnr.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            "The name \u201CWinnr\u201D is only being used privately. If this app is ever released publicly, its name will most likely change.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            "It is a habit-tracking tool, not medical advice or treatment. If you rely on alcohol or other substances, stopping suddenly can be dangerous, so please talk to a doctor. If you are in crisis, contact local emergency services or a crisis line (in the US, call or text 988).",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
