package com.example.rutamovil.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rutamovil.data.database.HistorialRuta
import com.example.rutamovil.data.database.RutaDao
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val dao: RutaDao
) : ViewModel() {

    private val _history = MutableLiveData<List<HistorialRuta>>()
    val history: LiveData<List<HistorialRuta>> = _history

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    fun loadRecentHistory() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = withContext(Dispatchers.IO) {
                    dao.obtenerHistorialReciente()
                }
                _history.value = result
            } catch (e: Exception) {
                _history.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearHistory() {
        _history.value = emptyList()
    }
}