package com.example.rutamovil.ui.helpers

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.rutamovil.R

class PermissionHelper(private val activity: Activity) {

    fun checkLocationPermission(
        requestCode: Int,
        onGranted: () -> Unit
    ) {
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), requestCode)
        } else {
            onGranted()
        }
    }

    fun checkNotificationPermission(
        requestCode: Int,
        onGranted: () -> Unit
    ) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), requestCode)
                return
            }
        }
        onGranted()
    }

    fun handlePermissionResult(
        requestCode: Int,
        grantResults: IntArray,
        locationRequestCode: Int,
        notificationRequestCode: Int,
        onLocationGranted: () -> Unit,
        onNotificationGranted: () -> Unit
    ) {
        when (requestCode) {
            locationRequestCode -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    onLocationGranted()
                } else {
                    Toast.makeText(activity, activity.getString(R.string.permiso_ubicacion_denegado), Toast.LENGTH_SHORT).show()
                }
            }
            notificationRequestCode -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    onNotificationGranted()
                } else {
                    Toast.makeText(activity, activity.getString(R.string.sin_permiso_recordatorios), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}