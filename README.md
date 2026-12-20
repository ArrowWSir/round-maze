# Round Maze

A tilt-controlled maze game for Wear OS watches. Roll a drop of mercury through a dark circular maze into the hole.

The board is drawn in a raised, gold-on-dark 3D style with Jetpack Compose. No game engine and no image assets.

![Round Maze on a watch emulator](docs/screenshot.png)

Tested on a Wear OS emulator. Not yet tried on a physical watch.

## Controls

| Action | Result |
|---|---|
| Tilt your wrist | Roll the marble |
| Tap during play | Treat the current wrist angle as level |
| Roll into the hole | Unlock the next level, which starts by itself |

The maze is dark: the marble lights only its surroundings, and the light closes in as you near the hole. The hole pulses faintly so you know where to head.

There are 30 levels, each with its own maze and hole position. Levels 1-5 have three rings and the rest have four. Your current level is saved.

The watch vibrates when the marble hits a wall and when you win.

## Build and install

You need Android Studio with the Android SDK (platform 36).

```
./gradlew testDebugUnitTest assembleDebug
```

To install on a watch, turn on **Developer options**, **ADB debugging** and **Wireless debugging** on the watch, then:

```
adb pair <ip>:<pairing-port>
adb connect <ip>:<port>
adb install app/build/outputs/apk/debug/app-debug.apk
```

Requires Wear OS 3 (API 30) or later.

## Code

| File | Contents |
|---|---|
| `Maze.kt` | Circular maze generation and wall geometry |
| `Physics.kt` | Marble movement and wall collisions |
| `Game.kt` | Game state and tilt mapping |
| `BoardRenderer.kt` | 3D-style drawing |
| `Sensors.kt` | Gravity sensor and vibration |
| `GameScreen.kt` | Game loop and screen |

Maze, physics and game logic are plain Kotlin and covered by unit tests in `app/src/test`.
