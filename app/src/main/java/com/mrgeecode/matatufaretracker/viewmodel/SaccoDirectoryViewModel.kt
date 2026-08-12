package com.mrgeecode.matatufaretracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.data.repository.FareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SaccoSummary(
    val name: String,
    val routes: List<Route>
) {
    val routeCount: Int get() = routes.size
    val averageFare: Double get() = if (routes.isEmpty()) 0.0 else routes.map { it.averageFare }.average()
}

sealed class SaccoDirectoryUiState {
    object Loading : SaccoDirectoryUiState()
    data class Success(val saccos: List<SaccoSummary>) : SaccoDirectoryUiState()
    data class Error(val message: String) : SaccoDirectoryUiState()
}

/**
 * SACCOs aren't a separate Firestore collection — they're derived by grouping
 * routes on their `saccoName` field. Keeps the data model simple (one write
 * path: the route form) while still giving a browsable directory.
 */
class SaccoDirectoryViewModel(
    private val repository: FareRepository = FareRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<SaccoDirectoryUiState>(SaccoDirectoryUiState.Loading)
    val uiState: StateFlow<SaccoDirectoryUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = SaccoDirectoryUiState.Loading
            try {
                val routes = repository.getRoutes()
                val grouped = routes
                    .filter { it.saccoName.isNotBlank() }
                    .groupBy { it.saccoName.trim() }
                    .map { (name, routesForSacco) -> SaccoSummary(name, routesForSacco) }
                    .sortedBy { it.name.lowercase() }
                _uiState.value = SaccoDirectoryUiState.Success(grouped)
            } catch (e: Exception) {
                _uiState.value = SaccoDirectoryUiState.Error(e.message ?: "Failed to load SACCOs")
            }
        }
    }
}
