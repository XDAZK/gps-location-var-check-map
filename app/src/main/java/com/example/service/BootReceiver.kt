package com.example.service

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val resume = TrackingResume(context)
        if (!resume.enabled || resume.stopped || !resume.hasPermission()) return

        try {
            LocationTrackingService.start(context)
        } catch (e: RuntimeException) {
            Log.w("BootReceiver", "Cannot resume location service", e)
        }
    }
}

// Keep both flags local to this installation, even after a backup restore.
class TrackingResume(private val context: Context) {
    private val disabled = File(context.noBackupFilesDir, "boot_disabled")
    private val stopMarker = File(context.noBackupFilesDir, "tracking_stopped")

    val enabled get() = !disabled.exists()
    val stopped get() = stopMarker.exists()

    fun setEnabled(value: Boolean) = update(disabled, !value)
    fun setStopped(value: Boolean) = update(stopMarker, value)

    private fun update(file: File, value: Boolean): Boolean = try {
        if (value) file.createNewFile() else file.delete()
        file.exists() == value
    } catch (e: IOException) {
        Log.w("TrackingResume", "Cannot save tracking state", e)
        false
    }

    fun hasPermission(): Boolean {
        fun granted(permission: String) =
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        return (granted(Manifest.permission.ACCESS_FINE_LOCATION) ||
            granted(Manifest.permission.ACCESS_COARSE_LOCATION)) &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
    }
}
