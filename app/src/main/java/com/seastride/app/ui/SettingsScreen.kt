package com.seastride.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit

@Composable
fun SettingsScreen(
    onToggleDarkMode: (Boolean) -> Unit,
    onOpenCredits: () -> Unit,
    onOpenEventHistory: () -> Unit,
    onOpenAchievements: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var nickname by remember { mutableStateOf(prefs.getString("nickname", "") ?: "") }
    var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
    var showIntro by remember { mutableStateOf(prefs.getBoolean("show_intro", true)) }
    var compactLayout by remember { mutableStateOf(prefs.getBoolean("compact_layout", false)) }
    var language by remember { mutableStateOf(prefs.getString("language", "English") ?: "English") }

    var langExpanded by remember { mutableStateOf(false) }
    val languages = listOf("English", "Norwegian", "Chinese")

    // Fake season toggle (visual map theme)
    var season by remember { mutableStateOf(prefs.getString("season", "Summer") ?: "Summer") }
    var seasonExpanded by remember { mutableStateOf(false) }
    val seasons = listOf("Summer", "Winter")

    val gradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient)
            .padding(16.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)

                OutlinedTextField(
                    value = nickname,
                    onValueChange = {
                        nickname = it
                        prefs.edit { putString("nickname", it) }
                    },
                    label = { Text("Player nickname") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Dark Mode")
                    Switch(
                        checked = darkMode,
                        onCheckedChange = {
                            darkMode = it
                            prefs.edit { putBoolean("dark_mode", it) }
                            onToggleDarkMode(it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Show Intro at Startup")
                    Switch(
                        checked = showIntro,
                        onCheckedChange = {
                            showIntro = it
                            prefs.edit { putBoolean("show_intro", it) }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Compact Layout")
                    Switch(
                        checked = compactLayout,
                        onCheckedChange = {
                            compactLayout = it
                            prefs.edit { putBoolean("compact_layout", it) }
                        }
                    )
                }

                // Language selection
                Column {
                    Text("Language")
                    Box(modifier = Modifier.fillMaxWidth()) {
                        TextField(
                            value = language,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Language") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { langExpanded = true }
                        )
                        DropdownMenu(
                            expanded = langExpanded,
                            onDismissRequest = { langExpanded = false }
                        ) {
                            languages.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang) },
                                    onClick = {
                                        language = lang
                                        prefs.edit { putString("language", lang) }
                                        langExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Season / map theme toggle
                Column {
                    Text("Season / Map Theme")
                    Box(modifier = Modifier.fillMaxWidth()) {
                        TextField(
                            value = season,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Season") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { seasonExpanded = true }
                        )
                        DropdownMenu(
                            expanded = seasonExpanded,
                            onDismissRequest = { seasonExpanded = false }
                        ) {
                            seasons.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s) },
                                    onClick = {
                                        season = s
                                        prefs.edit { putString("season", s) }
                                        seasonExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onOpenCredits,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Credits")
                }

                Button(
                    onClick = onOpenEventHistory,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View Event History")
                }

                Button(
                    onClick = onOpenAchievements,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Trophies & Achievements")
                }
            }
        }
    }
}
