# Car Home 2.10 – home screen for Android car head units

- Installs on **Android 7.0 (API 24)** head units and newer; newer features (home role, Wi-Fi panel, edge-to-edge) switch on by Android version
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
| **Wallpaper & colours** | 18 4K picture wallpapers (Aurora, Sunset, Neon, City lights, Galaxy, Light trails, Ocean, Glacier, Misty hills, Dunes, Graphite, Carbon, Tea hills, Coastline, Sigiriya dawn, Monsoon rain, Paddy fields, Lagoon dusk) with see-through glass panels tinted to match each one, plus 7 plain colours (black to white). 6 highlight colours. Darker at night (optional). Pictures are decoded at the screen's size, so 4K files don't use extra memory |
| **Speedometer & speed alert** | GPS speed in the top bar; a short beep above your limit (50–120 km/h) |
| **Weather** | Temperature and today's chance of rain in the top bar, from Open-Meteo (refreshed every 30 minutes) |
| **Home & Work** | Optional buttons that start Google Maps navigation to saved addresses |
| **Reminders** | Optional: revenue licence, insurance and oil change by date (a week before), plus oil change by kilometres: choose 3,000–10,000 km, Car Home counts the distance with GPS (apps cannot read the car odometer), warns 300 km before, and can be corrected from the odometer |
| **Standby clock** | Big clock (Bold, Thin, Digital or Analog) with weather and the song playing, after 1–10 minutes without a touch |
| **Quick controls** | Swipe down from the top, or the ⚡ button: brightness and volume sliders; Wi-Fi, Bluetooth, Hotspot, Standby clock, Night dim, Video lock, Speed alert, All settings |
| **Video lock** | Optional: covers YouTube and other video apps while the car moves (sound keeps playing). "I'm a passenger" lifts it for 30 minutes |
| **Languages** | English, Sinhala, Hindi, Malay, Indonesian (Settings → Language; Automatic follows the phone) |
| **Back & Home buttons** | Android's small navigation bar is hidden on Car Home (head units have their own keys). Optional big floating Back and Home buttons on the driver side of every app, drag to move (an accessibility service: it only notices which app is open) |
| **Music player choice** | Play starts the player you chose (asked the first time; change it by tapping "from …" on the media panel, or in Settings → Layout & media). Without this, Android sends Play to whichever app used it last |
| **First start** | One screen listing every permission, why it's needed, and an Allow button for each |
| **Settings** | Main theme, Layout & media, Wallpaper & colours, Home shortcuts, Clock & standby, Speed & weather, Home & Work, Reminders, Permissions, Language, Start-up, About |
| **All apps** | Every installed app, with search. Hold an app for *Add to home screen*, *App info* or *Uninstall* |

## Permissions (first-start screen, and Settings → Permissions)

| Permission | Used for |
|---|---|
| Default home app | Opens Car Home when the car starts and when Home is pressed |
| Location | Speedometer, speed alert, video lock, local weather |
| Nearby devices (Bluetooth) | Bluetooth state in Quick controls |
| Notifications | Car reminders (Android 13+) |
| Notification access | Song and controls from every music app; noticing map navigation |
| Display over other apps | Driving mode and video lock |
| Modify system settings | Brightness slider |
| Accessibility: Car Home Back and Home buttons (optional) | Floating Back / Home over other apps. On Android 13+ a side-loaded APK may first need App info → ⋮ → "Allow restricted settings". On Play, an accessibility service that is not an accessibility tool needs a declaration and may be refused |

Not needed: storage, phone, contacts, camera. Internet is granted automatically and is used only for the weather.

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
   - **Data safety**: location is used on the device for speed and sent (rounded to about 100 m) to Open-Meteo only to get the local weather; nothing is stored or shared.
   - **Foreground service (location)**: needed only for the optional video lock. Play asks for a short video showing the feature.
   - **Open-Meteo** is free for non-commercial use; Car Home is free, so this fits. Credit: "Weather data by Open-Meteo.com".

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
  Speed.java                 GPS speed and the speed alert
  Weather.java               Open-Meteo weather
  Reminders.java             licence / insurance / oil-change dates and notifications
  StandbyActivity.java       standby clock;  AnalogClockView.java  the analog face
  QuickPanel.java            Quick controls sheet
  VideoLock.java, DriveService.java   video lock while driving
  SetupActivity.java, Perms.java      first-start permissions screen
  L.java                     languages (res/raw/lang_xx.txt, made by tools/translations.py)
  Wallpapers.java            loads picture wallpapers at the right size for the screen
app/src/main/res/drawable-nodpi/wall_*.jpg   the 12 wallpapers (1920x1080, original artwork)
tools/make_wallpapers.py   the script that paints them (python3 tools/make_wallpapers.py OUTDIR)
```
