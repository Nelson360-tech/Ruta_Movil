package com.example.rutamovil.ui

import android.app.AlertDialog
import android.speech.tts.TextToSpeech
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.rutamovil.data.api.AsistenteClient
import com.example.rutamovil.data.api.ContextoAsistente
import kotlinx.coroutines.launch
import java.util.Locale

class AsistenteVoz(private val activity: FragmentActivity) {

    private val cliente = AsistenteClient()
    private var tts: TextToSpeech? = null
    private var ttsListo = false

    init {
        tts = TextToSpeech(activity) { estado ->
            if (estado == TextToSpeech.SUCCESS) {
                tts?.language = Locale("es", "ES")
                ttsListo = true
            }
        }
    }

    fun preguntar(obtenerContexto: suspend () -> ContextoAsistente) {
        val campo = EditText(activity).apply {
            hint = "Pregúntame algo..."
            setPadding(40, 40, 40, 40)
        }
        AlertDialog.Builder(activity)
            .setTitle("Asistente")
            .setView(campo)
            .setPositiveButton("Preguntar") { _, _ ->
                val texto = campo.text.toString().trim()
                if (texto.isEmpty()) {
                    Toast.makeText(activity, "Escribe una pregunta", Toast.LENGTH_SHORT).show()
                } else {
                    enviar(texto, obtenerContexto)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun enviar(texto: String, obtenerContexto: suspend () -> ContextoAsistente) {
        Toast.makeText(activity, "Pensando...", Toast.LENGTH_SHORT).show()
        activity.lifecycleScope.launch {
            val contexto = obtenerContexto()
            cliente.preguntar(texto, contexto) { respuesta ->
                if (respuesta == null) {
                    Toast.makeText(
                        activity,
                        "El asistente no responde. ¿Está arrancado el servidor?",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(activity, respuesta, Toast.LENGTH_LONG).show()
                    hablar(respuesta)
                }
            }
        }
    }

    private fun hablar(texto: String) {
        if (ttsListo) {
            tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "asistente")
        }
    }

    fun cerrar() {
        tts?.stop()
        tts?.shutdown()
    }
}