package com.example.roundmaze

import kotlin.random.Random

const val GATE_FIRST_LEVEL = 6
const val TELEPORT_FIRST_LEVEL = 11
const val ICE_FIRST_LEVEL = 16
const val ICE_LAST_LEVEL = 19

// Some ice lies on the way to the hole, so it cannot simply be avoided.
private const val ICE_CELLS_ON_ROUTE = 4
private const val ICE_CELLS_ELSEWHERE = 5

/**
 * The extras of one level. [shutMaze] is the maze as it is while the gate is
 * locked: one opening fewer and one wall more.
 */
data class Features(
    val key: Cell? = null,
    val gate: Passage? = null,
    val gateWall: Wall? = null,
    val shutMaze: Maze? = null,
    val pads: Pair<Cell, Cell>? = null,
    val ice: Set<Cell> = emptySet(),
)

/** Path length from [from] to every cell it can reach. */
private fun Maze.distancesFrom(from: Cell): Map<Cell, Int> {
    val distances = mutableMapOf(from to 0)
    var edge = listOf(from)
    var steps = 0
    while (edge.isNotEmpty()) {
        steps++
        edge = edge.flatMap { neighbours(it) }.filter { it !in distances }.distinct()
        edge.forEach { distances[it] = steps }
    }
    return distances
}

private fun Maze.route(from: Cell, to: Cell): List<Cell> {
    val distances = distancesFrom(to)
    return generateSequence(from) { cell ->
        if (cell == to) null else neighbours(cell).minBy { distances.getValue(it) }
    }.toList()
}

/** Two dead ends as far apart as possible, both on the same side of the gate. */
private fun padsFor(maze: Maze, shut: Maze, taken: Set<Cell>): Pair<Cell, Cell>? {
    val ends = allCells(maze.sectors).filter { it !in taken && maze.neighbours(it).size == 1 }
    val startSide = shut.distancesFrom(maze.start).keys
    return ends.partition { it in startSide }.toList()
        .flatMap { side ->
            side.flatMapIndexed { index, first ->
                val distances = shut.distancesFrom(first)
                side.drop(index + 1).map { second -> (first to second) to distances.getValue(second) }
            }
        }
        .maxByOrNull { it.second }
        ?.first
}

/** Frozen cells, never under the start, the hole, the key or a teleport. */
private fun iceFor(level: Int, maze: Maze, route: List<Cell>, features: Features): Set<Cell> {
    if (level !in ICE_FIRST_LEVEL..ICE_LAST_LEVEL) return emptySet()
    val taken = setOfNotNull(CENTER, maze.start, maze.goal, features.key) + features.pads?.toList().orEmpty()
    val random = Random(level)
    val (onRoute, elsewhere) = allCells(maze.sectors).filter { it !in taken }.partition { it in route }
    return (onRoute.shuffled(random).take(ICE_CELLS_ON_ROUTE) + elsewhere.shuffled(random).take(ICE_CELLS_ELSEWHERE))
        .toSet()
}

/** The gate, key, teleports and ice for [level]; the same every time the level is played. */
fun featuresFor(level: Int, maze: Maze): Features {
    if (level < GATE_FIRST_LEVEL) return Features()
    val route = maze.route(maze.start, maze.goal)
    val wantsPads = level >= TELEPORT_FIRST_LEVEL

    // Nearest the hole first: the gate belongs on the doorway of the hole.
    val options = route.zipWithNext()
        .asReversed()
        .asSequence()
        .mapNotNull { (from, to) -> gateAt(maze, from, to, route.toSet(), wantsPads) }
    val features = options.firstOrNull { !wantsPads || it.pads != null } ?: options.firstOrNull() ?: Features()
    return features.copy(ice = iceFor(level, maze, route, features))
}

private fun gateAt(maze: Maze, from: Cell, to: Cell, route: Set<Cell>, wantsPads: Boolean): Features? {
    val gate = maze.openings.first { (it.a == from && it.b == to) || (it.a == to && it.b == from) }
    val wall = wallFor(maze.sectors, gate)
    val shut = maze.copy(openings = maze.openings - gate, walls = maze.walls + wall)

    // Hide the key off the direct route, preferably at the end of a side branch.
    val reachable = shut.distancesFrom(maze.start)
    val spots = reachable.keys
        .filter { it != maze.start && it != maze.goal && it !in route }
        .sortedWith(
            compareByDescending<Cell> { maze.neighbours(it).size == 1 }.thenByDescending { reachable.getValue(it) },
        )

    // Where dead ends are scarce the key gives one up, so the teleports still fit.
    val choices = spots.asSequence().map { key ->
        key to if (wantsPads) padsFor(maze, shut, setOf(maze.start, maze.goal, key)) else null
    }
    val (key, pads) = choices.firstOrNull { !wantsPads || it.second != null }
        ?: choices.firstOrNull()
        ?: return null
    return Features(key, gate, wall, shut, pads)
}
