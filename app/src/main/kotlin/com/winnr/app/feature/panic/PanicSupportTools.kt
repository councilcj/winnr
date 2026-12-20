package com.winnr.app.feature.panic

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.winnr.app.core.database.HabitEventEntity
import com.winnr.app.core.database.ThoughtReframeEntity
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.WinnrText
import com.winnr.app.domain.repository.HabitSummary
import com.winnr.app.domain.usecase.CalculateHabitMetricsUseCase
import com.winnr.app.domain.usecase.TimerFormatter
import java.time.Instant

/** "Play the tape forward": what you stand to lose, why you quit, and what slips taught you. */
@Composable
fun TapeForwardTool(
    summary: HabitSummary?,
    slips: List<HabitEventEntity>,
    deck: List<ThoughtReframeEntity>,
    onReframeShown: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val calculator = remember { CalculateHabitMetricsUseCase() }
    val metrics = remember(summary) { summary?.let { calculator(it.metricsInput(), Instant.now()) } }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (summary == null || metrics == null) {
            Text(
                "Add a habit with a \u201Cwhy\u201D and your own words about how relapse feels, and this screen will show them back to you when you need them.",
                style = MaterialTheme.typography.bodyLarge,
            )
            return@Column
        }
        val habit = summary.habit
        Text("Play the tape forward", style = MaterialTheme.typography.headlineSmall)
        Text("Picture the next hour, then tomorrow morning, if you give in.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (habit.whyStatement.isNotBlank()) {
            ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Why I quit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("\u201C${habit.whyStatement}\u201D", style = WinnrText.Editorial, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        if (habit.regretStatement.isNotBlank()) {
            ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("What giving in feels like", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                    Text(habit.regretStatement, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What is at stake", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Stat("${metrics.cleanDays}", "clean days")
                    if (habit.dailyCost > 0) Stat(TimerFormatter.money(habit.currencySymbol, metrics.moneySaved), "saved")
                    if (habit.dailyMinutesWasted > 0) Stat(TimerFormatter.hours(metrics.hoursReclaimed), "reclaimed")
                }
                Text(
                    "A full reset is not the end, but your ${metrics.rank.name} rank and this streak would start over.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val lessons = slips.mapNotNull { it.environmentalAdjustment ?: it.missedWarningSigns }.take(3)
        if (lessons.isNotEmpty()) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Lessons from past slips", style = MaterialTheme.typography.labelLarge)
                    lessons.forEach { Text("\u2022 $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }

        if (deck.isNotEmpty()) {
            Text("Your self-talk arsenal", style = MaterialTheme.typography.titleMedium)
            val pagerState = rememberPagerState { deck.size }
            LaunchedEffect(pagerState.currentPage, deck.size) { deck.getOrNull(pagerState.currentPage)?.let { onReframeShown(it.id) } }
            HorizontalPager(state = pagerState, pageSpacing = 12.dp, modifier = Modifier.fillMaxWidth()) { i ->
                val r = deck[i]
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("The thought", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(r.automaticThought, style = MaterialTheme.typography.bodyMedium, textDecoration = TextDecoration.LineThrough)
                        Text("The truth", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(r.rationalReframe, style = WinnrText.Editorial)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column {
        Text(value, style = WinnrText.StatValue)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val resetChallenges = listOf(
    "Drink 16 oz of ice-cold water",
    "Do 25 pushups or squats",
    "Splash cold water on your face for 30 seconds",
    "Step outside for 2 minutes of fresh air",
)

private fun Context.launchSafely(intent: Intent) {
    try { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: ActivityNotFoundException) { }
}

/** Physical state-change micro-challenges plus one-tap support lines. */
@Composable
fun ResetAndLifelineTool(
    summary: HabitSummary?,
    onStarted: () -> Unit,
    onLifeline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val done = remember { mutableStateListOf(false, false, false, false) }
    val name = summary?.habit?.supportContactName?.takeIf { it.isNotBlank() }
    val phone = summary?.habit?.supportContactPhone?.takeIf { it.isNotBlank() }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Change your body state", style = MaterialTheme.typography.headlineSmall)
        Text("Move, cool down, change scenery. Do one of these right now.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        resetChallenges.forEachIndexed { i, text ->
            ElevatedCard(
                onClick = {
                    if (done.none { it }) onStarted()
                    done[i] = !done[i]
                    haptics?.tick()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (done[i]) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = done[i], onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text, style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (done[i]) TextDecoration.LineThrough else null,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Reach out", style = MaterialTheme.typography.headlineSmall)
        if (phone != null) {
            Button(
                onClick = { onLifeline(); context.launchSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Call ${name ?: phone}") }
            FilledTonalButton(
                onClick = { onLifeline(); context.launchSafely(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone"))) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Text ${name ?: phone}") }
        } else {
            Text(
                "Add an accountability partner when you edit a habit and they will appear here for one-tap calls and texts.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = { onLifeline(); context.launchSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:988"))) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text("Call 988 Suicide & Crisis Lifeline (US)") }
        Text(
            "If you are in immediate danger, call your local emergency number.",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}
