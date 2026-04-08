/**
 * LeaderboardScreen
 *
 * Combined leaderboard with multiple metrics in one list:
 *  - Distance (km)
 *  - Quests completed
 *  - Achievements
 *  - Score
 */
package com.seastride.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seastride.app.viewmodel.LeaderboardRow
import com.seastride.app.viewmodel.LeaderboardViewModel

@Composable
fun LeaderboardScreen(
    vm: LeaderboardViewModel = viewModel()
) {
    val rows by vm.rows.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "Leaderboard",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Distance, quests and achievements in one view.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )

            Spacer(Modifier.height(12.dp))

            if (rows.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No leaderboard data yet – sail and collect events!",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LeaderboardTable(rows = rows)
            }
        }
    }
}

@Composable
private fun LeaderboardTable(rows: List<LeaderboardRow>) {
    Card(
        modifier = Modifier.fillMaxSize(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header row
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("#", style = MaterialTheme.typography.labelMedium)
                Text("Player", style = MaterialTheme.typography.labelMedium)
                Text("Dist", style = MaterialTheme.typography.labelMedium)
                Text("Quests", style = MaterialTheme.typography.labelMedium)
                Text("Achv.", style = MaterialTheme.typography.labelMedium)
                Text("Score", style = MaterialTheme.typography.labelMedium)
            }
            HorizontalDivider(thickness = 0.5.dp)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                itemsIndexed(rows) { index, row ->
                    LeaderboardRowItem(index = index, row = row)
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRowItem(
    index: Int,
    row: LeaderboardRow
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("${index + 1}", style = MaterialTheme.typography.bodyMedium)
        Text(
            row.displayName,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1.1f)
        )
        Text(
            row.distanceKm,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1.0f)
        )
        Text(
            row.questsCompleted.toString(),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(0.7f),
        )
        Text(
            row.achievements.toString(),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(0.7f),
        )
        Text(
            row.score.toString(),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(0.8f),
        )
    }
    HorizontalDivider(thickness = 0.5.dp)
}
