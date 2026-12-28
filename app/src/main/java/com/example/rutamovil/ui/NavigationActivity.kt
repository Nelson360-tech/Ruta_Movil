package com.example.rutamovil.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.preference.PreferenceManager
import androidx.appcompat.app.AppCompatActivity
import com.example.rutamovil.R
import com.google.android.gms.maps.model.LatLng
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.Toast
import com.example.rutamovil.repository.SupabaseRepository
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import android.view.View
import com.example.rutamovil.data.models.Consejo
import com.example.rutamovil.data.IncidenciaDgt
import com.example.rutamovil.data.api.DgtIncidenciasApi
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import kotlin.math.roundToInt

class NavigationActivity : AppCompatActivity() {

    private var currentStepIndex = 0
    private lateinit var fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient
    private lateinit var steps: List<HashMap<String, Any>>
    private val LOCATION_PERMISSION_REQUEST_CODE = 100
    private lateinit var textToSpeech: android.speech.tts.TextToSpeech
    private var mapView: MapView? = null
    private var locationOverlay: MyLocationNewOverlay? = null
    private var traficoActual = 50
    private var traficoHistorico = 50
    private lateinit var destinationLatLng: LatLng
    private lateinit var currentMode: String
    private lateinit var routeRepository: com.example.rutamovil.repository.RouteRepository
    private lateinit var sharedPrefs: android.content.SharedPreferences
    private lateinit var userPrefs: com.example.rutamovil.domain.model.UserPreferences
    private var weatherCondition: String = "clear"
    private lateinit var weatherRepository: com.example.rutamovil.repository.WeatherRepository
    private lateinit var supabaseRepository: SupabaseRepository
    private lateinit var dotVerde: android.view.View
    private var refreshJob: Job? = null
    private lateinit var tvConsejo: TextView
    private var destName: String = ""
    private var lastRouteCheck = 0L

    // CAMBIO: true cuando el usuario ya está en la ruta y el mapa lo sigue
    private var siguiendoUsuario = false

    // Incidencias DGT
    private lateinit var dgtIncidenciasApi: DgtIncidenciasApi
    private var incidenciasDgt: List<IncidenciaDgt> = emptyList()
    private val marcadoresIncidencias = mutableListOf<Marker>()
    private var rutaPolyline: List<LatLng> = emptyList()
    private var incidenciasEnRuta: List<IncidenciaEnRuta> = emptyList()
    private val incidenciasAvisadas = mutableSetOf<String>()

    private data class IncidenciaEnRuta(val inc: IncidenciaDgt, val indiceRuta: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)

            Configuration.getInstance().load(applicationContext, PreferenceManager.getDefaultSharedPreferences(applicationContext))
            Configuration.getInstance().userAgentValue = "RutaMovil/1.0 (contacto@rutamovil.com)"

            setContentView(R.layout.activity_navigation)
            dotVerde = findViewById(R.id.dotVerde)

            sharedPrefs = getSharedPreferences("user_prefs", MODE_PRIVATE)

            userPrefs = com.example.rutamovil.domain.model.UserPreferences(
                evitarTrafico = sharedPrefs.getBoolean("evitar_trafico", false),
                preferirAutopistas = sharedPrefs.getBoolean("preferir_autopistas", true),
                modoTransportePreferido = sharedPrefs.getString("modo_transporte", "driving")
                    ?: "driving"
            )

