/**
 * MapScreen (MapCompose version, with heatmap markers + compass + season tint)
 *
 * - Fullscreen tile map from TileMapViewModel (school server).
 * - Player marker driven by MapViewModel boatX/boatY (0..WORLD_SIZE).
 * - Event markers (★) from MapViewModel.events (Room-backed).
 * - Static POIs (harbour, shop, lighthouse) with seasonal icons.
 * - Heatmap markers from MapViewModel.heatPoints (recent hotspots).
 * - Path overlay: draws last N positions as a glowing cyan trail.
 * - HUD overlay: Activity, Speed, Heading, Distance, Steps, Collected, Expired, Fuel, Depth, Quest.
 * - Overlay panel: quest details + simple inventory with "use fuel" button.
 * - Debug buttons: Spawn Event, Refuel.
 * - Fake Season: tinted overlay based on "Summer / Winter" in Settings.
 */

package com.seastride.app.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seastride.app.data.entities.ItemEntity
import com.seastride.app.viewmodel.MapViewModel
import com.seastride.app.viewmodel.TileMapViewModel
import ovh.plrapps.mapcompose.api.addMarker
import ovh.plrapps.mapcompose.api.removeMarker
import ovh.plrapps.mapcompose.ui.MapUI

private const val WORLD_SIZE = 1800f

