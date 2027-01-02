# Stacked Deck Lock Screen Theme Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a parallel "Stacked Deck" (Xếp Lớp) lock screen theme to KLock with a tall stretched condensed clock card over a customizable base, tap-to-slide monthly calendar + utility card (offline motivational quotes, live weather, secure camera shortcut), and full preset/color/photo customization in the Wallpaper tab.

**Architecture:** Keep `LockScreenContent.kt` as the shared data/lifecycle/sheet orchestrator (clock ticker, weather, calendar sync, Day Detail & Weather sheets, FOD handoff) and dispatch between the untouched `CLASSIC_GLASS` UI and a new `StackedDeckLockTheme.kt` module. Persist theme selection, 5 curated presets, 6 per-layer ARGB colors, and 2 optional photo URIs in `SettingsRepository.kt` with 0ms RAM pre-warming in `KLockRuntimeCache.kt`, and mount the customizer UI (`StackedDeckCustomizer.kt`) inside Tab `WALLPAPER` of `MainAppScreen.kt`.

**Tech Stack:** Kotlin, Jetpack Compose (Compose BOM `2024.10.01`, Material 3), DataStore Preferences (`1.1.1`), Coil (`2.7.0`), JUnit 4 (`4.13.2`), Android SDK `minSdk 26` / `targetSdk 35`, system Gradle (`gradle ... --no-daemon`).

**Spec:** `docs/superpowers/specs/2027-01-02-stacked-deck-theme-design.md`

## Global Constraints

- `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`, Java/Kotlin JVM target 17.
- Must run in parallel with `CLASSIC_GLASS` (default theme remains `CLASSIC_GLASS`; zero visual or behavioral regression to the existing theme).
- Zero network calls for motivational quotes; 0ms warm lock screen rendering via `KLockRuntimeCache` (pre-decode uploaded images off main thread).
- FOD clearance zone (`settings.fodHeightDp.dp` with `awaitFirstDown -> onFingerprintHandoff()`) must remain unobstructed in both collapsed and expanded states.
- Auto-collapse (`isExpanded = false`) and rotate to a fresh quote on every `wakeToken` change.
- Uploaded image URIs via `OpenDocument` must call `takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION)`.
- Camera shortcut uses `MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE` with safe fallback (`INTENT_ACTION_STILL_IMAGE_CAMERA` + `onDismissForAction()`).

## Review Focus

1. **Malformed or partial Hex input in color picker** (e.g. `"#ZZZ"`, `"12345"`, `"#abc"`, lowercase with spaces) — `parseHexColorOrNull` must return `null` on invalid strings without throwing and cleanly normalize valid 6-digit hex strings with or without `#`. (Pinned in Task 1 tests.)
2. **Unreadable text when user picks arbitrary very dark or very light custom card colors** — `contrastingInkColor(bgArgb)` must reliably pick dark ink for light cards and light ink for dark cards across pure black, pure white, mid-gray, and saturated orange/blue presets. (Pinned in Task 1 tests.)
3. **HSV <-> ARGB round-trip drift or out-of-range Hue/Sat/Val inputs** — `hsvToArgbLong` / `argbLongToHsv` must clamp inputs safely and preserve opaque alpha (`0xFF`). (Pinned in Task 1 tests.)
4. **Motivational quote rotation repeating the same quote or crashing on out-of-bounds `excludeIndex`** — `randomQuote(excludeIndex)` must never return `excludeIndex` when list size > 1 and must safely handle `-1`, negative, or `>= size` values. (Pinned in Task 2 tests.)
5. **RAM cache eviction thrashing between Classic 3-slot wallpapers and Stacked Deck base/clock images** — `KLockRuntimeCache` must hold at least 5+ simultaneous bitmaps (eviction threshold `> 6`) and pre-warm both `stackedDeckBaseImageUri` and `stackedDeckClockImageUri`. (Pinned in Task 3.)

---

## File Structure

