package com.example.roundmaze

/** What the player has achieved: the highest level open to play and the best time per level. */
data class Records(val unlocked: Int = 1, val best: Map<Int, Float> = emptyMap()) {
    /** Levels beaten: everything below the newest one, plus the last level once it has a time. */
    val finished: Int get() = if (TOTAL_LEVELS in best) TOTAL_LEVELS else unlocked - 1

    fun completed(level: Int, seconds: Float) = Records(
        unlocked = maxOf(unlocked, minOf(level + 1, TOTAL_LEVELS)),
        best = best + (level to minOf(seconds, best[level] ?: seconds)),
    )
}
