package com.example.rutamovil

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.Toast
import android.widget.Button
import android.widget.EditText
import android.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.rutamovil.R.layout.activity_main
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import android.content.Intent
import android.net.Uri
import android.location.Geocoder
import java.io.IOException
import java.util.Locale
import android.os.Build
import android.widget.TimePicker
import java.util.Calendar

// IMPORTS PARA PLACES SDK
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.widget.AutocompleteSupportFragment
import com.google.android.libraries.places.widget.listener.PlaceSelectionListener

// IMPORTS PARA ROOM DATABASE
import androidx.room.Room
import kotlinx.coroutines.*
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import java.util.concurrent.TimeUnit


class MainActivity : FragmentActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val LOCATION_PERMISSION_REQUEST_CODE = 1
    private val NOTIFICATION_PERMISSION_REQUEST_CODE = 2

    // Variables para origen y destino
    private var originLatLng: LatLng? = null
    private var destinationLatLng: LatLng? = null

    // Variable para el modo de transporte
    private var currentMode: String = "driving"  // Por defecto: coche

    // Para la base de datos de rutas favoritas
    private lateinit var rutaDatabase: RutaDatabase
    private lateinit var rutaDao: RutaDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(activity_main)

        // Solicitar permiso de notificaciones (Android 13+)
        checkNotificationPermission()

        // 1. INICIALIZAR PLACES SDK
        if (!Places.isInitialized()) {
            Places.initializeWithNewPlacesApiEnabled(
                this,
                "AIzaSyDHoqpEI3ostYd2DRlkZI5twBv_VsOj3VQ"
            )
        }

        // 2. INICIALIZAR BASE DE DATOS
        rutaDatabase = Room.databaseBuilder(
            applicationContext,
            RutaDatabase::class.java,
            "rutas_database"
        ).build()
        rutaDao = rutaDatabase.rutaDao()

        // 3. CONFIGURAR AUTOCOMPLETADO PARA ORIGEN
        setupAutocomplete(R.id.editTextOrigin, true)

        // 4. CONFIGURAR AUTOCOMPLETADO PARA DESTINO
        setupAutocomplete(R.id.editTextDestination, false)

        // 5. Configurar botón calcular ruta
        findViewById<Button>(R.id.btnCalculateRoute).setOnClickListener {
            calculateRoute()
        }

        // 6. CONFIGURAR BOTONES DE MODO DE TRANSPORTE
        findViewById<Button>(R.id.btnDriving).setOnClickListener {
            currentMode = "driving"
            highlightSelectedButton(R.id.btnDriving)
            calculateRoute()
        }

        findViewById<Button>(R.id.btnWalking).setOnClickListener {
            currentMode = "walking"
            highlightSelectedButton(R.id.btnWalking)
            calculateRoute()
        }

        findViewById<Button>(R.id.btnBicycling).setOnClickListener {
            currentMode = "bicycling"
            highlightSelectedButton(R.id.btnBicycling)
            calculateRoute()
        }

        findViewById<Button>(R.id.btnTransit).setOnClickListener {
            currentMode = "transit"
            highlightSelectedButton(R.id.btnTransit)
            calculateRoute()
        }

        // 7. CONFIGURAR BOTONES DE FAVORITOS
        findViewById<Button>(R.id.btnGuardarRuta).setOnClickListener {
            guardarRutaActual()
        }

        findViewById<Button>(R.id.btnVerFavoritas).setOnClickListener {
            mostrarRutasFavoritas()
        }

        // 8. Botón compartir por WhatsApp
        findViewById<Button>(R.id.btnCompartir).setOnClickListener {
            compartirRutaWhatsApp()
        }

        // 9. Botón programar recordatorio
        findViewById<Button>(R.id.btnProgramarRecordatorio).setOnClickListener {
            if (originLatLng == null || destinationLatLng == null) {
                Toast.makeText(this, "Primero calcula una ruta", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            mostrarDialogoHoraLlegada()
        }

        // 10. Botón ver historial (ahora con detección de patrones)
        findViewById<Button>(R.id.btnVerHistorial).setOnClickListener {
            GlobalScope.launch(Dispatchers.IO) {
                val horaActual = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val diaActual = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)

                // Buscar ruta frecuente para esta hora y día
                val rutaSugerida = rutaDao.obtenerRutaMasFrecuente(horaActual, diaActual)

                withContext(Dispatchers.Main) {
                    if (rutaSugerida != null) {
                        // Mostrar sugerencia
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("✨ Ruta frecuente detectada")
                            .setMessage("¿Quieres ir a ${rutaSugerida.destinoNombre}?")
                            .setPositiveButton("Sí, cargar ruta") { _, _ ->
                                // Cargar la ruta sugerida
                                originLatLng = LatLng(rutaSugerida.origenLat, rutaSugerida.origenLng)
                                destinationLatLng = LatLng(rutaSugerida.destinoLat, rutaSugerida.destinoLng)
                                currentMode = rutaSugerida.modoTransporte

                                // Resaltar botón de modo
                                when (currentMode) {
                                    "driving" -> highlightSelectedButton(R.id.btnDriving)
                                    "walking" -> highlightSelectedButton(R.id.btnWalking)
                                    "bicycling" -> highlightSelectedButton(R.id.btnBicycling)
                                    "transit" -> highlightSelectedButton(R.id.btnTransit)
                                }

                                updateMapWithLocations()
                                calculateRoute()
                            }
                            .setNegativeButton("Ver historial", { _, _ ->
                                mostrarHistorialCompleto()
                            })
                            .show()
                    } else {
                        // No hay patrón, mostrar historial normal
                        mostrarHistorialCompleto()
                    }
                }
            }
        }

        // Inicializar cliente de ubicación
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Inicializa el mapa
        val mapFragment =
            supportFragmentManager.findFragmentById(R.id.mapContainer) as? SupportMapFragment
        if (mapFragment == null) {
            val newMapFragment = SupportMapFragment.newInstance()
            supportFragmentManager.beginTransaction()
                .replace(R.id.mapContainer, newMapFragment)
                .commit()
            newMapFragment.getMapAsync(this)
        } else {
            mapFragment.getMapAsync(this)
        }

        // Solicitar permisos de ubicación
        checkLocationPermission()
    }

    private fun guardarRutaActual() {
        if (originLatLng == null || destinationLatLng == null) {
            Toast.makeText(this, "Primero calcula una ruta", Toast.LENGTH_SHORT).show()
            return
        }

        // Crear un diálogo para poner nombre a la ruta
        val editText = EditText(this)
        editText.hint = "Nombre de la ruta (ej: Casa-Trabajo)"

        AlertDialog.Builder(this)
            .setTitle("Guardar ruta favorita")
            .setMessage("¿Qué nombre quieres darle a esta ruta?")
            .setView(editText)
            .setPositiveButton("Guardar") { _, _ ->
                val nombre = editText.text.toString()
                if (nombre.isNotEmpty()) {
                    // Guardar en base de datos
                    val ruta = RutaFavorita(
                        nombre = nombre,
                        origenNombre = "Origen",
                        origenLat = originLatLng!!.latitude,
                        origenLng = originLatLng!!.longitude,
                        destinoNombre = "Destino",
                        destinoLat = destinationLatLng!!.latitude,
                        destinoLng = destinationLatLng!!.longitude,
                        modoTransporte = currentMode
                    )

                    GlobalScope.launch(Dispatchers.IO) {
                        rutaDao.insertarRuta(ruta)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@MainActivity,
                                "Ruta guardada: $nombre",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                } else {
                    Toast.makeText(this, "El nombre no puede estar vacío", Toast.LENGTH_SHORT)
                        .show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarRutasFavoritas() {
        GlobalScope.launch(Dispatchers.IO) {
            val rutas = rutaDao.obtenerTodasLasRutas()
            withContext(Dispatchers.Main) {
                if (rutas.isEmpty()) {
                    Toast.makeText(this@MainActivity, "No hay rutas favoritas", Toast.LENGTH_SHORT)
                        .show()
                    return@withContext
                }

                // Crear lista de nombres
                val nombres = rutas.map { it.nombre }.toTypedArray()

                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Rutas favoritas")
                    .setItems(nombres) { _, which ->
                        // Cargar la ruta seleccionada
                        val rutaSeleccionada = rutas[which]
                        originLatLng =
                            LatLng(rutaSeleccionada.origenLat, rutaSeleccionada.origenLng)
                        destinationLatLng =
                            LatLng(rutaSeleccionada.destinoLat, rutaSeleccionada.destinoLng)
                        currentMode = rutaSeleccionada.modoTransporte

                        // Resaltar el botón del modo correspondiente
                        when (currentMode) {
                            "driving" -> highlightSelectedButton(R.id.btnDriving)
                            "walking" -> highlightSelectedButton(R.id.btnWalking)
                            "bicycling" -> highlightSelectedButton(R.id.btnBicycling)
                            "transit" -> highlightSelectedButton(R.id.btnTransit)
                        }

                        updateMapWithLocations()
                        calculateRoute()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }

    private fun highlightSelectedButton(selectedButtonId: Int) {
        val defaultColor = ContextCompat.getColor(this, android.R.color.darker_gray)

        findViewById<Button>(R.id.btnDriving).setBackgroundColor(defaultColor)
        findViewById<Button>(R.id.btnWalking).setBackgroundColor(defaultColor)
        findViewById<Button>(R.id.btnBicycling).setBackgroundColor(defaultColor)
        findViewById<Button>(R.id.btnTransit).setBackgroundColor(defaultColor)

        val selectedColor = ContextCompat.getColor(this, android.R.color.holo_green_light)
        findViewById<Button>(selectedButtonId).setBackgroundColor(selectedColor)
    }

    private fun setupAutocomplete(frameLayoutId: Int, isOrigin: Boolean) {
        val autocompleteFragment = AutocompleteSupportFragment.newInstance()

        supportFragmentManager.beginTransaction()
            .replace(
                frameLayoutId,
                autocompleteFragment,
                if (isOrigin) "AUTOCOMPLETE_ORIGIN" else "AUTOCOMPLETE_DESTINATION"
            )
            .commit()

        autocompleteFragment.setPlaceFields(
            listOf(
                Place.Field.ID,
                Place.Field.NAME,
                Place.Field.LAT_LNG
            )
        )

        autocompleteFragment.setOnPlaceSelectedListener(object : PlaceSelectionListener {
            override fun onPlaceSelected(place: Place) {
                if (isOrigin) {
                    originLatLng = place.latLng
                } else {
                    destinationLatLng = place.latLng
                }
                updateMapWithLocations()
                Toast.makeText(this@MainActivity, "Seleccionado: ${place.name}", Toast.LENGTH_SHORT)
                    .show()
            }

            override fun onError(status: com.google.android.gms.common.api.Status) {
                Toast.makeText(
                    this@MainActivity,
                    "Error: ${status.statusMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        } else {
            getLastLocation()
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_REQUEST_CODE
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    getLastLocation()
                } else {
                    Toast.makeText(this, "Permiso de ubicación denegado", Toast.LENGTH_SHORT).show()
                }
            }
            NOTIFICATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Permiso de notificaciones concedido", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "No podrás recibir recordatorios", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun getLastLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                location?.let {
                    originLatLng = LatLng(it.latitude, it.longitude)
                    updateMapWithLocations()
                } ?: run {
                    Toast.makeText(
                        this,
                        "No se pudo obtener ubicación. Usando Madrid",
                        Toast.LENGTH_LONG
                    ).show()
                    originLatLng = LatLng(40.4168, -3.7038)
                    updateMapWithLocations()
                }
            }
        }
    }

    private fun updateMapWithLocations() {
        if (::mMap.isInitialized) {
            mMap.clear()

            originLatLng?.let { origin ->
                mMap.addMarker(MarkerOptions().position(origin).title("Origen"))
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(origin, 12f))
            }

            destinationLatLng?.let { destination ->
                mMap.addMarker(MarkerOptions().position(destination).title("Destino"))
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        // Activar capa de tráfico
        mMap.setTrafficEnabled(true)  // ← ESTA LÍNEA

        mMap.uiSettings.isZoomControlsEnabled = true
        mMap.uiSettings.isCompassEnabled = true
        mMap.uiSettings.isMyLocationButtonEnabled = true

        if (originLatLng != null || destinationLatLng != null) {
            updateMapWithLocations()
        }
    }

    private fun mostrarHistorialCompleto() {
        GlobalScope.launch(Dispatchers.IO) {
            val historial = rutaDao.obtenerHistorialReciente()
            withContext(Dispatchers.Main) {
                if (historial.isEmpty()) {
                    Toast.makeText(this@MainActivity, "No hay historial", Toast.LENGTH_SHORT).show()
                } else {
                    val nombres = historial.map {
                        "${it.origenNombre} → ${it.destinoNombre}"
                    }.toTypedArray()

                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("📜 Rutas recientes")
                        .setItems(nombres) { _, which ->
                            val ruta = historial[which]
                            originLatLng = LatLng(ruta.origenLat, ruta.origenLng)
                            destinationLatLng = LatLng(ruta.destinoLat, ruta.destinoLng)
                            currentMode = ruta.modoTransporte

                            when (currentMode) {
                                "driving" -> highlightSelectedButton(R.id.btnDriving)
                                "walking" -> highlightSelectedButton(R.id.btnWalking)
                                "bicycling" -> highlightSelectedButton(R.id.btnBicycling)
                                "transit" -> highlightSelectedButton(R.id.btnTransit)
                            }

                            updateMapWithLocations()
                            calculateRoute()
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                }
            }
        }
    }

    private fun calculateRoute() {
        if (originLatLng == null || destinationLatLng == null) {
            Toast.makeText(this, "Selecciona origen y destino", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Calculando rutas en $currentMode...", Toast.LENGTH_SHORT).show()

        val origin = originLatLng!!
        val destination = destinationLatLng!!

        val originStr = "${origin.latitude},${origin.longitude}"
        val destinationStr = "${destination.latitude},${destination.longitude}"
        val apiKey = "AIzaSyDHoqpEI3ostYd2DRlkZI5twBv_VsOj3VQ"

        val url = "https://maps.googleapis.com/maps/api/directions/json?" +
                "origin=$originStr&destination=$destinationStr&" +
                "mode=$currentMode&departure_time=now&" +
                "traffic_model=best_guess&alternatives=true&key=$apiKey"

        Thread {
            try {
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val responseBody = response.body?.string()

                if (responseBody != null) {
                    val json = JSONObject(responseBody)
                    val routes = json.getJSONArray("routes")
                    if (routes.length() > 0) {

                        // Listas para guardar todas las rutas
                        val allPolylines = mutableListOf<List<LatLng>>()
                        val allDurations = mutableListOf<String>()
                        val allDistances = mutableListOf<String>()

                        // Procesar cada ruta (máximo 3 con alternatives=true)
                        for (i in 0 until routes.length()) {
                            val route = routes.getJSONObject(i)
                            val points =
                                route.getJSONObject("overview_polyline").getString("points")
                            val polyline = decodePolyline(points)
                            allPolylines.add(polyline)

                            // Obtener distancia y duración de cada ruta
                            val leg = route.getJSONArray("legs").getJSONObject(0)
                            allDistances.add(leg.getJSONObject("distance").getString("text"))
                            allDurations.add(leg.getJSONObject("duration").getString("text"))
                        }

                        // Procesar detalles de transporte público (solo para la ruta principal)
                        var transitDetails = ""
                        var stopMarkers = mutableListOf<Pair<LatLng, String>>()
                        if (currentMode == "transit") {
                            val steps = routes.getJSONObject(0).getJSONArray("legs")
                                .getJSONObject(0).getJSONArray("steps")
                            val result = processTransitSteps(steps)
                            transitDetails = result.first
                            stopMarkers = result.second
                        }
                        // ... líneas anteriores (hasta la 479) ...

// 🟢 NUEVO: Guardar en historial (esto va en la línea 479)
                        GlobalScope.launch(Dispatchers.IO) {
                            val historial = HistorialRuta(
                                origenLat = origin.latitude,
                                origenLng = origin.longitude,
                                origenNombre = getAddressFromLatLngSimple(origin),
                                destinoLat = destination.latitude,
                                destinoLng = destination.longitude,
                                destinoNombre = getAddressFromLatLngSimple(destination),
                                modoTransporte = currentMode,
                                timestamp = System.currentTimeMillis(),
                                horaDelDia = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                                diaSemana = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
                            )
                            rutaDao.insertarHistorial(historial)
                        }
                        runOnUiThread {
                            mMap.clear()

                            // Dibujar TODAS las rutas
                            for (i in allPolylines.indices) {
                                val color = when (i) {
                                    0 -> 0xFF0000FF.toInt() // Azul (ruta principal)
                                    1 -> 0xFFFF0000.toInt() // Rojo (alternativa 1)
                                    2 -> 0xFF00FF00.toInt() // Verde (alternativa 2)
                                    else -> 0xFFFFA500.toInt() // Naranja (otras)
                                }

                                mMap.addPolyline(
                                    PolylineOptions()
                                        .addAll(allPolylines[i])
                                        .color(color)
                                        .width(if (i == 0) 12f else 8f) // Principal más gruesa
                                )
                            }

                            // Añadir marcadores de origen y destino
                            mMap.addMarker(MarkerOptions().position(origin).title("Origen"))
                            mMap.addMarker(MarkerOptions().position(destination).title("Destino"))

                            // Añadir marcadores de paradas (solo para modo transporte)
                            for (marker in stopMarkers) {
                                mMap.addMarker(
                                    MarkerOptions()
                                        .position(marker.first)
                                        .title(marker.second)
                                        .snippet("Parada de transporte público")
                                )
                            }

                            // Mostrar información de todas las rutas
                            val message = buildString {
                                append("Opciones de ruta encontradas:\n\n")
                                for (i in allDurations.indices) {
                                    append("🚗 Opción ${i + 1}: ${allDistances[i]} - ${allDurations[i]}\n")
                                }
                                if (currentMode == "transit" && transitDetails.isNotEmpty()) {
                                    append("\n$transitDetails")
                                }
                            }

                            Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                        }
                    } else {
                        showToast("No se encontraron rutas para $currentMode")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showToast("Error: ${e.message}")
            }
        }.start()
    }

    private fun processTransitSteps(steps: org.json.JSONArray): Pair<String, MutableList<Pair<LatLng, String>>> {
        var transitInfo = ""
        val stopMarkers = mutableListOf<Pair<LatLng, String>>()

        for (i in 0 until steps.length()) {
            val step = steps.getJSONObject(i)
            if (step.getString("travel_mode") == "TRANSIT") {
                try {
                    val transitDetails = step.getJSONObject("transit_details")
                    val line = transitDetails.getJSONObject("line")
                    val busName =
                        if (line.has("short_name")) line.getString("short_name") else line.getString(
                            "name"
                        )
                    val departureStop =
                        transitDetails.getJSONObject("departure_stop").getString("name")
                    val arrivalStop = transitDetails.getJSONObject("arrival_stop").getString("name")
                    val numStops = transitDetails.getInt("num_stops")

                    val depLat =
                        transitDetails.getJSONObject("departure_stop").getJSONObject("location")
                            .getDouble("lat")
                    val depLng =
                        transitDetails.getJSONObject("departure_stop").getJSONObject("location")
                            .getDouble("lng")
                    val arrLat =
                        transitDetails.getJSONObject("arrival_stop").getJSONObject("location")
                            .getDouble("lat")
                    val arrLng =
                        transitDetails.getJSONObject("arrival_stop").getJSONObject("location")
                            .getDouble("lng")

                    val vehicleType = if (line.has("vehicle")) {
                        line.getJSONObject("vehicle").getString("type")
                    } else {
                        "Transporte"
                    }

                    val emoji = when (vehicleType.lowercase()) {
                        "bus" -> "🚌"
                        "subway", "metro" -> "🚇"
                        "train" -> "🚆"
                        "tram" -> "🚊"
                        else -> "🚍"
                    }

                    stopMarkers.add(
                        Pair(
                            LatLng(depLat, depLng),
                            "$emoji Subida: $departureStop ($busName)"
                        )
                    )
                    stopMarkers.add(
                        Pair(
                            LatLng(arrLat, arrLng),
                            "$emoji Bajada: $arrivalStop ($busName)"
                        )
                    )

                    transitInfo += "$emoji $vehicleType $busName: $numStops paradas\n   Desde: $departureStop\n   Hasta: $arrivalStop\n\n"

                } catch (e: Exception) {
                    transitInfo += "   Información de transporte no disponible\n"
                }
            }
        }
        return Pair(
            if (transitInfo.isEmpty()) "   Sin detalles de transporte" else transitInfo,
            stopMarkers
        )
    }

    private fun getColorForMode(mode: String): Int {
        return when (mode) {
            "walking" -> 0xFF00FF00.toInt()
            "bicycling" -> 0xFFFFA500.toInt()
            "transit" -> 0xFF800080.toInt()
            else -> 0xFF0000FF.toInt()
        }
    }

    private fun decodePolyline(encoded: String): List<LatLng> {
        val poly = ArrayList<LatLng>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            shift = 0
            result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            poly.add(LatLng(lat.toDouble() / 1E5, lng.toDouble() / 1E5))
        }
        return poly
    }

    private fun showToast(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun compartirRutaWhatsApp() {
        if (originLatLng == null || destinationLatLng == null) {
            Toast.makeText(this, "Primero calcula una ruta", Toast.LENGTH_SHORT).show()
            return
        }

        // Crear el mensaje con la información de la ruta
        val mensaje = buildString {
            append("🚗 *Ruta calculada con RutaMóvil*\n\n")
            append("📍 *Origen:* ${getAddressFromLatLngSimple(originLatLng!!)}\n")
            append("📍 *Destino:* ${getAddressFromLatLngSimple(destinationLatLng!!)}\n")
            append("🚀 *Modo:* $currentMode\n")
            append("\n🔗 *Enlace a Google Maps:*\n")
            append("https://www.google.com/maps/dir/?api=1&origin=${originLatLng!!.latitude},${originLatLng!!.longitude}&destination=${destinationLatLng!!.latitude},${destinationLatLng!!.longitude}&travelmode=${currentMode}")
        }

        // Intentar abrir WhatsApp
        try {
            val intent = Intent(Intent.ACTION_SEND)
            intent.type = "text/plain"
            intent.setPackage("com.whatsapp")
            intent.putExtra(Intent.EXTRA_TEXT, mensaje)

            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                val fallbackIntent = Intent(Intent.ACTION_SEND)
                fallbackIntent.type = "text/plain"
                fallbackIntent.putExtra(Intent.EXTRA_TEXT, mensaje)
                startActivity(Intent.createChooser(fallbackIntent, "Compartir ruta con..."))
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al compartir: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun mostrarDialogoHoraLlegada() {
        val calendar = Calendar.getInstance()
        val timePicker = TimePicker(this)

        // Compatibilidad con versiones antiguas de Android
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            timePicker.hour = calendar.get(Calendar.HOUR_OF_DAY)
            timePicker.minute = calendar.get(Calendar.MINUTE)
        } else {
            // Para API 21-22
            timePicker.setCurrentHour(calendar.get(Calendar.HOUR_OF_DAY))
            timePicker.setCurrentMinute(calendar.get(Calendar.MINUTE))
        }

        timePicker.setIs24HourView(true)

        AlertDialog.Builder(this)
            .setTitle("¿A qué hora quieres llegar?")
            .setMessage("Selecciona la hora deseada de llegada")
            .setView(timePicker)
            .setPositiveButton("Programar") { _, _ ->
                val horaDeseada = Calendar.getInstance().apply {
                    // Obtener valores de forma compatible
                    val hour = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        timePicker.hour
                    } else {
                        timePicker.currentHour
                    }

                    val minute = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        timePicker.minute
                    } else {
                        timePicker.currentMinute
                    }

                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                // Si la hora ya pasó hoy, programar para mañana
                if (horaDeseada.timeInMillis <= System.currentTimeMillis()) {
                    horaDeseada.add(Calendar.DAY_OF_MONTH, 1)
                }

                programarRecordatorio(horaDeseada)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun programarRecordatorio(horaDeseadaLlegada: Calendar) {
        // Calcular duración con tráfico
        calcularDuracionConTrafico(
            originLatLng!!,
            destinationLatLng!!,
            currentMode
        ) { duracionMinutos ->
            if (duracionMinutos == null) {
                Toast.makeText(this, "No se pudo calcular la duración", Toast.LENGTH_SHORT).show()
                return@calcularDuracionConTrafico
            }

            // Calcular hora de salida (hora llegada - duración)
            val horaSalida = horaDeseadaLlegada.timeInMillis -
                    TimeUnit.MINUTES.toMillis(duracionMinutos.toLong())

            // Crear Intent para el Receiver
            val intent = Intent(this, ReminderReceiver::class.java).apply {
                putExtra("RUTA_NOMBRE", "${getAddressFromLatLngSimple(originLatLng!!)} → ${getAddressFromLatLngSimple(destinationLatLng!!)}")
                putExtra("ORIGEN_NOMBRE", getAddressFromLatLngSimple(originLatLng!!))
                putExtra("DESTINO_NOMBRE", getAddressFromLatLngSimple(destinationLatLng!!))
                putExtra("MODO", currentMode)
                putExtra("NOTIFICATION_ID", System.currentTimeMillis().toInt())
            }

            // PendingIntent
            val pendingIntent = PendingIntent.getBroadcast(
                this,
                intent.getIntExtra("NOTIFICATION_ID", 0),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Programar con AlarmManager
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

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
            GlobalScope.launch(Dispatchers.IO) {
                val recordatorio = Recordatorio(
                    rutaId = 0,
                    origenLat = originLatLng!!.latitude,
                    origenLng = originLatLng!!.longitude,
                    origenNombre = getAddressFromLatLngSimple(originLatLng!!),
                    destinoLat = destinationLatLng!!.latitude,
                    destinoLng = destinationLatLng!!.longitude,
                    destinoNombre = getAddressFromLatLngSimple(destinationLatLng!!),
                    modoTransporte = currentMode,
                    horaDeseadaLlegada = horaDeseadaLlegada.timeInMillis,
                    activo = true
                )
                rutaDao.insertarRecordatorio(recordatorio)
            }

            // Confirmar al usuario
            val horaSalidaStr = java.text.SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(horaSalida)
            Toast.makeText(
                this,
                "Recordatorio programado para salir a las $horaSalidaStr",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun calcularDuracionConTrafico(
        origen: LatLng,
        destino: LatLng,
        modo: String,
        callback: (Int?) -> Unit
    ) {
        val apiKey = "AIzaSyDHoqpEI3ostYd2DRlkZI5twBv_VsOj3VQ"  // ← AÑADE ESTA LÍNEA

        val url = "https://maps.googleapis.com/maps/api/directions/json?" +
                "origin=${origen.latitude},${origen.longitude}&" +
                "destination=${destino.latitude},${destino.longitude}&" +
                "mode=$modo&departure_time=now&traffic_model=best_guess&key=$apiKey"

        Thread {
            try {
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val responseBody = response.body?.string()

                if (responseBody != null) {
                    val json = JSONObject(responseBody)
                    val routes = json.getJSONArray("routes")
                    if (routes.length() > 0) {
                        val duration = routes.getJSONObject(0)
                            .getJSONArray("legs")
                            .getJSONObject(0)
                            .getJSONObject("duration")
                            .getInt("value") / 60 // convertir segundos a minutos

                        runOnUiThread {
                            callback(duration)
                        }
                    } else {
                        runOnUiThread { callback(null) }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread { callback(null) }
            }
        }.start()
    }


    private fun getAddressFromLatLngSimple(latLng: LatLng): String {
        return try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                addresses[0].getAddressLine(0)
            } else {
                "${latLng.latitude}, ${latLng.longitude}"
            }
        } catch (e: Exception) {
            "${latLng.latitude}, ${latLng.longitude}"
        }
    }
}