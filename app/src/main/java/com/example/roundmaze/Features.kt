package com.example.roundmaze

const val GATE_FIRST_LEVEL = 6
const val TELEPORT_FIRST_LEVEL = 11

/** Where along the way to the hole the gate is preferably put (0 = start, 1 = hole). */
private const val GATE_POSITION = 0.65f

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

/** The gate, key and teleports for [level]; the same every time the level is played. */
fun featuresFor(level: Int, maze: Maze): Features {
    if (level < GATE_FIRST_LEVEL) return Features()
    val route = maze.route(maze.start, maze.goal)
    val preferred = (route.size - 1) * GATE_POSITION
    val wantsPads = level >= TELEPORT_FIRST_LEVEL

    val options = route.zipWithNext()
        .withIndex()
        .sortedBy { kotlin.math.abs(it.index - preferred) }
        .asSequence()
        .mapNotNull { (_, step) -> gateAt(maze, step.first, step.second, route.toSet(), wantsPads) }
    return options.firstOrNull { !wantsPads || it.pads != null } ?: options.firstOrNull() ?: Features()
}

private fun gateAt(maze: Maze, from: Cell, to: Cell, route: Set<Cell>, wantsPads: Boolean): Features? {
    val gate = maze.openings.first { (it.a == from && it.b == to) || (it.a == to && it.b == from) }
    val wall = wallFor(maze.sectors, gate)
    val shut = maze.copy(openings = maze.openings - gate, walls = maze.walls + wall)

    // Hide the key off the direct route, preferably at the end of a side branch.
    val reachable = shut.distancesFrom(maze.start)
    val spots = reachable.keys.filter { it != maze.start && it != maze.goal && it !in route }
    val key = spots.filter { maze.neighbours(it).size == 1 }.ifEmpty { spots }
        .maxByOrNull { reachable.getValue(it) }
        ?: return null

    val pads = if (wantsPads) padsFor(maze, shut, setOf(maze.start, maze.goal, key)) else null
    return Features(key, gate, wall, shut, pads)
}
