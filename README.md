# Car Home – Android car head-unit launcher

A lightweight home screen (system UI) for Android car players / head units.

- **Min SDK 14** (Android 4.0) up to Android 14+
- No AndroidX or support libraries – plain framework code, small and fast
- Landscape layout for 1024×600 / 1280×720 units, plus a portrait layout for vertical screens

## Features

| Part | What it does |
|---|---|
| Home screen | Big clock and date, battery (hidden on units without one), 6 large tiles, favourites dock |
| Tiles | Navigation, Music, Phone, Radio, Settings, All Apps. Tap to open; **long-press to pick any app** for that tile |
| Smart defaults | Finds Google Maps / Waze / OsmAnd, Spotify / YouTube Music, and common MTCx / FYT (`com.microntek.*`, `com.syu.*`) radio, music and Bluetooth apps |
| App drawer | Every installed app, alphabetical, with search. Long-press → Add to dock / App info / Uninstall |
| Dock | Your favourite apps along the bottom. Long-press to remove |
| Background service | Low-priority foreground service, `START_STICKY`, restarts itself, keeps the app list cached and refreshes it when apps are installed or removed |
| Boot start | Starts on `BOOT_COMPLETED` and quick-boot (`QUICKBOOT_POWERON`) used by many head units |
| Rotary / D-pad | Tiles and apps show a focus outline so hardware knobs and buttons work |

## Build the APK

### Option A – GitHub (no software needed)
1. Create a new GitHub repository and upload the contents of this folder (keep `.github/`).
2. Open the **Actions** tab → **Build APK** runs automatically (or press *Run workflow*).
3. When it finishes (about 3–5 min), download **CarHome-apk** from the run page. Unzip it to get `CarHome-1.0.apk`.

### Option B – Android Studio
1. *File → Open* this folder. Let Gradle sync.
2. *Build → Build Bundle(s) / APK(s) → Build APK(s)*.
3. APK: `app/build/outputs/apk/debug/app-debug.apk`

### Option C – Command line (JDK 17 + Android SDK installed)
```
./gradlew assembleRelease
```
APK: `app/build/outputs/apk/release/app-release.apk`

The release build is signed with the debug key so it installs directly. Use your own keystore if you ever publish it.

## Install on the head unit
1. Copy the APK to a USB stick, open it with the unit's file manager and install (allow *Unknown sources* if asked).
2. Press **Home** → choose **Car Home** → **Always**.
   - If no chooser appears: *Settings → Apps → Default apps → Home app → Car Home*.
3. Some units (MTCx/FYT) have a *Factory settings / Car settings* page with a "default launcher" option – set it there too.

## About "full access to all apps"
The launcher can see, open, pin, and uninstall (with confirmation) **every launchable app** on the unit.
Android does not let a normal app control other apps' internals or system settings silently; that needs
the app to be signed with the head-unit maker's platform key or installed into `/system/priv-app` (root).
If your unit is rooted you can copy the APK to `/system/priv-app/CarHome/` for system-app status.

## Project layout
```
app/src/main/java/com/carhome/launcher/
  HomeActivity.java       home screen, tiles, dock, clock
  AppDrawerActivity.java  all-apps grid, search, pick mode
  AppAdapter.java         drawer grid adapter
  AppRepository.java      loads/caches/launches apps
  LauncherService.java    background service
  BootReceiver.java       auto-start on boot
  Prefs.java              saved dock + tile choices
app/src/main/res/         layouts (landscape + portrait), theme, vector icons
```
