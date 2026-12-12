# Phase 1: Floating bubble

- [ ] Open Hey! and tap **Grant overlay permission**; Android's “Display over other apps” settings opens.
- [ ] Deny or revoke overlay access; Hey! explains permission is required and does not crash or start the bubble.
- [ ] Grant overlay access, return to Hey!, and tap **Show bubble**; a floating bubble appears above the app.
- [ ] Open another app; the bubble remains visible above it. Confirm the foreground-service notification where notifications are permitted; notification permission flow is Phase 5.
- [ ] Drag the bubble around; it follows the finger and snaps to the nearer screen edge on release without leaving the screen.
- [ ] Return to Hey! and tap **Stop bubble**; the bubble disappears and the service stops. Also verify the notification action where it is visible.
- [ ] Repeat on Android 8.0+; on Android 14, confirm the foreground service starts without a missing-type error.
