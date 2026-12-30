package com.example.rutamovil.ui.helpers

import android.widget.Toast
import com.example.rutamovil.viewmodel.ReminderViewModel
import com.example.rutamovil.usecases.route.CalculateDurationUseCase
import com.google.android.gms.maps.model.LatLng
import java.util.Calendar
import com.example.rutamovil.R

class ReminderHelper(
    private val calculateDurationUseCase: CalculateDurationUseCase,
    private val reminderViewModel: ReminderViewModel
) {
    fun schedule(
        origin: LatLng,
        destination: LatLng,
        originName: String,
        destinationName: String,
        mode: String,
        horaDeseada: Calendar,
        context: android.content.Context
    ) {
        calculateDurationUseCase(origin, destination, mode) { duracionMinutos ->
            if (duracionMinutos == null) {
                Toast.makeText(context, context.getString(R.string.no_se_pudo_calcular_duracion), Toast.LENGTH_SHORT).show()
                return@calculateDurationUseCase
            }

            reminderViewModel.scheduleReminder(
                origin, destination,
                originName, destinationName,
                mode, horaDeseada, duracionMinutos
            )
        }
    }
}