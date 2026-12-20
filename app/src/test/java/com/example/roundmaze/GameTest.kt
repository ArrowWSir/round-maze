package com.example.roundmaze

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameTest {
    @Test
    fun loweringTheRightSideRollsRight() {
        assertEquals(Vec(1f, 0f), tiltFrom(reading = Vec(-9f, 0f), neutral = Vec(0f, 0f)))
    }

    @Test
    fun loweringTheNearEdgeRollsDownTheScreen() {
        assertEquals(Vec(0f, 1f), tiltFrom(reading = Vec(0f, 9f), neutral = Vec(0f, 0f)))
    }

    @Test
    fun theStartingWristAngleCountsAsLevel() {
        assertEquals(Vec(0f, 0f), tiltFrom(reading = Vec(2f, 5f), neutral = Vec(2f, 5f)))
    }

    @Test
    fun theLightClosesInNearTheHole() {
        assertTrue(lanternRadius(0.1f) < lanternRadius(0.8f))
        assertTrue(lanternRadius(0f) > MARBLE_RADIUS * 3)
        assertEquals(lanternRadius(1.2f), lanternRadius(2f), 0f)
    }

    @Test
    fun everyLevelPutsTheHoleSomewhereElse() {
        val holes = (1..TOTAL_LEVELS).map { newGame(it).hole }
        assertEquals(TOTAL_LEVELS, holes.toSet().size)
    }

    @Test
    fun everyLevelStartsAwayFromItsHole() {
        (1..TOTAL_LEVELS).forEach {
            val game = newGame(it)
            assertTrue(!isAtGoal(game.marble, game.hole))
        }
    }

    @Test
    fun theLastLevelLoopsBackToTheFirst() {
        assertEquals(1, nextLevel(TOTAL_LEVELS))
        assertEquals(2, nextLevel(1))
    }

    @Test
    fun aWonGameStopsMoving() {
        val game = newGame(1, Random(1)).copy(won = true)
        assertSame(game, advance(game, Vec(1f, 1f), 0.016f).game)
    }
}
