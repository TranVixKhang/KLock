package com.xiaomicalendar.lock.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.xiaomicalendar.lock.calendar.CalendarRepository
import com.xiaomicalendar.lock.calendar.DeviceCalendar
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.AppThemeMode
import com.xiaomicalendar.lock.data.DeviceInfoHelper
import com.xiaomicalendar.lock.data.SettingsRepository
import com.xiaomicalendar.lock.lockscreen.LockScreenService
import com.xiaomicalendar.lock.lockscreen.XiaomiHyperOsHelper
import com.xiaomicalendar.lock.lunar.VietnameseLunarCalendar
import com.xiaomicalendar.lock.ui.theme.BuiltInWallpapers
import com.xiaomicalendar.lock.ui.theme.CoolPalette
import com.xiaomicalendar.lock.ui.theme.LocalAuroraTokens
import com.xiaomicalendar.lock.ui.theme.NunitoRoundedFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private enum class AuroraTab(val label: String, val header: String, val icon: ImageVector) {
    HOME("Hôm nay", "KLock Hôm Nay", Icons.Rounded.NightsStay),
    LUNAR("Lịch Âm", "Lịch Âm Việt Nam", Icons.Rounded.CalendarMonth),
    WALLPAPER("Hình nền", "Hình Nền & Vân Tay", Icons.Rounded.Image),
    SYSTEM("Hệ thống", "Cài Đặt Hệ Thống", Icons.Rounded.Tune)
}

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
    var lunarMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedLunarDay by remember { mutableStateOf(today) }
    var deviceCalendars by remember { mutableStateOf<List<DeviceCalendar>>(emptyList()) }
    var todayEventCount by remember { mutableIntStateOf(0) }
    var pickingSlot by remember { mutableIntStateOf(0) }

    var hasCalendarPerm by remember { mutableStateOf(calendarRepo.hasCalendarPermission()) }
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
                hasOverlayPerm = XiaomiHyperOsHelper.isOverlayPermissionGranted(context)
                hasBatteryOptIgnored = XiaomiHyperOsHelper.isBatteryOptimizationIgnored(context)
                hasLocationPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCalendarPerm = result[Manifest.permission.READ_CALENDAR] ?: calendarRepo.hasCalendarPermission()
        hasLocationPerm = result[Manifest.permission.ACCESS_COARSE_LOCATION] ?: hasLocationPerm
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

    LaunchedEffect(hasCalendarPerm, settings.disabledCalendarIds) {
        if (hasCalendarPerm) {
            val loaded = withContext(Dispatchers.IO) {
                val cals = calendarRepo.getDeviceCalendars()
                val evs = calendarRepo.getEventsForMonth(YearMonth.from(today), settings.disabledCalendarIds)
                cals to (evs[today]?.size ?: 0)
            }
            deviceCalendars = loaded.first
            todayEventCount = loaded.second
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
                                            text = "$todayEventCount sự kiện Google Calendar · Loang màu tự động",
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
                                                    triggerWakeAnim = true,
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
                                            .border(0.dp, Color.Transparent)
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
                            // 7-day Rhythm Card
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
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            // Cobalt Badge Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .clickable { activeTab = AuroraTab.LUNAR }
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
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Lịch Âm Việt Nam & Widget", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    Text("Xem Can Chi, ngày lễ VN và thêm widget màn chính", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CoolPalette.Cobalt)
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
                                    modifier = Modifier.weight(1f),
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
                                        Text("Tránh vân tay", color = tokens.muted, fontSize = 10.5.sp, fontFamily = NunitoRoundedFamily)
                                        Text("${settings.fodHeightDp} dp", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                                    }
                                }
                            }
                        }
                    }

                    AuroraTab.LUNAR -> {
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
                                        SmallNavPill("«", tokens) { lunarMonth = lunarMonth.minusYears(1) }
                                        SmallNavPill("‹", tokens) { lunarMonth = lunarMonth.minusMonths(1) }
                                    }
                                    Text(
                                        text = "Tháng ${lunarMonth.monthValue}, ${lunarMonth.year}",
                                        color = tokens.ink,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NunitoRoundedFamily
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SmallNavPill("›", tokens) { lunarMonth = lunarMonth.plusMonths(1) }
                                        SmallNavPill("»", tokens) { lunarMonth = lunarMonth.plusYears(1) }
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
                                val cells = remember(lunarMonth) { buildMonthGrid(lunarMonth) }
                                cells.chunked(7).forEach { week ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        week.forEachIndexed { colIdx, d ->
                                            val inMonth = d.monthValue == lunarMonth.monthValue
                                            val lunar = remember(d) { VietnameseLunarCalendar.convertSolarToLunar(d) }
                                            val hol = remember(d, lunar) { VietnameseLunarCalendar.getVietnamHoliday(d, lunar) }
                                            val isSel = d == selectedLunarDay
                                            val isSpec = lunar.day == 1 || lunar.day == 15
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSel) Color(0xFF14254A) else Color.Transparent)
                                                    .alpha(if (inMonth) 1f else 0.30f)
                                                    .clickable {
                                                        selectedLunarDay = d
                                                        lunarMonth = YearMonth.from(d)
                                                    }
                                                    .padding(vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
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
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = NunitoRoundedFamily,
                                                    color = when {
                                                        isSel -> Color(0xFFBFDBFE)
                                                        isSpec -> Color(0xFFD97706)
                                                        else -> tokens.muted
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            val lunar = remember(selectedLunarDay) { VietnameseLunarCalendar.convertSolarToLunar(selectedLunarDay) }
                            val cc = remember(lunar) { VietnameseLunarCalendar.getCanChi(lunar) }
                            val hol = remember(selectedLunarDay, lunar) { VietnameseLunarCalendar.getVietnamHoliday(selectedLunarDay, lunar) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.cardBg)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("CHI TIẾT CAN CHI & LỄ VN", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = tokens.muted, fontFamily = NunitoRoundedFamily)
                                    if (hol != null) {
                                        Text(
                                            text = hol,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE11D48),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0x26E11D48))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(
                                            text = "${VietnameseLunarCalendar.vietnameseWeekday(selectedLunarDay.dayOfWeek.value)}, ${selectedLunarDay.dayOfMonth}/${selectedLunarDay.monthValue}/${selectedLunarDay.year}",
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.ink,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                        Text(
                                            text = "Ngày ${lunar.day} Tháng ${lunar.month}${if (lunar.isLeap) " (Nhuận)" else ""} Âm lịch",
                                            fontSize = 12.sp,
                                            color = tokens.ink2,
                                            fontFamily = NunitoRoundedFamily
                                        )
                                    }
                                    MoonOrb(lunarDay = lunar.day, sizeDp = 32)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CanChiTile("Năm", cc.year, tokens, Modifier.weight(1f))
                                    CanChiTile("Tháng", cc.month, tokens, Modifier.weight(1f))
                                    CanChiTile("Ngày", cc.day, tokens, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    AuroraTab.WALLPAPER -> {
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
                                    Text("Vuốt ngang trên ảnh nền để đổi · Màu tự loang xuống kính lịch", color = tokens.muted, fontSize = 11.sp, fontFamily = NunitoRoundedFamily)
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

                    AuroraTab.SYSTEM -> {
                        item {
                            // Light / Dark / System Mode strictly for In-App UI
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
                            // Lock Screen service switch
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
                            // Permissions & HyperOS Shortcuts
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
                                PermissionRow("Đọc Google Calendar", hasCalendarPerm, tokens) {
                                    val perms = buildList {
                                        add(Manifest.permission.READ_CALENDAR)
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
                            // Weather city selector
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
}

@Composable
private fun SmallNavPill(label: String, tokens: com.xiaomicalendar.lock.ui.theme.AuroraTokens, onClick: () -> Unit) {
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
private fun CanChiTile(label: String, value: String, tokens: com.xiaomicalendar.lock.ui.theme.AuroraTokens, modifier: Modifier = Modifier) {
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
private fun PermissionRow(label: String, granted: Boolean, tokens: com.xiaomicalendar.lock.ui.theme.AuroraTokens, onClick: () -> Unit) {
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
private fun SmallActionButton(label: String, tokens: com.xiaomicalendar.lock.ui.theme.AuroraTokens, modifier: Modifier = Modifier, onClick: () -> Unit) {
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
