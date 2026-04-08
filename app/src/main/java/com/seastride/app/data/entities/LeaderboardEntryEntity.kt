package com.seastride.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntryEntity(
    @PrimaryKey val userId: String,            // <-- key by user
    val distance: Double,
    val score: Int,
    val lastUpdatedAt: Long = System.currentTimeMillis()
)
