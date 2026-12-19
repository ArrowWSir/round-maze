package com.example.roundmaze

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// All lengths are fractions of the board radius; (0,0) is the centre, +y points down.
const val GOAL_RADIUS = 0.22f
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
) {
    val ringWidth = (1f - GOAL_RADIUS) / sectors.size

    fun cellCentre(cell: Cell): Vec = polar(
        GOAL_RADIUS + (cell.ring + 0.5f) * ringWidth,
        (cell.sector + 0.5f) * TAU / sectors[cell.ring],
    )
}

/** [sectors] lists cells per ring, innermost first; each must be a multiple of the one before. */
fun generateMaze(sectors: List<Int>, random: Random): Maze {
    val passages = allPassages(sectors)
    val neighbours = (passages.map { it.a to it } + passages.map { it.b to it })
        .groupBy({ it.first }, { it.second })

    // Randomised depth-first carve; the mutable stack and sets never leave this function.
    val openings = mutableSetOf<Passage>()
    val depth = mutableMapOf(CENTER to 0)
    val stack = ArrayDeque(listOf(CENTER))
    while (stack.isNotEmpty()) {
        val cell = stack.last()
        val choices = neighbours.getValue(cell).filter { it.other(cell) !in depth }
        if (choices.isEmpty()) {
            stack.removeLast()
            continue
        }
        val passage = choices.random(random)
        val next = passage.other(cell)
        openings += passage
        depth[next] = depth.getValue(cell) + 1
        stack.addLast(next)
    }

    val start = depth.filterKeys { it.ring == sectors.lastIndex }.maxBy { it.value }.key
    return Maze(sectors, openings, wallsFor(sectors, passages - openings), start)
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
    val width = (1f - GOAL_RADIUS) / sectors.size
    val inner = closed.map { (a, b) ->
        val step = TAU / sectors[a.ring]
        val innerRadius = GOAL_RADIUS + a.ring * width
        if (b.ring == a.ring) {
            Wall.Radial((a.sector + 1) * step, innerRadius, innerRadius + width)
        } else {
            Wall.Arc(innerRadius, a.sector * step, (a.sector + 1) * step)
        }
    }
    return inner + Wall.Arc(1f, 0f, TAU)
}
