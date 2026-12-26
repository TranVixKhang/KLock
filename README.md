# KLock

## Key Features (v1.1.0)
- **Frosted Glass Lock Screen & Dynamic Wallpaper Color Bleed**
- **Live Interactive Wallpaper Widgets**:
  - **Weather (Open-Meteo)**: Live temperature, feels-like, humidity, wind speed, UV index, and hourly forecast. Tap to inspect details, switch cities (HCMC / Hanoi / Da Nang), or use GPS.
  - **Live Battery Ring**: Real-time battery level, charging state, temperature, and voltage (`ACTION_BATTERY_CHANGED`). Tap to open system Battery Settings.
  - **Sunrise / Sunset (NOAA + Open-Meteo)**: Automatically switches between sunset and sunrise with an interactive solar arc chart.
  - **Date & Clock**: Tap the date to view today's schedule; tap the clock for live seconds and quick access to Alarms.
- **Google Calendar Sync**: Reads directly via `CalendarContract` + `ContentObserver`, displaying event pills on the monthly grid with a clean frosted-glass day detail popup.
- **Home Screen Widget**: Clean Vietnamese Solar & Lunar calendar (Ho Ngoc Duc algorithm) with quick month/year navigation.

## Compatibility
- Supports all **Android 8.0+ (`minSdk 26`)** devices: Samsung, Pixel, OPPO, Vivo, Realme, OnePlus, Xiaomi, and more.
- **Xiaomi HyperOS / MIUI** includes quick shortcuts for *Show on Lock Screen* and *Autostart* in the **System** tab.

## Download
- Latest APK: [KLock-v1.1.apk](https://github.com/TranVixKhang/KLock/raw/main/releases/KLock-v1.1.apk)

## Build
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```
(Or `gradle testDebugUnitTest assembleDebug assembleRelease --no-daemon` when using system Gradle.)
