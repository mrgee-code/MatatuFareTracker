package com.mrgeecode.matatufaretracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.data.repository.FareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class SaccoRoutesUiState {
    object Loading : SaccoRoutesUiState()
    data class Success(val routes: List<Route>) : SaccoRoutesUiState()
    data class Error(val message: String) : SaccoRoutesUiState()
}

class SaccoRoutesViewModel(
    private val saccoName: String,
    private val repository: FareRepository = FareRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<SaccoRoutesUiState>(SaccoRoutesUiState.Loading)
    val uiState: StateFlow<SaccoRoutesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val matching = repository.getRoutes().filter { it.saccoName.trim() == saccoName.trim() }
                _uiState.value = SaccoRoutesUiState.Success(matching)
            } catch (e: Exception) {
                _uiState.value = SaccoRoutesUiState.Error(e.message ?: "Failed to load routes")
            }
        }
    }
}
