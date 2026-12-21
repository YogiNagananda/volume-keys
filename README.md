# Volume Keys

A native Android utility built to replace broken physical volume buttons with floating + and − controls. It includes a sound mixer, editable presets, appearance controls, a Quick Settings tile and a home-screen widget.

**Current version 1.3 · Android 9+ · Kotlin · Jetpack Compose · target API 36**

[Download debug APK](downloads/VolumeKeys-1.3-debug.apk) · [Unsigned release AAB](downloads/VolumeKeys-1.3-unsigned.aab) · [Build and test guide](docs/BUILD-AND-TEST.md) · [Original prompt](docs/ORIGINAL-PROMPT.md) · [Development history](docs/DEVELOPMENT.md)

## Problem statement

The owner's phone has broken volume up/down keys. Changing sound levels through Android settings interrupts whatever is on screen. The requested solution was a small floating control that could adjust Media while YouTube or another app stays open, with a compact mixer for the other sound streams.

The project started in an empty workspace during one Codex session. The goal was a working installable APK first, with an offline, free application and an honest handoff of device limitations and Play requirements.

## What the app does

- Floating volume up/down with tap and hold, a drag handle, edge snapping, collapsed mode and Stop.
- Media, ringtone, notifications, alarms, in-call and system controls where Android permits them.
- Media mute/unmute, supported ringer modes, actual volume readback and clear restrictions.
- Mint, iOS-inspired, Material-inspired and Noir styles with independent Auto, Round, Soft and Square shapes.
- Visible button width from **10 to 72 dp**, with touch areas at least 48 dp. Transparency ranges from 0% to 80%.
- Live appearance preview, saved position and selected stream, three editable presets.
- Quick Settings tile and home widget that open the mixer without overlay access.
- Offline operation with no ads, account, analytics, purchases or internet permission.

Android controls routing and may link sound channels. The app does not promise separate per-app or per-device volume. Overlays can be hidden by protected screens and system policy.

## Preview

These images are local Robolectric renders using simulated Android audio state. They are useful for inspecting layout and are not physical-device captures.

| Mixer | Appearance and shape | Minimum size |
| --- | --- | --- |
| ![Mixer](docs/screenshots/mixer-light.png) | ![Square buttons](docs/screenshots/material.png) | ![10 dp setting](docs/screenshots/small.png) |

## Install and try it

1. Download the APK from the link above and transfer it to your phone. This is a debug build signed for testing.
2. Install and open Volume Keys. The in-app mixer works immediately.
3. Tap Enable, open Android settings, allow Display over other apps, and return.
4. Allow notifications for a Stop shortcut if desired. Close the mixer and test the buttons while media plays.
5. Tap the grip for the mixer, or the pencil beside Floating keys for style, shape, size and transparency. Close the mixer to apply appearance changes.

The v1.3 APK uses the same debug certificate as earlier session builds, so it can be installed as an update. Production Play signing uses a different process.

## Prompt and how the scope evolved

The full original request is preserved in [docs/ORIGINAL-PROMPT.md](docs/ORIGINAL-PROMPT.md). It asked for an end-to-end Kotlin app, safe native overlay controls, no accessibility service or root, honest Android volume handling, original Material design, tests, APK/AAB packaging, and Play/privacy preparation.

Later feedback reported that the floating buttons were visible but Media stayed at 2. The owner also requested easier size/transparency controls, iOS/Android-inspired styles, independent shapes and a size range beginning at 10. [The development history](docs/DEVELOPMENT.md) records the changes and failures, including the limits of simulated tests.

**The owner has not yet confirmed that the updated relative-volume implementation fixes the reported phone behavior.** Automated passes are not a substitute for that acceptance test.

## Build

Install JDK 17 and Android SDK Platform 36 / Build Tools 35.0.0, then run from this repository.

~~~powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:testDebugUnitTest -PhostUi
.\gradlew.bat :app:assembleDebugAndroidTest :app:bundleRelease
# Requires a running emulator or an already authorized device
.\gradlew.bat :app:connectedDebugAndroidTest
~~~

On macOS/Linux run chmod +x gradlew and use ./gradlew. No signing credentials are included. The wrapper pins Gradle and verifies its distribution checksum. The [build guide](docs/BUILD-AND-TEST.md) contains SDK/install commands and output paths.

## Verification and unresolved limitations

The latest local build passed **22 tests**, comprising 13 JUnit rules tests and 9 Robolectric UI/Android simulation tests. Offline debug lint reported no issues. Debug APK signing, 16 KB zip alignment, bundletool validation and 64-bit native library segment alignment passed. The release AAB is unsigned.

Four connected Compose tests compiled but did not run. Android 16 emulator acceleration was unavailable, software emulation failed to reach a usable Android session, and adb encountered Windows sandbox directory restrictions. No physical-device, Bluetooth, call or actual cross-app touch delivery tests were performed by the agent.

The test runner exposed a Robolectric volume simulation limitation. Its relative-volume method uses a global stream setter, so overlay isolation from alarms/calls requires physical testing. The mixer uses stream-specific absolute writes. See [development notes](docs/DEVELOPMENT.md) for the evidence and required phone checks.

## Project files

| Path | Purpose |
| --- | --- |
| app/src/main | Kotlin app, Compose mixer, native overlay, tile, widget and resources |
| app/src/test | Unit tests |
| app/src/hostUi | Optional Robolectric rendering and UI tests |
| app/src/androidTest | Connected Compose tests |
| downloads | v1.3 debug APK, unsigned AAB and checksums |
| docs | Prompt, build guide, error history and UI renders |
| play | Original icon, feature graphic, privacy policy and Play worksheet |

[Privacy policy](play/privacy.html) · [Play submission worksheet](play/PLAY.md)

No Play submission, production signing or store approval has taken place. The specialUse foreground service is subject to Play review. The worksheet covers the declaration, demo, signing and applicable 12-tester/14-day closed test.

## Publication and privacy

This repository publishes application code, the user-authored build prompt, development notes, generated product renders and test binaries at the owner's request. Personal phone screenshots, credentials, signing keys, raw machine logs, SDK downloads and build caches are excluded.

No open-source license has been selected. Public visibility alone does not grant a broad reuse license. Third-party dependencies retain their own licenses.
