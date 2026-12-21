# Volume Keys · release worksheet

Draft for the owner. No submission, upload, signing enrollment or public hosting has taken place.

## Store listing

**Title** — Volume Keys

**Short description** — Replace broken volume buttons with floating keys and a compact sound mixer.

**Full description**

Change the volume without leaving a video, a game or a call. Tap + or − for one step, or hold to keep adjusting. The floating keys start on Media, so your first tap changes playback volume.

Drag the grip to either side of your screen. Tap it to open the mixer or hold it to tuck the buttons away. Choose your button size, opacity and light or dark theme.

Adjust media, ringtone, notifications, alarms, in-call audio and system sounds where your phone allows it. Save three everyday presets. Each starts with media only. You can include ringtone when you edit a preset.

Prefer a clear screen? Use the app, add the Volume Keys Quick Settings tile or place the mixer widget on your home screen. Floating buttons are optional and require permission to display over other apps. You can stop them from the mixer or notification.

Android manages speaker, headphone and Bluetooth routing. Some phones link alert volumes, restrict ringer changes or hide overlays on protected screens. Volume Keys respects these limits.

All features are free. No ads, tracking, account or internet connection.

## Assets and reproducible phone captures

Use icon-512.png and feature-1024x500.png. Capture the real app with no private messages, copyrighted media or account information visible. Follow the [Play asset rules](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en). Use a clean 720 × 1280 or 1080 × 1920 portrait Android phone/emulator. Verify large type separately. Keep screen captures unaltered and show the app in use.

1. Open Volume Keys, set Light, right edge, 52 dp and 96% opacity. Enable the keys, grant overlay access and return. Close the mixer. Open Calculator with a simple calculation and place the keys clear of its keypad. Capture as light-keys.
2. Tap the grip and capture light-mixer with Media visible. Tap the sliders icon and capture light-settings at the top. Scroll down for an optional presets shot from the mixer.
3. Select Dark and repeat for dark-keys, dark-mixer and dark-settings. Capture the collapsed state separately if desired. Inspect each image at phone size. Check contrast, clipping, gesture/navigation bars, tap reach and system overlays.
4. With USB debugging already authorized, use the following for each image, replacing the label. Keep at least two accurate phone screenshots for the listing. Local review renders should never be submitted as phone screenshots.

~~~powershell
adb shell screencap -p /sdcard/light-keys.png
adb pull /sdcard/light-keys.png .
~~~

## App content drafts

- Tools, free. No ads, in-app purchases, login, restricted areas or ads ID. All functionality is available to review. Explain optional overlay access in reviewer instructions. No external app accounts or sign-in are needed.
- [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en) — No collection or sharing of required user data types. App preferences, audio state, DND checks and display position are processed locally. No server or SDK transfers. Account creation and account deletion are inapplicable. Do not claim an independent security review. Re-audit final dependencies and merged permissions before confirming.
- Privacy — publish privacy.html at a stable, public, non-geofenced HTTPS URL without login, downloads or editing. Supply the actual support email in Play Console and preferably replace the contact reference in the HTML with the same address before hosting. Enter the URL in Play Console. The in-app policy is under Settings → Privacy.
- [Content rating and access](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en) — utility, no violence, sexual material, language, gambling, drugs, fear, user interaction, location sharing, digital purchases, user-generated content or browsing. Complete the current IARC form honestly. IARC determines the rating. Confirm your actual target audience and developer details. No child-directed marketing or unrelated declarations are assumed.
- No accessibility service, VPN, device admin, billing, microphone, contact, call log, broad storage, full-screen notification intent, battery exemption or notification-policy access. No network permission. AndroidX may merge an app-private signature permission for receiver protection.

## Foreground service and overlay declaration

Use the [specialUse type](https://developer.android.com/develop/background-work/services/fgs/service-types#special-use) and disclose FOREGROUND_SERVICE_SPECIAL_USE in [Play Console App content](https://support.google.com/googleplay/android-developer/answer/13392821?hl=en). Approval is discretionary. Do not claim media playback or an accessibility exemption.

**Proposed justification** — The user explicitly enables an always-reachable replacement for damaged hardware volume buttons. A visible application overlay receives taps and holds for a user-selected stream while another app is in front. The service owns this small window. Deferring or interrupting it removes the controls exactly when the user needs them. The session starts from a visible activity, continues only while enabled and stops from the mixer or notification. There is no media playback, background recording, scanning, scheduled work, boot launch or watchdog. No standard foreground service category describes this user-operated overlay.

**Permission rationale** — SYSTEM_ALERT_WINDOW is optional and essential only for the cross-app keys. The app explains the special access before opening Android settings. MODIFY_AUDIO_SETTINGS changes device levels and supported ringer modes. FOREGROUND_SERVICE and its special-use permission support the explicit session. POST_NOTIFICATIONS is optional for the ongoing notification and stop action. The user can always open the mixer. If review rejects the service, resolve the objection or ship a clearly scoped mixer/tile build without its service and overlay permissions. Do not relabel the service.

**Demo checklist** — record a clean device with touch indicators. Show the working mixer before any permission, voluntary Enable, disclosure, Android overlay grant and return, optional notifications, keys over another app, tap/hold/release, dragging and a touch outside, grip to mixer, notification Stop, reopening, Stop with notifications off and the tile without overlay access. Include the interruption impact and show keys gone after Stop. Use a reviewer-accessible video URL when submitting. No video was uploaded.

## Submission sequence for the owner

1. Verify the permanent application ID is available before the first upload. Confirm title, contact, countries, target audience, developer identity and any account/device checks. Recheck [target SDK](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en). On 21 December 2026 new Android phone apps require Android 16/API 36 or higher. This build targets 36.
2. Run the phone checklist in the README. Review the Play pre-launch report, current permissions, app bundle compatibility including 16 KB page size and any native library warnings. Increase versionCode for subsequent uploads.
3. Use [Play App Signing](https://developer.android.com/studio/publish/app-signing) and sign the release bundle with your private upload key using Android Studio → Generate Signed Bundle or APK → Android App Bundle. Keep keys and passwords outside this project and back them up securely. The unsigned AAB is an input for signing. It cannot be installed directly or uploaded unsigned. The debug APK uses the standard debug certificate and is only for local testing.
4. Host the policy, add the assets and actual device captures, complete the declarations and supply the demo. Use internal testing first. If the personal developer account was created after 13 November 2023, follow [closed test requirements](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en). Publish a closed test, recruit enough genuine testers to keep at least 12 opted in continuously for 14 days, collect usage and feedback, address issues, then apply for production access and answer the testing/readiness questions. A dropout may delay eligibility. Internal testing alone does not count. Follow any additional requirements shown for your account.
5. Submit for production review only after eligibility and all declarations are complete. Approval and timing remain with Google.

## Design research

[Always visible volume button](https://play.google.com/store/apps/details?id=com.alwaysvolumebutton) informed direct floating access. [Assistive Volume Button](https://play.google.com/store/apps/details?id=com.nitin.volumnbutton) suggested movable edge placement, size and opacity. [Netroken Volume Control](https://play.google.com/store/apps/details?id=netroken.android.persistfree) suggested editable one-tap presets. All controls, artwork and copy here are original. No competitor assets or code are included.
