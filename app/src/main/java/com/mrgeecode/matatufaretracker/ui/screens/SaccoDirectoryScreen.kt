package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.background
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
import com.mrgeecode.matatufaretracker.ui.theme.DashboardStyle
import com.mrgeecode.matatufaretracker.ui.theme.FareYellow
import com.mrgeecode.matatufaretracker.viewmodel.SaccoDirectoryUiState
import com.mrgeecode.matatufaretracker.viewmodel.SaccoDirectoryViewModel
import com.mrgeecode.matatufaretracker.viewmodel.SaccoSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaccoDirectoryScreen(
    onBackClick: () -> Unit,
    onSaccoClick: (String) -> Unit,
    viewModel: SaccoDirectoryViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SACCO Directory", fontWeight = FontWeight.SemiBold) },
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
            is SaccoDirectoryUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = FareYellow) }

            is SaccoDirectoryUiState.Error -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { Text("Error: ${state.message}") }

            is SaccoDirectoryUiState.Success -> {
                if (state.saccos.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.DirectionsBus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No SACCOs yet. Add one when creating or editing a route.",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.saccos, key = { it.name }) { sacco ->
                            SaccoCard(sacco = sacco, onClick = { onSaccoClick(sacco.name) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaccoCard(sacco: SaccoSummary, onClick: () -> Unit) {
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
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(FareYellow.copy(alpha = 0.18f), DashboardStyle.SmallCardCorner),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = FareYellow)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(sacco.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${sacco.routeCount} route${if (sacco.routeCount == 1) "" else "s"} · Avg KSh ${sacco.averageFare.toInt()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}