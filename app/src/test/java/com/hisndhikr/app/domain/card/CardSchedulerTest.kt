package com.hisndhikr.app.domain.card

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CardSchedulerTest {

    private val windows = mapOf(
        TimedGroup.MORNING to TimedWindow(7 * 60, 12 * 60),
        TimedGroup.EVENING to TimedWindow(15 * 60, 20 * 60),
        TimedGroup.SLEEP to TimedWindow(21 * 60, 0)
    )
    private val morningIds = (1..23).map { "m$it" }
    private val eveningIds = (1..21).map { "e$it" }
    private val sleepIds = (1..13).map { "s$it" }
    private val groupItemIds = mapOf(
        TimedGroup.MORNING to morningIds,
        TimedGroup.EVENING to eveningIds,
        TimedGroup.SLEEP to sleepIds
    )

    private fun decide(
        minute: Int,
        shortSinceTimed: Int = 0,
        ratio: Int = 2,
        interval: Int = 20,
        states: Map<TimedGroup, TimedGroupState> = TimedGroup.entries.associateWith {
            TimedGroupState(date = "2027-01-01")
        },
        enabled: Set<TimedGroup> = TimedGroup.entries.toSet()
    ) = CardScheduler.decide(
        minuteOfDay = minute,
        windows = windows,
        enabledGroups = enabled,
        groupItemIds = groupItemIds,
        groupStates = states,
        shortSinceTimed = shortSinceTimed,
        ratioShortPerTimed = ratio,
        intervalMinutes = interval
    )

    @Test
    fun outsideEveryWindowShowsShort() {
        assertEquals(CardDecision.Short, decide(13 * 60, shortSinceTimed = 99))
        assertEquals(CardDecision.Short, decide(6 * 60, shortSinceTimed = 99))
        assertEquals(CardDecision.Short, decide(20 * 60 + 30, shortSinceTimed = 99))
    }

    @Test
    fun interleaveRatioIsRespected() {
        // 07:00 with a 5-minute interval: 60 slots, 23 items fit at ratio 2,
        // so the rhythm is short, short, timed.
        assertEquals(CardDecision.Short, decide(7 * 60, shortSinceTimed = 0, interval = 4))
        assertEquals(CardDecision.Short, decide(7 * 60, shortSinceTimed = 1, interval = 4))
        val timed = decide(7 * 60, shortSinceTimed = 2, interval = 4)
        assertEquals(CardDecision.Timed(TimedGroup.MORNING, "m1"), timed)
    }

    @Test
    fun eveningAndSleepGroupsDripToo() {
        assertEquals(
            CardDecision.Timed(TimedGroup.EVENING, "e1"),
            decide(16 * 60, shortSinceTimed = 2)
        )
        assertEquals(
            CardDecision.Timed(TimedGroup.SLEEP, "s1"),
            decide(21 * 60 + 30, shortSinceTimed = 2)
        )
        assertEquals(
            CardDecision.Timed(TimedGroup.SLEEP, "s1"),
            decide(23 * 60 + 59, shortSinceTimed = 2)
        )
    }

    @Test
    fun disabledGroupNeverShows() {
        assertEquals(
            CardDecision.Short,
            decide(8 * 60, shortSinceTimed = 99, enabled = setOf(TimedGroup.EVENING))
        )
    }

    @Test
    fun completedGroupShowsShort() {
        val states = mapOf(
            TimedGroup.MORNING to TimedGroupState(
                date = "2027-01-01", doneIds = morningIds.toSet()
            )
        )
        assertEquals(CardDecision.Short, decide(8 * 60, shortSinceTimed = 99, states = states))
    }

    @Test
    fun doneAndDroppedItemsAreSkipped() {
        val states = mapOf(
            TimedGroup.MORNING to TimedGroupState(
                date = "2027-01-01",
                doneIds = setOf("m1", "m2"),
                droppedIds = setOf("m3")
            )
        )
        assertEquals(
            CardDecision.Timed(TimedGroup.MORNING, "m4"),
            decide(8 * 60, shortSinceTimed = 2, states = states)
        )
    }

    @Test
    fun returnedItemGoesToEndOfQueue() {
        val states = mapOf(
            TimedGroup.MORNING to TimedGroupState(
                date = "2027-01-01",
                returnedIds = setOf("m1")
            )
        )
        assertEquals(
            CardDecision.Timed(TimedGroup.MORNING, "m2"),
            decide(8 * 60, shortSinceTimed = 2, states = states)
        )
    }

    @Test
    fun lateStartCompressesButKeepsOneShortBetween() {
        // 11:00, 60 minutes left, interval 5 -> 12 slots, 23 items remain.
        // Even one-short-between does not fit, but timed cards still never
        // come back to back: one short card is always kept between them.
        assertEquals(
            CardDecision.Short,
            decide(11 * 60, shortSinceTimed = 0, interval = 5)
        )
        assertEquals(
            CardDecision.Timed(TimedGroup.MORNING, "m1"),
            decide(11 * 60, shortSinceTimed = 1, interval = 5)
        )
        // 10:00, 120 minutes, interval 5 -> 24 slots, 10 items remain:
        // ratio 2 needs 30 slots (doesn't fit), one-short needs 20 (fits).
        val states = mapOf(
            TimedGroup.MORNING to TimedGroupState(
                date = "2027-01-01", doneIds = morningIds.take(13).toSet()
            )
        )
        assertEquals(
            CardDecision.Short,
            decide(10 * 60, shortSinceTimed = 0, interval = 5, states = states)
        )
        assertEquals(
            CardDecision.Timed(TimedGroup.MORNING, "m14"),
            decide(10 * 60, shortSinceTimed = 1, interval = 5, states = states)
        )
    }

    @Test
    fun windowContainsAndRemaining() {
        val morning = TimedWindow(7 * 60, 12 * 60)
        assertTrue(morning.contains(7 * 60))
        assertTrue(morning.contains(11 * 60 + 59))
        assertFalse(morning.contains(12 * 60))
        assertEquals(60, morning.remainingMinutes(11 * 60))
        assertEquals(0, morning.remainingMinutes(13 * 60))

        val sleep = TimedWindow(21 * 60, 0)
        assertTrue(sleep.contains(21 * 60))
        assertTrue(sleep.contains(23 * 60 + 59))
        assertFalse(sleep.contains(0))
        assertFalse(sleep.contains(20 * 60))
        assertEquals(30, sleep.remainingMinutes(23 * 60 + 30))

        val wrap = TimedWindow(21 * 60, 60)
        assertTrue(wrap.contains(30))
        assertEquals(30, wrap.remainingMinutes(30))
        assertEquals("2026-12-31", wrap.groupDate(30, "2027-01-01", "2026-12-31"))
        assertEquals("2027-01-01", wrap.groupDate(22 * 60, "2027-01-01", "2026-12-31"))
    }

    @Test
    fun groupStateResetsOnNewDate() {
        val state = TimedGroupState(date = "2026-12-31", doneIds = setOf("m1"))
        val today = state.forDate("2027-01-01")
        assertTrue(today.doneIds.isEmpty())
        assertEquals(state, state.forDate("2026-12-31"))
    }
}

