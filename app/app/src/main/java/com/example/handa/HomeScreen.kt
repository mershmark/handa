package com.example.handa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(onPostJob: () -> Unit, modifier: Modifier = Modifier) {
    var jobs by remember { mutableStateOf<List<Job>>(emptyList()) }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<Int?>(null) }
    var providers by remember { mutableStateOf<List<ProfileDto>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            categories = ApiClient.api.getCategories()
            jobs = ApiClient.api.getJobs()
            providers = ApiClient.api.getProviders()
        } catch (e: Exception) {
            error = errorText(e)
        }
        loading = false
    }

    val shown = jobs.filter { j ->
        (selectedCat == null || j.category == selectedCat) &&
                (query.isBlank() ||
                        j.title.contains(query, ignoreCase = true) ||
                        j.description.contains(query, ignoreCase = true))
    }

    LazyColumn(
        modifier = modifier.statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Top row: avatar, name, bell
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarCircle(Session.name, size = 46.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        Session.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (Session.role == "provider") "I'm a Provider" else "I'm a Client",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                }
            }
        }

        // Search
        item {
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search jobs...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }

        // Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        val tertiary = MaterialTheme.colorScheme.tertiary
                        Text(
                            buildAnnotatedString {
                                append("Get Matched\nWith ")
                                withStyle(SpanStyle(color = tertiary)) { append("Providers") }
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(12.dp))
                        if (Session.role == "client") {
                            Button(
                                onClick = onPostJob,
                                shape = RoundedCornerShape(50)
                            ) { Text("Post a Request") }
                        } else {
                            Text(
                                "Find jobs near you",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        }

        // Categories
        item {
            SectionTitle("Categories", actionText = "View All", onAction = { selectedCat = null })
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(categories) { c ->
                    CategoryChip(
                        category = c,
                        selected = selectedCat == c.id,
                        onClick = { selectedCat = if (selectedCat == c.id) null else c.id }
                    )
                }
            }
        }

        item { SectionTitle("Top Providers") }
        item {
            val shownProviders = providers.filter { selectedCat == null || it.category == selectedCat }
            if (shownProviders.isEmpty()) {
                Text(
                    "No providers yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(shownProviders) { p -> ProviderCard(p) }
                }
            }
        }

        // Jobs
        item { SectionTitle("Latest Jobs") }

        if (loading) {
            item { Text("Loading...", modifier = Modifier.padding(20.dp)) }
        }
        error?.let {
            item { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(20.dp)) }
        }
        if (!loading && error == null && shown.isEmpty()) {
            item { Text("No jobs found", modifier = Modifier.padding(20.dp)) }
        }

        items(shown) { job ->
            JobCard(
                job = job,
                categoryName = categories.firstOrNull { it.id == job.category }?.name,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun CategoryChip(category: Category, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background
    val line = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, line, shape)
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(categoryIcon(category.name), size = 36.dp)
        Text(
            category.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp, end = 6.dp)
        )
    }
}

@Composable
private fun JobCard(job: Job, categoryName: String?, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = cardBorder(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(
                icon = categoryIcon(categoryName ?: ""),
                size = 56.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    job.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    job.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (categoryName != null) {
                        SmallChip(
                            categoryName,
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    SmallChip(
                        job.status,
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                if (!job.client_name.isNullOrBlank()) {
                    Text(
                        "by ${job.client_name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}