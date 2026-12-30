package com.example.rutamovil.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rutamovil.data.database.RutaFavorita
import com.example.rutamovil.usecases.Favorites.GetFavoriteRoutesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val getFavoriteRoutesUseCase: GetFavoriteRoutesUseCase
) : ViewModel() {

    private val _favorites = MutableLiveData<List<RutaFavorita>>()
    val favorites: LiveData<List<RutaFavorita>> = _favorites

    fun loadFavorites() {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    getFavoriteRoutesUseCase()
                }
                _favorites.value = result
            } catch (e: Exception) {
                _favorites.value = emptyList()
            }
        }
    }
}