| File | Responsibility |
|---|---|
| `app/src/main/java/com/xiaomicalendar/lock/data/StackedDeckConfig.kt` *(Create)* | `LockScreenTheme`, `StackedDeckLayer`, `StackedDeckColors`, 5 `StackedDeckPresets`, 18 curated color swatches, Hex/HSV converters, `contrastingInkColor`. |
| `app/src/test/java/com/xiaomicalendar/lock/data/StackedDeckConfigTest.kt` *(Create)* | Unit tests for theme key parsing, presets, Hex/HSV conversion, and luminance contrast. |
| `app/src/main/java/com/xiaomicalendar/lock/data/MotivationalQuotes.kt` *(Create)* | `MotivationalQuote` model, 90 curated offline quotes (~65 VI + ~25 EN), `randomQuote(excludeIndex)`. |
| `app/src/test/java/com/xiaomicalendar/lock/data/MotivationalQuotesTest.kt` *(Create)* | Unit tests for quote pack integrity (count, non-blank, concise length) and non-repeating `randomQuote`. |
| `app/src/main/java/com/xiaomicalendar/lock/data/SettingsRepository.kt` *(Modify)* | Persist `lockScreenTheme`, `stackedDeckPresetId`, 6 color longs, and 2 image URIs in `AppSettings` + DataStore. |
| `app/src/main/java/com/xiaomicalendar/lock/data/KLockRuntimeCache.kt` *(Modify)* | Pre-warm Stacked Deck base & clock image bitmaps; raise bitmap cache limit from `> 4` to `> 6`. |
| `app/src/main/res/font/big_shoulders_display_bold.ttf` *(Create)* | OFL-licensed tall condensed font for the full-height stretched clock (`12:58`). |
| `app/src/main/java/com/xiaomicalendar/lock/ui/theme/Theme.kt` *(Modify)* | Export `ClockCondensedFamily`. |
| `app/src/main/java/com/xiaomicalendar/lock/lockscreen/StackedDeckLockTheme.kt` *(Create)* | Complete Stacked Deck lock screen UI: base backdrop + hardware texture, collapsible tall clock card, slide-down monthly calendar card, staggered utility card (quotes + weather + secure camera), FOD zone. |
| `app/src/main/java/com/xiaomicalendar/lock/lockscreen/LockScreenContent.kt` *(Modify)* | Make `buildMonthCells` & `weatherVector` `internal`; dispatch `LockScreenBody` by `settings.lockScreenTheme` while sharing overlays/sheets. |
| `app/src/main/java/com/xiaomicalendar/lock/ui/StackedDeckCustomizer.kt` *(Create)* | Theme switcher cards, 5 presets, base/clock photo pickers, 6-layer color editor (18 swatches + Hue/Sat/Val sliders + Hex input), Preview button. |
| `app/src/main/java/com/xiaomicalendar/lock/ui/MainAppScreen.kt` *(Modify)* | Wire `StackedDeckThemeSwitcher` & `StackedDeckCustomizer` into `AuroraTab.WALLPAPER` + photo pickers for base/clock images. |

---

### Task 1: Theme Configuration, Presets, Contrast & Color Utilities

**Files:**
- Create: `app/src/main/java/com/xiaomicalendar/lock/data/StackedDeckConfig.kt`
- Test: `app/src/test/java/com/xiaomicalendar/lock/data/StackedDeckConfigTest.kt`

**Interfaces:**
- Consumes: none (pure Kotlin stdlib + `kotlin.math`)
- Produces:
  - `enum class LockScreenTheme(val key: String)` (`CLASSIC_GLASS`, `STACKED_DECK`, `companion object { fun fromKey(key: String?): LockScreenTheme }`)
  - `enum class StackedDeckLayer(val label: String)` (`BASE`, `CLOCK_CARD`, `CLOCK_ACCENT`, `CLOCK_TEXT`, `CALENDAR_CARD`, `UTILITY_CARD`)
  - `data class StackedDeckColors(val baseColor: Long, val clockCardColor: Long, val clockAccentColor: Long, val clockTextColor: Long, val calendarCardColor: Long, val utilityCardColor: Long)` with `fun colorFor(layer: StackedDeckLayer): Long` and `fun withLayerColor(layer: StackedDeckLayer, argb: Long): StackedDeckColors`
  - `data class StackedDeckPreset(val id: String, val name: String, val colors: StackedDeckColors)`
  - `val StackedDeckPresets: List<StackedDeckPreset>` (5 presets from spec: `cream_amber`, `silver_charcoal`, `concrete_gray`, `industrial_orange`, `midnight_snow`)
  - `val StackedDeckColorSwatches: List<Long>` (18 curated ARGB colors)
  - `fun parseHexColorOrNull(input: String): Long?`
  - `fun formatHexColor(argb: Long): String`
  - `fun hsvToArgbLong(hue: Float, saturation: Float, value: Float): Long`
  - `fun argbLongToHsv(argb: Long): Triple<Float, Float, Float>`
  - `fun isLightColor(argb: Long): Boolean`
  - `fun contrastingInkColor(bgArgb: Long): Long`

- [ ] **Step 1: Write failing unit tests in `StackedDeckConfigTest.kt`**

