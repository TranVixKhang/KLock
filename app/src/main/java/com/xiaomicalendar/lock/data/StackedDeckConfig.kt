package com.xiaomicalendar.lock.data

import kotlin.math.abs
import kotlin.math.roundToInt

enum class LockScreenTheme(val key: String) {
    CLASSIC_GLASS("classic_glass"),
    STACKED_DECK("stacked_deck");

    companion object {
        fun fromKey(key: String?): LockScreenTheme =
            entries.firstOrNull { it.key == key } ?: CLASSIC_GLASS
    }
}

enum class StackedDeckBackgroundStyle(val key: String, val label: String) {
    OP1_CONSOLE("op1_console", "OP-1 Focus"),
    FB02_SPLIT("fb02_split", "FB-02 Split"),
    MINIMAL_SOLID("minimal_solid", "Trơn tối giản"),
    CUSTOM_PHOTO("custom_photo", "Ảnh tải lên");

    companion object {
        fun fromKey(key: String?): StackedDeckBackgroundStyle =
            entries.firstOrNull { it.key == key } ?: OP1_CONSOLE
    }
}

enum class StackedDeckLayer(val label: String) {
    BASE("Nền"),
    CLOCK_CARD("Thẻ đồng hồ"),
    CLOCK_ACCENT("Viền nhấn"),
    CLOCK_TEXT("Chữ đồng hồ"),
    CALENDAR_CARD("Thẻ lịch"),
    UTILITY_CARD("Thẻ tiện ích")
}

data class StackedDeckColors(
    val baseColor: Long = 0xFFE9D9BEL,
    val clockCardColor: Long = 0xFF0E1113L,
    val clockAccentColor: Long = 0xFFE07A3FL,
    val clockTextColor: Long = 0xFFF5E6D3L,
    val calendarCardColor: Long = 0xFFF6EFE2L,
    val utilityCardColor: Long = 0xFF171A1DL
) {
    fun colorFor(layer: StackedDeckLayer): Long = when (layer) {
        StackedDeckLayer.BASE -> baseColor
        StackedDeckLayer.CLOCK_CARD -> clockCardColor
        StackedDeckLayer.CLOCK_ACCENT -> clockAccentColor
        StackedDeckLayer.CLOCK_TEXT -> clockTextColor
        StackedDeckLayer.CALENDAR_CARD -> calendarCardColor
        StackedDeckLayer.UTILITY_CARD -> utilityCardColor
    }

    fun withLayerColor(layer: StackedDeckLayer, argb: Long): StackedDeckColors = when (layer) {
        StackedDeckLayer.BASE -> copy(baseColor = argb)
        StackedDeckLayer.CLOCK_CARD -> copy(clockCardColor = argb)
        StackedDeckLayer.CLOCK_ACCENT -> copy(clockAccentColor = argb)
        StackedDeckLayer.CLOCK_TEXT -> copy(clockTextColor = argb)
        StackedDeckLayer.CALENDAR_CARD -> copy(calendarCardColor = argb)
        StackedDeckLayer.UTILITY_CARD -> copy(utilityCardColor = argb)
    }
}

data class StackedDeckPreset(
    val id: String,
    val name: String,
    val colors: StackedDeckColors
)

val StackedDeckPresets: List<StackedDeckPreset> = listOf(
    StackedDeckPreset(
        id = "cream_amber",
        name = "Kem & Cam Đen",
        colors = StackedDeckColors(
            baseColor = 0xFFE9D9BEL,
            clockCardColor = 0xFF0E1113L,
            clockAccentColor = 0xFFE07A3FL,
            clockTextColor = 0xFFF5E6D3L,
            calendarCardColor = 0xFFF6EFE2L,
            utilityCardColor = 0xFF171A1DL
        )
    ),
    StackedDeckPreset(
        id = "silver_charcoal",
        name = "Bạc & Than",
        colors = StackedDeckColors(
            baseColor = 0xFFE5E7EBL,
            clockCardColor = 0xFF0B0C0EL,
            clockAccentColor = 0xFFD1D5DBL,
            clockTextColor = 0xFFF9FAFBL,
            calendarCardColor = 0xFFFFFFFFL,
            utilityCardColor = 0xFF181A1FL
        )
    ),
    StackedDeckPreset(
        id = "concrete_gray",
        name = "Xám Bê Tông",
        colors = StackedDeckColors(
            baseColor = 0xFF23262BL,
            clockCardColor = 0xFF0E0F12L,
            clockAccentColor = 0xFF4B5563L,
            clockTextColor = 0xFFD8DEE9L,
            calendarCardColor = 0xFFC8D0D8L,
            utilityCardColor = 0xFF17191DL
        )
    ),
    StackedDeckPreset(
        id = "industrial_orange",
        name = "Cam Industrial",
        colors = StackedDeckColors(
            baseColor = 0xFFF97316L,
            clockCardColor = 0xFF0D0E10L,
            clockAccentColor = 0xFFFB923CL,
            clockTextColor = 0xFFFFF7EDL,
            calendarCardColor = 0xFFFFFBF5L,
            utilityCardColor = 0xFF18181BL
        )
    ),
    StackedDeckPreset(
        id = "midnight_snow",
        name = "Đêm Xanh & Tuyết",
        colors = StackedDeckColors(
            baseColor = 0xFF172554L,
            clockCardColor = 0xFF090E1AL,
            clockAccentColor = 0xFF60A5FAL,
            clockTextColor = 0xFFEFF6FFL,
            calendarCardColor = 0xFFF1F5F9L,
            utilityCardColor = 0xFF1E293BL
        )
    )
)

