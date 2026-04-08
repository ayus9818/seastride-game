package com.seastride.app.viewmodel

import android.app.Application
import android.util.Log
import android.widget.Toast
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seastride.app.data.GameRepository
import com.seastride.app.data.entities.EventEntity
import com.seastride.app.data.entities.ItemEntity
import com.seastride.app.data.entities.LeaderboardEntryEntity
import com.seastride.app.location.LocationService
import com.seastride.app.sensors.MotionSensors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class MapViewModel(application: Application) : AndroidViewModel(application) {

    // --------------------------------------------------------------------
    // World & tuning constants
    // --------------------------------------------------------------------
    private val worldSize = 1800f                 // fictional map space 0..1800
    private val maxPathPoints = 300               // keep last N points for trail

    // Heatmap
    data class HeatPoint(
        val x: Float,
        val y: Float,
        val intensity: Float
    )

    private val maxHeatPoints = 80
    private val _heatPoints = MutableStateFlow<List<HeatPoint>>(emptyList())
    val heatPoints: StateFlow<List<HeatPoint>> = _heatPoints

    // Static POIs (non-random harbours/shops etc.) in world coordinates
    data class StaticPoi(
        val id: String,
        val label: String,
        val x: Float,
        val y: Float,
        val radius: Float = 80f,
        val icon: String
    )

    private val staticPoiList: List<StaticPoi> = listOf(
        StaticPoi(
            id = "harbour",
            label = "Harbour",
            x = worldSize * 0.12f,
            y = worldSize * 0.85f,
            icon = "⚓"
        ),
        StaticPoi(
            id = "shop",
            label = "Supply Shop",
            x = worldSize * 0.88f,
            y = worldSize * 0.55f,
            icon = "🏪"
        ),
        StaticPoi(
            id = "lighthouse",
            label = "Lighthouse",
            x = worldSize * 0.18f,
            y = worldSize * 0.18f,
            icon = "🔦"
        )
    )

    private val _staticPois = MutableStateFlow(staticPoiList)
    val staticPois: StateFlow<List<StaticPoi>> = _staticPois

    // Movement scaling: maps small GPS changes into visible boat motion.
    private val moveScale = 30_000f

    // Fuel: % per km (base) – will be multiplied by depth-specific factor
    private val baseConsumptionPerKm = 1.0f       // 1% fuel per km at normal depth

    // Small GPS jitter threshold (in mapped world units squared)
    private val gpsDeadzoneSq = 0.00000001f

    // Sea noise amplitude (deep water wobble, in world units)
    private val deepNoiseAmplitude = 6f           // very small vs 0..1800

    // --------------------------------------------------------------------
    // Public UI state
    // --------------------------------------------------------------------
    private val _activity = MutableStateFlow("Idle")
    private val _speed = MutableStateFlow("--")            // km/h (string)
    private val _distance = MutableStateFlow("--")         // km (string)
    private val _steps = MutableStateFlow("--")

    private val _boatX = MutableStateFlow(worldSize / 2f)
    private val _boatY = MutableStateFlow(worldSize / 2f)

    private val _depthLabel = MutableStateFlow("Depth: Normal (×1.00)")
    private val _fuelPercent = MutableStateFlow(100)       // 0..100

    private val _pathPoints = MutableStateFlow<List<Pair<Float, Float>>>(emptyList())

    // Compass heading (degrees, 0 = North, 90 = East)
    private val _headingDeg = MutableStateFlow<Float?>(null)

    val activity: StateFlow<String> = _activity
    val speed: StateFlow<String> = _speed
    val distance: StateFlow<String> = _distance
    val steps: StateFlow<String> = _steps
    val boatX: StateFlow<Float> = _boatX
    val boatY: StateFlow<Float> = _boatY
    val depthLabel: StateFlow<String> = _depthLabel
    val fuelPercent: StateFlow<Int> = _fuelPercent
    val pathPoints: StateFlow<List<Pair<Float, Float>>> = _pathPoints
    val headingDeg: StateFlow<Float?> = _headingDeg

    // --------------------------------------------------------------------
    // Distance & heading
    // --------------------------------------------------------------------
    private var lastLat: Double? = null
    private var lastLon: Double? = null
    private var totalDistanceKm: Double = 0.0

    // "Base mapped" GPS position (unscaled) – used to compute deltas
    private var lastBaseX: Float? = null
    private var lastBaseY: Float? = null

    // --------------------------------------------------------------------
    // Events (POIs) – Room-backed
    // --------------------------------------------------------------------
    data class MapEvent(
        val id: Long,          // DB id
        val x: Float,          // fictional world coordinates 0..worldSize
        val y: Float,
        val radius: Float = 60f,
        val score: Int = 10
    )

    private val _events = MutableStateFlow<List<MapEvent>>(emptyList())
    val events: StateFlow<List<MapEvent>> = _events

    private val _collectedCount = MutableStateFlow(0)
    val collectedCount: StateFlow<Int> = _collectedCount

    // Time-limited events: eventId -> expiresAt (ms)
    private val timeLimitedEvents = mutableMapOf<Long, Long>()

    // Count how many events expired before the player reached them
    private val _expiredEventsCount = MutableStateFlow(0)
    val expiredEventsCount: StateFlow<Int> = _expiredEventsCount

    // --------------------------------------------------------------------
    // Quest system (quest chain)
    // Quest 1: Collect 5 events.
    // Quest 2: Discover 2 static POIs.
    // --------------------------------------------------------------------
    data class Quest(
        val id: Int,
        val title: String,
        val description: String,
        val rewardDescription: String,
        val target: Int,
        val progress: Int = 0,
        val completed: Boolean = false
    )

    private fun quest1Template(): Quest =
        Quest(
            id = 1,
            title = "First Mate",
            description = "Collect 5 events anywhere out at sea to prove " +
                    "you’re ready to join the crew.",
            rewardDescription = "+Score and fuel from event pickups.",
            target = 5
        )

    private fun quest2Template(): Quest =
        Quest(
            id = 2,
            title = "Harbour Tour",
            description = "Discover 2 static POIs such as Harbour, Shop or Lighthouse.",
            rewardDescription = "+1 achievement and bonus loot from events.",
            target = 2
        )

    private val _currentQuest = MutableStateFlow(quest1Template())
    val currentQuest: StateFlow<Quest> = _currentQuest

    // --------------------------------------------------------------------
    // Simple in-memory inventory (uses ItemEntity as model)
    // --------------------------------------------------------------------
    private val _inventory = MutableStateFlow<List<ItemEntity>>(emptyList())
    val inventory: StateFlow<List<ItemEntity>> = _inventory

    // --------------------------------------------------------------------
    // Services & persistence
    // --------------------------------------------------------------------
    private val repo = GameRepository.get(getApplication())
    private val locationService = LocationService(application)
    private val motionSensors = MotionSensors(application) { label, stepCount ->
        updateFromSensors(label, stepCount)
    }
    private val currentUserId = "local-user"

    // Quests / achievements counters + POI visits
    private val progressPrefs = application.getSharedPreferences("progress", 0)

    // POI visited state persisted in SharedPreferences
    private val visitedPois: MutableSet<String> =
        progressPrefs.getStringSet("visited_pois", emptySet())
            ?.toMutableSet() ?: mutableSetOf()

    private val _lastVisitedPoi = MutableStateFlow<String?>(null)
    val lastVisitedPoi: StateFlow<String?> = _lastVisitedPoi

    init {
        // Restore total distance
        totalDistanceKm = java.lang.Double.longBitsToDouble(
            progressPrefs.getLong(
                "total_distance_km_bits",
                java.lang.Double.doubleToRawLongBits(0.0)
            )
        )
        _distance.value = "%.2f".format(totalDistanceKm)

        // Seed a simple starting inventory (not persisted, but enough to demo categories)
        _inventory.value = listOf(
            ItemEntity(name = "Fuel Canister", type = "fuel", quantity = 2),
            ItemEntity(name = "Lucky Charm", type = "bonus", quantity = 1),
            ItemEntity(name = "Treasure Chest", type = "treasure", quantity = 1),
            ItemEntity(name = "Old Sea Map", type = "map", quantity = 1),
            ItemEntity(name = "Ancient Relic", type = "relic", quantity = 0)
        )

        // Restore quest chain state
        val quest1Done = progressPrefs.getBoolean("quest_1_completed", false)
        val quest2Done = progressPrefs.getBoolean("quest_2_completed", false)

        when {
            quest2Done -> {
                val q2 = quest2Template()
                _currentQuest.value = q2.copy(
                    progress = q2.target,
                    completed = true
                )
            }

            quest1Done -> {
                // Quest 1 completed earlier → start Quest 2, progress based on visited POIs
                val q2 = quest2Template()
                val progress = visitedPois.size.coerceAtMost(q2.target)
                _currentQuest.value = q2.copy(progress = progress, completed = progress >= q2.target)
            }

            else -> {
                _currentQuest.value = quest1Template()
            }
        }

        // GPS
        locationService.startLocationUpdates { loc ->
            Log.d(
                "MapViewModel",
                "RAW GPS Update: ${loc.latitude}, ${loc.longitude}, speed=${loc.speed}"
            )
            updateFromGps(loc.latitude, loc.longitude, loc.speed)
        }

        // Motion sensors
        motionSensors.start()

        // Listen to Room events → MapEvent UI list
        viewModelScope.launch(Dispatchers.IO) {
            repo.activeEvents().collectLatest { list ->
                _events.value = list.map { e ->
                    MapEvent(
                        id = e.eventId,
                        x = e.posX,
                        y = e.posY,
                        radius = e.radius,
                        score = e.score
                    )
                }
            }
        }

        // Seed at least one event on startup
        viewModelScope.launch(Dispatchers.IO) {
            repo.activeEvents().collectLatest { current ->
                if (current.isEmpty()) spawnRandomEvent()
            }
        }

        // Background cleaner for time-limited events
        viewModelScope.launch {
            while (isActive) {
                cleanupExpiredEvents()
                delay(10_000L) // every 10 seconds
            }
        }
    }

    // --------------------------------------------------------------------
    // GPS → world movement, depth, fuel, sea noise, persistence
    // --------------------------------------------------------------------
    fun updateFromGps(lat: Double, lon: Double, speedMps: Float) {
        viewModelScope.launch {
            // --- Distance (real world, Haversine) + heading ---
            var segmentKm = 0.0
            if (lastLat != null && lastLon != null) {
                val prevLat = lastLat!!
                val prevLon = lastLon!!

                segmentKm = haversine(prevLat, prevLon, lat, lon)
                totalDistanceKm += segmentKm
                _distance.value = "%.2f".format(totalDistanceKm)
                maybeUnlockDistanceAchievements(totalDistanceKm)

                // Persist total distance
                progressPrefs.edit {
                    putLong(
                        "total_distance_km_bits",
                        java.lang.Double.doubleToRawLongBits(totalDistanceKm)
                    )
                }

                // Compass heading (bearing from previous to current position)
                val dLon = (lon - prevLon).toRadians()
                val y = sin(dLon) * cos(lat.toRadians())
                val x = cos(prevLat.toRadians()) * sin(lat.toRadians()) -
                        sin(prevLat.toRadians()) * cos(lat.toRadians()) * cos(dLon)
                val bearingRad = atan2(y, x)
                val bearingDeg = (Math.toDegrees(bearingRad) + 360.0) % 360.0
                _headingDeg.value = bearingDeg.toFloat()
            }
            lastLat = lat
            lastLon = lon

            // --- Map raw lat/lon to a base fictional space [0..worldSize] ---
            val baseX = (((lon + 180.0) / 360.0).toFloat() * worldSize)
            val baseY = (((90.0 - lat) / 180.0).toFloat() * worldSize)

            if (lastBaseX == null || lastBaseY == null) {
                // First fix – just place boat at mapped position
                lastBaseX = baseX
                lastBaseY = baseY
                _boatX.value = baseX.coerceIn(0f, worldSize)
                _boatY.value = baseY.coerceIn(0f, worldSize)
                addPathPoint(_boatX.value, _boatY.value)
            } else {
                // Movement delta in mapped space
                val dx = baseX - lastBaseX!!
                val dy = baseY - lastBaseY!!
                lastBaseX = baseX
                lastBaseY = baseY

                // --- Deadzone: ignore very tiny GPS jitter ---
                val dist2 = dx * dx + dy * dy
                if (dist2 >= gpsDeadzoneSq) {
                    // Amplified movement so even tiny GPS changes are visible
                    val newX = (_boatX.value + dx * moveScale).coerceIn(0f, worldSize)
                    val newY = (_boatY.value + dy * moveScale).coerceIn(0f, worldSize)
                    _boatX.value = newX
                    _boatY.value = newY
                    addPathPoint(newX, newY)
                }
            }

            // --- Depth system: based on current boatY in world space ---
            val (speedMult, fuelMult, label) = depthModifiersFromY(_boatY.value)
            _depthLabel.value = label

            // --- Speed (km/h from GPS, then modified by depth) ---
            val kmh = speedMps * 3.6f
            val adjustedSpeed = kmh * speedMult
            _speed.value = "%.1f".format(adjustedSpeed)

            // --- Fuel: drain based on segment distance and depth ---
            if (segmentKm > 0.0 && _fuelPercent.value > 0) {
                val drain =
                    (segmentKm * baseConsumptionPerKm * fuelMult).toFloat()
                val newFuel = (_fuelPercent.value.toFloat() - drain).coerceIn(0f, 100f)
                _fuelPercent.value = newFuel.toInt()
            }

            // --- Sea noise (small random wobble in deep water) ---
            applySeaNoise()

            // --- Events & static POIs: collect / discover nearby ---
            checkProximityAndCollect(_boatX.value, _boatY.value)

            // --- Persist boat & leaderboard ---
            viewModelScope.launch(Dispatchers.IO) {
                repo.upsertBoat(currentUserId, _boatX.value, _boatY.value)
                repo.upsertLeaderboard(
                    LeaderboardEntryEntity(
                        userId = currentUserId,
                        distance = totalDistanceKm,
                        score = _collectedCount.value
                    )
                )
            }
        }
    }

    // --------------------------------------------------------------------
    // Depth modifiers
    // --------------------------------------------------------------------
    private fun depthModifiersFromY(y: Float): Triple<Float, Float, String> {
        val normalized = (y / worldSize).coerceIn(0f, 1f)

        return when {
            normalized < 1f / 3f -> {
                Triple(0.85f, 1.15f, "Depth: Shallow (×0.85)")
            }

            normalized < 2f / 3f -> {
                Triple(1.00f, 1.00f, "Depth: Normal (×1.00)")
            }

            else -> {
                Triple(1.10f, 0.95f, "Depth: Deep (×1.10)")
            }
        }
    }

    // --------------------------------------------------------------------
    // Sea noise (deep water wobble)
    // --------------------------------------------------------------------
    private fun applySeaNoise() {
        val normalizedY = (_boatY.value / worldSize).coerceIn(0f, 1f)

        // Only in deep water (bottom third)
        if (normalizedY < 2f / 3f) return

        val dx = (Random.nextFloat() * 2f - 1f) * deepNoiseAmplitude
        val dy = (Random.nextFloat() * 2f - 1f) * deepNoiseAmplitude

        val newX = (_boatX.value + dx).coerceIn(0f, worldSize)
        val newY = (_boatY.value + dy).coerceIn(0f, worldSize)

        _boatX.value = newX
        _boatY.value = newY
        addPathPoint(newX, newY)
    }

    // --------------------------------------------------------------------
    // Path / trail support
    // --------------------------------------------------------------------
    private fun addPathPoint(x: Float, y: Float) {
        val current = _pathPoints.value
        val next = (current + (x to y))
        _pathPoints.value =
            if (next.size > maxPathPoints) next.takeLast(maxPathPoints) else next
    }

    // --------------------------------------------------------------------
    // Heatmap support
    // --------------------------------------------------------------------
    private fun registerHeatPoint(x: Float, y: Float, boost: Float = 1f) {
        val intensity = (0.5f * boost).coerceIn(0.1f, 1f)
        val current = _heatPoints.value.toMutableList()
        current.add(HeatPoint(x, y, intensity))
        if (current.size > maxHeatPoints) {
            val drop = current.size - maxHeatPoints
            repeat(drop) {
                if (current.isNotEmpty()) current.removeAt(0)
            }
        }
        _heatPoints.value = current
    }

    // --------------------------------------------------------------------
    // Sensors
    // --------------------------------------------------------------------
    private fun updateFromSensors(activityLabel: String, stepCount: Int) {
        viewModelScope.launch {
            _activity.value = activityLabel
            _steps.value = stepCount.toString()
        }
    }

    // --------------------------------------------------------------------
    // Events & static POIs
    // --------------------------------------------------------------------
    /** Spawn a random event; ~50% are time-limited (2 minutes). */
    fun spawnRandomEvent() {
        viewModelScope.launch(Dispatchers.IO) {
            val e = EventEntity(
                posX = Random.nextInt(100, (worldSize - 100).toInt()).toFloat(),
                posY = Random.nextInt(100, (worldSize - 100).toInt()).toFloat(),
                radius = 60f,
                score = 10
            )
            val id = repo.insertEvent(e)

            // Add to heatmap (spawn position is a hotspot)
            registerHeatPoint(e.posX, e.posY, boost = 1f)

            // 50% chance to make this event time-limited (2 minutes lifetime)
            if (Random.nextBoolean()) {
                val ttlMs = 2 * 60 * 1000L
                val expiresAt = System.currentTimeMillis() + ttlMs
                timeLimitedEvents[id] = expiresAt
                Log.d("MapViewModel", "Spawned TIME-LIMITED event id=$id, expiresAt=$expiresAt")
            } else {
                Log.d("MapViewModel", "Spawned normal event id=$id")
            }
        }
    }

    /**
     * Remove events whose TTL has expired from both DB and in-memory map,
     * and increment expiredEventsCount for UI.
     */
    private suspend fun cleanupExpiredEvents() {
        if (timeLimitedEvents.isEmpty()) return
        val now = System.currentTimeMillis()
        val expiredIds = timeLimitedEvents.filterValues { it <= now }.keys
        if (expiredIds.isEmpty()) return

        withContext(Dispatchers.IO) {
            expiredIds.forEach { id ->
                repo.deleteEventById(id)
                Log.d("MapViewModel", "Expired event removed id=$id")
            }
        }
        expiredIds.forEach { timeLimitedEvents.remove(it) }
        _expiredEventsCount.value = _expiredEventsCount.value + expiredIds.size
    }

    private fun checkProximityAndCollect(bx: Float, by: Float) {
        // --- Events (Room-backed) ---
        val snapshot = _events.value
        val within = if (snapshot.isEmpty()) {
            emptyList()
        } else {
            snapshot.filter { e ->
                val dx = e.x - bx
                val dy = e.y - by
                val dist2 = dx * dx + dy * dy
                dist2 <= e.radius.pow(2)
            }
        }

        if (within.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                within.forEach {
                    repo.deleteEventById(it.id)
                    timeLimitedEvents.remove(it.id)

                    // collected events are strong hotspots
                    registerHeatPoint(it.x, it.y, boost = 1.3f)
                }
                _collectedCount.value = _collectedCount.value + within.size

                // quests_completed++ (used by leaderboard & trophies)
                incQuests(within.size)

                // Fuel reward: +5% per event, clamped
                val bonus = within.size * 5
                val newFuel = (_fuelPercent.value + bonus).coerceIn(0, 100)
                _fuelPercent.value = newFuel

                // Quest 1: progress based on events collected
                val quest = _currentQuest.value
                if (!quest.completed && quest.id == 1) {
                    val newProgress = (quest.progress + within.size).coerceAtMost(quest.target)
                    val completed = newProgress >= quest.target
                    _currentQuest.value = quest.copy(
                        progress = newProgress,
                        completed = completed
                    )
                    if (completed) {
                        progressPrefs.edit {
                            putBoolean("quest_1_completed", true)
                        }
                        viewModelScope.launch(Dispatchers.Main) {
                            Toast.makeText(
                                getApplication(),
                                "Quest completed: ${quest.title}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        // Unlock next quest in the chain
                        startQuest2()
                    }
                }

                // Random fancy item rewards from events
                grantRandomItemRewards(within.size)

                viewModelScope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        getApplication(),
                        "Collected ${within.size} event(s)!",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                Log.d("MapViewModel", "Collected ${within.size} event(s)")
            }
        }

        // --- Static POIs (Harbour / Shop / Lighthouse) ---
        val poiHit = staticPoiList.firstOrNull { poi ->
            if (visitedPois.contains(poi.id)) return@firstOrNull false
            val dx = poi.x - bx
            val dy = poi.y - by
            val dist2 = dx * dx + dy * dy
            dist2 <= poi.radius * poi.radius
        }

        if (poiHit != null) {
            visitedPois += poiHit.id
            progressPrefs.edit {
                putStringSet("visited_pois", visitedPois)
            }
            _lastVisitedPoi.value = poiHit.label
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(
                    getApplication(),
                    "${poiHit.label} discovered!",
                    Toast.LENGTH_SHORT
                ).show()
            }
            Log.d("MapViewModel", "Visited POI: ${poiHit.label}")

            // Quest 2: progress based on POIs discovered
            updatePoiQuestProgress()
        }
    }

    fun refuel() {
        _fuelPercent.value = 100
    }

    // --------------------------------------------------------------------
    // Inventory actions (in-memory)
    // --------------------------------------------------------------------
    fun useFuelItem() {
        val current = _inventory.value
        val fuelItemIndex = current.indexOfFirst { it.type.equals("fuel", ignoreCase = true) && it.quantity > 0 }
        if (fuelItemIndex == -1) return

        val item = current[fuelItemIndex]
        val updatedItem = item.copy(quantity = item.quantity - 1)
        _inventory.value = current.toMutableList().also {
            it[fuelItemIndex] = updatedItem
        }
        _fuelPercent.value = 100

        viewModelScope.launch(Dispatchers.Main) {
            Toast.makeText(
                getApplication(),
                "Used ${item.name}, fuel refilled!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun grantRandomItemRewards(eventsCollected: Int) {
        if (eventsCollected <= 0) return

        val pool = listOf("fuel", "treasure", "map", "relic", "bonus")
        val current = _inventory.value.toMutableList()

        repeat(eventsCollected) {
            val type = pool.random()
            val name = when (type) {
                "fuel" -> "Fuel Canister"
                "treasure" -> "Treasure Chest"
                "map" -> "Sea Map Fragment"
                "relic" -> "Ancient Relic"
                else -> "Lucky Charm"
            }

            val idx = current.indexOfFirst { it.type.equals(type, ignoreCase = true) && it.name == name }
            if (idx >= 0) {
                val existing = current[idx]
                current[idx] = existing.copy(quantity = existing.quantity + 1)
            } else {
                current += ItemEntity(
                    name = name,
                    type = type,
                    quantity = 1
                )
            }
        }

        _inventory.value = current
    }

    // --------------------------------------------------------------------
    // Quests / Achievements (prefs)
    // --------------------------------------------------------------------
    private fun incQuests(by: Int) {
        val cur = progressPrefs.getInt("quests_completed", 0)
        progressPrefs.edit {
            putInt("quests_completed", cur + by)
        }
    }

    private fun maybeUnlockDistanceAchievements(totalKm: Double) {
        val already = progressPrefs.getInt("achievements_done", 0)
        if (totalKm >= 1.0 && already < 1) {
            progressPrefs.edit {
                putInt("achievements_done", 1)
            }
        }
    }

    private fun addAchievements(amount: Int) {
        if (amount <= 0) return
        val cur = progressPrefs.getInt("achievements_done", 0)
        progressPrefs.edit {
            putInt("achievements_done", cur + amount)
        }
    }

    private fun startQuest2() {
        val template = quest2Template()
        val progress = visitedPois.size.coerceAtMost(template.target)
        val completed = progress >= template.target
        _currentQuest.value = template.copy(progress = progress, completed = completed)
        if (completed) {
            progressPrefs.edit {
                putBoolean("quest_2_completed", true)
            }
            addAchievements(1)
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(
                    getApplication(),
                    "Quest completed: ${template.title}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun updatePoiQuestProgress() {
        val quest = _currentQuest.value
        if (quest.id != 2 || quest.completed) return

        val newProgress = visitedPois.size.coerceAtMost(quest.target)
        val completed = newProgress >= quest.target

        _currentQuest.value = quest.copy(
            progress = newProgress,
            completed = completed
        )

        if (completed) {
            progressPrefs.edit {
                putBoolean("quest_2_completed", true)
            }
            addAchievements(1)
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(
                    getApplication(),
                    "Quest completed: ${quest.title}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // --------------------------------------------------------------------
    // Utilities
    // --------------------------------------------------------------------
    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = (lat2 - lat1).toRadians()
        val dLon = (lon2 - lon1).toRadians()
        val a = sin(dLat / 2).pow(2) +
                cos(lat1.toRadians()) * cos(lat2.toRadians()) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun Double.toRadians(): Double = this * Math.PI / 180.0

    override fun onCleared() {
        super.onCleared()
        locationService.stop()
        motionSensors.stop()
    }
}
