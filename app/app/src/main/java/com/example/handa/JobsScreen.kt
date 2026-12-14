package com.example.handa

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun JobsScreen(modifier: Modifier = Modifier) {
    var jobs by remember { mutableStateOf<List<Job>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            jobs = ApiClient.api.getJobs()
        } catch (e: Exception) {
            error = e.message
        }
        loading = false
    }

    Column(modifier = modifier.padding(16.dp)) {
        Text("Handa - Jobs", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))

        when {
            loading -> CircularProgressIndicator()
            error != null -> Text("Error: $error", color = MaterialTheme.colorScheme.error)
            jobs.isEmpty() -> Text("No jobs yet")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(jobs) { job ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(job.title, style = MaterialTheme.typography.titleMedium)
                            Text(job.description)
                            Text("Status: ${job.status}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}