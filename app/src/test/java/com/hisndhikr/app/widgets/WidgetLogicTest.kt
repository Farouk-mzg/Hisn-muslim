package com.hisndhikr.app.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetLogicTest {

    @Test
    fun prayerCycleMatchesOriginalWidget() {
        assertEquals("on", WidgetLogic.nextPrayerValue(null))
        assertEquals("on", WidgetLogic.nextPrayerValue(""))
        assertEquals("late", WidgetLogic.nextPrayerValue("on"))
        assertEquals("n", WidgetLogic.nextPrayerValue("late"))
        assertNull(WidgetLogic.nextPrayerValue("n"))
    }

    @Test
    fun prayerLabels() {
        assertEquals("✓ في وقتها", WidgetLogic.prayerStateLabel("on"))
        assertEquals("◐ متأخرة", WidgetLogic.prayerStateLabel("late"))
        assertEquals("✗ فاتت", WidgetLogic.prayerStateLabel("n"))
        assertEquals("○", WidgetLogic.prayerStateLabel(null))
    }

    @Test
    fun dhikrIndexRotatesDailyAndWithOffset() {
        assertEquals(0, WidgetLogic.dhikrIndex(0, 0, 18))
        assertEquals(1, WidgetLogic.dhikrIndex(1, 0, 18))
        assertEquals(0, WidgetLogic.dhikrIndex(18, 0, 18))
        assertEquals(2, WidgetLogic.dhikrIndex(0, 2, 18))
        assertEquals(0, WidgetLogic.dhikrIndex(5, 3, 0))
        assertEquals(17, WidgetLogic.dhikrIndex(-1, 0, 18))
    }
}
