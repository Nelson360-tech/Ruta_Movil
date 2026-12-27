package com.example.rutamovil.usecases.share

import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.google.android.gms.maps.model.LatLng

class ShareUseCase(
    private val context: Context
) {
    operator fun invoke(
        origin: LatLng,
        destination: LatLng,
        originName: String,
        destinationName: String,
        mode: String
    ) {
        val mensaje = buildString {
            append("🚗 *Ruta calculada con RutaMóvil*\n\n")
            append("📍 *Origen:* $originName\n")
            append("📍 *Destino:* $destinationName\n")
            append("🚀 *Modo:* $mode\n")
            append("\n🔗 *Enlace a Google Maps:*\n")
            append("https://www.google.com/maps/dir/?api=1&origin=${origin.latitude},${origin.longitude}&destination=${destination.latitude},${destination.longitude}&travelmode=$mode")
        }

        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_TEXT, mensaje)
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, mensaje)
                }
                context.startActivity(Intent.createChooser(fallbackIntent, "Compartir ruta con..."))
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error al compartir: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}