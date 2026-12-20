package com.example.roundmaze

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// All lengths are fractions of the board radius; (0,0) is the centre, +y points down.
/** Radius of the round cell in the middle of the board. */
const val HUB_RADIUS = 0.22f
const val HOLE_RADIUS = 0.075f
const val WALL_HALF_WIDTH = 0.017f
const val MARBLE_RADIUS = 0.052f
private const val TAU = (2 * PI).toFloat()

data class Vec(val x: Float, val y: Float) {
    operator fun plus(o: Vec) = Vec(x + o.x, y + o.y)
    operator fun minus(o: Vec) = Vec(x - o.x, y - o.y)
    operator fun times(s: Float) = Vec(x * s, y * s)
    fun dot(o: Vec) = x * o.x + y * o.y
    fun length() = hypot(x, y)
}

fun polar(radius: Float, angle: Float) = Vec(radius * cos(angle), radius * sin(angle))

data class Cell(val ring: Int, val sector: Int)

val CENTER = Cell(-1, 0)

data class Passage(val a: Cell, val b: Cell)

sealed interface Wall {
    fun closestPoint(p: Vec): Vec

    /** Part of a circle, running from [fromAngle] to [toAngle] (radians). */
    data class Arc(val radius: Float, val fromAngle: Float, val toAngle: Float) : Wall {
        override fun closestPoint(p: Vec): Vec {
            val angle = atan2(p.y, p.x)
            val offset = (angle - fromAngle).mod(TAU)
            val sweep = toAngle - fromAngle
            if (offset <= sweep) return polar(radius, angle)
            val pastEnd = offset - sweep
            val beforeStart = TAU - offset
            return polar(radius, if (pastEnd < beforeStart) toAngle else fromAngle)
        }
    }

    /** A spoke pointing away from the centre. */
    data class Radial(val angle: Float, val fromRadius: Float, val toRadius: Float) : Wall {
        override fun closestPoint(p: Vec): Vec {
            val direction = polar(1f, angle)
            return direction * p.dot(direction).coerceIn(fromRadius, toRadius)
        }
    }
}

data class Maze(
    val sectors: List<Int>,
    val openings: Set<Passage>,
    val walls: List<Wall>,
    val start: Cell,
    val goal: Cell,
) {
    val ringWidth = (1f - HUB_RADIUS) / sectors.size

    private val links: Map<Cell, List<Cell>> = (openings.map { it.a to it.b } + openings.map { it.b to it.a })
        .groupBy({ it.first }, { it.second })

    /** Cells reachable from [cell] in one step. */
    fun neighbours(cell: Cell): List<Cell> = links[cell].orEmpty()

    fun cellCentre(cell: Cell): Vec = if (cell == CENTER) Vec(0f, 0f) else polar(
        HUB_RADIUS + (cell.ring + 0.5f) * ringWidth,
        (cell.sector + 0.5f) * TAU / sectors[cell.ring],
    )
}

fun allCells(sectors: List<Int>): List<Cell> =
    listOf(CENTER) + sectors.indices.flatMap { ring -> (0 until sectors[ring]).map { Cell(ring, it) } }

/** [sectors] lists cells per ring, innermost first; each must be a multiple of the one before. */
fun generateMaze(sectors: List<Int>, random: Random, goal: Cell = CENTER, hasLoops: Boolean = false): Maze {
    val passages = allPassages(sectors)
    val neighbours = (passages.map { it.a to it } + passages.map { it.b to it })
        .groupBy({ it.first }, { it.second })

    // Randomised depth-first carve; the mutable stack and sets never leave this function.
    val openings = mutableSetOf<Passage>()
    val visited = mutableSetOf(CENTER)
    val stack = ArrayDeque(listOf(CENTER))
    while (stack.isNotEmpty()) {
        val cell = stack.last()
        val choices = neighbours.getValue(cell).filter { it.other(cell) !in visited }
        if (choices.isEmpty()) {
            stack.removeLast()
            continue
        }
        val passage = choices.random(random)
        val next = passage.other(cell)
        openings += passage
        visited += next
        stack.addLast(next)
    }

    val carved = if (hasLoops) withoutDeadEnds(openings, neighbours, random) else openings
    val start = farthestFrom(goal, carved)
    return Maze(sectors, carved, wallsFor(sectors, passages - carved), start, goal)
}

/** Opens one more wall from every dead end, so there is always another way round. */
private fun withoutDeadEnds(
    openings: Set<Passage>,
    neighbours: Map<Cell, List<Passage>>,
    random: Random,
): Set<Passage> = neighbours.keys.shuffled(random).fold(openings) { open, cell ->
    val all = neighbours.getValue(cell)
    if (all.count { it in open } > 1) open else open + all.filter { it !in open }.random(random)
}

/** The cell with the longest path to [from], so every level starts as far from the hole as possible. */
private fun farthestFrom(from: Cell, openings: Set<Passage>): Cell {
    val seen = mutableSetOf(from)
    var edge = listOf(from)
    while (true) {
        val next = edge.flatMap { cell ->
            openings.filter { it.a == cell || it.b == cell }.map { it.other(cell) }
        }.filter { seen.add(it) }
        if (next.isEmpty()) return edge.first()
        edge = next
    }
}

private fun Passage.other(cell: Cell) = if (a == cell) b else a

private fun allPassages(sectors: List<Int>): Set<Passage> = sectors.indices.flatMap { ring ->
    val count = sectors[ring]
    (0 until count).flatMap { sector ->
        val cell = Cell(ring, sector)
        val inward = if (ring == 0) CENTER else Cell(ring - 1, sector / (count / sectors[ring - 1]))
        listOf(Passage(cell, inward), Passage(cell, Cell(ring, (sector + 1) % count)))
    }
}.toSet()

private fun wallsFor(sectors: List<Int>, closed: Set<Passage>): List<Wall> {
    val width = (1f - HUB_RADIUS) / sectors.size
    val inner = closed.map { (a, b) ->
        val step = TAU / sectors[a.ring]
        val innerRadius = HUB_RADIUS + a.ring * width
        if (b.ring == a.ring) {
            Wall.Radial((a.sector + 1) * step, innerRadius, innerRadius + width)
        } else {
            Wall.Arc(innerRadius, a.sector * step, (a.sector + 1) * step)
        }
    }
    return inner + Wall.Arc(1f, 0f, TAU)
}
