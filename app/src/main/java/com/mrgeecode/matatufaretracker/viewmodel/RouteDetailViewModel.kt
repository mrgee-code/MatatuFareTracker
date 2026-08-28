package com.mrgeecode.matatufaretracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.mrgeecode.matatufaretracker.data.model.FareReport
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.data.repository.AuthRepository
import com.mrgeecode.matatufaretracker.data.repository.FareRepository
import com.mrgeecode.matatufaretracker.data.repository.UserRepository
import com.mrgeecode.matatufaretracker.util.topicForRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class RouteDetailUiState {
    object Loading : RouteDetailUiState()
    data class Success(val route: Route, val reports: List<FareReport>) : RouteDetailUiState()
    object RouteDeleted : RouteDetailUiState()
    data class Error(val message: String) : RouteDetailUiState()
}

class RouteDetailViewModel(
    private val routeId: String,
    private val repository: FareRepository = FareRepository(),
    private val userRepository: UserRepository = UserRepository(),
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<RouteDetailUiState>(RouteDetailUiState.Loading)
    val uiState: StateFlow<RouteDetailUiState> = _uiState.asStateFlow()

    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite.asStateFlow()

    /** Current signed-in user's id. The UI uses this to decide whether to show
     *  edit/delete on a given report — only the original reporter can modify
     *  it. This is a UX nicety; the real enforcement is server-side in
     *  Firestore Security Rules, which is what actually blocks the write. */
    val currentUserId: String? get() = authRepository.currentUserId


    init {
        load()
        loadFavoriteStatus()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = RouteDetailUiState.Loading
            try {
                val route = repository.getRoute(routeId)
                if (route == null) {
                    _uiState.value = RouteDetailUiState.Error("Route not found")
                    return@launch
                }
                val reports = repository.getFareReports(routeId)
                _uiState.value = RouteDetailUiState.Success(route, reports)
            } catch (e: Exception) {
                _uiState.value = RouteDetailUiState.Error(e.message ?: "Failed to load route")
            }
        }
    }

    private fun loadFavoriteStatus() {
        viewModelScope.launch {
            try {
                val userId = authRepository.currentUserId ?: return@launch
                _isFavorite.value = routeId in userRepository.getFavoriteRouteIds(userId)
            } catch (e: Exception) {
                // Non-critical — leave as not-favorited if this fails.
            }
        }
    }

    fun toggleFavorite() {
        val newValue = !_isFavorite.value
        _isFavorite.value = newValue // optimistic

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
                _isFavorite.value = !newValue // roll back
            }
        }
    }

    fun deleteRoute() {
        viewModelScope.launch {
            try {
                repository.deleteRoute(routeId)
                _uiState.value = RouteDetailUiState.RouteDeleted
            } catch (e: Exception) {
                _uiState.value = RouteDetailUiState.Error(e.message ?: "Failed to delete route")
            }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            try {
                repository.deleteFareReport(reportId, routeId)
                load()
            } catch (e: Exception) {
                _uiState.value = RouteDetailUiState.Error(e.message ?: "Failed to delete report")
            }
        }
    }
}