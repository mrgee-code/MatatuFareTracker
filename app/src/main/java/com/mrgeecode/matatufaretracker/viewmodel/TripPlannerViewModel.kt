package com.mrgeecode.matatufaretracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.data.repository.FareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class TripPlannerUiState {
    object Idle : TripPlannerUiState()
    object Loading : TripPlannerUiState()
    data class Success(val legs: List<Route>, val totalFare: Double) : TripPlannerUiState()
    object NotFound : TripPlannerUiState()
    data class Error(val message: String) : TripPlannerUiState()
}

private const val MAX_HOPS = 3

class TripPlannerViewModel(
    private val repository: FareRepository = FareRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<TripPlannerUiState>(TripPlannerUiState.Idle)
    val uiState: StateFlow<TripPlannerUiState> = _uiState.asStateFlow()

    fun findTrip(from: String, to: String) {
        if (from.isBlank() || to.isBlank()) return

        viewModelScope.launch {
            _uiState.value = TripPlannerUiState.Loading
            try {
                val routes = repository.getRoutes()
                val path = planTrip(routes, from.trim(), to.trim())
                _uiState.value = if (path != null) {
                    TripPlannerUiState.Success(path, path.sumOf { it.averageFare })
                } else {
                    TripPlannerUiState.NotFound
                }
            } catch (e: Exception) {
                _uiState.value = TripPlannerUiState.Error(e.message ?: "Failed to plan trip")
            }
        }
    }

    fun reset() {
        _uiState.value = TripPlannerUiState.Idle
    }

    companion object {
        /**
         * Breadth-first search over routes-as-edges. Each route connects its
         * origin to its destination; we look for the shortest chain (fewest
         * legs, up to [MAX_HOPS]) that gets from a place matching [from] to a
         * place matching [to]. Matching is substring/case-insensitive so
         * "Town" matches "Nairobi Town Stage", etc.
         *
         * This is intentionally simple (no fare-optimal search, no handling
         * of routes with identical origin/destination text but different
         * SACCOs beyond "first one found") — good enough for a first version
         * over a modest route set.
         */
        fun planTrip(routes: List<Route>, from: String, to: String): List<Route>? {
            val queue: ArrayDeque<List<Route>> = ArrayDeque()
            val visitedPlaces = mutableSetOf<String>()

            routes.filter { it.origin.contains(from, ignoreCase = true) }
                .forEach { queue.addLast(listOf(it)) }

            while (queue.isNotEmpty()) {
                val path = queue.removeFirst()
                val lastLeg = path.last()

                if (lastLeg.destination.contains(to, ignoreCase = true)) {
                    return path
                }

                if (path.size >= MAX_HOPS) continue

                val currentPlace = lastLeg.destination.lowercase().trim()
                if (!visitedPlaces.add(currentPlace)) continue // already explored from here

                routes
                    .filter { it.origin.lowercase().trim() == currentPlace && it !in path }
                    .forEach { queue.addLast(path + it) }
            }

            return null
        }
    }
}
