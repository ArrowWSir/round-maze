package com.example.roundmaze

import android.content.Context

private const val KEY_LEVEL = "level"

/** Remembers the level to play between launches. */
class Progress(context: Context) {
    private val preferences = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    fun unlockedLevel(): Int = preferences.getInt(KEY_LEVEL, 1)

    fun unlock(level: Int) = preferences.edit().putInt(KEY_LEVEL, level).apply()
}
