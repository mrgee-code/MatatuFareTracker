package com.mrgeecode.matatufaretracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.data.repository.AuthRepository
import com.mrgeecode.matatufaretracker.data.repository.FareRepository
import com.mrgeecode.matatufaretracker.data.repository.UserRepository
import com.mrgeecode.matatufaretracker.util.topicForRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class HomeUiState {
    data object Loading : HomeUiState()
    data class Success(val routes: List<Route>, val isFiltered: Boolean) : HomeUiState()
    data class Error(val message: String) : HomeUiState()
}

class HomeViewModel(
    private val repository: FareRepository = FareRepository(),
    private val userRepository: UserRepository = UserRepository(),
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private var allRoutes: List<Route> = emptyList()

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _favoriteRouteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteRouteIds: StateFlow<Set<String>> = _favoriteRouteIds.asStateFlow()

    private val _showFavoritesOnly = MutableStateFlow(false)
    val showFavoritesOnly: StateFlow<Boolean> = _showFavoritesOnly.asStateFlow()

    init {
        loadRoutes()
        loadFavorites()
    }

    /** Loads all routes from the repository and applies current filtering options. */
    fun loadRoutes() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            try {
                allRoutes = repository.getRoutes()
                applyFilter()
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.message ?: "Failed to load routes")
            }
        }
    }

    /** Loads user's favorite routes. Fails gracefully if offline or unauthenticated. */
    private fun loadFavorites() {
        viewModelScope.launch {
            try {
                val userId = authRepository.currentUserId ?: return@launch
                _favoriteRouteIds.value = userRepository.getFavoriteRouteIds(userId).toSet()
            } catch (e: Exception) {
                // Non-blocking: failure here shouldn't disrupt the route list display.
            }
        }
    }

    /** Updates the active search keyword and triggers filtering. */
    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        applyFilter()
    }

    /** Toggles the filter view between all routes and only user-favorited routes. */
    fun onToggleShowFavoritesOnly() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
        applyFilter()
    }

    /**
     * Toggles favorite status with an optimistic UI update, syncs with backend,
     * and manages push notification topic subscriptions. Rolls back on failure.
     */
    fun toggleFavorite(routeId: String) {
        val isCurrentlyFavorite = _favoriteRouteIds.value.contains(routeId)
        val newValue = !isCurrentlyFavorite

        // 1. Perform optimistic UI update
        updateLocalFavorites(routeId, newValue)

        viewModelScope.launch {
            try {
                val userId = authRepository.currentUserId ?: return@launch
                userRepository.setFavorite(userId, routeId, newValue)

                val topic = topicForRoute(routeId)
                if (newValue) {
                    FirebaseMessaging.getInstance().subscribeToTopic(topic)
                } else {
                    FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
                }
            } catch (e: Exception) {
                // 2. Roll back the optimistic update if network/database call fails
                updateLocalFavorites(routeId, isCurrentlyFavorite)
            }
        }
    }

    /** Helper function to update the local favorite IDs set and re-apply filters. */
    private fun updateLocalFavorites(routeId: String, isFavorite: Boolean) {
        _favoriteRouteIds.value = if (isFavorite) {
            _favoriteRouteIds.value + routeId
        } else {
            _favoriteRouteIds.value - routeId
        }
        applyFilter()
    }

    /** Applies search queries and favorites filtering logic against the master route list. */
    private fun applyFilter() {
        val query = _searchQuery.value.trim()
        var filtered = allRoutes

        if (_showFavoritesOnly.value) {
            filtered = filtered.filter { it.id in _favoriteRouteIds.value }
        }

        if (query.isNotBlank()) {
            filtered = filtered.filter { route ->
                route.origin.contains(query, ignoreCase = true) ||
                        route.destination.contains(query, ignoreCase = true) ||
                        route.stageName.contains(query, ignoreCase = true) ||
                        route.saccoName.contains(query, ignoreCase = true)
            }
        }

        _uiState.value = HomeUiState.Success(
            routes = filtered,
            isFiltered = query.isNotBlank() || _showFavoritesOnly.value
        )
    }
}