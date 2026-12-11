# AuraIsland

AuraIsland is an Android 8.0+ dynamic island prototype built with Kotlin and Jetpack Compose. It includes a Compose dashboard, a first-run permission flow, a floating overlay service, notification/accessibility service declarations, visual presets, and an Actions workflow that produces debug and release APKs.

## Build without Android Studio

### GitHub Actions

Push this repository to GitHub and run **Build AuraIsland APKs** from the Actions tab (or push to `main`/`master`). The workflow installs JDK 17, Android SDK 36, and Gradle 8.14.3, then uploads both APKs as the `aura-island-apks` artifact.

### Termux

Install the Java 17 and Gradle packages available for your Termux repository, then set `ANDROID_HOME` to an Android SDK containing platform 36 and build-tools 36.0.0:

```sh
gradle assembleDebug
gradle assembleRelease
```

The APKs are written to `app/build/outputs/apk/debug/` and `app/build/outputs/apk/release/`. Android SDK packages can be installed from Termux with `sdkmanager` if available; alternatively, use the GitHub Actions workflow for cloud builds.

## App setup

On first launch, grant the permissions you want to use. Display-over-other-apps permission is required for the island overlay. Notification access, accessibility access, and battery-optimization exemption are optional and are opened from Android's system settings. The app does not silently enable restricted access.

The dashboard offers an interactive preview, test activity presets, appearance and motion controls, module toggles, an app-filter text field, permission status, and a simple JSON settings export/import panel. The running overlay can be started or stopped from the dashboard.

## Current platform limitations

Some capabilities depend on OEM behavior, privileged access, or Android version. Shizuku and the required service plumbing are declared, but status-bar icon manipulation is not performed automatically; granting Shizuku does not imply user consent to modify system UI. Media controls require an active media session and notification listener access. Overlay positioning and landscape cutout handling vary by device firmware.
