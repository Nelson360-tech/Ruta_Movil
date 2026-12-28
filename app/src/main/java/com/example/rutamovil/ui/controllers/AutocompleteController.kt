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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

class AutocompleteController(
    private val activity: FragmentActivity,
    private val fragmentManager: FragmentManager,
    private val onPlaceSelected: (LatLng, String, Boolean) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private val client = OkHttpClient()
    private val scope = CoroutineScope(Dispatchers.Main)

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

        var ignoreChange = false
        var pending: Runnable? = null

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
            android.util.Log.e("PHOTON", "Buscando: $query")

            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://photon.komoot.io/api/?q=$encoded&limit=5"
            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "RutaMovil/1.0 (contacto@rutamovil.com)")
                .build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return emptyList()

            android.util.Log.e("PHOTON", "HTTP ${response.code} - body: ${body.take(300)}")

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

            android.util.Log.e("PHOTON", "Resultados: ${out.size}")
            out
        } catch (e: Exception) {
            android.util.Log.e("PHOTON", "Error: ${e.message}")
            emptyList()
        }
    }

}