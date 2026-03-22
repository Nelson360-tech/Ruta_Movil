package com.example.rutamovil.domain.usecase.favorites

import com.example.rutamovil.data.repository.FavoritesRepository
import com.example.rutamovil.data.database.RutaFavorita

class SaveFavoriteUseCase(private val repository: FavoritesRepository) {
    suspend operator fun invoke(ruta: RutaFavorita) = repository.saveFavorite(ruta)
}