```kotlin
package com.xiaomicalendar.lock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StackedDeckConfigTest {

    @Test
    fun themeFromKey_defaultsToClassicGlass() {
        assertEquals(LockScreenTheme.CLASSIC_GLASS, LockScreenTheme.fromKey(null))
        assertEquals(LockScreenTheme.CLASSIC_GLASS, LockScreenTheme.fromKey("unknown"))
        assertEquals(LockScreenTheme.STACKED_DECK, LockScreenTheme.fromKey("stacked_deck"))
    }

    @Test
    fun presets_hasFiveDistinctEntriesAndMatchesSpecIds() {
        assertEquals(5, StackedDeckPresets.size)
        assertEquals(5, StackedDeckPresets.map { it.id }.toSet().size)
        assertEquals("cream_amber", StackedDeckPresets.first().id)
        assertEquals(18, StackedDeckColorSwatches.size)
    }

    @Test
    fun parseHexColorOrNull_handlesValidAndMalformedInputs() {
        assertEquals(0xFFE9D9BEL, parseHexColorOrNull("#E9D9BE"))
        assertEquals(0xFFE9D9BEL, parseHexColorOrNull("  e9d9be "))
        assertEquals("#E9D9BE", formatHexColor(0xFFE9D9BEL))
        assertNull(parseHexColorOrNull(""))
        assertNull(parseHexColorOrNull("#12345"))
        assertNull(parseHexColorOrNull("#ZZZZZZ"))
        assertNull(parseHexColorOrNull("#1234567"))
    }

    @Test
    fun hsvRoundTrip_preservesOpaqueColorAndClampsInputs() {
        val pureRed = hsvToArgbLong(0f, 1f, 1f)
        assertEquals(0xFFFF0000L, pureRed)
        val (h, s, v) = argbLongToHsv(pureRed)
        assertEquals(0f, h, 0.5f)
        assertEquals(1f, s, 0.01f)
        assertEquals(1f, v, 0.01f)

        val clamped = hsvToArgbLong(400f, 2f, -0.5f)
        assertEquals(0xFF000000L, clamped)
    }

    @Test
    fun contrastingInkColor_picksDarkOnLightAndLightOnDark() {
        assertTrue(isLightColor(0xFFF6EFE2L))
        assertEquals(0xFF14181AL, contrastingInkColor(0xFFF6EFE2L))
        assertFalse(isLightColor(0xFF0E1113L))
        assertEquals(0xFFF5F7FAL, contrastingInkColor(0xFF0E1113L))
        assertEquals(0xFF14181AL, contrastingInkColor(0xFFFFFFFFL))
        assertEquals(0xFFF5F7FAL, contrastingInkColor(0xFF000000L))
    }

    @Test
    fun colorsWithLayerColor_updatesOnlyTargetLayer() {
        val initial = StackedDeckPresets.first().colors
        val updated = initial.withLayerColor(StackedDeckLayer.CLOCK_ACCENT, 0xFF112233L)
        assertEquals(0xFF112233L, updated.colorFor(StackedDeckLayer.CLOCK_ACCENT))
        assertEquals(initial.baseColor, updated.baseColor)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `gradle testDebugUnitTest --tests "com.xiaomicalendar.lock.data.StackedDeckConfigTest" --no-daemon`
Expected: FAIL with unresolved references (`LockScreenTheme`, `StackedDeckPresets`, etc.).

- [ ] **Step 3: Implement `StackedDeckConfig.kt`**

Create `app/src/main/java/com/xiaomicalendar/lock/data/StackedDeckConfig.kt` with all types, the 5 spec presets (`Kem & Cam Đen`, `Bạc & Than`, `Xám Bê Tông`, `Cam Industrial`, `Đêm Xanh & Tuyết`), 18 curated swatches, pure-Kotlin HSV<->ARGB math (do not use `android.graphics.Color.HSVToColor` so JVM unit tests run without Robolectric), `parseHexColorOrNull`, `formatHexColor`, and `isLightColor` / `contrastingInkColor` using standard relative luminance (`0.299*R + 0.587*G + 0.114*B > 0.52`).

- [ ] **Step 4: Run test to verify it passes**

Run: `gradle testDebugUnitTest --tests "com.xiaomicalendar.lock.data.StackedDeckConfigTest" --no-daemon`
Expected: PASS (all 6 tests green).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/xiaomicalendar/lock/data/StackedDeckConfig.kt app/src/test/java/com/xiaomicalendar/lock/data/StackedDeckConfigTest.kt
git commit -m "feat(theme): add Stacked Deck config, presets, contrast and color helpers"
```

---

### Task 2: Curated Offline Motivational Quotes Pack

**Files:**
- Create: `app/src/main/java/com/xiaomicalendar/lock/data/MotivationalQuotes.kt`
- Test: `app/src/test/java/com/xiaomicalendar/lock/data/MotivationalQuotesTest.kt`

