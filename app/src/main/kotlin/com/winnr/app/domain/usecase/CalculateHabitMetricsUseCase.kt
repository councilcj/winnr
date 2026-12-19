package com.winnr.app.domain.usecase

import com.winnr.app.domain.model.HabitMetrics
import com.winnr.app.domain.model.HabitMetricsInput
import com.winnr.app.domain.model.RankLadder
import com.winnr.app.domain.model.RewardProgress
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject

class CalculateHabitMetricsUseCase @Inject constructor() {

    operator fun invoke(input: HabitMetricsInput, now: Instant): HabitMetrics {
        val elapsed = Duration.between(input.streakStart, now).let { if (it.isNegative) Duration.ZERO else it }
        val activeSeconds = elapsed.seconds
        val totalSeconds = activeSeconds + input.archivedSeconds.coerceAtLeast(0)
        val totalDays = totalSeconds / SECONDS_PER_DAY
        val cleanDays = activeSeconds / SECONDS_PER_DAY.toLong()

        val money = totalDays * input.dailyCost
        val hours = totalDays * input.dailyMinutesWasted / 60.0

        val rank = RankLadder.rankForDays(cleanDays)
        val next = RankLadder.nextRank(cleanDays)
        val untilNext = next?.let { Duration.ofDays(it.minDays.toLong()).minus(elapsed) }

        val milestoneDay = ((cleanDays / SHIELD_INTERVAL_DAYS) * SHIELD_INTERVAL_DAYS).toInt()
        val due = milestoneDay >= SHIELD_INTERVAL_DAYS && milestoneDay > input.shieldsAwardedThroughDay

        val reward = input.rewardCost?.takeIf { it > 0.0 }?.let { cost ->
            val remaining = (cost - money).coerceAtLeast(0.0)
            val eta = if (remaining <= 0.0 || input.dailyCost <= 0.0) null
            else now.plusSeconds((remaining / input.dailyCost * SECONDS_PER_DAY).toLong())
            RewardProgress((money / cost).coerceIn(0.0, 1.0), remaining, eta)
        }

        return HabitMetrics(
            elapsed = elapsed,
            cleanDays = cleanDays,
            decimalDays = activeSeconds / SECONDS_PER_DAY,
            moneySaved = money,
            hoursReclaimed = hours,
            rank = rank,
            nextRank = next,
            untilNextRank = untilNext,
            shieldMilestoneDay = if (due) milestoneDay else null,
            shieldAwardable = due && input.shieldsAvailable < MAX_SHIELDS,
            reward = reward,
        )
    }

    companion object {
        const val SHIELD_INTERVAL_DAYS = 14
        const val MAX_SHIELDS = 3
        private const val SECONDS_PER_DAY = 86_400.0
    }
}

/** Display formatting for the three tappable timer modes. */
object TimerFormatter {

    /** "1y 2mo 3d 04h 05m 06s" with leading zero-valued year/month units omitted, e.g. "14d 06h 42m 19s". */
    fun full(start: Instant, now: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        if (!now.isAfter(start)) return "0d 00h 00m 00s"
        var cursor = LocalDateTime.ofInstant(start, zone)
        val end = LocalDateTime.ofInstant(now, zone)
        val years = ChronoUnit.YEARS.between(cursor, end); cursor = cursor.plusYears(years)
        val months = ChronoUnit.MONTHS.between(cursor, end); cursor = cursor.plusMonths(months)
        val days = ChronoUnit.DAYS.between(cursor, end); cursor = cursor.plusDays(days)
        val rest = Duration.between(cursor, end)
        val tail = "%dd %02dh %02dm %02ds".format(days, rest.toHours(), rest.toMinutes() % 60, rest.seconds % 60)
        return buildString {
            if (years > 0) append(years).append("y ")
            if (years > 0 || months > 0) append(months).append("mo ")
            append(tail)
        }
    }

    fun decimalDays(days: Double): String = String.format(Locale.US, "%.2f Days Clean", days)

    /** "1d 17h left until 16-Day Steadfast Rank" style countdown. */
    fun untilNextRank(remaining: Duration, minDays: Int, rankName: String): String =
        "${compact(remaining)} left until $minDays-Day $rankName Rank"

    fun compact(d: Duration): String {
        val safe = if (d.isNegative) Duration.ZERO else d
        val days = safe.toDays()
        val hours = safe.toHours() % 24
        val minutes = safe.toMinutes() % 60
        return when {
            days > 0 -> "${days}d ${"%02d".format(hours)}h"
            hours > 0 -> "${hours}h ${"%02d".format(minutes)}m"
            else -> "${minutes}m ${"%02d".format(safe.seconds % 60)}s"
        }
    }

    fun money(symbol: String, value: Double): String = symbol + String.format(Locale.US, "%,.2f", value)

    fun hours(hours: Double): String = String.format(Locale.US, "%.1f Hours", hours)
}
