package com.example.roundmaze

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI

private val Ivory = Color(0xFFF2E6C8)
private val Gold = Color(0xFFC9A257)
private val Muted = Color(0xFF8A7A55)
private val Hairline = Color(0x40C9A257)
private val Engraved = Brush.verticalGradient(listOf(Color(0xFFFFF3D0), Color(0xFFD4AC5C)))
private val Serif = TextStyle(fontFamily = FontFamily.Serif)

private const val ORBIT_MILLIS = 11_000

@Composable
fun MenuScreen(unlocked: Int, onNewGame: () -> Unit, onLevels: () -> Unit) {
    val angle = rememberInfiniteTransition(label = "orbit").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(ORBIT_MILLIS, easing = LinearEasing)),
        label = "angle",
    )
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Backdrop { angle.value }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("ROUND MAZE", style = Serif.copy(color = Muted, fontSize = 9.sp, letterSpacing = 4.sp))
            Spacer(Modifier.height(6.dp))
            Choice(onNewGame) {
                BasicText("New Game", style = Serif.copy(brush = Engraved, fontSize = 24.sp))
            }
            Spacer(Modifier.width(56.dp).height(1.dp).background(Hairline))
            Choice(onLevels) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText("Levels", style = Serif.copy(color = Ivory, fontSize = 17.sp))
                    Spacer(Modifier.width(8.dp))
                    BasicText("$unlocked / $TOTAL_LEVELS", style = Serif.copy(color = Muted, fontSize = 11.sp))
                }
            }
        }
    }
}

/** Maze rings around the rim, lit only where the mercury ball passes, as in the game. */
@Composable
private fun Backdrop(angle: () -> Float) {
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val centre = Offset(size.width / 2, size.height / 2)
            val radius = size.minDimension / 2
            val rings = rimPath(centre, radius)
            val ball = MercuryBall(centre, radius * 0.045f)
            val darkness = Brush.radialGradient(
                0f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.84f),
                center = centre,
                radius = radius * 0.8f,
            )
            onDrawBehind {
                val turn = angle()
                val heading = polar(1f, turn + (PI / 2).toFloat())
                val offset = polar(radius * 0.875f, turn)
                val at = centre + Offset(offset.x, offset.y)
                drawPath(rings, Gold, style = Stroke(radius * 0.018f, cap = StrokeCap.Round))
                translate(offset.x, offset.y) { drawCircle(darkness, radius * 3f, centre) }
                with(ball) { draw(at, heading * 0.35f, Vec(0f, 0f)) }
            }
        },
    )
}

private fun rimPath(centre: Offset, radius: Float) = Path().apply {
    // Start and sweep in degrees; the gaps read as maze openings.
    listOf(
        0.95f to listOf(-80f to 130f, 68f to 96f, 186f to 80f),
        0.80f to listOf(-30f to 70f, 62f to 40f, 140f to 110f, 272f to 40f),
    ).forEach { (ring, arcs) ->
        arcs.forEach { (start, sweep) -> addArc(Rect(centre, radius * ring), start, sweep) }
    }
    listOf(10f, 102f, 205f, 312f).forEach { degrees ->
        val angle = degrees * PI.toFloat() / 180f
        val from = polar(radius * 0.80f, angle)
        val to = polar(radius * 0.875f - radius * 0.07f, angle)
        moveTo(centre.x + from.x, centre.y + from.y)
        lineTo(centre.x + to.x, centre.y + to.y)
    }
}

/** Lists only unlocked levels, opening at the newest; the rim shows how many of all levels are done. */
@Composable
fun LevelsScreen(records: Records, onPlay: (Int) -> Unit) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = records.unlocked - 1)
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { focus.requestFocus() }

    LazyColumn(
        state = list,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawBehind { drawProgressRim(records.finished / TOTAL_LEVELS.toFloat()) }
            // Lets the crown scroll the list.
            .onRotaryScrollEvent {
                scope.launch { list.scrollBy(it.verticalScrollPixels) }
                true
            }
            .focusRequester(focus)
            .focusable(),
        contentPadding = PaddingValues(vertical = 78.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(records.unlocked) { index ->
            val level = index + 1
            LevelRow(level, records.best[level], level > records.finished) { onPlay(level) }
            if (level < records.unlocked) Spacer(Modifier.fillMaxWidth(0.62f).height(1.dp).background(Hairline))
        }
    }
}

@Composable
private fun LevelRow(level: Int, best: Float?, isUnfinished: Boolean, onClick: () -> Unit) {
    Choice(onClick) {
        Row(Modifier.fillMaxWidth(0.62f), verticalAlignment = Alignment.CenterVertically) {
            BasicText("%02d".format(level), style = Serif.copy(brush = Engraved, fontSize = 24.sp))
            Spacer(Modifier.weight(1f))
            if (isUnfinished) {
                // Not finished yet: a waiting ball instead of a time.
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color.White, Color(0xFF4A5666)))),
                )
            } else if (best == null) {
                // Finished before times were saved.
                BasicText("--", style = Serif.copy(color = Muted, fontSize = 16.sp))
            } else {
                BasicText("%.1f".format(best), style = Serif.copy(color = Ivory, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                BasicText(" s", style = Serif.copy(color = Muted, fontSize = 11.sp))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawProgressRim(done: Float) {
    val width = 3.dp.toPx()
    val inset = Offset(width, width)
    val area = Size(size.width - width * 2, size.height - width * 2)
    drawArc(Hairline, -90f, 360f, false, inset, area, style = Stroke(width))
    drawArc(Gold, -90f, 360f * done, false, inset, area, style = Stroke(width, cap = StrokeCap.Round))
}

/** A borderless tap target that sinks slightly while pressed. */
@Composable
private fun Choice(onClick: () -> Unit, content: @Composable () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "press")
    Box(
        modifier = Modifier
            .fillMaxWidth(0.72f)
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (pressed) 0.7f else 1f
            }
            .clickable(interactionSource = presses, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
