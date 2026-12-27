package com.example.rutamovil.data.repository

import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.data.database.RutaFavorita

class FavoritesRepository(private val dao: RutaDao) {
    suspend fun saveFavorite(ruta: RutaFavorita) = dao.insertarRuta(ruta)
    suspend fun getFavorites(): List<RutaFavorita> = dao.obtenerTodasLasRutas()
}