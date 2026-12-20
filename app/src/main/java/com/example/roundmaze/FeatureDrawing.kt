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

private val Cyan = Color(0xFF2FE6FF)
private val CyanPale = Color(0xFFD6FBFF)
private val PortalDeep = Color(0xFF04303D)
private val Frost = Color(0xFF86CBFF)
private val KeyGold = Color(0xFFFFD873)
private val GateBase = Color(0xFF10151E)
private val GateSteel = Color(0xFFD5DEEA)

/** A frosted patch of floor with a few glints. [glints] are the middles of its cells. */
fun DrawScope.drawIce(patches: Path, glints: List<Offset>, size: Float) {
    drawPath(patches, Frost.copy(alpha = 0.48f))
    drawPath(patches, Color.White.copy(alpha = 0.45f), style = Stroke(size * 0.12f))
    glints.forEach { centre ->
        listOf(Offset(-0.5f, -0.1f) to 0.9f, Offset(0.1f, 0.45f) to 0.5f).forEach { (from, length) ->
            val start = centre + from * size
            val end = start + Offset(size * length, -size * length * 0.7f)
            drawLine(Color.White.copy(alpha = 0.75f), start, end, size * 0.12f, StrokeCap.Round)
        }
    }
}

/**
 * A cyan portal: a breathing halo, ripples falling inwards and arcs spinning
 * against each other. [swirl] runs from 0 to 1 and starts over.
 */
fun DrawScope.drawPad(centre: Offset, radius: Float, pulse: Float, swirl: Float) {
    val halo = radius * (1.9f + 0.4f * pulse)
    drawCircle(
        Brush.radialGradient(
            listOf(Cyan.copy(alpha = 0.6f + 0.25f * pulse), Color.Transparent),
            center = centre,
            radius = halo,
        ),
        halo,
        centre,
    )
    drawCircle(
        Brush.radialGradient(listOf(CyanPale, Cyan.copy(alpha = 0.7f), PortalDeep), center = centre, radius = radius),
        radius,
        centre,
    )
    // Two ripples half a turn apart, each fading in at the rim and out at the middle.
    listOf(0f, 0.5f).forEach {
        val t = (swirl + it) % 1f
        drawCircle(CyanPale.copy(alpha = 4f * t * (1f - t)), radius * (1f - 0.8f * t), centre, style = Stroke(radius * 0.12f))
    }
    drawArcPair(centre, radius * 1.12f, swirl * 360f, Cyan, radius * 0.2f)
    drawArcPair(centre, radius * 0.62f, -swirl * 720f, Color.White, radius * 0.15f)
}

private fun DrawScope.drawArcPair(centre: Offset, radius: Float, angle: Float, color: Color, width: Float) {
    val bounds = Rect(centre, radius)
    listOf(0f, 180f).forEach {
        drawArc(
            color,
            startAngle = angle + it,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = bounds.topLeft,
            size = bounds.size,
            style = Stroke(width, cap = StrokeCap.Round),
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
