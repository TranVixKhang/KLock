package com.xiaomicalendar.lock.lockscreen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.xiaomicalendar.lock.calendar.CalendarEventItem
import com.xiaomicalendar.lock.calendar.CalendarRepository
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.BatterySnapshot
import com.xiaomicalendar.lock.data.DeviceInfoHelper
import com.xiaomicalendar.lock.data.KLockRuntimeCache
import com.xiaomicalendar.lock.data.LockScreenTheme
import com.xiaomicalendar.lock.data.SettingsRepository
import com.xiaomicalendar.lock.data.SunTimesInfo
import com.xiaomicalendar.lock.data.WallpaperBleedData
import com.xiaomicalendar.lock.data.WeatherSnapshot
import com.xiaomicalendar.lock.lunar.VietnameseLunarCalendar
import com.xiaomicalendar.lock.ui.theme.BuiltInWallpapers
import com.xiaomicalendar.lock.ui.theme.CoolPalette
import com.xiaomicalendar.lock.ui.theme.NunitoRoundedFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class LockWidgetSheet { WEATHER, BATTERY, SUN, CLOCK }

private const val INFINITE_PAGER_COUNT = 30_000
private const val INFINITE_PAGER_BASE = 15_000
private fun pageToSlot(page: Int): Int = ((page % 3) + 3) % 3

@Composable
fun LockScreenContent(
    wakeToken: Long,
    refreshToken: Long,
    isPreview: Boolean,
    onFingerprintHandoff: () -> Unit,
    onDismissForAction: () -> Unit
) {
    val context = LocalContext.current
    val settingsRepo = remember { SettingsRepository(context) }
    // Starts directly from RAM cache when warm (0ms frame-0 render!), or waits briefly for DataStore if cold.
    val loadedSettings by settingsRepo.settingsFlow.collectAsState(initial = KLockRuntimeCache.settings)

    if (loadedSettings == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1D2F26))
        )
        return
    }

    LaunchedEffect(loadedSettings) {
        KLockRuntimeCache.settings = loadedSettings
    }

    LockScreenBody(
        settings = loadedSettings!!,
        settingsRepo = settingsRepo,
        wakeToken = wakeToken,
        refreshToken = refreshToken,
        isPreview = isPreview,
        onFingerprintHandoff = onFingerprintHandoff,
        onDismissForAction = onDismissForAction
    )
}

