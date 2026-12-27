package com.example.rutamovil.ui.components

import com.example.rutamovil.data.models.Route
import com.example.rutamovil.ui.controllers.MapController
import com.google.android.gms.maps.model.LatLng

class RouteDrawer(private val mapController: MapController) {

    fun drawMainRoute(route: Route, mode: String) {
        val color = getColorForMode(mode)
        mapController.drawPolyline(route.polyline, color, 12f)
    }

    fun drawAlternatives(routes: List<Route>, mainMode: String) {
        routes.forEachIndexed { index, route ->
            val color = when (index) {
                0 -> 0xFF0000FF.toInt() // Azul (principal)
                1 -> 0xFFFF0000.toInt() // Rojo
                2 -> 0xFF00FF00.toInt() // Verde
                else -> 0xFFFFA500.toInt() // Naranja
            }
            val width = if (index == 0) 12f else 8f
            mapController.drawPolyline(route.polyline, color, width)
        }
    }

    fun drawStopMarkers(stopMarkers: List<Pair<LatLng, String>>) {
        stopMarkers.forEach { (position, title) ->
            mapController.addMarker(position, title)
        }
    }

    fun processTransitSteps(steps: org.json.JSONArray): Pair<String, MutableList<Pair<LatLng, String>>> {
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
}