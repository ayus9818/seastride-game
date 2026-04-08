package com.seastride.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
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
import com.seastride.app.viewmodel.MapViewModel

/**
 * EventHistoryScreen
 *
 * Displays current, collected, and expired events.
 * Data source: MapViewModel (in-memory counters for now).
 */
@Composable
fun EventHistoryScreen(
    mapVm: MapViewModel = viewModel()
) {
    val currentEvents by mapVm.events.collectAsState()
    val collectedCount by mapVm.collectedCount.collectAsState()
    val expiredCount by mapVm.expiredEventsCount.collectAsState()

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
                text = "Event History",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Keep track of your adventures at sea.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )

            Spacer(Modifier.height(16.dp))

            // Overview counters
            SummaryRow(
                active = currentEvents.size,
                collected = collectedCount,
                expired = expiredCount
            )

            Spacer(Modifier.height(16.dp))
            Divider()
            Spacer(Modifier.height(12.dp))

            Text(
                "Active Events (${currentEvents.size})",
                style = MaterialTheme.typography.titleMedium
            )

            if (currentEvents.isEmpty()) {
                Text("No active events at the moment.", Modifier.padding(8.dp))
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(currentEvents) { e ->
                        EventCard(id = e.id, x = e.x, y = e.y, radius = e.radius)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    active: Int,
    collected: Int,
    expired: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        SummaryBox("Active", active.toString(), MaterialTheme.colorScheme.primary)
        SummaryBox("Collected", collected.toString(), MaterialTheme.colorScheme.tertiary)
        SummaryBox("Expired", expired.toString(), MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun SummaryBox(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Card(
        modifier = Modifier
            .width(110.dp)
            .height(80.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.15f)
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}

@Composable
private fun EventCard(id: Long, x: Float, y: Float, radius: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Event #$id",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
            )
            Text(
                text = "Position: (%.1f, %.1f)".format(x, y),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Radius: ${radius.toInt()} m",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
