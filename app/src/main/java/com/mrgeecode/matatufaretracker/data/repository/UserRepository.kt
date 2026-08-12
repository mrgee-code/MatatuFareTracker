package com.mrgeecode.matatufaretracker.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.mrgeecode.matatufaretracker.data.model.UserProfile
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val usersRef = db.collection("users")

    suspend fun getProfile(userId: String): UserProfile {
        val doc = usersRef.document(userId).get().await()
        return doc.toObject(UserProfile::class.java)?.copy(userId = userId)
            ?: UserProfile(userId = userId)
    }

    /**
     * Atomically increments the user's report count and returns the new value.
     * Used to snapshot a "trust score" onto each FareReport at submit time.
     */
    suspend fun incrementReportCount(userId: String): Int {
        val docRef = usersRef.document(userId)
        return db.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            val current = snapshot.getLong("reportCount") ?: 0L
            val updated = current + 1
            if (snapshot.exists()) {
                transaction.update(docRef, "reportCount", updated)
            } else {
                transaction.set(docRef, mapOf("reportCount" to updated, "favoriteRouteIds" to emptyList<String>()))
            }
            updated
        }.await().toInt()
    }

    suspend fun getFavoriteRouteIds(userId: String): List<String> {
        return getProfile(userId).favoriteRouteIds
    }

    suspend fun setFavorite(userId: String, routeId: String, isFavorite: Boolean) {
        val docRef = usersRef.document(userId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            val current = (snapshot.get("favoriteRouteIds") as? List<*>)
                ?.filterIsInstance<String>()
                ?.toMutableSet()
                ?: mutableSetOf()

            if (isFavorite) current.add(routeId) else current.remove(routeId)

            if (snapshot.exists()) {
                transaction.update(docRef, "favoriteRouteIds", current.toList())
            } else {
                transaction.set(docRef, mapOf("reportCount" to 0L, "favoriteRouteIds" to current.toList()))
            }
        }.await()
    }
}