            fusedLocationClient =
                com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this)

            textToSpeech = android.speech.tts.TextToSpeech(this) { status ->
                android.util.Log.e("VOZ", "Status TTS: $status")
                if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                    val result = textToSpeech.setLanguage(java.util.Locale("es", "ES"))
                    android.util.Log.e("VOZ", "Resultado idioma: $result")
                    if (result == android.speech.tts.TextToSpeech.LANG_MISSING_DATA ||
                        result == android.speech.tts.TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        android.util.Log.e("VOZ", "❌ Español no soportado")
                    } else {
                        android.util.Log.e("VOZ", "✅ Español disponible")
                    }
                }
            }

            val originLat = intent.getDoubleExtra("origin_lat", 0.0)
            val originLng = intent.getDoubleExtra("origin_lng", 0.0)
            val destLat = intent.getDoubleExtra("dest_lat", 0.0)
            val destLng = intent.getDoubleExtra("dest_lng", 0.0)
            val originName = intent.getStringExtra("origin_name") ?: "Origen"
            destName = intent.getStringExtra("dest_name") ?: "Destino"

            traficoActual = intent.getIntExtra("trafico_actual", 50)
            traficoHistorico = intent.getIntExtra("trafico_historico", 50)
            destinationLatLng = LatLng(destLat, destLng)
            currentMode = intent.getStringExtra("mode") ?: "driving"
            supabaseRepository = SupabaseRepository()
            val db = com.example.rutamovil.data.database.RutaDatabase.getInstance(this)
            dgtIncidenciasApi = DgtIncidenciasApi(db.incidenciaDao(), applicationContext)
            val layoutConsejos = findViewById<LinearLayout>(R.id.layoutConsejo)
            tvConsejo = findViewById<TextView>(R.id.tvConsejo)

            lifecycleScope.launch {
                val consejos = supabaseRepository.obtenerConsejos(destName)
                actualizarUIConsejos(consejos, tvConsejo, dotVerde)
            }

            val rutaDatabase = com.example.rutamovil.data.database.RutaDatabase.getInstance(this)
            val routeProvider = com.example.rutamovil.data.provider.OsrmRouteProvider()
            routeRepository = com.example.rutamovil.repository.RouteRepository(
                routeProvider,
                com.example.rutamovil.data.api.GoogleMapsApi(),
                rutaDatabase.rutaDao(),
                rutaDatabase.routineDao()
            )

            weatherRepository = com.example.rutamovil.repository.WeatherRepository()

            @Suppress("UNCHECKED_CAST")
            steps = intent.getSerializableExtra("steps") as? ArrayList<HashMap<String, Any>>
                ?: arrayListOf()

            val polylineLat = intent.getDoubleArrayExtra("polyline_lat") ?: doubleArrayOf()
            val polylineLng = intent.getDoubleArrayExtra("polyline_lng") ?: doubleArrayOf()
            val polyline = polylineLat.indices.map { i -> LatLng(polylineLat[i], polylineLng[i]) }

            val originLatLng = LatLng(originLat, originLng)
            val destLatLng = LatLng(destLat, destLng)

            mapView = findViewById<MapView>(R.id.mapContainer).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(14.0)
                controller.setCenter(GeoPoint(originLatLng.latitude, originLatLng.longitude))
            }

            // CAMBIO: sin enableFollowLocation()
            locationOverlay = MyLocationNewOverlay(
                GpsMyLocationProvider(this),
                mapView
            ).apply {
                enableMyLocation()
            }
            mapView?.overlays?.add(locationOverlay)
            android.util.Log.e("OSM_DEBUG", "LocationOverlay añadido, overlays totales: ${mapView?.overlays?.size}")

            mapView?.let { map ->
                val osmPolyline = Polyline(map)
                osmPolyline.setPoints(polyline.map { GeoPoint(it.latitude, it.longitude) })
                osmPolyline.outlinePaint.color = 0xFF0000FF.toInt()
                osmPolyline.outlinePaint.strokeWidth = 12f
                map.overlays.add(osmPolyline)
                android.util.Log.e("OSM_DEBUG", "Polyline añadida: ${osmPolyline.actualPoints.size} puntos, overlays totales: ${map.overlays.size}")

                // CAMBIO: origen verde y destino rojo
                map.overlays.add(
                    crearMarcador(map, GeoPoint(originLatLng.latitude, originLatLng.longitude), originName, Color.parseColor("#2E7D32"))
                )
                map.overlays.add(
                    crearMarcador(map, GeoPoint(destLatLng.latitude, destLatLng.longitude), destName, Color.parseColor("#D32F2F"))
                )
                android.util.Log.e("OSM_DEBUG", "Marcadores añadidos, overlays totales: ${map.overlays.size}")

                map.invalidate()
                android.util.Log.e("OSM_DEBUG", "Mapa invalidado, overlays: ${map.overlays.size}")

                // CAMBIO: encuadrar toda la ruta al abrir
                if (polyline.size > 1) {
                    map.post {
                        val box = BoundingBox.fromGeoPoints(
                            polyline.map { GeoPoint(it.latitude, it.longitude) }
                        )
                        map.zoomToBoundingBox(box, true, 100)
                    }
                }
            }

            rutaPolyline = polyline
            lifecycleScope.launch {
                incidenciasDgt = dgtIncidenciasApi.descargarIncidencias()
                withContext(Dispatchers.Default) { calcularIncidenciasEnRuta() }
                pintarIncidenciasEnMapa(incidenciasEnRuta.map { it.inc })
                if (incidenciasEnRuta.isNotEmpty()) {
                    Toast.makeText(
                        this@NavigationActivity,
                        "⚠️ ${incidenciasEnRuta.size} incidencia(s) en tu ruta",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            if (steps.isNotEmpty()) {
                findViewById<android.widget.TextView>(R.id.tvInstruction).text =
                    steps[0]["instruction"] as? String ?: ""
                if (steps.size > 1) {
                    findViewById<android.widget.TextView>(R.id.tvNextInstruction).text =
                        "Siguiente: ${steps[1]["instruction"]}"
                }
            }

            findViewById<android.widget.Button>(R.id.btnEndNavigation).setOnClickListener {
                android.app.AlertDialog.Builder(this)
                    .setTitle("¿Quieres ayudar a otros viajeros?")
                    .setMessage("¿Te gustaría dejar un consejo para esta ruta?")
                    .setPositiveButton("Sí") { _, _ ->
                        abrirFormularioConsejo()
                    }
                    .setNegativeButton("No, gracias") { _, _ ->
                        volverAlInicio()
                    }
                    .show()
            }

            checkLocationPermission()

        } catch (e: Exception) {
            android.util.Log.e("NAV", "Error: ${e.message}", e)
            finish()
        }
    }

    // CAMBIO: marcador circular de color (sin depender de imágenes)
    private fun crearMarcador(map: MapView, punto: GeoPoint, titulo: String, color: Int): Marker {
        val tam = (28 * resources.displayMetrics.density).toInt()
        val circulo = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke((3 * resources.displayMetrics.density).toInt(), Color.WHITE)
            setSize(tam, tam)
        }
        return Marker(map).apply {
            position = punto
            this.title = titulo
            icon = circulo
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        }
    }

    private fun pintarIncidenciasEnMapa(incidencias: List<IncidenciaDgt>) {
        val map = mapView ?: return

        marcadoresIncidencias.forEach { map.overlays.remove(it) }
        marcadoresIncidencias.clear()

        incidencias.forEach { inc ->
            val marker = Marker(map).apply {
                position = GeoPoint(inc.latitud, inc.longitud)
                title = "Incidencia DGT"
                snippet = "${inc.carretera} km ${inc.km} - ${inc.causa}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            map.overlays.add(marker)
            marcadoresIncidencias.add(marker)
        }
        map.invalidate()
    }

    private fun distancia(a: LatLng, b: LatLng): Float {
        val r = FloatArray(1)
        android.location.Location.distanceBetween(
            a.latitude, a.longitude, b.latitude, b.longitude, r
        )
        return r[0]
    }

    private fun calcularIncidenciasEnRuta() {
        incidenciasEnRuta = incidenciasDgt
            .filter { it.estado.isEmpty() || it.estado == "active" }
            .mapNotNull { inc ->
                val p = LatLng(inc.latitud, inc.longitud)
                var mejorIdx = -1
                var mejorDist = Float.MAX_VALUE
                rutaPolyline.forEachIndexed { i, punto ->
                    val d = distancia(p, punto)
                    if (d < mejorDist) {
                        mejorDist = d
                        mejorIdx = i
                    }
                }
                if (mejorIdx >= 0 && mejorDist <= 300f) IncidenciaEnRuta(inc, mejorIdx) else null
            }
    }

    private fun describirIncidencia(inc: IncidenciaDgt): String {
        val t = "${inc.causa} ${inc.descripcion}".lowercase()
        return when {
            t.contains("roadmaintenance") || t.contains("roadworks") -> "obras"
            t.contains("accident") -> "un accidente"
            t.contains("obstruction") -> "un obstáculo en la vía"
            t.contains("environment") -> "condiciones adversas"
            t.contains("abnormaltraffic") -> "tráfico lento"
            else -> "una incidencia"
        }
    }

    private fun avisarIncidenciasProximas(posActual: LatLng) {
        if (rutaPolyline.isEmpty() || incidenciasEnRuta.isEmpty()) return

        var miIdx = 0
        var minD = Float.MAX_VALUE
        rutaPolyline.forEachIndexed { i, p ->
            val d = distancia(posActual, p)
            if (d < minD) {
                minD = d
                miIdx = i
            }
        }

        incidenciasEnRuta.forEach { e ->
            if (e.indiceRuta < miIdx || e.inc.id in incidenciasAvisadas) return@forEach
            var metros = 0f
            for (i in miIdx until e.indiceRuta) {
                metros += distancia(rutaPolyline[i], rutaPolyline[i + 1])
            }
            if (metros <= 3000f) {
                incidenciasAvisadas.add(e.inc.id)
                val dist = if (metros < 1000f) {
                    "${(metros / 100).roundToInt() * 100} metros"
                } else {
                    "${(metros / 1000).roundToInt()} kilómetros"
                }
                speakInstruction(
                    "Atención: ${describirIncidencia(e.inc)} en la ${e.inc.carretera}, a $dist"
                )
            }
        }
    }

    private fun actualizarUIConsejos(consejos: List<Consejo>, tvConsejo: TextView, dotVerde: View) {
        if (consejos.isEmpty()) {
            tvConsejo.text = "Sin incidencias"
            tvConsejo.setTextColor(ContextCompat.getColor(this@NavigationActivity, R.color.green))
            dotVerde.setBackgroundResource(R.drawable.ic_green_dot)
        } else {
            tvConsejo.text = "💡 ${consejos[0].texto}"
            tvConsejo.setTextColor(ContextCompat.getColor(this@NavigationActivity, R.color.blue))
            dotVerde.setBackgroundResource(R.drawable.ic_blue_dot)
        }
    }

    private fun checkLocationPermission() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        } else {
            startLocationUpdates()
        }
    }

    private fun startLocationUpdates() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val locationRequest = com.google.android.gms.location.LocationRequest.Builder(
            com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
            2000
        ).setMinUpdateIntervalMillis(1000).build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            object : com.google.android.gms.location.LocationCallback() {
                override fun onLocationResult(locationResult: com.google.android.gms.location.LocationResult) {
                    locationResult.lastLocation?.let { location ->
                        updateCurrentPosition(location)
                    }
                }
            },
            android.os.Looper.getMainLooper()
        )
    }

    private fun updateCurrentPosition(location: android.location.Location) {
        val currentLatLng = LatLng(location.latitude, location.longitude)

        // CAMBIO: solo seguimos al usuario cuando ya está cerca del inicio de la ruta
        if (!siguiendoUsuario && rutaPolyline.isNotEmpty() &&
            distancia(currentLatLng, rutaPolyline.first()) <= 150f
        ) {
            siguiendoUsuario = true
        }
        if (siguiendoUsuario) {
            mapView?.controller?.animateTo(GeoPoint(currentLatLng.latitude, currentLatLng.longitude))
        }

        val now = System.currentTimeMillis()
        if (now - lastRouteCheck > 120_000) {
            lastRouteCheck = now
            checkForBetterRoute(currentLatLng)
        }

        avisarIncidenciasProximas(currentLatLng)

        var minDistance = Double.MAX_VALUE
        var nearestStepIndex = 0

        steps.forEachIndexed { index, step ->
            val stepLat = step["start_lat"] as Double
            val stepLng = step["start_lng"] as Double
            val stepLocation = LatLng(stepLat, stepLng)

            val results = FloatArray(1)
            android.location.Location.distanceBetween(
                currentLatLng.latitude, currentLatLng.longitude,
                stepLocation.latitude, stepLocation.longitude,
                results
            )
            val distance = results[0].toDouble()

            if (distance < minDistance) {
                minDistance = distance
                nearestStepIndex = index
            }
        }

        if (nearestStepIndex != currentStepIndex) {
            currentStepIndex = nearestStepIndex
            if (currentStepIndex < steps.size) {
                var instruction = steps[currentStepIndex]["instruction"] as? String ?: ""
                var translatedInstruction = translateInstruction(instruction)
                if (traficoActual > traficoHistorico) {
                    translatedInstruction =
                        "$translatedInstruction.   Hay más tráfico de lo normal, mantente en el carril izquierdo"
                }
                findViewById<android.widget.TextView>(R.id.tvInstruction).text = translatedInstruction
                speakInstruction(translatedInstruction)

                // CAMBIO: solo hacemos zoom si estamos siguiendo al usuario
                if (siguiendoUsuario) {
                    mapView?.controller?.setZoom(16.0)
                }

                if (currentStepIndex + 1 < steps.size) {
                    val nextInstruction = steps[currentStepIndex + 1]["instruction"] as? String ?: ""
                    val translatedNext = translateInstruction(nextInstruction)
                    findViewById<android.widget.TextView>(R.id.tvNextInstruction).text =
                        "Siguiente: $translatedNext"
                } else {
                    findViewById<android.widget.TextView>(R.id.tvNextInstruction).text =
                        "Llegando al destino"
                }
            }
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

    private fun speakInstruction(instruction: String) {
        textToSpeech.speak(instruction, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onStart() {
        super.onStart()
        iniciarRefreshConsejos()
        mapView?.onResume()
        // CAMBIO: sin enableFollowLocation()
        locationOverlay?.enableMyLocation()
    }

    override fun onPause() {
        super.onPause()
        locationOverlay?.disableFollowLocation()
        locationOverlay?.disableMyLocation()
        mapView?.onPause()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates()
                // CAMBIO: sin enableFollowLocation()
                locationOverlay?.enableMyLocation()
            }
        }
    }

    private fun abrirFormularioConsejo() {
        val editText = android.widget.EditText(this)
        editText.hint = "Ej: El bus de 18:30 suele ir lleno"
        editText.setPadding(40, 40, 40, 40)

        android.app.AlertDialog.Builder(this)
            .setTitle("Tu consejo")
            .setMessage("Comparte algo útil para otros viajeros:")
            .setView(editText)
            .setPositiveButton("Guardar") { dialog, which ->
                val texto = editText.text.toString()
                if (texto.isNotBlank()) {
                    guardarConsejoEnSupabase(texto)
                } else {
                    Toast.makeText(this, "Escribe algo", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar") { dialog, which -> }
            .show()
    }

    private fun volverAlInicio() {
        val intent = android.content.Intent(this, MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        textToSpeech.stop()
        textToSpeech.shutdown()
        super.onDestroy()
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

    private fun getRemainingTime(): Int {
        var total = 0
        for (i in currentStepIndex until steps.size) {
            total += steps[i]["durationSeconds"] as Int
        }
        return total / 60
    }

    private fun updateRoute(newRoute: com.example.rutamovil.data.models.Route) {
        val newSteps = ArrayList<HashMap<String, Any>>()
        newRoute.steps.forEach { step ->
            val stepMap = hashMapOf<String, Any>(
                "instruction" to step.instruction,
                "distanceMeters" to step.distanceMeters,
                "durationSeconds" to step.durationSeconds,
                "maneuver" to step.maneuver,
                "start_lat" to step.startLocation.lat,
                "start_lng" to step.startLocation.lng,
                "end_lat" to step.endLocation.lat,
                "end_lng" to step.endLocation.lng
            )
            newSteps.add(stepMap)
        }
        steps = newSteps
        currentStepIndex = 0

        val polylineList = ArrayList<ArrayList<Double>>()
        newRoute.polyline.forEach { latLng ->
            polylineList.add(arrayListOf(latLng.latitude, latLng.longitude))
        }
        val polyline = polylineList.map { LatLng(it[0], it[1]) }

        mapView?.let { map ->
            map.overlays.clear()
            // CAMBIO: sin enableFollowLocation()
            locationOverlay = MyLocationNewOverlay(
                GpsMyLocationProvider(this),
                map
            ).apply {
                enableMyLocation()
            }
            map.overlays.add(locationOverlay)

            val osmPolyline = Polyline(map)
            osmPolyline.setPoints(polyline.map { GeoPoint(it.latitude, it.longitude) })
            osmPolyline.outlinePaint.color = 0xFF0000FF.toInt()
            osmPolyline.outlinePaint.strokeWidth = 12f
            map.overlays.add(osmPolyline)

            // CAMBIO: volvemos a poner el marcador de destino
            map.overlays.add(
                crearMarcador(
                    map,
                    GeoPoint(destinationLatLng.latitude, destinationLatLng.longitude),
                    destName,
                    Color.parseColor("#D32F2F")
                )
            )
            map.invalidate()
        }

        if (steps.isNotEmpty()) {
            val translated = translateInstruction(steps[0]["instruction"] as? String ?: "")
            findViewById<android.widget.TextView>(R.id.tvInstruction).text = translated
            if (steps.size > 1) {
                findViewById<android.widget.TextView>(R.id.tvNextInstruction).text =
                    "Siguiente: ${translateInstruction(steps[1]["instruction"] as? String ?: "")}"
            }
        }

        rutaPolyline = polyline
        incidenciasAvisadas.clear()
        marcadoresIncidencias.clear()
        lifecycleScope.launch {
            withContext(Dispatchers.Default) { calcularIncidenciasEnRuta() }
            pintarIncidenciasEnMapa(incidenciasEnRuta.map { it.inc })
        }
    }

    private fun checkForBetterRoute(currentLocation: LatLng) {
        kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val originLocation = com.example.rutamovil.domain.model.Location(
                currentLocation.latitude,
                currentLocation.longitude
            )
            val destLocation = com.example.rutamovil.domain.model.Location(
                destinationLatLng.latitude,
                destinationLatLng.longitude
            )

            val newRoute = routeRepository.calculateRoute(
                originLocation,
                destLocation,
                "Tu ubicación",
                "Destino",
                userPrefs.modoTransportePreferido
            )

            if (newRoute != null) {
                val tiempoActual = getRemainingTime()
                val tiempoNuevo = newRoute.duration.split(" ")[0].toIntOrNull() ?: 0
                val currentWeather = weatherRepository.getWeatherCondition(
                    currentLocation.latitude,
                    currentLocation.longitude
                )

                val mejora = when {
                    userPrefs.evitarTrafico && traficoActual > 70 -> 15
                    currentWeather == "rain" && currentMode == "walking" -> {
                        withContext(kotlinx.coroutines.Dispatchers.Main) {
                            speakInstruction("Está lloviendo, cambio a ruta en coche")
                        }
                        currentMode = "driving"
                        10
                    }

                    userPrefs.evitarTrafico -> {
                        val traficoNuevo = newRoute.prediccion.takeIf { it.isNotEmpty() }?.let {
                            if (it.contains("más tráfico")) 80 else 30
                        } ?: 50
                        if (traficoNuevo < traficoActual) 10 else 0
                    }

                    else -> tiempoActual - tiempoNuevo
                }

                if (mejora > 5) {
                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                        speakInstruction("He encontrado una ruta mejor, $mejora minutos más rápida. Te redirijo.")
                        updateRoute(newRoute)
                    }
                }
            }
        }
    }

    private fun guardarConsejoEnSupabase(texto: String) {
        val consejo = com.example.rutamovil.data.models.Consejo(
            usur_id = "user_" + System.currentTimeMillis(),
            origen_lat = intent.getDoubleExtra("origin_lat", 0.0),
            origen_lng = intent.getDoubleExtra("origin_lng", 0.0),
            destino_lat = intent.getDoubleExtra("dest_lat", 0.0),
            destino_lng = intent.getDoubleExtra("dest_lng", 0.0),
            modo_transporte = intent.getStringExtra("mode") ?: "driving",
            texto = texto,
            tipo = "permanente",
            destino_nombre = intent.getStringExtra("dest_name")
        )

        lifecycleScope.launch {
            try {
                val repo = com.example.rutamovil.repository.SupabaseRepository()
                val resultado = withContext(Dispatchers.IO) {
                    repo.guardarConsejo(consejo)
                }

                if (resultado != null) {
                    Toast.makeText(this@NavigationActivity, "✅ Guardado", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@NavigationActivity, "❌ Error", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@NavigationActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}