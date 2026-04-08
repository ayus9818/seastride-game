package com.seastride.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.seastride.app.data.entities.BoatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BoatDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(boat: BoatEntity)

    @Query("SELECT * FROM Boat WHERE userId = :userId LIMIT 1")
    fun boatForUser(userId: String): Flow<BoatEntity?>
}
