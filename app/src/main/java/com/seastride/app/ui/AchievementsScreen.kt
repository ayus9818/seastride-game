package com.seastride.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

data class Trophy(
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressLabel: String
)

@Composable
fun AchievementsScreen() {
    val context = LocalContext.current
    val (trophies, summary) = remember { loadTrophies(context) }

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
                text = "Trophies & Achievements",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Show-off progress from your sea adventures.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )

            Spacer(Modifier.height(12.dp))

            // Summary stats
            SummaryRow(summary = summary)

            Spacer(Modifier.height(16.dp))

            if (trophies.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Sail, collect events and visit POIs to unlock trophies!",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(trophies) { trophy ->
                        TrophyCard(trophy)
                    }
                }
            }
        }
    }
}

data class TrophySummary(
    val distanceKm: Double,
    val questsCompleted: Int,
    val achievements: Int,
    val visitedPois: Int,
    val eventsCollected: Int
)

private fun loadTrophies(context: Context): Pair<List<Trophy>, TrophySummary> {
    val progress = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    val distanceBits = progress.getLong(
        "total_distance_km_bits",
        java.lang.Double.doubleToRawLongBits(0.0)
    )
    val distanceKm = java.lang.Double.longBitsToDouble(distanceBits)

    val questsCompleted = progress.getInt("quests_completed", 0)
    val achievements = progress.getInt("achievements_done", 0)
    val visitedPois = progress.getStringSet("visited_pois", emptySet())?.size ?: 0

    // For events collected we don't persist a dedicated counter yet,
    // but you could sync it with MapViewModel later if needed.
    // For now we approximate from quests/events: just use questsCompleted
    // multiplied as "events touched".
    val eventsCollected = questsCompleted * 2

    val summary = TrophySummary(
        distanceKm = distanceKm,
        questsCompleted = questsCompleted,
        achievements = achievements,
        visitedPois = visitedPois,
        eventsCollected = eventsCollected
    )

    val trophies = buildList {
        // Distance trophies
        add(
            Trophy(
                title = "First Sail",
                description = "Travel at least 0.5 km in total.",
                unlocked = distanceKm >= 0.5,
                progressLabel = String.format(
                    Locale.getDefault(),
                    "%.2f / 0.50 km",
                    distanceKm
                )
            )
        )
        add(
            Trophy(
                title = "Open Seas",
                description = "Travel 5 km across the sea.",
                unlocked = distanceKm >= 5.0,
                progressLabel = String.format(
                    Locale.getDefault(),
                    "%.2f / 5.00 km",
                    distanceKm
                )
            )
        )

        // Quest trophies
        add(
            Trophy(
                title = "First Mate",
                description = "Complete your first quest.",
                unlocked = questsCompleted >= 1,
                progressLabel = "$questsCompleted / 1 quest"
            )
        )
        add(
            Trophy(
                title = "Quest Lover",
                description = "Complete 5 quests.",
                unlocked = questsCompleted >= 5,
                progressLabel = "$questsCompleted / 5 quests"
            )
        )

        // POI trophies
        add(
            Trophy(
                title = "Harbour Hopper",
                description = "Discover 1 harbour or special POI.",
                unlocked = visitedPois >= 1,
                progressLabel = "$visitedPois / 1 POI"
            )
        )
        add(
            Trophy(
                title = "Explorer",
                description = "Discover 3 harbours/shops/lighthouses.",
                unlocked = visitedPois >= 3,
                progressLabel = "$visitedPois / 3 POIs"
            )
        )

        // Event / achievements trophies
        add(
            Trophy(
                title = "Event Hunter",
                description = "Collect multiple time-limited events.",
                unlocked = achievements >= 1,
                progressLabel = "$achievements achievement(s)"
            )
        )
        add(
            Trophy(
                title = "Dedicated Captain",
                description = "Unlock at least 3 achievements.",
                unlocked = achievements >= 3,
                progressLabel = "$achievements / 3 achievements"
            )
        )
    }

    return trophies to summary
}

@Composable
private fun SummaryRow(summary: TrophySummary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        SummaryBox(
            label = "Distance",
            value = String.format(Locale.getDefault(), "%.2f km", summary.distanceKm)
        )
        SummaryBox(
            label = "Quests",
            value = summary.questsCompleted.toString()
        )
        SummaryBox(
            label = "POIs",
            value = summary.visitedPois.toString()
        )
    }
}

@Composable
private fun SummaryBox(label: String, value: String) {
    Card(
        modifier = Modifier
            .width(110.dp)
            .height(80.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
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
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun TrophyCard(trophy: Trophy) {
    val badge = if (trophy.unlocked) "🏆" else "🔒"
    val titleColor =
        if (trophy.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(badge, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = trophy.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor
                    )
                )
            }
            Text(
                text = trophy.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Progress: ${trophy.progressLabel}",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
