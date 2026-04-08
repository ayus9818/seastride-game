package com.seastride.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun FrontPageScreen(onStart: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    var loadingDone by remember { mutableStateOf(false) }

    // Simulated background loading
    LaunchedEffect(Unit) {
        repeat(40) {
            delay(50)
            progress = (progress + 0.025f).coerceIn(0f, 1f)
        }
        loadingDone = true
        progress = 1f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "🌊 SeaStride",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Walk in the real world, sail in the game.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "v1.0",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Loading card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Preparing the seas…",
                    style = MaterialTheme.typography.titleMedium
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (loadingDone) "Ready to sail!" else "Loading assets, map and sensors…",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Core features
        Text("Core Features", style = MaterialTheme.typography.titleMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("• Real-time GPS → boat movement", style = MaterialTheme.typography.bodyMedium)
                Text("• Tile-based sea map with events & POIs", style = MaterialTheme.typography.bodyMedium)
                Text("• Fuel & depth system that affects speed", style = MaterialTheme.typography.bodyMedium)
                Text("• Quests, events and simple inventory", style = MaterialTheme.typography.bodyMedium)
                Text("• Leaderboards & player statistics", style = MaterialTheme.typography.bodyMedium)
            }
        }

        // How to play
        Text("How to Play", style = MaterialTheme.typography.titleMedium)
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("1. Turn on location on your phone.", style = MaterialTheme.typography.bodyMedium)
                Text("2. Start walking – your boat moves on the sea map.", style = MaterialTheme.typography.bodyMedium)
                Text("3. Sail near glowing ★ events to collect them.", style = MaterialTheme.typography.bodyMedium)
                Text("4. Complete quests and climb the leaderboard.", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = onStart,
            enabled = loadingDone,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loadingDone) "Enter Game" else "Loading…")
        }
    }
}