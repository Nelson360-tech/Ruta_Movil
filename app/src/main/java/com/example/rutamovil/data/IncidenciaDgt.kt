package com.example.rutamovil.data
import com.google.android.gms.maps.model.LatLng

data class IncidenciaDgt(
    val id: String,
    val tipo: String,
    val causa: String,
    val carretera: String,
    val km: String,
    val sentido: String,
    val provincia: String,
    val descripcion: String,
    val latitud: Double,
    val longitud: Double,
    val inicio: String,
    val fin: String,
    val estado: String
) {
    val location: LatLng get() = LatLng(latitud, longitud)
}