package com.example.service

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val resume = TrackingResume(context)
        when {
            !resume.enabled -> return resume.record("Đã tắt tự chạy.")
            resume.stopped -> return resume.record("Bạn đã dừng dịch vụ sau khi máy khởi động.")
            !resume.hasPermission() -> return resume.record("Thiếu quyền vị trí nền khi máy khởi động.")
        }
        resume.record("Đã nhận sự kiện khởi động, đang yêu cầu chạy GPS.")

        try {
            LocationTrackingService.start(context, fromBoot = true)
        } catch (e: RuntimeException) {
            resume.record("Android từ chối khởi chạy: ${e.javaClass.simpleName}")
            Log.w("BootReceiver", "Cannot resume location service", e)
        }
    }
}

// Keep both flags local to this installation, even after a backup restore.
class TrackingResume(private val context: Context) {
    private val disabled = File(context.noBackupFilesDir, "boot_disabled")
    private val stopMarker = File(context.noBackupFilesDir, "tracking_stopped")

    val enabled get() = !disabled.exists()
    private val boot get() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    private val report = File(context.noBackupFilesDir, "boot_result")
    val stopped get() = read(stopMarker) == boot.toString()

    private fun read(file: File): String? = try {
        if (file.exists()) file.readText() else null
    } catch (_: IOException) {
        null
    }

    fun status(): String = read(report)?.takeIf { it.startsWith("$boot|") }?.substringAfter("|")
        ?: "Chưa ghi nhận sự kiện khởi động trong phiên máy này."

    fun record(message: String) {
        try {
            report.writeText("$boot|$message")
        } catch (e: IOException) {
            Log.w("BootReceiver", "Cannot save boot status", e)
        }
    }

    fun setEnabled(value: Boolean) = update(disabled, !value)
    fun setStopped(value: Boolean) {
        try {
            if (value) stopMarker.writeText(boot.toString()) else stopMarker.delete()
        } catch (e: IOException) {
            Log.w("TrackingResume", "Cannot save stop state", e)
        }
    }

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
