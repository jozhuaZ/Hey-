# Hey!

An Android-only reminder app that will show due reminders in a floating bubble.
The project is being built phase by phase; Phase 1's floating bubble is complete.

## Requirements

- JDK 17 or newer
- Android SDK Platform 36 and Build-Tools 35.0.0 (the app targets API 34)
- Android 8.0 (API 26) or newer

## Build and test

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```

Connect a device with USB debugging enabled and confirm it is available with
`adb devices` before running the instrumented test.

To install the app on the device after testing, run:

```powershell
.\gradlew.bat installDebug
```

## Project principles

- Local data only; no accounts, analytics, or server.
- No Google Play Services or Firebase dependencies.
- Open source under the MIT License.

## Development status

- [x] Phase 0: Android setup
- [x] Phase 1: Floating bubble ([manual checklist](./MANUAL_TESTS_PHASE1.md))
- [ ] Phase 2: Expandable card ([manual checklist](./MANUAL_TESTS_PHASE2.md))
- [ ] Phase 3: Reminders data and UI
- [ ] Phase 4: Scheduling
- [ ] Phase 5: Actions and reliability
- [ ] Phase 6: Permission onboarding
- [ ] Phase 7: Open-source release
