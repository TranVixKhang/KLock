package com.xiaomicalendar.lock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.AppThemeMode
import com.xiaomicalendar.lock.data.SettingsRepository
import com.xiaomicalendar.lock.ui.MainAppScreen
import com.xiaomicalendar.lock.ui.theme.XiaomiCalendarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)

        setContent {
            val repo = remember { SettingsRepository(applicationContext) }
            val settings by repo.settingsFlow.collectAsState(initial = AppSettings())
            val isDark = when (settings.appThemeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            SideEffect {
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
            XiaomiCalendarTheme(themeMode = settings.appThemeMode) {
                MainAppScreen(settingsRepository = repo, settings = settings)
            }
        }
    }
}
