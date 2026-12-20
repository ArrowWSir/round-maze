# Round Maze

A tilt-controlled maze game for Wear OS watches. Roll a drop of mercury through a dark circular maze into the hole.

The board is drawn in a raised, gold-on-dark 3D style with Jetpack Compose. No game engine and no image assets.

![Round Maze menu on a Pixel Watch 5](docs/screenshot.png)

Tested on a Pixel Watch 5.

## Gates and teleports

From level 6 a steel gate stands on the doorway of the hole. Find the key, then touch the gate. From level 11 a pair of glowing cyan portals in two dead ends teleports you between them; step off before using one again.

On levels 16 to 19 patches of the floor are frozen: the ball grips less and keeps sliding.

## Enemy levels

From level 20 a charcoal ball roams the maze at random. Once your light reveals it, it hunts you along the corridors. Keep it out of your light for 4 seconds and it loses track. It is always much slower than you, and a little faster on each level. If it touches you, the level starts again with the enemy in a new place. The corridors are too narrow to pass it, so do not let it get between you and the hole.

## Controls

| Action | Result |
|---|---|
| New Game (menu) | Start at level 1; unlocked levels and best times are kept |
| Levels (menu) | Pick any of the 30 levels and see your best time |
| Swipe back | Return to the menu |
| Tilt your wrist | Roll the marble |
| Tap during play | Treat the current wrist angle as level |
| Roll into the hole | Unlock the next level, which starts by itself |

The maze is dark: the marble lights only its surroundings, and the light closes in as you near the hole. The hole is not marked: you find it by exploring.

There are 30 levels, each with its own maze and hole position. Levels 1-5 have three rings and the rest have four. Finishing a level unlocks the next, and your best time per level is saved.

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
| `Features.kt` | Placement of gates, keys and teleports |
| `Hunter.kt` | Enemy movement and spawning |
| `Game.kt` | Game state and tilt mapping |
| `BoardRenderer.kt` | 3D-style drawing |
| `Sensors.kt` | Gravity sensor and vibration |
| `GameScreen.kt` | Game loop and screen |

Maze, physics and game logic are plain Kotlin and covered by unit tests in `app/src/test`.
