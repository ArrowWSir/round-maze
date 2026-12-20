package com.example.roundmaze

import kotlin.math.ceil
import kotlin.math.exp

private const val ACCELERATION = 2.6f
private const val DRAG = 2.2f
private const val BOUNCE = 0.28f
// Ice gives the tilt little grip and barely slows the marble down.
private const val ICE_ACCELERATION = 1.2f
private const val ICE_DRAG = 0.25f
const val PLAYER_TOP_SPEED = 1.1f

data class Marble(val position: Vec, val velocity: Vec = Vec(0f, 0f))

/** [impact] is the speed of the hardest wall hit during the step, used for haptics. */
data class StepResult(val marble: Marble, val impact: Float)

/** Moves the marble by [seconds]; [tilt] components are in -1..1. */
fun step(
    marble: Marble,
    tilt: Vec,
    walls: List<Wall>,
    seconds: Float,
    isIce: (Vec) -> Boolean = { false },
): StepResult {
    // Small sub-steps so the marble can never jump over a wall on a slow frame.
    val count = ceil(seconds * PLAYER_TOP_SPEED / (WALL_HALF_WIDTH / 2)).toInt().coerceAtLeast(1)
    val dt = seconds / count
    var current = marble
    var impact = 0f
    repeat(count) {
        val slippery = isIce(current.position)
        val grip = if (slippery) ICE_ACCELERATION else ACCELERATION
        val drag = if (slippery) ICE_DRAG else DRAG
        val pushed = (current.velocity + tilt * (grip * dt)) * exp(-drag * dt)
        val speed = pushed.length()
        val velocity = if (speed > PLAYER_TOP_SPEED) pushed * (PLAYER_TOP_SPEED / speed) else pushed
        var moved = Marble(current.position + velocity * dt, velocity)
        for (wall in walls) {
            val hit = collide(moved, wall)
            moved = hit.marble
            impact = maxOf(impact, hit.impact)
        }
        current = moved
    }
    return StepResult(current, impact)
}

private fun collide(marble: Marble, wall: Wall): StepResult {
    val away = marble.position - wall.closestPoint(marble.position)
    val distance = away.length()
    val minimum = MARBLE_RADIUS + WALL_HALF_WIDTH
    if (distance >= minimum || distance == 0f) return StepResult(marble, 0f)
    val normal = away * (1f / distance)
    val position = marble.position + normal * (minimum - distance)
    val into = marble.velocity.dot(normal)
    if (into >= 0f) return StepResult(Marble(position, marble.velocity), 0f)
    val velocity = marble.velocity - normal * (into * (1f + BOUNCE))
    return StepResult(Marble(position, velocity), -into)
}

fun isAtGoal(marble: Marble, goal: Vec) = (marble.position - goal).length() < HOLE_RADIUS * 0.75f
