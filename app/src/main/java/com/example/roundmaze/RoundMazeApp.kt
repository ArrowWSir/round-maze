package com.example.roundmaze

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private sealed interface Screen {
    data object Menu : Screen
    data object Levels : Screen
    data class Playing(val level: Int) : Screen
}

@Composable
fun RoundMazeApp() {
    val context = LocalContext.current
    val progress = remember(context) { Progress(context) }
    var records by remember { mutableStateOf(progress.load()) }
    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }

    // Swiping back returns to the menu; from the menu it leaves the app as usual.
    BackHandler(enabled = screen != Screen.Menu) { screen = Screen.Menu }

    when (val current = screen) {
        Screen.Menu -> MenuScreen(
            unlocked = records.unlocked,
            onNewGame = { screen = Screen.Playing(1) },
            onLevels = { screen = Screen.Levels },
        )
        Screen.Levels -> LevelsScreen(records) { screen = Screen.Playing(it) }
        is Screen.Playing -> GameScreen(
            startLevel = current.level,
            onCompleted = { level, seconds ->
                records = records.completed(level, seconds)
                progress.save(records)
            },
            onFinishedAll = { screen = Screen.Menu },
        )
    }
}
