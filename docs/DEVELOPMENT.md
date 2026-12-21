# Development history and errors

This account records observable work from the Codex build session on 21 December 2026. It describes failures and fixes without treating an attempted fix as confirmed device behavior.

## Starting point

The workspace contained no relevant Android project. There was a JDK 17 installation and a Gradle distribution, but no usable Android SDK or Compose dependency cache. A standalone Kotlin project was created. SDK packages and dependencies were downloaded from official sources, with SDK archive checksum checks and a pinned Gradle wrapper distribution checksum.

The original prompt is in ORIGINAL-PROMPT.md. The app was designed around AudioManager, TYPE_APPLICATION_OVERLAY, a user-started specialUse foreground service, a Compose mixer and a lightweight native View for cross-app controls.

## Versions and user feedback

| Version | Changes |
| --- | --- |
| 1.0 | Initial mixer, floating keys, presets, settings, tile and widget. |
| 1.1 | Floating keys switched to relative AudioManager adjustments with Android's volume UI. Readback moved 155 ms after the event. Added four styles, 48–72 dp size and 0–80% transparency preview. |
| 1.2 | Added independent Auto, Round, Soft and Square shapes. |
| 1.3 | Lowered visible minimum size to 10 dp. Retained 48 dp touch areas and added persistence/rendering verification. |

The user reported that tapping the visible overlay produced a message saying Android kept Media at 2. This proves that input reached the app and that the immediate absolute-write readback did not show the requested value. It does not establish why that device kept the level unchanged.

The update uses adjustStreamVolume with ADJUST_RAISE/ADJUST_LOWER and FLAG_SHOW_UI for floating keys. It reads the result after 155 ms and stops repeat with a message if the value remains unchanged. It never sends an extra adjustment just because a read might be stale. In-app precise controls continue using stream-specific setStreamVolume. The owner still needs to confirm the result on the affected phone.

## Errors encountered and resolutions

| Failure or finding | What happened | Resolution or remaining limit |
| --- | --- | --- |
| Network blocked | Initial Google SDK lookup could not resolve its host. | Requested network permission and retried. Later grants also enabled Gradle's local process connection. |
| Incomplete SDK downloads | Some large transfers stalled or reset. An early parallel downloader failed on XML collection handling and a duplicate platform-tools transfer held a file lock. | Corrected package selection, verified archive hashes and retried large downloads in ranges. |
| Incomplete local tools | A Python installation path contained support directories without a usable interpreter. | Used PowerShell, Java and Node for local setup and asset tasks. |
| Early Kotlin compilation | MainActivity referenced UI functions before the Mixer file had been written. | Completed the UI source and rebuilt successfully. |
| Dependency download failures | Gradle initially encountered host-resolution failures while resolving Android and Netty artifacts. | Retried with the available network permission and completed the cache. |
| Concurrent Gradle processes | Separate builds timed out on the Gradle journal lock. | Ran the combined verification tasks sequentially in one build. |
| Quick Settings lint error | Lint rejected the deprecated startActivityAndCollapse(Intent) call despite an API branch. | Used AndroidX TileServiceCompat and PendingIntentActivityWrapper. |
| Backup and static reference warnings | Lint flagged missing extraction rules and a static service reference. | Added backup exclusions, disabled legacy full backup, and used WeakReference with cleanup. |
| API-dependent widget fields | API 31 widget attributes appeared in a resource shared with API 28. | Moved those attributes to an xml-v31 resource. |
| AAB temporary file access | Packaging could not move a ZIP from the sandbox's temporary directory into the workspace. | Configured Java and shell temporary directories inside work, then built and validated the AAB. |
| Robolectric temporary directory | Downloaded Android test artifacts could not create their temporary parent path. | Used the workspace temporary directory and a local test home. |
| Preset UI test failures | A dialog test timed out on idleness and later could not reach Save. | Moved preset editing into the scrollable mixer and verified save/navigation. |
| Relative volume simulation | After adopting relative adjustments, an alarm-isolation test failed because Robolectric's implementation calls its global volume setter. javap inspection of ShadowAudioManager confirmed it. | Kept stream-specific absolute writes in the mixer. Real overlay isolation remains a physical-device test. |
| Emulator boot | Android 16 x86_64 emulator reported no available hardware acceleration. Forced software emulation did not produce a usable Android session. | Used native Robolectric graphics for local UI review. No emulator pass is claimed. |
| adb initialization | Current and older platform-tools failed to initialize the Windows profile .android directory under the sandbox. | Workspace-home attempts and an additional filesystem grant did not resolve it. No physical device was accessed. |
| Gradle compatibility notice | Gradle reports deprecated features that will need attention before a future Gradle 9 upgrade. | Versions remain pinned to the successfully built combination. No untested upgrade was introduced. |

## Verification evidence

The final v1.3 run completed assembleDebug, testDebugUnitTest with the optional hostUi source set, assembleDebugAndroidTest, bundleRelease and lintDebug successfully. Reports showed 13 JUnit tests and 9 host UI tests, with zero failures and zero skips. Offline lint reported no issues.

APK signature verification and zipalign with 16 KB checking passed. bundletool 1.18.1 validated the unsigned AAB. jarsigner reported it unsigned. The merged app permissions did not include INTERNET. arm64-v8a and x86_64 native load segments had 16384-byte alignment.

The debug certificate matched previous builds. No debug keystore, upload key or signing password is published.

Native Robolectric renders were inspected for the light/dark mixer, light/dark settings, native overlay, style variations and the 10 dp setting. The renders are simulated UI evidence. They do not demonstrate a live overlay over another app.

## Design decisions and limitations

- Android 9/API 28 provides documented per-stream minimum volume support.
- The default floating stream is Media. Routing remains under Android's control.
- Linked alert channels are labeled conservatively. Presets never write both ringtone and notifications.
- Default presets only change Media. Users may opt into ringtone.
- The service has no boot launch, watchdog or sticky restart. Stop removes its window and foreground state.
- DND access is not requested. Blocked transitions direct the user to Android settings.
- At visible widths below 48 dp, the window keeps accessible touch areas. Transparent padding beside the thin rail belongs to those touch areas.
- iOS and Material labels describe original visual inspiration. No competitor code or assets were copied.
- No custom haptic permission or effect was added.
- Public source publication does not constitute Play release or approval.

## Acceptance still needed on the affected phone

Install the updated APK and verify Media changes while playback is active. Test tap, hold, release and cancellation. Compare Android's panel with the app readback. If Android still refuses changes, use the system slider and report the phone model, Android version and exact behavior.

Also check speaker/wired/Bluetooth routing, alarm/call isolation, alert linkage, DND, rotation/insets, lock and protected screens, notification denial, permission revocation, Stop/reopen, force stop/process death, tile launching, widget launching and TalkBack.

These were explicitly not claimed as completed. The original brief also requested store screenshots and a demo video. Reproducible capture instructions are provided in play/PLAY.md. No real-device screenshot set or demo video was produced.

## Public documentation choices

The repository includes the original build prompt and a factual summary of subsequent feedback. It omits the owner's personal screenshot because it includes unrelated phone content. Machine paths and raw logs were omitted from public evidence. No license was chosen on the owner's behalf.
