package com.hisndhikr.app.data.yawmiyati

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class YawmiyatiLogicTest {

    private val items = YawmiyatiCatalog.allItems(emptyList())
    private val today: LocalDate = LocalDate.of(2027, 1, 1)

    @Test
    fun catalogHasCombinedFoodItem() {
        val keys = items.map { it.key }
        assertTrue("food" in keys)
        assertFalse("lunch" in keys)
        assertFalse("dinner" in keys)
        assertEquals(14, items.size)
    }

    @Test
    fun scoreUsesAnsweredDenominatorAndLateHalfPoint() {
        val day = mapOf("fajr" to "on", "dhuhr" to "late", "asr" to "n", "city" to "n")
        // (1 + 0.5 + 0) / 3 = 50; city excluded.
        assertEquals(50, YawmiyatiLogic.score(day, items))
        assertNull(YawmiyatiLogic.score(emptyMap(), items))
        assertEquals(100, YawmiyatiLogic.score(mapOf("wird" to "y"), items))
    }

    @Test
    fun progressCountsCityAndCustoms() {
        val withCustom = YawmiyatiCatalog.allItems(
            listOf(YawmiyatiCustomItem("c_1", "قريت كتاب؟"))
        )
        val day = mapOf("city" to "y", "c_1" to "n", "fajr" to "on")
        assertEquals(3 to 15, YawmiyatiLogic.progress(day, withCustom))
    }

    @Test
    fun spanScorePoolsItemsAndDays() {
        val days = mapOf(
            "2027-01-01" to mapOf("wird" to "y"),
            "2026-12-31" to mapOf("wird" to "n"),
            "2026-12-20" to mapOf("wird" to "y")
        )
        val wird = items.filter { it.key == "wird" }
        assertEquals(50, YawmiyatiLogic.spanScore(days, wird, today, 7))
        assertEquals(67, YawmiyatiLogic.spanScore(days, wird, today, 30))
    }

    @Test
    fun weekSummaryStrengthsAndWeak() {
        val days = (0..6).associate { offset ->
            YawmiyatiLogic.dateKey(today.minusDays(offset.toLong())) to
                mapOf("wird" to "y", "sport" to "n", "teeth" to if (offset < 5) "y" else "n")
        }
        val summary = YawmiyatiLogic.weekSummary(days, items, today)
        assertEquals(listOf("wird", "teeth"), summary.strengths.map { it.first.key })
        assertEquals(listOf("sport"), summary.weak.map { it.first.key })
    }

    @Test
    fun prayerCountsLastWeek() {
        val days = mapOf(
            "2027-01-01" to mapOf("fajr" to "on"),
            "2026-12-31" to mapOf("fajr" to "late"),
            "2026-12-30" to mapOf("fajr" to "n"),
            "2026-12-20" to mapOf("fajr" to "on")
        )
        assertEquals(
            YawmiyatiLogic.PrayerCounts(1, 1, 1),
            YawmiyatiLogic.prayerCounts(days, "fajr", today)
        )
    }

    @Test
    fun monthStatsPerItem() {
        val days = mapOf(
            "2027-01-01" to mapOf("fajr" to "late", "city" to "y")
        )
        val stats = YawmiyatiLogic.monthStats(days, items, YearMonth.of(2027, 1), today)
        val fajr = stats.first { it.item.key == "fajr" }
        assertEquals(50, fajr.pct)
        assertEquals(1, fajr.late)
        val city = stats.first { it.item.key == "city" }
        assertEquals(100, city.pct)
        assertNull(stats.first { it.item.key == "wird" }.pct)
    }

    @Test
    fun streakCountsQualifyingDays() {
        fun goodDay() = mapOf("wird" to "y", "adhkar" to "y", "sport" to "n")
        val days = mapOf(
            "2027-01-01" to goodDay(),
            "2026-12-31" to goodDay(),
            "2026-12-30" to mapOf("wird" to "n", "adhkar" to "n"),
            "2026-12-29" to goodDay()
        )
        assertEquals(2, YawmiyatiLogic.streak(days, items, today))
        // Today unanswered: streak still counts through yesterday.
        val withoutToday = days - "2027-01-01"
        assertEquals(1, YawmiyatiLogic.streak(withoutToday, items, today))
    }

    private val pools = mapOf(
        "feedback.wird_y" to listOf(FeedbackEntry("verse", "v", "s")),
        "feedback.wird_n" to listOf(FeedbackEntry("tip", "t", "s")),
        "feedback.jihad_n" to listOf(FeedbackEntry("verse", "v", "s")),
        "feedback.pr_on" to listOf(
            FeedbackEntry("verse", "a", "s"),
            FeedbackEntry("verse", "b", "s"),
            FeedbackEntry("verse", "c", "s")
        ),
        "duas.prayer" to listOf(
            FeedbackEntry("verse", "p0", "s"),
            FeedbackEntry("hadith", "p1", "s")
        ),
        "duas.gratitude" to listOf(FeedbackEntry("dua", "g", "s")),
        "duas.guidance" to listOf(FeedbackEntry("hadith", "h", "s"))
    )

    @Test
    fun itemFeedbackVariantsAndCustomFallback() {
        assertEquals(
            FeedbackVariant.OK,
            YawmiyatiLogic.itemFeedback(pools, "wird", "y")?.variant
        )
        assertEquals(
            FeedbackVariant.NEUTRAL,
            YawmiyatiLogic.itemFeedback(pools, "wird", "n")?.variant
        )
        assertEquals(
            FeedbackVariant.WARN,
            YawmiyatiLogic.itemFeedback(pools, "jihad", "n")?.variant
        )
        // Custom item: generic card from existing pools.
        assertEquals(
            "g",
            YawmiyatiLogic.itemFeedback(pools, "c_1", "y")?.entries?.single()?.text
        )
        assertEquals(
            "h",
            YawmiyatiLogic.itemFeedback(pools, "c_1", "n")?.entries?.single()?.text
        )
        assertNull(YawmiyatiLogic.itemFeedback(pools, "wird", "late"))
    }

    @Test
    fun prayerFeedbackGroupsAndRotationIsDeterministic() {
        val day = mapOf("fajr" to "on", "dhuhr" to "late", "asr" to "n")
        val cards = YawmiyatiLogic.prayerFeedback(pools, day, today)
        assertEquals(3, cards.size)
        assertEquals(FeedbackVariant.OK, cards[0].variant)
        assertEquals(FeedbackVariant.LATE, cards[1].variant)
        assertEquals(FeedbackVariant.WARN, cards[2].variant)
        val again = YawmiyatiLogic.prayerFeedback(pools, day, today)
        assertEquals(cards, again)
        val tomorrow = YawmiyatiLogic.prayerFeedback(pools, day, today.plusDays(1))
        assertTrue(cards[0].entries != tomorrow[0].entries)
    }

    @Test
    fun smartDuaRules() {
        val dua = YawmiyatiLogic.smartDua(
            mapOf(
                "fajr" to "n", "wird" to "n", "health" to "n",
                "parents" to "y", "sport" to "n", "jihad" to "n"
            )
        )
        assertTrue(dua.text.startsWith("يا رب، اغفر لي تقصيري في صلاتي"))
        assertTrue(dua.text.contains("حبّب إليّ ذكرك"))
        assertTrue(dua.text.contains("اشفني وعافني"))
        assertTrue(dua.text.endsWith("آمين."))
        val empty = YawmiyatiLogic.smartDua(emptyMap())
        assertTrue(empty.text.contains("بارك لي في يومي"))
    }

    @Test
    fun finishDayRequiresCompleteness() {
        val partial = YawmiyatiLogic.finishDay(pools, mapOf("wird" to "y"), items)
        assertFalse(partial.complete)
        assertEquals(items.size - 1, partial.unanswered)

        val full = items.associate { it.key to if (it.isPrayer) "on" else "y" }
        val done = YawmiyatiLogic.finishDay(pools, full, items)
        assertTrue(done.complete)
        assertTrue(done.title!!.contains("يومك مثالي"))
    }

    @Test
    fun legacyMealsMapping() {
        assertEquals(
            "y",
            YawmiyatiLogic.mapLegacyDay(mapOf("lunch" to "y", "dinner" to "y"))["food"]
        )
        assertEquals(
            "n",
            YawmiyatiLogic.mapLegacyDay(mapOf("lunch" to "y", "dinner" to "n"))["food"]
        )
        assertEquals(
            "y",
            YawmiyatiLogic.mapLegacyDay(mapOf("lunch" to "y"))["food"]
        )
        assertNull(YawmiyatiLogic.mapLegacyDay(mapOf("wird" to "y"))["food"])
        val mapped = YawmiyatiLogic.mapLegacyDay(mapOf("lunch" to "y", "dinner" to "y"))
        assertFalse("lunch" in mapped)
    }

    @Test
    fun sanitizeDaysDropsJunk() {
        val raw = mapOf(
            "2027-01-01" to mapOf("wird" to "y", "junk" to "maybe", "fajr_at" to "05:30"),
            "not-a-date" to mapOf("wird" to "y"),
            "2026-12-31" to mapOf("lunch" to "n", "dinner" to "y")
        )
        val clean = YawmiyatiLogic.sanitizeDays(raw)
        assertEquals(setOf("2027-01-01", "2026-12-31"), clean.keys)
        assertEquals(mapOf("wird" to "y", "fajr_at" to "05:30"), clean["2027-01-01"])
        assertEquals("n", clean["2026-12-31"]?.get("food"))
    }
}
