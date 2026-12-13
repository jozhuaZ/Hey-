# Phase 1: Floating bubble

- [X] Run the automated unit and connected-device tests:

```powershell
.\gradlew.bat testDebugUnitTest connectedDebugAndroidTest
```

- [X] Open Hey! and tap **Grant overlay permission**; Android's “Display over other apps” settings opens.
- [X] Deny or revoke overlay access; Hey! explains permission is required and does not crash or start the bubble.
- [X] Grant overlay access, return to Hey!, and tap **Show bubble**; a floating bubble appears above the app.
- [X] Open another app; the bubble remains visible above it. Confirm the foreground-service notification where notifications are permitted; notification permission flow is Phase 5.
- [X] Drag the bubble around; it follows the finger and smoothly snaps to the nearer screen edge on release without leaving the screen.
- [X] While dragging, confirm a **Delete** target appears at the bottom center and highlights when the bubble is over it.
- [X] Release the bubble over **Delete**; the bubble and foreground service disappear. Release outside it to keep the bubble.
- [X] Return to Hey! and tap **Stop bubble**; the bubble disappears and the service stops. Also verify the notification action where it is visible.
- [X] Repeat on Android 8.0+; on Android 14, confirm the foreground service starts without a missing-type error.
