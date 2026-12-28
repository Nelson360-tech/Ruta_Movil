package com.example.rutamovil.ui.controllers

import com.google.android.gms.maps.model.LatLng
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

class MapController(private val mapView: MapView) {

    private val markers = mutableListOf<Marker>()
    private val polylines = mutableListOf<Polyline>()

    fun clearMap() {
        markers.forEach { mapView.overlays.remove(it) }
        markers.clear()
        polylines.forEach { mapView.overlays.remove(it) }
        polylines.clear()
        mapView.invalidate()
    }

    fun addMarker(position: LatLng, title: String): LatLng {
        val marker = Marker(mapView).apply {
            this.position = GeoPoint(position.latitude, position.longitude)
            this.title = title
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }
        mapView.overlays.add(marker)
        markers.add(marker)
        mapView.invalidate()
        return position
    }

    fun moveCamera(position: LatLng, zoom: Float) {
        mapView.controller.setZoom(zoom.toDouble())
        mapView.controller.setCenter(GeoPoint(position.latitude, position.longitude))
    }

    fun drawPolyline(points: List<LatLng>, color: Int, width: Float) {
        val polyline = Polyline(mapView).apply {
            setPoints(points.map { GeoPoint(it.latitude, it.longitude) })
            outlinePaint.color = color
            outlinePaint.strokeWidth = width
        }
        mapView.overlays.add(polyline)
        polylines.add(polyline)
        mapView.invalidate()
    }

    fun setTrafficEnabled(enabled: Boolean) {
        // osmdroid no tiene capa de tráfico nativa; no hacemos nada
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun configureUiSettings(hasLocationPermission: Boolean) {
        mapView.setMultiTouchControls(true)
        mapView.setBuiltInZoomControls(true)
        // Para el punto azul de ubicación, en osmdroid hace falta MyLocationNewOverlay
    }
}