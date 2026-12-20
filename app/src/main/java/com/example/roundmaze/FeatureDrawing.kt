package com.example.roundmaze

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

private val Amethyst = Color(0xFFB48CFF)
private val KeyGold = Color(0xFFFFD873)
private val GateBase = Color(0xFF10151E)
private val GateSteel = Color(0xFFD5DEEA)

/** A violet ring with two arcs turning inside it. */
fun DrawScope.drawPad(centre: Offset, radius: Float, pulse: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Amethyst.copy(alpha = 0.6f), Color.Transparent),
            center = centre,
            radius = radius * 1.5f,
        ),
        radius * 1.5f,
        centre,
    )
    drawCircle(Amethyst, radius, centre, style = Stroke(radius * 0.18f))
    val inner = Rect(centre, radius * 0.55f)
    listOf(0f, 180f).forEach {
        drawArc(
            Color.White.copy(alpha = 0.85f),
            startAngle = it + pulse * 180f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = inner.topLeft,
            size = inner.size,
            style = Stroke(radius * 0.16f, cap = StrokeCap.Round),
        )
    }
}

/** A small gold key; [size] is about half its length. */
fun DrawScope.drawKey(centre: Offset, size: Float) {
    val thickness = size * 0.32f
    val bow = centre - Offset(size * 0.55f, 0f)
    val tip = centre + Offset(size * 1.05f, 0f)
    drawCircle(KeyGold, size * 0.45f, bow, style = Stroke(thickness))
    drawLine(KeyGold, bow + Offset(size * 0.45f, 0f), tip, thickness, StrokeCap.Round)
    listOf(0f, 0.38f).forEach {
        val root = tip - Offset(size * it, 0f)
        drawLine(KeyGold, root, root + Offset(0f, size * 0.5f), thickness * 0.8f, StrokeCap.Round)
    }
}

/** Steel bars across an opening, unlike the solid gold walls. */
fun DrawScope.drawGate(gate: Path, width: Float) {
    drawPath(gate, GateBase, style = Stroke(width * 1.6f))
    drawPath(
        gate,
        GateSteel,
        style = Stroke(width * 1.3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(width * 0.45f, width * 0.6f))),
    )
}