**Interfaces:**
- Consumes: none
- Produces:
  - `data class MotivationalQuote(val text: String, val author: String)`
  - `object MotivationalQuotes { val all: List<MotivationalQuote>; fun randomQuote(excludeIndex: Int = -1, random: Random = Random.Default): Pair<Int, MotivationalQuote> }`

- [ ] **Step 1: Write failing unit tests in `MotivationalQuotesTest.kt`**

```kotlin
package com.xiaomicalendar.lock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MotivationalQuotesTest {

    @Test
    fun quotePack_containsBetween80And100ConciseQuotes() {
        val quotes = MotivationalQuotes.all
        assertTrue("Expected 80..100 quotes, got ${quotes.size}", quotes.size in 80..100)
        quotes.forEach { q ->
            assertTrue("Blank quote text", q.text.isNotBlank())
            assertTrue("Blank author", q.author.isNotBlank())
            assertTrue("Quote too long for 2-line lock card: ${q.text}", q.text.length <= 120)
        }
        assertEquals(quotes.size, quotes.map { it.text }.toSet().size)
    }

    @Test
    fun randomQuote_neverRepeatsExcludedIndexAndHandlesOutOfBounds() {
        val rng = Random(42)
        repeat(50) {
            val excluded = it % MotivationalQuotes.all.size
            val (idx, quote) = MotivationalQuotes.randomQuote(excludeIndex = excluded, random = rng)
            assertNotEquals(excluded, idx)
            assertEquals(MotivationalQuotes.all[idx], quote)
        }
        val (idxNeg, _) = MotivationalQuotes.randomQuote(excludeIndex = -5, random = rng)
        assertTrue(idxNeg in MotivationalQuotes.all.indices)
        val (idxHigh, _) = MotivationalQuotes.randomQuote(excludeIndex = 9999, random = rng)
        assertTrue(idxHigh in MotivationalQuotes.all.indices)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `gradle testDebugUnitTest --tests "com.xiaomicalendar.lock.data.MotivationalQuotesTest" --no-daemon`
Expected: FAIL with unresolved reference `MotivationalQuotes`.

- [ ] **Step 3: Implement `MotivationalQuotes.kt`**

Create `app/src/main/java/com/xiaomicalendar/lock/data/MotivationalQuotes.kt` containing 90 curated, punchy quotes (~65 Vietnamese + ~25 classic English, each `<= 120` chars with `author`) and `randomQuote(excludeIndex, random)` that picks uniformly from `0 until size` excluding `excludeIndex` when `excludeIndex in all.indices`.

- [ ] **Step 4: Run test to verify it passes**

Run: `gradle testDebugUnitTest --tests "com.xiaomicalendar.lock.data.MotivationalQuotesTest" --no-daemon`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/xiaomicalendar/lock/data/MotivationalQuotes.kt app/src/test/java/com/xiaomicalendar/lock/data/MotivationalQuotesTest.kt
git commit -m "feat(quotes): add 90 curated offline motivational quotes for Stacked Deck"
```

---

### Task 3: Settings Persistence & 0ms RAM Cache Pre-Warming

**Files:**
- Modify: `app/src/main/java/com/xiaomicalendar/lock/data/SettingsRepository.kt:30-191`
- Modify: `app/src/main/java/com/xiaomicalendar/lock/data/KLockRuntimeCache.kt:69-88`

**Interfaces:**
- Consumes: `LockScreenTheme`, `StackedDeckColors`, `StackedDeckLayer`, `StackedDeckPreset`, `StackedDeckPresets` from Task 1.
- Produces:
  - New `AppSettings` properties (all with safe defaults so existing callers keep compiling):
    - `val lockScreenTheme: LockScreenTheme = LockScreenTheme.CLASSIC_GLASS`
    - `val stackedDeckPresetId: String = StackedDeckPresets.first().id`
    - `val stackedDeckColors: StackedDeckColors = StackedDeckPresets.first().colors`
    - `val stackedDeckBaseImageUri: String? = null`
    - `val stackedDeckClockImageUri: String? = null`
  - New `SettingsRepository` suspend methods:
    - `suspend fun setLockScreenTheme(theme: LockScreenTheme)`
    - `suspend fun applyStackedDeckPreset(preset: StackedDeckPreset)`
    - `suspend fun setStackedDeckLayerColor(layer: StackedDeckLayer, argb: Long)`
    - `suspend fun setStackedDeckBaseImageUri(uri: String?)`
    - `suspend fun setStackedDeckClockImageUri(uri: String?)`

