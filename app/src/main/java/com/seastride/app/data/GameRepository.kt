package com.seastride.app.data

import android.content.Context
import androidx.room.Room
import com.seastride.app.data.dao.*
import com.seastride.app.data.entities.*
import kotlinx.coroutines.flow.Flow

class GameRepository private constructor(context: Context) {
    private val db: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "seastride.db"
    )
        .fallbackToDestructiveMigration()
        .build()

    private val boatDao: BoatDao = db.boatDao()
    private val eventDao: EventDao = db.eventDao()
    private val leaderboardDao: LeaderboardDao = db.leaderboardDao()

    // --- Boat ---
    fun boatForUser(userId: String) = boatDao.boatForUser(userId)
    suspend fun upsertBoat(userId: String, x: Float, y: Float) =
        boatDao.upsert(BoatEntity(posX = x, posY = y, userId = userId))

    // --- Events ---
    fun activeEvents(): Flow<List<EventEntity>> = eventDao.activeEvents()
    suspend fun insertEvent(e: EventEntity): Long = eventDao.insert(e)   // <-- return Long
    suspend fun deleteEventById(id: Long) = eventDao.deleteById(id)

    // --- Leaderboard ---
    fun topDistance(): Flow<List<LeaderboardEntryEntity>> = leaderboardDao.topDistance()
    fun topScore(): Flow<List<LeaderboardEntryEntity>> = leaderboardDao.topScore()
    suspend fun upsertLeaderboard(entry: LeaderboardEntryEntity) =
        leaderboardDao.upsert(entry)

    

    companion object {
        @Volatile private var INSTANCE: GameRepository? = null
        fun get(context: Context): GameRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: GameRepository(context).also { INSTANCE = it }
            }
    }
}
