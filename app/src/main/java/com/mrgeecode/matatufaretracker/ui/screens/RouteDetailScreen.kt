package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrgeecode.matatufaretracker.data.model.FareReport
import com.mrgeecode.matatufaretracker.data.model.TRUSTED_REPORTER_THRESHOLD
import com.mrgeecode.matatufaretracker.ui.components.FareTrendChart
import com.mrgeecode.matatufaretracker.ui.theme.DashboardBadge
import com.mrgeecode.matatufaretracker.ui.theme.DashboardStyle
import com.mrgeecode.matatufaretracker.ui.theme.FareBlack
import com.mrgeecode.matatufaretracker.ui.theme.FareGreen
import com.mrgeecode.matatufaretracker.ui.theme.FareRed
import com.mrgeecode.matatufaretracker.ui.theme.FareYellow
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
    val currentUserId = viewModel.currentUserId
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
                title = { Text("Route Detail", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleFavorite() }) {
                        Icon(
                            if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites"
                        )
                    }
                    IconButton(onClick = { onEditRouteClick(routeId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit route")
                    }
                    IconButton(onClick = { showDeleteRouteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete route")
                    }
                },
                colors = DashboardStyle.brandedTopBarColors()
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onReportFareClick(routeId, null) },
                containerColor = FareYellow,
                contentColor = FareBlack
            ) {
                Icon(Icons.Default.Add, contentDescription = "Report a fare")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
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
                        // Header stat card
                        Card(
                            shape = DashboardStyle.CardCorner,
                            colors = DashboardStyle.cardColors(),
                            elevation = DashboardStyle.cardElevation(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.DirectionsBus,
                                        contentDescription = null,
                                        tint = FareYellow,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        state.route.displayName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (state.route.saccoName.isNotBlank()) {
                                    Text(
                                        state.route.saccoName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                if (state.route.stageName.isNotBlank()) {
                                    Text(
                                        state.route.stageName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "KSh ${state.route.averageFare.toInt()}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FareBlack
                                    )
                                    Text(
                                        " avg fare",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    HikeBadge(hikeStatus)
                                }

                                if (state.reports.size >= 2) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        "Fare trend (oldest → newest)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                    FareTrendChart(
                                        reportsNewestFirst = state.reports,
                                        averageFare = state.route.averageFare,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        "Recent reports",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    if (state.reports.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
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
                                    "No fare reports yet. Tap + to add the first one.",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.reports, key = { it.id }) { report ->
                                FareReportRow(
                                    report = report,
                                    isOwnReport = report.userId == currentUserId,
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
                }) { Text("Delete", color = FareRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteRouteDialog = false }) { Text("Cancel") }
            },
            shape = DashboardStyle.CardCorner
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
                }) { Text("Delete", color = FareRed) }
            },
            dismissButton = {
                TextButton(onClick = { reportPendingDeletion = null }) { Text("Cancel") }
            },
            shape = DashboardStyle.CardCorner
        )
    }
}

@Composable
private fun HikeBadge(status: FareHikeStatus?) {
    when (status) {
        // Flame = fare running hot (hiked), snowflake = fare running cold (dropped).
        // Colors unchanged: red for hiked, green for dropped.
        is FareHikeStatus.Hiked -> DashboardBadge(
            icon = Icons.Default.Whatshot,
            label = "Hiked +${status.percentAbove}%",
            color = FareRed
        )
        is FareHikeStatus.Dropped -> DashboardBadge(
            icon = Icons.Default.AcUnit,
            label = "Down ${status.percentBelow}%",
            color = FareGreen
        )
        else -> Unit // Normal or not enough data — no badge
    }
}

@Composable
private fun LoadingBox(padding: PaddingValues) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center
    ) { CircularProgressIndicator(color = FareYellow) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FareReportRow(
    report: FareReport,
    isOwnReport: Boolean,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (isOwnReport && value == SwipeToDismissBoxValue.EndToStart) {
                onRequestDelete()
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = isOwnReport,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(FareRed, DashboardStyle.SmallCardCorner),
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
        Card(
            shape = DashboardStyle.SmallCardCorner,
            colors = DashboardStyle.cardColors(),
            elevation = DashboardStyle.cardElevation(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "KSh ${report.amount.toInt()} · ${report.timeOfDay.lowercase().replaceFirstChar { it.uppercase() }}",
                            fontWeight = FontWeight.SemiBold
                        )
                        if (report.reporterReportCount >= TRUSTED_REPORTER_THRESHOLD) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Default.Verified,
                                contentDescription = "Trusted reporter",
                                tint = FareYellow,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    if (report.note.isNotBlank()) {
                        Text(
                            report.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                        )
                    }
                    val timeAgo = relativeTime(report.createdAt)
                    if (timeAgo.isNotEmpty()) {
                        Text(
                            timeAgo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
                if (isOwnReport) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit report")
                    }
                    IconButton(onClick = onRequestDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete report", tint = FareRed)
                    }
                }
            }
        }
    }
}