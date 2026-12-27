# Graph Report - Ruta_Movil  (2026-12-27)

## Corpus Check
- 82 files · ~14,115 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 28 file(s) not represented in the graph (top: .xml 19, (none) 2, .properties 2)
- WARNING: 28 of 120 files seen (23%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 628 nodes · 1285 edges · 35 communities (13 shown, 22 thin omitted)
- Extraction: 100% EXTRACTED · 0% INFERRED · 0% AMBIGUOUS · INFERRED: 5 edges (avg confidence: 0.81)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `6b06f72e`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- MainActivity.kt
- RutaDao
- Location
- NavigationActivity
- Route
- RutaFavorita
- Theme.kt
- LocationHelper.kt
- RutaDatabase
- RouteViewModel.kt
- MainActivity.java
- steps
- SupabaseRepository.kt
- AutocompleteController.kt
- Test
- CalculateDurationUseCaseTest
- GetAddressFromLatLngUseCaseTest
- ExampleInstrumentedTest.kt
- SupabaseClient.kt
- ExampleUnitTest.kt
- 🗺️ RutaMovil - Asistente de Navegación Inteligente
- Usuario.kt

## God Nodes (most connected - your core abstractions)
1. `MainActivity` - 45 edges
2. `RutaDao` - 42 edges
3. `NavigationActivity` - 24 edges
4. `Route` - 23 edges
5. `Location` - 22 edges
6. `HistorialRuta` - 20 edges
7. `RouteRepository` - 20 edges
8. `RutaFavorita` - 18 edges
9. `RutaDatabase` - 15 edges
10. `Consejo` - 14 edges

## Surprising Connections (you probably didn't know these)
- `MainActivity` --references--> `GoogleMapsApi`  [EXTRACTED]
  app/src/main/java/com/example/rutamovil/ui/MainActivity.kt → app/src/main/java/com/example/rutamovil/data/api/GoogleMapsApi.kt
- `RutaDatabase` --references--> `HistorialRuta`  [EXTRACTED]
  app/src/main/java/com/example/rutamovil/data/database/RutaDatabase.kt → app/src/main/java/com/example/rutamovil/data/database/HistorialRuta.kt
- `HistoryViewModel` --references--> `HistorialRuta`  [EXTRACTED]
  app/src/main/java/com/example/rutamovil/viewmodel/HistoryViewModel.kt → app/src/main/java/com/example/rutamovil/data/database/HistorialRuta.kt
- `RutaDatabase` --references--> `Recordatorio`  [EXTRACTED]
  app/src/main/java/com/example/rutamovil/data/database/RutaDatabase.kt → app/src/main/java/com/example/rutamovil/data/database/Recordatorio.kt
- `RouteRepository` --references--> `RoutineDao`  [EXTRACTED]
  app/src/main/java/com/example/rutamovil/repository/RouteRepository.kt → app/src/main/java/com/example/rutamovil/data/database/RoutineDao.kt

## Import Cycles
- None detected.

## Communities (35 total, 22 thin omitted)

### Community 0 - "MainActivity.kt"
Cohesion: 0.05
Nodes (10): TransportModeController, FavoriteDialogHelper, PermissionHelper, ReminderHelper, ToastHelper, MainActivity, Factory, CalculateDurationUseCase (+2 more)

### Community 1 - "RutaDao"
Cohesion: 0.06
Nodes (9): HistorialRuta, Recordatorio, RutaDao, HistoryRepository, ReminderRepository, DetectPatternsUseCase, ScheduleReminderUseCase, SaveRouteHistoryUseCase (+1 more)

### Community 2 - "Location"
Cohesion: 0.06
Nodes (14): GoogleMapsApi, EstadisticaRuta, LocationUiMapper, toLatLng(), toLocation(), GoogleMapsRouteProvider, OsrmRouteProvider, Location (+6 more)

### Community 3 - "NavigationActivity"
Cohesion: 0.06
Nodes (7): SupabaseApi, Consejo, UserPreferences, SupabaseRepository, NavigationActivity, LocationCallback, RouteSummaryActivity

### Community 4 - "Route"
Cohesion: 0.08
Nodes (6): TestDataFactory, CalculateRouteUseCaseTest, Route, RouteDrawer, MapController, MapManager

### Community 5 - "RutaFavorita"
Cohesion: 0.10
Nodes (9): RutaFavorita, FavoritesRepository, Factory, Factory, Factory, GetFavoriteRoutesUseCase, SaveFavoriteUseCase, FavoritesViewModel (+1 more)

### Community 6 - "Theme.kt"
Cohesion: 0.09
Nodes (4): ReminderReceiver, RutaMovilTheme(), ShareUseCase, ShareUseCase

### Community 8 - "RutaDatabase"
Cohesion: 0.12
Nodes (4): RoutineDao, RutaCache, RutaDatabase, Routine

### Community 9 - "RouteViewModel.kt"
Cohesion: 0.13
Nodes (8): PredictTrafficUseCaseTest, PredictTrafficUseCase, TrafficResult, Error, High, Low, Medium, RouteViewModel

### Community 11 - "steps"
Cohesion: 0.09
Nodes (18): jobs, verify, name, on, pull_request, push, branches, branches (+10 more)

### Community 12 - "SupabaseRepository.kt"
Cohesion: 0.15
Nodes (5): WeatherApi, Main, Weather, WeatherResponse, WeatherRepository

### Community 13 - "AutocompleteController.kt"
Cohesion: 0.14
Nodes (3): AutocompleteController, PlaceSelectionListener, SettingsActivity

### Community 21 - "🗺️ RutaMovil - Asistente de Navegación Inteligente"
Cohesion: 0.50
Nodes (3): 🏗️ Arquitectura, 📱 Funcionalidades, 🗺️ RutaMovil - Asistente de Navegación Inteligente

## Knowledge Gaps
- **1 isolated node(s):** `Error`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 105 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **22 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Route` connect `Route` to `RutaDao`, `Location`, `RouteViewModel.kt`?**
  _High betweenness centrality (0.109) - this node is a cross-community bridge._
- **What connects `Error` to the rest of the system?**
  _1 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `MainActivity.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05081081081081081 - nodes in this community are weakly interconnected._
- **Why does `RutaDao` connect `RutaDao` to `MainActivity.kt`, `Location`, `RutaFavorita`, `RutaDatabase`?**
  _High betweenness centrality (0.097) - this node is a cross-community bridge._
- **Should `RutaDao` be split into smaller, more focused modules?**
  _Cohesion score 0.058823529411764705 - nodes in this community are weakly interconnected._
- **Why does `MainActivity` connect `MainActivity.kt` to `RutaDao`, `Location`, `NavigationActivity`, `Route`, `RutaFavorita`, `LocationHelper.kt`, `RutaDatabase`, `RouteViewModel.kt`, `AutocompleteController.kt`?**
  _High betweenness centrality (0.091) - this node is a cross-community bridge._
- **Should `Location` be split into smaller, more focused modules?**
  _Cohesion score 0.06247086247086247 - nodes in this community are weakly interconnected._