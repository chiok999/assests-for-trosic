# Verification

## Passed

The complete Android library was compiled on 2026-12-20 using Gradle 8.9,
Android Gradle Plugin 8.7.3, Kotlin/Compose compiler 2.0.21, Java 17 and
Android compile SDK 35:

```text
assembleDebug testDebugUnitTest
BUILD SUCCESSFUL
```

The Compose source compiled, including the full-screen player, lifecycle frame
helper, typography configuration and recursive background-vocal rendering.
The JUnit suite completed with no failures or errors. CoreChecks exercises:

- Playing interpolation between player samples.
- Paused and buffering clocks remaining stationary.
- Playback speed, duration clamping and samples dated in the future.
- Explicit seek snapshots replacing the previous clock anchor.
- YRC word text, end timing and invalid intervals.
- Original enhanced LRC repeated timestamps and negative offset.
- Inherited TTML timing and independent translation/romanization/background vocals.
- Rejection of DTD/entities and sequential TTML timing.
- Long-gap interludes, overlapping lyrics and backing-vocal group lifetime.

The same core Kotlin source was also compiled and exercised directly on the JVM
before the Android library build.

## Not verified

No Android emulator or physical device was used. Smoothness, frame pacing,
manual-scroll behavior, palette transitions, complex-script/RTL word wiping,
UI accessibility, lifecycle suspension/resumption and the full-screen controls
still need runtime checks in the host app.

No audio player is bundled. Actual audio synchronization, seek acknowledgment,
queue navigation and pause/resume must be checked against the host player.
Vendor TTML dialects outside the README's supported subset have not been tested.

This is a source-library delivery, not a completed migration into a Lovable app.
