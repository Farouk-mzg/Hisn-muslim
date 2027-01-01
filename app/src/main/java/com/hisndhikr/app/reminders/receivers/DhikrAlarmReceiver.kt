package com.hisndhikr.app.reminders.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hisndhikr.app.overlay.service.DhikrOverlayService
import com.hisndhikr.app.permissions.PermissionHelper

/**
 * Backup trigger for periodic dhikr ticks, used to revive a killed service.
 * The on-time trigger is the Handler inside [DhikrOverlayService].
 */
class DhikrAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_ALARM_TICK) return
        if (!PermissionHelper.canDrawOverlays(context)) return
        // Android 12+ can refuse a background service start; never crash the app for it.
        runCatching { DhikrOverlayService.notifyAlarmTick(context) }
    }

    companion object {
        const val ACTION_ALARM_TICK = "com.hisndhikr.app.action.ALARM_TICK"
    }
}
