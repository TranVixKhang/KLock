package com.xiaomicalendar.lock.ui

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.xiaomicalendar.lock.calendar.CalendarEventItem
import com.xiaomicalendar.lock.calendar.CalendarRepository
import com.xiaomicalendar.lock.calendar.DeviceCalendar
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.AppThemeMode
import com.xiaomicalendar.lock.data.DeviceInfoHelper
import com.xiaomicalendar.lock.data.KLockRuntimeCache
import com.xiaomicalendar.lock.data.LockScreenTheme
import com.xiaomicalendar.lock.data.SettingsRepository
import com.xiaomicalendar.lock.iuh.IuhPortalActivity
import com.xiaomicalendar.lock.lockscreen.LockScreenService
import com.xiaomicalendar.lock.lockscreen.XiaomiHyperOsHelper
import com.xiaomicalendar.lock.lunar.VietnameseLunarCalendar
import com.xiaomicalendar.lock.ui.theme.AuroraTokens
import com.xiaomicalendar.lock.ui.theme.BuiltInWallpapers
import com.xiaomicalendar.lock.ui.theme.CoolPalette
import com.xiaomicalendar.lock.ui.theme.LocalAuroraTokens
import com.xiaomicalendar.lock.ui.theme.NunitoRoundedFamily
import com.xiaomicalendar.lock.widget.LunarCalendarWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

private enum class AuroraTab(val label: String, val header: String, val icon: ImageVector) {
    HOME("Hôm nay", "KLock Hôm Nay", Icons.Rounded.NightsStay),
    CALENDAR("Lịch", "Lịch & Đồng Bộ", Icons.Rounded.CalendarMonth),
    WALLPAPER("Hình nền", "Hình Nền & Hiệu Ứng", Icons.Rounded.Image),
    SYSTEM("Hệ thống", "Cài Đặt Hệ Thống", Icons.Rounded.Tune)
}

private enum class CalendarViewMode { MONTH, YEAR }

