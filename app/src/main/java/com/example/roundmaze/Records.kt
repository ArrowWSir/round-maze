package com.example.roundmaze

/** Set to false to make players unlock levels by finishing them in order. */
const val ALL_LEVELS_OPEN = true

/** What the player has achieved: the highest level open to play and the best time per level. */
data class Records(val unlocked: Int = 1, val best: Map<Int, Float> = emptyMap()) {
    /** How many levels have been beaten. Those below [unlocked] count even without a saved time. */
    val finished: Int get() = (1..TOTAL_LEVELS).count { isFinished(it) }

    fun isFinished(level: Int) = level < unlocked || level in best

    /** How many levels the player may pick from. */
    val open: Int get() = if (ALL_LEVELS_OPEN) TOTAL_LEVELS else unlocked

    fun completed(level: Int, seconds: Float) = Records(
        // Only the next level in line moves progress on, so jumping ahead skips nothing.
        unlocked = if (level == unlocked) minOf(level + 1, TOTAL_LEVELS) else unlocked,
        best = best + (level to minOf(seconds, best[level] ?: seconds)),
    )
}