@Composable
private fun LockScreenBody(
    settings: AppSettings,
    settingsRepo: SettingsRepository,
    wakeToken: Long,
    refreshToken: Long,
    isPreview: Boolean,
    onFingerprintHandoff: () -> Unit,
    onDismissForAction: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val calendarRepo = remember { CalendarRepository(context) }

    val today = remember(refreshToken) { LocalDate.now() }
    val currentMonth = remember(today) { YearMonth.from(today) }
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var battery by remember { mutableStateOf(DeviceInfoHelper.getBatterySnapshot(context)) }
    var weather by remember {
        mutableStateOf(
            KLockRuntimeCache.weather ?: run {
                val (lat, lon, name) = DeviceInfoHelper.getLastKnownCoordinates(context, settings.cityKey)
                WeatherSnapshot(
                    tempC = settings.cachedTempC,
                    feelsLikeC = settings.cachedTempC + 2,
                    highC = settings.cachedHighC,
                    lowC = settings.cachedLowC,
                    label = settings.cachedWeatherLabel,
                    locationName = name,
                    sunTimes = DeviceInfoHelper.computeNoaaSunTimes(lat, lon, today)
                )
            }
        )
    }
    var eventsMap by remember {
        mutableStateOf(
            if (KLockRuntimeCache.eventsMonth == currentMonth) KLockRuntimeCache.eventsMap else emptyMap()
        )
    }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var activeWidgetSheet by remember { mutableStateOf<LockWidgetSheet?>(null) }
    var isSyncingCalendar by remember { mutableStateOf(false) }
    var syncStatusBadge by remember { mutableStateOf<String?>(null) }

    // 3-slot INFINITE circular wallpaper pager — initialized directly to persisted activeSlotIndex!
    val pagerState = rememberPagerState(
        initialPage = INFINITE_PAGER_BASE + settings.activeSlotIndex.coerceIn(0, 2),
        pageCount = { INFINITE_PAGER_COUNT }
    )
    var lastPersistedSlot by remember { mutableIntStateOf(settings.activeSlotIndex.coerceIn(0, 2)) }

    // Sync external changes (e.g. user changed slot #3 inside KLock app) via shortest circular delta
    LaunchedEffect(settings.activeSlotIndex) {
        val target = settings.activeSlotIndex.coerceIn(0, 2)
        if (target != lastPersistedSlot) {
            lastPersistedSlot = target
            val currentSlot = pageToSlot(pagerState.currentPage)
            if (currentSlot != target) {
                val delta = ((target - currentSlot + 4) % 3) - 1
                pagerState.scrollToPage(pagerState.currentPage + delta)
            }
        }
    }

    // Persist only genuine user swipes on lock screen
    LaunchedEffect(pagerState) {
        snapshotFlow { pageToSlot(pagerState.settledPage) }
            .distinctUntilChanged()
            .drop(1)
            .collect { settledSlot ->
                if (settledSlot != lastPersistedSlot) {
                    lastPersistedSlot = settledSlot
                    settingsRepo.setActiveSlotIndex(settledSlot)
                }
            }
    }

    // Dynamic color bleed + ultra-lightweight pre-blurred bitmap from RAM cache (zero GPU blur lag!)
    val activeSlot = pageToSlot(pagerState.currentPage)
    val preset = BuiltInWallpapers[activeSlot % BuiltInWallpapers.size]
    val activeUri = settings.slotUri(activeSlot)
    var bleedData by remember(activeSlot, activeUri) {
        mutableStateOf(
            activeUri?.let { KLockRuntimeCache.getCachedBleed(it) }
                ?: WallpaperBleedData(preset.bleedDeep, preset.bleedPrimary, preset.bleedHighlight, null)
        )
    }
    LaunchedEffect(settings.lockScreenTheme, activeSlot, activeUri) {
        if (settings.lockScreenTheme == LockScreenTheme.STACKED_DECK) return@LaunchedEffect
        val fallback = WallpaperBleedData(preset.bleedDeep, preset.bleedPrimary, preset.bleedHighlight, null)
        bleedData = if (activeUri.isNullOrBlank()) {
            fallback
        } else {
            KLockRuntimeCache.getOrComputeBleed(context, activeUri) ?: fallback
        }
    }

    // Wake slide-down entrance animation (skips animation in Stacked Deck, when wakeAnimationEnabled is OFF, or pre-staged with token 0)
    val shouldAnimateInitial = settings.lockScreenTheme != LockScreenTheme.STACKED_DECK &&
        settings.wakeAnimationEnabled && wakeToken != 0L
    val topSlideProgress = remember { Animatable(if (shouldAnimateInitial) 0f else 1f) }
    val calRiseProgress = remember { Animatable(if (shouldAnimateInitial) 0f else 1f) }
    LaunchedEffect(wakeToken, settings.wakeAnimationEnabled, settings.lockScreenTheme) {
        if (settings.lockScreenTheme == LockScreenTheme.STACKED_DECK || !settings.wakeAnimationEnabled || wakeToken == 0L) {
            topSlideProgress.snapTo(1f)
            calRiseProgress.snapTo(1f)
            return@LaunchedEffect
        }
        topSlideProgress.snapTo(0f)
        calRiseProgress.snapTo(0f)
        launch {
            topSlideProgress.animateTo(
                1f,
                tween(settings.wakeAnimDurationMs, easing = CubicBezierEasing(0.16f, 0.92f, 0.26f, 1f))
            )
        }
        launch {
            delay(110)
            calRiseProgress.animateTo(
                1f,
                tween((settings.wakeAnimDurationMs * 0.8f).roundToInt(), easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }
    }

    // Live clock ticker
    LaunchedEffect(Unit) {
        while (true) {
            nowTime = LocalTime.now()
            delay(1000L)
        }
    }

    // Live battery BroadcastReceiver
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                battery = DeviceInfoHelper.batteryFromIntent(intent)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    // Refresh weather when city changes
    suspend fun refreshWeather(cityKey: String) {
        val (lat, lon, name) = DeviceInfoHelper.getLastKnownCoordinates(context, cityKey)
        val noaa = DeviceInfoHelper.computeNoaaSunTimes(lat, lon, today)
        val live = DeviceInfoHelper.fetchVietnamWeather(lat, lon, name)
        if (live != null) {
            weather = live
            KLockRuntimeCache.weather = live
            settingsRepo.updateCachedWeather(live.tempC, live.highC, live.lowC, live.label)
        } else {
            weather = weather.copy(locationName = name, sunTimes = noaa, isLive = false)
        }
    }
    LaunchedEffect(settings.cityKey, refreshToken) {
        refreshWeather(settings.cityKey)
    }

    suspend fun reloadCalendarNow() {
        val fresh = withContext(Dispatchers.IO) {
            calendarRepo.getEventsForMonth(currentMonth, settings.disabledCalendarIds)
        }
        eventsMap = fresh
        KLockRuntimeCache.eventsMonth = currentMonth
        KLockRuntimeCache.eventsMap = fresh
    }

    // Real-time Google Calendar sync via unique incrementing Long pulse + refreshToken
    val calendarPulse by calendarRepo.observeCalendarChanges().collectAsState(initial = 0L)
    LaunchedEffect(calendarPulse, refreshToken, settings.disabledCalendarIds, currentMonth) {
        reloadCalendarNow()
    }

    // Manual Cloud Force-Sync handler for events added on PC / other phones
    fun triggerManualCloudSync() {
        if (isSyncingCalendar) return
        scope.launch {
            isSyncingCalendar = true
            syncStatusBadge = "Đang đồng bộ..."
            withContext(Dispatchers.IO) { calendarRepo.requestCloudSync() }
            reloadCalendarNow()
            delay(1800L)
            reloadCalendarNow()
            delay(2200L)
            reloadCalendarNow()
            isSyncingCalendar = false
            syncStatusBadge = "Đã cập nhật ✓"
            delay(1800L)
            syncStatusBadge = null
        }
    }

    val spinTransition = rememberInfiniteTransition(label = "syncSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "syncAngle"
    )

    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val todayEvents = eventsMap[today].orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        if (settings.lockScreenTheme == LockScreenTheme.STACKED_DECK) {
            StackedDeckLockTheme(
                settings = settings,
                wakeToken = wakeToken,
                refreshToken = refreshToken,
                today = today,
                currentMonth = currentMonth,
                nowTime = nowTime,
                weather = weather,
                battery = battery,
                eventsMap = eventsMap,
                isSyncingCalendar = isSyncingCalendar,
                syncStatusBadge = syncStatusBadge,
                spinAngle = spinAngle,
                onSyncCalendar = { triggerManualCloudSync() },
                onSelectDay = {
                    activeWidgetSheet = null
                    selectedDay = it
                },
                onOpenWeather = {
                    selectedDay = null
                    activeWidgetSheet = LockWidgetSheet.WEATHER
                },
                onOpenBattery = {
                    selectedDay = null
                    activeWidgetSheet = LockWidgetSheet.BATTERY
                },
                onFingerprintHandoff = onFingerprintHandoff
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(bleedData.deep, bleedData.primary, bleedData.highlight)
                        )
                    )
            ) {
                // Ultra-lightweight pre-blurred RAM bitmap for soft wallpaper color bleed (0ms GPU blur cost!)
                bleedData.preBlurredBg?.let { preBlurred ->
                    Image(
                        bitmap = preBlurred,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Medium,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.50f)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.14f)
                                )
                            )
                        )
                )

                // Main vertical layout — starts strictly BELOW system status bar (zero overlap!)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = statusBarPadding + 6.dp)
                ) {
                    // TOP SWIPEABLE WALLPAPER CARD (Zero extra labels!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(settings.topSplitRatio.coerceIn(0.30f, 0.44f))
                            .padding(horizontal = 10.dp)
                            .graphicsLayer {
                                val p = topSlideProgress.value
                                translationY = -280f * (1f - p)
                                alpha = 0.35f + 0.65f * p
                            }
                            .clip(RoundedCornerShape(28.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(28.dp))
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val slot = pageToSlot(page)
                            val slotUri = settings.slotUri(slot)
                            val pPreset = BuiltInWallpapers[slot % BuiltInWallpapers.size]
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (!slotUri.isNullOrBlank()) {
                                    var cachedBitmap by remember(slotUri) {
                                        mutableStateOf(KLockRuntimeCache.getCachedWallpaper(slotUri))
                                    }
                                    LaunchedEffect(slotUri) {
                                        if (cachedBitmap == null) {
                                            cachedBitmap = KLockRuntimeCache.getOrDecodeWallpaper(context, slotUri)
                                        }
                                    }
                                    val bmp = cachedBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AsyncImage(
                                            model = Uri.parse(slotUri),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                } else {
                                    Box(modifier = Modifier.fillMaxSize().background(pPreset.brush()))
                                }
                            }
                        }

                        // Soft readability scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.18f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.48f)
                                        )
                                    )
                                )
                        )

                        // Date + Plump Clock + 3 LIVE Interactive Widgets
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val weekday = VietnameseLunarCalendar.vietnameseWeekday(today.dayOfWeek.value)
                            Text(
                                text = "$weekday, ${today.dayOfMonth} Th${today.monthValue}",
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = NunitoRoundedFamily,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        activeWidgetSheet = null
                                        selectedDay = today
                                    }
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            )

                            val clockText = "${nowTime.hour}:${String.format("%02d", nowTime.minute)}"
                            Text(
                                text = clockText,
                                color = Color.White,
                                fontSize = if (settings.topSplitRatio <= 0.33f) 56.sp else 64.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = NunitoRoundedFamily,
                                letterSpacing = (-1.5).sp,
                                lineHeight = 64.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        selectedDay = null
                                        activeWidgetSheet = LockWidgetSheet.CLOCK
                                    }
                                    .padding(horizontal = 10.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // 3 FUNCTIONAL MINI WIDGETS
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Live Weather button
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedDay = null
                                            activeWidgetSheet = LockWidgetSheet.WEATHER
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = weatherVector(weather.code, weather.isDay),
                                        contentDescription = "Thời tiết",
                                        tint = if (weather.code <= 2 && weather.isDay) Color(0xFFFDE68A) else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "${weather.tempC}° ${weather.label}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "C:${weather.highC}° T:${weather.lowC}°",
                                            color = Color.White.copy(alpha = 0.80f),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                    }
                                }

                                // 2. Live Battery Ring button
                                val ringColor = when {
                                    battery.isCharging -> Color(0xFF6EE7B7)
                                    battery.level <= 20 -> Color(0xFFFB7185)
                                    else -> Color.White
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f))
                                        .border(1.dp, Color.White.copy(alpha = 0.48f), CircleShape)
                                        .clickable {
                                            selectedDay = null
                                            activeWidgetSheet = LockWidgetSheet.BATTERY
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                                        drawArc(
                                            color = Color.White.copy(alpha = 0.22f),
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = ringColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f * (battery.level / 100f),
                                            useCenter = false,
                                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (battery.isCharging) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bolt,
                                                    contentDescription = null,
                                                    tint = Color(0xFF6EE7B7),
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            }
                                            Text(
                                                text = "${battery.level}",
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = NunitoRoundedFamily,
                                                lineHeight = 12.sp
                                            )
                                        }
                                        Text(
                                            text = if (battery.isCharging) "SẠC" else "PIN",
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 6.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily,
                                            lineHeight = 7.sp
                                        )
                                    }
                                }

                                // 3. Live Sunset / Sunrise button
                                val nowMin = nowTime.hour * 60 + nowTime.minute
                                val isBeforeSunset = nowMin in weather.sunTimes.sunriseMin until weather.sunTimes.sunsetMin
                                val sunText = if (isBeforeSunset) weather.sunTimes.sunsetStr else weather.sunTimes.sunriseStr
                                val sunLabel = if (isBeforeSunset) "LẶN" else "MỌC"
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f))
                                        .border(1.dp, Color.White.copy(alpha = 0.48f), CircleShape)
                                        .clickable {
                                            selectedDay = null
                                            activeWidgetSheet = LockWidgetSheet.SUN
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Rounded.WbTwilight,
                                            contentDescription = sunLabel,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = sunText,
                                            color = Color.White,
                                            fontSize = 9.8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NunitoRoundedFamily,
                                            lineHeight = 11.sp
                                        )
                                        Text(
                                            text = sunLabel,
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 6.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily,
                                            lineHeight = 7.sp
                                        )
                                    }
                                }
                            }
                        }

                        // 3 Interactive Swipe Dots
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) { idx ->
                                val active = idx == activeSlot
                                Box(
                                    modifier = Modifier
                                        .height(5.dp)
                                        .width(if (active) 20.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.42f))
                                        .clickable {
                                            val delta = ((idx - activeSlot + 4) % 3) - 1
                                            if (delta != 0) {
                                                scope.launch {
                                                    pagerState.animateScrollToPage(pagerState.currentPage + delta)
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // PINTEREST STACKED MILKY-FROSTED GLASS CALENDAR CARD (NON-OVERLAPPING LIP!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight((1f - settings.topSplitRatio.coerceIn(0.30f, 0.44f)).coerceAtLeast(0.45f))
                            .padding(horizontal = 10.dp)
                            .graphicsLayer {
                                val p = calRiseProgress.value
                                translationY = 42f * (1f - p)
                                alpha = p
                            }
                    ) {
                        // Clean difference-clipped Pinterest lip — ZERO seam bleeding behind translucent card!
                        StackedGlassLip(
                            mainCardCornerRadius = 27.dp,
                            lipOffset = 7.dp,
                            horizontalInset = 18.dp,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Main milky glass calendar card
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 7.dp)
                                .clip(RoundedCornerShape(27.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.76f),
                                            Color(0xFFF3F8F6).copy(alpha = 0.62f),
                                            Color(0xFFEBF2EF).copy(alpha = 0.52f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.68f), RoundedCornerShape(27.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            // Header pill row
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tháng ${currentMonth.monthValue}, ${currentMonth.year}",
                                    color = CoolPalette.InkPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NunitoRoundedFamily,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.85f))
                                        .border(1.dp, Color.White, CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.78f))
                                            .border(1.dp, Color.White.copy(alpha = 0.94f), CircleShape)
                                            .clickable { triggerManualCloudSync() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Cập nhật Google Calendar ngay",
                                            tint = if (isSyncingCalendar) CoolPalette.Cobalt else Color(0xFF2B3834),
                                            modifier = Modifier
                                                .size(14.dp)
                                                .graphicsLayer {
                                                    rotationZ = if (isSyncingCalendar) spinAngle else 0f
                                                }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.72f))
                                            .border(1.dp, Color.White.copy(alpha = 0.90f), CircleShape)
                                            .clickable {
                                                activeWidgetSheet = null
                                                selectedDay = today
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSyncingCalendar) CoolPalette.Cobalt else CoolPalette.SyncGreen)
                                        )
                                        Text(
                                            text = syncStatusBadge ?: if (todayEvents.isNotEmpty()) "${todayEvents.size} lịch hôm nay" else "Google Calendar",
                                            color = Color(0xFF2B3834),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                    }
                                }
                            }

                            // Weekday row
                            val weekDays = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                                weekDays.forEachIndexed { idx, label ->
                                    Text(
                                        text = label,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = NunitoRoundedFamily,
                                        color = if (idx == 6) CoolPalette.SundayRed else Color(0xFF4F5F5A)
                                    )
                                }
                            }

                            // Borderless Month Grid
                            val cells = remember(currentMonth) { buildMonthCells(currentMonth) }
                            val rows = cells.chunked(7)
                            val maxChips = if (settings.fodHeightDp >= 148 || settings.topSplitRatio >= 0.40f) 1 else 2

                            Column(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                rows.forEach { week ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        week.forEachIndexed { colIdx, date ->
                                            val inMonth = date.monthValue == currentMonth.monthValue
                                            val isToday = date == today
                                            val isSun = colIdx == 6
                                            val evs = if (inMonth) eventsMap[date].orEmpty() else emptyList()
                                            val visible = evs.take(maxChips)
                                            val overflow = evs.size - visible.size

                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .alpha(if (inMonth) 1f else 0.28f)
                                                    .clickable(enabled = inMonth) {
                                                        activeWidgetSheet = null
                                                        selectedDay = date
                                                    }
                                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(1.5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 21.dp, height = 19.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isToday) Color.White else Color.Transparent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${date.dayOfMonth}",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                                                        fontFamily = NunitoRoundedFamily,
                                                        color = when {
                                                            isToday -> CoolPalette.InkPrimary
                                                            isSun -> CoolPalette.SundayRed
                                                            else -> Color(0xFF16201D)
                                                        }
                                                    )
                                                }
                                                visible.forEach { ev ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(CircleShape)
                                                            .background(Color.White.copy(alpha = 0.72f))
                                                            .border(0.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                                                            .padding(horizontal = 3.dp, vertical = 1.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(ev.color))
                                                        )
                                                        Text(
                                                            text = ev.title,
                                                            fontSize = 7.sp,
                                                            lineHeight = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = NunitoRoundedFamily,
                                                            color = Color(0xFF1D2824),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Clip
                                                        )
                                                    }
                                                }
                                                if (overflow > 0) {
                                                    Text(
                                                        text = "+$overflow",
                                                        fontSize = 7.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF455650)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // CLEAN FOD CLEARANCE ZONE — NO fingerprint icon, NO text!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(settings.fodHeightDp.dp)
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitFirstDown(requireUnconsumed = false)
                                        onFingerprintHandoff()
                                    }
                                }
                            }
                    )
                }
            }
        }

        // ==================== PINTEREST GLASS DAY DETAIL POPUP (NO 06:00-24:00 BAR!) ====================
        AnimatedVisibility(
            visible = selectedDay != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 3 }),
            modifier = Modifier.fillMaxSize()
        ) {
            val day = selectedDay ?: today
            val lunar = remember(day) { VietnameseLunarCalendar.convertSolarToLunar(day) }
            val cc = remember(lunar) { VietnameseLunarCalendar.getCanChi(lunar) }
            val holiday = remember(day, lunar) { VietnameseLunarCalendar.getVietnamHoliday(day, lunar) }
            val dayEvents = eventsMap[day].orEmpty()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable { selectedDay = null }
                    .padding(10.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    StackedGlassLip(
                        mainCardCornerRadius = 30.dp,
                        lipOffset = 7.dp,
                        horizontalInset = 18.dp,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 7.dp)
                            .heightIn(max = 520.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.88f),
                                        Color(0xFFF1F7F4).copy(alpha = 0.78f)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.82f), RoundedCornerShape(30.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${lunar.day}/${lunar.month}${if (lunar.isLeap) " Nhuận" else ""} Âm lịch · Năm ${cc.year}",
                                color = Color(0xFF23312D),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NunitoRoundedFamily,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.88f))
                                    .border(1.dp, Color.White, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.88f))
                                    .clickable { selectedDay = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = CoolPalette.InkPrimary, modifier = Modifier.size(16.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${VietnameseLunarCalendar.vietnameseWeekday(day.dayOfWeek.value)}, ${day.dayOfMonth} Tháng ${day.monthValue}",
                                    color = Color(0xFF141E1B),
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NunitoRoundedFamily
                                )
                                Text(
                                    text = if (dayEvents.isNotEmpty()) {
                                        "Ngày ${cc.day} · ${dayEvents.size} lịch hẹn Google Calendar"
                                    } else {
                                        "Ngày ${cc.day} · Chưa có lịch hẹn"
                                    },
                                    color = CoolPalette.InkSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = NunitoRoundedFamily
                                )
                            }
                            if (holiday != null) {
                                Text(
                                    text = holiday,
                                    color = Color(0xFFBE123C),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NunitoRoundedFamily,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(CoolPalette.HolidayBg)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Pinterest "Streak"-style 7-Day Circle Selector
                        val startD = (day.dayOfMonth - 3).coerceIn(1, (currentMonth.lengthOfMonth() - 6).coerceAtLeast(1))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.48f))
                                .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            (0..6).forEach { offset ->
                                val d = currentMonth.atDay((startD + offset).coerceAtMost(currentMonth.lengthOfMonth()))
                                val active = d == day
                                val hasEv = eventsMap[d].orEmpty().isNotEmpty()
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedDay = d },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(29.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    active -> Color.White
                                                    hasEv -> Color.White.copy(alpha = 0.58f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = when {
                                                    active -> Color.White
                                                    hasEv -> Color.White.copy(alpha = 0.85f)
                                                    else -> Color(0xFF5B6C66).copy(alpha = 0.45f)
                                                },
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${d.dayOfMonth}",
                                            fontSize = 11.sp,
                                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily,
                                            color = if (active) Color(0xFF151F1C) else Color(0xFF3E4E48)
                                        )
                                    }
                                    Text(
                                        text = if (d == today) "Nay" else shortWeekday(d.dayOfWeek.value),
                                        fontSize = 9.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = NunitoRoundedFamily,
                                        color = if (active) Color(0xFF141E1B) else Color(0xFF556660)
                                    )
                                }
                            }
                        }

                        if (dayEvents.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.White.copy(alpha = 0.62f))
                                    .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                                    .padding(vertical = 22.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "\"Trong tĩnh lặng, tâm trí sáng rõ.\"",
                                    color = CoolPalette.InkPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NunitoRoundedFamily
                                )
                                Text(
                                    text = "Hôm nay không có lịch hẹn Google Calendar nào.",
                                    color = CoolPalette.InkSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = NunitoRoundedFamily
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 4.dp)
                            ) {
                                items(dayEvents, key = { "${it.eventId}_${it.startMillis}" }) { ev ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color.White.copy(alpha = 0.76f))
                                            .border(1.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(22.dp))
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 5.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(ev.color))
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = ev.title,
                                                    color = Color(0xFF151F1C),
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NunitoRoundedFamily,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = ev.formattedTimeRange(),
                                                    color = Color(0xFF2F3E39),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NunitoRoundedFamily,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(Color.White)
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = ev.calendarName,
                                                    color = Color(0xFF51625C),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = NunitoRoundedFamily
                                                )
                                                if (ev.location.isNotBlank()) {
                                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color(0xFF51625C), modifier = Modifier.size(11.dp))
                                                    Text(
                                                        text = ev.location,
                                                        color = Color(0xFF51625C),
                                                        fontSize = 10.5.sp,
                                                        fontFamily = NunitoRoundedFamily,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (ev.description.isNotBlank()) {
                                                Text(
                                                    text = ev.description,
                                                    color = Color(0xFF5F706A),
                                                    fontSize = 11.sp,
                                                    fontFamily = NunitoRoundedFamily,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==================== LIVE WIDGET INTERACTIVE GLASS SHEET ====================
        AnimatedVisibility(
            visible = activeWidgetSheet != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 3 }),
            modifier = Modifier.fillMaxSize()
        ) {
            val sheet = activeWidgetSheet ?: LockWidgetSheet.WEATHER
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable { activeWidgetSheet = null }
                    .padding(10.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    StackedGlassLip(
                        mainCardCornerRadius = 30.dp,
                        lipOffset = 7.dp,
                        horizontalInset = 18.dp,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 7.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.90f),
                                        Color(0xFFF1F7F4).copy(alpha = 0.80f)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(30.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val title = when (sheet) {
                                LockWidgetSheet.WEATHER -> "${weather.locationName} · ${if (weather.isLive) "Trực tiếp" else "Bộ nhớ đệm"}"
                                LockWidgetSheet.BATTERY -> "Trạng thái Pin trực tiếp"
                                LockWidgetSheet.SUN -> "Chu kỳ Mặt trời · ${weather.locationName}"
                                LockWidgetSheet.CLOCK -> "Đồng hồ & Báo thức"
                            }
                            Text(
                                text = title,
                                color = Color(0xFF23312D),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NunitoRoundedFamily,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.90f))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.90f))
                                    .clickable { activeWidgetSheet = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = CoolPalette.InkPrimary, modifier = Modifier.size(16.dp))
                            }
                        }

                        when (sheet) {
                            LockWidgetSheet.WEATHER -> WeatherSheetContent(
                                weather = weather,
                                activeCityKey = settings.cityKey,
                                onRefresh = { scope.launch { refreshWeather(settings.cityKey) } },
                                onSelectCity = { key -> scope.launch { settingsRepo.setCityKey(key) } }
                            )
                            LockWidgetSheet.BATTERY -> BatterySheetContent(
                                battery = battery,
                                onOpenSystemBattery = {
                                    onDismissForAction()
                                    tryOpenIntent(context, Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
                                }
                            )
                            LockWidgetSheet.SUN -> SunSheetContent(
                                sun = weather.sunTimes,
                                nowTime = nowTime
                            )
                            LockWidgetSheet.CLOCK -> ClockSheetContent(
                                nowTime = nowTime,
                                onOpenAlarms = {
                                    onDismissForAction()
                                    tryOpenIntent(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draws the Pinterest stacked translucent glass lip peeking cleanly ABOVE the main card,
 * subtracting the main card's rounded-rect area via ClipOp.Difference so ZERO pixels
 * overlap or bleed through the semi-transparent header of the main card!
 */
@Composable
private fun StackedGlassLip(
    mainCardCornerRadius: Dp,
    lipOffset: Dp,
    horizontalInset: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val topY = lipOffset.toPx()
        val mainRadius = mainCardCornerRadius.toPx()
        val inset = horizontalInset.toPx()
        val lipRadius = 22.dp.toPx()
        val strokePx = 1.dp.toPx()

        val mainCardPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, topY, size.width, size.height),
                    cornerRadius = CornerRadius(mainRadius, mainRadius)
                )
            )
        }

        clipPath(path = mainCardPath, clipOp = ClipOp.Difference) {
            val lipRect = Rect(
                left = inset,
                top = strokePx / 2f,
                right = (size.width - inset).coerceAtLeast(inset + 1f),
                bottom = (topY + mainRadius + 8.dp.toPx()).coerceAtMost(size.height)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(lipRect.left, lipRect.top),
                size = Size(lipRect.width, lipRect.height),
                cornerRadius = CornerRadius(lipRadius, lipRadius)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.56f),
                topLeft = Offset(lipRect.left, lipRect.top),
                size = Size(lipRect.width, lipRect.height),
                cornerRadius = CornerRadius(lipRadius, lipRadius),
                style = Stroke(width = strokePx)
            )
        }
    }
}

