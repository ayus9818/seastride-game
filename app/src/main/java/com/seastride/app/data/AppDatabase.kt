package com.seastride.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.seastride.app.data.dao.*
import com.seastride.app.data.entities.*

@Database(
    entities = [
        BoatEntity::class,
        EventEntity::class,
        LeaderboardEntryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun boatDao(): BoatDao
    abstract fun eventDao(): EventDao
    abstract fun leaderboardDao(): LeaderboardDao
}
