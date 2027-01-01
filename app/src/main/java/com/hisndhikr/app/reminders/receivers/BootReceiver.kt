package com.hisndhikr.app.reminders.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hisndhikr.app.HisnDhikrApp
import com.hisndhikr.app.reminders.scheduler.DhikrReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Restarts reminders after a reboot or update, only if the user had left them on. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext as HisnDhikrApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                if (app.preferencesRepository.settingsFlow.first().remindersEnabled) {
                    runCatching { DhikrReminderScheduler.startReminders(app) }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
