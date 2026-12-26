package com.xiaomicalendar.lock.lockscreen

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableLongStateOf
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.xiaomicalendar.lock.data.KLockRuntimeCache
import com.xiaomicalendar.lock.ui.theme.XiaomiCalendarTheme

class LockScreenActivity : ComponentActivity() {

    private val wakeTokenState = mutableLongStateOf(0L)
    private val refreshTokenState = mutableLongStateOf(System.nanoTime())
    private var isPreviewMode: Boolean = false

    private val wakeBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> {
                    val now = System.nanoTime()
                    wakeTokenState.longValue = now
                    refreshTokenState.longValue = now
                }
                Intent.ACTION_SCREEN_OFF -> {
                    // When pre-stage mode is ON, keep this activity warm while display stays OFF (turnScreenOn=false)
                    // so the next wake appears instantaneously at 0ms.
                    val prestage = KLockRuntimeCache.settings?.prestageEnabled ?: true
                    if (!isPreviewMode && !prestage) {
                        finishNoAnim()
                    }
                }
                Intent.ACTION_USER_PRESENT -> if (!isPreviewMode) finishNoAnim()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isAlive = true

        isPreviewMode = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        val token = intent.getLongExtra(EXTRA_WAKE_TOKEN, 0L)
        wakeTokenState.longValue = token
        refreshTokenState.longValue = if (token != 0L) token else System.nanoTime()

        configureLockScreenWindow()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            wakeBroadcastReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setContent {
            XiaomiCalendarTheme {
                LockScreenContent(
                    wakeToken = wakeTokenState.longValue,
                    refreshToken = refreshTokenState.longValue,
                    isPreview = isPreviewMode,
                    onFingerprintHandoff = { handleFingerprintHandoff() },
                    onDismissForAction = { handleDismissForAction() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshTokenState.longValue = System.nanoTime()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isPreviewMode = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        val token = intent.getLongExtra(EXTRA_WAKE_TOKEN, 0L)
        if (token != 0L) {
            wakeTokenState.longValue = token
        }
        refreshTokenState.longValue = if (token != 0L) token else System.nanoTime()
    }

    override fun onDestroy() {
        isAlive = false
        try {
            unregisterReceiver(wakeBroadcastReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
            @Suppress("DEPRECATION")
            window.clearFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.hide(WindowInsetsCompat.Type.navigationBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    /**
     * Immediately un-occludes the system keyguard without forcing the PIN/Pattern bouncer,
     * so Xiaomi HyperOS / Android native under-display fingerprint (FOD) activates instantaneously
     * right under the user's thumb.
     */
    private fun handleFingerprintHandoff() {
        if (isPreviewMode) {
            finishNoAnim()
            return
        }
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km != null && km.isKeyguardLocked && !km.isKeyguardSecure) {
            km.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() { finishNoAnim() }
                    override fun onDismissError() { finishNoAnim() }
                }
            )
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(false)
        } else {
            @Suppress("DEPRECATION")
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        finishNoAnim()
    }

    private fun handleDismissForAction() {
        if (isPreviewMode) {
            finishNoAnim()
            return
        }
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km != null && km.isKeyguardLocked) {
            km.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() { finishNoAnim() }
                    override fun onDismissError() { finishNoAnim() }
                }
            )
        } else {
            finishNoAnim()
        }
    }

    private fun finishNoAnim() {
        isAlive = false
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        @Volatile
        var isAlive: Boolean = false
        const val EXTRA_WAKE_TOKEN = "extra_wake_token"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
    }
}
