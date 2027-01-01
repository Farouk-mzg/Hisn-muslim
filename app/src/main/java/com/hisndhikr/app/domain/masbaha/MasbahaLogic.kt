package com.hisndhikr.app.domain.masbaha

/**
 * Pure masbaha (tasbih counter) logic.
 *
 * A session counts taps toward an optional goal (33/99/100/1000 or free).
 * Reaching the goal completes a round and the session count restarts at
 * zero, so long sessions read as rounds × goal. The daily total logged
 * into yawmiyati stats is tracked separately and only ever grows by taps
 * (undo subtracts one); resetting the session does not erase the day.
 */
object MasbahaLogic {

    val GOALS = listOf(33, 99, 100, 1000)

    val PHRASES = listOf(
        "سُبْحَانَ اللهِ",
        "الْحَمْدُ لِلَّهِ",
        "اللهُ أَكْبَرُ",
        "لَا إِلَهَ إِلَّا اللهُ",
        "أَسْتَغْفِرُ اللهَ",
        "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"
    )

    data class State(
        val count: Int = 0,
        val rounds: Int = 0,
        /** null = free counting, no goal. */
        val goal: Int? = 33
    )

    data class TapResult(
        val state: State,
        /** True when this tap completed the goal (stronger vibration). */
        val goalReached: Boolean
    )

    fun tap(state: State): TapResult {
        val goal = state.goal
        return if (goal != null && goal > 0 && state.count + 1 >= goal) {
            TapResult(
                state = state.copy(count = 0, rounds = state.rounds + 1),
                goalReached = true
            )
        } else {
            TapResult(state = state.copy(count = state.count + 1), goalReached = false)
        }
    }

    /** Undo one tap; never below zero, and does not un-complete a round. */
    fun undo(state: State): State =
        if (state.count > 0) state.copy(count = state.count - 1) else state

    /** Changing the goal keeps the current count, clamped below the goal. */
    fun withGoal(state: State, goal: Int?): State {
        val normalized = goal?.takeIf { it > 0 }
        val count = if (normalized != null && state.count >= normalized) {
            state.count % normalized
        } else {
            state.count
        }
        return state.copy(count = count, goal = normalized)
    }

    fun reset(state: State): State = state.copy(count = 0, rounds = 0)

    /** Session total including completed rounds. */
    fun sessionTotal(state: State): Int =
        state.rounds * (state.goal ?: 0) + state.count

    /** 0f..1f progress toward the goal, or null in free mode. */
    fun progress(state: State): Float? {
        val goal = state.goal ?: return null
        if (goal <= 0) return null
        return (state.count.toFloat() / goal).coerceIn(0f, 1f)
    }
}
