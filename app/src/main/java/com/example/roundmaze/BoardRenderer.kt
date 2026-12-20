package com.example.roundmaze

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI

private const val BOARD_SCALE = 0.93f
private const val WALL_HEIGHT = 0.045f
private const val EXTRUSION_LAYERS = 8
private const val PAD_RADIUS = 0.055f

private val FloorLight = Color(0xFF1D3552)
private val FloorDark = Color(0xFF060A14)
private val GoldShadowed = Color(0xFF4A3210)
private val GoldSide = Color(0xFF8C6420)
private val Gold = Color(0xFFD9AE52)
private val GoldLight = Color(0xFFFFF0C2)
private val Night = Color(0xFF010205)
private val LampGlow = Color(0xFFFFB45E)

private fun Float.degrees() = this * 180f / PI.toFloat()

private class Board(val centre: Offset, val radius: Float) {
    fun point(v: Vec) = centre + Offset(v.x * radius, v.y * radius)
    fun circle(r: Float) = Rect(centre, r * radius)
}

private fun Board.wallPath(walls: List<Wall>) = Path().apply {
    walls.forEach { wall ->
        when (wall) {
            is Wall.Arc -> {
                val sweep = (wall.toAngle - wall.fromAngle).degrees()
                addArc(circle(wall.radius), wall.fromAngle.degrees(), sweep)
            }
            is Wall.Radial -> {
                val from = point(polar(wall.fromRadius, wall.angle))
                val to = point(polar(wall.toRadius, wall.angle))
                moveTo(from.x, from.y)
                lineTo(to.x, to.y)
            }
        }
    }
}

private fun Board.cellsPath(maze: Maze, cells: Set<Cell>) = Path().apply {
    cells.forEach { cell ->
        val inner = HUB_RADIUS + cell.ring * maze.ringWidth
        val sweep = 360f / maze.sectors[cell.ring]
        val from = cell.sector * sweep
        arcTo(circle(inner + maze.ringWidth), from, sweep, forceMoveTo = true)
        arcTo(circle(inner), from + sweep, -sweep, forceMoveTo = false)
        close()
    }
}

