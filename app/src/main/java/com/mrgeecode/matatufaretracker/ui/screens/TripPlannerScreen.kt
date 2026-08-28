package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.ui.theme.DashboardStyle
import com.mrgeecode.matatufaretracker.ui.theme.FareBlack
import com.mrgeecode.matatufaretracker.ui.theme.FareYellow
import com.mrgeecode.matatufaretracker.viewmodel.TripPlannerUiState
import com.mrgeecode.matatufaretracker.viewmodel.TripPlannerViewModel

@OptIn(ExperimentalMaterial3Api::class)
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
                title = { Text("Plan a Trip", fontWeight = FontWeight.SemiBold) },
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
                        value = from,
                        onValueChange = { from = it },
                        label = { Text("From (e.g. Town)") },
                        shape = DashboardStyle.SmallCardCorner,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = to,
                        onValueChange = { to = it },
                        label = { Text("To (e.g. Kikuyu)") },
                        shape = DashboardStyle.SmallCardCorner,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    )
                    Button(
                        onClick = { viewModel.findTrip(from, to) },
                        enabled = from.isNotBlank() && to.isNotBlank() && uiState !is TripPlannerUiState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FareYellow,
                            contentColor = FareBlack
                        ),
                        shape = DashboardStyle.PillCorner,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                    ) {
                        Text("Find trip", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (val state = uiState) {
                is TripPlannerUiState.Idle -> Text(
                    "Enter a starting point and destination. If there's no direct route, " +
                            "we'll try to chain up to 3 routes together.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                is TripPlannerUiState.Loading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = FareYellow) }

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
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))

        legs.forEachIndexed { index, route ->
            LegCard(route = route, legNumber = index + 1)
            if (index != legs.lastIndex) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }

        Card(
            shape = DashboardStyle.CardCorner,
            colors = CardDefaults.cardColors(containerColor = FareYellow),
            elevation = DashboardStyle.cardElevation(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Estimated total fare",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FareBlack
                )
                Text(
                    "KSh ${totalFare.toInt()}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = FareBlack
                )
            }
        }
    }
}

@Composable
private fun LegCard(route: Route, legNumber: Int) {
    Card(
        shape = DashboardStyle.SmallCardCorner,
        colors = DashboardStyle.cardColors(),
        elevation = DashboardStyle.cardElevation(),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                "LEG $legNumber",
                style = MaterialTheme.typography.labelSmall,
                color = FareYellow,
                fontWeight = FontWeight.Bold
            )
            Text(route.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (route.saccoName.isNotBlank()) {
                Text(
                    route.saccoName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Text(
                "KSh ${route.averageFare.toInt()}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = FareBlack,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}