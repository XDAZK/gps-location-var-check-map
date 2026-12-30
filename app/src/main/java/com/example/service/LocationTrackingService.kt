package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.LocPingApplication
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocationTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var trackingJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val appContainer by lazy { (application as LocPingApplication).container }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resume = TrackingResume(this)
        val fromBoot = intent?.getBooleanExtra(EXTRA_BOOT, false) == true
        if (fromBoot && (!resume.enabled || resume.stopped || !resume.hasPermission())) {
            resume.record("Đã hủy tự chạy do quyền hoặc trạng thái thay đổi.")
            if (trackingJob == null) stopSelf(startId)
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP || (intent?.action != ACTION_START && resume.stopped)) {
            resume.setStopped(true)
            stopTracking()
            return START_NOT_STICKY
        }
        if (!ensureForeground(fromBoot)) return START_NOT_STICKY
        if (fromBoot) resume.record("Đã khởi chạy dịch vụ GPS. Xem Nhật ký để kiểm tra kết quả gửi.")
        resume.setStopped(false)
        when (intent?.action) {
            ACTION_SEND_NOW -> {
                serviceScope.launch {
                    runPingWithWakeLock("Thủ công (Thông báo)")
                    updateNotificationFromState()
                }
                if (trackingJob == null || trackingJob?.isActive != true) {
                    startTrackingLoop()
                }
                return START_STICKY
            }

            else -> {
                if (trackingJob == null || trackingJob?.isActive != true) {
                    startTrackingLoop()
                }
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        trackingJob?.cancel()
        releaseWakeLock()
        TrackingStateManager.setRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureForeground(fromBoot: Boolean): Boolean {
        val notification = buildNotification(
            contentText = "Đang chuẩn bị gửi vị trí...",
        )
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            return true
        } catch (e: RuntimeException) {
            if (fromBoot) TrackingResume(this).record("Không thể chạy GPS: ${e.javaClass.simpleName}")
            android.util.Log.w("LocationTracking", "Foreground start failed", e)
            stopTracking()
            return false
        }
    }

    private fun startTrackingLoop() {
        trackingJob?.cancel()
        trackingJob = serviceScope.launch {
            val initialConfig = appContainer.configPreferences.getConfigOnce()
            TrackingStateManager.setRunning(true, initialConfig.intervalMinutes)

            // Send immediately on start so the user gets immediate confirmation
            runPingWithWakeLock("Tự động (Mỗi ${initialConfig.intervalMinutes} phút)")

            while (isActive) {
                val config = appContainer.configPreferences.getConfigOnce()
                val intervalMinutes = config.intervalMinutes.coerceIn(1, 180)
                val intervalMillis = intervalMinutes * 60_000L

                val nextElapsed = SystemClock.elapsedRealtime() + intervalMillis
                val nextWall = System.currentTimeMillis() + intervalMillis
                TrackingStateManager.setNextTrigger(nextElapsed, nextWall, intervalMinutes)
                updateNotificationFromState()

                // Sleep in short chunks so interval changes apply quickly and cancellation is instant
                while (isActive) {
                    val remaining = nextElapsed - SystemClock.elapsedRealtime()
                    if (remaining <= 0L) break
                    delay(minOf(remaining, 15_000L))
                }

                if (!isActive) break
                val sendConfig = appContainer.configPreferences.getConfigOnce()
                runPingWithWakeLock("Tự động (Mỗi ${sendConfig.intervalMinutes} phút)")
            }
        }
    }

    private suspend fun runPingWithWakeLock(modeLabel: String) {
        acquireWakeLock(25_000L)
        try {
            updateNotification(contentText = getString(R.string.status_sending))
            appContainer.locationReporter.sendOnce(modeLabel)
        } finally {
            releaseWakeLock()
            updateNotificationFromState()
        }
    }

    private fun stopTracking() {
        trackingJob?.cancel()
        trackingJob = null
        TrackingStateManager.setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock(timeoutMs: Long) {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LocPing::PingWakeLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire(timeoutMs)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun updateNotificationFromState() {
        val runtime = TrackingStateManager.state.value
        val nextTimeText = if (runtime.nextTriggerWallMillis > 0L) {
            val formatted = SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(Date(runtime.nextTriggerWallMillis))
            "Gửi tiếp: $formatted (${runtime.intervalMinutes}p/lần)"
        } else {
            "Chu kỳ: mỗi ${runtime.intervalMinutes} phút"
        }
        val statusSuffix = when (runtime.lastSuccess) {
            true -> " • Lần cuối: OK"
            false -> " • Lần cuối: Lỗi"
            null -> ""
        }
        updateNotification(nextTimeText + statusSuffix)
    }

    private fun updateNotification(contentText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(contentText))
    }

    private fun buildNotification(contentText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val sendNowIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LocationTrackingService::class.java).apply { action = ACTION_SEND_NOW },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, LocationTrackingService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_location)
            .setContentTitle(getString(R.string.notification_title_running))
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                R.drawable.ic_stat_location,
                getString(R.string.notification_action_send_now),
                sendNowIntent,
            )
            .addAction(
                0,
                getString(R.string.notification_action_stop),
                stopIntent,
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "location_tracking_channel"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.example.action.START_TRACKING"
        const val ACTION_STOP = "com.example.action.STOP_TRACKING"
        const val ACTION_SEND_NOW = "com.example.action.SEND_NOW"

        private const val EXTRA_BOOT = "from_boot"

        fun start(context: Context, fromBoot: Boolean = false) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_BOOT, fromBoot)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
