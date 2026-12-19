package com.winnr.app.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winnr.app.core.database.TimerDisplayMode
import com.winnr.app.core.designsystem.HeroShape
import com.winnr.app.core.designsystem.PolygonShape
import com.winnr.app.core.designsystem.WinnrText
import com.winnr.app.core.designsystem.amoledBorder
import com.winnr.app.core.designsystem.tabular
import com.winnr.app.domain.repository.HabitSummary
import com.winnr.app.domain.usecase.CalculateHabitMetricsUseCase
import com.winnr.app.domain.usecase.TimerFormatter
import java.time.Instant

@Composable
fun HeroGoalCard(
    summary: HabitSummary,
    now: Instant,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onTimerTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val habit = summary.habit
    val calculator = remember { CalculateHabitMetricsUseCase() }
    val metrics = remember(summary, now) { calculator(summary.metricsInput(), now) }
    val heroShape = remember(habit.shapeKey) { HeroShape.fromKey(habit.shapeKey) }
    val badgeShape = remember(heroShape) { heroShape.polygon?.let { PolygonShape(it) } ?: CircleShape }
    val shape = RoundedCornerShape(32.dp)
    val accent = Color(habit.accentArgb)
    val container = MaterialTheme.colorScheme.surfaceContainer
    val brush = remember(habit.accentArgb, habit.gradientEndArgb, container) {
        Brush.linearGradient(
            listOf(
                accent.copy(alpha = 0.32f).compositeOver(container),
                (habit.gradientEndArgb?.let { Color(it).copy(alpha = 0.22f) } ?: accent.copy(alpha = 0.08f)).compositeOver(container),
            )
        )
    }
    val inset = 20.dp

    Column(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .amoledBorder(shape)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(inset),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(48.dp).background(accent.copy(alpha = 0.40f), badgeShape),
                contentAlignment = Alignment.Center,
            ) { Text(habit.iconSymbol, style = MaterialTheme.typography.titleLarge) }
            Column(Modifier.weight(1f)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${metrics.rank.name} \u2022 Day ${metrics.cleanDays}",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Tap the timer to cycle: full precision -> decimal days -> next-rank countdown.
        Box(Modifier.clickable(onClick = onTimerTap)) {
            when (habit.timerDisplayMode) {
                TimerDisplayMode.FULL_PRECISION -> Text(
                    TimerFormatter.full(habit.streakStart, now),
                    style = WinnrText.TimerMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false,
                )
                TimerDisplayMode.DECIMAL_DAYS -> Text(
                    TimerFormatter.decimalDays(metrics.decimalDays),
                    style = WinnrText.TimerMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false,
                )
                TimerDisplayMode.NEXT_MILESTONE -> Text(
                    metrics.nextRank?.let { TimerFormatter.untilNextRank(metrics.untilNextRank ?: java.time.Duration.ZERO, it.minDays, it.name) }
                        ?: "Legend rank reached",
                    style = MaterialTheme.typography.titleMedium.tabular(), color = MaterialTheme.colorScheme.primary, maxLines = 2,
                )
            }
        }

        if (habit.dailyCost > 0 || habit.dailyMinutesWasted > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                if (habit.dailyCost > 0) Stat(TimerFormatter.money(habit.currencySymbol, metrics.moneySaved), "Saved")
                if (habit.dailyMinutesWasted > 0) Stat(TimerFormatter.hours(metrics.hoursReclaimed), "Reclaimed")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { i ->
                Icon(
                    Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp),
                    tint = if (i < habit.shieldsAvailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                )
            }
            Text(
                "${habit.shieldsAvailable} shield${if (habit.shieldsAvailable == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!compact) {
            if (habit.whyStatement.isNotBlank()) {
                Text(
                    "\u201C${habit.whyStatement}\u201D",
                    style = WinnrText.Editorial.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
            val reward = metrics.reward
            if (reward != null && habit.rewardName != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${habit.rewardName} \u2022 ${(reward.fraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                    )
                    LinearWavyProgressIndicator(progress = { reward.fraction.toFloat() }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column {
        Text(value, style = WinnrText.Money)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
