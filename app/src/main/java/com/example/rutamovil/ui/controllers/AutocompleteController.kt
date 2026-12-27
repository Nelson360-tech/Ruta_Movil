package com.example.rutamovil.ui.controllers

import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentManager
import com.example.rutamovil.R
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.widget.AutocompleteSupportFragment
import com.google.android.libraries.places.widget.listener.PlaceSelectionListener

class AutocompleteController(
    private val activity: FragmentActivity,
    private val fragmentManager: FragmentManager,
    private val onPlaceSelected: (LatLng, String, Boolean) -> Unit
) {
    fun setup(frameLayoutId: Int, isOrigin: Boolean) {
        val autocompleteFragment = AutocompleteSupportFragment.newInstance()

        fragmentManager.beginTransaction()
            .replace(frameLayoutId, autocompleteFragment, if (isOrigin) "AUTOCOMPLETE_ORIGIN" else "AUTOCOMPLETE_DESTINATION")
            .commit()

        autocompleteFragment.setPlaceFields(listOf(Place.Field.ID, Place.Field.NAME, Place.Field.LAT_LNG))

        autocompleteFragment.setOnPlaceSelectedListener(object : PlaceSelectionListener {
            override fun onPlaceSelected(place: Place) {
                place.latLng?.let { latLng ->
                    onPlaceSelected(latLng, place.name ?: "", isOrigin)
                }
            }

            override fun onError(status: com.google.android.gms.common.api.Status) {
                when (status.statusCode) {
                    2 -> Toast.makeText(activity, "📡 Sin conexión. Usa historial", Toast.LENGTH_LONG).show()
                    else -> Toast.makeText(activity, "Error: ${status.statusMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }
}