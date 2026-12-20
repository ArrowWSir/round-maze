package com.example.roundmaze

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HunterTest {
    private val hunted = HUNT_FIRST_LEVEL..TOTAL_LEVELS

    private fun reaches(maze: Maze, from: Cell, to: Cell, avoiding: Cell): Boolean {
        val seen = mutableSetOf(from, avoiding)
        var edge = listOf(from)
        while (edge.isNotEmpty()) {
            if (to in edge) return true
            edge = edge.flatMap { maze.neighbours(it) }.filter { seen.add(it) }
        }
        return false
    }

    @Test
    fun huntedMazesHaveNoDeadEnds() {
        hunted.forEach { level ->
            val maze = newGame(level).maze
            allCells(maze.sectors).forEach { assertTrue(maze.neighbours(it).size >= 2) }
        }
    }

    @Test
    fun onlyTheLastLevelsHaveAnEnemy() {
        assertNull(newGame(HUNT_FIRST_LEVEL - 1).hunter)
        hunted.forEach { assertNotNull(newGame(it).hunter) }
    }

    @Test
    fun theEnemySpawnsFarAwayAndLeavesAWayToTheHole() {
        hunted.forEach { level ->
            repeat(40) { seed ->
                val game = newGame(level, hunterRandom = Random(seed))
                val hunter = requireNotNull(game.hunter)
                assertTrue((hunter.position - game.marble.position).length() > 0.6f)
                assertTrue(hunter.cell != game.maze.goal)
                assertTrue(reaches(game.maze, game.maze.start, game.maze.goal, hunter.cell))
            }
        }
    }

    @Test
    fun theEnemyGetsFasterButStaysSlowerThanThePlayer() {
        hunted.zipWithNext().forEach { (a, b) -> assertTrue(hunterSpeed(b) > hunterSpeed(a)) }
        assertTrue(hunterSpeed(TOTAL_LEVELS) < PLAYER_TOP_SPEED / 3)
    }

    @Test
    fun anUnseenEnemyRoamsWithoutHunting() {
        val game = newGame(HUNT_FIRST_LEVEL, hunterRandom = Random(1))
        val later = advance(game, Vec(0f, 0f), 0.05f, Random(2)).game
        assertTrue(game.hunter?.position != later.hunter?.position)
        assertEquals(false, later.hunter?.isAwake)
    }

    @Test
    fun aRoamingEnemyExploresTheMazeWithoutCrossingWalls() {
        hunted.forEach { level ->
            val game = newGame(level, hunterRandom = Random(level))
            var hunter = requireNotNull(game.hunter)
            val visited = mutableSetOf<Cell>()
            val random = Random(level)
            repeat(12_000) {
                hunter = hunter.wander(game.maze, hunterSpeed(level) / 60f, random)
                visited += hunter.cell
                game.maze.walls.forEach { wall ->
                    val gap = (hunter.position - wall.closestPoint(hunter.position)).length()
                    assertTrue("level $level gap $gap", gap > MARBLE_RADIUS + WALL_HALF_WIDTH - 0.004f)
                }
            }
            assertTrue("level $level visited ${visited.size}", visited.size > 10)
        }
    }

    @Test
    fun anAwakeEnemyCatchesAStillPlayerWithoutCrossingWalls() {
        hunted.forEach { level ->
            val start = newGame(level, hunterRandom = Random(level))
            var hunter = requireNotNull(start.hunter)
            var caught = false
            var frames = 0
            while (!caught && frames < 6000) {
                hunter = hunter.chase(start.maze, start.marble.position, hunterSpeed(level) / 60f)
                start.maze.walls.forEach {
                    val gap = (hunter.position - it.closestPoint(hunter.position)).length()
                    assertTrue("level $level gap $gap", gap > MARBLE_RADIUS + WALL_HALF_WIDTH - 0.004f)
                }
                caught = isCaught(start.marble, hunter)
                frames++
            }
            assertTrue("level $level never caught", caught)
        }
    }

    @Test
    fun aCaughtGameStops() {
        val game = newGame(HUNT_FIRST_LEVEL).copy(caught = true)
        assertSame(game, advance(game, Vec(1f, 1f), 0.016f).game)
    }
}
