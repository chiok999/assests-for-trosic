# Trosic: Replay 26

A 12-scene, 72 second, 3D music year recap for Android (Kotlin, Jetpack Compose, OpenGL ES 3.0).
The specification is `REPLAY26_12_SCENES_COMPLETE_SPEC.md`.

## Build and run

Needs JDK 17 and an Android SDK (set `ANDROID_HOME`, or `sdk.dir` in `local.properties`).

    ./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
    ./gradlew testDebugUnitTest
    ./gradlew installDebug

The first run downloads Gradle 9.6.0, AGP 9.5.3 and platform 37.1. After that it works offline.

## Controls

- Tap the right 70% for the next scene, the left 30% to restart or go back. Hold to pause.
- Tap any of the 12 progress segments to jump to (preview) that scene.
- Gear (top right): Reduce motion, Haptics, Sound.
- After scene 12: Replay, Share, Save. Back exits.

## Layout

    app/src/main/java/app/trosic/
      MainActivity.kt   launcher
      data/             ReplayData, ReplayRepository (demo), December gate
      engine/           easing, camera, scene graph, odometer maths
      scenes/           Scene01Day .. Scene12Summary, Timeline (cuts and wipes), SplitFlap
      render/           OpenGL renderer, shaders, 2D overlay, artwork
      player/           clock, film view, haptic cues
      ui/               player screen, controls, settings, share and save
      audio/            synthesised soundtrack

## Using real data

Implement `ReplayRepository` and change the one `repository` line in `MainActivity`. Scenes read only from
`ReplayData`. The choreography needs exactly 5 genres, 5 artists, 5 songs and 12 months; other counts are
rejected with a clear message. Hiding scenes for missing data (spec 11C, "Which slides exist") is not done.

## Artwork

`app/src/main/assets/replay26/tex/<name>.png` (`album_00..11`, `artist_<key>`, `cover_<key>`).
A missing file is replaced by generated art, so the project builds and runs without any images.

## QC log

How it was checked: unit tests, lint (0 errors), and frames rendered on a Linux machine at 540 x 960 using the
app's shaders and overlay code (Robolectric for 2D, Mesa OpenGL for 3D). Controls were checked at
360 x 800 dp. **It has not been run on a phone or emulator**, so 60 fps, haptics, sound, the share sheet,
Save, and a second screen size are unverified.

| Scene | Time (s) | Defect | Fix |
|---|---|---|---|
| all | - | No app module, launcher or Gradle wrapper | Added |
| 6/7 | 38.00 | Countdown and winner were one scene (11 segments) | Split into two; same continuous shot |
| 11 | 60.25 | Wipe on a punch-only cut | Removed |
| 12 | 64.00 | Wipe used bars, spec says slats | Fixed |
| 7 | 38-41.75 | Winner name 164 px (spec 176) | Fixed |
| 9 | 48.65 | Rows offset from spec positions | 560 + 238i |
| 10 | 53.75 | Month card at y 865 (spec 940) | Fixed |
| 12 | 64.55 | Histogram peak 100 (spec 112) | Fixed |
| 12 | 64-72 | Card covered half of the brand row | Brand row not drawn (D6) |
| 3, 5, 8, 11 | various | Lens shift, bubble layout, ring size, card contents differed from spec | Restored |
| 1, 12 | - | Artwork and texture list hard coded | Follows the data; generated fallback |
| player | - | Left tap restarted only after 1.5 s (spec 0.5 s) | Fixed |
| player | - | Frame clock kept running while paused or ended | Runs only while playing |
| settings | - | Panel read as a single button by accessibility services | Fixed |

Sampled both sides of the wipes at 12.35, 18.8, 25.75, 31.95, 48.65, 53.75 and 64.0: fully covered.

## Deviations and bug fixes

| # | Area | Reason | What is done instead |
|---|---|---|---|
| D1 | Rendering (11B) | A painter's-algorithm Canvas cannot depth-sort, shadow and fog these scenes well | OpenGL ES 3.0 implementing section 7 directly; 2D text on a Canvas overlay |
| D2 | Scene 1 | Spec digit step 0.415 and centres +2.0 / -4.25 put the lower digits under the day pill | Step 0.345, centres +2.18 / -3.18, tiles 0.32 |
| D3 | Scene 2 opening | At spec distance 21 and no shift, record and bars cross the headline | Distance 24, lens shift -0.34, easing to spec values |
| D4 | Scene 4 hand | Spec hand (radius 2.85, length 1.5) crosses the hour names | Radius 3.35, length 0.72 |
| D5 | Scene 8 rings | Spec radius 5.95 leaves the 10.8 unit wide frame | Radii 4.0 and 4.85 |
| D6 | Scene 12 brand | The card's top edge cuts through it | Not drawn |
| D7 | Fonts | Loaded with a variable-weight setting from `assets` | Not duplicated in `res/font` |
| D8 | Project | Scenes take absolute film time (11A allows either) | Windows match section 12 as written |
| D9 | Extra | Synthesised soundtrack, not in the spec | Can be switched off in settings |
