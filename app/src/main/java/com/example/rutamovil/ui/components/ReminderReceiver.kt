package com.example.rutamovil.ui.components

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Extraer información del intent
        val rutaNombre = intent.getStringExtra("RUTA_NOMBRE") ?: "Ruta guardada"
        val destinoNombre = intent.getStringExtra("DESTINO_NOMBRE") ?: "destino"
        val origenNombre = intent.getStringExtra("ORIGEN_NOMBRE") ?: "origen"
        val modoTransporte = intent.getStringExtra("MODO") ?: "coche"

        // Crear canal de notificación (necesario en Android 8+)
        createNotificationChannel(context)

        // Construir notificación
        val notification = NotificationCompat.Builder(context, "RUTA_CHANNEL")
            .setSmallIcon(android.R.drawable.ic_dialog_info) // Cambia por tu icono
            .setContentTitle("⏰ ¡Hora de salir!")
            .setContentText("Tu ruta a $destinoNombre en $modoTransporte")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("Desde: $origenNombre\nHora de salida programada"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        // Mostrar notificación
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(intent.getIntExtra("NOTIFICATION_ID", 0), notification)
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "RUTA_CHANNEL",
                "Recordatorios de RutaMóvil",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones para recordar salidas programadas"
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}