- [ ] **Step 1: Extend `AppSettings` and `SettingsRepository.kt`**

Add the 5 properties to `AppSettings`, add DataStore keys (`lock_screen_theme`, `sd_preset_id`, `sd_base_color`, `sd_clock_card_color`, `sd_clock_accent_color`, `sd_clock_text_color`, `sd_calendar_card_color`, `sd_utility_card_color`, `sd_base_image_uri`, `sd_clock_image_uri`), map them in `settingsFlow` with `StackedDeckPresets.first().colors` as fallback defaults, and implement the 5 setter methods (when `setStackedDeckLayerColor` is called, set `sd_preset_id = "custom"`).

- [ ] **Step 2: Update `KLockRuntimeCache.kt` for Stacked Deck photo pre-warming**

In `KLockRuntimeCache.kt`:
- Change `if (wallpaperBitmapMap.size > 4) wallpaperBitmapMap.clear()` to `if (wallpaperBitmapMap.size > 6) wallpaperBitmapMap.clear()`.
- In `prewarmAllSlots(context, settings)`, also call `getOrDecodeWallpaper(context, uri)` for `settings.stackedDeckBaseImageUri` and `settings.stackedDeckClockImageUri` when non-blank.

- [ ] **Step 3: Verify compilation and existing tests**

Run: `gradle testDebugUnitTest compileDebugKotlin --no-daemon`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/xiaomicalendar/lock/data/SettingsRepository.kt app/src/main/java/com/xiaomicalendar/lock/data/KLockRuntimeCache.kt
git commit -m "feat(settings): persist Stacked Deck theme config and prewarm photo cache"
```

---

### Task 4: Condensed Clock Font Asset & Typography

**Files:**
- Create: `app/src/main/res/font/big_shoulders_display_bold.ttf`
- Modify: `app/src/main/java/com/xiaomicalendar/lock/ui/theme/Theme.kt:21-28`

**Interfaces:**
- Consumes: `R.font.big_shoulders_display_bold`
- Produces: `val ClockCondensedFamily: FontFamily` in `com.xiaomicalendar.lock.ui.theme`

- [ ] **Step 1: Bundle OFL condensed font in `app/src/main/res/font/`**

Download *Big Shoulders Display Bold* (OFL 1.1 from Google Fonts GitHub `google/fonts/main/ofl/bigshouldersdisplay/BigShouldersDisplay%5Bwght%5D.ttf` or static `BigShouldersDisplay-Bold.ttf`, fallback `BebasNeue-Regular.ttf` from `google/fonts/main/ofl/bebasneue/BebasNeue-Regular.ttf`) into `app/src/main/res/font/big_shoulders_display_bold.ttf`. Verify file is a valid TrueType binary (`file app/src/main/res/font/big_shoulders_display_bold.ttf` reports TrueType Font data, size > 20KB).

- [ ] **Step 2: Add `ClockCondensedFamily` to `Theme.kt`**

In `app/src/main/java/com/xiaomicalendar/lock/ui/theme/Theme.kt`, define:
```kotlin
val ClockCondensedFamily = FontFamily(
    Font(R.font.big_shoulders_display_bold, FontWeight.Bold),
    Font(R.font.big_shoulders_display_bold, FontWeight.ExtraBold),
    Font(R.font.big_shoulders_display_bold, FontWeight.Black)
)
```

- [ ] **Step 3: Verify resource compilation**

Run: `gradle compileDebugKotlin --no-daemon`
Expected: BUILD SUCCESSFUL (Android resource compiler accepts the `.ttf` cleanly).

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/font/big_shoulders_display_bold.ttf app/src/main/java/com/xiaomicalendar/lock/ui/theme/Theme.kt
git commit -m "feat(ui): bundle Big Shoulders Display condensed font for tall lock clock"
```

---

### Task 5: Stacked Deck Lock Screen UI & Animations

**Files:**
- Create: `app/src/main/java/com/xiaomicalendar/lock/lockscreen/StackedDeckLockTheme.kt`
- Modify: `app/src/main/java/com/xiaomicalendar/lock/lockscreen/LockScreenContent.kt` (change `private fun buildMonthCells` and `private fun weatherVector` to `internal fun`)

**Interfaces:**
- Consumes:
  - `AppSettings`, `WeatherSnapshot`, `CalendarEventItem`, `KLockRuntimeCache`, `VietnameseLunarCalendar`
  - `StackedDeckColors`, `contrastingInkColor`, `isLightColor` (Task 1)
  - `MotivationalQuotes` (Task 2)
  - `ClockCondensedFamily`, `NunitoRoundedFamily`, `CoolPalette` (Task 4)
  - `buildMonthCells(month: YearMonth): List<LocalDate>`, `weatherVector(code: Int, isDay: Boolean): ImageVector` (from `LockScreenContent.kt`)
