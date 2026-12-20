package com.example.roundmaze

import kotlin.random.Random

/** Tilt, in m/s² away from the neutral wrist position, that gives full speed. */
private const val FULL_TILT = 4.5f

const val TOTAL_LEVELS = 30
private const val EASY_LEVELS = 5
private const val HOLE_SHUFFLE_SEED = 7

private const val LIGHT_NEAR = 0.2f
private const val LIGHT_FAR = 0.52f
private const val FULL_LIGHT_DISTANCE = 1.2f

/** The light reach (fraction of the board radius): it closes in as the marble nears the hole. */
fun lanternRadius(distanceToHole: Float) =
    LIGHT_NEAR + (LIGHT_FAR - LIGHT_NEAR) * (distanceToHole / FULL_LIGHT_DISTANCE).coerceIn(0f, 1f)

fun sectorsFor(level: Int) = if (level <= EASY_LEVELS) listOf(6, 12, 12) else listOf(6, 12, 12, 24)

/** Each level has its own hole position. */
fun holeFor(level: Int): Cell {
    val cells = allCells(sectorsFor(level)).shuffled(Random(HOLE_SHUFFLE_SEED))
    return cells[(level - 1) % cells.size]
}

fun nextLevel(level: Int) = if (level >= TOTAL_LEVELS) 1 else level + 1

data class Game(
    val level: Int,
    val maze: Maze,
    val marble: Marble,
    val seconds: Float = 0f,
    val won: Boolean = false,
) {
    val hole: Vec get() = maze.cellCentre(maze.goal)
}

/** Seeded by level, so a level is the same maze every time it is played. */
fun newGame(level: Int, random: Random = Random(level)): Game {
    val maze = generateMaze(sectorsFor(level), random, holeFor(level))
    return Game(level, maze, Marble(maze.cellCentre(maze.start)))
}

data class Frame(val game: Game, val impact: Float)

fun advance(game: Game, tilt: Vec, seconds: Float): Frame {
    if (game.won) return Frame(game, 0f)
    val result = step(game.marble, tilt, game.maze.walls, seconds)
    val next = game.copy(
        marble = result.marble,
        seconds = game.seconds + seconds,
        won = isAtGoal(result.marble, game.hole),
    )
    return Frame(next, result.impact)
}

/**
 * Turns gravity sensor readings into screen-space tilt (+x right, +y down),
 * measured from [neutral] so the player never has to hold the watch flat.
 */
fun tiltFrom(reading: Vec, neutral: Vec) = Vec(
    ((neutral.x - reading.x) / FULL_TILT).coerceIn(-1f, 1f),
    ((reading.y - neutral.y) / FULL_TILT).coerceIn(-1f, 1f),
)
