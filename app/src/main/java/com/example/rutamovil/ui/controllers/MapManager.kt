package com.example.rutamovil.ui

import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.example.rutamovil.data.models.Route
import com.example.rutamovil.ui.components.RouteDrawer
import com.example.rutamovil.ui.controllers.MapController

class MapManager(
    private val mapController: MapController,
    private val routeDrawer: RouteDrawer
) {

    fun initializeMap(googleMap: GoogleMap) {
        mapController.setTrafficEnabled(true)
        mapController.configureUiSettings()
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