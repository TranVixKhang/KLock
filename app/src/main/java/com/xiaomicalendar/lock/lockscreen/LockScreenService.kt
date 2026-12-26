package com.xiaomicalendar.lock.lockscreen

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.xiaomicalendar.lock.MainActivity
import com.xiaomicalendar.lock.R
import com.xiaomicalendar.lock.calendar.CalendarRepository
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.KLockRuntimeCache
import com.xiaomicalendar.lock.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.YearMonth

class LockScreenService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var prestageJob: Job? = null
    @Volatile
    private var latestSettings: AppSettings = AppSettings()

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> {
                    prestageJob?.cancel()
                    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    if (km?.isKeyguardLocked == true) {
                        // If LockScreenActivity is already pre-staged, singleTop delivers onNewIntent instantaneously (0ms!)
                        launchLockScreen(
                            context = context,
                            triggerWakeAnim = latestSettings.wakeAnimationEnabled
                        )
                    }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    if (!latestSettings.prestageEnabled) return
                    prestageJob?.cancel()
                    prestageJob = serviceScope.launch {
                        // Wait for display hardware to finish powering off so we never interfere with power button
                        delay(380L)
                        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                        if (pm?.isInteractive == true) return@launch
                        warmRuntimeCache(context, latestSettings)
                        if (pm?.isInteractive == true) return@launch
                        // Pre-stage silently with turnScreenOn=false so next wake renders at frame 0!
                        if (!LockScreenActivity.isAlive) {
                            launchLockScreen(context = context, triggerWakeAnim = false)
                        }
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val settingsRepo = SettingsRepository(applicationContext)
        val calendarRepo = CalendarRepository(applicationContext)

        // Keep RAM cache hot with latest settings + pre-blurred wallpaper bleed
        serviceScope.launch {
            settingsRepo.settingsFlow.collectLatest { settings ->
                latestSettings = settings
                KLockRuntimeCache.settings = settings
                val activeUri = settings.slotUri(settings.activeSlotIndex)
                if (!activeUri.isNullOrBlank()) {
                    KLockRuntimeCache.getOrComputeBleed(applicationContext, activeUri)
                }
            }
        }

        // Keep RAM cache hot whenever Android CalendarProvider updates
        serviceScope.launch {
            calendarRepo.observeCalendarChanges().collectLatest {
                val ym = YearMonth.now()
                KLockRuntimeCache.eventsMonth = ym
                KLockRuntimeCache.eventsMap = calendarRepo.getEventsForMonth(
                    ym,
                    latestSettings.disabledCalendarIds
                )
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        prestageJob?.cancel()
        serviceScope.cancel()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun warmRuntimeCache(context: Context, settings: AppSettings) {
        KLockRuntimeCache.settings = settings
        val activeUri = settings.slotUri(settings.activeSlotIndex)
        if (!activeUri.isNullOrBlank()) {
            KLockRuntimeCache.getOrComputeBleed(context, activeUri)
        }
        val calRepo = CalendarRepository(context)
        val ym = YearMonth.now()
        KLockRuntimeCache.eventsMonth = ym
        KLockRuntimeCache.eventsMap = calRepo.getEventsForMonth(ym, settings.disabledCalendarIds)
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Màn hình chờ KLock",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Giữ màn hình chờ KLock đồng bộ Google Calendar ổn định"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_SECRET
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setContentTitle("KLock đang hoạt động")
            .setContentText("Màn hình chờ tức thì & đồng bộ Google Calendar")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "klock_screen_service"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, LockScreenService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LockScreenService::class.java))
        }

        fun launchLockScreen(context: Context, triggerWakeAnim: Boolean, isPreview: Boolean = false) {
            val intent = Intent(context, LockScreenActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
                putExtra(LockScreenActivity.EXTRA_WAKE_TOKEN, if (triggerWakeAnim) System.nanoTime() else 0L)
                putExtra(LockScreenActivity.EXTRA_IS_PREVIEW, isPreview)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                // Ignored if background start permission not yet granted
            }
        }
    }
}
