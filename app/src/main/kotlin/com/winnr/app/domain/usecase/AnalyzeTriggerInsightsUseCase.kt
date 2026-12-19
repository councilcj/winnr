package com.winnr.app.domain.usecase

import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

data class DayHourBucket(val day: Int, val hour: Int, val count: Int)
data class TriggerCount(val label: String, val count: Int)

data class TriggerInsights(
    val peakDays: List<DayOfWeek>,
    val windowStartHour: Int,
    val windowEndHour: Int,
    val topTrigger: String?,
    val topTriggerPercent: Int,
    val sampleSize: Int,
) {
    val headline: String
        get() {
            val days = when (peakDays.size) {
                0 -> "Any day"
                1 -> peakDays[0].plural()
                else -> peakDays.joinToString(" & ") { it.plural() }
            }
            val trigger = topTrigger?.let { " \u2022 Top Trigger: $it ($topTriggerPercent%)" } ?: ""
            return "Peak Vulnerability Window: $days between ${hourLabel(windowStartHour)} \u2013 ${hourLabel(windowEndHour)}$trigger"
        }

    private fun DayOfWeek.plural() = getDisplayName(TextStyle.FULL, Locale.ENGLISH) + "s"
}

fun hourLabel(hour: Int): String {
    val h = ((hour % 24) + 24) % 24
    val suffix = if (h < 12) "AM" else "PM"
    val display = when (val x = h % 12) { 0 -> 12 else -> x }
    return "$display:00 $suffix"
}

class AnalyzeTriggerInsightsUseCase @Inject constructor() {

    /**
     * @param grid slips and panic sessions bucketed by ISO day (1=Mon..7=Sun) and hour (0..23).
     * @param triggers counts per trigger tag.
     * @return null when there is too little data to say anything honest.
     */
    operator fun invoke(grid: List<DayHourBucket>, triggers: List<TriggerCount>, minSamples: Int = 3): TriggerInsights? {
        val total = grid.sumOf { it.count }
        if (total < minSamples) return null

        val byDay = IntArray(8)
        val byHour = IntArray(24)
        for (b in grid) {
            if (b.day in 1..7) byDay[b.day] += b.count
            if (b.hour in 0..23) byHour[b.hour] += b.count
        }

        val rankedDays = (1..7).filter { byDay[it] > 0 }.sortedByDescending { byDay[it] }
        val peakDays = buildList {
            rankedDays.firstOrNull()?.let { add(it) }
            rankedDays.getOrNull(1)?.takeIf { byDay[it] * 2 >= byDay[rankedDays[0]] }?.let { add(it) }
        }.sorted().map { DayOfWeek.of(it) }

        // Best circular 3-hour window by total count; ties resolve to the earliest start.
        var bestStart = 0
        var bestSum = -1
        for (start in 0 until 24) {
            val sum = byHour[start] + byHour[(start + 1) % 24] + byHour[(start + 2) % 24]
            if (sum > bestSum) { bestSum = sum; bestStart = start }
        }

        val triggerTotal = triggers.sumOf { it.count }
        val top = triggers.maxByOrNull { it.count }
        val percent = if (top != null && triggerTotal > 0) Math.round(top.count * 100.0 / triggerTotal).toInt() else 0

        return TriggerInsights(
            peakDays = peakDays,
            windowStartHour = bestStart,
            windowEndHour = (bestStart + 3) % 24,
            topTrigger = top?.label,
            topTriggerPercent = percent,
            sampleSize = total,
        )
    }

    /** Hour to schedule the optional Danger Window check-in: 30 minutes before the window opens. */
    fun checkInMinuteOfDay(insights: TriggerInsights): Int =
        ((insights.windowStartHour * 60 - 30) % 1440 + 1440) % 1440
}
