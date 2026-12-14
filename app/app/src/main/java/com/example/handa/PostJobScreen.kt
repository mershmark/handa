package com.example.handa

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostJobScreen(onPosted: () -> Unit, modifier: Modifier = Modifier) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            categories = ApiClient.api.getCategories()
        } catch (e: Exception) {
            message = "Cannot load categories: ${e.message}"
        }
    }

    Column(
        modifier = modifier.padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Post a job", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Describe the problem") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Category", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { c ->
                FilterChip(
                    selected = selected == c.id,
                    onClick = { selected = c.id },
                    label = { Text(c.name) }
                )
            }
        }

        Button(
            onClick = {
                scope.launch {
                    sending = true
                    message = null
                    try {
                        ApiClient.api.createJob(JobRequest(title, description, selected))
                        title = ""
                        description = ""
                        selected = null
                        onPosted()
                    } catch (e: Exception) {
                        message = "Error: ${e.message}"
                    }
                    sending = false
                }
            },
            enabled = title.isNotBlank() && description.isNotBlank() && !sending,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (sending) "Sending..." else "Post job")
        }

        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}