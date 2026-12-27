package com.example.rutamovil.data.models

data class Consejo(
    val id: String? = null,
    val usur_id: String? = null,  // ← Cambiar de "usurario_id" a "usur_id"
    val origen_lat: Double,
    val origen_lng: Double,
    val destino_lat: Double,
    val destino_lng: Double,  // ← Ya está bien
    val modo_transporte: String? = null,
    val texto: String,
    val tipo: String = "permanente",  // ← Esto va a la columna "texto" con default
    val votos_positivos: Int = 0,
    val votos_negativos: Int = 0,
    val destino_nombre: String? = null
)