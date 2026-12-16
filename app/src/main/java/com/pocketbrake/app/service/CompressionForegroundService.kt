package com.pocketbrake.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.pocketbrake.app.MainActivity
import com.pocketbrake.app.R
import com.pocketbrake.app.data.AppBugLogger
import com.pocketbrake.app.engine.CompressionCoordinator
import com.pocketbrake.app.model.CompressionProgress
import com.pocketbrake.app.model.CompressionState
import com.pocketbrake.app.model.OutputMode
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class CompressionForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var largeIconBitmap: Bitmap? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        largeIconBitmap = runCatching {
            val decoded = BitmapFactory.decodeResource(resources, R.drawable.ic_minab_bird)
            decoded?.let { Bitmap.createScaledBitmap(it, 128, 128, true) }
        }.getOrNull()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            CompressionCoordinator.cancel()
            runCatching { stopSelfSafely() }
            return START_NOT_STICKY
        }

        acquireWakeLock()
        val started = startInForeground(buildNotification(CompressionCoordinator.progress.value))
        if (!started) {
            releaseWakeLock()
            stopSelf()
            return START_NOT_STICKY
        }

        if (observerJob == null) {
            observerJob = serviceScope.launch {
                CompressionCoordinator.progress.collectLatest { prog ->
                    when (prog.state) {
                        CompressionState.RUNNING, CompressionState.PROBING -> {
                            runCatching {
                                val mgr = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                                mgr.notify(NOTIF_ID, buildNotification(prog))
                            }
                        }
                        CompressionState.COMPLETED,
                        CompressionState.CANCELLED,
                        CompressionState.FAILED -> {
                            stopSelfSafely()
                        }
                        CompressionState.IDLE -> Unit
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        AppBugLogger.logWarn(
            category = "FGS",
            title = "Foreground service timed out (type=$fgsType)",
            details = "Stopping foreground service cleanly per Android 15+ quota policy; startId=$startId"
        )
        stopSelfSafely()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        releaseWakeLock()
        runCatching { largeIconBitmap?.recycle() }
        largeIconBitmap = null
        super.onDestroy()
    }

    private fun startInForeground(notification: Notification): Boolean {
        return try {
            // Bypass AndroidX ServiceCompat$Api34Impl, which zeroes out API 35+
            // FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING to 0 ("type none").
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM ->
                    startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                    startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                else ->
                    startForeground(NOTIF_ID, notification)
            }
            true
        } catch (t: Throwable) {
            AppBugLogger.logWarn(
                category = "FGS",
                title = "startForeground failed on API ${Build.VERSION.SDK_INT}",
                details = "${t.javaClass.simpleName}: ${t.message}"
            )
            false
        }
    }

    private fun stopSelfSafely() {
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val mgr = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            mgr.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(prog: CompressionProgress): Notification {
        val pct = (prog.progressFraction * 100f).toInt().coerceIn(0, 100)
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, CompressionForegroundService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPending = PendingIntent.getService(
            this,
            1,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val filePart = if (prog.currentFileName.isNotBlank()) {
            prog.currentFileName
        } else {
            "Minab Video Compressor"
        }
        val countPart = if (prog.totalCount > 1) " (${prog.currentIndex + 1}/${prog.totalCount})" else ""
        val title = "$filePart$countPart • $pct%"

        val subText = if (prog.outputMode != OutputMode.COMPRESS_VIDEO) {
            "Minab Studio · ${prog.outputContainerLabel}"
        } else {
            val resSpan = listOf(prog.sourceResolutionBadge, prog.targetResolutionLabel)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" → ")
            if (resSpan.isNotBlank()) "$resSpan · ${prog.activeCodec.label}" else "HandBrake · ${prog.activeCodec.label}"
        }

        val text = if (pct == 0 && prog.currentFps < 1f) {
            "Preparing compression..."
        } else {
            val sizeSpan = if (prog.sourceMb > 0.05f && prog.estimatedOutputMb > 0.05f) {
                String.format(Locale.US, "%.1f MB → ~%.1f MB", prog.sourceMb, prog.estimatedOutputMb)
            } else if (prog.writtenMb > 0.05f) {
                String.format(Locale.US, "%.1f MB written", prog.writtenMb)
            } else {
                "Encoding"
            }
            val fpsPart = if (prog.currentFps >= 1f) "${prog.currentFps.toInt()} fps" else ""
            val etaPart = if (prog.etaSeconds > 0 && pct < 99) "ETA ${formatCompactEta(prog.etaSeconds)}" else ""
            listOf(sizeSpan, fpsPart, etaPart).filter { it.isNotBlank() }.joinToString(" · ")
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_minab_bird)
            .apply { largeIconBitmap?.let { setLargeIcon(it) } }
            .setColor(0xFFB68328.toInt())
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setSubText(subText)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct, pct == 0)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPending)
            .build()
    }

    private fun formatCompactEta(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return if (m > 0) "${m}m ${s}s" else "${s}s"
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MinabVideoCompressor::EncodeLock").apply {
            acquire(60 * 60 * 1000L) // 60 min safety timeout
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    companion object {
        private const val CHANNEL_ID = "minab_compress_channel"
        private const val NOTIF_ID = 31301
        private const val ACTION_CANCEL = "com.minab.videocompressor.ACTION_CANCEL"

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, CompressionForegroundService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }.onFailure { t ->
                AppBugLogger.logWarn(
                    category = "FGS",
                    title = "Could not start foreground service on API ${Build.VERSION.SDK_INT}",
                    details = "${t.javaClass.simpleName}: ${t.message}"
                )
            }
        }
    }
}
