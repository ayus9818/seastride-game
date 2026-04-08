package com.seastride.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seastride.app.data.GameRepository
import com.seastride.app.data.entities.LeaderboardEntryEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * LeaderboardViewModel
 *
 * Combines multiple metrics into a single leaderboard row:
 *  - Distance (km)   from Room (LeaderboardEntryEntity.distance)
 *  - Score          from Room (LeaderboardEntryEntity.score)
 *  - Quests         from SharedPreferences "progress"
 *  - Achievements   from SharedPreferences "progress"
 *
 * For now, quest/achievement stats are only meaningful for the local user
 * ("local-user"), other users default to 0.
 */
data class LeaderboardRow(
    val userId: String,
    val displayName: String,
    val distanceKm: String,
    val questsCompleted: Int,
    val achievements: Int,
    val score: Int
)

class LeaderboardViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = GameRepository.get(application)
    // Use the Application instance (safe to keep in a ViewModel)
    private val app: Application = application

    private val _rows = MutableStateFlow<List<LeaderboardRow>>(emptyList())
    val rows: StateFlow<List<LeaderboardRow>> = _rows

    init {
        // Collect leaderboard data and map to combined rows
        viewModelScope.launch {
            repo.topDistance().collectLatest { list ->
                _rows.value = mapToRows(list)
            }
        }
    }

    private fun mapToRows(src: List<LeaderboardEntryEntity>): List<LeaderboardRow> {
        if (src.isEmpty()) return emptyList()

        val prefs = app.getSharedPreferences("progress", 0)
        val localQuests = prefs.getInt("quests_completed", 0)
        val localAchievements = prefs.getInt("achievements_done", 0)

        return src.mapIndexed { index, e ->
            val displayName = nameFromUserId(e.userId, index)
            val questsCompleted =
                if (e.userId == "local-user") localQuests else 0
            val achievements =
                if (e.userId == "local-user") localAchievements else 0

            LeaderboardRow(
                userId = e.userId,
                displayName = displayName,
                distanceKm = String.format(Locale.getDefault(), "%.2f km", e.distance),
                questsCompleted = questsCompleted,
                achievements = achievements,
                score = e.score
            )
        }
    }

    private fun nameFromUserId(id: String, idx: Int): String {
        return if (id == "local-user") {
            app.getSharedPreferences("settings", 0)
                .getString("nickname", "You") ?: "You"
        } else {
            "Player ${idx + 1}"
        }
    }
}
