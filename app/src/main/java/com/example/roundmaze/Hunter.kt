package com.example.roundmaze

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sign
import kotlin.random.Random

const val HUNT_FIRST_LEVEL = 20
private const val SLOWEST = 0.14f
private const val SPEED_PER_LEVEL = 0.012f
private const val SPAWN_DISTANCE = 0.65f
private const val CATCH_DISTANCE = MARBLE_RADIUS * 1.85f
private const val TAU = (2 * PI).toFloat()
private const val NOTHING = 0.0001f

/** Board radii per second; constant within a level and far below the player's top speed. */
fun hunterSpeed(level: Int) = SLOWEST + (level - HUNT_FIRST_LEVEL) * SPEED_PER_LEVEL

data class Polar(val radius: Float, val angle: Float) {
    fun toVec() = polar(radius, angle)
}

/**
 * The charcoal ball. It moves only along corridors: round a ring or straight
 * between rings. [cell] is where its current [route] ends.
 */
data class Hunter(
    val cell: Cell,
    val at: Polar,
    val route: List<Polar> = emptyList(),
    val isAwake: Boolean = false,
    val previous: Cell = cell,
    val unseenFor: Float = 0f,
) {
    val position: Vec get() = at.toVec()
}

fun isCaught(marble: Marble, hunter: Hunter) = (marble.position - hunter.position).length() < CATCH_DISTANCE

private fun Maze.polarCentre(cell: Cell): Polar =
    if (cell == CENTER) Polar(0f, 0f) else Polar(
        HUB_RADIUS + (cell.ring + 0.5f) * ringWidth,
        (cell.sector + 0.5f) * TAU / sectors[cell.ring],
    )

private fun Maze.cellAt(point: Vec): Cell {
    val radius = point.length()
    if (radius < HUB_RADIUS) return CENTER
    val ring = ((radius - HUB_RADIUS) / ringWidth).toInt().coerceAtMost(sectors.lastIndex)
    val turn = atan2(point.y, point.x).mod(TAU) / TAU
    return Cell(ring, (turn * sectors[ring]).toInt().coerceAtMost(sectors[ring] - 1))
}

/** A new enemy somewhere far from the start and off the route from there to the hole. */
fun spawnHunter(maze: Maze, random: Random, key: Cell? = null): Hunter {
    val start = maze.cellCentre(maze.start)
    val open = allCells(maze.sectors).filter { it != maze.goal && it != maze.start && it != key }
    val needed = listOfNotNull(maze.goal, key)
    fun distance(cell: Cell) = (maze.cellCentre(cell) - start).length()
    val fair = open.filter { cell ->
        distance(cell) > SPAWN_DISTANCE && needed.all { maze.pathExists(maze.start, it, cell) }
    }
    val cell = if (fair.isEmpty()) open.maxBy { distance(it) } else fair.random(random)
    return Hunter(cell, maze.polarCentre(cell))
}

private fun Maze.pathExists(from: Cell, to: Cell, avoiding: Cell): Boolean {
    val seen = mutableSetOf(from, avoiding)
    var edge = listOf(from)
    while (edge.isNotEmpty() && to !in edge) {
        edge = edge.flatMap { neighbours(it) }.filter { seen.add(it) }
    }
    return to in edge
}

/** The neighbour of [from] that lies on a shortest path to [to]. */
private fun Maze.nextStep(from: Cell, to: Cell): Cell {
    val seen = mutableSetOf(to)
    var edge = listOf(to)
    while (edge.isNotEmpty()) {
        val next = mutableListOf<Cell>()
        for (cell in edge) {
            for (neighbour in neighbours(cell)) {
                if (neighbour == from) return cell
                if (seen.add(neighbour)) next += neighbour
            }
        }
        edge = next
    }
    return from
}

/** Corridor waypoints from the centre of [from] to the centre of the adjoining [to]. */
private fun Maze.waypoints(from: Cell, to: Cell): List<Polar> {
    val start = polarCentre(from)
    val end = polarCentre(to)
    return when {
        to.ring == from.ring -> listOf(end)
        to.ring > from.ring -> listOf(Polar(start.radius, end.angle), end)
        else -> listOf(Polar(end.radius, start.angle), end)
    }
}

/** Moves round the ring first, then in or out; returns the new point and the unused distance. */
private fun travel(from: Polar, to: Polar, distance: Float): Pair<Polar, Float> {
    var left = distance
    var angle = from.angle
    if (from.radius < NOTHING) angle = to.angle
    if (from.radius >= NOTHING && to.radius >= NOTHING) {
        val turn = (to.angle - angle + PI.toFloat()).mod(TAU) - PI.toFloat()
        val arc = abs(turn) * from.radius
        if (arc > left) return Polar(from.radius, angle + sign(turn) * left / from.radius) to 0f
        angle = to.angle
        left -= arc
    }
    val climb = to.radius - from.radius
    if (abs(climb) > left) return Polar(from.radius + sign(climb) * left, angle) to 0f
    return Polar(to.radius, angle) to left - abs(climb)
}

/** Advances [distance] along the corridors towards [target]. */
fun Hunter.chase(maze: Maze, target: Vec, distance: Float) = follow(distance) { it.plan(maze, target) }

/** Roams [distance] through the maze, turning back only when there is no other way. */
fun Hunter.wander(maze: Maze, distance: Float, random: Random) = follow(distance) { hunter ->
    val ways = maze.neighbours(hunter.cell)
    // A locked gate can seal the enemy into a single cell; then it just waits there.
    val next = ways.filter { it != hunter.previous }.ifEmpty { ways }.randomOrNull(random) ?: hunter.cell
    // Back to the middle first: after a chase it may be off centre.
    val route = listOf(maze.polarCentre(hunter.cell)) + maze.waypoints(hunter.cell, next)
    hunter.copy(cell = next, previous = hunter.cell, route = route)
}

/** Moves along the route, asking [plan] for more whenever it runs out. */
private fun Hunter.follow(distance: Float, plan: (Hunter) -> Hunter): Hunter {
    var hunter = this
    var left = distance
    // Bounded so a target already reached cannot spin here for ever.
    repeat(8) {
        if (left <= NOTHING) return hunter
        if (hunter.route.isEmpty()) hunter = plan(hunter)
        val (at, unused) = travel(hunter.at, hunter.route.first(), left)
        val arrived = unused > 0f
        hunter = hunter.copy(at = at, route = if (arrived) hunter.route.drop(1) else hunter.route)
        left = unused
    }
    return hunter
}

private fun Hunter.plan(maze: Maze, target: Vec): Hunter {
    val goal = maze.cellAt(target)
    if (goal == cell) return copy(route = listOf(Polar(target.length(), atan2(target.y, target.x))))
    val next = maze.nextStep(cell, goal)
    // Back to the middle of this cell first, so the way through is clear.
    return copy(cell = next, route = listOf(maze.polarCentre(cell)) + maze.waypoints(cell, next))
}
