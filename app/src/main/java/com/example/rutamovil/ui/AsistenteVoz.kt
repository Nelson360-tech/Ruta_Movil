package com.example.rutamovil.ui

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.rutamovil.data.api.AsistenteClient
import com.example.rutamovil.data.api.ContextoAsistente
import kotlinx.coroutines.launch
import java.util.Locale
import com.example.rutamovil.R

class AsistenteVoz(private val activity: FragmentActivity) {

    private val cliente = AsistenteClient()
    private var tts: TextToSpeech? = null
    private var ttsListo = false
    private var recognizer: SpeechRecognizer? = null
    private var campoActual: EditText? = null

    private val CODIGO_PERMISO_MIC = 200

    init {
        tts = TextToSpeech(activity) { estado ->
            if (estado == TextToSpeech.SUCCESS) {
                tts?.language = Locale("es", "ES")
                ttsListo = true
            }
        }
    }

    /**
     * Punto de entrada del botón 🤖: escucha directamente.
     * Si no se puede escuchar, abre el cuadro de texto.
     */
    fun preguntar(obtenerContexto: suspend () -> ContextoAsistente) {
        if (!SpeechRecognizer.isRecognitionAvailable(activity)) {
            mostrarDialogo(obtenerContexto)
            return
        }

        if (ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                CODIGO_PERMISO_MIC
            )
            Toast.makeText(
                activity,
                activity.getString(R.string.permiso_microfono),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        tts?.stop()
        escuchar(obtenerContexto)
    }

    private fun mostrarDialogo(obtenerContexto: suspend () -> ContextoAsistente) {
        val campo = EditText(activity).apply {
            hint = "Pregúntame algo..."
            setPadding(40, 40, 40, 40)
        }
        campoActual = campo

        val contenedor = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 20)
            addView(campo)
        }

        val sugerencias = listOf(
            "¿Hay incidencias en mi ruta?",
            "¿Cuánto tardo?",
            "¿Cómo voy?"
        )
        sugerencias.forEach { texto ->
            val boton = Button(activity).apply {
                this.text = texto
                textSize = 14f
                setOnClickListener {
                    campo.setText(texto)
                    enviar(texto, obtenerContexto)
                }
            }
            contenedor.addView(boton)
        }

        AlertDialog.Builder(activity)
            .setTitle("Asistente")
            .setView(contenedor)
            .setPositiveButton("Preguntar") { _, _ ->
                val texto = campo.text.toString().trim()
                if (texto.isEmpty()) {
                    Toast.makeText(activity, activity.getString(R.string.asistente_escribe_pregunta), Toast.LENGTH_SHORT).show()
                } else {
                    enviar(texto, obtenerContexto)
                }
            }
            .setNeutralButton("Hablar") { _, _ ->
                preguntar(obtenerContexto)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun escuchar(obtenerContexto: suspend () -> ContextoAsistente) {
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(activity).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    Toast.makeText(activity, activity.getString(R.string.asistente_escuchando), Toast.LENGTH_SHORT).show()
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    Toast.makeText(
                        activity,
                        activity.getString(R.string.asistente_no_entendido),
                        Toast.LENGTH_SHORT
                    ).show()
                    mostrarDialogo(obtenerContexto)
                }

                override fun onResults(results: Bundle?) {
                    val texto = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (texto.isNotBlank()) {
                        enviar(texto, obtenerContexto)
                    } else {
                        mostrarDialogo(obtenerContexto)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla ahora")
        }
        recognizer?.startListening(intent)
    }

    private fun enviar(texto: String, obtenerContexto: suspend () -> ContextoAsistente) {
        Toast.makeText(activity, activity.getString(R.string.asistente_pensando), Toast.LENGTH_SHORT).show()
        activity.lifecycleScope.launch {
            val contexto = obtenerContexto()
            cliente.preguntar(texto, contexto) { respuesta ->
                if (respuesta == null) {
                    Toast.makeText(
                        activity,
                        activity.getString(R.string.asistente_sin_respuesta),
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
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
    }
}