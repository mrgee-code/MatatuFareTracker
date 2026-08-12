package com.mrgeecode.matatufaretracker.data.model

import com.google.firebase.Timestamp

enum class TimeOfDay {
    MORNING, AFTERNOON, EVENING, NIGHT
}

data class FareReport(
    val id: String = "",
    val routeId: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val timeOfDay: String = TimeOfDay.MORNING.name,
    val note: String = "",
    /** Snapshot of the reporter's report count at submit time — avoids an extra
     *  join/read later just to show a "trusted reporter" badge. */
    val reporterReportCount: Int = 0,
    val createdAt: Timestamp? = null
)
