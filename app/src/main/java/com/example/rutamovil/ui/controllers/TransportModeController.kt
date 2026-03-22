package com.example.rutamovil.ui

import android.widget.Button
import androidx.core.content.ContextCompat
import com.example.rutamovil.R

class TransportModeController(
    private val btnDriving: Button,
    private val btnWalking: Button,
    private val btnBicycling: Button,
    private val btnTransit: Button,
    private val onModeSelected: (String) -> Unit
) {

    private val defaultColor: Int
    private val selectedColor: Int

    init {
        // Obtener colores
        defaultColor = ContextCompat.getColor(btnDriving.context, android.R.color.darker_gray)
        selectedColor = ContextCompat.getColor(btnDriving.context, android.R.color.holo_green_light)

        // Configurar listeners
        setupListeners()
    }

    private fun setupListeners() {
        btnDriving.setOnClickListener {
            selectMode("driving")
            onModeSelected("driving")
        }

        btnWalking.setOnClickListener {
            selectMode("walking")
            onModeSelected("walking")
        }

        btnBicycling.setOnClickListener {
            selectMode("bicycling")
            onModeSelected("bicycling")
        }

        btnTransit.setOnClickListener {
            selectMode("transit")
            onModeSelected("transit")
        }
    }

    fun selectMode(mode: String) {
        // Resetear todos
        resetAllButtons()

        // Resaltar el seleccionado
        when (mode) {
            "driving" -> btnDriving.setBackgroundColor(selectedColor)
            "walking" -> btnWalking.setBackgroundColor(selectedColor)
            "bicycling" -> btnBicycling.setBackgroundColor(selectedColor)
            "transit" -> btnTransit.setBackgroundColor(selectedColor)
        }
    }

    private fun resetAllButtons() {
        btnDriving.setBackgroundColor(defaultColor)
        btnWalking.setBackgroundColor(defaultColor)
        btnBicycling.setBackgroundColor(defaultColor)
        btnTransit.setBackgroundColor(defaultColor)
    }

    fun getCurrentMode(): String {
        return when {
            btnDriving.isPressed -> "driving"
            btnWalking.isPressed -> "walking"
            btnBicycling.isPressed -> "bicycling"
            btnTransit.isPressed -> "transit"
            else -> "driving" // Por defecto
        }
    }
}