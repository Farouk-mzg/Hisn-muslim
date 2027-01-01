package com.hisndhikr.app.core.utilities

/**
 * Pure bookkeeping for the next reminder. Times are "elapsed realtime" milliseconds,
 * which keep counting while the phone sleeps and ignore wall-clock changes.
 */
class ReminderClock {
    var dueAt: Long? = null
        private set

    fun scheduleNext(now: Long, intervalMinutes: Int): Long {
        val next = now + intervalMinutes.coerceAtLeast(1) * 60_000L
        dueAt = next
        return next
    }

    fun clear() {
        dueAt = null
    }

    fun remaining(now: Long): Long = ((dueAt ?: now) - now).coerceAtLeast(0L)

    /** A clock with no schedule (fresh process woken by the backup alarm) counts as due. */
    fun isDue(now: Long, toleranceMs: Long = 500L): Boolean {
        val due = dueAt ?: return true
        return now + toleranceMs >= due
    }
}
