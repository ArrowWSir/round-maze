package com.example.roundmaze

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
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
    fun aWonGameStopsMoving() {
        val game = newGame(1, Random(1)).copy(won = true)
        assertSame(game, advance(game, Vec(1f, 1f), 0.016f).game)
    }
}