@Composable
fun MapScreen(
    mapVm: MapViewModel = viewModel(),
    tilesVm: TileMapViewModel = viewModel()
) {
    val context = LocalContext.current
    val settingsPrefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    val seasonPref = remember {
        settingsPrefs.getString("season", "Summer") ?: "Summer"
    }
    val isWinter = seasonPref.equals("Winter", ignoreCase = true)

    // Core game state
    val activity by mapVm.activity.collectAsState()
    val speedKmh by mapVm.speed.collectAsState()
    val distanceKm by mapVm.distance.collectAsState()
    val steps by mapVm.steps.collectAsState()
    val collected by mapVm.collectedCount.collectAsState()
    val expired by mapVm.expiredEventsCount.collectAsState()

    val boatX by mapVm.boatX.collectAsState()
    val boatY by mapVm.boatY.collectAsState()
    val depthLabel by mapVm.depthLabel.collectAsState()
    val fuelPercent by mapVm.fuelPercent.collectAsState()
    val events by mapVm.events.collectAsState()
    val pathPoints by mapVm.pathPoints.collectAsState()
    val heatPoints by mapVm.heatPoints.collectAsState()
    val headingDeg by mapVm.headingDeg.collectAsState()

    val currentQuest by mapVm.currentQuest.collectAsState()
    val inventory by mapVm.inventory.collectAsState()

    val staticPois by mapVm.staticPois.collectAsState()
    val lastVisitedPoi by mapVm.lastVisitedPoi.collectAsState()

    // Normalized player pos for MapCompose coordinates
    val nx = (boatX / WORLD_SIZE).coerceIn(0f, 1f).toDouble()
    val ny = (boatY / WORLD_SIZE).coerceIn(0f, 1f).toDouble()

    // Heading label
    val headingLabel = remember(headingDeg) {
        headingDeg?.let { deg ->
            val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val idx = (((deg % 360f) / 45f).toInt() + 8) % 8
            val dir = dirs[idx]
            "$dir ${deg.toInt()}°"
        } ?: "--"
    }

    // Marker content composables
    val boatIcon: @Composable () -> Unit = {
        Text("⛵", style = MaterialTheme.typography.titleLarge)
    }
    val eventMarker: @Composable () -> Unit = {
        EventMarker()
    }

    var overlayVisible by remember { mutableStateOf(false) }

    // --- Player marker ---
    LaunchedEffect(nx, ny) {
        tilesVm.state.removeMarker("player")
        tilesVm.state.addMarker(id = "player", x = nx, y = 1.0 - ny) {
            boatIcon()
        }
    }

    // --- Event markers (★) ---
    val displayedEventIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(events) {
        displayedEventIds.forEach { id ->
            tilesVm.state.removeMarker(id)
        }
        displayedEventIds.clear()

        events.forEach { e ->
            val idStr = "event-${e.id}"
            val ex = (e.x / WORLD_SIZE).coerceIn(0f, 1f).toDouble()
            val ey = 1.0 - (e.y / WORLD_SIZE).coerceIn(0f, 1f).toDouble()
            tilesVm.state.addMarker(id = idStr, x = ex, y = ey) {
                eventMarker()
            }
            displayedEventIds += idStr
        }
    }

    // --- Static POIs (harbour, shop, lighthouse) with seasonal icons ---
    val displayedPoiIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(staticPois, isWinter) {
        displayedPoiIds.forEach { id ->
            tilesVm.state.removeMarker(id)
        }
        displayedPoiIds.clear()

        staticPois.forEach { poi ->
            val idStr = "poi-${poi.id}"
            val ex = (poi.x / WORLD_SIZE).coerceIn(0f, 1f).toDouble()
            val ey = 1.0 - (poi.y / WORLD_SIZE).coerceIn(0f, 1f).toDouble()

            val iconChar = if (isWinter) {
                when (poi.id) {
                    "harbour" -> "🧊"
                    "shop" -> "🏚️"
                    "lighthouse" -> "🕯️"
                    else -> poi.icon
                }
            } else {
                poi.icon
            }

            tilesVm.state.addMarker(id = idStr, x = ex, y = ey) {
                Text(iconChar, style = MaterialTheme.typography.titleLarge)
            }
            displayedPoiIds += idStr
        }
    }

    // --- Heatmap markers (glow attached to map, not screen) ---
    val displayedHeatIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(heatPoints) {
        displayedHeatIds.forEach { id ->
            tilesVm.state.removeMarker(id)
        }
        displayedHeatIds.clear()

        heatPoints.forEachIndexed { index, hp ->
            val idStr = "heat-$index"
            val ex = (hp.x / WORLD_SIZE).coerceIn(0f, 1f).toDouble()
            val ey = 1.0 - (hp.y / WORLD_SIZE).coerceIn(0f, 1f).toDouble()
            tilesVm.state.addMarker(id = idStr, x = ex, y = ey) {
                HeatMarker(intensity = hp.intensity)
            }
            displayedHeatIds += idStr
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Base tile map
        MapUI(state = tilesVm.state)

        // Path overlay: trail where the player has sailed
        Canvas(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val w = size.width
            val h = size.height
            val pts = pathPoints
            if (pts.size > 1) {
                for (i in 0 until pts.size - 1) {
                    val (x1, y1) = pts[i]
                    val (x2, y2) = pts[i + 1]
                    val sx = (x1 / WORLD_SIZE) * w
                    val sy = (y1 / WORLD_SIZE) * h
                    val ex = (x2 / WORLD_SIZE) * w
                    val ey = (y2 / WORLD_SIZE) * h

                    drawLine(
                        color = Color.Cyan.copy(alpha = 0.7f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 6f
                    )
                }
            }
        }

        // Seasonal tint overlay (fake Winter / Summer effect)
        if (isWinter) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0x3380D8FF)) // light blue transparent
            )
        }

        // HUD with stats + compass heading (NEW DESIGN)
        StatsHud(
            activity = activity,
            speed = speedKmh,
            heading = headingLabel,
            distance = distanceKm,
            steps = steps,
            collected = collected.toString(),
            expired = expired.toString(),
            fuelPercent = fuelPercent,
            depthLabel = depthLabel,
            questTitle = currentQuest.title,
            questProgress = currentQuest.progress,
            questTarget = currentQuest.target,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )

        // POI discovery banner
        if (lastVisitedPoi != null) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 104.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Text(
                    text = "$lastVisitedPoi discovered!",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Overlay toggle button
        FloatingActionButton(
            onClick = { overlayVisible = !overlayVisible },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Text(if (overlayVisible) "−" else "+")
        }

        // Debug: Spawn random event
        ExtendedFloatingActionButton(
            onClick = { mapVm.spawnRandomEvent() },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 80.dp)
        ) {
            Text("Spawn Event")
        }

        // Debug: Refuel
        ExtendedFloatingActionButton(
            onClick = { mapVm.refuel() },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 16.dp)
        ) {
            Text("Refuel")
        }

        // Quest + Inventory overlay
        OverlayPanel(
            visible = overlayVisible,
            questTitle = currentQuest.title,
            questDescription = currentQuest.description,
            questReward = currentQuest.rewardDescription,
            questProgress = currentQuest.progress,
            questTarget = currentQuest.target,
            inventory = inventory,
            onUseFuel = { mapVm.useFuelItem() },
            onClose = { overlayVisible = false },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

/* ------------------------ Marker Composables ------------------------ */

@Composable
private fun EventMarker() {
    Box(
        modifier = Modifier.size(30.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radiusOuter = size.minDimension / 2f
            val radiusInner = radiusOuter * 0.6f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = Color(0xFFFFA726).copy(alpha = 0.35f),
                radius = radiusOuter,
                center = center
            )
            drawCircle(
                color = Color(0xFFFF9800),
                radius = radiusInner,
                center = center
            )
        }
        Text(
            text = "★",
            color = Color.White,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun HeatMarker(intensity: Float) {
    val clamped = intensity.coerceIn(0f, 1f)
    Box(
        modifier = Modifier.size(80.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outer = size.minDimension / 2f
            val mid = outer * 0.7f
            val inner = outer * 0.4f

            drawCircle(
                color = Color(0xFFFF5722).copy(alpha = 0.18f * clamped),
                radius = outer,
                center = center
            )
            drawCircle(
                color = Color(0xFFFF9800).copy(alpha = 0.30f * clamped),
                radius = mid,
                center = center
            )
            drawCircle(
                color = Color(0xFFFFC107).copy(alpha = 0.60f * clamped),
                radius = inner,
                center = center
            )
        }
    }
}

/* ------------------------ Overlay Panel ------------------------ */

@Composable
private fun OverlayPanel(
    visible: Boolean,
    questTitle: String,
    questDescription: String,
    questReward: String,
    questProgress: Int,
    questTarget: Int,
    inventory: List<ItemEntity>,
    onUseFuel: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    Surface(
        tonalElevation = 6.dp,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Overlays", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))

            // Quest section
            Text("Quest", style = MaterialTheme.typography.titleMedium)
            Text(questTitle, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = questDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Reward: $questReward",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Progress: $questProgress / $questTarget")
            Spacer(Modifier.height(12.dp))

            // Inventory section
            Text("Inventory", style = MaterialTheme.typography.titleMedium)
            if (inventory.isEmpty()) {
                Text("No items yet")
            } else {
                inventory.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${item.name} (${item.type})")
                        Text("x${item.quantity}")
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onUseFuel) {
                    Text("Use fuel item")
                }
            }

            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
                Text("Close")
            }
        }
    }
}

