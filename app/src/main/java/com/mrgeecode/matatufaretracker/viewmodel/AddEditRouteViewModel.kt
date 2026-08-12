package com.mrgeecode.matatufaretracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.data.repository.FareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class SaveState {
    object Idle : SaveState()
    object Saving : SaveState()
    object Saved : SaveState()
    data class Error(val message: String) : SaveState()
}

class AddEditRouteViewModel(
    private val repository: FareRepository = FareRepository(),
    private val existingRouteId: String? = null
) : ViewModel() {

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    private val _route = MutableStateFlow<Route?>(null)
    val route: StateFlow<Route?> = _route.asStateFlow()

    val isEditing: Boolean get() = existingRouteId != null

    init {
        existingRouteId?.let { loadRoute(it) }
    }

    private fun loadRoute(routeId: String) {
        viewModelScope.launch {
            _route.value = repository.getRoute(routeId)
        }
    }

    fun save(origin: String, destination: String, stageName: String, saccoName: String) {
        if (origin.isBlank() || destination.isBlank()) {
            _saveState.value = SaveState.Error("Origin and destination are required")
            return
        }
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                if (existingRouteId != null) {
                    repository.updateRoute(existingRouteId, origin, destination, stageName, saccoName)
                } else {
                    repository.addRoute(
                        Route(origin = origin, destination = destination, stageName = stageName, saccoName = saccoName)
                    )
                }
                _saveState.value = SaveState.Saved
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Failed to save route")
            }
        }
    }
}
