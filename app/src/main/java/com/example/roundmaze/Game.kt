package com.example.roundmaze

import kotlin.random.Random

/** Tilt, in m/s² away from the neutral wrist position, that gives full speed. */
private const val FULL_TILT = 4.5f

data class Game(
    val level: Int,
    val maze: Maze,
    val marble: Marble,
    val seconds: Float = 0f,
    val won: Boolean = false,
)

fun newGame(level: Int, random: Random = Random.Default): Game {
    val sectors = if (level == 1) listOf(6, 12, 12) else listOf(6, 12, 12, 24)
    val maze = generateMaze(sectors, random)
    return Game(level, maze, Marble(maze.cellCentre(maze.start)))
}

data class Frame(val game: Game, val impact: Float)

fun advance(game: Game, tilt: Vec, seconds: Float): Frame {
    if (game.won) return Frame(game, 0f)
    val result = step(game.marble, tilt, game.maze.walls, seconds)
    val next = game.copy(
        marble = result.marble,
        seconds = game.seconds + seconds,
        won = isAtGoal(result.marble),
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
