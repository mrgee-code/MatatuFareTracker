package com.mrgeecode.matatufaretracker.util

import com.google.firebase.Timestamp
import com.mrgeecode.matatufaretracker.data.model.FareReport
import kotlin.math.roundToInt

/** How far above the historical average recent fares must run before we flag a hike. */
private const val HIKE_THRESHOLD = 1.15 // 15% above average
private const val RECENT_SAMPLE_SIZE = 3

/**
 * Looks at the most recent [RECENT_SAMPLE_SIZE] reports (list is assumed newest-first)
 * and flags a hike if their average is meaningfully above the route's overall average.
 * Returns null if there isn't enough data to say anything meaningful.
 */
fun detectFareHike(reportsNewestFirst: List<FareReport>, overallAverage: Double): FareHikeStatus? {
    if (reportsNewestFirst.isEmpty() || overallAverage <= 0.0) return null

    val recent = reportsNewestFirst.take(RECENT_SAMPLE_SIZE)
    val recentAverage = recent.map { it.amount }.average()
    val ratio = recentAverage / overallAverage

    return when {
        ratio >= HIKE_THRESHOLD -> FareHikeStatus.Hiked(
            recentAverage = recentAverage,
            percentAbove = ((ratio - 1.0) * 100).roundToInt()
        )
        ratio <= (2.0 - HIKE_THRESHOLD) -> FareHikeStatus.Dropped(
            recentAverage = recentAverage,
            percentBelow = ((1.0 - ratio) * 100).roundToInt()
        )
        else -> FareHikeStatus.Normal
    }
}

sealed class FareHikeStatus {
    object Normal : FareHikeStatus()
    data class Hiked(val recentAverage: Double, val percentAbove: Int) : FareHikeStatus()
    data class Dropped(val recentAverage: Double, val percentBelow: Int) : FareHikeStatus()
}

/** Formats a Firestore Timestamp as a short relative string like "5m ago", "3h ago", "2d ago". */
fun relativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val diffMillis = System.currentTimeMillis() - timestamp.toDate().time
    if (diffMillis < 0) return "just now"

    val minutes = diffMillis / 60_000
    val hours = minutes / 60
    val days = hours / 24

    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "${days / 7}w ago"
    }
}
