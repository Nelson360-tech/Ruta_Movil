package com.example.rutamovil.ui

// IMPORTS PARA PLACES SDK

// IMPORTS PARA ROOM DATABASE

// 🟢 NUEVOS IMPORTS
import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import androidx.work.*
import com.example.rutamovil.R
import com.example.rutamovil.data.api.GoogleMapsApi
import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.data.database.RutaDatabase
import com.example.rutamovil.data.mapper.LocationUiMapper
import com.example.rutamovil.data.provider.GoogleMapsRouteProvider
import com.example.rutamovil.data.repository.FavoritesRepository
import com.example.rutamovil.domain.usecase.favorites.SaveFavoriteUseCase
import com.example.rutamovil.repository.HistoryRepository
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
import com.example.rutamovil.usecases.PredictTrafficUseCase
import com.example.rutamovil.usecases.reminders.ScheduleReminderUseCase
import com.example.rutamovil.usecases.route.CalculateDurationUseCase
import com.example.rutamovil.usecases.route.CalculateRouteUseCase
import com.example.rutamovil.usecases.route.GetAddressFromLatLngUseCase
import com.example.rutamovil.usecases.route.SaveRouteHistoryUseCase
import com.example.rutamovil.usecases.share.ShareUseCase
import com.example.rutamovil.viewmodel.FavoritesViewModel
import com.example.rutamovil.viewmodel.HistoryViewModel
import com.example.rutamovil.viewmodel.ReminderViewModel
import com.example.rutamovil.viewmodel.RouteViewModel
import com.example.rutamovil.workers.CheckRoutinesWorker
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import kotlinx.coroutines.*
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import android.view.View
import com.example.rutamovil.data.models.Consejo

