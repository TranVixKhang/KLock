package com.xiaomicalendar.lock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "xiaomi_calendar_prefs")

enum class AppThemeMode(val key: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: LIGHT
    }
}

data class AppSettings(
    val lockScreenEnabled: Boolean = false,
    val wallpaperUri: String? = null,
    val wallpaperUri0: String? = null,
    val wallpaperUri1: String? = null,
    val wallpaperUri2: String? = null,
    val activeSlotIndex: Int = 0,
    val presetIndex: Int = 0,
    val topSplitRatio: Float = 0.35f,
    val wallpaperVerticalBias: Float = 0.5f,
    val fodHeightDp: Int = 112,
    val appThemeMode: AppThemeMode = AppThemeMode.LIGHT,
    val cityKey: String = "hcm",
    val motionGlassEnabled: Boolean = true,
    val wakeAnimationEnabled: Boolean = true,
    val prestageEnabled: Boolean = true,
    val iuhTargetCalendarId: Long = -1L,
    val wakeAnimDurationMs: Int = 620,
    val disabledCalendarIds: Set<String> = emptySet(),
    val cachedTempC: Int = 29,
    val cachedHighC: Int = 32,
    val cachedLowC: Int = 24,
    val cachedWeatherLabel: String = "Nắng nhẹ",
    val lockScreenTheme: LockScreenTheme = LockScreenTheme.CLASSIC_GLASS,
    val stackedDeckPresetId: String = StackedDeckPresets.first().id,
    val stackedDeckColors: StackedDeckColors = StackedDeckPresets.first().colors,
    val stackedDeckBaseImageUri: String? = null,
    val stackedDeckClockImageUri: String? = null,
    val stackedDeckBackgroundStyle: StackedDeckBackgroundStyle = StackedDeckBackgroundStyle.OP1_CONSOLE,
    val skippedUpdateVersion: String? = null,
    val lastUpdateCheckEpochMs: Long = 0L
) {
    fun slotUri(index: Int): String? = when (index.coerceIn(0, 2)) {
        0 -> wallpaperUri0 ?: wallpaperUri
        1 -> wallpaperUri1
        else -> wallpaperUri2
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LOCK_SCREEN_ENABLED = booleanPreferencesKey("lock_screen_enabled")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val WALLPAPER_URI_0 = stringPreferencesKey("wallpaper_uri_0")
        val WALLPAPER_URI_1 = stringPreferencesKey("wallpaper_uri_1")
        val WALLPAPER_URI_2 = stringPreferencesKey("wallpaper_uri_2")
        val ACTIVE_SLOT_INDEX = intPreferencesKey("active_slot_index")
        val PRESET_INDEX = intPreferencesKey("preset_index")
        val TOP_SPLIT_RATIO = floatPreferencesKey("top_split_ratio")
        val WALLPAPER_BIAS = floatPreferencesKey("wallpaper_bias")
        val FOD_HEIGHT_DP = intPreferencesKey("fod_height_dp")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val CITY_KEY = stringPreferencesKey("city_key")
        val MOTION_GLASS = booleanPreferencesKey("motion_glass")
        val WAKE_ANIM_ENABLED = booleanPreferencesKey("wake_anim_enabled")
        val PRESTAGE_ENABLED = booleanPreferencesKey("prestage_enabled")
        val IUH_TARGET_CAL_ID = longPreferencesKey("iuh_target_cal_id")
        val WAKE_ANIM_MS = intPreferencesKey("wake_anim_ms")
        val DISABLED_CAL_IDS = stringSetPreferencesKey("disabled_cal_ids")
        val CACHED_TEMP = intPreferencesKey("cached_temp")
        val CACHED_HIGH = intPreferencesKey("cached_high")
        val CACHED_LOW = intPreferencesKey("cached_low")
        val CACHED_WEATHER_LABEL = stringPreferencesKey("cached_weather_label")
        val LOCK_SCREEN_THEME = stringPreferencesKey("lock_screen_theme")
        val SD_PRESET_ID = stringPreferencesKey("sd_preset_id")
        val SD_BASE_COLOR = longPreferencesKey("sd_base_color")
        val SD_CLOCK_CARD_COLOR = longPreferencesKey("sd_clock_card_color")
        val SD_CLOCK_ACCENT_COLOR = longPreferencesKey("sd_clock_accent_color")
        val SD_CLOCK_TEXT_COLOR = longPreferencesKey("sd_clock_text_color")
        val SD_CALENDAR_CARD_COLOR = longPreferencesKey("sd_calendar_card_color")
        val SD_UTILITY_CARD_COLOR = longPreferencesKey("sd_utility_card_color")
        val SD_BASE_IMAGE_URI = stringPreferencesKey("sd_base_image_uri")
        val SD_CLOCK_IMAGE_URI = stringPreferencesKey("sd_clock_image_uri")
        val SD_BACKGROUND_STYLE = stringPreferencesKey("sd_background_style")
        val SKIPPED_UPDATE_VERSION = stringPreferencesKey("skipped_update_version")
        val LAST_UPDATE_CHECK_EPOCH_MS = longPreferencesKey("last_update_check_epoch_ms")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        val defaultSdPreset = StackedDeckPresets.first()
        val defaultSdColors = defaultSdPreset.colors
        val baseImageUri = p[Keys.SD_BASE_IMAGE_URI]?.takeIf { it.isNotBlank() }
        val rawBackgroundStyle = p[Keys.SD_BACKGROUND_STYLE]?.takeIf { it.isNotBlank() }
        val backgroundStyle = when {
            rawBackgroundStyle != null -> StackedDeckBackgroundStyle.fromKey(rawBackgroundStyle)
            baseImageUri != null -> StackedDeckBackgroundStyle.CUSTOM_PHOTO
            else -> StackedDeckBackgroundStyle.OP1_CONSOLE
        }
        AppSettings(
            lockScreenEnabled = p[Keys.LOCK_SCREEN_ENABLED] ?: false,
            wallpaperUri = p[Keys.WALLPAPER_URI],
            wallpaperUri0 = p[Keys.WALLPAPER_URI_0],
            wallpaperUri1 = p[Keys.WALLPAPER_URI_1],
            wallpaperUri2 = p[Keys.WALLPAPER_URI_2],
            activeSlotIndex = (p[Keys.ACTIVE_SLOT_INDEX] ?: 0).coerceIn(0, 2),
            presetIndex = p[Keys.PRESET_INDEX] ?: 0,
            topSplitRatio = (p[Keys.TOP_SPLIT_RATIO] ?: 0.35f).coerceIn(0.30f, 0.45f),
            wallpaperVerticalBias = p[Keys.WALLPAPER_BIAS] ?: 0.5f,
            fodHeightDp = (p[Keys.FOD_HEIGHT_DP] ?: 112).coerceIn(80, 180),
            appThemeMode = AppThemeMode.fromKey(p[Keys.APP_THEME_MODE]),
            cityKey = p[Keys.CITY_KEY] ?: "hcm",
            motionGlassEnabled = p[Keys.MOTION_GLASS] ?: true,
            wakeAnimationEnabled = p[Keys.WAKE_ANIM_ENABLED] ?: true,
            prestageEnabled = p[Keys.PRESTAGE_ENABLED] ?: true,
            iuhTargetCalendarId = p[Keys.IUH_TARGET_CAL_ID] ?: -1L,
            wakeAnimDurationMs = p[Keys.WAKE_ANIM_MS] ?: 620,
            disabledCalendarIds = p[Keys.DISABLED_CAL_IDS] ?: emptySet(),
            cachedTempC = p[Keys.CACHED_TEMP] ?: 29,
            cachedHighC = p[Keys.CACHED_HIGH] ?: 32,
            cachedLowC = p[Keys.CACHED_LOW] ?: 24,
            cachedWeatherLabel = p[Keys.CACHED_WEATHER_LABEL] ?: "Nắng nhẹ",
            lockScreenTheme = LockScreenTheme.fromKey(p[Keys.LOCK_SCREEN_THEME]),
            stackedDeckPresetId = p[Keys.SD_PRESET_ID] ?: defaultSdPreset.id,
            stackedDeckColors = StackedDeckColors(
                baseColor = p[Keys.SD_BASE_COLOR] ?: defaultSdColors.baseColor,
                clockCardColor = p[Keys.SD_CLOCK_CARD_COLOR] ?: defaultSdColors.clockCardColor,
                clockAccentColor = p[Keys.SD_CLOCK_ACCENT_COLOR] ?: defaultSdColors.clockAccentColor,
                clockTextColor = p[Keys.SD_CLOCK_TEXT_COLOR] ?: defaultSdColors.clockTextColor,
                calendarCardColor = p[Keys.SD_CALENDAR_CARD_COLOR] ?: defaultSdColors.calendarCardColor,
                utilityCardColor = p[Keys.SD_UTILITY_CARD_COLOR] ?: defaultSdColors.utilityCardColor
            ),
            stackedDeckBaseImageUri = baseImageUri,
            stackedDeckClockImageUri = p[Keys.SD_CLOCK_IMAGE_URI]?.takeIf { it.isNotBlank() },
            stackedDeckBackgroundStyle = backgroundStyle,
            skippedUpdateVersion = p[Keys.SKIPPED_UPDATE_VERSION]?.takeIf { it.isNotBlank() },
            lastUpdateCheckEpochMs = p[Keys.LAST_UPDATE_CHECK_EPOCH_MS] ?: 0L
        )
    }

    suspend fun setLockScreenEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_SCREEN_ENABLED] = enabled }
    }

    suspend fun setActiveSlotIndex(index: Int) {
        val safe = index.coerceIn(0, 2)
        context.dataStore.edit {
            it[Keys.ACTIVE_SLOT_INDEX] = safe
            it[Keys.PRESET_INDEX] = safe
        }
    }

    suspend fun setSlotWallpaperUri(slotIndex: Int, uri: String?) {
        val key = when (slotIndex.coerceIn(0, 2)) {
            0 -> Keys.WALLPAPER_URI_0
            1 -> Keys.WALLPAPER_URI_1
            else -> Keys.WALLPAPER_URI_2
        }
        context.dataStore.edit {
            if (uri == null) it.remove(key) else it[key] = uri
            if (slotIndex == 0) {
                if (uri == null) it.remove(Keys.WALLPAPER_URI) else it[Keys.WALLPAPER_URI] = uri
            }
            it[Keys.ACTIVE_SLOT_INDEX] = slotIndex.coerceIn(0, 2)
        }
    }

    suspend fun setTopSplitRatio(ratio: Float) {
        context.dataStore.edit { it[Keys.TOP_SPLIT_RATIO] = ratio.coerceIn(0.30f, 0.45f) }
    }

    suspend fun setFodHeightDp(heightDp: Int) {
        context.dataStore.edit { it[Keys.FOD_HEIGHT_DP] = heightDp.coerceIn(80, 180) }
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.APP_THEME_MODE] = mode.key }
    }

    suspend fun setCityKey(cityKey: String) {
        context.dataStore.edit { it[Keys.CITY_KEY] = cityKey }
    }

    suspend fun setMotionGlassEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MOTION_GLASS] = enabled }
    }

    suspend fun setWakeAnimationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WAKE_ANIM_ENABLED] = enabled }
    }

    suspend fun setPrestageEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRESTAGE_ENABLED] = enabled }
    }

    suspend fun setIuhTargetCalendarId(calendarId: Long) {
        context.dataStore.edit { it[Keys.IUH_TARGET_CAL_ID] = calendarId }
    }

    suspend fun toggleCalendarEnabled(calendarId: Long) {
        val key = calendarId.toString()
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DISABLED_CAL_IDS] ?: emptySet()
            prefs[Keys.DISABLED_CAL_IDS] = if (key in current) current - key else current + key
        }
    }

    suspend fun updateCachedWeather(temp: Int, high: Int, low: Int, label: String) {
        context.dataStore.edit {
            it[Keys.CACHED_TEMP] = temp
            it[Keys.CACHED_HIGH] = high
            it[Keys.CACHED_LOW] = low
            it[Keys.CACHED_WEATHER_LABEL] = label
        }
    }

    suspend fun setLockScreenTheme(theme: LockScreenTheme) {
        context.dataStore.edit { it[Keys.LOCK_SCREEN_THEME] = theme.key }
    }

    suspend fun applyStackedDeckPreset(preset: StackedDeckPreset) {
        context.dataStore.edit {
            it[Keys.SD_PRESET_ID] = preset.id
            it[Keys.SD_BASE_COLOR] = preset.colors.baseColor
            it[Keys.SD_CLOCK_CARD_COLOR] = preset.colors.clockCardColor
            it[Keys.SD_CLOCK_ACCENT_COLOR] = preset.colors.clockAccentColor
            it[Keys.SD_CLOCK_TEXT_COLOR] = preset.colors.clockTextColor
            it[Keys.SD_CALENDAR_CARD_COLOR] = preset.colors.calendarCardColor
            it[Keys.SD_UTILITY_CARD_COLOR] = preset.colors.utilityCardColor
        }
    }

    suspend fun setStackedDeckLayerColor(layer: StackedDeckLayer, argb: Long) {
        val key = when (layer) {
            StackedDeckLayer.BASE -> Keys.SD_BASE_COLOR
            StackedDeckLayer.CLOCK_CARD -> Keys.SD_CLOCK_CARD_COLOR
            StackedDeckLayer.CLOCK_ACCENT -> Keys.SD_CLOCK_ACCENT_COLOR
            StackedDeckLayer.CLOCK_TEXT -> Keys.SD_CLOCK_TEXT_COLOR
            StackedDeckLayer.CALENDAR_CARD -> Keys.SD_CALENDAR_CARD_COLOR
            StackedDeckLayer.UTILITY_CARD -> Keys.SD_UTILITY_CARD_COLOR
        }
        context.dataStore.edit {
            it[key] = argb
            it[Keys.SD_PRESET_ID] = "custom"
        }
    }

    suspend fun setStackedDeckBaseImageUri(uri: String?) {
        context.dataStore.edit {
            if (uri.isNullOrBlank()) it.remove(Keys.SD_BASE_IMAGE_URI)
            else it[Keys.SD_BASE_IMAGE_URI] = uri
        }
    }

    suspend fun setStackedDeckClockImageUri(uri: String?) {
        context.dataStore.edit {
            if (uri.isNullOrBlank()) it.remove(Keys.SD_CLOCK_IMAGE_URI)
            else it[Keys.SD_CLOCK_IMAGE_URI] = uri
        }
    }

    suspend fun setStackedDeckBackgroundStyle(style: StackedDeckBackgroundStyle) {
        context.dataStore.edit { it[Keys.SD_BACKGROUND_STYLE] = style.key }
    }

    suspend fun setSkippedUpdateVersion(version: String?) {
        context.dataStore.edit {
            if (version.isNullOrBlank()) it.remove(Keys.SKIPPED_UPDATE_VERSION)
            else it[Keys.SKIPPED_UPDATE_VERSION] = version
        }
    }

    suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK_EPOCH_MS] = epochMs }
    }
}
