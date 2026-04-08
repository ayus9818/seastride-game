package com.seastride.app.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.seastride.app.data.entities.LeaderboardEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LeaderboardDao {
    @Upsert
    suspend fun upsert(entry: LeaderboardEntryEntity)

    @Query("""
        SELECT * FROM leaderboard_entries
        ORDER BY distance DESC
        LIMIT 50
    """)
    fun topDistance(): Flow<List<LeaderboardEntryEntity>>

    @Query("""
        SELECT * FROM leaderboard_entries
        ORDER BY score DESC, lastUpdatedAt DESC
        LIMIT 50
    """)
    fun topScore(): Flow<List<LeaderboardEntryEntity>>
}