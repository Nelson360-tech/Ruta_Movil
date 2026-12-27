package com.example.rutamovil.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey
    val id: String,
    val dayOfWeek: Int,
    val timeWindow: Long,
    val originLat: Double,
    val originLng: Double,
    val destinationLat: Double,
    val destinationLng: Double,
    val confidence: Float
)