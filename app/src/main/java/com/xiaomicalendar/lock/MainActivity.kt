package com.xiaomicalendar.lock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.SettingsRepository
import com.xiaomicalendar.lock.ui.MainAppScreen
import com.xiaomicalendar.lock.ui.theme.XiaomiCalendarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false

        setContent {
            val repo = remember { SettingsRepository(applicationContext) }
            val settings by repo.settingsFlow.collectAsState(initial = AppSettings())
            XiaomiCalendarTheme(themeMode = settings.appThemeMode) {
                MainAppScreen(settingsRepository = repo, settings = settings)
            }
        }
    }
}
