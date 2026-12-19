# Round Maze

A tilt-controlled maze game for Wear OS watches. Roll a ruby marble from the outer ring to the glowing hole in the centre.

The board is drawn in a raised, gold-on-dark 3D style with Jetpack Compose. No game engine and no image assets.

![Round Maze on a watch emulator](docs/screenshot.png)

Tested on a Wear OS emulator. Not yet tried on a physical watch.

## Controls

| Action | Result |
|---|---|
| Tilt your wrist | Roll the marble |
| Tap during play | Treat the current wrist angle as level |
| Tap after winning | Start the next level |

A new maze is generated for every level. The watch vibrates when the marble hits a wall and when you win.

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
