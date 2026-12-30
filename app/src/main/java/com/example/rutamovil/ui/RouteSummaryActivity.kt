package com.example.rutamovil.ui

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.rutamovil.R
import com.example.rutamovil.repository.SupabaseRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import com.example.rutamovil.data.models.Consejo
import android.view.View
import kotlinx.coroutines.delay
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class RouteSummaryActivity : AppCompatActivity() {

    @Inject lateinit var supabaseRepository: SupabaseRepository
    private lateinit var dotVerde: android.view.View
    private var refreshJob: Job? = null
    private lateinit var tvConsejo: TextView
    private var destName: String = ""



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_route_summary)

        dotVerde = findViewById(R.id.dotVerde)

        tvConsejo = findViewById<TextView>(R.id.tvConsejo)

        // Recibir datos sueltos
        val originLat = intent.getDoubleExtra("origin_lat", 0.0)
        val originLng = intent.getDoubleExtra("origin_lng", 0.0)
        val destLat = intent.getDoubleExtra("dest_lat", 0.0)
        val destLng = intent.getDoubleExtra("dest_lng", 0.0)
        val originName = intent.getStringExtra("origin_name") ?: "Origen"
        destName = intent.getStringExtra("dest_name") ?: "Destino"
        val mode = intent.getStringExtra("mode") ?: "driving"
        val distance = intent.getStringExtra("distance") ?: ""
        val duration = intent.getStringExtra("duration") ?: ""

        @Suppress("UNCHECKED_CAST")
        val steps = intent.getSerializableExtra("steps") as? ArrayList<HashMap<String, Any>>
            ?: arrayListOf()

        // Recibir la polilínea
        val polylineLat = intent.getDoubleArrayExtra("polyline_lat") ?: doubleArrayOf()
        val polylineLng = intent.getDoubleArrayExtra("polyline_lng") ?: doubleArrayOf()

        // Mostrar origen y destino
        findViewById<TextView>(R.id.tvOrigin).text = "Origen: $originName"
        findViewById<TextView>(R.id.tvDestination).text = "Destino: $destName"

        // Mostrar pasos
        val llSteps = findViewById<LinearLayout>(R.id.llSteps)
        steps.forEachIndexed { index, step ->
            val instruction = translateInstruction(step["instruction"] as? String ?: "")
            val stepText = TextView(this)
            stepText.text = "${index + 1}. $instruction"
            stepText.textSize = 14f
            stepText.setPadding(0, 8, 0, 8)
            llSteps.addView(stepText)
        }

        // Consultar consejos
        lifecycleScope.launch {
            val consejos = supabaseRepository.obtenerConsejos(destName)
            actualizarUIConsejos(consejos, tvConsejo, dotVerde)
        }

        // Botón iniciar navegación
        findViewById<android.widget.Button>(R.id.btnStartNavigation).setOnClickListener {
            val intent = Intent(this, NavigationActivity::class.java)
            intent.putExtra("origin_lat", originLat)
            intent.putExtra("origin_lng", originLng)
            intent.putExtra("dest_lat", destLat)
            intent.putExtra("dest_lng", destLng)
            intent.putExtra("origin_name", originName)
            intent.putExtra("dest_name", destName)
            intent.putExtra("mode", mode)
            intent.putExtra("distance", distance)
            intent.putExtra("duration", duration)
            intent.putExtra("steps", steps)
            intent.putExtra("polyline_lat", polylineLat)
            intent.putExtra("polyline_lng", polylineLng)
            startActivity(intent)
        }
    }


    private fun actualizarUIConsejos(consejos: List<Consejo>, tvConsejo: TextView, dotVerde: View) {
        if (consejos.isEmpty()) {
            tvConsejo.text = "Sin incidencias"
            tvConsejo.setTextColor(ContextCompat.getColor(this@RouteSummaryActivity, R.color.green))
            dotVerde.setBackgroundResource(R.drawable.ic_green_dot)
        } else {
            tvConsejo.text = "💡 ${consejos[0].texto}"
            tvConsejo.setTextColor(ContextCompat.getColor(this@RouteSummaryActivity, R.color.blue))
            dotVerde.setBackgroundResource(R.drawable.ic_blue_dot)
        }
    }

    private fun iniciarRefreshConsejos() {
        refreshJob?.cancel()
        refreshJob = lifecycleScope.launch {
            while (true) {
                delay(30000)
                val consejos = supabaseRepository.obtenerConsejos(destName)
                actualizarUIConsejos(consejos, tvConsejo, dotVerde)
            }
        }
    }

    private fun translateInstruction(instruction: String): String {
        return when {
            instruction.contains("Head") -> instruction.replace("Head", "Dirígete")
            instruction.contains("southwest") -> instruction.replace("southwest", "suroeste")
            instruction.contains("southeast") -> instruction.replace("southeast", "sureste")
            instruction.contains("northwest") -> instruction.replace("northwest", "noroeste")
            instruction.contains("northeast") -> instruction.replace("northeast", "noreste")
            instruction.contains("north") -> instruction.replace("north", "norte")
            instruction.contains("south") -> instruction.replace("south", "sur")
            instruction.contains("east") -> instruction.replace("east", "este")
            instruction.contains("west") -> instruction.replace("west", "oeste")
            instruction.contains("Turn left") -> "Gira a la izquierda"
            instruction.contains("Turn right") -> "Gira a la derecha"
            instruction.contains("Continue") -> "Continúa"
            instruction.contains("Arrive") -> "Llegada"
            instruction.contains("toward") -> instruction.replace("toward", "hacia")
            else -> instruction
        }
    }

    override fun onStart() {
        super.onStart()
        iniciarRefreshConsejos()
    }

    override fun onDestroy() {
        refreshJob?.cancel()
        super.onDestroy()
    }
}