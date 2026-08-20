package com.mrgeecode.matatufaretracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrgeecode.matatufaretracker.data.model.FareReport
import com.mrgeecode.matatufaretracker.data.repository.AuthRepository
import com.mrgeecode.matatufaretracker.data.repository.FareRepository
import com.mrgeecode.matatufaretracker.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReportFareViewModel(
    private val routeId: String,
    private val existingReportId: String? = null,
    private val repository: FareRepository = FareRepository(),
    private val authRepository: AuthRepository = AuthRepository(),
    private val userRepository: UserRepository = UserRepository()
) : ViewModel() {

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    private val _existingReport = MutableStateFlow<FareReport?>(null)
    val existingReport: StateFlow<FareReport?> = _existingReport.asStateFlow()

    val isEditing: Boolean get() = existingReportId != null

    init {
        existingReportId?.let { reportId ->
            viewModelScope.launch {
                val report = repository.getFareReports(routeId).find { it.id == reportId }
                _existingReport.value = report
            }
        }
    }

    fun save(amount: Double, note: String, timeOfDay: String) {
        viewModelScope.launch {
            _saveState.value = SaveState.Saving
            try {
                if (existingReportId != null) {
                    repository.updateFareReport(existingReportId, routeId, amount, note, timeOfDay)
                } else {
                    val userId = authRepository.currentUserId
                    if (userId == null) {
                        _saveState.value = SaveState.Error("User not signed in")
                        return@launch
                    }
                    // Bump the reporter's trust score and snapshot it onto the
                    // report itself, so the UI can show a "Trusted" badge later
                    // without an extra join back to the users collection.
                    val reportCount = userRepository.incrementReportCount(userId)
                    repository.submitFareReport(
                        FareReport(
                            routeId = routeId,
                            userId = userId,
                            amount = amount,
                            note = note,
                            timeOfDay = timeOfDay,
                            reporterReportCount = reportCount
                        )
                    )
                }
                _saveState.value = SaveState.Saved
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Failed to submit fare")
            }
        }
    }
}