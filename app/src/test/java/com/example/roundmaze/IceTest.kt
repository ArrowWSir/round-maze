package com.example.roundmaze

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IceTest {
    private val icy = ICE_FIRST_LEVEL..ICE_LAST_LEVEL
    private val open = emptyList<Wall>()
    private val still = Vec(0f, 0f)

    @Test
    fun onlyTheIcyLevelsHaveIce() {
        (1..TOTAL_LEVELS).filter { it !in icy }.forEach { assertTrue(newGame(it).features.ice.isEmpty()) }
    }

    @Test
    fun iceNeverCoversTheStartTheHoleTheKeyOrATeleport() {
        icy.forEach { level ->
            val game = newGame(level)
            val kept = listOfNotNull(game.maze.start, game.maze.goal, game.features.key) +
                game.features.pads?.toList().orEmpty()
            assertTrue("level $level has no ice", game.features.ice.isNotEmpty())
            assertTrue("level $level ice covers something", game.features.ice.none { it in kept })
        }
    }

    @Test
    fun aPointIsFoundInTheCellItBelongsTo() {
        val maze = newGame(ICE_FIRST_LEVEL).maze
        allCells(maze.sectors).forEach { assertEquals(it, maze.cellAt(maze.cellCentre(it))) }
    }

    @Test
    fun theMarbleSlidesFartherOnIce() {
        val moving = Marble(Vec(0f, 0f), Vec(0.4f, 0f))
        val dry = step(moving, still, open, 0.5f).marble
        val slid = step(moving, still, open, 0.5f) { true }.marble
        assertTrue(slid.position.x > dry.position.x)
    }

    @Test
    fun tiltHasLessGripOnIce() {
        val resting = Marble(Vec(0f, 0f))
        val tilt = Vec(1f, 0f)
        val dry = step(resting, tilt, open, 0.1f).marble
        val onIce = step(resting, tilt, open, 0.1f) { true }.marble
        assertTrue(onIce.velocity.x < dry.velocity.x)
        assertTrue(onIce.velocity.x > 0f)
    }

    @Test
    fun aGameSlidesOnlyWhereThereIsIce() {
        val game = newGame(ICE_FIRST_LEVEL)
        val centre = game.maze.cellCentre(game.features.ice.first())
        val moving = game.copy(marble = Marble(centre, Vec(0.2f, 0f)))
        val onIce = advance(moving, still, 0.02f).game.marble
        val dry = advance(moving.copy(features = moving.features.copy(ice = emptySet())), still, 0.02f).game.marble
        assertTrue(onIce.velocity.length() > dry.velocity.length())
    }
}
