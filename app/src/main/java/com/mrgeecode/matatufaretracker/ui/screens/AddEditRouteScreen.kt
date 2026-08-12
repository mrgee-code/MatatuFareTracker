package com.mrgeecode.matatufaretracker.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import com.mrgeecode.matatufaretracker.viewmodel.AddEditRouteViewModel
import com.mrgeecode.matatufaretracker.viewmodel.SaveState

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

    // Prefill the form once the existing route loads (edit mode only)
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
                title = { Text(if (viewModel.isEditing) "Edit Route" else "Add Route") },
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
                value = origin,
                onValueChange = { origin = it },
                label = { Text("Origin (e.g. Town)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                label = { Text("Destination (e.g. Rongai)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
            OutlinedTextField(
                value = stageName,
                onValueChange = { stageName = it },
                label = { Text("Stage name (optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
            OutlinedTextField(
                value = saccoName,
                onValueChange = { saccoName = it },
                label = { Text("SACCO / operator (optional, e.g. Rongai Shuttle)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )

            if (saveState is SaveState.Error) {
                Text(
                    text = (saveState as SaveState.Error).message,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Button(
                onClick = { viewModel.save(origin, destination, stageName, saccoName) },
                enabled = saveState !is SaveState.Saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
            ) {
                if (saveState is SaveState.Saving) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp))
                }
                Text(if (viewModel.isEditing) "Save changes" else "Add route")
            }
        }
    }
}