- Produces:
  ```kotlin
  @Composable
  internal fun StackedDeckLockTheme(
      settings: AppSettings,
      wakeToken: Long,
      today: LocalDate,
      currentMonth: YearMonth,
      nowTime: LocalTime,
      weather: WeatherSnapshot,
      eventsMap: Map<LocalDate, List<CalendarEventItem>>,
      isSyncingCalendar: Boolean,
      syncStatusBadge: String?,
      spinAngle: Float,
      onSyncCalendar: () -> Unit,
      onSelectDay: (LocalDate) -> Unit,
      onOpenWeather: () -> Unit,
      onFingerprintHandoff: () -> Unit,
      onDismissForAction: () -> Unit
  )
  ```

- [ ] **Step 1: Expose `buildMonthCells` and `weatherVector` as `internal` in `LockScreenContent.kt`**

Change `private fun buildMonthCells` and `private fun weatherVector` in `LockScreenContent.kt` to `internal fun` so `StackedDeckLockTheme.kt` reuses the exact same calendar grid math and weather icon mapping with zero duplication.

- [ ] **Step 2: Create `StackedDeckLockTheme.kt` with all 4 layers + smooth expand/collapse**

Implement `StackedDeckLockTheme` with:
1. **State & Auto-Collapse:**
   - `var isExpanded by remember { mutableStateOf(false) }`
   - `var quoteState by remember { mutableStateOf(MotivationalQuotes.randomQuote()) }`
   - `LaunchedEffect(wakeToken)` → sets `isExpanded = false` and updates `quoteState = MotivationalQuotes.randomQuote(excludeIndex = quoteState.first)`.
   - `val expandProgress by animateFloatAsState(if (isExpanded) 1f else 0f, tween(380, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))` and staggered `val utilityProgress by animateFloatAsState(if (isExpanded) 1f else 0f, tween(420, delayMillis = if (isExpanded) 55 else 0, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))`.
2. **Layer 0 (Base Backdrop):**
   - Fullscreen `Box` filled with `Color(colors.baseColor)`.
   - If `!settings.stackedDeckBaseImageUri.isNullOrBlank()`, render RAM-cached `ImageBitmap` (via `KLockRuntimeCache.getCachedWallpaper` + `LaunchedEffect` decode fallback + `AsyncImage`).
   - Otherwise, draw `HardwareMinimalBackdropCanvas(baseColor)` on the lower half: subtle horizontal/vertical hairline dividers + 6×6 recessed dot-matrix grid at ~8–12% contrasting alpha (matching reference images 1 & 2).
   - Tapping empty backdrop area toggles `isExpanded = !isExpanded`.
3. **Main Column above FOD (`padding(top = statusBarPadding + 6.dp)`):**
   - **Layer 1 — Top Clock Card** (`RoundedCornerShape(28.dp)`, `1.5.dp` border in `Color(colors.clockAccentColor)`, `shadowElevation = 10.dp`, clickable to toggle `isExpanded`):
     - Optional uploaded `stackedDeckClockImageUri` + soft dark readability scrim.
     - Animated height/weight: transitions smoothly from ~58% of available height (collapsed) to `84.dp` (expanded).
     - Collapsed content: top Vietnamese date + Lunar date pill (clickable -> `onSelectDay(today)`), center **single-line `HH:MM`** using `ClockCondensedFamily` measured with `BoxWithConstraints` and vertically stretched (`graphicsLayer { scaleY = ... }`) so digits fill ~92% width & ~80% height like reference image 3, bottom `• • •` indicator in `clockAccentColor`.
     - Expanded content: sleek single horizontal row (`Date + Lunar` on left, `HH:MM` compact condensed clock + `• • •` on right) crossfading smoothly with `expandProgress`.
   - **Layer 2 — Calendar Card** (visible when `expandProgress > 0.01f`, `weight(1f)` with `graphicsLayer` slide-down from `-36.dp * (1f - expandProgress)` and `alpha = expandProgress`):
     - Background `Color(colors.calendarCardColor)`, `RoundedCornerShape(24.dp)`, contrasting ink from `contrastingInkColor(colors.calendarCardColor)`.
     - Header: `Tháng ${currentMonth.monthValue}, ${currentMonth.year}` + `↻` sync button (`spinAngle` rotation) + today events pill (taps -> `onSelectDay(today)`).
     - Full `T2..CN` weekday header + `buildMonthCells(currentMonth)` 7-column grid showing solar day, compact lunar day (`VietnameseLunarCalendar.convertSolarToLunar`), Google Calendar event dots/chips, today highlight ring in `clockAccentColor`, tap any in-month day -> `onSelectDay(date)`.
   - **Layer 3 — Utility Card** (visible when `utilityProgress > 0.01f`, `graphicsLayer` staggered slide-down + alpha):
     - Background `Color(colors.utilityCardColor)`, `RoundedCornerShape(22.dp)`, contrasting ink from `contrastingInkColor(colors.utilityCardColor)`.
     - Top section: `AnimatedContent` crossfading `"“${quote.text}”"` (`maxLines = 2`, `TextOverflow.Ellipsis`) + `— ${quote.author}`, clickable to rotate immediately via `MotivationalQuotes.randomQuote(excludeIndex = quoteState.first)`.
     - Bottom row: live Weather pill (icon from `weatherVector` + `${weather.tempC}° · ${weather.label}`, clickable -> `onOpenWeather()`) on left + circular/pill **Camera** button accented with `clockAccentColor` on right.
     - Camera click helper `launchSecureCamera(context, onDismissForAction)`: tries `Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE)` with `FLAG_ACTIVITY_NEW_TASK`; catches `ActivityNotFoundException` / `SecurityException` and falls back to `onDismissForAction()` + `Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)`.
   - **FOD Clearance Zone:** `Box(Modifier.fillMaxWidth().height(settings.fodHeightDp.dp).pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitFirstDown(requireUnconsumed = false); onFingerprintHandoff() } } })`.

