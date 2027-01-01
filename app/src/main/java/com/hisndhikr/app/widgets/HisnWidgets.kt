package com.hisndhikr.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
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
import java.time.format.DateTimeFormatter

/**
 * Native home-screen widgets (RemoteViews, styled navy/gold/ivory like
 * the app): today progress, tappable prayers checklist, and a dhikr card.
 * They refresh on every yawmiyati change (see YawmiyatiRepository.save),
 * on the system update period, and after prayer taps.
 */
object HisnWidgets {

    private val providers = listOf(
        ProgressWidgetProvider::class.java,
        PrayersWidgetProvider::class.java,
        DhikrWidgetProvider::class.java
    )

    /** Ask every placed widget to redraw. Safe to call from anywhere. */
    fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        providers.forEach { provider ->
            val ids = manager.getAppWidgetIds(ComponentName(context, provider))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, provider).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    internal fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    internal fun runAsync(receiver: AppWidgetProvider, block: suspend () -> Unit) {
        val pending = receiver.goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                block()
            } finally {
                pending.finish()
            }
        }
    }
}

class ProgressWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext as HisnDhikrApp
        HisnWidgets.runAsync(this) {
            val data = app.yawmiyatiRepository.data()
            val today = LocalDate.now()
            val todayKey = YawmiyatiLogic.dateKey(today)
            val items = YawmiyatiCatalog.allItems(data.customItems)
            val day = data.days[todayKey].orEmpty()
            val (answered, total) = YawmiyatiLogic.progress(day, items)
            val score = YawmiyatiLogic.score(day, items)
            val streak = YawmiyatiLogic.streak(data.days, items, today)
            val masbaha = data.masbahaTotals[todayKey] ?: 0

            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.widget_progress)
                views.setTextViewText(
                    R.id.widget_progress_count,
                    "$answered / $total"
                )
                views.setProgressBar(
                    R.id.widget_progress_bar,
                    total.coerceAtLeast(1),
                    answered,
                    false
                )
                views.setTextViewText(
                    R.id.widget_progress_detail,
                    buildString {
                        append(score?.let { "التقييم: $it%" } ?: "مازال ما بديتش اليوم")
                        append(" · 🔥 $streak")
                        append(" · 📿 $masbaha")
                    }
                )
                views.setOnClickPendingIntent(
                    R.id.widget_progress_root,
                    HisnWidgets.openAppIntent(context)
                )
                manager.updateAppWidget(id, views)
            }
        }
    }
}

class PrayersWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_CYCLE_PRAYER) {
            val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY) ?: return
            val app = context.applicationContext as HisnDhikrApp
            HisnWidgets.runAsync(this) {
                val todayKey = YawmiyatiLogic.dateKey(LocalDate.now())
                val current = app.yawmiyatiRepository.data().days[todayKey]?.get(prayerKey)
                when (val next = WidgetLogic.nextPrayerValue(current)) {
                    null -> app.yawmiyatiRepository.clearAnswer(todayKey, prayerKey)
                    else -> app.yawmiyatiRepository.answer(
                        todayKey,
                        prayerKey,
                        next,
                        LocalTime.now().format(TIME_FORMAT)
                    )
                }
                // repository.save() already triggers a widget refresh.
            }
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext as HisnDhikrApp
        HisnWidgets.runAsync(this) {
            val data = app.yawmiyatiRepository.data()
            val todayKey = YawmiyatiLogic.dateKey(LocalDate.now())
            val day = data.days[todayKey].orEmpty()
            val rowIds = listOf(
                R.id.widget_prayer_fajr,
                R.id.widget_prayer_dhuhr,
                R.id.widget_prayer_asr,
                R.id.widget_prayer_maghrib,
                R.id.widget_prayer_isha
            )
            val stateIds = listOf(
                R.id.widget_prayer_fajr_state,
                R.id.widget_prayer_dhuhr_state,
                R.id.widget_prayer_asr_state,
                R.id.widget_prayer_maghrib_state,
                R.id.widget_prayer_isha_state
            )

            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.widget_prayers)
                YawmiyatiCatalog.prayers.forEachIndexed { index, prayer ->
                    views.setTextViewText(
                        stateIds[index],
                        WidgetLogic.prayerStateLabel(day[prayer.key])
                    )
                    val tapIntent = Intent(context, PrayersWidgetProvider::class.java).apply {
                        action = ACTION_CYCLE_PRAYER
                        putExtra(EXTRA_PRAYER_KEY, prayer.key)
                    }
                    views.setOnClickPendingIntent(
                        rowIds[index],
                        PendingIntent.getBroadcast(
                            context,
                            4000 + index,
                            tapIntent,
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                        )
                    )
                }
                views.setOnClickPendingIntent(
                    R.id.widget_prayers_title,
                    HisnWidgets.openAppIntent(context)
                )
                manager.updateAppWidget(id, views)
            }
        }
    }

    companion object {
        const val ACTION_CYCLE_PRAYER = "com.hisndhikr.app.action.CYCLE_PRAYER"
        const val EXTRA_PRAYER_KEY = "prayer_key"
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}

class DhikrWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT_DHIKR) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit()
                .putInt(KEY_OFFSET, prefs.getInt(KEY_OFFSET, 0) + 1)
                .apply()
            HisnWidgets.refresh(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext as HisnDhikrApp
        val pool = app.cardStateRepository.builtInShortAdhkar()
        val offset = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_OFFSET, 0)
        val index = WidgetLogic.dhikrIndex(LocalDate.now().toEpochDay(), offset, pool.size)
        val dhikr = pool.getOrNull(index)

        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_dhikr)
            views.setTextViewText(
                R.id.widget_dhikr_text,
                dhikr?.text ?: "سُبْحَانَ اللهِ وَبِحَمْدِهِ"
            )
            views.setTextViewText(R.id.widget_dhikr_source, dhikr?.source.orEmpty())
            val nextIntent = Intent(context, DhikrWidgetProvider::class.java).apply {
                action = ACTION_NEXT_DHIKR
            }
            views.setOnClickPendingIntent(
                R.id.widget_dhikr_next,
                PendingIntent.getBroadcast(
                    context,
                    4100,
                    nextIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_dhikr_root,
                HisnWidgets.openAppIntent(context)
            )
            manager.updateAppWidget(id, views)
        }
    }

    companion object {
        const val ACTION_NEXT_DHIKR = "com.hisndhikr.app.action.NEXT_DHIKR"
        private const val PREFS = "hisn_widgets"
        private const val KEY_OFFSET = "dhikr_offset"
    }
}
