package com.example.handa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.handa.ui.theme.HandaTheme
import com.example.handa.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Session.init(this)
        val prefs = getSharedPreferences("handa", MODE_PRIVATE)

        setContent {
            var themeMode by remember {
                mutableStateOf(
                    try {
                        ThemeMode.valueOf(prefs.getString("theme", "SYSTEM") ?: "SYSTEM")
                    } catch (e: Exception) {
                        ThemeMode.SYSTEM
                    }
                )
            }
            var loggedIn by remember { mutableStateOf(Session.token != null) }
            var authScreen by remember { mutableStateOf("login") }
            var screen by remember { mutableStateOf("home") }

            BackHandler(enabled = loggedIn && screen != "home") { screen = "home" }

            HandaTheme(themeMode = themeMode) {
                if (!loggedIn) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) { innerPadding ->
                        if (authScreen == "login") {
                            LoginScreen(
                                onLoggedIn = { screen = "home"; loggedIn = true },
                                onGoRegister = { authScreen = "register" },
                                modifier = Modifier.padding(innerPadding)
                            )
                        } else {
                            RegisterScreen(
                                onRegistered = { screen = "home"; loggedIn = true },
                                onGoLogin = { authScreen = "login" },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                } else {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                                val colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                                NavigationBarItem(
                                    selected = screen == "home" || screen == "post",
                                    onClick = { screen = "home" },
                                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                                    label = { Text("Home") },
                                    colors = colors
                                )
                                NavigationBarItem(
                                    selected = screen == "messages",
                                    onClick = { screen = "messages" },
                                    icon = { Icon(Icons.Filled.Email, contentDescription = "Message") },
                                    label = { Text("Message") },
                                    colors = colors
                                )
                                NavigationBarItem(
                                    selected = screen == "orders",
                                    onClick = { screen = "orders" },
                                    icon = { Icon(Icons.Filled.DateRange, contentDescription = "Orders") },
                                    label = { Text("Orders") },
                                    colors = colors
                                )
                                NavigationBarItem(
                                    selected = screen == "profile" || screen == "editprofile",
                                    onClick = { screen = "profile" },
                                    icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                                    label = { Text("Profile") },
                                    colors = colors
                                )
                            }
                        }
                    ) { innerPadding ->
                        // Only the bottom padding: each screen handles the status bar by itself
                        val bottomOnly = Modifier.padding(
                            PaddingValues(bottom = innerPadding.calculateBottomPadding())
                        )
                        when (screen) {
                            "home" -> HomeScreen(onPostJob = { screen = "post" }, modifier = bottomOnly)
                            "post" -> PostJobScreen(
                                onPosted = { screen = "home" },
                                modifier = bottomOnly.statusBarsPadding()
                            )
                            "messages" -> ComingSoon("Messages", bottomOnly)
                            "orders" -> OrdersScreen(bottomOnly)
                            "editprofile" -> EditProfileScreen(
                                onDone = { screen = "profile" },
                                modifier = bottomOnly
                            )
                            else -> SettingsScreen(
                                current = themeMode,
                                onChange = {
                                    themeMode = it
                                    prefs.edit().putString("theme", it.name).apply()
                                },
                                onLogout = {
                                    Session.clear()
                                    authScreen = "login"
                                    loggedIn = false
                                },
                                onEditProfile = { screen = "editprofile" },
                                modifier = bottomOnly
                            )
                        }
                    }
                }
            }
        }
    }
}