- [ ] **Step 3: Verify compilation**

Run: `gradle compileDebugKotlin --no-daemon`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/xiaomicalendar/lock/lockscreen/StackedDeckLockTheme.kt app/src/main/java/com/xiaomicalendar/lock/lockscreen/LockScreenContent.kt
git commit -m "feat(lockscreen): implement Stacked Deck theme with collapsible clock, calendar and utility cards"
```

---

### Task 6: Wire Theme Dispatch in `LockScreenContent.kt`

**Files:**
- Modify: `app/src/main/java/com/xiaomicalendar/lock/lockscreen/LockScreenContent.kt:395-975`

**Interfaces:**
- Consumes: `LockScreenTheme`, `StackedDeckLockTheme` (Task 5)
- Produces: Dual-theme lock screen rendering sharing all existing state & overlay sheets (`selectedDay`, `activeWidgetSheet`).

- [ ] **Step 1: Branch the main lock screen body by `settings.lockScreenTheme`**

Inside `LockScreenBody` in `LockScreenContent.kt`:
- Keep the outer `Box(modifier = Modifier.fillMaxSize())` and all shared `AnimatedVisibility` overlays (Day Detail Sheet, Weather/Battery/Sun/Clock sheets) at the end of `Box`.
- When `settings.lockScreenTheme == LockScreenTheme.STACKED_DECK`, invoke `StackedDeckLockTheme(...)` passing `settings`, `wakeToken`, `today`, `currentMonth`, `nowTime`, `weather`, `eventsMap`, `isSyncingCalendar`, `syncStatusBadge`, `spinAngle`, `onSyncCalendar = { triggerManualCloudSync() }`, `onSelectDay = { activeWidgetSheet = null; selectedDay = it }`, `onOpenWeather = { selectedDay = null; activeWidgetSheet = LockWidgetSheet.WEATHER }`, `onFingerprintHandoff`, `onDismissForAction`.
- Otherwise (`CLASSIC_GLASS`), render the exact existing wallpaper bleed + Classic Column untouched.

- [ ] **Step 2: Verify compilation and tests**

Run: `gradle testDebugUnitTest compileDebugKotlin --no-daemon`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/xiaomicalendar/lock/lockscreen/LockScreenContent.kt
git commit -m "feat(lockscreen): dispatch between Classic Glass and Stacked Deck themes"
```

---

### Task 7: Stacked Deck Customizer UI in Tab Hình nền

**Files:**
- Create: `app/src/main/java/com/xiaomicalendar/lock/ui/StackedDeckCustomizer.kt`
- Modify: `app/src/main/java/com/xiaomicalendar/lock/ui/MainAppScreen.kt:155-225,1174-1316`

**Interfaces:**
- Consumes:
  - `AppSettings`, `SettingsRepository` (Task 3)
  - `LockScreenTheme`, `StackedDeckLayer`, `StackedDeckPresets`, `StackedDeckColorSwatches`, `parseHexColorOrNull`, `formatHexColor`, `hsvToArgbLong`, `argbLongToHsv`, `contrastingInkColor` (Task 1)
  - `LocalAuroraTokens`, `NunitoRoundedFamily`, `CoolPalette`, `LockScreenService.launchLockScreen`
