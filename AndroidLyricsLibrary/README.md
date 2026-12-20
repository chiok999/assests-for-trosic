# Android lyrics library: gap-filling source package

This is an expanded **Kotlin / Android Jetpack Compose library**, not a Lovable website, Expo app, standalone music app, or guaranteed drop-in upstream equivalent. Audio playback stays in your host app. The original eight-file library is the starting point; its license and attribution are retained.

## What changed

| Gap | Files | Implementation |
| --- | --- | --- |
| Smooth playback-clock interpolation | `PlaybackClock.kt`, `FrameRendering.kt`, `AppleLyricsView.kt` | Monotonic samples extrapolated at display frames; pause, buffering, speed, duration clamping and explicit seek/track discontinuities |
| TTML / YRC | `TtmlParser.kt`, `YrcParser.kt`, `LyricsParser.kt` | Documented formats below; existing `LrcParser.kt` retained |
| Independent translation / romanization | `LyricModels.kt`, `LyricCanvas.kt` | Separate nullable fields and independent visibility toggles |
| Background vocals | `LyricModels.kt`, `LyricCanvas.kt` | Nested lyric lines with their own word timing and activation; group lifetime includes backing vocals |
| Typography / alignment | `LyricsStyle.kt`, `LyricCanvas.kt`, `AppleLyricsView.kt` | Font family, weight, sizes, line height, text alignment, row spacing and visibility |
| Lifecycle-aware rendering | `FrameRendering.kt`, `FluidBackground.kt`, `AppleLyricsView.kt` | Frame loops suspended below STARTED; spring dt reset on resume |
| Full-screen player UI | `LyricsPlayerScreen.kt` | Album art, title/artist, lyrics, seek slider, elapsed/duration and previous/play-pause/next/close callbacks |

## Install in an existing Android app

1. Copy `src/main/kotlin/com/app/lyrics/` into your Android library module or app's Kotlin source folder. Keep the package name or change it consistently.
2. Enable Compose and the Compose compiler plugin matching your host Kotlin version. This package's standalone configuration uses Kotlin **2.0.21**, Android Gradle Plugin **8.7.3**, Java **17**, compile SDK **35**, min SDK **26**, and Gradle **8.9**. Keep host plugin versions consistent; don't add conflicting plugin versions inside a submodule.
3. Merge dependencies from `build.gradle.kts`. Material3 and lifecycle-runtime-compose are new dependencies; the Compose BOM remains **2024.12.01** from the supplied archive.
4. Copy the tests into your test source folder and run them before integrating your media player.

The package also opens as a standalone Android **library** project. With Gradle 8.9 and Android SDK 35 installed:

```sh
gradle --no-daemon --max-workers=2 assembleDebug testDebugUnitTest
```

A Gradle wrapper and SDK are not bundled. The manifest deliberately has no launcher Activity or Internet permission. To run the UI, call it from your host Activity's Compose content.

## Connect your media player

Sample the position, play state, speed and duration atomically on the player's application thread. Use the Android monotonic clock, **not wall-clock time**. Publish a new snapshot on pause/resume, buffering changes, speed changes and every seek/track switch, as well as periodic position samples.

```kotlin
val playback = PlaybackSnapshot(
    positionMs = player.currentPosition.coerceAtLeast(0),
    sampledAtRealtimeMs = android.os.SystemClock.elapsedRealtime(),
    playing = player.isPlaying,
    speed = player.playbackParameters.speed.toDouble(),
    durationMs = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE,
    discontinuityId = seekOrTrackSerial,
    buffering = isBuffering,
)
```

`player`, `isBuffering` and `seekOrTrackSerial` are host-owned values, not included objects. Media3 is an example integration; this library does not import or require it. Refresh the sample on returning to the foreground. Increment `discontinuityId` even when a seek keeps the same lyric line active. Do not extrapolate while playback is stalled; publish buffering or playing=false. The clock does not invent progress if the host marks playback paused.

