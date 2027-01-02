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
    val Cobalt = Color(0xFF3E6AE8)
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
    val heroFadeEnd: Color
)

private val LightAuroraTokens = AuroraTokens(
    isDark = false,
    screenTop = Color(0xFF0C152B),
    screenMid = Color(0xFF28489C),
    screenLow = Color(0xFF9BB6F3),
    screenEnd = Color(0xFFF2F6FC),
    ink = Color(0xFF13213D),
    ink2 = Color(0xFF4B5B78),
    muted = Color(0xFF75849F),
    line = Color(0x14162A56),
    cardBg = Color(0xC2FFFFFF),
    cardStrongBg = Color(0xDBFFFFFF),
    cardBorder = Color(0xE0FFFFFF),
    subTile = Color(0x9EE1EAFA),
    btnBg = Color(0xFF122144),
    btnFg = Color.White,
    tabBarBg = Color(0xD6FFFFFF),
    tabIdle = Color(0xFF6B7B96),
    tabActiveBg = Color(0xFF14254A),
    tabActiveFg = Color.White,
    heroFadeEnd = Color(0xF0E8F0FE)
)

private val DarkAuroraTokens = AuroraTokens(
    isDark = true,
    screenTop = Color(0xFF060B18),
    screenMid = Color(0xFF0D1B3C),
    screenLow = Color(0xFF0E1B38),
    screenEnd = Color(0xFF091122),
    ink = Color(0xFFEEF4FF),
    ink2 = Color(0xFFA5B8DC),
    muted = Color(0xFF6F84AB),
    line = Color(0x1AB4D0FF),
    cardBg = Color(0x9E1C2C52),
    cardStrongBg = Color(0xB8223560),
    cardBorder = Color(0x33AFCCFF),
    subTile = Color(0x14FFFFFF),
    btnBg = Color(0xFF3E6AE8),
    btnFg = Color.White,
    tabBarBg = Color(0xDC182646),
    tabIdle = Color(0xFF7E94BC),
    tabActiveBg = Color(0xFFEEF4FF),
    tabActiveFg = Color(0xFF0D1B38),
    heroFadeEnd = Color(0xF0182749)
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
    primary = Color(0xFF14254A),
    onPrimary = Color.White,
    background = Color(0xFFF2F6FC),
    onBackground = Color(0xFF13213D),
    surface = Color.White,
    onSurface = Color(0xFF13213D),
    surfaceVariant = Color(0xFFE1EAFA),
    onSurfaceVariant = Color(0xFF4B5B78)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF5C87FA),
    onPrimary = Color.White,
    background = Color(0xFF091122),
    onBackground = Color(0xFFEEF4FF),
    surface = Color(0xFF14213D),
    onSurface = Color(0xFFEEF4FF),
    surfaceVariant = Color(0xFF1C2C52),
    onSurfaceVariant = Color(0xFFA5B8DC)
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
