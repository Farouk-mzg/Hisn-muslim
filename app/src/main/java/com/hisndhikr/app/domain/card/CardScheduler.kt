package com.hisndhikr.app.domain.card

import com.hisndhikr.app.data.encyclopedia.EncyclopediaChapters
import kotlin.random.Random

/**
 * Pure scheduling logic for the floating card. No Android dependencies so it
 * can be unit-tested directly.
 *
 * Two pools share the one floating card:
 *  - short anytime adhkar (tasbih, istighfar, hawqala, salawat, ...),
 *    drawn from a shuffle bag so nothing repeats until the pool is used up;
 *  - timed groups (morning / evening / sleep) that drip onto the same card
 *    one item at a time during their window, interleaved with short adhkar.
 *    Occasion-specific adhkar never enter either pool.
 */

enum class TimedGroup(
    val chapterId: String,
    val displayNameAr: String,
    val defaultStartMinute: Int,
    val defaultEndMinute: Int
) {
    MORNING(EncyclopediaChapters.MORNING, "أذكار الصباح", 7 * 60, 12 * 60),
    EVENING(EncyclopediaChapters.EVENING, "أذكار المساء", 15 * 60, 20 * 60),
    // End minute 0 means "until midnight".
    SLEEP(EncyclopediaChapters.SLEEP, "أذكار النوم", 21 * 60, 0)
}

/** A daily window in minutes of day (0..1439). End <= start wraps midnight. */
data class TimedWindow(val startMinute: Int, val endMinute: Int) {

    fun contains(minuteOfDay: Int): Boolean {
        val m = minuteOfDay.coerceIn(0, 1439)
        return if (endMinute > startMinute) {
            m in startMinute until endMinute
        } else {
            // Wrapping window; endMinute == 0 means until midnight exactly.
            m >= startMinute || m < endMinute
        }
    }

    /** Minutes from [minuteOfDay] until the window closes; 0 when outside. */
    fun remainingMinutes(minuteOfDay: Int): Int {
        if (!contains(minuteOfDay)) return 0
        val end = if (endMinute > startMinute) endMinute else endMinute + 1440
        val now = if (minuteOfDay >= startMinute) minuteOfDay else minuteOfDay + 1440
        return (end - now).coerceAtLeast(0)
    }

    /**
     * The calendar date this window instance belongs to. For a wrapping
     * window seen after midnight, that is yesterday.
     */
    fun groupDate(minuteOfDay: Int, today: String, yesterday: String): String =
        if (endMinute <= startMinute && minuteOfDay < endMinute) yesterday else today
}

/** Per-group progress for one day. */
data class TimedGroupState(
    val date: String = "",
    val doneIds: Set<String> = emptySet(),
    /** Items that timed out once and may return one more time. */
    val returnedIds: Set<String> = emptySet(),
    /** Items that timed out twice; dropped for today, not marked read. */
    val droppedIds: Set<String> = emptySet()
) {
    fun forDate(date: String): TimedGroupState =
        if (this.date == date) this else TimedGroupState(date = date)

    fun remaining(itemIds: List<String>): List<String> =
        itemIds.filter { it !in doneIds && it !in droppedIds }

    fun isComplete(itemIds: List<String>): Boolean =
        itemIds.isNotEmpty() && itemIds.all { it in doneIds }
}

sealed interface CardDecision {
    data object Short : CardDecision
    data class Timed(val group: TimedGroup, val itemId: String) : CardDecision
}

object CardScheduler {

    /**
     * Decide what the next floating card shows.
     *
     * @param minuteOfDay local minutes since midnight
     * @param windows configured window per group
     * @param enabledGroups groups the user left on
     * @param groupItemIds chapter item ids per group, in book order
     * @param groupStates today's progress per group (already date-normalized)
     * @param shortSinceTimed short cards shown since the last timed card
     * @param ratioShortPerTimed interleave ratio: one timed per this many short
     * @param intervalMinutes card interval, used to compress the drip when
     *   the window is running out (starting late in the window)
     */
    fun decide(
        minuteOfDay: Int,
        windows: Map<TimedGroup, TimedWindow>,
        enabledGroups: Set<TimedGroup>,
        groupItemIds: Map<TimedGroup, List<String>>,
        groupStates: Map<TimedGroup, TimedGroupState>,
        shortSinceTimed: Int,
        ratioShortPerTimed: Int,
        intervalMinutes: Int
    ): CardDecision {
        val active = TimedGroup.entries.firstOrNull { group ->
            group in enabledGroups &&
                windows[group]?.contains(minuteOfDay) == true &&
                groupStates[group]?.remaining(groupItemIds[group].orEmpty())?.isNotEmpty() == true
        } ?: return CardDecision.Short

        val window = windows.getValue(active)
        val itemIds = groupItemIds.getValue(active)
        val state = groupStates.getValue(active)
        val remaining = state.remaining(itemIds)

        val ratio = ratioShortPerTimed.coerceIn(0, 10)
        val interval = intervalMinutes.coerceAtLeast(1)
        val slotsLeft = (window.remainingMinutes(minuteOfDay) / interval).coerceAtLeast(1)

        // Normal interleave: a timed card after `ratio` short ones.
        // Compression: if the remaining items would not fit in the window
        // at that ratio (he started late), tighten to one short card between
        // timed ones — but never show timed cards back to back (unless the
        // user set ratio 0). An unfinished group is fine; nagging is not.
        val fitsAtRatio = remaining.size * (ratio + 1) <= slotsLeft
        val due = when {
            shortSinceTimed >= ratio -> true
            !fitsAtRatio -> shortSinceTimed >= 1
            else -> false
        }
        if (!due) return CardDecision.Short

        // Book order, except items returning after a timeout go last so a
        // missed item does not immediately come back.
        val nextId = remaining.minByOrNull { id ->
            (if (id in state.returnedIds) itemIds.size else 0) + itemIds.indexOf(id)
        } ?: return CardDecision.Short
        return CardDecision.Timed(active, nextId)
    }
}

/**
 * Draws ids without repetition until the pool is exhausted, then reshuffles
 * (avoiding an immediate repeat of the last drawn id when possible).
 * State is externalized as (remainingIds, lastId) for persistence.
 */
class ShuffleBag(
    private val random: Random = Random.Default
) {
    fun next(
        poolIds: List<String>,
        remainingIds: List<String>,
        lastId: String?
    ): ShuffleDraw? {
        if (poolIds.isEmpty()) return null
        val pool = poolIds.distinct()
        var bag = remainingIds.filter { it in pool }
        if (bag.isEmpty()) {
            bag = pool.shuffled(random)
            if (bag.size > 1 && bag.first() == lastId) {
                bag = bag.drop(1) + bag.first()
            }
        }
        val drawn = bag.first()
        return ShuffleDraw(drawnId = drawn, remainingIds = bag.drop(1))
    }

    data class ShuffleDraw(val drawnId: String, val remainingIds: List<String>)
}
