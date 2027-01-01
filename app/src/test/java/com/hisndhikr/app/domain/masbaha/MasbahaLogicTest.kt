package com.hisndhikr.app.domain.masbaha

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MasbahaLogicTest {

    @Test
    fun tapIncrementsUntilGoal() {
        var state = MasbahaLogic.State(goal = 33)
        repeat(32) {
            val result = MasbahaLogic.tap(state)
            assertFalse(result.goalReached)
            state = result.state
        }
        assertEquals(32, state.count)
        val result = MasbahaLogic.tap(state)
        assertTrue(result.goalReached)
        assertEquals(0, result.state.count)
        assertEquals(1, result.state.rounds)
        assertEquals(33, MasbahaLogic.sessionTotal(result.state))
    }

    @Test
    fun freeModeNeverReachesGoal() {
        var state = MasbahaLogic.State(goal = null)
        repeat(150) {
            val result = MasbahaLogic.tap(state)
            assertFalse(result.goalReached)
            state = result.state
        }
        assertEquals(150, state.count)
        assertEquals(0, state.rounds)
        assertNull(MasbahaLogic.progress(state))
    }

    @Test
    fun undoNeverBelowZeroAndKeepsRounds() {
        val state = MasbahaLogic.State(count = 0, rounds = 2, goal = 33)
        assertEquals(state, MasbahaLogic.undo(state))
        assertEquals(
            4,
            MasbahaLogic.undo(MasbahaLogic.State(count = 5, goal = 33)).count
        )
    }

    @Test
    fun changingGoalClampsCount() {
        val state = MasbahaLogic.State(count = 80, rounds = 1, goal = 99)
        val smaller = MasbahaLogic.withGoal(state, 33)
        assertEquals(80 % 33, smaller.count)
        assertEquals(33, smaller.goal)
        val free = MasbahaLogic.withGoal(state, null)
        assertEquals(80, free.count)
        assertNull(free.goal)
        val invalid = MasbahaLogic.withGoal(state, 0)
        assertNull(invalid.goal)
    }

    @Test
    fun progressAndReset() {
        val state = MasbahaLogic.State(count = 33, rounds = 2, goal = 99)
        assertEquals(1f / 3f, MasbahaLogic.progress(state)!!, 0.001f)
        val reset = MasbahaLogic.reset(state)
        assertEquals(0, reset.count)
        assertEquals(0, reset.rounds)
        assertEquals(99, reset.goal)
    }

    @Test
    fun goalsAndPhrases() {
        assertEquals(listOf(33, 99, 100, 1000), MasbahaLogic.GOALS)
        assertTrue(MasbahaLogic.PHRASES.isNotEmpty())
    }
}
