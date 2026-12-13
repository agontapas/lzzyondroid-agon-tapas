package com.clarity.wellbeing.system

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.clarity.wellbeing.MainActivity
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.LocaleHelper
import com.clarity.wellbeing.data.local.PrefsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class FocusForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_FOCUS) {
            stopSelf()
            return START_NOT_STICKY
        }

        ensureHighPriorityChannel()

        val prefs = PrefsManager(this)
        val remainingMs = (prefs.focusEndTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val notification = buildFocusNotification(formatRemaining(remainingMs))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startCountdownUpdater()
        return START_STICKY
    }

    private fun startCountdownUpdater() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            val prefs = PrefsManager(this@FocusForegroundService)
            val manager = getSystemService(NotificationManager::class.java)
            while (true) {
                if (!prefs.focusSessionActive) {
                    stopSelf()
                    break
                }
                val remaining = (prefs.focusEndTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    prefs.focusSessionActive = false
                    postFocusCompleteNotification(this@FocusForegroundService)
                    stopSelf()
                    break
                }
                manager?.notify(NOTIFICATION_ID, buildFocusNotification(formatRemaining(remaining)))
                delay(15_000L)
            }
        }
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun formatRemaining(remainingMs: Long): String {
        val totalSeconds = (remainingMs / 1000L).coerceAtLeast(0L)
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    private fun ensureHighPriorityChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.focus_notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.focus_notif_channel_desc)
                setShowBadge(true)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildFocusNotification(remainingLabel: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.focus_notif_title))
            .setContentText(getString(R.string.focus_notif_body_fmt, remainingLabel))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "agon_tapas_focus_channel"
        const val ALERTS_CHANNEL_ID = "agon_tapas_alerts_channel"
        const val NOTIFICATION_ID = 4102
        const val ALERT_FOCUS_COMPLETE_ID = 4103
        const val ALERT_USAGE_WARNING_ID = 4104
        const val ALERT_STREAK_DECAY_ID = 4105
        const val ACTION_START_FOCUS = "com.agontapas.app.action.START_FOCUS"
        const val ACTION_STOP_FOCUS = "com.agontapas.app.action.STOP_FOCUS"

        fun start(context: Context) {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_START_FOCUS
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FocusForegroundService::class.java))
        }

        fun postFocusCompleteNotification(context: Context) {
            postWellbeingAlert(
                context = context,
                notificationId = ALERT_FOCUS_COMPLETE_ID,
                title = context.getString(R.string.focus_complete_title),
                body = context.getString(R.string.focus_complete_body)
            )
        }

        fun postWellbeingAlert(
            context: Context,
            notificationId: Int,
            title: String,
            body: String
        ) {
            val prefs = PrefsManager(context)
            if (!prefs.notificationsEnabled) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }

            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val alertsChannel = NotificationChannel(
                    ALERTS_CHANNEL_ID,
                    context.getString(R.string.focus_alerts_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.focus_alerts_channel_desc)
                    setShowBadge(true)
                    enableVibration(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(alertsChannel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, ALERTS_CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentIntent(contentPendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build()

            manager.notify(notificationId, notification)
        }
    }
}
