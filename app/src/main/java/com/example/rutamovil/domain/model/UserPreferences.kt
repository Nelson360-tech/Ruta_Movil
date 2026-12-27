package com.example.rutamovil.domain.model

data class UserPreferences(
    val evitarTrafico: Boolean = false,
    val preferirAutopistas: Boolean = true,
    val modoTransportePreferido: String = "driving"
)