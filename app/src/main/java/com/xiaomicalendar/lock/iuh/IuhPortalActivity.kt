package com.xiaomicalendar.lock.iuh

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.xiaomicalendar.lock.calendar.CalendarRepository
import com.xiaomicalendar.lock.calendar.DeviceCalendar
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.KLockRuntimeCache
import com.xiaomicalendar.lock.data.SettingsRepository
import com.xiaomicalendar.lock.ui.theme.CoolPalette
import com.xiaomicalendar.lock.ui.theme.NunitoRoundedFamily
import com.xiaomicalendar.lock.ui.theme.XiaomiCalendarTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import kotlin.coroutines.resume

class IuhPortalActivity : ComponentActivity() {

    private var webViewRef: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)

        setContent {
            val settingsRepo = remember { SettingsRepository(applicationContext) }
            val settings by settingsRepo.settingsFlow.collectAsState(initial = KLockRuntimeCache.settings ?: AppSettings())
            XiaomiCalendarTheme(themeMode = settings.appThemeMode) {
                IuhPortalScreen(
                    settings = settings,
                    settingsRepo = settingsRepo,
                    onBindWebView = { wv -> webViewRef = wv },
                    onClose = { finish() }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        webViewRef?.destroy()
        webViewRef = null
        super.onDestroy()
    }

    companion object {
        const val IUH_SCHEDULE_URL = "https://sv.iuh.edu.vn/lich-theo-tuan.html"
        private const val TOTAL_WEEKS = 16
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun IuhPortalScreen(
    settings: AppSettings,
    settingsRepo: SettingsRepository,
    onBindWebView: (WebView) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val calendarRepo = remember { CalendarRepository(context) }

    var webView by remember { mutableStateOf<WebView?>(null) }
    var writableCalendars by remember { mutableStateOf<List<DeviceCalendar>>(emptyList()) }
    var selectedCalId by remember { mutableStateOf(settings.iuhTargetCalendarId) }
    var calMenuExpanded by remember { mutableStateOf(false) }

    var pageProgress by remember { mutableIntStateOf(0) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncWeekStep by remember { mutableIntStateOf(0) }
    var statusText by remember {
        mutableStateOf("Đăng nhập sv.iuh.edu.vn (phiên được lưu tự động) rồi bấm \"Đồng bộ 16 tuần\".")
    }

    LaunchedEffect(Unit) {
        val cals = withContext(Dispatchers.IO) { calendarRepo.getWritableCalendars() }
        writableCalendars = cals
        if (selectedCalId < 0L || cals.none { it.id == selectedCalId }) {
            val firstId = cals.firstOrNull()?.id ?: -1L
            selectedCalId = firstId
            if (firstId >= 0L) settingsRepo.setIuhTargetCalendarId(firstId)
        }
    }

    LaunchedEffect(settings.iuhTargetCalendarId) {
        if (settings.iuhTargetCalendarId >= 0L) {
            selectedCalId = settings.iuhTargetCalendarId
        }
    }

    suspend fun evalJs(wv: WebView, script: String): String =
        suspendCancellableCoroutine { cont ->
            wv.evaluateJavascript(script) { result ->
                if (cont.isActive) cont.resume(result ?: "")
            }
        }

    fun start16WeekSync() {
        val wv = webView ?: return
        if (isSyncing) return
        if (!calendarRepo.hasCalendarPermission() || !calendarRepo.hasWriteCalendarPermission()) {
            Toast.makeText(context, "Vui lòng cấp quyền Đọc & Ghi Google Calendar trong tab Hệ thống trước.", Toast.LENGTH_LONG).show()
            return
        }
        if (selectedCalId < 0L) {
            Toast.makeText(context, "Chưa chọn được lịch Google Calendar đích có quyền ghi.", Toast.LENGTH_LONG).show()
            return
        }

        scope.launch {
            isSyncing = true
            syncWeekStep = 0
            statusText = "Đang kiểm tra bảng lịch tuần trên sv.iuh.edu.vn..."

            val allSessions = mutableListOf<IuhParsedSession>()
            var minDate: LocalDate? = null
            var maxDate: LocalDate? = null
            var weeksScanned = 0

            val firstJson = evalJs(wv, IuhScheduleParser.EXTRACT_WEEK_JS)
            var currentWeek = IuhScheduleParser.parseWeekJson(firstJson)

            if (!currentWeek.hasTable) {
                isSyncing = false
                statusText = "Chưa thấy bảng Lịch theo tuần — hãy đăng nhập rồi mở mục Lịch theo tuần trước nhé."
                Toast.makeText(context, "Chưa mở trang Lịch theo tuần!", Toast.LENGTH_SHORT).show()
                return@launch
            }

            for (weekIdx in 1..16) {
                syncWeekStep = weekIdx
                statusText = "Đang quét tuần $weekIdx/16..."
                weeksScanned = weekIdx
                allSessions.addAll(currentWeek.sessions)
                currentWeek.weekStartDate?.let { d ->
                    if (minDate == null || d.isBefore(minDate)) minDate = d
                }
                currentWeek.weekEndDate?.let { d ->
                    if (maxDate == null || d.isAfter(maxDate)) maxDate = d
                }

                if (weekIdx == 16) break

                val prevStart = currentWeek.weekStartDate
                val clickResult = evalJs(wv, IuhScheduleParser.CLICK_NEXT_WEEK_JS)
                if (clickResult.contains("not_found")) break

                // Wait for the portal AJAX/reload to advance the week header date
                var advanced: IuhWeekParseResult? = null
                repeat(16) {
                    delay(260L)
                    val probeJson = evalJs(wv, IuhScheduleParser.EXTRACT_WEEK_JS)
                    val probe = IuhScheduleParser.parseWeekJson(probeJson)
                    if (probe.hasTable && probe.weekStartDate != null && probe.weekStartDate != prevStart) {
                        advanced = probe
                        return@repeat
                    }
                }
                if (advanced == null) break
                currentWeek = advanced!!
            }

            statusText = "Đang ghi & đồng bộ vào Google Calendar..."
            val rangeStart = minDate ?: LocalDate.now()
            val rangeEnd = maxDate ?: rangeStart.plusWeeks(16)

            val summary = withContext(Dispatchers.IO) {
                val res = calendarRepo.syncIuhSchedule(
                    calendarId = selectedCalId,
                    startDate = rangeStart,
                    endDate = rangeEnd,
                    weeksScanned = weeksScanned,
                    parsedSessions = allSessions
                )
                val thisMonth = YearMonth.now()
                KLockRuntimeCache.eventsMonth = thisMonth
                KLockRuntimeCache.eventsMap = calendarRepo.getEventsForMonth(
                    thisMonth,
                    settings.disabledCalendarIds
                )
                res
            }

            try {
                CookieManager.getInstance().flush()
            } catch (_: Exception) {
            }

            isSyncing = false
            syncWeekStep = 0
            statusText = summary.formatVietnamese()
            Toast.makeText(context, summary.formatVietnamese(), Toast.LENGTH_LONG).show()
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val selectedCal = writableCalendars.firstOrNull { it.id == selectedCalId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C152B))
            .padding(bottom = navBarBottom)
    ) {
        // Aurora Top Control Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF0C152B), Color(0xFF1A2F5D)))
                )
                .padding(top = statusBarTop + 6.dp, start = 12.dp, end = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Quay lại", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text(
                            text = "Cổng Sinh Viên IUH",
                            color = Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily
                        )
                        Text(
                            text = "sv.iuh.edu.vn · Lưu phiên tự động",
                            color = Color(0xFFBFDBFE),
                            fontSize = 10.sp,
                            fontFamily = NunitoRoundedFamily
                        )
                    }
                }

                // Quick button back to weekly schedule URL
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable {
                            webView?.loadUrl(IuhPortalActivity.IUH_SCHEDULE_URL)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("Lịch tuần", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoRoundedFamily)
                    }
                }
            }

            // Target Calendar Dropdown + Sync 16 Weeks Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                            .clickable { calMenuExpanded = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(selectedCal?.color ?: 0xFF60A5FA.toInt()))
                            )
                            Text(
                                text = selectedCal?.displayName ?: "Chọn lịch đích",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = NunitoRoundedFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    DropdownMenu(
                        expanded = calMenuExpanded,
                        onDismissRequest = { calMenuExpanded = false }
                    ) {
                        writableCalendars.forEach { cal ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(cal.color)))
                                        Column {
                                            Text(cal.displayName, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, fontFamily = NunitoRoundedFamily)
                                            if (cal.accountName.isNotBlank()) {
                                                Text(cal.accountName, fontSize = 10.sp, color = Color.Gray, fontFamily = NunitoRoundedFamily)
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    calMenuExpanded = false
                                    selectedCalId = cal.id
                                    scope.launch { settingsRepo.setIuhTargetCalendarId(cal.id) }
                                }
                            )
                        }
                    }
                }

                // Sync 16 weeks button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSyncing) Color(0xFF475569) else CoolPalette.Cobalt)
                        .clickable(enabled = !isSyncing) { start16WeekSync() }
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (isSyncing) "Tuần $syncWeekStep/16" else "Đồng bộ 16 tuần",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                }
            }

            // Status / Progress strip
            Text(
                text = statusText,
                color = Color(0xFFE2EAFC),
                fontSize = 10.5.sp,
                fontFamily = NunitoRoundedFamily,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (isSyncing) {
                LinearProgressIndicator(
                    progress = { (syncWeekStep / 16f).coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = Color(0xFF60A5FA),
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
            } else if (pageProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { pageProgress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.5.dp).clip(CircleShape),
                    color = Color(0xFF93C5FD),
                    trackColor = Color.White.copy(alpha = 0.15f)
                )
            }
        }

        // Persistent WebView for sv.iuh.edu.vn
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.White),
            factory = { ctx ->
                WebView(ctx).apply {
                    val cm = CookieManager.getInstance()
                    cm.setAcceptCookie(true)
                    cm.setAcceptThirdPartyCookies(this, true)

                    this.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            pageProgress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            try {
                                CookieManager.getInstance().flush()
                            } catch (_: Exception) {
                            }
                        }
                    }

                    loadUrl(IuhPortalActivity.IUH_SCHEDULE_URL)
                    webView = this
                    onBindWebView(this)
                }
            }
        )
    }
}
