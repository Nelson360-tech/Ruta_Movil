package com.example.rutamovil.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.usecases.reminders.ScheduleReminderUseCase
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import android.app.AlertDialog
import android.content.Context
import android.widget.TimePicker
import android.os.Build
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val scheduleReminderUseCase: ScheduleReminderUseCase
) : ViewModel() {

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _result = MutableLiveData<String?>()
    val result: LiveData<String?> = _result

    fun scheduleReminder(
        origin: LatLng,
        destination: LatLng,
        originName: String,
        destinationName: String,
        mode: String,
        horaDeseadaLlegada: Calendar,
        duracionMinutos: Int
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                withContext(Dispatchers.IO) {
                    scheduleReminderUseCase(
                        origin, destination,
                        originName, destinationName,
                        mode, horaDeseadaLlegada, duracionMinutos
                    )
                }
                _result.value = "Recordatorio programado"
            } catch (e: Exception) {
                _result.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearResult() {
        _result.value = null
    }

    fun mostrarDialogoHoraLlegada(
        context: Context,
        onTimeSelected: (Calendar) -> Unit
    ) {
        val calendar = Calendar.getInstance()
        val timePicker = TimePicker(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            timePicker.hour = calendar.get(Calendar.HOUR_OF_DAY)
            timePicker.minute = calendar.get(Calendar.MINUTE)
        } else {
            timePicker.setCurrentHour(calendar.get(Calendar.HOUR_OF_DAY))
            timePicker.setCurrentMinute(calendar.get(Calendar.MINUTE))
        }

        timePicker.setIs24HourView(true)

        AlertDialog.Builder(context)
            .setTitle("¿A qué hora quieres llegar?")
            .setMessage("Selecciona la hora deseada de llegada")
            .setView(timePicker)
            .setPositiveButton("Programar") { _, _ ->
                val horaDeseada = Calendar.getInstance().apply {
                    val hour = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        timePicker.hour
                    } else {
                        timePicker.currentHour
                    }
                    val minute = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        timePicker.minute
                    } else {
                        timePicker.currentMinute
                    }
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onTimeSelected(horaDeseada)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}