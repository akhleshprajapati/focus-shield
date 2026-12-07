# FocusShield v2.0

A focused Android distraction-blocking and session-tracking app built with **Kotlin** and **Jetpack Compose**, automated with **GitHub Actions** CI/CD.

---

## Features

### Smart Video Controls (24/7)
* **YouTube Modes:** Switch between **Off**, **Shorts Only**, and **Full App**.
* **Instagram Modes:** Switch between **Off**, **Reels Only**, and **Full App**.
* **Instagram Reels Only Flow:** Keeps **Home Stories**, **Messages**, and **Profile** accessible while pushing back **Reels**.

### Focus Timer & Strict Mode
* **Preset Focus Durations:** Quick timer presets (`1m`, `15m`, `25m`, `45m`, `60m`).
* **Strict Mode:** Locks **Stop** and **Reset** controls until the active focus session completes.
* **Custom App Blocking:** Search and select installed apps to block during active focus sessions.

### Daily Stats & Custom Block Screen
* **Daily Counters:** Tracks **Blocked today** and **Focused today** minutes directly in the app.
* **Custom Block Screen:** Launches `BlockedActivity` when a blocked app or mode is triggered.

---

## Project Structure

### Core Application Files
* `MainActivity.kt`: Jetpack Compose UI for timer controls, Strict Mode, smart video modes, app search/selection, and daily stats.
* `FocusBlockerService.kt`: Android `AccessibilityService` handling app blocking, YouTube Shorts detection, and Instagram Reels detection.
* `BlockerPrefs.kt`: Shared preferences storage for focus sessions, app modes, blocked apps, and daily statistics.
* `BlockedActivity.kt`: Dedicated screen shown when a blocked app is accessed.

### CI/CD Pipeline
* **GitHub Actions:** Automatically builds the project and produces the `app-debug.apk` artifact on repository pushes.

---

## Setup & Installation

### 1. Build via GitHub Actions
* Push changes to the repository branch configured in your GitHub Actions workflow.
* Open the **Actions** tab, select the completed workflow run, and download the APK artifact (`FocusShield-debug-apk`).
* Extract `app-debug.apk` from the downloaded `.zip` archive.

### 2. Install on Android Device
* Transfer `app-debug.apk` to your Android device and tap the file to install.
* If upgrading from an older build and Android rejects an in-place update, uninstall the previous build first and install `app-debug.apk` fresh.
* If Google Play Protect prompts during sideloading, handle it according to your device security settings and keep Play Protect enabled afterward.

### 3. Enable Accessibility Service
* Open **FocusShield** on your device.
* Tap **Enable** on the blocker engine card (or go to **Settings → Accessibility → Downloaded apps → FocusShield**).
* Toggle **FocusShield** on so the status shows **Blocker Engine: Active**.

---

## Privacy & Permissions

### Accessibility Service Usage
* FocusShield uses Android's `AccessibilityService` solely to detect foreground package changes, identify Shorts/Reels views, enforce selected focus rules, and launch the block screen.
* Blocking rules are evaluated locally on your device.

### Data Storage
* Focus timers, mode selections, selected apps, and daily block/focus counts are stored locally on your device via `BlockerPrefs`.
* No external analytics or cloud tracking servers are required for core blocking functionality.

---

## Roadmap

### Google Play Store
* **Coming Soon:** A polished release of **FocusShield** is planned for the **Google Play Store** after final release signing, store listing preparation, and compliance checks.
*
