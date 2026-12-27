package com.example.rutamovil.ui.controllers

import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.gms.maps.CameraUpdateFactory

class MapController(private val googleMap: GoogleMap) {

    fun clearMap() {
        googleMap.clear()
    }

    fun addMarker(position: LatLng, title: String): LatLng {
        googleMap.addMarker(MarkerOptions().position(position).title(title))
        return position
    }

    fun moveCamera(position: LatLng, zoom: Float) {
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(position, zoom))
    }

    fun drawPolyline(points: List<LatLng>, color: Int, width: Float) {
        googleMap.addPolyline(
            PolylineOptions()
                .addAll(points)
                .color(color)
                .width(width)
        )
    }

    fun setTrafficEnabled(enabled: Boolean) {
        googleMap.setTrafficEnabled(enabled)
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun configureUiSettings(hasLocationPermission: Boolean) {
        googleMap.uiSettings.isZoomControlsEnabled = true
        googleMap.uiSettings.isCompassEnabled = true
        googleMap.uiSettings.isMyLocationButtonEnabled = true
        if (hasLocationPermission) {
            googleMap.isMyLocationEnabled = true
        }
    }
}