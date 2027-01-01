package com.hisndhikr.app.core.utilities

import java.util.Calendar

object TimeUtils {
    /**
     * Checks whether the current local hour falls inside the user's quiet hours window.
     * Supports windows that cross midnight (e.g., 23 -> 6).
     */
    fun isWithinQuietHours(
        enabled: Boolean,
        startHour: Int,
        endHour: Int,
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Boolean {
        if (!enabled || startHour == endHour) return false
        return if (startHour < endHour) {
            currentHour in startHour until endHour
        } else {
            currentHour >= startHour || currentHour < endHour
        }
    }
}
