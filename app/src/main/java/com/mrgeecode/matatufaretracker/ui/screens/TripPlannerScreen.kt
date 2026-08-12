package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.viewmodel.TripPlannerUiState
import com.mrgeecode.matatufaretracker.viewmodel.TripPlannerViewModel

@Composable
fun TripPlannerScreen(
    onBackClick: () -> Unit,
    viewModel: TripPlannerViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var from by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Plan a Trip") },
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
                value = from,
                onValueChange = { from = it },
                label = { Text("From (e.g. Town)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = to,
                onValueChange = { to = it },
                label = { Text("To (e.g. Kikuyu)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
            Button(
                onClick = { viewModel.findTrip(from, to) },
                enabled = from.isNotBlank() && to.isNotBlank() && uiState !is TripPlannerUiState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text("Find trip")
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 16.dp))

            when (val state = uiState) {
                is TripPlannerUiState.Idle -> Text(
                    "Enter a starting point and destination. If there's no direct route, " +
                        "we'll try to chain up to 3 routes together.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                is TripPlannerUiState.Loading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                is TripPlannerUiState.NotFound -> Text(
                    "Couldn't find a route connecting those two places within 3 legs. " +
                        "Try different wording, or check the SACCO directory.",
                    color = MaterialTheme.colorScheme.error
                )

                is TripPlannerUiState.Error -> Text(
                    "Something went wrong: ${state.message}",
                    color = MaterialTheme.colorScheme.error
                )

                is TripPlannerUiState.Success -> TripItinerary(legs = state.legs, totalFare = state.totalFare)
            }
        }
    }
}

@Composable
private fun TripItinerary(legs: List<Route>, totalFare: Double) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            if (legs.size == 1) "Direct route found" else "${legs.size}-leg journey found",
            style = MaterialTheme.typography.titleMedium
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 8.dp))

        legs.forEachIndexed { index, route ->
            LegCard(route = route, legNumber = index + 1)
            if (index != legs.lastIndex) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Estimated total fare", style = MaterialTheme.typography.titleMedium)
                Text(
                    "KSh ${totalFare.toInt()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun LegCard(route: Route, legNumber: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Leg $legNumber", style = MaterialTheme.typography.labelSmall)
            Text(route.displayName, style = MaterialTheme.typography.titleMedium)
            if (route.saccoName.isNotBlank()) {
                Text(route.saccoName, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                "KSh ${route.averageFare.toInt()}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
