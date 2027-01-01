package com.hisndhikr.app.reminders.receivers

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.hisndhikr.app.HisnDhikrApp
import com.hisndhikr.app.MainActivity
import com.hisndhikr.app.R
import com.hisndhikr.app.data.yawmiyati.YawmiyatiCatalog
import com.hisndhikr.app.data.yawmiyati.YawmiyatiLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Yawmiyati evening reminder, as in the original app: at the configured
 * time (default 21:00) it notifies only if today's items are incomplete,
 * then reschedules for the next day. Also reschedules on boot / timezone
 * change / app update.
 */
class YawmiyatiReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as HisnDhikrApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                if (intent?.action == ACTION_REMIND) {
                    maybeNotify(app)
                }
                YawmiyatiReminderScheduler.schedule(app)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun maybeNotify(app: HisnDhikrApp) {
        val data = app.yawmiyatiRepository.data()
        if (!data.reminderEnabled) return
        val items = YawmiyatiCatalog.allItems(data.customItems)
        val todayKey = YawmiyatiLogic.dateKey(LocalDate.now())
        val (answered, total) = YawmiyatiLogic.progress(data.days[todayKey].orEmpty(), items)
        if (total == 0 || answered >= total) return

        val manager = app.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "تذكير المساء",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        val openApp = PendingIntent.getActivity(
            app,
            0,
            Intent(app, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_crescent)
            .setContentTitle("يومياتي")
            .setContentText("مازال ${total - answered} خانات فارغين، عمّرهم قبل ما ترقد")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    companion object {
        const val ACTION_REMIND = "com.hisndhikr.app.action.YAWMIYATI_REMIND"
        const val CHANNEL_ID = "yawmiyati_evening"
        const val NOTIFICATION_ID = 2001
    }
}

object YawmiyatiReminderScheduler {

    private const val REQUEST_CODE = 3072

    suspend fun schedule(context: Context) {
        val app = context.applicationContext as HisnDhikrApp
        val data = app.yawmiyatiRepository.data()
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = pendingIntent(context)
        if (!data.reminderEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val time = runCatching { LocalTime.parse(data.reminderTime) }
            .getOrElse { LocalTime.of(21, 0) }
        var trigger = LocalDate.now().atTime(time)
        if (!trigger.isAfter(java.time.LocalDateTime.now())) {
            trigger = trigger.plusDays(1)
        }
        val triggerMillis = trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerMillis,
            pendingIntent
        )
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, YawmiyatiReminderReceiver::class.java).apply {
            action = YawmiyatiReminderReceiver.ACTION_REMIND
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