/** Builds paths and brushes once per maze; the returned draw block runs every frame. */
fun CacheDrawScope.drawBoard(
    maze: Maze,
    features: Features,
    game: () -> Game,
    tilt: () -> Vec,
    glow: () -> Float,
    swirl: () -> Float,
): DrawResult {
    val board = Board(Offset(size.width / 2, size.height / 2), size.minDimension / 2 * BOARD_SCALE)
    val walls = board.wallPath(maze.walls)
    val wallWidth = WALL_HALF_WIDTH * 2 * board.radius
    val floor = Brush.radialGradient(
        listOf(FloorLight, FloorDark),
        center = board.centre - Offset(board.radius * 0.3f, board.radius * 0.4f),
        radius = board.radius * 1.5f,
    )
    val bezel = Brush.sweepGradient(
        listOf(GoldSide, GoldLight, GoldShadowed, Gold, GoldShadowed, GoldLight, GoldSide),
        center = board.centre,
    )
    val wallTop = Brush.linearGradient(
        listOf(GoldLight, Gold, GoldSide, Gold),
        start = board.point(Vec(-0.8f, -0.8f)),
        end = board.point(Vec(0.8f, 0.8f)),
    )

    // Built once around the board centre, then slid along with the marble.
    val hole = board.point(maze.cellCentre(maze.goal))
    val darkness = Brush.radialGradient(
        0f to Color.Transparent,
        0.45f to Night.copy(alpha = 0.15f),
        0.75f to Night.copy(alpha = 0.75f),
        1f to Night,
        center = board.centre,
        radius = board.radius,
    )
    val lamp = Brush.radialGradient(
        listOf(LampGlow.copy(alpha = 0.22f), Color.Transparent),
        center = board.centre,
        radius = board.radius * 0.7f,
    )
    val ball = MercuryBall(board.centre, MARBLE_RADIUS * board.radius)
    val enemy = CharcoalBall(board.centre, MARBLE_RADIUS * board.radius)
    val gate = features.gateWall?.let { board.wallPath(listOf(it)) }
    val pads = features.pads?.toList().orEmpty().map { board.point(maze.cellCentre(it)) }
    val key = features.key?.let { board.point(maze.cellCentre(it)) }
    val ballSize = MARBLE_RADIUS * board.radius
    val ice = board.cellsPath(maze, features.ice)
    val glints = features.ice.map { board.point(maze.cellCentre(it)) }
    val floorArea = Path().apply { addOval(board.circle(1f)) }

    return onDrawBehind {
        val lean = tilt()
        val marble = game().marble
        val position = marble.position
        val fromCentre = board.point(position) - board.centre
        val pulse = glow()
        drawCircle(floor, board.radius, board.centre)
        drawIce(ice, glints, ballSize)
        drawHole(hole, board.radius * HOLE_RADIUS, pulse)
        drawWalls(board, walls, wallWidth, wallTop, lean)
        val reach = lanternRadius((position - game().hole).length())
        // Everything below is drawn before the darkness, so only the light reveals it.
        pads.forEach { drawPad(it, board.radius * PAD_RADIUS, pulse, swirl()) }
        if (gate != null && !game().isGateOpen) {
            translate(0f, -WALL_HEIGHT * board.radius) { drawGate(gate, wallWidth) }
        }
        if (key != null && !game().hasKey) drawKey(key, ballSize * 0.9f)
        game().hunter?.let { hunter ->
            val ground = board.point(hunter.position)
            drawBallShadow(ground, MARBLE_RADIUS * board.radius, lean)
            val raised = ground - Offset(0f, MARBLE_RADIUS * board.radius * 0.45f)
            with(enemy) { draw(raised, hunter.isAwake) }
        }
        clipPath(floorArea) {
            translate(fromCentre.x, fromCentre.y) {
                scale(reach, pivot = board.centre) {
                    drawCircle(darkness, board.radius * 2f / reach, board.centre)
                    drawCircle(lamp, board.radius, board.centre)
                }
            }
        }
        drawCircle(bezel, board.radius * 1.035f, board.centre, alpha = 0.3f, style = Stroke(board.radius * 0.07f))
        drawBallShadow(board.point(position), MARBLE_RADIUS * board.radius, lean)
        val lifted = board.point(position) - Offset(0f, MARBLE_RADIUS * board.radius * 0.45f)
        with(ball) { draw(lifted, marble.velocity, lean) }
        // The key rides above the ball until it has been used.
        if (game().hasKey && !game().isGateOpen) drawKey(lifted - Offset(0f, ballSize * 2.1f), ballSize * 0.6f)
    }
}

private fun DrawScope.drawHole(centre: Offset, radius: Float, glow: Float) {
    val halo = radius * (1.5f + glow * 0.35f)
    drawCircle(
        Brush.radialGradient(
            listOf(Gold.copy(alpha = 0.55f), Color.Transparent),
            center = centre,
            radius = halo,
        ),
        halo,
        centre,
    )
    drawCircle(
        Brush.radialGradient(
            listOf(Color.Black, Color(0xFF241A08)),
            center = centre + Offset(0f, radius * 0.25f),
            radius = radius,
        ),
        radius,
        centre,
    )
    drawCircle(Gold, radius, centre, style = Stroke(radius * 0.12f))
}

private fun DrawScope.drawWalls(board: Board, walls: Path, width: Float, top: Brush, lean: Vec) {
    val height = WALL_HEIGHT * board.radius
    val stroke = Stroke(width, cap = StrokeCap.Round)
    // The shadow slides away from the side the watch is tipped towards.
    translate(height * (0.6f + lean.x), height * (1.2f + lean.y)) {
        drawPath(walls, Color.Black.copy(alpha = 0.5f), style = Stroke(width * 1.3f, cap = StrokeCap.Round))
    }
    repeat(EXTRUSION_LAYERS) { layer ->
        val t = layer / EXTRUSION_LAYERS.toFloat()
        translate(0f, -height * t) {
            drawPath(walls, lerp(GoldShadowed, GoldSide, t), style = stroke)
        }
    }
    translate(0f, -height) {
        drawPath(walls, top, style = stroke)
        drawPath(walls, GoldLight.copy(alpha = 0.6f), style = Stroke(width * 0.25f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawBallShadow(floorPoint: Offset, radius: Float, lean: Vec) {
    drawOval(
        Color.Black.copy(alpha = 0.55f),
        topLeft = floorPoint + Offset(radius * (lean.x * 0.6f - 0.7f), radius * (lean.y * 0.6f - 0.3f)),
        size = Size(radius * 2f, radius * 1.5f),
    )
}
