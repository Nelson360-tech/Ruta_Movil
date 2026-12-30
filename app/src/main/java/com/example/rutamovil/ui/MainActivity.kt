package com.example.rutamovil.ui

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.preference.PreferenceManager
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.work.*
import com.example.rutamovil.R
import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.data.models.Consejo
import com.example.rutamovil.data.repository.FavoritesRepository
import com.example.rutamovil.domain.usecase.favorites.SaveFavoriteUseCase
import com.example.rutamovil.repository.ReminderRepository
import com.example.rutamovil.repository.RouteRepository
import com.example.rutamovil.repository.SupabaseRepository
import com.example.rutamovil.ui.components.RouteDrawer
import com.example.rutamovil.ui.controllers.AutocompleteController
import com.example.rutamovil.ui.controllers.MapController
import com.example.rutamovil.ui.controllers.MapManager
import com.example.rutamovil.ui.controllers.TransportModeController
import com.example.rutamovil.ui.helpers.FavoriteDialogHelper
import com.example.rutamovil.ui.helpers.LocationHelper
import com.example.rutamovil.ui.helpers.PermissionHelper
import com.example.rutamovil.ui.helpers.ReminderHelper
import com.example.rutamovil.usecases.Favorites.GetFavoriteRoutesUseCase
import com.example.rutamovil.usecases.reminders.ScheduleReminderUseCase
import com.example.rutamovil.usecases.route.CalculateDurationUseCase
import com.example.rutamovil.usecases.route.GetAddressFromLatLngUseCase
import com.example.rutamovil.usecases.share.ShareUseCase
import com.example.rutamovil.viewmodel.FavoritesViewModel
import com.example.rutamovil.viewmodel.HistoryViewModel
import com.example.rutamovil.viewmodel.ReminderViewModel
import com.example.rutamovil.viewmodel.RouteViewModel
import com.example.rutamovil.workers.CheckRoutinesWorker
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import org.osmdroid.config.Configuration
import org.osmdroid.views.MapView
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import com.example.rutamovil.ui.controllers.CartoTileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var rutaDao: RutaDao
    @Inject lateinit var routeRepository: RouteRepository
    @Inject lateinit var supabaseRepository: SupabaseRepository
    @Inject lateinit var favoritesRepository: FavoritesRepository
    @Inject lateinit var reminderRepository: ReminderRepository

    private lateinit var mapView: MapView
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val LOCATION_PERMISSION_REQUEST_CODE = 1
    private val NOTIFICATION_PERMISSION_REQUEST_CODE = 2

    private var originLatLng: LatLng? = null
    private var destinationLatLng: LatLng? = null
    private var originNameText: String = "Mi ubicación"
    private var destinationNameText: String = "Destino"

    private var pendingOrigin: LatLng? = null

    private var currentMode: String = "driving"

    private lateinit var mapController: MapController
    private lateinit var routeDrawer: RouteDrawer
    private lateinit var transportModeController: TransportModeController
    private lateinit var routeViewModel: RouteViewModel
    private lateinit var mapManager: MapManager
    private lateinit var favoritesViewModel: FavoritesViewModel
    private lateinit var reminderViewModel: ReminderViewModel
    private lateinit var historyViewModel: HistoryViewModel
    private lateinit var shareUseCase: ShareUseCase
    private lateinit var saveFavoriteUseCase: SaveFavoriteUseCase
    private lateinit var getAddressFromLatLngUseCase: GetAddressFromLatLngUseCase
    private lateinit var calculateDurationUseCase: CalculateDurationUseCase
    private lateinit var permissionHelper: PermissionHelper
    private lateinit var autocompleteController: AutocompleteController
    private lateinit var locationHelper: LocationHelper
    private lateinit var favoriteDialogHelper: FavoriteDialogHelper
    private lateinit var reminderHelper: ReminderHelper
    private lateinit var dotVerde: View
    private var refreshJob: Job? = null
    private lateinit var tvConsejo: TextView
    private var destName: String = ""
    private lateinit var asistente: AsistenteVoz
    private var ultimaDuracionMin: Int? = null
    private var ultimaDistancia: String? = null
    private var ultimaPolyline: List<LatLng> = emptyList()
    private lateinit var weatherRepository: com.example.rutamovil.repository.WeatherRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().load(applicationContext, PreferenceManager.getDefaultSharedPreferences(applicationContext))
        Configuration.getInstance().userAgentValue = "RutaMovil/1.0 (contacto@rutamovil.com)"

        setContentView(R.layout.activity_main)

        dotVerde = findViewById(R.id.dotVerde)
        tvConsejo = findViewById(R.id.tvConsejo)

        permissionHelper = PermissionHelper(this)
        shareUseCase = ShareUseCase(this)
        asistente = AsistenteVoz(this)
        weatherRepository = com.example.rutamovil.repository.WeatherRepository()

        permissionHelper.checkNotificationPermission(NOTIFICATION_PERMISSION_REQUEST_CODE) {}

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<CheckRoutinesWorker>(
            24, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            "routine_check",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )

        autocompleteController =
            AutocompleteController(this, supportFragmentManager) { latLng, name, isOrigin ->
                if (isOrigin) {
                    originLatLng = latLng
                    originNameText = name
                } else {
                    destinationLatLng = latLng
                    destinationNameText = name
                }
                mapManager.updateLocations(originLatLng, destinationLatLng)
            }

        getAddressFromLatLngUseCase = GetAddressFromLatLngUseCase(Geocoder(this))
        calculateDurationUseCase = CalculateDurationUseCase()

        saveFavoriteUseCase = SaveFavoriteUseCase(favoritesRepository)
        favoriteDialogHelper = FavoriteDialogHelper(this, saveFavoriteUseCase, lifecycleScope)
        routeViewModel = ViewModelProvider(this)[RouteViewModel::class.java]

        val getFavoriteRoutesUseCase = GetFavoriteRoutesUseCase(rutaDao)
        val favoritesFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(FavoritesViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return FavoritesViewModel(getFavoriteRoutesUseCase) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
        favoritesViewModel =
            ViewModelProvider(this, favoritesFactory)[FavoritesViewModel::class.java]

        favoritesViewModel.favorites.observe(this) { rutas ->
            if (rutas.isEmpty()) {
                Toast.makeText(this, "No hay rutas favoritas", Toast.LENGTH_SHORT).show()
                return@observe
            }

            val nombres = rutas.map { it.nombre }.toTypedArray()

            AlertDialog.Builder(this)
                .setTitle("Rutas favoritas")
                .setItems(nombres) { _, which ->
                    val ruta = rutas[which]
                    originLatLng = LatLng(ruta.origenLat, ruta.origenLng)
                    destinationLatLng = LatLng(ruta.destinoLat, ruta.destinoLng)
                    currentMode = ruta.modoTransporte
                    transportModeController.selectMode(currentMode)
                    mapManager.updateLocations(originLatLng, destinationLatLng)
                    calculateRoute()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        val scheduleReminderUseCase = ScheduleReminderUseCase(reminderRepository, this)
        val reminderFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ReminderViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return ReminderViewModel(scheduleReminderUseCase) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
        reminderViewModel = ViewModelProvider(this, reminderFactory)[ReminderViewModel::class.java]

        routeViewModel.routeResult.observe(this) { route ->
            route?.let {
                destName = it.destinationName
                ultimaDuracionMin = it.duration.split(" ")[0].toIntOrNull()
                ultimaDistancia = it.distance
                ultimaPolyline = it.polyline.map { p -> LatLng(p.latitude, p.longitude) }
                lifecycleScope.launch {
                    val consejos = supabaseRepository.obtenerConsejos(it.destinationName)
                    actualizarUIConsejos(consejos, tvConsejo, dotVerde)
                }

                mapManager.drawRoute(it, currentMode)

                val intent = Intent(this, RouteSummaryActivity::class.java)

                intent.putExtra("origin_lat", it.origin.latitude)
                intent.putExtra("origin_lng", it.origin.longitude)
                intent.putExtra("dest_lat", it.destination.latitude)
                intent.putExtra("dest_lng", it.destination.longitude)
                intent.putExtra("origin_name", it.originName)
                intent.putExtra("dest_name", it.destinationName)
                intent.putExtra("mode", it.mode)
                intent.putExtra("distance", it.distance)
                intent.putExtra("duration", it.duration)

                val polylineLat = DoubleArray(it.polyline.size) { i -> it.polyline[i].latitude }
                val polylineLng = DoubleArray(it.polyline.size) { i -> it.polyline[i].longitude }
                intent.putExtra("polyline_lat", polylineLat)
                intent.putExtra("polyline_lng", polylineLng)

                val stepsList = ArrayList<HashMap<String, Any>>()
                it.steps.forEach { step ->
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
                    stepsList.add(stepMap)
                }
                intent.putExtra("steps", stepsList)

                val calendar = Calendar.getInstance()
                val hora = calendar.get(Calendar.HOUR_OF_DAY)
                val dia = calendar.get(Calendar.DAY_OF_WEEK)
                lifecycleScope.launch {
                    val traficoActual =
                        routeRepository.getTraficoActual(it.origin, it.destination, currentMode)

                    val traficoHistorico = routeRepository.getTraficoHistorico(
                        it.origin,
                        it.destination,
                        currentMode,
                        hora,
                        dia
                    )

                    intent.putExtra("trafico_actual", traficoActual)
                    intent.putExtra("trafico_historico", traficoHistorico)

                    startActivity(intent)

                    Toast.makeText(
                        this@MainActivity,
                        "Ruta calculada: ${it.distance} - ${it.duration}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        routeViewModel.error.observe(this) { error ->
            error?.let {
                Toast.makeText(this, "Error: $it", Toast.LENGTH_SHORT).show()
            }
        }

        val historyFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return HistoryViewModel(rutaDao) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
        historyViewModel = ViewModelProvider(this, historyFactory)[HistoryViewModel::class.java]

        historyViewModel.history.observe(this) { historial ->
            if (historial.isEmpty()) {
                Toast.makeText(this, "📭 No hay rutas en el historial", Toast.LENGTH_SHORT).show()
                return@observe
            }

            val nombres = historial.map {
                "${it.origenNombre} → ${it.destinoNombre}"
            }.toTypedArray()

            AlertDialog.Builder(this)
                .setTitle("📜 Rutas recientes")
                .setItems(nombres) { _, which ->
                    try {
                        val ruta = historial[which]
                        originLatLng = LatLng(ruta.origenLat, ruta.origenLng)
                        destinationLatLng = LatLng(ruta.destinoLat, ruta.destinoLng)
                        currentMode = ruta.modoTransporte
                        transportModeController.selectMode(currentMode)
                        mapManager.updateLocations(originLatLng, destinationLatLng)
                        calculateRoute()
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        autocompleteController.setup(R.id.editTextOrigin, true)
        autocompleteController.setup(R.id.editTextDestination, false)

        findViewById<Button>(R.id.btnCalculateRoute).setOnClickListener {
            calculateRoute()
        }

        transportModeController = TransportModeController(
            btnDriving = findViewById(R.id.btnDriving),
            btnWalking = findViewById(R.id.btnWalking),
            btnBicycling = findViewById(R.id.btnBicycling),
            btnTransit = findViewById(R.id.btnTransit),
            onModeSelected = { mode ->
                currentMode = mode
                calculateRoute()
            }
        )

        findViewById<Button>(R.id.btnGuardarRuta).setOnClickListener {
            if (originLatLng == null || destinationLatLng == null) {
                Toast.makeText(this, "Primero calcula una ruta", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            favoriteDialogHelper.show(
                originLatLng!!,
                destinationLatLng!!,
                currentMode
            ) { nombre ->
                Toast.makeText(this, "Ruta guardada: $nombre", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnVerFavoritas).setOnClickListener {
            mostrarRutasFavoritas()
        }

        findViewById<Button>(R.id.btnCompartir).setOnClickListener {
            compartirRutaWhatsApp()
        }

        findViewById<Button>(R.id.btnProgramarRecordatorio).setOnClickListener {
            if (originLatLng == null || destinationLatLng == null) {
                Toast.makeText(this, "Primero calcula una ruta", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            reminderViewModel.mostrarDialogoHoraLlegada(this) { horaDeseada ->
                programarRecordatorio(horaDeseada)
            }
        }

        findViewById<Button>(R.id.btnVerHistorial).setOnClickListener {
            lifecycleScope.launch(Dispatchers.IO) {
                val horaActual = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val diaActual = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)

                val rutaSugerida = rutaDao.obtenerRutaMasFrecuente(horaActual, diaActual)

                withContext(Dispatchers.Main) {
                    if (rutaSugerida != null) {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("✨ Ruta frecuente detectada")
                            .setMessage("¿Quieres ir a ${rutaSugerida.destinoNombre}?")
                            .setPositiveButton("Sí, cargar ruta") { _, _ ->
                                originLatLng = LatLng(rutaSugerida.origenLat, rutaSugerida.origenLng)
                                destinationLatLng = LatLng(rutaSugerida.destinoLat, rutaSugerida.destinoLng)
                                currentMode = rutaSugerida.modoTransporte

                                transportModeController.selectMode(currentMode)

                                mapManager.updateLocations(originLatLng, destinationLatLng)
                                calculateRoute()
                            }
                            .setNegativeButton("Ver historial") { _, _ ->
                                mostrarHistorialCompleto()
                            }
                            .show()
                    } else {
                        mostrarHistorialCompleto()
                    }
                }
            }
        }
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<Button>(R.id.btnAsistente).setOnClickListener {
            asistente.preguntar {
                val hayRuta = destinationLatLng != null && ultimaPolyline.isNotEmpty()
                val incidencias: List<String> = if (hayRuta) {
                    try {
                        val db = com.example.rutamovil.data.database.RutaDatabase.getInstance(this@MainActivity)
                        val api = com.example.rutamovil.data.api.DgtIncidenciasApi(
                            db.incidenciaDao(), applicationContext
                        )
                        val todas = api.descargarIncidencias()
                        withContext(Dispatchers.Default) {
                            IncidenciasRuta.describirEnRuta(todas, ultimaPolyline)
                        }
                    } catch (e: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }

                val tiempo = if (hayRuta && ultimaPolyline.isNotEmpty()) {
                    try {
                        val p = ultimaPolyline.first()
                        weatherRepository.getWeatherCondition(p.latitude, p.longitude)
                    } catch (e: Exception) {
                        android.util.Log.e("ASISTENTE", "error tiempo: ${e.message}")
                        null
                    }
                } else {
                    null
                }

                android.util.Log.e("ASISTENTE", "tiempo: $tiempo")
                com.example.rutamovil.data.api.ContextoAsistente(
                    origen = originNameText,
                    destino = destinationNameText.takeIf { destinationLatLng != null },
                    modo = currentMode,
                    duracionMin = if (hayRuta) ultimaDuracionMin else null,
                    distancia = if (hayRuta) ultimaDistancia else null,
                    incidencias = incidencias,
                    tiempo = tiempo
                )
            }
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        locationHelper = LocationHelper(
            context = this,
            fusedLocationClient = fusedLocationClient,
            onLocationResult = { latLng ->
                autocompleteController.ubicacionActual = latLng

                if (autocompleteController.modoMiUbicacion) {
                    originLatLng = latLng
                    mapController.moveCamera(latLng, 15f)
                    if (::mapManager.isInitialized) {
                        mapManager.updateLocations(originLatLng, destinationLatLng)
                    } else {
                        pendingOrigin = latLng
                    }
                }
            },
            onError = {
                if (autocompleteController.modoMiUbicacion) {
                    if (::mapManager.isInitialized) {
                        Toast.makeText(this, "No se pudo obtener ubicación. Usando Madrid", Toast.LENGTH_LONG).show()
                        originLatLng = LatLng(40.4168, -3.7038)
                        mapManager.updateLocations(originLatLng, destinationLatLng)
                    } else {
                        pendingOrigin = LatLng(40.4168, -3.7038)
                    }
                }
            }
        )

        permissionHelper.checkLocationPermission(LOCATION_PERMISSION_REQUEST_CODE) {
            locationHelper.getLastLocation()
        }

        // Configurar MapView de osmdroid con Carto Voyager + clave
        mapView = findViewById(R.id.mapContainer)
        mapView.setTileSource(CartoTileSource(com.example.rutamovil.BuildConfig.CARTO_KEY))
        mapView.setMultiTouchControls(true)
        val copyright = org.osmdroid.views.overlay.CopyrightOverlay(this)
        copyright.setCopyrightNotice("© OpenStreetMap contributors, © CARTO")
        mapView.overlays.add(copyright)

        mapController = MapController(mapView)
        routeDrawer = RouteDrawer(mapController)
        mapManager = MapManager(mapController, routeDrawer)
        mapManager.initializeMap()

        pendingOrigin?.let {
            originLatLng = it
            mapManager.updateLocations(originLatLng, destinationLatLng)
            pendingOrigin = null
        }

        if (originLatLng != null || destinationLatLng != null) {
            mapManager.updateLocations(originLatLng, destinationLatLng)
        }
    }

    private fun mostrarRutasFavoritas() {
        favoritesViewModel.loadFavorites()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        permissionHelper.handlePermissionResult(
            requestCode, grantResults,
            LOCATION_PERMISSION_REQUEST_CODE,
            NOTIFICATION_PERMISSION_REQUEST_CODE,
            onLocationGranted = { locationHelper.getLastLocation() },
            onNotificationGranted = { }
        )
    }

    override fun onStart() {
        super.onStart()
        iniciarRefreshConsejos()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        refreshJob?.cancel()
        asistente.cerrar()
        super.onDestroy()
    }

    private fun mostrarHistorialCompleto() {
        historyViewModel.loadRecentHistory()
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

    private fun actualizarUIConsejos(consejos: List<Consejo>, tvConsejo: TextView, dotVerde: View) {
        if (consejos.isEmpty()) {
            tvConsejo.text = "Sin incidencias"
            tvConsejo.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.green))
            dotVerde.setBackgroundResource(R.drawable.ic_green_dot)
        } else {
            tvConsejo.text = "💡 ${consejos[0].texto}"
            tvConsejo.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.blue))
            dotVerde.setBackgroundResource(R.drawable.ic_blue_dot)
        }
    }

    private fun calculateRoute() {
        if (originLatLng == null) {
            Toast.makeText(this, "Obteniendo tu ubicación...", Toast.LENGTH_SHORT).show()
            return
        }
        if (destinationLatLng == null) {
            Toast.makeText(this, "Selecciona un destino", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Calculando rutas en $currentMode...", Toast.LENGTH_SHORT).show()

        routeViewModel.calculateRoute(
            originLatLng!!,
            destinationLatLng!!,
            originNameText,
            destinationNameText,
            currentMode
        )
    }

    private fun compartirRutaWhatsApp() {
        if (originLatLng == null || destinationLatLng == null) {
            Toast.makeText(this, "Primero calcula una ruta", Toast.LENGTH_SHORT).show()
            return
        }

        shareUseCase(
            originLatLng!!,
            destinationLatLng!!,
            getAddressFromLatLngSimple(originLatLng!!),
            getAddressFromLatLngSimple(destinationLatLng!!),
            currentMode
        )
    }

    private fun programarRecordatorio(horaDeseadaLlegada: Calendar) {
        calculateDurationUseCase(
            originLatLng!!,
            destinationLatLng!!,
            currentMode
        ) { duracionMinutos ->
            if (duracionMinutos == null) {
                Toast.makeText(this, "No se pudo calcular la duración", Toast.LENGTH_SHORT).show()
                return@calculateDurationUseCase
            }

            reminderViewModel.scheduleReminder(
                originLatLng!!,
                destinationLatLng!!,
                getAddressFromLatLngUseCase(originLatLng!!),
                getAddressFromLatLngUseCase(destinationLatLng!!),
                currentMode,
                horaDeseadaLlegada,
                duracionMinutos
            )
        }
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

    override fun onStop() {
        super.onStop()
        if (::locationHelper.isInitialized) {
            locationHelper.stopLocationUpdates()
        }
    }
}