@Composable
private fun WeatherSheetContent(
    weather: WeatherSnapshot,
    activeCityKey: String,
    onRefresh: () -> Unit,
    onSelectCity: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("${weather.tempC}°C", fontSize = 36.sp, fontWeight = FontWeight.Black, color = Color(0xFF141E1B), fontFamily = NunitoRoundedFamily)
                Text("${weather.label} · Cảm giác ${weather.feelsLikeC}°", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2F403A), fontFamily = NunitoRoundedFamily)
                Text("Cao nhất ${weather.highC}° · Thấp nhất ${weather.lowC}°", fontSize = 11.sp, color = Color(0xFF556660), fontFamily = NunitoRoundedFamily)
            }
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E312A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(weatherVector(weather.code, weather.isDay), contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(32.dp))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniGlassMetric("Độ ẩm", "${weather.humidity}%", Modifier.weight(1f))
            MiniGlassMetric("Gió", "${weather.windKmh} km/h", Modifier.weight(1f))
            MiniGlassMetric("UV", String.format("%.1f", weather.uvIndex), Modifier.weight(1f))
        }
        if (weather.hourly.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Dự báo theo giờ", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475852), fontFamily = NunitoRoundedFamily)
                Row(
                    modifier = Modifier.clickable { onRefresh() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(13.dp))
                    Text("Làm mới", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8), fontFamily = NunitoRoundedFamily)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                weather.hourly.take(6).forEach { h ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.65f))
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(h.hourLabel, fontSize = 9.sp, color = Color(0xFF52635D), fontFamily = NunitoRoundedFamily)
                        Icon(weatherVector(h.code, true), contentDescription = null, tint = Color(0xFF23312D), modifier = Modifier.size(14.dp))
                        Text("${h.tempC}°", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF16201D), fontFamily = NunitoRoundedFamily)
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DeviceInfoHelper.CITIES.forEach { city ->
                val selected = city.key == activeCityKey
                Text(
                    text = city.label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    color = if (selected) Color.White else Color(0xFF23312D),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) Color(0xFF17211E) else Color.White.copy(alpha = 0.80f))
                        .clickable { onSelectCity(city.key) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Text(
                text = "GPS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoRoundedFamily,
                color = if (activeCityKey == "gps") Color.White else Color(0xFF23312D),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (activeCityKey == "gps") Color(0xFF17211E) else Color.White.copy(alpha = 0.80f))
                    .clickable { onSelectCity("gps") }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun BatterySheetContent(
    battery: BatterySnapshot,
    onOpenSystemBattery: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.72f))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("${battery.level}%", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color(0xFF141E1B), fontFamily = NunitoRoundedFamily)
                Text(
                    text = if (battery.isCharging) "Đang sạc pin" else if (battery.level <= 20) "Pin yếu — nên cắm sạc" else "Đang dùng pin",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (battery.isCharging) Color(0xFF047857) else Color(0xFF4B5C56),
                    fontFamily = NunitoRoundedFamily
                )
            }
            Icon(
                imageVector = Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint = if (battery.isCharging) Color(0xFF10B981) else Color(0xFF17211E),
                modifier = Modifier.size(44.dp)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniGlassMetric("Nhiệt độ", String.format("%.1f°C", battery.tempC), Modifier.weight(1f))
            MiniGlassMetric("Điện áp", String.format("%.2fV", battery.voltageV), Modifier.weight(1f))
            MiniGlassMetric("Trạng thái", if (battery.isCharging) "Sạc" else "Tốt", Modifier.weight(1f))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Color(0xFF17211E))
                .clickable { onOpenSystemBattery() }
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Mở Cài đặt Pin hệ thống", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
        }
    }
}

