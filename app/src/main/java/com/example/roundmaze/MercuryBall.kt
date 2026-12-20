package com.example.roundmaze

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.atan2

private const val TOP_SPEED = 1.1f
private const val MAX_STRETCH = 0.2f

/**
 * A drop of liquid metal. Its brushes are built once around [home] and the
 * drawing is moved to wherever the ball is.
 */
class MercuryBall(private val home: Offset, private val radius: Float) {
    private val body = Brush.radialGradient(
        0f to Color.White,
        0.16f to Color(0xFFEFF4F8),
        0.42f to Color(0xFFA9B6C4),
        0.64f to Color(0xFF434E5E),
        0.82f to Color(0xFF161D27),
        1f to Color(0xFF6D7987),
        center = home - Offset(radius * 0.3f, radius * 0.4f),
        radius = radius * 1.65f,
    )

    // The dark horizon and the gold of the walls, mirrored in the lower half.
    private val reflection = Brush.verticalGradient(
        0f to Color.Transparent,
        0.52f to Color.Transparent,
        0.64f to Color(0x88060A12),
        0.8f to Color.Transparent,
        1f to Color(0xB3E9BC66),
        startY = home.y - radius,
        endY = home.y + radius,
    )

    private val rim = Brush.linearGradient(
        0f to Color.Transparent,
        0.55f to Color.Transparent,
        1f to Color(0xFFE8F1FF),
        start = home - Offset(radius, radius),
        end = home + Offset(radius, radius),
    )

    fun DrawScope.draw(at: Offset, velocity: Vec, lean: Vec) {
        val stretch = (velocity.length() / TOP_SPEED).coerceAtMost(1f) * MAX_STRETCH
        val heading = atan2(velocity.y, velocity.x) * 180f / PI.toFloat()
        val glint = Offset(lean.x * radius * 0.15f, lean.y * radius * 0.15f)

        withTransform({
            translate(at.x - home.x, at.y - home.y)
            // Stretch along the direction of travel, like a moving drop.
            rotate(heading, home)
            scale(1f + stretch, 1f - stretch * 0.6f, home)
            rotate(-heading, home)
        }) {
            drawCircle(body, radius, home)
            drawCircle(reflection, radius, home)
            drawCircle(rim, radius * 0.93f, home, style = Stroke(radius * 0.13f))
            drawOval(
                Color.White,
                topLeft = home - Offset(radius * 0.58f, radius * 0.64f) - glint,
                size = Size(radius * 0.46f, radius * 0.32f),
            )
            drawCircle(Color.White.copy(alpha = 0.8f), radius * 0.09f, home + Offset(radius * 0.4f, radius * 0.45f))
        }
    }
}
