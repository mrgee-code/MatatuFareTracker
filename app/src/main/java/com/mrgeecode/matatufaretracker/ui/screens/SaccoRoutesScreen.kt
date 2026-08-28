package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.ui.theme.DashboardStyle
import com.mrgeecode.matatufaretracker.ui.theme.FareYellow
import com.mrgeecode.matatufaretracker.viewmodel.SaccoRoutesUiState
import com.mrgeecode.matatufaretracker.viewmodel.SaccoRoutesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaccoRoutesScreen(
    saccoName: String,
    onBackClick: () -> Unit,
    onRouteClick: (String) -> Unit
) {
    val viewModel: SaccoRoutesViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return SaccoRoutesViewModel(saccoName = saccoName) as T
            }
        }
    )
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(saccoName, fontWeight = FontWeight.SemiBold) },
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
        when (val state = uiState) {
            is SaccoRoutesUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = FareYellow) }

            is SaccoRoutesUiState.Error -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { Text("Error: ${state.message}") }

            is SaccoRoutesUiState.Success -> {
                if (state.routes.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentAlignment = Alignment.Center
                    ) { Text("No routes found for this SACCO.") }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.routes, key = { it.id }) { route ->
                            SaccoRouteRow(route = route, onClick = { onRouteClick(route.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaccoRouteRow(route: Route, onClick: () -> Unit) {
    Card(
        shape = DashboardStyle.CardCorner,
        colors = DashboardStyle.cardColors(),
        elevation = DashboardStyle.cardElevation(),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = FareYellow)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(route.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Avg fare: KSh ${route.averageFare.toInt()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}