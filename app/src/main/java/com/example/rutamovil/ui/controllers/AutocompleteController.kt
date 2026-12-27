package com.example.rutamovil.ui.controllers

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentManager
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest

class AutocompleteController(
    private val activity: FragmentActivity,
    private val fragmentManager: FragmentManager,
    private val onPlaceSelected: (LatLng, String, Boolean) -> Unit
) {
    private val placesClient by lazy { Places.createClient(activity) }
    private val handler = Handler(Looper.getMainLooper())

    private fun dp(value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()

    fun setup(frameLayoutId: Int, isOrigin: Boolean) {
        val container = activity.findViewById<FrameLayout>(frameLayoutId)
        container.removeAllViews()

        val root = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val input = EditText(activity).apply {
            hint = "Buscar un lugar"
            setSingleLine(true)
        }
        val suggestions = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        root.addView(input)
        root.addView(suggestions)
        container.addView(
            root,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        var token = AutocompleteSessionToken.newInstance()
        var ignoreChange = false
        var pending: Runnable? = null

        fun selectPlace(placeId: String, text: String) {
            suggestions.removeAllViews()
            ignoreChange = true
            input.setText(text)
            ignoreChange = false
            val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(input.windowToken, 0)

            val request = FetchPlaceRequest.builder(
                placeId,
                listOf(Place.Field.ID, Place.Field.NAME, Place.Field.LAT_LNG)
            ).setSessionToken(token).build()

            placesClient.fetchPlace(request)
                .addOnSuccessListener { response ->
                    val place = response.place
                    place.latLng?.let { onPlaceSelected(it, place.name ?: text, isOrigin) }
                    token = AutocompleteSessionToken.newInstance()
                }
                .addOnFailureListener { e ->
                    Log.e("PLACES_ERR", "fetchPlace: ${e.message}")
                    Toast.makeText(activity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }

        fun search(query: String) {
            val request = FindAutocompletePredictionsRequest.builder()
                .setQuery(query)
                .setSessionToken(token)
                .build()
            placesClient.findAutocompletePredictions(request)
                .addOnSuccessListener { response ->
                    suggestions.removeAllViews()
                    response.autocompletePredictions.take(5).forEach { p ->
                        val item = TextView(activity).apply {
                            text = p.getFullText(null)
                            textSize = 15f
                            setPadding(dp(8), dp(10), dp(8), dp(10))
                            setBackgroundColor(0xFFF5F5F5.toInt())
                            setOnClickListener {
                                selectPlace(p.placeId, p.getPrimaryText(null).toString())
                            }
                        }
                        suggestions.addView(item)
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("PLACES_ERR", "autocomplete: ${e.message}")
                    Toast.makeText(activity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (ignoreChange) return
                pending?.let { handler.removeCallbacks(it) }
                val query = s?.toString()?.trim().orEmpty()
                if (query.length < 3) {
                    suggestions.removeAllViews()
                    return
                }
                pending = Runnable { search(query) }
                handler.postDelayed(pending!!, 300)
            }
        })
    }
}