package com.example.rutamovil.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rutas_favoritas")
data class RutaFavorita(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val origenNombre: String,
    val origenLat: Double,
    val origenLng: Double,
    val destinoNombre: String,
    val destinoLat: Double,
    val destinoLng: Double,
    val modoTransporte: String
)