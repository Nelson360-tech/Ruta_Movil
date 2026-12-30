package com.example.rutamovil.ui.helpers

import android.app.AlertDialog
import android.content.Context
import android.widget.EditText
import android.widget.Toast
import com.example.rutamovil.data.database.RutaFavorita
import com.example.rutamovil.domain.usecase.favorites.SaveFavoriteUseCase
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.rutamovil.R

class FavoriteDialogHelper(
    private val context: Context,
    private val saveFavoriteUseCase: SaveFavoriteUseCase,
    private val scope: CoroutineScope
) {
    fun show(
        origin: LatLng,
        destination: LatLng,
        mode: String,
        onSuccess: (String) -> Unit
    ) {
        val editText = EditText(context).apply { hint = "Nombre de la ruta (ej: Casa-Trabajo)" }

        AlertDialog.Builder(context)
            .setTitle("Guardar ruta favorita")
            .setMessage("¿Qué nombre quieres darle?")
            .setView(editText)
            .setPositiveButton("Guardar") { _, _ ->
                val nombre = editText.text.toString()
                if (nombre.isEmpty()) {
                    Toast.makeText(context, context.getString(R.string.nombre_vacio), Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val ruta = RutaFavorita(
                    nombre = nombre,
                    origenNombre = "Origen",
                    origenLat = origin.latitude,
                    origenLng = origin.longitude,
                    destinoNombre = "Destino",
                    destinoLat = destination.latitude,
                    destinoLng = destination.longitude,
                    modoTransporte = mode
                )

                scope.launch(Dispatchers.IO) {
                    saveFavoriteUseCase(ruta)
                    withContext(Dispatchers.Main) {
                        onSuccess(nombre)
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}