package com.example.rutamovil.data.mapper

import com.example.rutamovil.domain.model.Location
import com.google.android.gms.maps.model.LatLng

/**
 * Convierte Location (dominio) a LatLng (Google Maps)
 */
fun Location.toLatLng(): LatLng = LatLng(lat, lng)

/**
 * Convierte LatLng (Google Maps) a Location (dominio)
 */
fun LatLng.toLocation(): Location = Location(latitude, longitude)