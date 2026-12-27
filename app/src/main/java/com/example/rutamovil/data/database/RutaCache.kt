package com.example.rutamovil.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cache_rutas")
data class RutaCache(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val origenLat: Double,
    val origenLng: Double,
    val destinoLat: Double,
    val destinoLng: Double,
    val modoTransporte: String,
    val resultadoJson: String,
    val timestamp: Long,
    val distancia: String,
    val duracion: String
)