@Composable
private fun SunSheetContent(sun: SunTimesInfo, nowTime: LocalTime) {
    val nowMin = nowTime.hour * 60 + nowTime.minute
    val totalDay = (sun.sunsetMin - sun.sunriseMin).coerceAtLeast(1)
    val progress = ((nowMin - sun.sunriseMin).toFloat() / totalDay).coerceIn(0f, 1f)
    val isDay = nowMin in sun.sunriseMin until sun.sunsetMin

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.72f))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isDay) "Hoàng hôn ${sun.sunsetStr}" else "Bình minh ${sun.sunriseStr}",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF141E1B),
                    fontFamily = NunitoRoundedFamily
                )
                Text(
                    text = sun.dayDurationText(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF92400E),
                    fontFamily = NunitoRoundedFamily,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFFEF3C7))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                val w = size.width
                val h = size.height
                val baseY = h - 8f
                val path = Path().apply {
                    moveTo(16f, baseY)
                    quadraticTo(w / 2f, -12f, w - 16f, baseY)
                }
                drawLine(
                    color = Color(0xFF17211E).copy(alpha = 0.2f),
                    start = Offset(0f, baseY),
                    end = Offset(w, baseY),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                )
                drawPath(path, color = Color(0xFFD97706), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                val t = progress
                val sx = (1 - t) * (1 - t) * 16f + 2 * (1 - t) * t * (w / 2f) + t * t * (w - 16f)
                val sy = (1 - t) * (1 - t) * baseY + 2 * (1 - t) * t * (-12f) + t * t * baseY
                drawCircle(color = if (isDay) Color(0xFFF59E0B) else Color(0xFF475569), radius = 11f, center = Offset(sx, sy))
                drawCircle(color = Color.White, radius = 11f, center = Offset(sx, sy), style = Stroke(width = 3f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniGlassMetric("Bình minh", sun.sunriseStr, Modifier.weight(1f))
            MiniGlassMetric("Chính ngọ", sun.noonStr, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniGlassMetric("Giờ vàng", sun.goldenStr, Modifier.weight(1f))
            MiniGlassMetric("Hoàng hôn", sun.sunsetStr, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ClockSheetContent(nowTime: LocalTime, onOpenAlarms: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.72f))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = nowTime.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF141E1B),
                fontFamily = NunitoRoundedFamily
            )
            Text(
                text = "Giờ địa phương · Chạm bên dưới để mở báo thức",
                fontSize = 11.sp,
                color = Color(0xFF52635D),
                fontFamily = NunitoRoundedFamily
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Color(0xFF17211E))
                .clickable { onOpenAlarms() }
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Mở app Đồng hồ & Báo thức", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
        }
    }
}

