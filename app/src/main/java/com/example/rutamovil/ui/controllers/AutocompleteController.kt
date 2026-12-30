package com.example.rutamovil.ui.controllers

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import com.example.rutamovil.R

class AutocompleteController(
    private val activity: FragmentActivity,
    private val fragmentManager: FragmentManager,
    private val onPlaceSelected: (LatLng, String, Boolean) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private val client = OkHttpClient()
    private val scope = CoroutineScope(Dispatchers.Main)

    private val TEXTO_MI_UBICACION = "📍 Mi ubicación"

    // Escribe texto en el campo de origen sin disparar la búsqueda
    private var escribirOrigen: ((String) -> Unit)? = null

    // true = el origen es la ubicación GPS; false = lo eligió el usuario a mano
    var modoMiUbicacion = true
        private set

    // MainActivity la actualiza cada vez que llega el GPS
    var ubicacionActual: LatLng? = null
        set(value) {
            field = value
            if (modoMiUbicacion && value != null) {
                escribirOrigen?.invoke(TEXTO_MI_UBICACION)
            }
        }

    private fun dp(value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()

    fun usarMiUbicacion() {
        modoMiUbicacion = true
        escribirOrigen?.invoke(TEXTO_MI_UBICACION)
        val ubicacion = ubicacionActual
        if (ubicacion != null) {
            onPlaceSelected(ubicacion, "Mi ubicación", true)
        } else {
            Toast.makeText(activity, activity.getString(R.string.obteniendo_ubicacion), Toast.LENGTH_SHORT).show()
        }
    }

    fun setup(frameLayoutId: Int, isOrigin: Boolean) {
        val container = activity.findViewById<FrameLayout>(frameLayoutId)
        container.removeAllViews()

        val root = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val input = EditText(activity).apply {
            hint = if (isOrigin) "Origen" else "Buscar un lugar"
            setSingleLine(true)
            setSelectAllOnFocus(true)
        }
        val suggestions = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(
            input,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )

        if (isOrigin) {
            val botonUbicacion = TextView(activity).apply {
                text = "📍"
                textSize = 22f
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener { usarMiUbicacion() }
            }
            row.addView(botonUbicacion)
        }

        root.addView(row)
        root.addView(suggestions)
        container.addView(
            root,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        var ignoreChange = false
        var pending: Runnable? = null

        if (isOrigin) {
            escribirOrigen = { texto ->
                ignoreChange = true
                input.setText(texto)
                ignoreChange = false
                suggestions.removeAllViews()
            }
            // Si el GPS ya llegó antes de montar el campo
            if (ubicacionActual != null && modoMiUbicacion) {
                escribirOrigen?.invoke(TEXTO_MI_UBICACION)
            }
        }

        fun search(query: String) {
            scope.launch {
                val results = withContext(Dispatchers.IO) { photonSearch(query) }
                suggestions.removeAllViews()
                results.take(5).forEach { r ->
                    val item = TextView(activity).apply {
                        text = r.displayName
                        textSize = 15f
                        setPadding(dp(8), dp(10), dp(8), dp(10))
                        setBackgroundColor(0xFFF5F5F5.toInt())
                        setOnClickListener {
                            ignoreChange = true
                            input.setText(r.displayName)
                            ignoreChange = false
                            suggestions.removeAllViews()
                            val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                            imm.hideSoftInputFromWindow(input.windowToken, 0)
                            if (isOrigin) modoMiUbicacion = false
                            onPlaceSelected(r.latLng, r.displayName, isOrigin)
                        }
                    }
                    suggestions.addView(item)
                }
            }
        }

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (ignoreChange) return
                if (isOrigin) modoMiUbicacion = false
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

    private data class PhotonResult(val displayName: String, val latLng: LatLng)

    private fun photonSearch(query: String): List<PhotonResult> {
        return try {
            Log.e("PHOTON", "Buscando: $query")

            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://photon.komoot.io/api/?q=$encoded&limit=5"
            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "RutaMovil/1.0 (contacto@rutamovil.com)")
                .build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return emptyList()

            Log.e("PHOTON", "HTTP ${response.code} - body: ${body.take(300)}")

            val json = JSONObject(body)
            val features = json.optJSONArray("features") ?: return emptyList()
            val out = mutableListOf<PhotonResult>()
            for (i in 0 until features.length()) {
                val f = features.getJSONObject(i)
                val props = f.optJSONObject("properties")
                val geom = f.optJSONObject("geometry")
                val coords = geom?.optJSONArray("coordinates")
                val lon = coords?.optDouble(0, 0.0) ?: 0.0
                val lat = coords?.optDouble(1, 0.0) ?: 0.0
                val name = props?.optString("name", "") ?: ""
                val street = props?.optString("street", "") ?: ""
                val city = props?.optString("city", "") ?: ""
                val display = listOf(name, street, city).filter { it.isNotBlank() }.joinToString(", ")
                    .ifBlank { name }
                if (display.isNotBlank()) {
                    out.add(PhotonResult(display, LatLng(lat, lon)))
                }
            }

            Log.e("PHOTON", "Resultados: ${out.size}")
            out
        } catch (e: Exception) {
            Log.e("PHOTON", "Error: ${e.message}")
            emptyList()
        }
    }
}