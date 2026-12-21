# Volume Keys 1.3

Install the update over version 1.0, then reopen the app and tap Enable. The floating buttons now use Android’s relative volume adjustment API with system feedback. The previous build set an absolute level and immediately compared it with Android’s return value. On the reported phone Media stayed at 2. The new code checks again after 155 ms and stops repeating if the level has not changed. No duplicate adjustment is sent. If Android still blocks the app, drag the system volume slider or use Android Sound settings.

Tap the pencil by Floating keys to try Mint, iOS, Material or Noir. Choose Auto for the original style, Round for circles, Soft for rounded squares or Square for nearly straight corners. Size ranges from 10 to 72 dp and transparency from 0% (solid) to 80%. The preview uses the same native button styling. Close the mixer to apply it to the floating window.

Native Kotlin utility for Android 9 or newer. The launcher and Quick Settings tile open a Material 3 mixer. A small optional Android View places real volume controls over ordinary apps. No internet, account, ads or payments.

## First run on your phone

1. Transfer **VolumeKeys-1.3-debug.apk** to the phone, open it and install. Allow installation from that source only if Android asks. You can turn that permission off again afterward. Open Volume Keys and try Media immediately.
2. Tap **Enable → Open Android settings → Volume Keys**. Allow **Display over other apps** and return. Allow notifications for a convenient Stop shortcut, or decline and use the mixer’s Stop button. Without overlay access choose **Use without floating buttons**. The mixer still works.
3. Close the mixer with × and open YouTube. Tap + or − for one step, hold for repeat and release to stop. Tap the middle grip to reopen the mixer, drag it to either edge or hold to collapse. Tap a collapsed button to expand. **Stop** removes the window and service. Reopen the app and tap **Enable** to start again.

The sliders icon opens Settings. Choose channel, edge, size, opacity, collapsed state and appearance. Edit your phone’s Quick Settings tiles and add Volume Keys for access without an overlay.

## Build and install

Use the included wrapper, JDK 17 and an Android SDK with Platform 36, Build Tools 35.0.0 and Platform Tools. Android Studio can install these components. For a command-line install with Android command-line tools already on PATH, review and accept applicable SDK licenses when prompted. Run from the unzipped VolumeKeys directory in PowerShell.

~~~powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
# Set JAVA_HOME to your installed JDK 17 if it is not already configured.
sdkmanager "platforms;android-36" "build-tools;35.0.0" "platform-tools"
.\gradlew.bat :app:assembleDebug
& "$env:ANDROID_HOME\platform-tools\adb.exe" devices -l
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r .\app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest :app:bundleRelease
.\gradlew.bat :app:testDebugUnitTest -PhostUi
# With an unlocked, authorized phone or a running emulator
.\gradlew.bat :app:connectedDebugAndroidTest
~~~

On macOS/Linux use chmod +x gradlew and ./gradlew instead. The first build downloads dependencies. Only the development tools use the network. Host rendering needs extra Robolectric downloads. Generated preview PNGs are under app/build/review. Gradle outputs app/build/outputs/apk/debug/app-debug.apk and app/build/outputs/bundle/release/app-release.aab. The handoff copies are VolumeKeys-1.3-debug.apk and VolumeKeys-1.3-unsigned.aab. The AAB requires your upload signature for Play. Do not install the AAB directly. Different debug or Play certificates for the same package require uninstalling the previous build, which clears its preferences.

## Design and Android behavior

