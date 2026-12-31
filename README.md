<div align="center">

# CarbonLift

**Pure strength tracking. Zero clutter. 100% offline & ad-free.**

[![Downloads](https://img.shields.io/github/downloads/mettlef/carbon_lift/total?style=for-the-badge&color=1A82FF&label=Downloads)](https://github.com/mettlef/carbon_lift/releases)
[![Latest Release](https://img.shields.io/github/v/release/mettlef/carbon_lift?style=for-the-badge&color=1E2634&label=Release)](https://github.com/mettlef/carbon_lift/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-34C759?style=for-the-badge&logo=android&logoColor=white)](https://github.com/mettlef/carbon_lift/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#tech-stack)

An open-source Android workout & strength tracker inspired by clean gym-logging workflows — built with zero accounts, zero subscriptions, zero ads, and full local data ownership.

This project is a fork of [Evilcmd/CarbonLift](https://github.com/Evilcmd/CarbonLift/).

[Download Latest APK](https://github.com/mettlef/carbon_lift/releases/latest) · [Report an Issue](https://github.com/mettlef/carbon_lift/issues)

</div>

---

## Download & Install

> Starting with [v1.4.3](https://github.com/mettlef/carbon_lift/releases/tag/v1.4.3), this fork uses its own signing key. If you're switching from the original app or a debug build, [back up your data](#back-up-and-restore) before uninstalling it. You can restore the backup after installing this fork.

1. Go to the **[Latest Release](https://github.com/mettlef/carbon_lift/releases/latest)** page.
2. Download the `.apk` file under **Assets**.
3. Open it on your Android device (Android 8.0+) and allow installation from your browser/file manager if prompted.

> For automatic update notifications, add `https://github.com/mettlef/carbon_lift` to **[Obtainium](https://obtainium.imranr.dev/)**.

---

## Features

- **1,511-Exercise Library + Custom Exercises**
  - Search by name, equipment, or muscle group. The library includes 1,322 demonstration GIFs and shows muscle badges alongside them.
  - Open an exercise to see its primary and secondary muscles from the front and back. Tap the diagram to enlarge it, then select a muscle to highlight it individually.
  - Create and edit custom exercises with your own photos/GIFs — historical workout logs stay intact even if you rename or delete a custom exercise.
- **8 Tracking Modes**
  - `Weight & Reps`, `Bodyweight Reps`, `Weighted Bodyweight`, `Assisted Bodyweight`, `Duration`, `Duration & Weight`, `Distance & Duration`, and `Weight & Distance`.
- **Fast Live Workout Logging**
  - Warm-up & working sets, previous performance lookup (any workout or same routine), inline/modal rest timer with custom sound & volume controls, optional RPE tracking, and built-in barbell plate calculator.
  - Edit weights and reps with a compact keypad that keeps the selected set visible.
  - The stopwatch and timers for workouts, rest periods and timed sets keep counting while the screen is locked.
  - Turn on **Mute all sounds** under **Profile → Settings → Workouts → Sounds** to keep vibration and silence workout alerts without changing individual volumes.
  - **Live PR Detection:** Real-time personal record badges for Heaviest Weight, Estimated 1RM, Best Set Volume, Best Reps, and type-specific equivalents.
- **Unlimited Routines & Folders**
  - Organize workouts into custom folders with no artificial caps or paywalls.
- **Deep Analytics & History**
  - Muscle distribution radar chart, anatomical front/back muscle intensity diagram, set counts per muscle, 1RM & volume progression charts, workout calendar, and body measurements tracking.
  - Tap a muscle in Statistics to see which exercises contributed the most weighted sets in the selected period. A primary muscle gets one set and each secondary muscle gets a quarter. Warm-ups count half as much.
- **100% Offline & Portable**
  - Everything lives locally on your device. Export a full ZIP backup or share workout history in Hevy CSV format.

## Back up and restore

1. Finish any active workout. In **Settings → Export & Import Data**, choose **Export Full Backup (.zip)**.
2. Save the file outside the app, for example in Downloads. The ZIP contains your saved workouts, records, routines, folders, measurements, custom exercises, profile, preferences and attached media. Keep it private because it is unencrypted.
3. On the destination device, choose **Import Data** and select the intact ZIP. CarbonLift merges records, skips identical entries and applies the saved settings. Android 13 and later also support restoring the app language.

Older JSON backups still import. They leave settings unchanged and can only reuse attachments still present on the device. CSV transfers completed workout sets and notes only.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (Dark & Light themes)
- **Persistence:** Room (SQLite) + Jetpack DataStore
- **Media:** Coil (GIF & image loading)
- **Serialization:** Kotlinx Serialization (JSON manifest with streamed ZIP attachments)

---

## Build from Source

Requires Android Studio / JDK 17+ and Android SDK (compileSdk 36, minSdk 26).

```bash
git clone https://github.com/mettlef/carbon_lift.git
cd carbon_lift
./gradlew testDebugUnitTest assembleDebug
```

The debug APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Third-Party Notices

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for exercise dataset and demonstration GIF attributions.
