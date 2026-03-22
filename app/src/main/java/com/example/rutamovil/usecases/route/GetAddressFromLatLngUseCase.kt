package com.example.rutamovil.domain.model.usecases.route

import android.location.Geocoder
import com.google.android.gms.maps.model.LatLng
import java.util.Locale

class GetAddressFromLatLngUseCase(
    private val geocoder: Geocoder
) {
    operator fun invoke(latLng: LatLng): String {
        return try {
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
}