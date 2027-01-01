package com.hisndhikr.app.reminders.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.hisndhikr.app.overlay.service.DhikrOverlayService
import com.hisndhikr.app.permissions.PermissionHelper
import com.hisndhikr.app.reminders.receivers.DhikrAlarmReceiver

object DhikrReminderScheduler {

    private const val ALARM_REQUEST_CODE = 2048

    fun startReminders(context: Context): Boolean {
        if (!PermissionHelper.canDrawOverlays(context)) return false
        DhikrOverlayService.start(context)
        return true
    }

    fun stopReminders(context: Context) {
        cancelAlarm(context)
        DhikrOverlayService.stop(context)
    }

    fun refreshSchedule(context: Context) {
        if (DhikrOverlayService.isRunning.value && PermissionHelper.canDrawOverlays(context)) {
            DhikrOverlayService.refreshSchedule(context)
        }
    }

    /**
     * Independent test trigger: displays one floating card immediately
     * without starting or altering the periodic reminder cycle.
     */
    fun triggerImmediatePreview(context: Context): Boolean {
        if (!PermissionHelper.canDrawOverlays(context)) return false
        DhikrOverlayService.previewOnce(context)
        return true
    }

    fun scheduleNextAlarm(context: Context, intervalMinutes: Int): Long {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intervalMs = intervalMinutes.coerceAtLeast(1) * 60_000L
        val triggerElapsed = SystemClock.elapsedRealtime() + intervalMs
        val triggerWallMillis = System.currentTimeMillis() + intervalMs
        val pendingIntent = buildAlarmPendingIntent(context)

        alarmManager.cancel(pendingIntent)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        try {
            if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerElapsed,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerElapsed,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call.
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerElapsed,
                pendingIntent
            )
        }
        return triggerWallMillis
    }

    fun cancelAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildAlarmPendingIntent(context))
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DhikrAlarmReceiver::class.java).apply {
            action = DhikrAlarmReceiver.ACTION_ALARM_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
