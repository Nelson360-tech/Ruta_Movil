package com.example.rutamovil.data.mapper

import com.example.rutamovil.domain.model.Location
import com.google.android.gms.maps.model.LatLng

class LocationUiMapper {
    fun toDomain(latLng: LatLng): Location {
        return Location(lat = latLng.latitude, lng = latLng.longitude)
    }

    fun fromDomain(location: Location): LatLng {
        return LatLng(location.lat, location.lng)
    }
}