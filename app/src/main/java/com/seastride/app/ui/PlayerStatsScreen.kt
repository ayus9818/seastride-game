/**
 * PlayerStatsScreen
 *
 * Tabs the user can switch between:
 * - Overview (live data from MapViewModel + nickname)
 * - Inventory (mock for now)
 * - Quests   (mock for now)
 * - POIs     (mock for now)
 *
 * Satisfies P1 “Player Statistics view(s)”.
 */
package com.seastride.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seastride.app.viewmodel.MapViewModel

@Composable
fun PlayerStatsScreen(
    mapVm: MapViewModel = viewModel()
) {
    // Live stats
    val activity by mapVm.activity.collectAsState()
    val speed by mapVm.speed.collectAsState()
    val distance by mapVm.distance.collectAsState()
    val collected by mapVm.collectedCount.collectAsState()

    // Nickname from settings
    val prefs = LocalContext.current.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val nickname = prefs.getString("nickname", "Player") ?: "Player"

    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Inventory", "Quests", "POIs")

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            tabs.forEachIndexed { i, title ->
                Tab(
                    selected = tabIndex == i,
                    onClick = { tabIndex = i },
                    text = { Text(title) }
                )
            }
        }

        when (tabIndex) {
            0 -> OverviewTab(nickname, activity, speed, distance, collected)
            1 -> InventoryList()
            2 -> QuestsList()
            3 -> PoiList()
        }
    }
}

@Composable
private fun OverviewTab(
    nickname: String,
    activity: String,
    speed: String,
    distance: String,
    collected: Int
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(nickname, style = MaterialTheme.typography.headlineMedium)
        HorizontalDivider()

        StatRow("Current Activity", activity)
        StatRow("Current Speed", "$speed km/h")
        StatRow("Total Distance", "$distance km")
        StatRow("Events Collected", collected.toString())

        Spacer(Modifier.height(8.dp))
        Text(
            "Live data from GPS & sensors. Distance persists to Room via leaderboard entry.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun InventoryList() {
    val items = listOf(
        "Rope x2" to "Useful for docking.",
        "Cargo Crate x1" to "Deliver to any harbor.",
        "Fuel Cell x3" to "Boosts speed temporarily."
    )
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(items) { (title, desc) ->
            ListItem(
                headlineContent = { Text(title) },
                supportingContent = { Text(desc) }
            )
        }
    }
}

@Composable
private fun QuestsList() {
    val items = listOf(
        "Rescue Buoy" to "Reach the marker within 5 minutes.",
        "Dock at Nordport" to "Approach the harbor area to complete.",
        "Timed Route" to "Follow 3 waypoints before the timer ends."
    )
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(items) { (title, desc) ->
            ListItem(
                headlineContent = { Text(title) },
                supportingContent = { Text(desc) }
            )
        }
    }
}

@Composable
private fun PoiList() {
    val items = listOf(
        "Old Lighthouse" to "Visited ✓",
        "Fisherman’s Wharf" to "Visited ✓",
        "Sunken Reef" to "Not visited"
    )
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(items) { (title, desc) ->
            ListItem(
                headlineContent = { Text(title) },
                supportingContent = { Text(desc) }
            )
        }
    }
}