val StackedDeckColorSwatches: List<Long> = listOf(
    0xFF0B0C0EL, // Obsidian Black
    0xFF171A1DL, // Charcoal Slate
    0xFF23262BL, // Concrete Dark
    0xFF4B5563L, // Steel Gray
    0xFFC8D0D8L, // Cool Mist
    0xFFE5E7EBL, // Brushed Silver
    0xFFF6EFE2L, // Warm Ivory
    0xFFFFFFFFL, // Pure White
    0xFFE9D9BEL, // Sand Cream
    0xFFE07A3FL, // Burnt Amber
    0xFFF97316L, // Industrial Orange
    0xFFDC2626L, // Signal Red
    0xFFEAB308L, // Machined Gold
    0xFF65A30DL, // Olive Lime
    0xFF0F766EL, // Deep Teal
    0xFF60A5FAL, // Ice Sky
    0xFF172554L, // Midnight Navy
    0xFF6D28D9L  // Royal Violet
)

fun parseHexColorOrNull(input: String): Long? {
    val trimmed = input.trim()
    val hex = if (trimmed.startsWith("#")) trimmed.substring(1) else trimmed
    if (hex.length != 6) return null
    if (!hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
    val rgb = hex.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}

fun formatHexColor(argb: Long): String {
    val rgb = argb and 0xFFFFFFL
    return "#${rgb.toString(16).uppercase().padStart(6, '0')}"
}

fun hsvToArgbLong(hue: Float, saturation: Float, value: Float): Long {
    val hClamped = if (hue.isNaN()) 0f else hue.coerceIn(0f, 360f)
    val h = if (hClamped >= 360f) 0f else hClamped
    val s = if (saturation.isNaN()) 0f else saturation.coerceIn(0f, 1f)
    val v = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)

    val c = v * s
    val hSector = h / 60f
    val x = c * (1f - abs(hSector % 2f - 1f))
    val m = v - c

    val (r1, g1, b1) = when {
        hSector < 1f -> Triple(c, x, 0f)
        hSector < 2f -> Triple(x, c, 0f)
        hSector < 3f -> Triple(0f, c, x)
        hSector < 4f -> Triple(0f, x, c)
        hSector < 5f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)

    return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
}

fun argbLongToHsv(argb: Long): Triple<Float, Float, Float> {
    val r = ((argb shr 16) and 0xFFL).toFloat() / 255f
    val g = ((argb shr 8) and 0xFFL).toFloat() / 255f
    val b = (argb and 0xFFL).toFloat() / 255f

    val maxC = maxOf(r, g, b)
    val minC = minOf(r, g, b)
    val delta = maxC - minC

    val rawHue = when {
        delta == 0f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    val hue = when {
        rawHue < 0f -> rawHue + 360f
        rawHue == 0f -> 0f // avoid -0.0f
        else -> rawHue
    }
    val saturation = if (maxC == 0f) 0f else delta / maxC
    val value = maxC

    return Triple(hue, saturation, value)
}

fun isLightColor(argb: Long): Boolean {
    val r = ((argb shr 16) and 0xFFL) / 255.0
    val g = ((argb shr 8) and 0xFFL) / 255.0
    val b = (argb and 0xFFL) / 255.0
    val luminance = 0.299 * r + 0.587 * g + 0.114 * b
    return luminance > 0.52
}

fun contrastingInkColor(bgArgb: Long): Long =
    if (isLightColor(bgArgb)) 0xFF14181AL else 0xFFF5F7FAL