/* ------------------------ HUD (NEW DESIGN) ------------------------ */

@Composable
private fun StatsHud(
    activity: String,
    speed: String,
    heading: String,
    distance: String,
    steps: String,
    collected: String,
    expired: String,
    fuelPercent: Int,
    depthLabel: String,
    questTitle: String,
    questProgress: Int,
    questTarget: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        tonalElevation = 10.dp,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Row 1: activity / speed / heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HudChip(icon = "⚓", label = "Activity", value = activity)
                HudChip(icon = "⚡", label = "Speed", value = "$speed km/h")
                HudChip(icon = "🧭", label = "Heading", value = heading)
            }

            Spacer(Modifier.height(6.dp))

            // Row 2: distance / steps / collected & expired
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HudChip(icon = "📍", label = "Distance", value = "$distance km")
                HudChip(icon = "👣", label = "Steps", value = steps)
                HudChip(icon = "⭐", label = "Events", value = "$collected / $expired")
            }

            Spacer(Modifier.height(6.dp))

            // Depth + Quest
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = depthLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Quest: $questTitle ($questProgress / $questTarget)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(6.dp))

            // Fuel bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Fuel",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "$fuelPercent%",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            LinearProgressIndicator(
                progress = { fuelPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun HudChip(
    icon: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = icon,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 4.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
