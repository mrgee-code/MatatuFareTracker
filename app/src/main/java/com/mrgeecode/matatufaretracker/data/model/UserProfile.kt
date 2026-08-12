package com.mrgeecode.matatufaretracker.data.model

data class UserProfile(
    val userId: String = "",
    val reportCount: Int = 0,
    val favoriteRouteIds: List<String> = emptyList()
)

/** Reporters with at least this many submitted reports get a "Trusted" badge. */
const val TRUSTED_REPORTER_THRESHOLD = 5
