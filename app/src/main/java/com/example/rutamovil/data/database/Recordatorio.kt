package com.example.rutamovil.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recordatorios")
data class Recordatorio(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val rutaId: Int = 0,
    val origenLat: Double,
    val origenLng: Double,
    val origenNombre: String,
    val destinoLat: Double,
    val destinoLng: Double,
    val destinoNombre: String,
    val modoTransporte: String,
    val horaDeseadaLlegada: Long,
    val activo: Boolean = true
)