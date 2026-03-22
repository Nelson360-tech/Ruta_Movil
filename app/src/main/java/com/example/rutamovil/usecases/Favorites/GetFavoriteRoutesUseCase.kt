package com.example.rutamovil.domain.model.usecases.Favorites

import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.data.database.RutaFavorita

class GetFavoriteRoutesUseCase(
    private val dao: RutaDao
) {
    suspend operator fun invoke(): List<RutaFavorita> {
        return dao.obtenerTodasLasRutas()
    }
}