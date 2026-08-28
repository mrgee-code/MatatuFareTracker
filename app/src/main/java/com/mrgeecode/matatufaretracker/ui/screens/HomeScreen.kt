package com.mrgeecode.matatufaretracker.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mrgeecode.matatufaretracker.data.model.Route
import com.mrgeecode.matatufaretracker.data.repository.AuthRepository
import com.mrgeecode.matatufaretracker.ui.theme.DashboardStyle
import com.mrgeecode.matatufaretracker.ui.theme.FareBlack
import com.mrgeecode.matatufaretracker.ui.theme.FareYellow
import com.mrgeecode.matatufaretracker.viewmodel.HomeUiState
import com.mrgeecode.matatufaretracker.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onRouteClick: (String) -> Unit,
    onAddRouteClick: () -> Unit,
    onSaccoDirectoryClick: () -> Unit,
    onTripPlannerClick: () -> Unit,
    onSignOutClick: () -> Unit,
    authRepository: AuthRepository = remember { AuthRepository() },
    viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val favoriteRouteIds by viewModel.favoriteRouteIds.collectAsState()
    val showFavoritesOnly by viewModel.showFavoritesOnly.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadRoutes()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Matatu Fare Tracker", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = onTripPlannerClick) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Plan a trip")
                    }
                    IconButton(onClick = onSaccoDirectoryClick) {
                        Icon(Icons.Default.DirectionsBus, contentDescription = "SACCO directory")
                    }
                    IconButton(
                        onClick = {
                            authRepository.signOut()
                            onSignOutClick()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sign Out"
                        )
                    }
                },
                colors = DashboardStyle.brandedTopBarColors()
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddRouteClick,
                containerColor = FareYellow,
                contentColor = FareBlack
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add route")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = { Text("Search routes, SACCOs, e.g. Rongai") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = DashboardStyle.PillCorner,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            FilterChip(
                selected = showFavoritesOnly,
                onClick = viewModel::onToggleShowFavoritesOnly,
                label = { Text("Favorites only") },
                leadingIcon = {
                    Icon(
                        if (showFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = FareYellow,
                    selectedLabelColor = FareBlack,
                    selectedLeadingIconColor = FareBlack
                ),
                shape = DashboardStyle.PillCorner,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            when (val state = uiState) {
                is HomeUiState.Loading -> LoadingState()
                is HomeUiState.Error -> ErrorState(state.message)
                is HomeUiState.Success -> RouteList(
                    routes = state.routes,
                    isFiltered = state.isFiltered,
                    favoriteRouteIds = favoriteRouteIds,
                    onRouteClick = onRouteClick,
                    onToggleFavorite = viewModel::toggleFavorite
                )
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = FareYellow)
    }
}

@Composable
private fun ErrorState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Something went wrong: $message", color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun RouteList(
    routes: List<Route>,
    isFiltered: Boolean,
    favoriteRouteIds: Set<String>,
    onRouteClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    if (routes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.DirectionsBus,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    if (isFiltered) "No routes match." else "No routes yet. Tap + to add one.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(routes, key = { it.id }) { route ->
            RouteCard(
                route = route,
                isFavorite = route.id in favoriteRouteIds,
                onClick = { onRouteClick(route.id) },
                onToggleFavorite = { onToggleFavorite(route.id) }
            )
        }
    }
}

@Composable
private fun RouteCard(
    route: Route,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        shape = DashboardStyle.CardCorner,
        colors = DashboardStyle.cardColors(),
        elevation = DashboardStyle.cardElevation(),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .padding(end = 0.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.DirectionsBus,
                    contentDescription = null,
                    tint = FareYellow
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = route.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (route.saccoName.isNotBlank()) {
                    Text(
                        text = route.saccoName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                } else if (route.stageName.isNotBlank()) {
                    Text(
                        text = route.stageName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Text(
                    text = "KSh ${route.averageFare.toInt()}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = FareBlack,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (isFavorite) FareYellow else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
            }
        }
    }
}