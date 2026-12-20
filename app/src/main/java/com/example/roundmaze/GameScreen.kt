package com.example.roundmaze

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

private const val MAX_FRAME_SECONDS = 0.05f
private const val PERSPECTIVE_DEGREES = 8f
private const val BUMP_SPEED = 0.25f
private const val BUMP_GAP_NANOS = 120_000_000L
private const val WIN_PAUSE_MILLIS = 2_500L

@Composable
fun GameScreen(startLevel: Int, onCompleted: (Int, Float) -> Unit, onFinishedAll: () -> Unit) {
    val context = LocalContext.current
    var game by remember { mutableStateOf(newGame(startLevel)) }
    val view = LocalView.current
    // Tilting does not count as input, so stop the screen timing out while playing.
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var neutral by remember { mutableStateOf<Vec?>(null) }
    var tilt by remember { mutableStateOf(Vec(0f, 0f)) }
    val gravity = rememberGravity()
    val haptics = remember(context) { Haptics(context) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            neutral = null
            var last = withFrameNanos { it }
            var lastBump = 0L
            while (true) {
                val now = withFrameNanos { it }
                val seconds = ((now - last) / 1e9f).coerceAtMost(MAX_FRAME_SECONDS)
                last = now
                val reading = gravity.value ?: continue
                val level = neutral ?: reading.also { neutral = it }
                tilt = tiltFrom(reading, level)
                val frame = advance(game, tilt, seconds)
                if (frame.game.won && !game.won) {
                    haptics.win()
                } else if (frame.game.caught && !game.caught) {
                    haptics.caught()
                } else if (frame.game.hunter?.isAwake == true && game.hunter?.isAwake == false) {
                    haptics.spotted()
                } else if (frame.game.hasKey && !game.hasKey) {
                    haptics.key()
                } else if (frame.game.isGateOpen && !game.isGateOpen) {
                    haptics.gate()
                } else if (!frame.game.isPadReady && game.isPadReady) {
                    haptics.teleport()
                } else if (frame.impact > BUMP_SPEED && now - lastBump > BUMP_GAP_NANOS) {
                    haptics.bump()
                    lastBump = now
                }
                game = frame.game
            }
        }
    }

    fun startNextLevel() {
        if (game.level >= TOTAL_LEVELS) {
            onFinishedAll()
            return
        }
        game = newGame(game.level + 1)
        neutral = null
    }

    fun retry() {
        game = newGame(game.level)
        neutral = null
    }

    // Being caught ends the attempt; the same level starts again.
    LaunchedEffect(game.caught) {
        if (game.caught) {
            delay(WIN_PAUSE_MILLIS)
            retry()
        }
    }

    // Reaching the hole unlocks the next level, which then starts by itself.
    LaunchedEffect(game.won) {
        if (game.won) {
            onCompleted(game.level, game.seconds)
            delay(WIN_PAUSE_MILLIS)
            startNextLevel()
        }
    }

    val loops = rememberInfiniteTransition(label = "board")
    val swirl = loops.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "swirl",
    )
    val glow = loops.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "glow",
    )
    val maze = game.maze
    val features = game.features

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                // Tap: skip a result card, otherwise take the current wrist angle as level.
                when {
                    game.won -> startNextLevel()
                    game.caught -> retry()
                    else -> neutral = null
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = -tilt.y * PERSPECTIVE_DEGREES
                    rotationY = tilt.x * PERSPECTIVE_DEGREES
                }
                .drawWithCache { drawBoard(maze, features, { game }, { tilt }, { glow.value }, { swirl.value }) },
        )
        if (game.won) WinCard(game.level, game.seconds)
        if (game.caught) CaughtCard(game.level)
    }
}

@Composable
private fun WinCard(level: Int, seconds: Float) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val gold = TextStyle(color = Color(0xFFFFE3A0), fontFamily = FontFamily.Serif)
        BasicText("LEVEL $level / $TOTAL_LEVELS", style = gold.copy(fontSize = 14.sp, letterSpacing = 4.sp))
        BasicText("%.1fs".format(seconds), style = gold.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold))
        BasicText(if (level < TOTAL_LEVELS) "level ${level + 1} unlocked" else "all $TOTAL_LEVELS cleared!", style = gold.copy(fontSize = 12.sp, color = Color(0xFFB8A57A)))
    }
}

@Composable
private fun CaughtCard(level: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val gold = TextStyle(color = Color(0xFFFFE3A0), fontFamily = FontFamily.Serif)
        BasicText("CAUGHT", style = gold.copy(fontSize = 28.sp, letterSpacing = 6.sp))
        BasicText("level $level again", style = gold.copy(fontSize = 12.sp, color = Color(0xFFB8A57A)))
    }
}
