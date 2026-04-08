package com.seastride.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Boat")
data class BoatEntity(
    @PrimaryKey(autoGenerate = true) val boatId: Long = 0,
    val posX: Float,
    val posY: Float,
    val userId: String
)
