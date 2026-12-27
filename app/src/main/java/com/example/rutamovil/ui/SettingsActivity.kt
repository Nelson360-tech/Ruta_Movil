package com.example.rutamovil.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.rutamovil.R
import android.widget.Switch
import android.widget.RadioGroup
import android.widget.Toast

class SettingsActivity : AppCompatActivity() {

    private lateinit var sharedPrefs: android.content.SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        sharedPrefs = getSharedPreferences("user_prefs", MODE_PRIVATE)

        val switchEvitarTrafico = findViewById<Switch>(R.id.switchEvitarTrafico)
        val switchPreferirAutopistas = findViewById<Switch>(R.id.switchPreferirAutopistas)
        val radioGroupModo = findViewById<RadioGroup>(R.id.radioGroupModo)

        // Cargar preferencias actuales
        switchEvitarTrafico.isChecked = sharedPrefs.getBoolean("evitar_trafico", false)
        switchPreferirAutopistas.isChecked = sharedPrefs.getBoolean("preferir_autopistas", true)

        val modoActual = sharedPrefs.getString("modo_transporte", "driving")
        when (modoActual) {
            "driving" -> radioGroupModo.check(R.id.radioDriving)
            "walking" -> radioGroupModo.check(R.id.radioWalking)
            "bicycling" -> radioGroupModo.check(R.id.radioBicycling)
            "transit" -> radioGroupModo.check(R.id.radioTransit)
        }

        // Guardar cambios
        switchEvitarTrafico.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("evitar_trafico", isChecked).apply()
            Toast.makeText(this, "Preferencia guardada", Toast.LENGTH_SHORT).show()
        }

        switchPreferirAutopistas.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("preferir_autopistas", isChecked).apply()
            Toast.makeText(this, "Preferencia guardada", Toast.LENGTH_SHORT).show()
        }

        radioGroupModo.setOnCheckedChangeListener { _, checkedId ->
            val modo = when (checkedId) {
                R.id.radioDriving -> "driving"
                R.id.radioWalking -> "walking"
                R.id.radioBicycling -> "bicycling"
                R.id.radioTransit -> "transit"
                else -> "driving"

            }

            sharedPrefs.edit().putString("modo_transporte", modo).apply()
            Toast.makeText(this, "Modo de transporte guardado", Toast.LENGTH_SHORT).show()
        }
        val switchEvitarEventos = findViewById<Switch>(R.id.switchEvitarEventos)
        switchEvitarEventos.isChecked = sharedPrefs.getBoolean("evitar_eventos", false)

        switchEvitarEventos.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("evitar_eventos", isChecked).apply()
            Toast.makeText(this, "Preferencia guardada", Toast.LENGTH_SHORT).show()
        }
    }


}