@Composable
fun MainAppScreen(
    settingsRepository: SettingsRepository,
    settings: AppSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalAuroraTokens.current
    val calendarRepo = remember { CalendarRepository(context) }

    var activeTab by remember { mutableStateOf(AuroraTab.HOME) }
    val today = remember { LocalDate.now() }
    var calViewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var activeMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var activeYear by remember { mutableIntStateOf(today.year) }
    var selectedDay by remember { mutableStateOf(today) }

    var deviceCalendars by remember { mutableStateOf<List<DeviceCalendar>>(emptyList()) }
    var monthEvents by remember { mutableStateOf<Map<LocalDate, List<CalendarEventItem>>>(emptyMap()) }
    var yearEventDots by remember { mutableStateOf<Map<LocalDate, List<Int>>>(emptyMap()) }
    var todayEventCount by remember { mutableIntStateOf(0) }
    var pickingSlot by remember { mutableIntStateOf(0) }
    var localRefreshKey by remember { mutableIntStateOf(0) }

    // Event Editor Dialog state
    var showEventDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventItem?>(null) }

    var hasCalendarPerm by remember { mutableStateOf(calendarRepo.hasCalendarPermission()) }
    var hasWriteCalendarPerm by remember { mutableStateOf(calendarRepo.hasWriteCalendarPermission()) }
    var hasOverlayPerm by remember { mutableStateOf(XiaomiHyperOsHelper.isOverlayPermissionGranted(context)) }
    var hasBatteryOptIgnored by remember { mutableStateOf(XiaomiHyperOsHelper.isBatteryOptimizationIgnored(context)) }
    var hasLocationPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCalendarPerm = calendarRepo.hasCalendarPermission()
                hasWriteCalendarPerm = calendarRepo.hasWriteCalendarPermission()
                hasOverlayPerm = XiaomiHyperOsHelper.isOverlayPermissionGranted(context)
                hasBatteryOptIgnored = XiaomiHyperOsHelper.isBatteryOptimizationIgnored(context)
                hasLocationPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                localRefreshKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCalendarPerm = result[Manifest.permission.READ_CALENDAR] ?: calendarRepo.hasCalendarPermission()
        hasWriteCalendarPerm = result[Manifest.permission.WRITE_CALENDAR] ?: calendarRepo.hasWriteCalendarPermission()
        hasLocationPerm = result[Manifest.permission.ACCESS_COARSE_LOCATION] ?: hasLocationPerm
        localRefreshKey++
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            scope.launch { settingsRepository.setSlotWallpaperUri(pickingSlot, uri.toString()) }
        }
    }

    val baseImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            scope.launch { settingsRepository.setStackedDeckBaseImageUri(uri.toString()) }
        }
    }

    val clockImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            scope.launch { settingsRepository.setStackedDeckClockImageUri(uri.toString()) }
        }
    }

    // Real-time Calendar observer (syncs instantly whenever Google Calendar OR KLock changes!)
    val calPulse by calendarRepo.observeCalendarChanges().collectAsState(initial = 0L)
    var isSyncingCloud by remember { mutableStateOf(false) }

    // Keep RAM cache synced with latest settings & pre-warm all 3 wallpaper bitmaps + bleed
    LaunchedEffect(settings) {
        KLockRuntimeCache.prewarmAllSlots(context, settings)
    }

    // Trigger Google Cloud Calendar sync once when opening KLock app (battery friendly)
    LaunchedEffect(hasCalendarPerm) {
        if (hasCalendarPerm) {
            withContext(Dispatchers.IO) { calendarRepo.requestCloudSync() }
            delay(1800L)
            localRefreshKey++
        }
    }

    fun triggerManualCloudSync() {
        if (isSyncingCloud) return
        if (!hasCalendarPerm) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
            )
            return
        }
        scope.launch {
            isSyncingCloud = true
            Toast.makeText(context, "Đang đồng bộ Google Calendar từ máy chủ...", Toast.LENGTH_SHORT).show()
            withContext(Dispatchers.IO) { calendarRepo.requestCloudSync() }
            localRefreshKey++
            delay(1800L)
            localRefreshKey++
            delay(2200L)
            localRefreshKey++
            isSyncingCloud = false
            Toast.makeText(context, "Đã cập nhật lịch xong ✓", Toast.LENGTH_SHORT).show()
        }
    }

    val spinTransition = rememberInfiniteTransition(label = "appSyncSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "appSyncAngle"
    )

    LaunchedEffect(hasCalendarPerm, calPulse, localRefreshKey, settings.disabledCalendarIds, activeMonth) {
        if (hasCalendarPerm) {
            val loaded = withContext(Dispatchers.IO) {
                val cals = calendarRepo.getDeviceCalendars()
                val mEvs = calendarRepo.getEventsForMonth(activeMonth, settings.disabledCalendarIds)
                val thisMonth = YearMonth.from(today)
                val currentMonthEvents = if (activeMonth == thisMonth) {
                    mEvs
                } else {
                    calendarRepo.getEventsForMonth(thisMonth, settings.disabledCalendarIds)
                }
                KLockRuntimeCache.eventsMonth = thisMonth
                KLockRuntimeCache.eventsMap = currentMonthEvents
                Triple(cals, mEvs, currentMonthEvents[today]?.size ?: 0)
            }
            deviceCalendars = loaded.first
            monthEvents = loaded.second
            todayEventCount = loaded.third
        }
    }

    LaunchedEffect(hasCalendarPerm, calPulse, localRefreshKey, settings.disabledCalendarIds, activeYear, calViewMode) {
        if (hasCalendarPerm && calViewMode == CalendarViewMode.YEAR) {
            yearEventDots = withContext(Dispatchers.IO) {
                calendarRepo.getEventDatesForYear(activeYear, settings.disabledCalendarIds)
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val todayLunar = remember(today) { VietnameseLunarCalendar.convertSolarToLunar(today) }
    val todayCc = remember(todayLunar) { VietnameseLunarCalendar.getCanChi(todayLunar) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to tokens.screenTop,
                    0.28f to tokens.screenMid,
                    0.56f to tokens.screenLow,
                    1.0f to tokens.screenEnd
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarTop + 6.dp)
        ) {
            // Aurora Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = activeTab.header,
                        color = Color(0xFFF6F8FF),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                    Text(
                        text = "${today.dayOfMonth} Tháng ${today.monthValue} · ${VietnameseLunarCalendar.vietnameseWeekday(today.dayOfWeek.value)}",
                        color = Color(0xFFE2EAFC).copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontFamily = NunitoRoundedFamily
                    )
                }
                if (activeTab == AuroraTab.CALENDAR) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                .clickable {
                                    context.startActivity(Intent(context, IuhPortalActivity::class.java))
                                }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = "Cổng IUH", tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("IUH", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                        }
                        Box(
                            modifier = Modifier
                                .size(31.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                .clickable { triggerManualCloudSync() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Đồng bộ Google Calendar ngay",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer {
                                        rotationZ = if (isSyncingCloud) spinAngle else 0f
                                    }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                .clickable {
                                    if (!hasWriteCalendarPerm) {
                                        permissionLauncher.launch(
                                            arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                        )
                                    } else {
                                        editingEvent = null
                                        showEventDialog = true
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Thêm lịch", tint = Color.White, modifier = Modifier.size(15.dp))
                            Text("Thêm", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                        }
                    }
                } else {
                    val readiness = listOf(hasCalendarPerm, hasOverlayPerm, settings.lockScreenEnabled).count { it }
                    Text(
                        text = "Sẵn sàng ${(readiness * 100) / 3}%",
                        color = Color(0xFFF4F7FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NunitoRoundedFamily,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .clickable { activeTab = AuroraTab.SYSTEM }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 4.dp,
                    bottom = 92.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                when (activeTab) {
                    AuroraTab.HOME -> {
                        item {
                            // Aurora Hero Card
                            val activeSlot = settings.activeSlotIndex.coerceIn(0, 2)
                            val activeUri = settings.slotUri(activeSlot)
                            val preset = BuiltInWallpapers[activeSlot % BuiltInWallpapers.size]
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(tokens.cardStrongBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(24.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                ) {
                                    if (!activeUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = Uri.parse(activeUri),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize().background(preset.brush()))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, tokens.heroFadeEnd)
                                                )
                                            )
                                    )
                                }
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "Màn Hình Chờ KLock",
                                            color = tokens.ink,
                                            fontSize = 18.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                        Text(
                                            text = "${todayLunar.day} Tháng ${todayLunar.month} Âm lịch · Năm ${todayCc.year}",
                                            color = tokens.ink2,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                        Text(
                                            text = "$todayEventCount sự kiện hôm nay · Đồng bộ 2 chiều Google Calendar",
                                            color = tokens.muted,
                                            fontSize = 11.sp,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                            .clip(CircleShape)
                                            .background(tokens.btnBg)
                                            .clickable {
                                                LockScreenService.launchLockScreen(
                                                    context = context,
                                                    triggerWakeAnim = settings.wakeAnimationEnabled,
                                                    isPreview = true
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Xem thử màn hình chờ",
                                            color = tokens.btnFg,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { activeTab = AuroraTab.WALLPAPER }
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Bộ 3 ảnh vuốt · Đang dùng Ảnh #${activeSlot + 1}",
                                            color = tokens.ink,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.muted)
                                    }
                                }
                            }
                        }

                        item {
                            // 7-day Rhythm Card (tapping a day opens full calendar on that day)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Nhịp lịch tuần này", color = tokens.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Tháng ${today.monthValue}", color = tokens.muted, fontSize = 11.sp, fontFamily = NunitoRoundedFamily)
                                }
                                val startOfWeek = today.minusDays((today.dayOfWeek.value - 1).toLong())
                                val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    (0..6).forEach { i ->
                                        val d = startOfWeek.plusDays(i.toLong())
                                        val isToday = d == today
                                        val hasEv = monthEvents[d].orEmpty().isNotEmpty()
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    selectedDay = d
                                                    activeMonth = YearMonth.from(d)
                                                    calViewMode = CalendarViewMode.MONTH
                                                    activeTab = AuroraTab.CALENDAR
                                                }
                                                .padding(vertical = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(labels[i], color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isToday) Color(0xFF14254A) else Color.Transparent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${d.dayOfMonth}",
                                                    color = if (isToday) Color.White else tokens.ink,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NunitoRoundedFamily
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (hasEv) CoolPalette.Cobalt else Color.Transparent)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            // 1-Tap Pin Widget to Home Screen Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .clickable { requestPinLunarWidget(context) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Color(0xFF5C87FA), Color(0xFF3E6AE8)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Thêm Widget ra Màn Hình Chính", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Bấm để ghim ngay Widget Lịch Âm Dương VN ra màn chính", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CoolPalette.Cobalt)
                            }
                        }

                        item {
                            // IUH Student Portal (sv.iuh.edu.vn) 16-Week Sync Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .clickable {
                                        if (!hasCalendarPerm || !hasWriteCalendarPerm) {
                                            permissionLauncher.launch(
                                                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                            )
                                        } else {
                                            context.startActivity(Intent(context, IuhPortalActivity::class.java))
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF0D9488)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Cổng Sinh Viên IUH (sv.iuh.edu.vn)", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Lưu phiên web & đồng bộ lịch học/thi 16 tuần vào Google Calendar", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF0D9488))
                            }
                        }

                        item {
                            // Dual Metric Split Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeTab = AuroraTab.CALENDAR },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MoonOrb(lunarDay = todayLunar.day, sizeDp = 24)
                                    Column {
                                        Text("Pha Mặt Trăng", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                        Text("${todayLunar.day} ÂL", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    }
                                }
                                Box(modifier = Modifier.width(1.dp).height(30.dp).background(tokens.line))
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeTab = AuroraTab.WALLPAPER }
                                        .padding(start = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = tokens.ink2, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("Vùng tránh FOD", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                        Text("${settings.fodHeightDp} dp", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    }
                                }
                            }
                        }
                    }

                    // ==================== TAB 2: FULL CALENDAR (MONTH + YEAR + 2-WAY GOOGLE SYNC) ====================
                    AuroraTab.CALENDAR -> {
                        item {
                            // Mode Switcher: Month vs Full Year + Today Jump
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(20.dp))
                                    .padding(5.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    CalendarViewMode.MONTH to "Xem Tháng",
                                    CalendarViewMode.YEAR to "Xem Cả Năm"
                                ).forEach { (mode, label) ->
                                    val selected = calViewMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(if (selected) tokens.tabActiveBg else Color.Transparent)
                                            .clickable {
                                                calViewMode = mode
                                                if (mode == CalendarViewMode.YEAR) activeYear = activeMonth.year
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) tokens.tabActiveFg else tokens.ink,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(tokens.subTile)
                                        .clickable {
                                            selectedDay = today
                                            activeMonth = YearMonth.from(today)
                                            activeYear = today.year
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Hôm nay",
                                        color = CoolPalette.Cobalt,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NunitoRoundedFamily
                                    )
                                }
                            }
                        }

                        if (calViewMode == CalendarViewMode.YEAR) {
                            // FULL 12-MONTH YEAR VIEW
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(tokens.cardStrongBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(24.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SmallNavPill("‹", tokens) { activeYear -= 1 }
                                        val yearCc = VietnameseLunarCalendar.getCanChi(
                                            VietnameseLunarCalendar.convertSolarToLunar(15, 6, activeYear)
                                        ).year
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "Năm $activeYear",
                                                color = tokens.ink,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = NunitoRoundedFamily
                                            )
                                            Text(
                                                text = "Âm lịch $yearCc · Chạm tháng để mở chi tiết",
                                                color = tokens.muted,
                                                fontSize = 10.sp,
                                                fontFamily = NunitoRoundedFamily
                                            )
                                        }
                                        SmallNavPill("›", tokens) { activeYear += 1 }
                                    }

                                    // 4 rows x 3 columns = 12 months
                                    (0..3).forEach { rowIdx ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            (1..3).forEach { colIdx ->
                                                val m = rowIdx * 3 + colIdx
                                                val ym = YearMonth.of(activeYear, m)
                                                MiniYearMonthCard(
                                                    yearMonth = ym,
                                                    today = today,
                                                    eventDots = yearEventDots,
                                                    tokens = tokens,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        activeMonth = ym
                                                        selectedDay = if (ym == YearMonth.from(today)) today else ym.atDay(1)
                                                        calViewMode = CalendarViewMode.MONTH
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // FULL MONTH VIEW WITH GOOGLE CALENDAR DOTS + LUNAR DATES
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(tokens.cardStrongBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(24.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            SmallNavPill("«", tokens) { activeMonth = activeMonth.minusYears(1) }
                                            SmallNavPill("‹", tokens) { activeMonth = activeMonth.minusMonths(1) }
                                        }
                                        Text(
                                            text = "Tháng ${activeMonth.monthValue}, ${activeMonth.year}",
                                            color = tokens.ink,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily,
                                            modifier = Modifier.clickable {
                                                activeYear = activeMonth.year
                                                calViewMode = CalendarViewMode.YEAR
                                            }
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            SmallNavPill("›", tokens) { activeMonth = activeMonth.plusMonths(1) }
                                            SmallNavPill("»", tokens) { activeMonth = activeMonth.plusYears(1) }
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { idx, w ->
                                            Text(
                                                text = w,
                                                modifier = Modifier.weight(1f),
                                                textAlign = TextAlign.Center,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (idx == 6) Color(0xFFE11D48) else tokens.muted,
                                                fontFamily = NunitoRoundedFamily
                                            )
                                        }
                                    }
                                    val cells = remember(activeMonth) { buildMonthGrid(activeMonth) }
                                    cells.chunked(7).forEach { week ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            week.forEachIndexed { colIdx, d ->
                                                val inMonth = d.monthValue == activeMonth.monthValue
                                                val lunar = remember(d) { VietnameseLunarCalendar.convertSolarToLunar(d) }
                                                val hol = remember(d, lunar) { VietnameseLunarCalendar.getVietnamHoliday(d, lunar) }
                                                val isSel = d == selectedDay
                                                val isToday = d == today
                                                val isSpec = lunar.day == 1 || lunar.day == 15
                                                val evs = if (inMonth) monthEvents[d].orEmpty() else emptyList()
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            when {
                                                                isSel -> Color(0xFF14254A)
                                                                isToday -> CoolPalette.Cobalt.copy(alpha = 0.16f)
                                                                else -> Color.Transparent
                                                            }
                                                        )
                                                        .alpha(if (inMonth) 1f else 0.28f)
                                                        .clickable {
                                                            selectedDay = d
                                                            activeMonth = YearMonth.from(d)
                                                        }
                                                        .padding(vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                                ) {
                                                    Text(
                                                        text = "${d.dayOfMonth}",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = NunitoRoundedFamily,
                                                        color = when {
                                                            isSel -> Color.White
                                                            hol != null || colIdx == 6 -> Color(0xFFE11D48)
                                                            else -> tokens.ink
                                                        }
                                                    )
                                                    Text(
                                                        text = VietnameseLunarCalendar.formatCompactLunar(lunar),
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFamily = NunitoRoundedFamily,
                                                        color = when {
                                                            isSel -> Color(0xFFBFDBFE)
                                                            isSpec -> Color(0xFFD97706)
                                                            else -> tokens.muted
                                                        }
                                                    )
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                        modifier = Modifier.height(5.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        evs.take(3).forEach { ev ->
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(4.dp)
                                                                    .clip(CircleShape)
                                                                    .background(if (isSel) Color(0xFF93C5FD) else Color(ev.color))
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // SELECTED DAY: LUNAR + GOOGLE CALENDAR EVENTS + ADD/EDIT/DELETE
                            item {
                                val lunar = remember(selectedDay) { VietnameseLunarCalendar.convertSolarToLunar(selectedDay) }
                                val cc = remember(lunar) { VietnameseLunarCalendar.getCanChi(lunar) }
                                val hol = remember(selectedDay, lunar) { VietnameseLunarCalendar.getVietnamHoliday(selectedDay, lunar) }
                                val dayEvents = monthEvents[selectedDay].orEmpty()

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(tokens.cardBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${VietnameseLunarCalendar.vietnameseWeekday(selectedDay.dayOfWeek.value)}, ${selectedDay.dayOfMonth}/${selectedDay.monthValue}/${selectedDay.year}",
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.ink,
                                                fontFamily = NunitoRoundedFamily
                                            )
                                            Text(
                                                text = "Âm lịch ${lunar.day}/${lunar.month}${if (lunar.isLeap) " Nhuận" else ""} · Ngày ${cc.day}",
                                                fontSize = 11.5.sp,
                                                color = tokens.ink2,
                                                fontFamily = NunitoRoundedFamily
                                            )
                                        }
                                        if (hol != null) {
                                            Text(
                                                text = hol,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFE11D48),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color(0x26E11D48))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CanChiTile("Năm", cc.year, tokens, Modifier.weight(1f))
                                        CanChiTile("Tháng", cc.month, tokens, Modifier.weight(1f))
                                        CanChiTile("Ngày", cc.day, tokens, Modifier.weight(1f))
                                    }

                                    // Events Header + Add Button
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sự kiện Google Calendar (${dayEvents.size})",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.ink,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(tokens.btnBg)
                                                .clickable {
                                                    if (!hasWriteCalendarPerm) {
                                                        permissionLauncher.launch(
                                                            arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                                        )
                                                    } else {
                                                        editingEvent = null
                                                        showEventDialog = true
                                                    }
                                                }
                                                .padding(horizontal = 11.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.btnFg, modifier = Modifier.size(13.dp))
                                            Text("Thêm mới", color = tokens.btnFg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                        }
                                    }

                                    if (!hasCalendarPerm) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tokens.subTile)
                                                .clickable {
                                                    permissionLauncher.launch(
                                                        arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                                    )
                                                }
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Cấp quyền Đọc & Ghi Calendar để đồng bộ 2 chiều", color = CoolPalette.Cobalt, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                        }
                                    } else if (dayEvents.isEmpty()) {
                                        Text(
                                            text = "Chưa có sự kiện nào trong ngày này. Bấm \"+ Thêm mới\" để tạo và tự đồng bộ lên Google Calendar.",
                                            color = tokens.muted,
                                            fontSize = 11.sp,
                                            fontFamily = NunitoRoundedFamily,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tokens.subTile)
                                                .padding(12.dp)
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            dayEvents.forEach { ev ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(tokens.subTile)
                                                        .clickable {
                                                            if (!hasWriteCalendarPerm) {
                                                                permissionLauncher.launch(
                                                                    arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                                                )
                                                            } else {
                                                                editingEvent = ev
                                                                showEventDialog = true
                                                            }
                                                        }
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.Top,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .padding(top = 5.dp)
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(ev.color))
                                                    )
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = ev.title,
                                                                color = tokens.ink,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = NunitoRoundedFamily,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Text(
                                                                text = ev.formattedTimeRange(),
                                                                color = CoolPalette.Cobalt,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = NunitoRoundedFamily
                                                            )
                                                        }
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                            Text(ev.calendarName, color = tokens.muted, fontSize = 10.sp, fontFamily = NunitoRoundedFamily)
                                                            if (ev.location.isNotBlank()) {
                                                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = tokens.muted, modifier = Modifier.size(11.dp))
                                                                Text(ev.location, color = tokens.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = NunitoRoundedFamily)
                                                            }
                                                        }
                                                        if (ev.description.isNotBlank()) {
                                                            Text(ev.description, color = tokens.ink2, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, fontFamily = NunitoRoundedFamily)
                                                        }
                                                    }
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Sửa", tint = tokens.muted, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ==================== TAB 3: WALLPAPER, WAKE ANIMATION TOGGLE & FOD ====================
                    AuroraTab.WALLPAPER -> {
                        item {
                            LockScreenThemeSelectorCard(
                                selectedTheme = settings.lockScreenTheme,
                                onSelectTheme = { theme ->
                                    scope.launch { settingsRepository.setLockScreenTheme(theme) }
                                }
                            )
                        }

                        if (settings.lockScreenTheme == LockScreenTheme.CLASSIC_GLASS) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(tokens.cardStrongBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(24.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column {
                                        Text("Bộ 3 ảnh nền vuốt trên màn chờ", color = tokens.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                        Text("Vuốt ngang trên ảnh nền để đổi · Ghi nhớ đúng ảnh đang chọn", color = tokens.muted, fontSize = 11.sp, fontFamily = NunitoRoundedFamily)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        repeat(3) { idx ->
                                            val isActive = idx == settings.activeSlotIndex
                                            val slotUri = settings.slotUri(idx)
                                            val preset = BuiltInWallpapers[idx % BuiltInWallpapers.size]
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .border(
                                                        width = if (isActive) 2.dp else 1.dp,
                                                        color = if (isActive) CoolPalette.Cobalt else tokens.cardBorder,
                                                        shape = RoundedCornerShape(16.dp)
                                                    )
                                                    .background(tokens.subTile)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(78.dp)
                                                        .clickable { scope.launch { settingsRepository.setActiveSlotIndex(idx) } }
                                                ) {
                                                    if (!slotUri.isNullOrBlank()) {
                                                        AsyncImage(
                                                            model = Uri.parse(slotUri),
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        Box(modifier = Modifier.fillMaxSize().background(preset.brush()))
                                                    }
                                                    Text(
                                                        text = "#${idx + 1}",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier
                                                            .padding(5.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.45f))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "Chọn ảnh",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tokens.ink,
                                                    textAlign = TextAlign.Center,
                                                    fontFamily = NunitoRoundedFamily,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            pickingSlot = idx
                                                            photoPicker.launch(arrayOf("image/*"))
                                                        }
                                                        .padding(vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                StackedDeckCustomizerSection(
                                    settings = settings,
                                    onApplyPreset = { preset ->
                                        scope.launch { settingsRepository.applyStackedDeckPreset(preset) }
                                    },
                                    onSetLayerColor = { layer, argb ->
                                        scope.launch { settingsRepository.setStackedDeckLayerColor(layer, argb) }
                                    },
                                    onPickBaseImage = {
                                        baseImagePicker.launch(arrayOf("image/*"))
                                    },
                                    onClearBaseImage = {
                                        scope.launch { settingsRepository.setStackedDeckBaseImageUri(null) }
                                    },
                                    onPickClockImage = {
                                        clockImagePicker.launch(arrayOf("image/*"))
                                    },
                                    onClearClockImage = {
                                        scope.launch { settingsRepository.setStackedDeckClockImageUri(null) }
                                    },
                                    onPreviewLockScreen = {
                                        LockScreenService.launchLockScreen(
                                            context = context,
                                            triggerWakeAnim = true,
                                            isPreview = true
                                        )
                                    }
                                )
                            }
                        }

                        // WAKE ANIMATION TOGGLE (User Request #1!)
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Hiệu ứng trượt ảnh khi mở màn hình", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Bật hoặc tắt animation trượt hình nền xuống khi đánh thức máy", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                }
                                Switch(
                                    checked = settings.wakeAnimationEnabled,
                                    onCheckedChange = { enabled ->
                                        scope.launch { settingsRepository.setWakeAnimationEnabled(enabled) }
                                    }
                                )
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Vùng tránh cảm biến vân tay (FOD)", color = tokens.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = NunitoRoundedFamily)
                                    Text("${settings.fodHeightDp} dp", color = CoolPalette.Cobalt, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                }
                                Slider(
                                    value = settings.fodHeightDp.toFloat(),
                                    onValueChange = { valDp ->
                                        scope.launch { settingsRepository.setFodHeightDp(valDp.roundToInt()) }
                                    },
                                    valueRange = 80f..180f,
                                    colors = SliderDefaults.colors(thumbColor = CoolPalette.Cobalt, activeTrackColor = CoolPalette.Cobalt)
                                )
                                if (settings.lockScreenTheme == LockScreenTheme.CLASSIC_GLASS) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Tỷ lệ khung ảnh phía trên", color = tokens.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = NunitoRoundedFamily)
                                        Text("${(settings.topSplitRatio * 100).roundToInt()}%", color = CoolPalette.Cobalt, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    }
                                    Slider(
                                        value = settings.topSplitRatio,
                                        onValueChange = { ratio ->
                                            scope.launch { settingsRepository.setTopSplitRatio(ratio) }
                                        },
                                        valueRange = 0.30f..0.44f,
                                        colors = SliderDefaults.colors(thumbColor = CoolPalette.Cobalt, activeTrackColor = CoolPalette.Cobalt)
                                    )
                                }
                            }
                        }
                    }

                    // ==================== TAB 4: SYSTEM ====================
                    AuroraTab.SYSTEM -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(tokens.cardStrongBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(24.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column {
                                    Text("Giao diện bên trong App KLock", color = tokens.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Chỉ đổi nền Sáng / Tối cho App — giữ nguyên kính mờ màn chờ", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        AppThemeMode.LIGHT to "Sáng",
                                        AppThemeMode.DARK to "Tối",
                                        AppThemeMode.SYSTEM to "Hệ thống"
                                    ).forEach { (mode, label) ->
                                        val selected = settings.appThemeMode == mode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (selected) tokens.tabActiveBg else tokens.subTile)
                                                .clickable { scope.launch { settingsRepository.setAppThemeMode(mode) } }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) tokens.tabActiveFg else tokens.ink,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NunitoRoundedFamily
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Bật màn hình chờ KLock", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Hỗ trợ Android 8.0+ (Xiaomi, Samsung, Pixel, OPPO...)", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                }
                                Switch(
                                    checked = settings.lockScreenEnabled,
                                    onCheckedChange = { enabled ->
                                        scope.launch {
                                            settingsRepository.setLockScreenEnabled(enabled)
                                            if (enabled) LockScreenService.start(context)
                                            else LockScreenService.stop(context)
                                        }
                                    }
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Chế độ nằm sẵn (Mở tức thì)", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Chuẩn bị sẵn lúc tắt máy + Cache RAM để hiện ngay ~0ms trên máy yếu", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                }
                                Switch(
                                    checked = settings.prestageEnabled,
                                    onCheckedChange = { enabled ->
                                        scope.launch { settingsRepository.setPrestageEnabled(enabled) }
                                    }
                                )
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Quyền hệ thống & Xiaomi HyperOS", color = tokens.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                PermissionRow("Đọc & Ghi Google Calendar", hasCalendarPerm && hasWriteCalendarPerm, tokens) {
                                    val perms = buildList {
                                        add(Manifest.permission.READ_CALENDAR)
                                        add(Manifest.permission.WRITE_CALENDAR)
                                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                    permissionLauncher.launch(perms.toTypedArray())
                                }
                                PermissionRow("Vị trí GPS (Thời tiết & Mặt trời)", hasLocationPerm, tokens) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                                }
                                PermissionRow("Hiển thị trên ứng dụng khác", hasOverlayPerm, tokens) {
                                    XiaomiHyperOsHelper.openOverlayPermission(context)
                                }
                                PermissionRow("Bỏ tối ưu pin (Chạy nền ổn định)", hasBatteryOptIgnored, tokens) {
                                    XiaomiHyperOsHelper.openBatteryUnrestricted(context)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SmallActionButton("Quyền HyperOS", tokens, Modifier.weight(1f)) {
                                        XiaomiHyperOsHelper.openXiaomiOtherPermissions(context)
                                    }
                                    SmallActionButton("Tự khởi chạy", tokens, Modifier.weight(1f)) {
                                        XiaomiHyperOsHelper.openXiaomiAutostart(context)
                                    }
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Vị trí Thời tiết & Mặt trời", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (DeviceInfoHelper.CITIES.map { it.key to it.label } + ("gps" to "GPS")).forEach { (key, label) ->
                                        val selected = settings.cityKey == key
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(if (selected) tokens.tabActiveBg else tokens.subTile)
                                                .clickable { scope.launch { settingsRepository.setCityKey(key) } }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) tokens.tabActiveFg else tokens.ink,
                                                fontFamily = NunitoRoundedFamily
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (deviceCalendars.isNotEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(tokens.cardBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Nguồn Google Calendar", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    deviceCalendars.forEach { cal ->
                                        val enabled = cal.id.toString() !in settings.disabledCalendarIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { scope.launch { settingsRepository.toggleCalendarEnabled(cal.id) } }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(cal.color)))
                                                Text(
                                                    text = cal.displayName,
                                                    color = tokens.ink,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontFamily = NunitoRoundedFamily
                                                )
                                            }
                                            Checkbox(
                                                checked = enabled,
                                                onCheckedChange = { scope.launch { settingsRepository.toggleCalendarEnabled(cal.id) } }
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

        // Floating Aurora Frosted Tab Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = navBarBottom + 10.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(tokens.tabBarBg)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(30.dp))
                .padding(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuroraTab.entries.forEach { tab ->
                val isOn = tab == activeTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isOn) tokens.tabActiveBg else Color.Transparent)
                        .clickable { activeTab = tab },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (isOn) tokens.tabActiveFg else tokens.tabIdle,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tab.label,
                        color = if (isOn) tokens.tabActiveFg else tokens.tabIdle,
                        fontSize = 9.5.sp,
                        fontWeight = if (isOn) FontWeight.Bold else FontWeight.SemiBold,
                        fontFamily = NunitoRoundedFamily
                    )
                }
            }
        }
    }

    // ==================== ADD / EDIT GOOGLE CALENDAR EVENT DIALOG ====================
    if (showEventDialog) {
        val writableCals = remember(deviceCalendars) { deviceCalendars.filter { it.isWritable } }
        EventEditorDialog(
            tokens = tokens,
            initialDate = selectedDay,
            existingEvent = editingEvent,
            writableCalendars = writableCals,
            onDismiss = { showEventDialog = false },
            onSave = { calId, title, desc, loc, date, sh, sm, eh, em, allDay ->
                scope.launch(Dispatchers.IO) {
                    val ok = if (editingEvent == null) {
                        calendarRepo.insertEvent(calId, title, desc, loc, date, sh, sm, eh, em, allDay) != null
                    } else {
                        calendarRepo.updateEvent(editingEvent!!.eventId, calId, title, desc, loc, date, sh, sm, eh, em, allDay)
                    }
                    withContext(Dispatchers.Main) {
                        if (ok) {
                            selectedDay = date
                            activeMonth = YearMonth.from(date)
                            localRefreshKey++
                            showEventDialog = false
                            Toast.makeText(context, "Đã đồng bộ lên Google Calendar", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Không thể lưu sự kiện — kiểm tra quyền Ghi Calendar", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            onDelete = { evId ->
                scope.launch(Dispatchers.IO) {
                    val ok = calendarRepo.deleteEvent(evId)
                    withContext(Dispatchers.Main) {
                        if (ok) {
                            localRefreshKey++
                            showEventDialog = false
                            Toast.makeText(context, "Đã xóa khỏi Google Calendar", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Không thể xóa — lịch này chỉ cho xem hoặc chưa có quyền Ghi", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun MiniYearMonthCard(
    yearMonth: YearMonth,
    today: LocalDate,
    eventDots: Map<LocalDate, List<Int>>,
    tokens: AuroraTokens,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cells = remember(yearMonth) { buildMonthGrid(yearMonth) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.subTile)
            .clickable { onClick() }
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "Tháng ${yearMonth.monthValue}",
            color = if (yearMonth == YearMonth.from(today)) CoolPalette.Cobalt else tokens.ink,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = NunitoRoundedFamily
        )
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEachIndexed { colIdx, d ->
                    val inMonth = d.monthValue == yearMonth.monthValue
                    val isToday = d == today
                    val hasEv = inMonth && !eventDots[d].isNullOrEmpty()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (inMonth) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isToday -> CoolPalette.Cobalt
                                            hasEv -> CoolPalette.Cobalt.copy(alpha = 0.22f)
                                            else -> Color.Transparent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${d.dayOfMonth}",
                                    fontSize = 7.sp,
                                    lineHeight = 8.sp,
                                    fontWeight = if (isToday || hasEv) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = when {
                                        isToday -> Color.White
                                        colIdx == 6 -> Color(0xFFE11D48)
                                        else -> tokens.ink
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventEditorDialog(
    tokens: AuroraTokens,
    initialDate: LocalDate,
    existingEvent: CalendarEventItem?,
    writableCalendars: List<DeviceCalendar>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, LocalDate, Int, Int, Int, Int, Boolean) -> Unit,
    onDelete: (Long) -> Unit
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val initStart = existingEvent?.let { Instant.ofEpochMilli(it.startMillis).atZone(zone).toLocalTime() }
    val initEnd = existingEvent?.let { Instant.ofEpochMilli(it.endMillis).atZone(zone).toLocalTime() }

    var title by remember { mutableStateOf(existingEvent?.title ?: "") }
    var location by remember { mutableStateOf(existingEvent?.location ?: "") }
    var description by remember { mutableStateOf(existingEvent?.description ?: "") }
    var date by remember { mutableStateOf(existingEvent?.date ?: initialDate) }
    var allDay by remember { mutableStateOf(existingEvent?.allDay ?: false) }
    var startH by remember { mutableIntStateOf(initStart?.hour ?: 9) }
    var startM by remember { mutableIntStateOf(initStart?.minute ?: 0) }
    var endH by remember { mutableIntStateOf(initEnd?.hour ?: 10) }
    var endM by remember { mutableIntStateOf(initEnd?.minute ?: 0) }
    var selectedCalId by remember {
        mutableStateOf(
            existingEvent?.calendarId ?: writableCalendars.firstOrNull()?.id ?: -1L
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(if (tokens.isDark) Color(0xFF14213D) else Color(0xFFF6F9FF))
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(26.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingEvent == null) "Thêm lịch mới" else "Chỉnh sửa sự kiện",
                    color = tokens.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(tokens.subTile)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = tokens.ink, modifier = Modifier.size(16.dp))
                }
            }

            if (writableCalendars.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    writableCalendars.forEach { cal ->
                        val active = cal.id == selectedCalId
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) tokens.tabActiveBg else tokens.subTile)
                                .clickable { selectedCalId = cal.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(cal.color)))
                            Text(
                                text = cal.displayName,
                                color = if (active) tokens.tabActiveFg else tokens.ink,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NunitoRoundedFamily
                            )
                        }
                    }
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = tokens.ink,
                unfocusedTextColor = tokens.ink,
                focusedBorderColor = CoolPalette.Cobalt,
                unfocusedBorderColor = tokens.line,
                focusedLabelColor = CoolPalette.Cobalt,
                unfocusedLabelColor = tokens.muted
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Tiêu đề sự kiện", fontFamily = NunitoRoundedFamily) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Date Stepper + All-Day switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.subTile)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallNavPill("‹", tokens) { date = date.minusDays(1) }
                    Text(
                        text = "${date.dayOfMonth}/${date.monthValue}/${date.year}",
                        color = tokens.ink,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                    SmallNavPill("›", tokens) { date = date.plusDays(1) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Cả ngày", color = tokens.ink2, fontSize = 11.sp, fontFamily = NunitoRoundedFamily)
                    Switch(checked = allDay, onCheckedChange = { allDay = it })
                }
            }

            if (!allDay) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.subTile)
                            .clickable {
                                TimePickerDialog(context, { _, h, m ->
                                    startH = h; startM = m
                                    if (endH < h || (endH == h && endM <= m)) {
                                        endH = (h + 1).coerceAtMost(23)
                                        endM = m
                                    }
                                }, startH, startM, true).show()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Bắt đầu: ${String.format("%02d:%02d", startH, startM)}",
                            color = tokens.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.subTile)
                            .clickable {
                                TimePickerDialog(context, { _, h, m ->
                                    endH = h; endM = m
                                }, endH, endM, true).show()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Kết thúc: ${String.format("%02d:%02d", endH, endM)}",
                            color = tokens.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily
                        )
                    }
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Địa điểm (tùy chọn)", fontFamily = NunitoRoundedFamily) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Ghi chú (tùy chọn)", fontFamily = NunitoRoundedFamily) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existingEvent != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x22E11D48))
                            .clickable { onDelete(existingEvent.eventId) }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Xóa", tint = Color(0xFFE11D48), modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(tokens.btnBg)
                        .clickable {
                            if (title.isBlank()) {
                                Toast.makeText(context, "Vui lòng nhập tiêu đề sự kiện", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (selectedCalId < 0L) {
                                Toast.makeText(context, "Chưa tìm thấy tài khoản Google Calendar có quyền ghi", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            onSave(selectedCalId, title, description, location, date, startH, startM, endH, endM, allDay)
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (existingEvent == null) "Lưu & Đồng bộ Calendar" else "Cập nhật sự kiện",
                        color = tokens.btnFg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                }
            }
        }
    }
}

private fun requestPinLunarWidget(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    val provider = ComponentName(context, LunarCalendarWidgetProvider::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
        val ok = manager.requestPinAppWidget(provider, null, null)
        if (!ok) {
            Toast.makeText(
                context,
                "Giữ trống màn hình chính → Tiện ích → Tiện ích Android → KLock",
                Toast.LENGTH_LONG
            ).show()
        }
    } else {
        Toast.makeText(
            context,
            "Giữ trống màn hình chính → Tiện ích → Tiện ích Android → KLock",
            Toast.LENGTH_LONG
        ).show()
    }
}

@Composable
private fun SmallNavPill(label: String, tokens: AuroraTokens, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(tokens.subTile)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = tokens.ink2, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CanChiTile(label: String, value: String, tokens: AuroraTokens, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.subTile)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = tokens.muted, fontSize = 9.5.sp, fontFamily = NunitoRoundedFamily)
        Text(value, color = tokens.ink, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, tokens: AuroraTokens, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.subTile)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = tokens.ink, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFamily = NunitoRoundedFamily)
        Text(
            text = if (granted) "Đã bật" else "Cấp quyền",
            color = if (granted) Color(0xFF10B981) else Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = NunitoRoundedFamily,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (granted) Color(0x2410B981) else CoolPalette.Cobalt)
                .padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SmallActionButton(label: String, tokens: AuroraTokens, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.subTile)
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = tokens.ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = NunitoRoundedFamily)
    }
}

@Composable
private fun MoonOrb(lunarDay: Int, sizeDp: Int) {
    val illum = (1.0 - kotlin.math.cos((((lunarDay - 1) % 29.53) / 29.53) * 2.0 * kotlin.math.PI)) / 2.0
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        drawCircle(color = Color(0xFF1B2B4A))
        drawCircle(color = Color(0xFFE8F1FF), radius = (size.minDimension / 2f) * (0.45f + 0.55f * illum.toFloat()))
    }
}

private fun buildMonthGrid(month: YearMonth): List<LocalDate> {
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