- Produces:
  - `@Composable fun LockScreenThemeSelectorCard(selectedTheme: LockScreenTheme, onSelectTheme: (LockScreenTheme) -> Unit)`
  - `@Composable fun StackedDeckCustomizerSection(settings: AppSettings, onApplyPreset: (StackedDeckPreset) -> Unit, onSetLayerColor: (StackedDeckLayer, Long) -> Unit, onPickBaseImage: () -> Unit, onClearBaseImage: () -> Unit, onPickClockImage: () -> Unit, onClearClockImage: () -> Unit, onPreviewLockScreen: () -> Unit)`

- [ ] **Step 1: Create `StackedDeckCustomizer.kt`**

Implement:
1. `LockScreenThemeSelectorCard`: 2 side-by-side selectable cards (`Kính Mờ` vs `Xếp Lớp`) with tiny drawn mini-previews (glass split vs stacked dark clock card over solid base) and Cobalt active border.
2. `StackedDeckCustomizerSection`:
   - **5 Bộ phối màu chuẩn**: Horizontal scrollable row of preset chips displaying split Base/Clock/Accent color preview + preset name, highlighted when `settings.stackedDeckPresetId == preset.id`.
   - **Tải ảnh nền (Lớp Nền & Thẻ Đồng hồ)**: 2 side-by-side photo cards showing current image thumbnail (via `AsyncImage`) or solid layer color, with *Chọn ảnh* button and *Xóa* button (shown when image URI is set).
   - **Chỉnh màu riêng 6 lớp**:
     - Horizontal scrollable chips for `StackedDeckLayer.entries` (`Nền`, `Thẻ đồng hồ`, `Viền nhấn`, `Chữ đồng hồ`, `Thẻ lịch`, `Thẻ tiện ích`), each showing a tiny live color dot.
     - 18-swatch curated grid (6 columns × 3 rows) with active checkmark/ring.
     - Inline advanced controls synced to the selected layer's ARGB: **Hue (0–360°)** slider, **Độ bão hòa (0–1)** slider, **Độ sáng (0–1)** slider, and **`#RRGGBB` Hex `OutlinedTextField`** (updates color live when `parseHexColorOrNull` succeeds, shows error border if invalid).
   - **Nút Xem trước màn hình khóa**: Full-width action button calling `onPreviewLockScreen()`.

- [ ] **Step 2: Wire into `MainAppScreen.kt`**

In `MainAppScreen.kt`:
- Add two `ActivityResultContracts.OpenDocument()` launchers (`baseImagePicker`, `clockImagePicker`) that call `takePersistableUriPermission` and persist via `settingsRepository.setStackedDeckBaseImageUri` / `setStackedDeckClockImageUri`.
- In `AuroraTab.WALLPAPER`:
  - Add `item { LockScreenThemeSelectorCard(...) }` at the top.
  - If `settings.lockScreenTheme == LockScreenTheme.CLASSIC_GLASS`: keep existing 3-slot wallpaper card and `topSplitRatio` slider.
  - If `settings.lockScreenTheme == LockScreenTheme.STACKED_DECK`: render `StackedDeckCustomizerSection(...)` with `onPreviewLockScreen = { LockScreenService.launchLockScreen(context, triggerWakeAnim = true, isPreview = true) }`.
  - Keep the shared Wake Animation toggle and FOD height slider card visible for both themes.

- [ ] **Step 3: Verify compilation**

Run: `gradle compileDebugKotlin --no-daemon`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/xiaomicalendar/lock/ui/StackedDeckCustomizer.kt app/src/main/java/com/xiaomicalendar/lock/ui/MainAppScreen.kt
git commit -m "feat(ui): add theme switcher and Stacked Deck customizer to Wallpaper tab"
```

---

### Task 8: Full Verification, Unit Tests & Debug APK Build

**Files:**
- Verify all created & modified files across `app/src/main` and `app/src/test`

- [ ] **Step 1: Run full unit test suite**

Run: `gradle testDebugUnitTest --no-daemon`
Expected: All unit tests pass (including `IuhScheduleParserTest`, `VietnameseLunarCalendarTest`, `StackedDeckConfigTest`, `MotivationalQuotesTest`).

- [ ] **Step 2: Build debug APK**

Run: `gradle assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL and `app/build/outputs/apk/debug/app-debug.apk` generated cleanly.

- [ ] **Step 3: Check `git status` and review diff**

Run: `git status` and `git diff --stat`
Expected: Only intended theme/plan/spec files modified, zero untracked build junk.
