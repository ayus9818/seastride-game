package com.seastride.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.seastride.app.data.entities.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: EventEntity): Long

    @Query("DELETE FROM Event WHERE eventId = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM Event WHERE expireTime > :now")
    fun activeEvents(now: Long = System.currentTimeMillis()): Flow<List<EventEntity>>
}
