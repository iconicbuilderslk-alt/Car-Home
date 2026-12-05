# Car Home 2.4 – home screen for Android car head units

- Installs on **Android 11 (API 30)** head units and newer
- Targets **Android 16 (API 36)**, as Google Play requires for new apps and updates
- Plain Android code, with no extra libraries

## What it does

| Feature | How it works |
|---|---|
| **Theme 1 · Tiles** | 8 big shortcut tiles (68dp app icons, 22sp names), with the media panel on the driver side (right by default; the ⇄ button moves it). All apps, Edit and Settings sit in the top bar |
| **Theme 2 · Centre** | Music or video in the middle, shortcut apps in the corners |
| **Shortcuts** | 4, 6 or 8 slots. Tap to open the app directly; hold to change it. On first start: Google Maps, G Connect / ZLink, Music, Tamil Radio, YouTube, **two free spaces** for your own apps, and All apps |
| **Edit shortcuts** | Pick a slot, then pick any installed app. Suggestions include YouTube, Spotify and Waze when installed |
| **Media panel** | Shows what any app is playing (ZLink, G Connect, local players), with play/pause/next/previous |
| **Full screen** | ⤢ button, pinch out, or drag the corner. Pinch in, drag the corner, or press Back to return |
| **Driving mode** | When a map starts navigating, a media panel floats on the driver side over the map |
| **Wallpaper & colours** | 12 full-HD picture wallpapers (Aurora, Sunset, Neon, City lights, Galaxy, Light trails, Ocean, Glacier, Misty hills, Dunes, Graphite, Carbon) with see-through glass panels tinted to match each one, plus 7 plain colours (black to white). 6 highlight colours. Darker at night (optional) |
| **Settings** | Main theme, Layout & media, Wallpaper & colours, Home shortcuts, Start-up, About |
| **All apps** | Every installed app, with search. Hold an app for *Add to home screen*, *App info* or *Uninstall* |

## Permissions the user is asked for (once)

1. **Notification access**: lets the media panel see what every app is playing, and notice when a map starts navigating. Settings → Layout & media → "Show music from every app".
2. **Display over other apps**: needed for driving mode. Settings → Layout & media → "Driving mode when a map opens".

Car Home shows the song name on screen only. Nothing is stored or sent anywhere.

## Build the APK

### Option A – GitHub (no software needed)
1. Create a GitHub repository and upload everything in this folder, including the hidden `.github` folder.
2. Open the **Actions** tab. **Build APK** runs by itself; you can also press *Run workflow*.
3. When it finishes (about 3–5 minutes), download **CarHome-apk** from the run page and unzip it to get `CarHome.apk`. Or download it straight from the **Releases** page: `releases/latest/download/CarHome.apk`.

### Option B – Android Studio
*File → Open* this folder → wait for Gradle sync → *Build → Build APK(s)*.

### Option C – command line (JDK 17 and the Android SDK installed)
```
./gradlew assembleRelease
```

The release APK is signed with the debug key so it installs directly from a USB stick.

## Install on the head unit
1. Copy the APK to a USB stick, open it with the file manager and install it.
2. Press **Home**, then choose **Car Home** → **Always**. Or use Car Home's Settings → Start-up → "Set as home".

## Publishing on Google Play
1. In Android Studio: *Build → Generate Signed App Bundle*, then create your own upload key. Keep the key file and password safe.
2. Upload the `.aab` file in the Play Console.
3. Play Console forms to fill in:
   - **QUERY_ALL_PACKAGES**: choose "Launcher" as the reason.
   - **Privacy policy**: a link to a short page saying the app reads the playing song's name only to show it, and stores and shares nothing.
   - **Data safety**: no data collected or shared.

## Limits
- Android does not let a home-screen app show Google Maps *inside* its own screen. Driving mode instead floats the media panel over the map app.

## Code map
```
app/src/main/java/com/carhome/launcher/
  HomeActivity.java          home screen, both themes, clock, shortcut tiles
  MediaPanel.java            media card: panel, centre, driving-mode and full-screen versions; pinch / corner drag
  MediaActivity.java         full-screen media
  Sessions.java              reads what any app is playing (Android 5.0+)
  MediaListenerService.java  background listener: media sessions + map navigation
  MediaControl.java          play/pause/skip, volume, permission helpers
  MediaState.java            current song, artist, cover, progress
  DrivingOverlay.java        floating media panel over the map
  EditShortcutsActivity.java choose an app for each slot
  AppDrawerActivity.java     all apps, search, add to home / info / uninstall
  SettingsActivity.java      all settings
  Palette.java               wallpaper colours → every colour on screen
  Prefs.java                 saved settings and shortcut slots
  Ui.java                    helpers to build screens in code
  AppRepository.java         installed apps list
  AppListAdapter.java        app grid / list with search
  CarHomeApp.java            refreshes the app list when apps are installed or removed
  Wallpapers.java            loads picture wallpapers at the right size for the screen
app/src/main/res/drawable-nodpi/wall_*.jpg   the 12 wallpapers (1920x1080, original artwork)
tools/make_wallpapers.py   the script that paints them (python3 tools/make_wallpapers.py OUTDIR)
```
