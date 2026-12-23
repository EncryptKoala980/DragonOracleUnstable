# Dragon Oracle Android (Kotlin Native)

Android Studio project porting the supplied Dragon.Oracle Python application's core to Kotlin/OpenCV.

## Included
- Kotlin/OpenCV tile detection using the original HSV gold mask, contour area and aspect-ratio rules.
- Tile feature extraction (32x32 Lab normalized vector + HSV metadata), color compatibility and greedy global pairing.
- Blind Memory matching loop and Preview Memory pairing loop.
- MediaProjection screen capture foreground service.
- Full-screen transparent, non-touchable overlay drawing detected tile bounds, memory labels and active pair line.
- Floating panel and AccessibilityService gesture taps.
- Runtime controls for mode, similarity threshold, wait delay, click delay and auto-loop.

## Build
1. Open this folder in Android Studio (Giraffe or newer; AGP 8.7.3).
2. Use JDK 17 and allow Gradle to download dependencies.
3. Build `app` and install on Android 8.0+.
4. In the app, grant **Display over other apps**, enable **Dragon Oracle** in Accessibility settings, then grant screen-capture permission.
5. Open the game, show the floating panel and tap Start/Stop.

## Important implementation notes
- The project is a first native port, not a verified drop-in equivalent of the Windows build. The source supplied in this conversation was inspected and the core recognition/matching methods were ported; device/game-specific calibration is still required.
- The current Android version captures the full display. ROI drag-selection, F8/F9 hardware-key equivalents, Windows-style fail-safe, and the original detailed next-round stabilization logic are not yet implemented.
- Blind mode uses the same feature-based memory concept, but its state handling is simplified. Preview mode pairs all currently detected tiles and then taps the pairs.
- Android may prohibit or interrupt screen capture and gestures depending on OS version, manufacturer, game security policy and Accessibility settings. The user must explicitly grant these permissions.
- Test with a harmless game/test screen first. The click engine may tap the wrong locations if tile detection or display scaling is inaccurate.
