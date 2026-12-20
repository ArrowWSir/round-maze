package com.example.roundmaze

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class MazeTest {
    private val sectors = listOf(6, 12, 12, 24)

    private fun reachable(maze: Maze, from: Cell): Set<Cell> {
        val seen = mutableSetOf(from)
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val cell = queue.removeFirst()
            maze.openings.filter { cell == it.a || cell == it.b }
                .map { if (it.a == cell) it.b else it.a }
                .filter { seen.add(it) }
                .forEach { queue.add(it) }
        }
        return seen
    }

    @Test
    fun everyCellIsReachableByExactlyOnePath() {
        repeat(50) { seed ->
            val maze = generateMaze(sectors, Random(seed))
            val cellCount = sectors.sum() + 1
            assertEquals(cellCount, reachable(maze, CENTER).size)
            assertEquals(cellCount - 1, maze.openings.size)
        }
    }

    @Test
    fun startIsNeverTheHole() {
        allCells(sectors).forEach { goal ->
            assertTrue(generateMaze(sectors, Random(3), goal).start != goal)
        }
    }

    @Test
    fun marbleStartsClearOfEveryWall() {
        repeat(50) { seed ->
            val maze = generateMaze(sectors, Random(seed))
            val start = maze.cellCentre(maze.start)
            maze.walls.forEach { wall ->
                val p = wall.closestPoint(start)
                assertTrue(hypot(start.x - p.x, start.y - p.y) > MARBLE_RADIUS + WALL_HALF_WIDTH)
            }
        }
    }

    @Test
    fun marbleNeverLeavesTheBoard() {
        val maze = generateMaze(sectors, Random(1))
        val random = Random(2)
        var marble = Marble(maze.cellCentre(maze.start))
        var tilt = Vec(1f, 0f)
        repeat(6000) { frame ->
            if (frame % 20 == 0) tilt = Vec(random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1)
            marble = step(marble, tilt, maze.walls, 1f / 60f).marble
            assertTrue(marble.position.length() <= 1f - MARBLE_RADIUS)
        }
    }

    @Test
    fun marbleCannotCrossAWallEvenAtFullTiltAndSlowFrames() {
        val wall = Wall.Radial(angle = 0f, fromRadius = 0.2f, toRadius = 0.9f)
        var marble = Marble(Vec(0.5f, 0.2f))
        repeat(600) {
            marble = step(marble, Vec(0f, -1f), listOf(wall), 0.05f).marble
            assertTrue(marble.position.y > 0f)
        }
    }

    @Test
    fun flatWatchLeavesAStillMarbleStill() {
        val marble = Marble(Vec(0.5f, 0.5f))
        assertEquals(marble.position, step(marble, Vec(0f, 0f), emptyList(), 0.016f).marble.position)
    }

    @Test
    fun goalIsDetectedOnlyAtTheHole() {
        val hole = Vec(0.5f, 0.3f)
        assertTrue(isAtGoal(Marble(Vec(0.52f, 0.31f)), hole))
        assertTrue(!isAtGoal(Marble(Vec(0f, 0f)), hole))
    }
}
