package com.seastride.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun QuestScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Quests", style = MaterialTheme.typography.headlineMedium)

        // Mock quests
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("🌊 Sail to the lighthouse", style = MaterialTheme.typography.bodyLarge)
                Text("Reward: +50 XP", style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("🐟 Catch 5 fish", style = MaterialTheme.typography.bodyLarge)
                Text("Reward: +30 XP", style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("🏝 Explore hidden island", style = MaterialTheme.typography.bodyLarge)
                Text("Reward: +100 XP", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
