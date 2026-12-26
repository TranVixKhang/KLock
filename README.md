# KLock

## Key Features (v1.4.1)
- **IUH Student Portal (`sv.iuh.edu.vn`) 16-Week Auto-Sync**:
  - Built-in persistent-cookie WebView (`sv.iuh.edu.vn/lich-theo-tuan.html`) so your login session stays saved across app restarts.
  - 1-tap **16-Week Full Semester Sync** with official IUH class period hours (Periods 1–16), compact `[LT]` / `[TH]` / `[Thi]` prefixes, room as location, and lecturer/period details in notes (no automatic reminders).
  - Target Google Calendar dropdown selector (remembered per user), automatic room/time updates & suspended class cleanup for `[KLock-IUH]` entries, and cross-source duplicate protection.
- **Instant Warm Pre-Staged Frosted Glass Lock Screen**: Stays warm in memory (`moveTaskToBack` + `FLAG_ACTIVITY_REORDER_TO_FRONT`) with RAM-cached wallpaper bitmaps and fast 120ms screen-off pre-staging (`turnScreenOn=false`) for near-0ms double-tap-to-wake / double-tap-to-sleep display on budget Android devices.
- **Infinite Circular Wallpaper Carousel & Clean Layered Glass Cards**: Difference-clipped Pinterest stacked glass lip with zero translucent overlap seams, 3 persistent wallpapers that loop continuously in both directions (`1 → 2 → 3 → 1`), and toggleable wake slide animation.
- **Live Interactive Wallpaper Widgets**:
  - **Weather (Open-Meteo)**: Live temperature, feels-like, humidity, wind speed, UV index, and hourly forecast. Tap to inspect details, switch cities (HCMC / Hanoi / Da Nang), or use GPS.
  - **Live Battery Ring**: Real-time battery level, charging state, temperature, and voltage (`ACTION_BATTERY_CHANGED`). Tap to open system Battery Settings.
  - **Sunrise / Sunset (NOAA + Open-Meteo)**: Automatically switches between sunset and sunrise with an interactive solar arc chart.
  - **Date & Clock**: Tap the date to view today's schedule; tap the clock for live seconds and quick access to Alarms.
- **Instant 2-Way Google Calendar Sync & Full In-App Calendar**:
  - Immediate Google Cloud sync trigger (`ContentResolver.requestSync`) after every Add, Edit, or Delete (including recurring Google Calendar events), plus manual sync (`↻`) on both lock screen and in-app Calendar.
  - Full **Month View** and **Full-Year (12-Month) View** with direct **Add / Edit / Delete** event support.
- **Clean In-Display Fingerprint (FOD) Handoff** & **Vietnamese Lunar Home Screen Widget**.

## Compatibility
- Supports all **Android 8.0+ (`minSdk 26`)** devices: Samsung, Pixel, OPPO, Vivo, Realme, OnePlus, Xiaomi, and more.
- **Xiaomi HyperOS / MIUI** includes quick shortcuts for *Show on Lock Screen* and *Autostart* in the **System** tab.

## Download
- Latest APK (v1.4.1): [KLock-v1.4.1.apk](https://github.com/TranVixKhang/KLock/raw/main/releases/KLock-v1.4.1.apk)

## Build
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```
(Or `gradle testDebugUnitTest assembleDebug assembleRelease --no-daemon` when using system Gradle.)
