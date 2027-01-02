package com.xiaomicalendar.lock.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.xiaomicalendar.lock.R
import com.xiaomicalendar.lock.data.AppThemeMode

val NunitoRoundedFamily = FontFamily(
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black)
)

val ClockCondensedFamily = FontFamily(
    Font(R.font.big_shoulders_display_bold, FontWeight.Bold),
    Font(R.font.big_shoulders_display_bold, FontWeight.ExtraBold),
    Font(R.font.big_shoulders_display_bold, FontWeight.Black)
)

val ClockThinCondensedFamily = FontFamily(
    Font(R.font.big_shoulders_display_light, FontWeight.Thin),
    Font(R.font.big_shoulders_display_light, FontWeight.ExtraLight),
    Font(R.font.big_shoulders_display_light, FontWeight.Light),
    Font(R.font.big_shoulders_display_light, FontWeight.Normal)
)

object CoolPalette {
    val Canvas = Color(0xFFE8EEF4)
    val SurfaceSoft = Color(0xFFF3F7FB)
    val InkPrimary = Color(0xFF17211E)
    val InkSecondary = Color(0xFF52635D)
    val InkMuted = Color(0xFF75849F)
    val SundayRed = Color(0xFFC83745)
    val HolidayBg = Color(0xFFFBDCE2)
    val LunarAmber = Color(0xFFB45309)
    val LunarSpecialBg = Color(0xFFFCECCB)
    val SyncGreen = Color(0xFF10B981)
    val Cobalt = Color(0xFF2563EB)
}

data class AuroraTokens(
    val isDark: Boolean,
    val screenTop: Color,
    val screenMid: Color,
    val screenLow: Color,
    val screenEnd: Color,
    val ink: Color,
    val ink2: Color,
    val muted: Color,
    val line: Color,
    val cardBg: Color,
    val cardStrongBg: Color,
    val cardBorder: Color,
    val subTile: Color,
    val btnBg: Color,
    val btnFg: Color,
    val tabBarBg: Color,
    val tabIdle: Color,
    val tabActiveBg: Color,
    val tabActiveFg: Color,
    val heroFadeEnd: Color,
    val accent: Color = Color(0xFF2563EB),
    val accentFg: Color = Color.White,
    val accentSoft: Color = Color(0x142563EB),
    val success: Color = Color(0xFF059669),
    val successSoft: Color = Color(0x1A059669),
    val danger: Color = Color(0xFFDC2626),
    val dangerSoft: Color = Color(0x1ADC2626)
)

private val LightAuroraTokens = AuroraTokens(
    isDark = false,
    screenTop = Color(0xFFFAFAFA),
    screenMid = Color(0xFFFAFAFA),
    screenLow = Color(0xFFF7F8FA),
    screenEnd = Color(0xFFF5F6F8),
    ink = Color(0xFF111318),
    ink2 = Color(0xFF3F4654),
    muted = Color(0xFF646C7C),
    line = Color(0xFFE5E7EB),
    cardBg = Color(0xFFFFFFFF),
    cardStrongBg = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE4E7EC),
    subTile = Color(0xFFF3F4F6),
    btnBg = Color(0xFF18181B),
    btnFg = Color(0xFFFAFAFA),
    tabBarBg = Color(0xF7FFFFFF),
    tabIdle = Color(0xFF646C7C),
    tabActiveBg = Color(0xFF18181B),
    tabActiveFg = Color(0xFFFAFAFA),
    heroFadeEnd = Color(0xFFFFFFFF),
    accent = Color(0xFF2563EB),
    accentFg = Color.White,
    accentSoft = Color(0x142563EB),
    success = Color(0xFF059669),
    successSoft = Color(0x1A059669),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0x1ADC2626)
)

private val DarkAuroraTokens = AuroraTokens(
    isDark = true,
    screenTop = Color(0xFF0F1013),
    screenMid = Color(0xFF0F1013),
    screenLow = Color(0xFF111317),
    screenEnd = Color(0xFF0F1013),
    ink = Color(0xFFF4F5F7),
    ink2 = Color(0xFFB4BCC8),
    muted = Color(0xFF8B94A5),
    line = Color(0xFF262A33),
    cardBg = Color(0xFF16181D),
    cardStrongBg = Color(0xFF191C22),
    cardBorder = Color(0xFF2A2E38),
    subTile = Color(0xFF20242C),
    btnBg = Color(0xFFF4F5F7),
    btnFg = Color(0xFF0F1013),
    tabBarBg = Color(0xF516181D),
    tabIdle = Color(0xFF8B94A5),
    tabActiveBg = Color(0xFFF4F5F7),
    tabActiveFg = Color(0xFF0F1013),
    heroFadeEnd = Color(0xFF191C22),
    accent = Color(0xFF3B82F6),
    accentFg = Color.White,
    accentSoft = Color(0x263B82F6),
    success = Color(0xFF34D399),
    successSoft = Color(0x2434D399),
    danger = Color(0xFFFB7185),
    dangerSoft = Color(0x24FB7185)
)

val LocalAuroraTokens = staticCompositionLocalOf { LightAuroraTokens }

data class WallpaperPreset(
    val name: String,
    val colors: List<Color>,
    val bleedDeep: Color,
    val bleedPrimary: Color,
    val bleedHighlight: Color
) {
    fun brush(): Brush = Brush.verticalGradient(colors)
}

val BuiltInWallpapers = listOf(
    WallpaperPreset(
        name = "Sương Rừng",
        colors = listOf(Color(0xFF22352B), Color(0xFF587563), Color(0xFF9CB8A4)),
        bleedDeep = Color(0xFF1D2F26),
        bleedPrimary = Color(0xFF567462),
        bleedHighlight = Color(0xFFADC7B4)
    ),
    WallpaperPreset(
        name = "Biển Sương Lam",
        colors = listOf(Color(0xFF163350), Color(0xFF37688E), Color(0xFF84ACC7)),
        bleedDeep = Color(0xFF152B42),
        bleedPrimary = Color(0xFF3A668A),
        bleedHighlight = Color(0xFF9EC0D8)
    ),
    WallpaperPreset(
        name = "Đêm Lửa Ấm",
        colors = listOf(Color(0xFF1A243B), Color(0xFF5C3B5E), Color(0xFFD47B4A)),
        bleedDeep = Color(0xFF1C2237),
        bleedPrimary = Color(0xFF674663),
        bleedHighlight = Color(0xFFCFA08A)
    )
)

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = NunitoRoundedFamily, fontWeight = FontWeight.Black, fontSize = 57.sp),
    headlineMedium = TextStyle(fontFamily = NunitoRoundedFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = NunitoRoundedFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = NunitoRoundedFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = NunitoRoundedFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = NunitoRoundedFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = NunitoRoundedFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = NunitoRoundedFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFAFAFA),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF111318),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111318),
    surfaceVariant = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF3F4654)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color.White,
    background = Color(0xFF0F1013),
    onBackground = Color(0xFFF4F5F7),
    surface = Color(0xFF16181D),
    onSurface = Color(0xFFF4F5F7),
    surfaceVariant = Color(0xFF20242C),
    onSurfaceVariant = Color(0xFFB4BCC8)
)

@Composable
fun XiaomiCalendarTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val tokens = if (isDark) DarkAuroraTokens else LightAuroraTokens
    CompositionLocalProvider(LocalAuroraTokens provides tokens) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
