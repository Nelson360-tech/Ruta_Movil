package com.example.rutamovil.ui.controllers

import com.google.android.gms.maps.model.LatLng
import com.example.rutamovil.data.models.Route
import com.example.rutamovil.ui.components.RouteDrawer

class MapManager(
    private val mapController: MapController,
    private val routeDrawer: RouteDrawer
) {

    fun initializeMap() {
        mapController.setTrafficEnabled(true)
        mapController.configureUiSettings(false)
    }

    fun updateLocations(origin: LatLng?, destination: LatLng?) {
        mapController.clearMap()

        origin?.let {
            mapController.addMarker(it, "Origen")
            mapController.moveCamera(it, 12f)
        }

        destination?.let {
            mapController.addMarker(it, "Destino")
        }
    }
    fun drawRoute(route: Route, mode: String) {
        android.util.Log.e("MAP_DEBUG", "drawRoute: origin=${route.origin}, dest=${route.destination}, polyline=${route.polyline.size}")
        mapController.clearMap()
        mapController.addMarker(route.origin, "Origen")
        mapController.addMarker(route.destination, "Destino")
        routeDrawer.drawMainRoute(route, mode)
    }

    fun drawRouteWithMarkers(route: Route, mode: String, stopMarkers: List<Pair<LatLng, String>>) {
        mapController.clearMap()
        mapController.addMarker(route.origin, "Origen")
        mapController.addMarker(route.destination, "Destino")
        routeDrawer.drawMainRoute(route, mode)
        routeDrawer.drawStopMarkers(stopMarkers)
    }
}