- Gradle 8.14.3, AGP 8.11.2, Kotlin/Compose compiler 2.1.21, Compose BOM 2025.06.01 and JDK 17. Minimum API 28 provides [per-stream minima](https://developer.android.com/reference/android/media/AudioManager#getStreamMinVolume(int)) and the modern overlay type without legacy window fallbacks. Compile and target 36 meet the [phone requirement effective 31 August 2026](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en).
- Media follows Android routing, whether speaker, wired or Bluetooth. No forced routing, per-device storage, per-app volume, boosters, locks or background audio. Media mute uses Android mute/unmute, leaving alarm and call streams alone. Increase the slider if the underlying volume was already zero.
- Ringtone, notifications, alarm, call and system levels use [AudioManager](https://developer.android.com/reference/android/media/AudioManager). In-call controls require a recognized active call/communication mode and may be restricted. Fixed or inaccessible streams are labeled. Volume groups where available and observed paired changes help identify linked alerts. Unknown links are labeled conservatively. No test writes are sent to probe linkage. Presets preview media and optional ringtone percentages, rounded to supported steps. They never address notification, system, alarm or call directly. A blocked preset can apply partially. Check the actual readback.
- Changes are re-read after writes, opening and resuming. While the mixer is visible and resumed it also refreshes every 1.1 seconds for outside changes. No background volume polling. Slider changes commit on release. Ringer transitions can be refused by DND, vendor policy or lack of vibration. No notification-policy access is requested. Choose Android Sound settings if a change is blocked.
- [Overlay access](https://developer.android.com/reference/android/provider/Settings#canDrawOverlays(android.content.Context)) is optional. The view uses [TYPE_APPLICATION_OVERLAY](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#TYPE_APPLICATION_OVERLAY), a small non-focusable, non-touch-modal window, and explicit lock/screen checks. It is hidden while the mixer is open. System and protected screens can hide it. The app does not circumvent those restrictions. The visible rail ranges from 10 to 72 dp. Each touch area remains at least 48 dp, including padding to the sides of narrow buttons. Repeat starts after 480 ms, then fires every 180 ms until cancellation, release or a boundary.
- The visible user action starts a non-sticky specialUse foreground service. Notification denial can hide its drawer entry. Android may still show it in [Active apps](https://developer.android.com/develop/ui/views/notifications/notification-permission). Press Stop in the mixer at any time. Revocation may cause Android to terminate the process. Force stop, reboot and process death do not trigger automatic restarts. Reopen and enable manually. OEM battery policies and background activity rules may interfere. If the grip cannot open the mixer, use the launcher or [Quick Settings tile](https://developer.android.com/develop/ui/views/quicksettings-tiles). No battery exemption, accessibility service or root is needed.
- The optional two-cell **Open mixer** widget launches the same activity without overlay access or a background refresh timer. Long-press a blank area on your home screen, choose Widgets → Volume Keys and place it on the screen. No custom haptics or vibrations are requested.

## Verification

Run on Windows, 21 December 2026. The debug APK, unsigned release AAB and debug instrumentation APK built successfully. All 22 local tests passed with no skips.

| Check | Result |
| --- | --- |
| JUnit | 13 passed. Single-step bounds, nonzero minima, fixed/unavailable streams, refreshed values, preset channel isolation, linked alerts, minimum ringtone, DND/fixed transitions, permission/lock/visibility gating, rotation and tiny bounds, immediate taps, hold/release and stale callback cancellation. |
| Robolectric API 35 with native graphics | 9 passed. Minimum-size persistence at 10 dp, style, size and transparency persistence, light/dark mixer and settings, overlay tap up/down, rendering and simulated revocation, declining setup and navigating to privacy, external volume change and media-only step, stopping/reopening with notification permission denied, saved placement across activity recreation and preset editing, and widget launch without overlay access. Audio, permissions and windows are simulated. Robolectric 4.15.1 models relative volume adjustments with a global stream setter. The host test verifies Media moves by one but cannot verify isolation on the real overlay path. The mixer uses a stream-specific absolute setter and passed the alarm and call isolation test. |
| Visual review | Inspected light/dark renders of the 360 × 640 dp mixer and settings and the separate 52 × 156 dp Android View. Stream rows now stack at larger font scales, and preset editing is inline so Save is accessible in the scrolling mixer. Screens can scroll for additional controls. These are host renders, not Play screenshots. |
| Lint | Debug lint and release vital checks passed. Offline debug lint reported no issues. |
| Packaging | apksigner verified the debug signature. zipalign passed the 16 KB check. bundletool 1.18.1 validated the AAB. jarsigner confirmed it is unsigned. Both merged manifests use API 28–36 and include no internet permission. Packaged arm64-v8a and x86_64 shared library load segments have 16 KB alignment. |
| Device coverage | Four connected Compose tests compiled but did not run. The API 36 emulator reported unavailable hardware acceleration. Software emulation did not reach a usable Android session. Both tested adb versions failed to initialize the Windows profile directory under sandbox restrictions. No physical device was accessed. |

Still unverified on a real OS are cross-app display and touch delivery, actual permissions and notifications, OEM audio linkage, DND behavior, route changes, calls, the Quick Settings shade, lock screen, real rotation and process termination. Capture steps and the physical checks below cover these gaps. No real-device behavior has been inferred from the host tests.

## Phone acceptance before relying on the keys

- Start at modest media volume. Compare one tap, a held press, cancellation and release against Android’s sound panel while another app is open. Tap just outside the keys. Rotate, move to both edges, collapse, unlock and check the saved placement. Test large text and TalkBack.
- Check speaker, wired and Bluetooth if available. Verify media mute/restore leaves alarm and call levels unchanged. Compare ring and notification readbacks, including linked devices, fixed outputs, DND and system sounds. Test call volume only during a safe ordinary call. Confirm changes made in Settings appear on return.
- Decline and revoke overlay access. Confirm the mixer and tile still open. Deny notifications, stop in the mixer, re-enable, then check notification Stop when allowed. Confirm no return after force stop, process loss or reboot until enabled again. Protected screens may hide the keys by design.
- For publication, use [the Play worksheet](play/PLAY.md), [privacy page](play/privacy.html), icon and feature graphic. No account, remote resources, production signing key or listing was created. No files were uploaded.


