# Smart Digging Bot — Android prototype

## What this project contains
- MediaProjection screen capture with Android's user consent prompt.
- OpenCV frame-to-frame change detection.
- A placeholder character-relative filter.
- An AccessibilityService gesture dispatcher, gated OFF by default.
- A calibration checklist.

## Important status
This is a **starter prototype, not a finished or validated game bot**. It has not been compiled or tested on your phone. It does not yet identify the player's sprite automatically, reliably group exactly three holes, or automate collection. The recorded clip was 1600x720 landscape, but the app reads the live display dimensions.

The visible game footage does not provide enough labeled examples to guarantee hole ownership. Color/size can change, and a nearby player's holes may also change. The correct next step is to label several before/after pairs and test the detector in detection-only mode.

## Build
1. Install Android Studio (recent stable version) and Android SDK 35.
2. Open this folder as a project.
3. Allow Gradle to sync and download OpenCV 4.10.0 from Maven Central.
4. Build and install on an Android device.
5. Open the app, enable its Accessibility service in Android Settings if needed, and grant screen-capture permission.
6. Keep the game in landscape and run the calibration checklist.

## Calibration data required
Capture at least:
- 10 joystick taps with no nearby player.
- 10 joystick taps with one nearby player.
- Several taps in each of the eight directions.
- Frames before the tap, immediately after the tap, and after the digging animation.

For every sample, label:
- Your character center.
- The three holes created by your tap.
- Nearby player's holes.
- The actual target direction and successful/failed dig result.

## Detection approach
The initial detector compares consecutive grayscale frames and finds changed contours. This is useful for candidate generation, but animation, snow movement, shadows, and other players can also produce changed contours. A production detector should add:
1. Character tracking (template matching or a trained detector using labeled screenshots).
2. Joystick-event timestamps.
3. Three-hole grouping learned from repeated labeled examples.
4. Multi-frame track association and confidence scoring.
5. A no-action fallback whenever ownership confidence is low.

## Android permissions and controls
- Screen capture is requested through MediaProjection; Android displays its own consent dialog.
- Touch gestures require the user to enable the AccessibilityService.
- Touch dispatch is deliberately gated off by default. Do not connect it to automatic digging until calibration is reliable and the game permits automation.
- Use only where automation is allowed by the game's rules. Never use this to interfere with other players.

## Known prototype limitations
- No visual overlay yet.
- No persistent recording/export of labeled training samples.
- No automatic character detector; `playerAnchor` must be calibrated in code.
- No completed 3-hole grouping or direction-selection model.
- No automatic resource pickup logic (the user reports pickup happens automatically when close).
- Production-quality lifecycle handling, stop button, and Android-version testing remain to be done.
