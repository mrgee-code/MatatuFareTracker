package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrgeecode.matatufaretracker.data.model.TimeOfDay
import com.mrgeecode.matatufaretracker.viewmodel.ReportFareViewModel
import com.mrgeecode.matatufaretracker.viewmodel.SaveState

@Composable
fun ReportFareScreen(
    routeId: String,
    reportId: String?,
    onBackClick: () -> Unit,
    onSaved: () -> Unit
) {
    val viewModel: ReportFareViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return ReportFareViewModel(routeId = routeId, existingReportId = reportId) as T
            }
        }
    )

    val saveState by viewModel.saveState.collectAsState()
    val existingReport by viewModel.existingReport.collectAsState()

    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var timeOfDay by remember { mutableStateOf(TimeOfDay.MORNING.name) }

    LaunchedEffect(existingReport) {
        existingReport?.let {
            amountText = it.amount.toInt().toString()
            note = it.note
            timeOfDay = it.timeOfDay
        }
    }

    LaunchedEffect(saveState) {
        if (saveState is SaveState.Saved) onSaved()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.isEditing) "Edit Fare Report" else "Report a Fare") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount paid (KSh)") },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Time of day",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp)
            )
            TimeOfDay.entries.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = timeOfDay == option.name,
                            onClick = { timeOfDay = option.name }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    RadioButton(
                        selected = timeOfDay == option.name,
                        onClick = { timeOfDay = option.name }
                    )
                    Text(
                        option.name.lowercase().replaceFirstChar { it.uppercase() },
                        modifier = Modifier.padding(start = 8.dp, top = 12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional, e.g. rain hike)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )

            if (saveState is SaveState.Error) {
                Text(
                    text = (saveState as SaveState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount != null) viewModel.save(amount, note, timeOfDay)
                },
                enabled = saveState !is SaveState.Saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
            ) {
                Text(if (viewModel.isEditing) "Save changes" else "Submit")
            }
        }
    }
}
