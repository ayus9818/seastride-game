package com.seastride.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun RankingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Leaderboard", style = MaterialTheme.typography.headlineMedium)

        // Mock leaderboard
        LeaderRow(rank = 1, name = "Ayush", score = 1200)
        LeaderRow(rank = 2, name = "Hatong", score = 950)
        LeaderRow(rank = 3, name = "Yinyue", score = 850)
        LeaderRow(rank = 4, name = "Guest", score = 500)
    }
}

@Composable
private fun LeaderRow(rank: Int, name: String, score: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("$rank. $name", style = MaterialTheme.typography.bodyLarge)
        Text("$score pts", style = MaterialTheme.typography.bodyMedium)
    }
}
