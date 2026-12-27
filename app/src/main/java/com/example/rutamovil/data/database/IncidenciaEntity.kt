package com.example.rutamovil.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "incidencias_dgt")
data class IncidenciaEntity(
    @PrimaryKey val id: String,
    val tipo: String,
    val causa: String,
    val carretera: String,
    val km: String,
    val sentido: String,
    val provincia: String,
    val descripcion: String,
    val latitud: Double,
    val longitud: Double,
    val inicio: String,
    val fin: String,
    val estado: String
)