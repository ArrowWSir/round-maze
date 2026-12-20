package com.example.roundmaze

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeaturesTest {
    private val gated = GATE_FIRST_LEVEL..TOTAL_LEVELS
    private val warped = TELEPORT_FIRST_LEVEL..TOTAL_LEVELS

    private fun reach(maze: Maze, from: Cell): Set<Cell> {
        val seen = mutableSetOf(from)
        var edge = listOf(from)
        while (edge.isNotEmpty()) edge = edge.flatMap { maze.neighbours(it) }.filter { seen.add(it) }
        return seen
    }

    private fun Game.placed(position: Vec) = copy(marble = Marble(position))

    private fun Game.tick() = advance(this, Vec(0f, 0f), 0.001f).game

    @Test
    fun earlyLevelsStayPlain() {
        (1 until GATE_FIRST_LEVEL).forEach {
            assertNull(newGame(it).features.gate)
            assertNull(newGame(it).features.pads)
        }
    }

    @Test
    fun theGateCutsTheWayToTheHoleButNeverTheWayToTheKey() {
        gated.forEach { level ->
            val game = newGame(level)
            val key = requireNotNull(game.features.key) { "level $level has no key" }
            val shut = requireNotNull(game.features.shutMaze)
            val side = reach(shut, game.maze.start)
            assertFalse("level $level gate is bypassed", game.maze.goal in side)
            assertTrue(key in side)
            assertTrue(key != game.maze.start)
        }
    }

    @Test
    fun theGateStandsOnTheDoorwayOfTheHole() {
        gated.forEach { level ->
            val game = newGame(level)
            val gate = requireNotNull(game.features.gate) { "level $level has no gate" }
            assertTrue("level $level gate is away from the hole", game.maze.goal in listOf(gate.a, gate.b))
        }
    }

    @Test
    fun teleportsSitInDeadEndsOnOneSideOfTheGate() {
        warped.forEach { level ->
            val game = newGame(level)
            val pads = requireNotNull(game.features.pads) { "level $level has no teleport" }
            val shut = requireNotNull(game.features.shutMaze)
            listOf(pads.first, pads.second).forEach {
                assertEquals(1, game.maze.neighbours(it).size)
                assertTrue(it != game.maze.start && it != game.maze.goal && it != game.features.key)
            }
            assertTrue(pads.first != pads.second)
            val side = reach(shut, game.maze.start)
            assertEquals(pads.first in side, pads.second in side)
        }
    }

    @Test
    fun theGateOpensOnlyForAPlayerHoldingTheKey() {
        val game = newGame(GATE_FIRST_LEVEL)
        val gate = requireNotNull(game.features.gateWall)
        val atGate = gate.closestPoint(game.marble.position)
        assertFalse(game.placed(atGate).tick().isGateOpen)

        val key = game.maze.cellCentre(requireNotNull(game.features.key))
        val holding = game.placed(key).tick()
        assertTrue(holding.hasKey)
        assertTrue(holding.placed(atGate).tick().isGateOpen)
    }

    @Test
    fun aTeleportMovesThePlayerOnceUntilTheyStepOff() {
        val game = newGame(TELEPORT_FIRST_LEVEL)
        val pads = requireNotNull(game.features.pads)
        val first = game.maze.cellCentre(pads.first)
        val second = game.maze.cellCentre(pads.second)

        val arrived = game.placed(first).tick()
        assertEquals(second, arrived.marble.position)
        assertEquals(second, arrived.tick().marble.position)

        val stepped = arrived.placed(game.maze.cellCentre(game.maze.start)).tick()
        assertEquals(first, stepped.placed(second).tick().marble.position)
    }

    @Test
    fun theEnemySpawnsOffTheWayToTheKey() {
        (HUNT_FIRST_LEVEL..TOTAL_LEVELS).forEach {
            val game = newGame(it)
            assertNotNull(game.hunter)
            assertTrue(game.hunter?.cell != game.features.key)
        }
    }
}
