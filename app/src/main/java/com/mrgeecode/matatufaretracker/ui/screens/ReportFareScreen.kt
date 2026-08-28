package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrgeecode.matatufaretracker.data.model.TimeOfDay
import com.mrgeecode.matatufaretracker.ui.theme.DashboardStyle
import com.mrgeecode.matatufaretracker.ui.theme.FareBlack
import com.mrgeecode.matatufaretracker.ui.theme.FareYellow
import com.mrgeecode.matatufaretracker.viewmodel.ReportFareViewModel
import com.mrgeecode.matatufaretracker.viewmodel.SaveState

@OptIn(ExperimentalMaterial3Api::class)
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
                title = {
                    Text(
                        if (viewModel.isEditing) "Edit Fare Report" else "Report a Fare",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = DashboardStyle.brandedTopBarColors()
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Card(
                shape = DashboardStyle.CardCorner,
                colors = DashboardStyle.cardColors(),
                elevation = DashboardStyle.cardElevation(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount paid (KSh)") },
                        shape = DashboardStyle.SmallCardCorner,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        "Time of day",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FareBlack,
                        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                    )

                    // Top-to-bottom stack: Morning, Afternoon, Evening, Night
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimeOfDay.entries.forEach { option ->
                            val selected = timeOfDay == option.name
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = selected,
                                        onClick = { timeOfDay = option.name }
                                    )
                                    .background(
                                        if (selected) FareYellow else MaterialTheme.colorScheme.surfaceVariant,
                                        DashboardStyle.SmallCardCorner
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    option.name.lowercase().replaceFirstChar { it.uppercase() },
                                    color = if (selected) FareBlack else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (optional, e.g. rain hike)") },
                        shape = DashboardStyle.SmallCardCorner,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                    )

                    if (saveState is SaveState.Error) {
                        Text(
                            text = (saveState as SaveState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount != null) viewModel.save(amount, note, timeOfDay)
                },
                enabled = saveState !is SaveState.Saving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FareYellow,
                    contentColor = FareBlack
                ),
                shape = DashboardStyle.PillCorner,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
            ) {
                Text(
                    if (viewModel.isEditing) "Save changes" else "Submit",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}