@Composable
private fun MiniGlassMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.65f))
            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 9.5.sp, color = Color(0xFF5A6B66), fontFamily = NunitoRoundedFamily)
        Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF16201D), fontFamily = NunitoRoundedFamily)
    }
}

internal fun weatherVector(code: Int, isDay: Boolean): ImageVector = when {
    code == 0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    code in listOf(1, 2) -> if (isDay) Icons.Rounded.WbCloudy else Icons.Rounded.NightsStay
    code in listOf(3, 45, 48) -> Icons.Rounded.Cloud
    code in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82) -> Icons.Rounded.WaterDrop
    code >= 95 -> Icons.Rounded.Thunderstorm
    else -> Icons.Outlined.WbSunny
}

private fun shortWeekday(dayOfWeekValue: Int): String = when (dayOfWeekValue) {
    1 -> "T2"
    2 -> "T3"
    3 -> "T4"
    4 -> "T5"
    5 -> "T6"
    6 -> "T7"
    else -> "CN"
}

internal fun buildMonthCells(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val startOffset = (first.dayOfWeek.value - 1).coerceAtLeast(0)
    val list = mutableListOf<LocalDate>()
    var d = first.minusDays(startOffset.toLong())
    val needed = if (startOffset + month.lengthOfMonth() <= 35) 35 else 42
    repeat(needed) {
        list.add(d)
        d = d.plusDays(1)
    }
    return list
}

private fun tryOpenIntent(context: Context, intent: Intent) {
    try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
        } catch (_: Exception) {
        }
    }
}
