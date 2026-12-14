package com.example.handa

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(onDone: () -> Unit, modifier: Modifier = Modifier) {
    var bio by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var years by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf<Int?>(null) }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            categories = ApiClient.api.getCategories()
            val p = ApiClient.api.getMyProfile()
            bio = p.bio.orEmpty()
            skills = p.skills.orEmpty()
            area = p.service_area.orEmpty()
            phone = p.phone.orEmpty()
            years = (p.experience_years ?: 0).toString()
            categoryId = p.category
        } catch (e: Exception) {
            message = errorText(e)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Provider profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Clients and our AI use this text to find you for the right jobs. Write clearly.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text("Main service", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { c ->
                FilterChip(
                    selected = categoryId == c.id,
                    onClick = { categoryId = c.id },
                    label = { Text(c.name) }
                )
            }
        }

        OutlinedTextField(
            value = bio, onValueChange = { bio = it },
            label = { Text("About me and my work") },
            minLines = 3, shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = skills, onValueChange = { skills = it },
            label = { Text("Skills (example: pipe repair, tap fitting)") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = area, onValueChange = { area = it },
            label = { Text("Service area (example: Durame town)") },
            singleLine = true, shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = years, onValueChange = { years = it.filter { ch -> ch.isDigit() } },
            label = { Text("Years of experience") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone, onValueChange = { phone = it },
            label = { Text("Phone") },
            singleLine = true, shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = {
                scope.launch {
                    saving = true
                    message = null
                    try {
                        ApiClient.api.updateProfile(
                            ProfileUpdate(
                                phone = phone.trim(),
                                bio = bio.trim(),
                                skills = skills.trim(),
                                service_area = area.trim(),
                                category = categoryId,
                                experience_years = years.toIntOrNull() ?: 0
                            )
                        )
                        onDone()
                    } catch (e: Exception) {
                        message = errorText(e)
                    }
                    saving = false
                }
            },
            enabled = !saving,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(if (saving) "Saving..." else "Save profile")
        }
        OutlinedButton(
            onClick = onDone,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Cancel") }
    }
}