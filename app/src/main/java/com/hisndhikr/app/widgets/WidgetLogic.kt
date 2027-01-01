package com.hisndhikr.app.widgets

/** Pure logic shared by the home-screen widgets (unit-testable). */
object WidgetLogic {

    /**
     * Prayer tap cycle, as in the original yawmiyati widget:
     * blank -> on (في وقتها) -> late (متأخرة) -> n (فاتت) -> blank.
     * Returns null for blank.
     */
    fun nextPrayerValue(current: String?): String? = when (current) {
        null, "" -> "on"
        "on" -> "late"
        "late" -> "n"
        else -> null
    }

    fun prayerStateLabel(value: String?): String = when (value) {
        "on" -> "✓ في وقتها"
        "late" -> "◐ متأخرة"
        "n" -> "✗ فاتت"
        else -> "○"
    }

    /**
     * Dhikr widget index: rotates daily by epoch day, shifted by how many
     * times the user tapped "next". Safe for empty pools.
     */
    fun dhikrIndex(epochDay: Long, offset: Int, poolSize: Int): Int {
        if (poolSize <= 0) return 0
        return Math.floorMod(epochDay + offset, poolSize.toLong()).toInt()
    }
}