```kotlin
LyricsPlayerScreen(
    title = trackTitle,
    artist = trackArtist,
    lines = LyricsParser.parse(lyricsText, LyricsFormat.TTML),
    playback = playback,
    albumArt = coverBitmap,
    onSeek = { targetMs -> player.seekTo(targetMs) },
    onPlayPause = { if (player.isPlaying) player.pause() else player.play() },
    onPrevious = { goToPreviousTrack() },
    onNext = { goToNextTrack() },
    onClose = { closePlayer() },
    style = LyricsStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
)
```

Callbacks request player actions; the host must acknowledge them by publishing updated snapshots. Unknown duration hides the slider. System-bar immersion, back navigation, audio focus, notifications, queue handling, permissions, rotation behavior and background audio belong to the host Activity/player. This composable fills its allocated screen and respects safe drawing insets; it does not change window flags.

For lyrics only, use the new `AppleLyricsView(lines, playback, albumArt, onSeek)` overload. The original `currentPositionMs: Long` overload is preserved for source compatibility and renders that position exactly; **it does not interpolate**. Adding model fields preserves existing positional Kotlin source calls but changes the binary ABI: recompile consumers.

## Lyrics formats and boundaries

### LRC

The original parser remains unchanged: repeated line timestamps, enhanced `<mm:ss.xxx>` word timestamps, offset tag, and terminal empty word marker. Plain LRC has no last-line end; supply a known duration by copying the last line's end where appropriate.

### YRC

Pass the raw NetEase YRC lyric string, not its API JSON envelope:

```text
[1000,1000](1000,400,0)Hello (1400,600,0)world
```

Word starts are absolute milliseconds. Line and word durations are explicit. Non-lyric header rows are skipped; invalid/overflowing word intervals fail. Flags are ignored. YRC alone does not provide translations or romanization: merge those sidecar tracks into the separate model fields using matching timestamps in your host.

### TTML subset

Supports namespace-aware `tt/body/div/p/span`, parallel timing containers, inherited/clipped parent intervals, `begin` / `end` / `dur`, clock times, frame clock times without subframes, offset units `h`, `m`, `s`, `ms`, `f`, `t`, frameRate/frameRateMultiplier/tickRate, line breaks and timed spans. An untimed final paragraph with no finite parent end stays open; supply a track duration in the host if necessary.

Inline metadata roles are parsed independently:

```xml
<tt xmlns="http://www.w3.org/ns/ttml"
    xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
  <body><div><p begin="1s" end="3s"><span begin="0s" dur="1s">Hello </span><span begin="1s" dur="1s">world</span><span ttm:role="x-translation">Bonjour</span><span ttm:role="x-roman">bon-zhoor</span><span ttm:role="x-bg" begin="1s" dur="1s"><span>oh</span></span></p></div></body>
</tt>
```

Nested span times are relative to their immediate parent. Keep inline content compact: this parser preserves text-node whitespace rather than implementing all TTML whitespace/style rules. `x-romanization` and `x-background` are also accepted.

**Not a complete Apple Music / AMLL TTML implementation:** head-metadata translation/romanization collections, separate referenced auxiliary paragraphs, agent/duet layout, regions, style inheritance, ruby, animation, embedded images, repeat timing, sequential containers and non-media time bases are not implemented. Sequential containers and non-media time bases fail explicitly; unsupported styling/metadata is not rendered. XML DTD/entity declarations are rejected; input size and traversal depth are bounded. Only import lyrics you have permission to use.

TTML timing reference: https://www.w3.org/TR/2021/CR-ttml2-20210309/

## Remaining differences and verification

- The supplied spring/interlude algorithms are retained, not a claim of pixel-identical upstream parity. Palette-driven radial blobs remain a Compose approximation rather than upstream WebGL mesh distortion.
- The word renderer retains the original shaped character-bound approach. Typography/alignment is configurable, but bidirectional word-wipe direction and complex-script visual parity still need device checks.
- All three source-level lyric formats share the expanded `LyricLine` model. Translation/romanization and background vocals from vendor-specific sidecars require host mapping where they are not inline TTML roles.
- See `VERIFICATION.md` for checks actually performed and what still needs Android-device validation.
- Keep `LICENSE` / `NOTICE.md` with distributions. Publishing or distributing a modified AGPL-covered work requires reviewing the included license and providing the corresponding source as applicable. This package does not create a public source link automatically.
