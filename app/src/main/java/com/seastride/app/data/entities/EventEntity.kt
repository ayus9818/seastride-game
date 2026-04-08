package com.seastride.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Event")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0,
    val posX: Float,
    val posY: Float,
    val radius: Float = 60f,
    val score: Int = 10,
    val spawnTime: Long = System.currentTimeMillis(),
    val expireTime: Long = spawnTime + 3600000L // 1h
)
