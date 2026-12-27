package com.example.rutamovil.ui.helpers

import android.content.Context
import android.widget.Toast

object ToastHelper {
    fun show(context: Context, message: String, duration: Int = Toast.LENGTH_SHORT) {
        Toast.makeText(context, message, duration).show()
    }
}