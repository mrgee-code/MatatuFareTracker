package com.mrgeecode.matatufaretracker.data.model

import com.google.firebase.Timestamp

data class Route(
    val id: String = "",
    val origin: String = "",
    val destination: String = "",
    val stageName: String = "",
    val saccoName: String = "",
    val averageFare: Double = 0.0,
    val lastUpdated: Timestamp? = null
) {
    val displayName: String
        get() = "$origin – $destination"
}
