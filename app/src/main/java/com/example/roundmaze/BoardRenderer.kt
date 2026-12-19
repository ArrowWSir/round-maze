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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI

private const val BOARD_SCALE = 0.93f
private const val WALL_HEIGHT = 0.045f
private const val EXTRUSION_LAYERS = 8

private val FloorLight = Color(0xFF1D3552)
private val FloorDark = Color(0xFF060A14)
private val GoldShadowed = Color(0xFF4A3210)
private val GoldSide = Color(0xFF8C6420)
private val Gold = Color(0xFFD9AE52)
private val GoldLight = Color(0xFFFFF0C2)
private val Ruby = Color(0xFFD81E46)
private val RubyDark = Color(0xFF4A0414)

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

/** Builds paths and brushes once per maze; the returned draw block runs every frame. */
fun CacheDrawScope.drawBoard(maze: Maze, game: () -> Game, tilt: () -> Vec, glow: () -> Float): DrawResult {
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

    return onDrawBehind {
        val lean = tilt()
        drawCircle(floor, board.radius, board.centre)
        drawGoal(board, glow())
        drawWalls(board, walls, wallWidth, wallTop, lean)
        drawCircle(bezel, board.radius * 1.035f, board.centre, style = Stroke(board.radius * 0.07f))
        drawMarble(board, game().marble.position, lean)
    }
}

private fun DrawScope.drawGoal(board: Board, glow: Float) {
    val radius = GOAL_RADIUS * board.radius * 0.7f
    val halo = radius * (1.5f + glow * 0.35f)
    drawCircle(
        Brush.radialGradient(
            listOf(Gold.copy(alpha = 0.55f), Color.Transparent),
            center = board.centre,
            radius = halo,
        ),
        halo,
        board.centre,
    )
    drawCircle(
        Brush.radialGradient(
            listOf(Color.Black, Color(0xFF241A08)),
            center = board.centre + Offset(0f, radius * 0.25f),
            radius = radius,
        ),
        radius,
        board.centre,
    )
    drawCircle(Gold, radius, board.centre, style = Stroke(radius * 0.12f))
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

private fun DrawScope.drawMarble(board: Board, position: Vec, lean: Vec) {
    val radius = MARBLE_RADIUS * board.radius
    val floorPoint = board.point(position)
    val centre = floorPoint - Offset(0f, radius * 0.45f)
    drawOval(
        Color.Black.copy(alpha = 0.55f),
        topLeft = floorPoint + Offset(radius * (lean.x * 0.6f - 0.7f), radius * (lean.y * 0.6f - 0.3f)),
        size = Size(radius * 2f, radius * 1.5f),
    )
    val light = centre - Offset(radius * (0.35f + lean.x * 0.25f), radius * (0.4f + lean.y * 0.25f))
    drawCircle(
        Brush.radialGradient(
            0f to Color(0xFFFFB3C1),
            0.35f to Ruby,
            1f to RubyDark,
            center = light,
            radius = radius * 1.7f,
        ),
        radius,
        centre,
    )
    drawCircle(Color.White.copy(alpha = 0.9f), radius * 0.18f, light)
}