class ShuffleBagTest {

    @Test
    fun drawsWholePoolWithoutRepetition() {
        val bag = ShuffleBag(Random(42))
        val pool = (1..18).map { "id$it" }
        var remaining = emptyList<String>()
        var last: String? = null
        val drawn = mutableListOf<String>()
        repeat(pool.size) {
            val draw = bag.next(pool, remaining, last)!!
            drawn += draw.drawnId
            remaining = draw.remainingIds
            last = draw.drawnId
        }
        assertEquals(pool.toSet(), drawn.toSet())
        assertEquals(pool.size, drawn.distinct().size)
    }

    @Test
    fun reshuffleAvoidsImmediateRepeat() {
        val bag = ShuffleBag(Random(7))
        val pool = listOf("a", "b")
        repeat(50) {
            val draw = bag.next(pool, emptyList(), lastId = "a")!!
            assertEquals("b", draw.drawnId)
        }
    }

    @Test
    fun staleRemainingIdsAreFiltered() {
        val bag = ShuffleBag(Random(1))
        val draw = bag.next(listOf("a", "b"), listOf("gone", "b"), lastId = null)!!
        assertEquals("b", draw.drawnId)
    }

    @Test
    fun emptyPoolDrawsNothing() {
        assertEquals(null, ShuffleBag().next(emptyList(), emptyList(), null))
    }
}
