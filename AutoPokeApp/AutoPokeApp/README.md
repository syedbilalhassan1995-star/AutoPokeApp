# AutoPoke Android App

Facebook Poke automation app for Android — same functionality as the Chrome extension, now as a native Android WebView app.

---

## How It Works

The app opens Facebook's poke page inside a WebView and injects the same JavaScript as the Chrome extension. A floating control panel overlays the page with all controls.

---

## Setup Instructions

### Requirements
- Android Studio Hedgehog (2023.1.1) or newer
- Android SDK 24+ (Android 7.0)
- Kotlin 1.9+

### Steps

1. **Open project in Android Studio**
   - File → Open → select `AutoPokeApp` folder

2. **Sync Gradle**
   - Android Studio will auto-sync. If not, click "Sync Now" in the toolbar.

3. **Add a launcher icon (optional)**
   - Right-click `res` → New → Image Asset → configure your icon
   - Or leave the default blue teardrop icon

4. **Run on device or emulator**
   - Connect Android phone via USB (enable USB debugging in Developer Options)
   - Click ▶ Run in Android Studio

5. **Build APK to share**
   - Build → Build Bundle(s) / APK(s) → Build APK(s)
   - APK will be at: `app/build/outputs/apk/debug/app-debug.apk`

---

## How To Use The App

1. Open the app — Facebook pokes page loads automatically
2. **Log in** to Facebook if not already logged in
3. Tap **"Load Poke Mode"** — checkboxes appear next to every Poke/Poke Back button
4. The page **auto-scrolls** to find all poke buttons (takes ~15 seconds)
5. Manually **tick checkboxes** next to people you want to poke
   - Or tap **"Select All"** to select everyone
6. Tap **"⚡ Poke Selected"** — pokes fire with human-like random delays
7. Counters update live: **Found / Selected / Poked**
8. Tap the **👆 blue button** (bottom right) to show/hide the control panel

---

## File Structure

```
AutoPokeApp/
├── app/src/main/
│   ├── java/com/autopoke/app/
│   │   └── MainActivity.kt        ← Main logic + JS bridge
│   ├── res/
│   │   ├── layout/
│   │   │   └── activity_main.xml  ← UI layout
│   │   ├── drawable/
│   │   │   ├── panel_bg.xml       ← Panel background
│   │   │   ├── counter_bg.xml     ← Counter strip background
│   │   │   └── dot_green.xml      ← Status dot
│   │   └── values/
│   │       ├── themes.xml
│   │       ├── strings.xml
│   │       └── colors.xml
│   └── AndroidManifest.xml
├── build.gradle
└── settings.gradle
```

---

## Key Differences vs Chrome Extension

| Feature | Chrome Extension | Android App |
|---|---|---|
| Platform | Desktop browser | Android phone |
| JS Injection | content_scripts | WebView.evaluateJavascript() |
| Counter updates | Polling every 800ms | Live via JavascriptInterface bridge |
| Panel toggle | Always visible popup | Floating button to show/hide |

---

## Notes

- App requires internet permission (INTERNET) — already in manifest
- Facebook login session is saved between app launches (WebView cookies persist)
- Pokes fire with 700–1200ms random delay between each one (human-like)
- The panel can be hidden with the 👆 button so you can scroll freely
