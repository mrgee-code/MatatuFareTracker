package com.mrgeecode.matatufaretracker.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mrgeecode.matatufaretracker.data.model.FareReport
import com.mrgeecode.matatufaretracker.data.model.Route
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class FareRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val routesRef = db.collection("routes")
    private val reportsRef = db.collection("fareReports")

    // ---------- ROUTES: Create / Read / Update / Delete ----------

    suspend fun getRoutes(): List<Route> {
        val snapshot = routesRef.orderBy("lastUpdated", Query.Direction.DESCENDING).get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Route::class.java)?.copy(id = doc.id)
        }
    }

    suspend fun getRoute(routeId: String): Route? {
        val doc = routesRef.document(routeId).get().await()
        return doc.toObject(Route::class.java)?.copy(id = doc.id)
    }

    /** Create a new route. Returns the generated document id. */
    suspend fun addRoute(route: Route): String {
        val routeWithTimestamp = route.copy(lastUpdated = Timestamp.now())
        val docRef = routesRef.add(routeWithTimestamp).await()
        return docRef.id
    }

    /** Update an existing route's editable fields. */
    suspend fun updateRoute(
        routeId: String,
        origin: String,
        destination: String,
        stageName: String,
        saccoName: String
    ) {
        routesRef.document(routeId).update(
            mapOf(
                "origin" to origin,
                "destination" to destination,
                "stageName" to stageName,
                "saccoName" to saccoName,
                "lastUpdated" to Timestamp.now()
            )
        ).await()
    }

    /** Delete a route and all fare reports that belong to it. */
    suspend fun deleteRoute(routeId: String) {
        val reports = reportsRef.whereEqualTo("routeId", routeId).get().await()
        val batch = db.batch()
        reports.documents.forEach { batch.delete(it.reference) }
        batch.delete(routesRef.document(routeId))
        batch.commit().await()
    }

    // ---------- FARE REPORTS: Create / Read / Update / Delete ----------

    suspend fun getFareReports(routeId: String, limit: Long = 50): List<FareReport> {
        val snapshot = reportsRef
            .whereEqualTo("routeId", routeId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(FareReport::class.java)?.copy(id = doc.id)
        }
    }

    /**
     * Create a new fare report and recompute the parent route's average fare.
     * Caller is responsible for setting `reporterReportCount` on [report] before
     * calling this (see ReportFareViewModel), so this repository doesn't need
     * to depend on UserRepository directly.
     */
    suspend fun submitFareReport(report: FareReport): String {
        val reportWithTimestamp = report.copy(createdAt = Timestamp.now())
        val docRef = reportsRef.add(reportWithTimestamp).await()
        recalculateAverageFare(report.routeId)
        return docRef.id
    }

    /** Update an existing fare report (e.g. user fixes a typo'd amount) and recompute the average. */
    suspend fun updateFareReport(reportId: String, routeId: String, amount: Double, note: String, timeOfDay: String) {
        reportsRef.document(reportId).update(
            mapOf(
                "amount" to amount,
                "note" to note,
                "timeOfDay" to timeOfDay
            )
        ).await()
        recalculateAverageFare(routeId)
    }

    /** Delete a fare report and recompute the parent route's average. */
    suspend fun deleteFareReport(reportId: String, routeId: String) {
        reportsRef.document(reportId).delete().await()
        recalculateAverageFare(routeId)
    }

    /**
     * Recomputes averageFare from the route's reports, first filtering out
     * outliers using median absolute deviation (MAD) so a handful of typos or
     * bad-faith entries (e.g. someone reporting "5000" as a joke) can't skew
     * the number the way a plain mean would.
     */
    private suspend fun recalculateAverageFare(routeId: String) {
        val reports = getFareReports(routeId, limit = 100)
        val amounts = reports.map { it.amount }
        val filtered = filterOutliers(amounts)
        val average = if (filtered.isEmpty()) 0.0 else filtered.average()

        routesRef.document(routeId).update(
            mapOf(
                "averageFare" to average,
                "lastUpdated" to Timestamp.now()
            )
        ).await()
    }

    companion object {
        /**
         * Drops values more than [madMultiplier] median-absolute-deviations from
         * the median. Falls back to the unfiltered list when there's too little
         * data (fewer than 4 points) or the MAD is zero (all values identical).
         */
        fun filterOutliers(amounts: List<Double>, madMultiplier: Double = 3.0): List<Double> {
            if (amounts.size < 4) return amounts

            val sorted = amounts.sorted()
            val median = median(sorted)
            val deviations = sorted.map { abs(it - median) }.sorted()
            val mad = median(deviations)

            if (mad == 0.0) return amounts

            return amounts.filter { abs(it - median) <= madMultiplier * mad }
        }

        private fun median(sorted: List<Double>): Double {
            val mid = sorted.size / 2
            return if (sorted.size % 2 == 0) {
                (sorted[mid - 1] + sorted[mid]) / 2.0
            } else {
                sorted[mid]
            }
        }
    }
}
