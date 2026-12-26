# KLock

## Key Features (v1.2.0)
- **Frosted Glass Lock Screen & Dynamic Wallpaper Color Bleed** (3 persistent swipeable wallpaper slots + toggleable wake slide animation)
- **Live Interactive Wallpaper Widgets**:
  - **Weather (Open-Meteo)**: Live temperature, feels-like, humidity, wind speed, UV index, and hourly forecast. Tap to inspect details, switch cities (HCMC / Hanoi / Da Nang), or use GPS.
  - **Live Battery Ring**: Real-time battery level, charging state, temperature, and voltage (`ACTION_BATTERY_CHANGED`). Tap to open system Battery Settings.
  - **Sunrise / Sunset (NOAA + Open-Meteo)**: Automatically switches between sunset and sunrise with an interactive solar arc chart.
  - **Date & Clock**: Tap the date to view today's schedule; tap the clock for live seconds and quick access to Alarms.
- **2-Way Google Calendar Sync & Full In-App Calendar**:
  - Instant real-time sync to the lock screen via `CalendarContract` + `ContentObserver` and manual refresh button.
  - Full **Month View** and **Full-Year (12-Month) View** inside the app with direct **Add / Edit / Delete** event support synced two-way with Google Calendar.
- **Clean In-Display Fingerprint (FOD) Handoff**: Minimal bottom clearance zone with instant un-occlude handoff to the native system FOD sensor.
- **Home Screen Widget**: Clean Vietnamese Solar & Lunar calendar (Ho Ngoc Duc algorithm) with quick month/year navigation and 1-tap pinning from inside the app.

## Compatibility
- Supports all **Android 8.0+ (`minSdk 26`)** devices: Samsung, Pixel, OPPO, Vivo, Realme, OnePlus, Xiaomi, and more.
- **Xiaomi HyperOS / MIUI** includes quick shortcuts for *Show on Lock Screen* and *Autostart* in the **System** tab.

## Download
- Latest APK (v1.2.0): [KLock-v1.2.apk](https://github.com/TranVixKhang/KLock/raw/main/releases/KLock-v1.2.apk)

## Build
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```
(Or `gradle testDebugUnitTest assembleDebug assembleRelease --no-daemon` when using system Gradle.)
