# OrphalAndroidTools (OAT)

Minimalist, native Android overlay toolkit built in Kotlin with zero ads, zero tracking, and zero internet permission. Designed with first-class support for **Nothing OS** and **Shizuku**.

![Platform](https://img.shields.io/badge/Android-10%2B-000000?style=flat-square&logo=android&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-D71921?style=flat-square)
![Privacy](https://img.shields.io/badge/Internet_Permission-None-22C55E?style=flat-square)

---

## Features

### OAT Dynamic Island
- **Music Player**: Album art, dynamic cover accent glow, live equalizer bars, timeline bar, play/pause/skip controls, and configurable pause hold timer.
- **Custom Notification Bubbles**: Replace system heads-up popups with custom bubbles — tune presets (`OLED Pure`, `Frosted Glass`, `Nothing Dot`, `Neon Glow`), accent color, opacity, corner radius, border width, app icons, and auto-dismiss timing.
- **Live Indicators**: Screen recording with ticking timer, flashlight toggle, airplane mode, silent/vibrate/ring mode, and charging percentage + wattage readout.
- **Cutout Calibrator**: Highlight the resting pill red to align X/Y offset, width, and height cleanly around your front camera.

### Nothing Essential Key & Edge Bar
- **Essential Key Remap**: Map **Single Press**, **Double Press**, and **Long Press** to Silent/Vibrate/Ring, Animated Screenshot, Camera, Flashlight, Media Controls, Notification Shade, Quick Settings, or Lock Screen.
- **Side-Edge Animation**: Spring-animated confirmation pill sliding from the screen edge.
- **1-Click Essential Space Control**: Disable or restore `com.nothing.ntessentialspace` and `com.nothing.ntessentialrecorder` via Shizuku.
- **OAT Edge Bar**: Optional slim edge handle with spring-out quick toggles and haptic feedback.

### 1-Click Shizuku System Tweaks
- Disable stock Android heads-up popups with one switch.
- Hide status bar notification icons.
- Combine Wi-Fi and mobile icons into a custom minimalist status bar badge with live X/Y alignment sliders.

---

## Installation

1. Go to [**Releases**](../../releases) and download the latest `OAT-*.apk`.
2. Install the APK on your Android device.
3. On Android 13+: Open **App Info -> ⋮ (top right) -> Allow restricted settings**.
4. Open **OAT** and enable **Accessibility Service**, **Notification Access**, and optionally **Shizuku**.
5. Set **Battery -> Unrestricted** in App Info for reliable background operation.

---

## Creating a New Release / Patch

1. Open the **Actions** tab on GitHub and select **Build & Release OAT**.
2. Click **Run workflow**.
3. Enter a version tag (e.g. `v1.0.1`) and optional patch notes.
4. GitHub automatically compiles the APK, calculates the SHA-256 checksum, and publishes a new Release.

---

## License

Released under the [MIT License](LICENSE).
