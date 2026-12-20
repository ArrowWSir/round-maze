package com.example.roundmaze

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate

private val Ember = Color(0xFFFF4A1C)

/** The enemy: polished black coal, with an ember glow once it is hunting. */
class CharcoalBall(private val home: Offset, private val radius: Float) {
    private val body = Brush.radialGradient(
        0f to Color(0xFF8D939C),
        0.18f to Color(0xFF3A3D42),
        0.5f to Color(0xFF131416),
        1f to Color(0xFF020202),
        center = home - Offset(radius * 0.35f, radius * 0.4f),
        radius = radius * 1.6f,
    )

    // A thin cool edge keeps the black ball readable against the dark floor.
    private val rim = Brush.linearGradient(
        0f to Color(0x66C8D2E0),
        0.5f to Color(0x22C8D2E0),
        1f to Color(0xCCC8D2E0),
        start = home - Offset(radius, radius),
        end = home + Offset(radius, radius),
    )

    private val glow = Brush.radialGradient(
        0.45f to Ember.copy(alpha = 0.55f),
        1f to Color.Transparent,
        center = home,
        radius = radius * 2.1f,
    )

    fun DrawScope.draw(at: Offset, isAwake: Boolean) {
        translate(at.x - home.x, at.y - home.y) {
            if (isAwake) drawCircle(glow, radius * 2.1f, home)
            drawCircle(body, radius, home)
            drawCircle(rim, radius * 0.93f, home, style = Stroke(radius * 0.13f))
            drawOval(
                Color.White.copy(alpha = 0.85f),
                topLeft = home - Offset(radius * 0.56f, radius * 0.62f),
                size = Size(radius * 0.36f, radius * 0.24f),
            )
        }
    }
}
