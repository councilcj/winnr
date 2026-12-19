package com.winnr.app.core.database.dao

import java.time.LocalDate

data class BucketCount(val bucket: Int, val count: Int)
data class LabelCount(val label: String, val count: Int)
data class DayHourCount(val day: Int, val hour: Int, val count: Int)
data class DailyMoodAverage(val date: LocalDate, val avgMood: Double, val avgStress: Double, val avgCraving: Double)