class MainActivity : FragmentActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val LOCATION_PERMISSION_REQUEST_CODE = 1
    private val NOTIFICATION_PERMISSION_REQUEST_CODE = 2

    // Variables para origen y destino
    private var originLatLng: LatLng? = null
    private var destinationLatLng: LatLng? = null
    private var originNameText: String = "Mi ubicación"
    private var destinationNameText: String = "Destino"

    // Variable para guardar ubicación pendiente
    private var pendingOrigin: LatLng? = null

    // Variable para el modo de transporte
    private var currentMode: String = "driving"  // Por defecto: coche

    // Para la base de datos de rutas favoritas
    private lateinit var rutaDatabase: RutaDatabase
    private lateinit var rutaDao: RutaDao

    // 🟢 NUEVAS VARIABLES
    private lateinit var routeRepository: RouteRepository
    private lateinit var googleMapsApi: GoogleMapsApi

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
    private var googleMap: GoogleMap? = null
    private lateinit var supabaseRepository: SupabaseRepository
    private lateinit var dotVerde: android.view.View
    private var refreshJob: Job? = null
    private lateinit var tvConsejo: TextView
    private var destName: String = ""


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dotVerde = findViewById(R.id.dotVerde)

        tvConsejo = findViewById<TextView>(R.id.tvConsejo)

        permissionHelper = PermissionHelper(this)

        // Solicitar permiso de notificaciones (Android 13+)
        permissionHelper.checkNotificationPermission(NOTIFICATION_PERMISSION_REQUEST_CODE) {
            // Nada más que hacer
        }

        // 1. INICIALIZAR PLACES SDK
        if (!Places.isInitialized()) {
            Places.initialize(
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


        // 🟢 PROGRAMAR WORKER PARA DETECTAR RUTINAS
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

        // 🧪 TESTING: Ejecutar Worker ahora (borrar después)
        val testWork = OneTimeWorkRequestBuilder<CheckRoutinesWorker>().build()
        WorkManager.getInstance(applicationContext).enqueue(testWork)

        // Inicializar API y Repositorio
        googleMapsApi = GoogleMapsApi()
        val routineDao = rutaDatabase.routineDao()
        val routeProvider = GoogleMapsRouteProvider(googleMapsApi)
        routeRepository = RouteRepository(routeProvider, googleMapsApi, rutaDao, routineDao)

        supabaseRepository = SupabaseRepository()
        // Controlador de autocompletado
        autocompleteController =
            AutocompleteController(this, supportFragmentManager) { latLng, name, isOrigin ->
                if (isOrigin) {
                    originLatLng = latLng
                    originNameText = name        // ← añadir
                } else {
                    destinationLatLng = latLng
                    destinationNameText = name   // ← añadir
                }
                mapManager.updateLocations(originLatLng, destinationLatLng)
            }
        // Crear HistoryRepository
        val historyRepository = HistoryRepository(rutaDao)

        // Crear Use Cases
        val calculateRouteUseCase = CalculateRouteUseCase(routeRepository)
        val predictTrafficUseCase = PredictTrafficUseCase(routeRepository)
        val saveRouteHistoryUseCase = SaveRouteHistoryUseCase(historyRepository)  // ← AHORA SÍ
        getAddressFromLatLngUseCase = GetAddressFromLatLngUseCase(Geocoder(this))
        calculateDurationUseCase = CalculateDurationUseCase()

        // Nuevo repositorio y use case para favoritos
        val favoritesRepository = FavoritesRepository(rutaDao)
        saveFavoriteUseCase = SaveFavoriteUseCase(favoritesRepository)

        // Helper para diálogo de favoritos
        favoriteDialogHelper = FavoriteDialogHelper(this, saveFavoriteUseCase)

        // Nuevo use case para geocoding
        getAddressFromLatLngUseCase = GetAddressFromLatLngUseCase(Geocoder(this))

        // Nuevo use case para duración
        calculateDurationUseCase = CalculateDurationUseCase()


        val locationMapper = LocationUiMapper()

        // Crear ViewModel con factory
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(RouteViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return RouteViewModel(
                        calculateRouteUseCase,
                        predictTrafficUseCase,
                        saveRouteHistoryUseCase,
                        locationMapper
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
        routeViewModel = ViewModelProvider(this, factory)[RouteViewModel::class.java]

        // Crear Use Case de favoritos
        val getFavoriteRoutesUseCase = GetFavoriteRoutesUseCase(rutaDao)

        // Crear FavoritesViewModel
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

        // Observar favoritos (una sola vez)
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

        val reminderRepository = ReminderRepository(rutaDao)
        val scheduleReminderUseCase = ScheduleReminderUseCase(reminderRepository, this)

        // Crear ReminderViewModel
        val reminderFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ReminderViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return ReminderViewModel(scheduleReminderUseCase) as T  // ← SIN rutaDao
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
        reminderViewModel = ViewModelProvider(this, reminderFactory)[ReminderViewModel::class.java]

        // Observar resultados
        routeViewModel.routeResult.observe(this) { route ->
            route?.let {
                // Dentro de route?.let { }, después de obtener la ruta
                lifecycleScope.launch {
                    val consejos = supabaseRepository.obtenerConsejos(it.destinationName)
                    actualizarUIConsejos(consejos, tvConsejo, dotVerde)
                }

                // Dibujar ruta
                mapManager.drawRoute(it, currentMode)

                val intent = Intent(this, RouteSummaryActivity::class.java)

                // Datos básicos
                Log.e("DESTINO_MAIN", "Nombre destino: ${it.destinationName}")
                Log.e("DESTINO_MAIN", "Nombre destino: ${it.destinationName}")
                Log.e("DESTINO_MAIN", "Origin name: ${it.originName}")  // ← añade esta línea

                intent.putExtra("origin_lat", it.origin.latitude)
                intent.putExtra("origin_lng", it.origin.longitude)
                intent.putExtra("dest_lat", it.destination.latitude)
                intent.putExtra("dest_lng", it.destination.longitude)
                intent.putExtra("origin_name", it.originName)
                intent.putExtra("dest_name", it.destinationName)
                intent.putExtra("mode", it.mode)
                intent.putExtra("distance", it.distance)
                intent.putExtra("duration", it.duration)

                // Polyline
                val polylineList = ArrayList<ArrayList<Double>>()
                it.polyline.forEach { latLng ->
                    polylineList.add(arrayListOf(latLng.latitude, latLng.longitude))
                }
                intent.putExtra("polyline", polylineList)

                // Steps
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

                    Log.e("MAIN", "Intent a NavigationActivity")
                    startActivity(intent)

                    Toast.makeText(
                        this@MainActivity,
                        "Ruta calculada: ${it.distance} - ${it.duration}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        // Observar errores
        routeViewModel.error.observe(this) { error ->
            error?.let {
                Toast.makeText(this, "Error: $it", Toast.LENGTH_SHORT).show()
            }
        }

        // Crear HistoryViewModel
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

// Observar historial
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

        // 3. CONFIGURAR AUTOCOMPLETADO PARA ORIGEN
        autocompleteController.setup(R.id.editTextOrigin, true)

        // 4. CONFIGURAR AUTOCOMPLETADO PARA DESTINO
        autocompleteController.setup(R.id.editTextDestination, false)

        // 5. Configurar botón calcular ruta
        findViewById<Button>(R.id.btnCalculateRoute).setOnClickListener {
            calculateRoute()
        }

        // 6. CONFIGURAR BOTONES DE MODO DE TRANSPORTE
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

        // 7. CONFIGURAR BOTONES DE FAVORITOS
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
            reminderViewModel.mostrarDialogoHoraLlegada(this) { horaDeseada ->
                programarRecordatorio(horaDeseada)
            }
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

                                transportModeController.selectMode(currentMode)

                                mapManager.updateLocations(originLatLng, destinationLatLng)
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
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        // Inicializar cliente de ubicación
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        locationHelper = LocationHelper(
            context = this,
            fusedLocationClient = fusedLocationClient,
            onLocationResult = { latLng ->
                android.util.Log.e("UBICACION", "Ubicación recibida: $latLng")
                originLatLng = latLng
                googleMap?.animateCamera(com.google.android.gms.maps.CameraUpdateFactory.newLatLngZoom(latLng, 15f))
                if (::mapManager.isInitialized) {
                    mapManager.updateLocations(originLatLng, destinationLatLng)
                } else {
                    pendingOrigin = latLng
                }
            },
            onError = {
                if (::mapManager.isInitialized) {
                    Toast.makeText(this, "No se pudo obtener ubicación. Usando Madrid", Toast.LENGTH_LONG).show()
                    originLatLng = LatLng(40.4168, -3.7038)
                    mapManager.updateLocations(originLatLng, destinationLatLng)
                } else {
                    pendingOrigin = LatLng(40.4168, -3.7038)
                }
            }
        )

        // Solicitar permisos de ubicación
        permissionHelper.checkLocationPermission(LOCATION_PERMISSION_REQUEST_CODE) {
            locationHelper.getLastLocation()
        }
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
        permissionHelper.checkLocationPermission(LOCATION_PERMISSION_REQUEST_CODE) {
            locationHelper.getLastLocation()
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
            onNotificationGranted = { /* Opcional */ }
        )
    }
    override fun onStart() {
        super.onStart()
        iniciarRefreshConsejos()
    }

    override fun onDestroy() {
        refreshJob?.cancel()
        super.onDestroy()
    }

    override fun onMapReady(googleMap: GoogleMap) {
        this.googleMap = googleMap
        mMap = googleMap

        mapController = MapController(mMap)
        routeDrawer = RouteDrawer(mapController)
        mapManager = MapManager(mapController, routeDrawer)

        val hasPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        mapController.configureUiSettings(hasPermission)
        mapController.setTrafficEnabled(true)

        pendingOrigin?.let {
            originLatLng = it
            mapManager.updateLocations(originLatLng, destinationLatLng)
            pendingOrigin = null
        }

        if (originLatLng != null || destinationLatLng != null) {
            mapManager.updateLocations(originLatLng, destinationLatLng)
        }
    }

    private fun mostrarHistorialCompleto() {
        historyViewModel.loadRecentHistory()
    }

    private fun iniciarRefreshConsejos() {
        refreshJob?.cancel()  // Cancelar anterior si existe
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
            dotVerde.setBackgroundResource(R.drawable.ic_green_dot)  // ← Círculo verde (oval)

        } else {
            Log.e("DOT", "consejos.size = ${consejos.size}, cambiando a azul")
            tvConsejo.text = "💡 ${consejos[0].texto}"
            tvConsejo. setTextColor(ContextCompat.getColor(this@MainActivity, R.color.blue))
            dotVerde.setBackgroundResource(R.drawable.ic_blue_dot)  // ← Círculo azul (oval)
            Log.e("DOT", "background aplicado: ${dotVerde.background}")
        }

    }

    private fun calculateRoute() {
        android.util.Log.e("CALCULAR", "originLatLng: $originLatLng, destinationLatLng: $destinationLatLng")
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
            originNameText, // ← el texto que escribió el usuario para origen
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