package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrgeecode.matatufaretracker.data.model.FareReport
import com.mrgeecode.matatufaretracker.data.model.TRUSTED_REPORTER_THRESHOLD
import com.mrgeecode.matatufaretracker.ui.components.FareTrendChart
import com.mrgeecode.matatufaretracker.util.FareHikeStatus
import com.mrgeecode.matatufaretracker.util.detectFareHike
import com.mrgeecode.matatufaretracker.util.relativeTime
import com.mrgeecode.matatufaretracker.viewmodel.RouteDetailUiState
import com.mrgeecode.matatufaretracker.viewmodel.RouteDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailScreen(
    routeId: String,
    onBackClick: () -> Unit,
    onReportFareClick: (routeId: String, reportId: String?) -> Unit,
    onEditRouteClick: (routeId: String) -> Unit
) {
    val viewModel: RouteDetailViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return RouteDetailViewModel(routeId = routeId) as T
            }
        }
    )

    val uiState by viewModel.uiState.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    var showDeleteRouteDialog by remember { mutableStateOf(false) }
    var reportPendingDeletion by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState) {
        if (uiState is RouteDetailUiState.RouteDeleted) onBackClick()
    }
    LaunchedEffect(Unit) {
        viewModel.load()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Route Detail") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleFavorite() }) {
                        Icon(
                            if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { onEditRouteClick(routeId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit route")
                    }
                    IconButton(onClick = { showDeleteRouteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete route")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onReportFareClick(routeId, null) }) {
                Icon(Icons.Default.Add, contentDescription = "Report a fare")
            }
        }
    ) { padding ->
        when (val state = uiState) {
            is RouteDetailUiState.Loading -> LoadingBox(padding)
            is RouteDetailUiState.RouteDeleted -> LoadingBox(padding)
            is RouteDetailUiState.Error -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { Text("Error: ${state.message}") }

            is RouteDetailUiState.Success -> {
                val hikeStatus = detectFareHike(state.reports, state.route.averageFare)

                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(state.route.displayName, style = MaterialTheme.typography.titleLarge)
                        if (state.route.saccoName.isNotBlank()) {
                            Text(
                                state.route.saccoName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (state.route.stageName.isNotBlank()) {
                            Text(state.route.stageName, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Average fare: KSh ${state.route.averageFare.toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            HikeBadge(hikeStatus)
                        }

                        if (state.reports.size >= 2) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Fare trend (oldest → newest)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            FareTrendChart(
                                reportsNewestFirst = state.reports,
                                averageFare = state.route.averageFare,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    Text(
                        "Recent reports",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    if (state.reports.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No fare reports yet. Tap + to add the first one.")
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.reports, key = { it.id }) { report ->
                                FareReportRow(
                                    report = report,
                                    onEdit = { onReportFareClick(routeId, report.id) },
                                    onRequestDelete = { reportPendingDeletion = report.id }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteRouteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteRouteDialog = false },
            title = { Text("Delete this route?") },
            text = { Text("This removes the route and all its fare reports. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteRouteDialog = false
                    viewModel.deleteRoute()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteRouteDialog = false }) { Text("Cancel") }
            }
        )
    }

    reportPendingDeletion?.let { reportId ->
        AlertDialog(
            onDismissRequest = { reportPendingDeletion = null },
            title = { Text("Delete this report?") },
            text = { Text("This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteReport(reportId)
                    reportPendingDeletion = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { reportPendingDeletion = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HikeBadge(status: FareHikeStatus?) {
    when (status) {
        is FareHikeStatus.Hiked -> Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                Icons.Default.TrendingUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.width(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                "Hiked +${status.percentAbove}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        is FareHikeStatus.Dropped -> Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                Icons.Default.TrendingDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.width(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                "Down ${status.percentBelow}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        else -> Unit // Normal or not enough data — no badge
    }
}

@Composable
private fun LoadingBox(padding: PaddingValues) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center
    ) { CircularProgressIndicator() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FareReportRow(
    report: FareReport,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onRequestDelete()
            }
            // Always snap back — actual removal happens if/when the
            // confirmation dialog is accepted (row then disappears because
            // it's removed from the underlying list, not because of this swipe).
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.error),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete report",
                    tint = Color.White,
                    modifier = Modifier.padding(end = 20.dp)
                )
            }
        }
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("KSh ${report.amount.toInt()} · ${report.timeOfDay.lowercase().replaceFirstChar { it.uppercase() }}")
                        if (report.reporterReportCount >= TRUSTED_REPORTER_THRESHOLD) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Default.Verified,
                                contentDescription = "Trusted reporter",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(14.dp)
                            )
                        }
                    }
                    if (report.note.isNotBlank()) {
                        Text(report.note, style = MaterialTheme.typography.bodyMedium)
                    }
                    val timeAgo = relativeTime(report.createdAt)
                    if (timeAgo.isNotEmpty()) {
                        Text(
                            timeAgo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit report")
                }
                IconButton(onClick = onRequestDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete report")
                }
            }
        }
    }
}
