package com.example.roundmaze

import android.content.Context

// "level" is the key earlier versions used, so existing progress carries over.
private const val KEY_UNLOCKED = "level"
private const val KEY_BEST = "best_"

/** Keeps [Records] between launches. */
class Progress(context: Context) {
    private val preferences = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    fun load() = Records(
        unlocked = preferences.getInt(KEY_UNLOCKED, 1).coerceIn(1, TOTAL_LEVELS),
        best = (1..TOTAL_LEVELS)
            .filter { preferences.contains(KEY_BEST + it) }
            .associateWith { preferences.getFloat(KEY_BEST + it, 0f) },
    )

    fun save(records: Records) {
        val editor = preferences.edit().putInt(KEY_UNLOCKED, records.unlocked)
        records.best.forEach { (level, seconds) -> editor.putFloat(KEY_BEST + level, seconds) }
        editor.apply()
    }
}
