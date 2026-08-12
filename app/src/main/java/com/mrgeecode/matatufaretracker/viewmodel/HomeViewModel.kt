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
    object Loading : HomeUiState()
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

    private fun loadFavorites() {
        viewModelScope.launch {
            try {
                val userId = authRepository.ensureSignedIn()
                _favoriteRouteIds.value = userRepository.getFavoriteRouteIds(userId).toSet()
            } catch (e: Exception) {
                // Favorites are a nice-to-have — a failure here shouldn't block the route list.
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        applyFilter()
    }

    fun onToggleShowFavoritesOnly() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
        applyFilter()
    }

    /** Toggles favorite status and (un)subscribes the device from that route's push topic. */
    fun toggleFavorite(routeId: String) {
        val isCurrentlyFavorite = _favoriteRouteIds.value.contains(routeId)
        val newValue = !isCurrentlyFavorite

        // Optimistic UI update
        _favoriteRouteIds.value = if (newValue) {
            _favoriteRouteIds.value + routeId
        } else {
            _favoriteRouteIds.value - routeId
        }
        applyFilter()

        viewModelScope.launch {
            try {
                val userId = authRepository.ensureSignedIn()
                userRepository.setFavorite(userId, routeId, newValue)

                val topic = topicForRoute(routeId)
                if (newValue) {
                    FirebaseMessaging.getInstance().subscribeToTopic(topic)
                } else {
                    FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
                }
            } catch (e: Exception) {
                // Roll back the optimistic update if the write failed.
                _favoriteRouteIds.value = if (newValue) {
                    _favoriteRouteIds.value - routeId
                } else {
                    _favoriteRouteIds.value + routeId
                }
                applyFilter()
            }
        }
    }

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
