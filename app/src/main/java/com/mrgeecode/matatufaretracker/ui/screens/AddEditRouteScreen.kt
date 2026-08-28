package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrgeecode.matatufaretracker.ui.theme.DashboardStyle
import com.mrgeecode.matatufaretracker.ui.theme.FareBlack
import com.mrgeecode.matatufaretracker.ui.theme.FareYellow
import com.mrgeecode.matatufaretracker.viewmodel.AddEditRouteViewModel
import com.mrgeecode.matatufaretracker.viewmodel.SaveState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditRouteScreen(
    routeId: String?,
    onBackClick: () -> Unit,
    onSaved: () -> Unit
) {
    val viewModel: AddEditRouteViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return AddEditRouteViewModel(existingRouteId = routeId) as T
            }
        }
    )

    val saveState by viewModel.saveState.collectAsState()
    val existingRoute by viewModel.route.collectAsState()

    var origin by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var stageName by remember { mutableStateOf("") }
    var saccoName by remember { mutableStateOf("") }

    LaunchedEffect(existingRoute) {
        existingRoute?.let {
            origin = it.origin
            destination = it.destination
            stageName = it.stageName
            saccoName = it.saccoName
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
                        if (viewModel.isEditing) "Edit Route" else "Add Route",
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
                    Text(
                        "Route details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FareBlack
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = origin,
                        onValueChange = { origin = it },
                        label = { Text("Origin (e.g. Town)") },
                        shape = DashboardStyle.SmallCardCorner,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = destination,
                        onValueChange = { destination = it },
                        label = { Text("Destination (e.g. Rongai)") },
                        shape = DashboardStyle.SmallCardCorner,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    )
                    OutlinedTextField(
                        value = stageName,
                        onValueChange = { stageName = it },
                        label = { Text("Stage name (optional)") },
                        shape = DashboardStyle.SmallCardCorner,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    )
                    OutlinedTextField(
                        value = saccoName,
                        onValueChange = { saccoName = it },
                        label = { Text("SACCO / operator (optional, e.g. Rongai Shuttle)") },
                        shape = DashboardStyle.SmallCardCorner,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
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
                onClick = { viewModel.save(origin, destination, stageName, saccoName) },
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
                if (saveState is SaveState.Saving) {
                    CircularProgressIndicator(
                        color = FareBlack,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                Text(
                    if (viewModel.isEditing) "Save changes" else "Add route",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}