package com.hisndhikr.app.overlay.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.hisndhikr.app.HisnDhikrApp
import com.hisndhikr.app.MainActivity
import com.hisndhikr.app.R
import com.hisndhikr.app.core.utilities.ReminderClock
import com.hisndhikr.app.core.utilities.TimeUtils
import com.hisndhikr.app.overlay.manager.CardDismissReason
import com.hisndhikr.app.overlay.manager.DhikrOverlayManager
import com.hisndhikr.app.permissions.PermissionHelper
import com.hisndhikr.app.reminders.scheduler.DhikrReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground service hosting the floating Islamic dhikr overlay.
 *
 * Key architectural fixes:
 * - While the process is alive, a main-thread Handler fires each reminder on time. Cards are
 *   only shown while the screen is on, so Doze does not affect this timer.
 * - AlarmManager is only a backup in case the system kills the process. Its delivery is
 *   inexact and may be heavily delayed, so it must never be the primary timer.
 * - Dismissing a card NEVER cancels the next scheduled alarm.
 * - Test preview (`ACTION_PREVIEW`) is completely isolated from the periodic cycle.
 * - Stopping the service cancels AlarmManager, releases the overlay, and commits
 *   `remindersEnabled = false` before `stopSelf()`.
 */
class DhikrOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var overlayManager: DhikrOverlayManager

    private val handler = Handler(Looper.getMainLooper())
    private val clock = ReminderClock()
    private val tickRunnable = Runnable { onTick() }

    /** The Handler clock pauses in deep sleep, so re-arm whenever the screen comes back. */
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!_isRunning.value || clock.dueAt == null) return
            // An overdue card waits a moment so it does not collide with the unlock animation.
            armTimer(minimumDelayMs = 2_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        overlayManager = DhikrOverlayManager(applicationContext)
        createNotificationChannel()
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        when (action) {
            ACTION_STOP -> {
                stopServiceCleanly()
                return START_NOT_STICKY
            }

            ACTION_PREVIEW -> {
                if (!PermissionHelper.canDrawOverlays(this)) {
                    if (!_isRunning.value) stopSelf()
                    return START_NOT_STICKY
                }
                ensureForeground(isPreviewOnly = !_isRunning.value)
                serviceScope.launch {
                    showPreviewCardOnce()
                }
                return if (_isRunning.value) START_STICKY else START_NOT_STICKY
            }

            ACTION_ALARM_TICK -> {
                if (!PermissionHelper.canDrawOverlays(this)) {
                    stopServiceCleanly()
                    return START_NOT_STICKY
                }
                ensureForeground(isPreviewOnly = false)
                _isRunning.value = true
                onTick()
                return START_STICKY
            }

            ACTION_REFRESH_SCHEDULE -> {
                if (!_isRunning.value) return START_NOT_STICKY
                if (!PermissionHelper.canDrawOverlays(this)) {
                    stopServiceCleanly()
                    return START_NOT_STICKY
                }
                ensureForeground(isPreviewOnly = false)
                serviceScope.launch {
                    val app = application as HisnDhikrApp
                    val settings = app.preferencesRepository.settingsFlow.first()
                    if (settings.remindersEnabled) {
                        scheduleNext(settings.intervalMinutes)
                    }
                }
                return START_STICKY
            }

            else -> { // ACTION_START
                if (!PermissionHelper.canDrawOverlays(this)) {
                    stopServiceCleanly()
                    return START_NOT_STICKY
                }
                ensureForeground(isPreviewOnly = false)
                _isRunning.value = true
                // A null intent means Android restarted the service after killing it.
                val restartedBySystem = intent == null
                serviceScope.launch {
                    val app = application as HisnDhikrApp
                    if (restartedBySystem) {
                        if (!app.preferencesRepository.settingsFlow.first().remindersEnabled) {
                            stopServiceCleanly()
                            return@launch
                        }
                    } else {
                        app.preferencesRepository.setRemindersEnabled(true)
                    }
                    val settings = app.preferencesRepository.settingsFlow.first()
                    scheduleNext(settings.intervalMinutes)
                }
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        unregisterReceiver(screenReceiver)
        overlayManager.release()
        _isRunning.value = false
        _nextTriggerAtMillis.value = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /** Called by both the in-process timer and the backup alarm; only one of them wins. */
    private fun onTick() {
        if (!_isRunning.value) return
        val now = SystemClock.elapsedRealtime()
        if (!clock.isDue(now)) {
            armTimer()
            return
        }

        // Screen off or locked: keep the reminder pending until the user is back.
        val power = getSystemService(PowerManager::class.java)
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (clock.dueAt != null && (!power.isInteractive || keyguard.isKeyguardLocked)) {
            handler.removeCallbacks(tickRunnable)
            // Keep a backup alarm alive in case the process is killed while the screen is off.
            DhikrReminderScheduler.scheduleNextAlarm(this, 10)
            return
        }

        // A test card is still on screen: try again shortly instead of skipping a turn.
        if (overlayManager.isShowing) {
            handler.removeCallbacks(tickRunnable)
            handler.postDelayed(tickRunnable, 3_000L)
            return
        }

        // Claim this turn synchronously so a second trigger cannot show a duplicate.
        clock.scheduleNext(now, 1)
        serviceScope.launch { fireReminder() }
    }

    private suspend fun fireReminder() {
        val app = application as HisnDhikrApp
        val settings = app.preferencesRepository.settingsFlow.first()

        if (!settings.remindersEnabled || !PermissionHelper.canDrawOverlays(this)) {
            stopServiceCleanly()
            return
        }

        // Always schedule the next turn FIRST so nothing can break the periodic chain
        scheduleNext(settings.intervalMinutes)

        if (TimeUtils.isWithinQuietHours(
                enabled = settings.quietHoursEnabled,
                startHour = settings.quietStartHour,
                endHour = settings.quietEndHour
            )
        ) {
            return
        }

        if (!overlayManager.isShowing) {
            val content = app.dhikrSelector.nextCard(settings)
            overlayManager.show(content.dhikr, settings) { reason ->
                // Tap = read/validated; auto-expire untouched = not read.
                serviceScope.launch {
                    when (reason) {
                        CardDismissReason.TAP -> app.dhikrSelector.onCardTapped(content)
                        CardDismissReason.TIMEOUT -> app.dhikrSelector.onCardTimedOut(content)
                    }
                }
            }
        }
    }

    private fun armTimer(minimumDelayMs: Long = 0L) {
        handler.removeCallbacks(tickRunnable)
        val wait = clock.remaining(SystemClock.elapsedRealtime()).coerceAtLeast(minimumDelayMs)
        handler.postDelayed(tickRunnable, wait)
    }

    private suspend fun showPreviewCardOnce() {
        val app = application as HisnDhikrApp
        val settings = app.preferencesRepository.settingsFlow.first()
        val previewContent = app.dhikrSelector.previewCard()
        val started = overlayManager.show(
            dhikr = previewContent.dhikr,
            settings = settings,
            onDismissed = {
                // If periodic reminders are NOT running, clean up this temporary foreground service
                if (!_isRunning.value) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        )
        if (!started && !_isRunning.value) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun scheduleNext(intervalMinutes: Int) {
        clock.scheduleNext(SystemClock.elapsedRealtime(), intervalMinutes)
        armTimer()
        // Backup only: revives the cycle if the process is killed.
        _nextTriggerAtMillis.value = DhikrReminderScheduler.scheduleNextAlarm(this, intervalMinutes)
    }

    private fun ensureForeground(isPreviewOnly: Boolean) {
        val notification = buildNotification(isPreviewOnly)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(isPreviewOnly: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, DhikrOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val previewIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, DhikrOverlayService::class.java).apply { action = ACTION_PREVIEW },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isPreviewOnly) {
            "معاينة بطاقة حصن المسلم"
        } else {
            getString(R.string.notification_title)
        }
        val text = if (isPreviewOnly) {
            "اضغط على البطاقة لإخفائها"
        } else {
            getString(R.string.notification_text)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_crescent)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.notification_action_show_now), previewIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun stopServiceCleanly() {
        handler.removeCallbacks(tickRunnable)
        clock.clear()
        DhikrReminderScheduler.cancelAlarm(this)
        overlayManager.release()
        _isRunning.value = false
        _nextTriggerAtMillis.value = null
        val app = application as HisnDhikrApp
        serviceScope.launch {
            withContext(NonCancellable) {
                app.preferencesRepository.setRemindersEnabled(false)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    companion object {
        const val CHANNEL_ID = "hisn_dhikr_overlay_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.hisndhikr.app.action.START"
        const val ACTION_STOP = "com.hisndhikr.app.action.STOP"
        const val ACTION_PREVIEW = "com.hisndhikr.app.action.PREVIEW"
        const val ACTION_ALARM_TICK = "com.hisndhikr.app.action.ALARM_TICK"
        const val ACTION_REFRESH_SCHEDULE = "com.hisndhikr.app.action.REFRESH_SCHEDULE"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _nextTriggerAtMillis = MutableStateFlow<Long?>(null)
        val nextTriggerAtMillis: StateFlow<Long?> = _nextTriggerAtMillis.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, DhikrOverlayService::class.java).apply { action = ACTION_START }
            context.startForegroundService(intent)
        }

        fun previewOnce(context: Context) {
            val intent = Intent(context, DhikrOverlayService::class.java).apply { action = ACTION_PREVIEW }
            context.startForegroundService(intent)
        }

        fun notifyAlarmTick(context: Context) {
            val intent = Intent(context, DhikrOverlayService::class.java).apply { action = ACTION_ALARM_TICK }
            context.startForegroundService(intent)
        }

        fun refreshSchedule(context: Context) {
            val intent = Intent(context, DhikrOverlayService::class.java).apply { action = ACTION_REFRESH_SCHEDULE }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, DhikrOverlayService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }
}
