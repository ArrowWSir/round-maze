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
// How far into the light something has to be before the player can really make it out.
private const val SIGHT = 0.75f
private const val PICKUP_DISTANCE = 0.085f
// Slack so that resting against the gate counts as touching it.
private const val TOUCH_SLACK = 0.012f
// How long the enemy keeps hunting after the player last saw it.
const val GIVE_UP_SECONDS = 4f

/** The light reach (fraction of the board radius): it closes in as the marble nears the hole. */
fun lanternRadius(distanceToHole: Float) =
    LIGHT_NEAR + (LIGHT_FAR - LIGHT_NEAR) * (distanceToHole / FULL_LIGHT_DISTANCE).coerceIn(0f, 1f)

fun sectorsFor(level: Int) = if (level <= EASY_LEVELS) listOf(6, 12, 12) else listOf(6, 12, 12, 24)

/** Each level has its own hole position. */
fun holeFor(level: Int): Cell {
    val cells = allCells(sectorsFor(level)).shuffled(Random(HOLE_SHUFFLE_SEED))
    return cells[(level - 1) % cells.size]
}

data class Game(
    val level: Int,
    val maze: Maze,
    val marble: Marble,
    val seconds: Float = 0f,
    val won: Boolean = false,
    val hunter: Hunter? = null,
    val caught: Boolean = false,
    val features: Features = Features(),
    val hasKey: Boolean = false,
    val isGateOpen: Boolean = false,
    // False right after a jump, until the marble has left both pads.
    val isPadReady: Boolean = true,
) {
    /** The maze as it currently is: with the gate shut until it has been opened. */
    val liveMaze: Maze get() = features.shutMaze?.takeUnless { isGateOpen } ?: maze

    val hole: Vec get() = maze.cellCentre(maze.goal)
}

/**
 * Seeded by level, so a level is the same maze every time it is played.
 * The enemy starts somewhere new on every attempt.
 */
fun newGame(level: Int, random: Random = Random(level), hunterRandom: Random = Random.Default): Game {
    val isHunted = level >= HUNT_FIRST_LEVEL
    val maze = generateMaze(sectorsFor(level), random, holeFor(level))
    val features = featuresFor(level, maze)
    val hunter = if (isHunted) spawnHunter(maze, hunterRandom, features.key) else null
    return Game(level, maze, Marble(maze.cellCentre(maze.start)), hunter = hunter, features = features)
}

data class Frame(val game: Game, val impact: Float)

fun advance(game: Game, tilt: Vec, seconds: Float, random: Random = Random.Default): Frame {
    if (game.won || game.caught) return Frame(game, 0f)
    val result = step(game.marble, tilt, game.liveMaze.walls, seconds) { game.maze.cellAt(it) in game.features.ice }
    val jump = if (game.isPadReady) teleport(game, result.marble) else null
    val marble = jump ?: result.marble
    val hasKey = game.hasKey || game.features.key?.let { isNear(game, marble, it, PICKUP_DISTANCE) } == true
    val won = isAtGoal(marble, game.hole)
    val hunter = game.hunter?.let { hunt(game, it, marble, seconds, random) }
    val next = game.copy(
        marble = marble,
        hasKey = hasKey,
        isGateOpen = game.isGateOpen || (hasKey && touchesGate(game, marble)),
        isPadReady = jump == null && (game.isPadReady || isOffPads(game, marble)),
        seconds = game.seconds + seconds,
        won = won,
        hunter = hunter,
        caught = !won && hunter != null && isCaught(marble, hunter),
    )
    return Frame(next, result.impact)
}

private fun isNear(game: Game, marble: Marble, cell: Cell, distance: Float) =
    (marble.position - game.maze.cellCentre(cell)).length() < distance

/** The marble as it comes out of the other pad, or null if it is not on one. */
private fun teleport(game: Game, marble: Marble): Marble? {
    val (first, second) = game.features.pads ?: return null
    val exit = when {
        isNear(game, marble, first, HOLE_RADIUS * 0.75f) -> second
        isNear(game, marble, second, HOLE_RADIUS * 0.75f) -> first
        else -> return null
    }
    return Marble(game.maze.cellCentre(exit))
}

private fun isOffPads(game: Game, marble: Marble) = game.features.pads?.toList().orEmpty()
    .none { isNear(game, marble, it, HOLE_RADIUS * 1.3f) }

private fun touchesGate(game: Game, marble: Marble): Boolean {
    val wall = game.features.gateWall ?: return false
    val gap = (marble.position - wall.closestPoint(marble.position)).length()
    return gap < MARBLE_RADIUS + WALL_HALF_WIDTH + TOUCH_SLACK
}

/** The enemy roams until the player sees it, and hunts until it has been out of sight too long. */
private fun hunt(game: Game, hunter: Hunter, marble: Marble, seconds: Float, random: Random): Hunter {
    val sight = lanternRadius((marble.position - game.hole).length()) * SIGHT
    val isSeen = (marble.position - hunter.position).length() < sight
    val unseenFor = if (isSeen) 0f else hunter.unseenFor + seconds
    val isAwake = isSeen || (hunter.isAwake && unseenFor < GIVE_UP_SECONDS)
    val updated = hunter.copy(isAwake = isAwake, unseenFor = unseenFor)
    val distance = hunterSpeed(game.level) * seconds
    if (!isAwake) return updated.wander(game.liveMaze, distance, random)
    return updated.chase(game.liveMaze, marble.position, distance)
}

/**
 * Turns gravity sensor readings into screen-space tilt (+x right, +y down),
 * measured from [neutral] so the player never has to hold the watch flat.
 */
fun tiltFrom(reading: Vec, neutral: Vec) = Vec(
    ((neutral.x - reading.x) / FULL_TILT).coerceIn(-1f, 1f),
    ((reading.y - neutral.y) / FULL_TILT).coerceIn(-1f, 1f),
)
