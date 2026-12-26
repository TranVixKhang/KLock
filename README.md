# KLock

## Key Features (v1.3.0)
- **Instant Pre-Staged Frosted Glass Lock Screen**: Pre-stages silently on screen-off (`turnScreenOn=false`) with in-memory RAM caching and lightweight pre-blurred wallpaper bleed for near-0ms wake on budget Android devices (toggleable in **System**).
- **Clean Layered Glass Cards**: Difference-clipped Pinterest stacked glass lip with zero translucent overlap seams, 3 persistent swipeable wallpaper slots, and toggleable wake slide animation.
- **Live Interactive Wallpaper Widgets**:
  - **Weather (Open-Meteo)**: Live temperature, feels-like, humidity, wind speed, UV index, and hourly forecast. Tap to inspect details, switch cities (HCMC / Hanoi / Da Nang), or use GPS.
  - **Live Battery Ring**: Real-time battery level, charging state, temperature, and voltage (`ACTION_BATTERY_CHANGED`). Tap to open system Battery Settings.
  - **Sunrise / Sunset (NOAA + Open-Meteo)**: Automatically switches between sunset and sunrise with an interactive solar arc chart.
  - **Date & Clock**: Tap the date to view today's schedule; tap the clock for live seconds and quick access to Alarms.
- **2-Way Google Calendar Sync & Manual Cloud Sync**:
  - Instant manual cloud sync button (`↻`) on both the lock screen and in-app Calendar tab calling `ContentResolver.requestSync` (`MANUAL + EXPEDITED`) to pull events created on PC or other phones immediately.
  - Full **Month View** and **Full-Year (12-Month) View** inside the app with direct **Add / Edit / Delete** event support synced two-way with Google Calendar.
- **Clean In-Display Fingerprint (FOD) Handoff**: Minimal bottom clearance zone with instant un-occlude handoff to the native system FOD sensor.
- **Home Screen Widget**: Clean Vietnamese Solar & Lunar calendar (Ho Ngoc Duc algorithm) with quick month/year navigation and 1-tap pinning from inside the app.

## Compatibility
- Supports all **Android 8.0+ (`minSdk 26`)** devices: Samsung, Pixel, OPPO, Vivo, Realme, OnePlus, Xiaomi, and more.
- **Xiaomi HyperOS / MIUI** includes quick shortcuts for *Show on Lock Screen* and *Autostart* in the **System** tab.

## Download
- Latest APK (v1.3.0): [KLock-v1.3.apk](https://github.com/TranVixKhang/KLock/raw/main/releases/KLock-v1.3.apk)

## Build
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```
(Or `gradle testDebugUnitTest assembleDebug assembleRelease --no-daemon` when using system Gradle.)
