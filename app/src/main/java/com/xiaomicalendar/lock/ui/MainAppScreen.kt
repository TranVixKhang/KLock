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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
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
import com.xiaomicalendar.lock.data.AppReleaseInfo
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.AppThemeMode
import com.xiaomicalendar.lock.data.AppUpdater
import com.xiaomicalendar.lock.data.DeviceInfoHelper
import com.xiaomicalendar.lock.data.KLockRuntimeCache
import com.xiaomicalendar.lock.data.LockScreenTheme
import com.xiaomicalendar.lock.data.SettingsRepository
import com.xiaomicalendar.lock.data.StackedDeckBackgroundStyle
import com.xiaomicalendar.lock.data.UpdateCheckResult
import com.xiaomicalendar.lock.iuh.IuhPortalActivity
import com.xiaomicalendar.lock.lockscreen.LockScreenService
import com.xiaomicalendar.lock.lockscreen.XiaomiHyperOsHelper
import com.xiaomicalendar.lock.lunar.VietnameseLunarCalendar
import com.xiaomicalendar.lock.ui.theme.AuroraTokens
import com.xiaomicalendar.lock.ui.theme.BuiltInWallpapers
import com.xiaomicalendar.lock.ui.theme.ClockThinCondensedFamily
import com.xiaomicalendar.lock.ui.theme.CoolPalette
import com.xiaomicalendar.lock.ui.theme.KnMotion
import com.xiaomicalendar.lock.ui.theme.KnPressScale
import com.xiaomicalendar.lock.ui.theme.KnRadius
import com.xiaomicalendar.lock.ui.theme.KnSlidingSegmentedControl
import com.xiaomicalendar.lock.ui.theme.LocalAuroraTokens
import com.xiaomicalendar.lock.ui.theme.NunitoRoundedFamily
import com.xiaomicalendar.lock.ui.theme.knTactileClickable
import com.xiaomicalendar.lock.ui.theme.rememberReducedMotion
import com.xiaomicalendar.lock.widget.LunarCalendarWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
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

    // GitHub Releases Auto-Updater state
    val currentVersionName = remember { AppUpdater.getCurrentVersionName(context) }
    val latestSettings by rememberUpdatedState(settings)
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf("Tự động kiểm tra bản mới mỗi 6 giờ từ GitHub Releases") }
    var availableUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var downloadError by remember { mutableStateOf<String?>(null) }
    var pendingInstallApk by remember { mutableStateOf<File?>(null) }

    fun triggerManualUpdateCheck() {
        if (isCheckingUpdate) return
        scope.launch {
            isCheckingUpdate = true
            updateStatusText = "Đang kiểm tra phiên bản mới..."
            when (val res = AppUpdater.checkLatestRelease(currentVersionName)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    availableUpdate = res.release
                    downloadError = null
                    downloadProgress = 0
                    showUpdateDialog = true
                    updateStatusText = "Đã có phiên bản mới: v${res.release.versionName}"
                }
                is UpdateCheckResult.UpToDate -> {
                    updateStatusText = "Bạn đang dùng phiên bản mới nhất (v$currentVersionName) ✓"
                    Toast.makeText(context, "Đang dùng bản mới nhất ✓", Toast.LENGTH_SHORT).show()
                }
                is UpdateCheckResult.Error -> {
                    updateStatusText = res.message
                    Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                }
            }
            settingsRepository.setLastUpdateCheckEpochMs(System.currentTimeMillis())
            isCheckingUpdate = false
        }
    }

    LaunchedEffect(Unit) {
        delay(1500L)
        val nowMs = System.currentTimeMillis()
        if (nowMs - latestSettings.lastUpdateCheckEpochMs < AppUpdater.AUTO_CHECK_INTERVAL_MS) {
            return@LaunchedEffect
        }
        when (val res = AppUpdater.checkLatestRelease(currentVersionName)) {
            is UpdateCheckResult.UpdateAvailable -> {
                settingsRepository.setLastUpdateCheckEpochMs(nowMs)
                if (res.release.versionName != latestSettings.skippedUpdateVersion) {
                    availableUpdate = res.release
                    downloadError = null
                    downloadProgress = 0
                    showUpdateDialog = true
                    updateStatusText = "Đã có phiên bản mới: v${res.release.versionName}"
                }
            }
            is UpdateCheckResult.UpToDate -> {
                settingsRepository.setLastUpdateCheckEpochMs(nowMs)
                updateStatusText = "Bạn đang dùng phiên bản mới nhất (v$currentVersionName) ✓"
            }
            is UpdateCheckResult.Error -> Unit
        }
    }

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
                val pending = pendingInstallApk
                if (pending != null && pending.exists() &&
                    (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls())
                ) {
                    pendingInstallApk = null
                    AppUpdater.installApk(context, pending)
                }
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
            scope.launch {
                settingsRepository.setStackedDeckBaseImageUri(uri.toString())
                settingsRepository.setStackedDeckBackgroundStyle(StackedDeckBackgroundStyle.CUSTOM_PHOTO)
            }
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

    val tnumStyle = remember { TextStyle(fontFeatureSettings = "tnum") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.screenEnd)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarTop + 8.dp)
        ) {
            // Knowns UI Architectural Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activeTab.header,
                        color = tokens.ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                    Text(
                        text = "${today.dayOfMonth} Tháng ${today.monthValue} · ${VietnameseLunarCalendar.vietnameseWeekday(today.dayOfWeek.value)}",
                        color = tokens.muted,
                        fontSize = 12.sp,
                        fontFamily = NunitoRoundedFamily,
                        style = tnumStyle
                    )
                }
                if (activeTab == AuroraTab.CALENDAR) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.cardBg)
                                .border(1.dp, tokens.cardBorder, RoundedCornerShape(10.dp))
                                .knTactileClickable(pressScale = KnPressScale.CHIP) {
                                    context.startActivity(Intent(context, IuhPortalActivity::class.java))
                                }
                                .padding(start = 8.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = "Cổng IUH", tint = tokens.ink, modifier = Modifier.size(14.dp))
                            Text("IUH", color = tokens.ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.cardBg)
                                .border(1.dp, tokens.cardBorder, RoundedCornerShape(10.dp))
                                .knTactileClickable(pressScale = KnPressScale.CHIP) { triggerManualCloudSync() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Đồng bộ Google Calendar ngay",
                                tint = if (isSyncingCloud) tokens.accent else tokens.ink,
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer {
                                        rotationZ = if (isSyncingCloud) spinAngle else 0f
                                    }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.btnBg)
                                .knTactileClickable(pressScale = KnPressScale.BUTTON) {
                                    if (!hasWriteCalendarPerm) {
                                        permissionLauncher.launch(
                                            arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                        )
                                    } else {
                                        editingEvent = null
                                        showEventDialog = true
                                    }
                                }
                                .padding(start = 8.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Thêm lịch", tint = tokens.btnFg, modifier = Modifier.size(15.dp))
                            Text("Thêm", color = tokens.btnFg, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                        }
                    }
                } else {
                    val readiness = listOf(hasCalendarPerm, hasOverlayPerm, settings.lockScreenEnabled).count { it }
                    val dotColor = if (readiness == 3) tokens.success else tokens.accent
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.cardBg)
                            .border(1.dp, tokens.cardBorder, RoundedCornerShape(10.dp))
                            .knTactileClickable(pressScale = KnPressScale.CHIP) { activeTab = AuroraTab.SYSTEM }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = "Sẵn sàng ${(readiness * 100) / 3}%",
                            color = tokens.ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily,
                            style = tnumStyle
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 96.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    AuroraTab.HOME -> {
                        item {
                            // Knowns UI Hero Card (reflects active lock screen theme!)
                            val activeSlot = settings.activeSlotIndex.coerceIn(0, 2)
                            val activeUri = settings.slotUri(activeSlot)
                            val preset = BuiltInWallpapers[activeSlot % BuiltInWallpapers.size]
                            val isStacked = settings.lockScreenTheme == LockScreenTheme.STACKED_DECK
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardStrongBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(144.dp)
                                ) {
                                    if (isStacked) {
                                        val sd = settings.stackedDeckColors
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color(sd.baseColor))
                                        ) {
                                            if (settings.stackedDeckBackgroundStyle == StackedDeckBackgroundStyle.CUSTOM_PHOTO &&
                                                !settings.stackedDeckBaseImageUri.isNullOrBlank()
                                            ) {
                                                AsyncImage(
                                                    model = Uri.parse(settings.stackedDeckBaseImageUri),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .padding(horizontal = 24.dp)
                                                    .fillMaxWidth()
                                                    .height(92.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(sd.clockCardColor))
                                                    .border(1.5.dp, Color(sd.clockAccentColor), RoundedCornerShape(14.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!settings.stackedDeckClockImageUri.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = Uri.parse(settings.stackedDeckClockImageUri),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                                                }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = "${VietnameseLunarCalendar.vietnameseWeekday(today.dayOfWeek.value)}, ${today.dayOfMonth} Th${today.monthValue}",
                                                        color = Color(sd.clockTextColor).copy(alpha = 0.78f),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = NunitoRoundedFamily,
                                                        style = tnumStyle
                                                    )
                                                    Text(
                                                        text = "09:41",
                                                        color = Color(sd.clockTextColor),
                                                        fontSize = 48.sp,
                                                        lineHeight = 48.sp,
                                                        fontWeight = FontWeight.Light,
                                                        fontFamily = ClockThinCondensedFamily,
                                                        style = TextStyle(
                                                            fontFeatureSettings = "tnum",
                                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    } else if (!activeUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = Uri.parse(activeUri),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize().background(preset.brush()))
                                    }
                                    if (!isStacked) {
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
                                }
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Màn Hình Chờ KLock",
                                            color = tokens.ink,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                        Text(
                                            text = "${todayLunar.day} Tháng ${todayLunar.month} Âm lịch · Năm ${todayCc.year}",
                                            color = tokens.ink2,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = NunitoRoundedFamily,
                                            style = tnumStyle
                                        )
                                        Text(
                                            text = "$todayEventCount sự kiện hôm nay · Đồng bộ 2 chiều Google Calendar",
                                            color = tokens.muted,
                                            fontSize = 11.sp,
                                            fontFamily = NunitoRoundedFamily,
                                            style = tnumStyle
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(KnRadius.Control))
                                            .background(tokens.btnBg)
                                            .knTactileClickable(pressScale = KnPressScale.BUTTON) {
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
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(tokens.line)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .knTactileClickable(pressScale = KnPressScale.NONE) {
                                                activeTab = AuroraTab.WALLPAPER
                                            }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isStacked) {
                                                "Xếp Lớp · ${settings.stackedDeckBackgroundStyle.label}"
                                            } else {
                                                "Kính Mờ · Bộ 3 ảnh vuốt (Ảnh #${activeSlot + 1})"
                                            },
                                            color = tokens.ink,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.muted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        item {
                            // 7-day Rhythm Card (tapping a day opens full calendar on that day)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Nhịp lịch tuần này", color = tokens.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Tháng ${today.monthValue}", color = tokens.muted, fontSize = 11.sp, fontFamily = NunitoRoundedFamily, style = tnumStyle)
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
                                                .clip(RoundedCornerShape(8.dp))
                                                .knTactileClickable(pressScale = KnPressScale.NONE) {
                                                    selectedDay = d
                                                    activeMonth = YearMonth.from(d)
                                                    calViewMode = CalendarViewMode.MONTH
                                                    activeTab = AuroraTab.CALENDAR
                                                }
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(labels[i], color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isToday) tokens.tabActiveBg else Color.Transparent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${d.dayOfMonth}",
                                                    color = if (isToday) tokens.tabActiveFg else tokens.ink,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NunitoRoundedFamily,
                                                    style = tnumStyle
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (hasEv) tokens.accent else Color.Transparent)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            // Grouped Quick Actions Card (Widget + IUH Portal separated by 1dp hairline)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .knTactileClickable(pressScale = KnPressScale.NONE) {
                                            requestPinLunarWidget(context)
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(19.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Thêm Widget ra Màn Hình Chính", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                        Text("Bấm để ghim ngay Widget Lịch Âm Dương VN ra màn chính", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.muted, modifier = Modifier.size(18.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .height(1.dp)
                                        .background(tokens.line)
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .knTactileClickable(pressScale = KnPressScale.NONE) {
                                            if (!hasCalendarPerm || !hasWriteCalendarPerm) {
                                                permissionLauncher.launch(
                                                    arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                                )
                                            } else {
                                                context.startActivity(Intent(context, IuhPortalActivity::class.java))
                                            }
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.successSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.School, contentDescription = null, tint = tokens.success, modifier = Modifier.size(19.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Cổng Sinh Viên IUH (sv.iuh.edu.vn)", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                        Text("Lưu phiên web & đồng bộ lịch học/thi 16 tuần vào Google Calendar", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.muted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        item {
                            // Dual Metric Split Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .knTactileClickable(pressScale = KnPressScale.NONE) { activeTab = AuroraTab.CALENDAR }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MoonOrb(lunarDay = todayLunar.day, sizeDp = 24)
                                    Column {
                                        Text("Pha Mặt Trăng", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                        Text("${todayLunar.day} ÂL", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily, style = tnumStyle)
                                    }
                                }
                                Box(modifier = Modifier.width(1.dp).height(32.dp).background(tokens.line))
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .knTactileClickable(pressScale = KnPressScale.NONE) { activeTab = AuroraTab.WALLPAPER }
                                        .padding(start = 16.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = tokens.ink2, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("Vùng tránh FOD", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                        Text("${settings.fodHeightDp} dp", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily, style = tnumStyle)
                                    }
                                }
                            }
                        }
                    }

                    // ==================== TAB 2: FULL CALENDAR (MONTH + YEAR + 2-WAY GOOGLE SYNC) ====================
                    AuroraTab.CALENDAR -> {
                        item {
                            // Knowns UI Sliding Segmented Switcher: Month vs Full Year + Today Jump
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KnSlidingSegmentedControl(
                                    items = listOf("Xem Tháng", "Xem Cả Năm"),
                                    selectedIndex = if (calViewMode == CalendarViewMode.MONTH) 0 else 1,
                                    onSelect = { idx ->
                                        val mode = if (idx == 0) CalendarViewMode.MONTH else CalendarViewMode.YEAR
                                        calViewMode = mode
                                        if (mode == CalendarViewMode.YEAR) activeYear = activeMonth.year
                                    },
                                    outerRadius = 10.dp,
                                    inset = 3.dp,
                                    controlHeight = 36.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.accentSoft)
                                        .knTactileClickable(pressScale = KnPressScale.CHIP) {
                                            selectedDay = today
                                            activeMonth = YearMonth.from(today)
                                            activeYear = today.year
                                        }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Hôm nay",
                                        color = tokens.accent,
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
                                        .clip(RoundedCornerShape(KnRadius.CardOuter))
                                        .background(tokens.cardStrongBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                        .padding(16.dp),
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
                                                fontFamily = NunitoRoundedFamily,
                                                style = tnumStyle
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
                                        .clip(RoundedCornerShape(KnRadius.CardOuter))
                                        .background(tokens.cardStrongBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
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
                                            style = tnumStyle,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .knTactileClickable(pressScale = KnPressScale.NONE) {
                                                    activeYear = activeMonth.year
                                                    calViewMode = CalendarViewMode.YEAR
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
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
                                                color = if (idx == 6) tokens.danger else tokens.muted,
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
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            when {
                                                                isSel -> tokens.tabActiveBg
                                                                isToday -> tokens.accentSoft
                                                                else -> Color.Transparent
                                                            }
                                                        )
                                                        .alpha(if (inMonth) 1f else 0.28f)
                                                        .knTactileClickable(pressScale = KnPressScale.NONE) {
                                                            selectedDay = d
                                                            activeMonth = YearMonth.from(d)
                                                        }
                                                        .padding(vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = "${d.dayOfMonth}",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = NunitoRoundedFamily,
                                                        style = tnumStyle,
                                                        color = when {
                                                            isSel -> tokens.tabActiveFg
                                                            hol != null || colIdx == 6 -> tokens.danger
                                                            else -> tokens.ink
                                                        }
                                                    )
                                                    Text(
                                                        text = VietnameseLunarCalendar.formatCompactLunar(lunar),
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFamily = NunitoRoundedFamily,
                                                        style = tnumStyle,
                                                        color = when {
                                                            isSel -> tokens.tabActiveFg.copy(alpha = 0.72f)
                                                            isSpec -> if (tokens.isDark) Color(0xFFFBBF24) else CoolPalette.LunarAmber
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
                                                                    .background(if (isSel) tokens.accent else Color(ev.color))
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
                                        .clip(RoundedCornerShape(KnRadius.CardOuter))
                                        .background(tokens.cardBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "${VietnameseLunarCalendar.vietnameseWeekday(selectedDay.dayOfWeek.value)}, ${selectedDay.dayOfMonth}/${selectedDay.monthValue}/${selectedDay.year}",
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.ink,
                                                fontFamily = NunitoRoundedFamily,
                                                style = tnumStyle
                                            )
                                            Text(
                                                text = "Âm lịch ${lunar.day}/${lunar.month}${if (lunar.isLeap) " Nhuận" else ""} · Ngày ${cc.day}",
                                                fontSize = 11.5.sp,
                                                color = tokens.ink2,
                                                fontFamily = NunitoRoundedFamily,
                                                style = tnumStyle
                                            )
                                        }
                                        if (hol != null) {
                                            Text(
                                                text = hol,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.danger,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(tokens.dangerSoft)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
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
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sự kiện Google Calendar (${dayEvents.size})",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.ink,
                                            fontFamily = NunitoRoundedFamily,
                                            style = tnumStyle
                                        )
                                        Row(
                                            modifier = Modifier
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tokens.btnBg)
                                                .knTactileClickable(pressScale = KnPressScale.BUTTON) {
                                                    if (!hasWriteCalendarPerm) {
                                                        permissionLauncher.launch(
                                                            arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                                        )
                                                    } else {
                                                        editingEvent = null
                                                        showEventDialog = true
                                                    }
                                                }
                                                .padding(start = 8.dp, end = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.btnFg, modifier = Modifier.size(14.dp))
                                            Text("Thêm mới", color = tokens.btnFg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                        }
                                    }

                                    if (!hasCalendarPerm) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tokens.subTile)
                                                .knTactileClickable(pressScale = KnPressScale.BUTTON) {
                                                    permissionLauncher.launch(
                                                        arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                                                    )
                                                }
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Cấp quyền Đọc & Ghi Calendar để đồng bộ 2 chiều", color = tokens.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                        }
                                    } else if (dayEvents.isEmpty()) {
                                        Text(
                                            text = "Chưa có sự kiện nào trong ngày này. Bấm \"+ Thêm mới\" để tạo và tự đồng bộ lên Google Calendar.",
                                            color = tokens.muted,
                                            fontSize = 11.sp,
                                            fontFamily = NunitoRoundedFamily,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tokens.subTile)
                                                .padding(12.dp)
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            dayEvents.forEach { ev ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(tokens.subTile)
                                                        .knTactileClickable(pressScale = KnPressScale.NONE) {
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
                                                            .size(8.dp)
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
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = ev.formattedTimeRange(),
                                                                color = tokens.accent,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = NunitoRoundedFamily,
                                                                style = tnumStyle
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
                                        .clip(RoundedCornerShape(KnRadius.CardOuter))
                                        .background(tokens.cardStrongBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tokens.subTile)
                                                    .then(
                                                        if (isActive) Modifier.border(1.5.dp, tokens.accent, RoundedCornerShape(12.dp)) else Modifier
                                                    )
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(78.dp)
                                                        .knTactileClickable(pressScale = KnPressScale.NONE) {
                                                            scope.launch { settingsRepository.setActiveSlotIndex(idx) }
                                                        }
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
                                                        style = tnumStyle,
                                                        modifier = Modifier
                                                            .padding(6.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(Color.Black.copy(alpha = 0.56f))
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
                                                        .knTactileClickable(pressScale = KnPressScale.CHIP) {
                                                            pickingSlot = idx
                                                            photoPicker.launch(arrayOf("image/*"))
                                                        }
                                                        .padding(vertical = 8.dp)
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
                                    onSelectBackgroundStyle = { style ->
                                        scope.launch { settingsRepository.setStackedDeckBackgroundStyle(style) }
                                    },
                                    onSetLayerColor = { layer, argb ->
                                        scope.launch { settingsRepository.setStackedDeckLayerColor(layer, argb) }
                                    },
                                    onPickBaseImage = {
                                        baseImagePicker.launch(arrayOf("image/*"))
                                    },
                                    onClearBaseImage = {
                                        scope.launch {
                                            settingsRepository.setStackedDeckBaseImageUri(null)
                                            if (settings.stackedDeckBackgroundStyle == StackedDeckBackgroundStyle.CUSTOM_PHOTO) {
                                                settingsRepository.setStackedDeckBackgroundStyle(StackedDeckBackgroundStyle.OP1_CONSOLE)
                                            }
                                        }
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

                        // WAKE ANIMATION TOGGLE
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Vùng tránh cảm biến vân tay (FOD)", color = tokens.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = NunitoRoundedFamily)
                                    Text("${settings.fodHeightDp} dp", color = tokens.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily, style = tnumStyle)
                                }
                                Slider(
                                    value = settings.fodHeightDp.toFloat(),
                                    onValueChange = { valDp ->
                                        scope.launch { settingsRepository.setFodHeightDp(valDp.roundToInt()) }
                                    },
                                    valueRange = 80f..180f,
                                    colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent)
                                )
                                if (settings.lockScreenTheme == LockScreenTheme.CLASSIC_GLASS) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Tỷ lệ khung ảnh phía trên", color = tokens.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = NunitoRoundedFamily)
                                        Text("${(settings.topSplitRatio * 100).roundToInt()}%", color = tokens.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily, style = tnumStyle)
                                    }
                                    Slider(
                                        value = settings.topSplitRatio,
                                        onValueChange = { ratio ->
                                            scope.launch { settingsRepository.setTopSplitRatio(ratio) }
                                        },
                                        valueRange = 0.30f..0.44f,
                                        colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent)
                                    )
                                }
                            }
                        }
                    }

                    // ==================== TAB 4: SYSTEM ====================
                    AuroraTab.SYSTEM -> {
                        item {
                            // GitHub Releases Auto-Updater Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardStrongBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tokens.accentSoft),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SystemUpdate,
                                                contentDescription = null,
                                                tint = tokens.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Cập nhật phiên bản",
                                                color = tokens.ink,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NunitoRoundedFamily
                                            )
                                            Text(
                                                text = "Phiên bản hiện tại: v$currentVersionName",
                                                color = tokens.muted,
                                                fontSize = 11.sp,
                                                fontFamily = NunitoRoundedFamily,
                                                style = tnumStyle
                                            )
                                        }
                                    }
                                    if (availableUpdate != null) {
                                        Text(
                                            text = "v${availableUpdate!!.versionName}",
                                            color = tokens.accentFg,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily,
                                            style = tnumStyle,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(tokens.accent)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = updateStatusText,
                                    color = tokens.ink2,
                                    fontSize = 11.sp,
                                    fontFamily = NunitoRoundedFamily
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.btnBg)
                                            .knTactileClickable(
                                                pressScale = KnPressScale.BUTTON,
                                                enabled = !isCheckingUpdate
                                            ) {
                                                triggerManualUpdateCheck()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isCheckingUpdate) "Đang kiểm tra..." else "Kiểm tra cập nhật",
                                            color = tokens.btnFg,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                    }
                                    if (availableUpdate != null) {
                                        Box(
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tokens.accentSoft)
                                                .knTactileClickable(pressScale = KnPressScale.BUTTON) {
                                                    showUpdateDialog = true
                                                }
                                                .padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Xem bản mới",
                                                color = tokens.accent,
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
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardStrongBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Giao diện bên trong App KLock", color = tokens.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Chỉ đổi nền Sáng / Tối cho App — giữ nguyên màn chờ", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                }
                                val themeModes = listOf(AppThemeMode.LIGHT, AppThemeMode.DARK, AppThemeMode.SYSTEM)
                                KnSlidingSegmentedControl(
                                    items = listOf("Sáng", "Tối", "Hệ thống"),
                                    selectedIndex = themeModes.indexOf(settings.appThemeMode).coerceAtLeast(0),
                                    onSelect = { idx ->
                                        scope.launch { settingsRepository.setAppThemeMode(themeModes[idx]) }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Grouped Lock Screen + Pre-stage Toggles Card
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .height(1.dp)
                                        .background(tokens.line)
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Quyền hệ thống & Xiaomi HyperOS", color = tokens.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily, modifier = Modifier.padding(bottom = 4.dp))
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
                                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    .clip(RoundedCornerShape(KnRadius.CardOuter))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Vị trí Thời tiết & Mặt trời", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                val cityOptions = DeviceInfoHelper.CITIES.map { it.key to it.label } + ("gps" to "GPS")
                                KnSlidingSegmentedControl(
                                    items = cityOptions.map { it.second },
                                    selectedIndex = cityOptions.indexOfFirst { it.first == settings.cityKey }.coerceAtLeast(0),
                                    onSelect = { idx ->
                                        scope.launch { settingsRepository.setCityKey(cityOptions[idx].first) }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (deviceCalendars.isNotEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(KnRadius.CardOuter))
                                        .background(tokens.cardBg)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Nguồn Google Calendar", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily, modifier = Modifier.padding(bottom = 4.dp))
                                    deviceCalendars.forEach { cal ->
                                        val enabled = cal.id.toString() !in settings.disabledCalendarIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .knTactileClickable(pressScale = KnPressScale.NONE) {
                                                    scope.launch { settingsRepository.toggleCalendarEnabled(cal.id) }
                                                }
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

        // Knowns UI Floating Bottom Tab Bar (single GPU-translated sliding pill, no first-paint slide)
        val tabIndex = AuroraTab.entries.indexOf(activeTab).coerceAtLeast(0)
        val reduceMotion = rememberReducedMotion()
        val navIndicator = remember { Animatable(tabIndex.toFloat()) }
        var navInitialized by remember { mutableStateOf(false) }
        LaunchedEffect(tabIndex, reduceMotion) {
            if (!navInitialized || reduceMotion) {
                navIndicator.snapTo(tabIndex.toFloat())
                navInitialized = true
            } else {
                navIndicator.animateTo(tabIndex.toFloat(), KnMotion.SpringGlide)
            }
        }
        val density = LocalDensity.current

        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = navBarBottom + 12.dp)
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(KnRadius.CardOuter), clip = false)
                .height(60.dp)
                .clip(RoundedCornerShape(KnRadius.CardOuter))
                .background(tokens.tabBarBg)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / AuroraTab.entries.size
            val tabWidthPx = with(density) { tabWidth.toPx() }

            // Concentric inner pill (16 - 4 = 12dp)
            Box(
                modifier = Modifier
                    .width(tabWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = navIndicator.value * tabWidthPx
                    }
                    .clip(RoundedCornerShape(KnRadius.CardInner))
                    .background(tokens.tabActiveBg)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuroraTab.entries.forEach { tab ->
                    val isOn = tab == activeTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(KnRadius.CardInner))
                            .knTactileClickable(pressScale = KnPressScale.NONE) { activeTab = tab },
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
                            fontSize = 10.sp,
                            fontWeight = if (isOn) FontWeight.Bold else FontWeight.SemiBold,
                            fontFamily = NunitoRoundedFamily,
                            maxLines = 1
                        )
                    }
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

    // ==================== GITHUB RELEASES AUTO-UPDATE DIALOG ====================
    val updateRelease = availableUpdate
    if (showUpdateDialog && updateRelease != null) {
        UpdateAvailableDialog(
            tokens = tokens,
            currentVersion = currentVersionName,
            release = updateRelease,
            isDownloading = isDownloadingUpdate,
            progressPercent = downloadProgress,
            errorMessage = downloadError,
            onDismiss = {
                if (!isDownloadingUpdate) showUpdateDialog = false
            },
            onSkipVersion = {
                if (!isDownloadingUpdate) {
                    scope.launch { settingsRepository.setSkippedUpdateVersion(updateRelease.versionName) }
                    showUpdateDialog = false
                }
            },
            onStartUpdate = {
                if (isDownloadingUpdate) return@UpdateAvailableDialog
                if (updateRelease.apkDownloadUrl.isBlank()) {
                    if (updateRelease.releaseHtmlUrl.isNotBlank()) {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(updateRelease.releaseHtmlUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                    showUpdateDialog = false
                    return@UpdateAvailableDialog
                }
                scope.launch {
                    isDownloadingUpdate = true
                    downloadError = null
                    downloadProgress = 0
                    val apkFile = AppUpdater.downloadApk(context, updateRelease.apkDownloadUrl) { pct ->
                        scope.launch(Dispatchers.Main) { downloadProgress = pct }
                    }
                    isDownloadingUpdate = false
                    if (apkFile == null) {
                        downloadError = "Tải bản cập nhật thất bại — kiểm tra mạng rồi thử lại."
                        return@launch
                    }
                    val started = AppUpdater.installApk(context, apkFile)
                    if (started) {
                        showUpdateDialog = false
                    } else {
                        pendingInstallApk = apkFile
                        Toast.makeText(
                            context,
                            "Hãy bật quyền cài đặt ứng dụng không xác định rồi quay lại KLock",
                            Toast.LENGTH_LONG
                        ).show()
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
    val tnum = remember { TextStyle(fontFeatureSettings = "tnum") }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.subTile)
            .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onClick)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "Tháng ${yearMonth.monthValue}",
            color = if (yearMonth == YearMonth.from(today)) tokens.accent else tokens.ink,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = NunitoRoundedFamily,
            style = tnum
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
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            isToday -> tokens.tabActiveBg
                                            hasEv -> tokens.accentSoft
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
                                    style = tnum,
                                    color = when {
                                        isToday -> tokens.tabActiveFg
                                        colIdx == 6 -> tokens.danger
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

    val reduceMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { entered = true }
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.96f,
        animationSpec = tween(if (reduceMotion) 0 else KnMotion.BaseMs, easing = KnMotion.EaseOut),
        label = "eventDlgScale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else KnMotion.BaseMs, easing = KnMotion.EaseOut),
        label = "eventDlgAlpha"
    )
    val risePx = with(LocalDensity.current) { 4.dp.toPx() }
    val enterY by animateFloatAsState(
        targetValue = if (entered) 0f else risePx,
        animationSpec = tween(if (reduceMotion) 0 else KnMotion.BaseMs, easing = KnMotion.EaseOut),
        label = "eventDlgY"
    )
    val tnum = remember { TextStyle(fontFeatureSettings = "tnum") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .graphicsLayer {
                    scaleX = enterScale
                    scaleY = enterScale
                    alpha = enterAlpha
                    translationY = enterY
                }
                .clip(RoundedCornerShape(KnRadius.CardOuter))
                .background(tokens.cardStrongBg)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.subTile)
                        .knTactileClickable(pressScale = KnPressScale.CHIP) { onDismiss() },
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    writableCalendars.forEach { cal ->
                        val active = cal.id == selectedCalId
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) tokens.tabActiveBg else tokens.subTile)
                                .knTactileClickable(pressScale = KnPressScale.CHIP) { selectedCalId = cal.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.line,
                focusedLabelColor = tokens.accent,
                unfocusedLabelColor = tokens.muted
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Tiêu đề sự kiện", fontFamily = NunitoRoundedFamily) },
                singleLine = true,
                shape = RoundedCornerShape(KnRadius.Control),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Date Stepper + All-Day switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(KnRadius.Control))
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
                        fontFamily = NunitoRoundedFamily,
                        style = tnum
                    )
                    SmallNavPill("›", tokens) { date = date.plusDays(1) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cả ngày", color = tokens.ink2, fontSize = 11.sp, fontFamily = NunitoRoundedFamily)
                    Switch(checked = allDay, onCheckedChange = { allDay = it })
                }
            }

            if (!allDay) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(KnRadius.Control))
                            .background(tokens.subTile)
                            .knTactileClickable(pressScale = KnPressScale.CHIP) {
                                TimePickerDialog(context, { _, h, m ->
                                    startH = h; startM = m
                                    if (endH < h || (endH == h && endM <= m)) {
                                        endH = (h + 1).coerceAtMost(23)
                                        endM = m
                                    }
                                }, startH, startM, true).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Bắt đầu: ${String.format("%02d:%02d", startH, startM)}",
                            color = tokens.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily,
                            style = tnum
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(KnRadius.Control))
                            .background(tokens.subTile)
                            .knTactileClickable(pressScale = KnPressScale.CHIP) {
                                TimePickerDialog(context, { _, h, m ->
                                    endH = h; endM = m
                                }, endH, endM, true).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Kết thúc: ${String.format("%02d:%02d", endH, endM)}",
                            color = tokens.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily,
                            style = tnum
                        )
                    }
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Địa điểm (tùy chọn)", fontFamily = NunitoRoundedFamily) },
                singleLine = true,
                shape = RoundedCornerShape(KnRadius.Control),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Ghi chú (tùy chọn)", fontFamily = NunitoRoundedFamily) },
                maxLines = 2,
                shape = RoundedCornerShape(KnRadius.Control),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existingEvent != null) {
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(KnRadius.Control))
                            .background(tokens.dangerSoft)
                            .knTactileClickable(pressScale = KnPressScale.BUTTON) { onDelete(existingEvent.eventId) }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Xóa", tint = tokens.danger, modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(KnRadius.Control))
                        .background(tokens.btnBg)
                        .knTactileClickable(pressScale = KnPressScale.BUTTON) {
                            if (title.isBlank()) {
                                Toast.makeText(context, "Vui lòng nhập tiêu đề sự kiện", Toast.LENGTH_SHORT).show()
                                return@knTactileClickable
                            }
                            if (selectedCalId < 0L) {
                                Toast.makeText(context, "Chưa tìm thấy tài khoản Google Calendar có quyền ghi", Toast.LENGTH_SHORT).show()
                                return@knTactileClickable
                            }
                            onSave(selectedCalId, title, description, location, date, startH, startM, endH, endM, allDay)
                        },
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
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tokens.subTile)
            .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = tokens.ink2, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CanChiTile(label: String, value: String, tokens: AuroraTokens, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tokens.subTile)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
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
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.subTile)
            .knTactileClickable(pressScale = KnPressScale.NONE, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = tokens.ink, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFamily = NunitoRoundedFamily, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Text(
            text = if (granted) "Đã bật" else "Cấp quyền",
            color = if (granted) tokens.success else tokens.accentFg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = NunitoRoundedFamily,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (granted) tokens.successSoft else tokens.accent)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SmallActionButton(label: String, tokens: AuroraTokens, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.subTile)
            .knTactileClickable(pressScale = KnPressScale.BUTTON, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = tokens.ink, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = NunitoRoundedFamily)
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

@Composable
private fun UpdateAvailableDialog(
    tokens: AuroraTokens,
    currentVersion: String,
    release: AppReleaseInfo,
    isDownloading: Boolean,
    progressPercent: Int,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSkipVersion: () -> Unit,
    onStartUpdate: () -> Unit
) {
    val reduceMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { entered = true }
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.96f,
        animationSpec = tween(if (reduceMotion) 0 else KnMotion.BaseMs, easing = KnMotion.EaseOut),
        label = "updateDlgScale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else KnMotion.BaseMs, easing = KnMotion.EaseOut),
        label = "updateDlgAlpha"
    )
    val risePx = with(LocalDensity.current) { 4.dp.toPx() }
    val enterY by animateFloatAsState(
        targetValue = if (entered) 0f else risePx,
        animationSpec = tween(if (reduceMotion) 0 else KnMotion.BaseMs, easing = KnMotion.EaseOut),
        label = "updateDlgY"
    )
    val animatedFill by animateFloatAsState(
        targetValue = (progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(if (reduceMotion) 0 else KnMotion.SlowMs, easing = KnMotion.EaseInOut),
        label = "updateProgressFill"
    )
    val tnum = remember { TextStyle(fontFeatureSettings = "tnum") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .graphicsLayer {
                    scaleX = enterScale
                    scaleY = enterScale
                    alpha = enterAlpha
                    translationY = enterY
                }
                .clip(RoundedCornerShape(KnRadius.CardOuter))
                .background(tokens.cardStrongBg)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Có bản cập nhật mới",
                            color = tokens.ink,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily
                        )
                        Text(
                            text = "v$currentVersion → v${release.versionName}",
                            color = tokens.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily,
                            style = tnum
                        )
                    }
                }
                if (!isDownloading) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.subTile)
                            .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = tokens.ink, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (release.changelog.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.subTile)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Có gì mới",
                        color = tokens.ink,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                    Text(
                        text = release.changelog,
                        color = tokens.ink2,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        fontFamily = NunitoRoundedFamily
                    )
                }
            }

            if (isDownloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Đang tải APK...",
                            color = tokens.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = NunitoRoundedFamily
                        )
                        Text(
                            text = "$progressPercent%",
                            color = tokens.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily,
                            style = tnum
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(tokens.subTile)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFill)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(tokens.accent)
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = tokens.danger,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = NunitoRoundedFamily
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(KnRadius.Control))
                    .background(if (isDownloading) tokens.subTile else tokens.btnBg)
                    .knTactileClickable(
                        pressScale = KnPressScale.BUTTON,
                        enabled = !isDownloading,
                        onClick = onStartUpdate
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        isDownloading -> "Đang tải bản cập nhật..."
                        release.apkDownloadUrl.isBlank() -> "Mở trang GitHub Release"
                        else -> "Cập nhật ngay"
                    },
                    color = if (isDownloading) tokens.muted else tokens.btnFg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily
                )
            }

            if (!isDownloading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.subTile)
                            .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onSkipVersion),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Bỏ qua bản này",
                            color = tokens.ink2,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = NunitoRoundedFamily
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.subTile)
                            .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Để sau",
                            color = tokens.ink,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily
                        )
                    }
                }
            }
        }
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
