package com.mrgeecode.matatufaretracker.util

/**
 * FCM topic name for a given route's new-fare-report notifications.
 * Must match the topic the Cloud Function publishes to — see functions/index.js.
 */
fun topicForRoute(routeId: String): String = "route_$routeId"
