package com.example.rutamovil.domain.model.usecases.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.rutamovil.data.database.Recordatorio
import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.ui.components.ReminderReceiver
import com.google.android.gms.maps.model.LatLng
import java.util.Calendar
import java.util.concurrent.TimeUnit
import com.example.rutamovil.repository.ReminderRepository

class ScheduleReminderUseCase(
    private val reminderRepository: ReminderRepository,  // ← ANTES era RutaDao
    private val context: Context
) {

    suspend operator fun invoke(
        origin: LatLng,
        destination: LatLng,
        originName: String,
        destinationName: String,
        mode: String,
        horaDeseadaLlegada: Calendar,
        duracionMinutos: Int
    ) {
        // Calcular hora de salida
        val horaSalida = horaDeseadaLlegada.timeInMillis -
                TimeUnit.MINUTES.toMillis(duracionMinutos.toLong())

        // Crear Intent para el Receiver
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("RUTA_NOMBRE", "$originName → $destinationName")
            putExtra("ORIGEN_NOMBRE", originName)
            putExtra("DESTINO_NOMBRE", destinationName)
            putExtra("MODO", mode)
            putExtra("NOTIFICATION_ID", System.currentTimeMillis().toInt())
        }

        // PendingIntent
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            intent.getIntExtra("NOTIFICATION_ID", 0),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Programar con AlarmManager
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                horaSalida,
                pendingIntent
            )
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                horaSalida,
                pendingIntent
            )
        }

        // Guardar en base de datos
        val recordatorio = Recordatorio(
            rutaId = 0,
            origenLat = origin.latitude,
            origenLng = origin.longitude,
            origenNombre = originName,
            destinoLat = destination.latitude,
            destinoLng = destination.longitude,
            destinoNombre = destinationName,
            modoTransporte = mode,
            horaDeseadaLlegada = horaDeseadaLlegada.timeInMillis,
            activo = true
        )
        reminderRepository.saveReminder(recordatorio)  // ← ANTES era dao.insertarRecordatorio
    }
}