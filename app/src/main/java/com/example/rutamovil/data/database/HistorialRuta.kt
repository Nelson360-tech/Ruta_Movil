package com.example.rutamovil.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "historial_rutas")
data class HistorialRuta(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val origenLat: Double,
    val origenLng: Double,
    val origenNombre: String,
    val destinoLat: Double,
    val destinoLng: Double,
    val destinoNombre: String,
    val modoTransporte: String,
    val duracionMinutos: Int,
    val timestamp: Long,           // Para ordenar por fecha
    val horaDelDia: Int,            // Para detectar patrones horarios
    val diaSemana: Int              // Para detectar patrones semanales
)