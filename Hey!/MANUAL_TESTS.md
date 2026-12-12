# Phase 0: Setup

- [x] Install Android SDK Platform 36 and Build-Tools 35.0.0. The app still targets API 34.
- [x] Connect an Android 8.0+ device with USB debugging enabled; `adb devices` lists it as `device`.
- [x] Run the unit and connected-device tests:

  ```powershell
  .\gradlew.bat testDebugUnitTest connectedDebugAndroidTest
  ```

- [x] Reinstall and launch the app; the screen and launcher label show “Hey!”:

  ```powershell
  .\gradlew.bat installDebug
  ```
