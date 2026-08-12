package com.mrgeecode.matatufaretracker.util

import android.content.Context

private const val PREFS_NAME = "matatu_fare_tracker_prefs"
private const val KEY_HAS_SEEN_ONBOARDING = "has_seen_onboarding"

/**
 * Deliberately plain SharedPreferences rather than DataStore — this is a
 * single boolean read synchronously once at startup, so DataStore's async
 * Flow API would just add ceremony without benefit here.
 */
class OnboardingPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSeenOnboarding(): Boolean = prefs.getBoolean(KEY_HAS_SEEN_ONBOARDING, false)

    fun setHasSeenOnboarding(seen: Boolean) {
        prefs.edit().putBoolean(KEY_HAS_SEEN_ONBOARDING, seen).apply()
    }
}
