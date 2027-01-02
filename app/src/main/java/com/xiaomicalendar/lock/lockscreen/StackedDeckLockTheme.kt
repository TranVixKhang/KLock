package com.xiaomicalendar.lock.lockscreen

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.xiaomicalendar.lock.calendar.CalendarEventItem
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.KLockRuntimeCache
import com.xiaomicalendar.lock.data.MotivationalQuote
import com.xiaomicalendar.lock.data.MotivationalQuotes
import com.xiaomicalendar.lock.data.StackedDeckColors
import com.xiaomicalendar.lock.data.WeatherSnapshot
import com.xiaomicalendar.lock.data.contrastingInkColor
import com.xiaomicalendar.lock.data.isLightColor
import com.xiaomicalendar.lock.lunar.LunarDate
import com.xiaomicalendar.lock.lunar.VietnameseLunarCalendar
import com.xiaomicalendar.lock.ui.theme.ClockCondensedFamily
import com.xiaomicalendar.lock.ui.theme.CoolPalette
import com.xiaomicalendar.lock.ui.theme.NunitoRoundedFamily
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

private val StackedDeckEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
internal fun StackedDeckLockTheme(
    settings: AppSettings,
    wakeToken: Long,
    refreshToken: Long,
    today: LocalDate,
    currentMonth: YearMonth,
    nowTime: LocalTime,
    weather: WeatherSnapshot,
    eventsMap: Map<LocalDate, List<CalendarEventItem>>,
    isSyncingCalendar: Boolean,
    syncStatusBadge: String?,
    spinAngle: Float,
    onSyncCalendar: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onOpenWeather: () -> Unit,
    onFingerprintHandoff: () -> Unit,
    onDismissForAction: () -> Unit
) {
    val context = LocalContext.current
    val colors = settings.stackedDeckColors

    var isExpanded by remember { mutableStateOf(false) }
    var quoteState by remember { mutableStateOf(MotivationalQuotes.randomQuote()) }

    LaunchedEffect(wakeToken, refreshToken) {
        isExpanded = false
        quoteState = MotivationalQuotes.randomQuote(excludeIndex = quoteState.first)
    }

    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = tween(durationMillis = 380, easing = StackedDeckEasing),
        label = "stackedDeckExpand"
    )
    val utilityProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = 420,
            delayMillis = if (isExpanded) 55 else 0,
            easing = StackedDeckEasing
        ),
        label = "stackedDeckUtility"
    )

    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val todayEvents = eventsMap[today].orEmpty()
    val todayLunar = remember(today) { VietnameseLunarCalendar.convertSolarToLunar(today) }
    val weekdayText = remember(today) { VietnameseLunarCalendar.vietnameseWeekday(today.dayOfWeek.value) }
    val clockText = remember(nowTime.hour, nowTime.minute) {
        String.format(Locale.US, "%02d:%02d", nowTime.hour, nowTime.minute)
    }

    // Layer 0 — Base Backdrop
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(colors.baseColor))
    ) {
        val baseImageUri = settings.stackedDeckBaseImageUri
        if (!baseImageUri.isNullOrBlank()) {
            CachedDeckImage(
                uriString = baseImageUri,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            HardwareMinimalBackdropCanvas(
                baseColorArgb = colors.baseColor,
                fodHeightDp = settings.fodHeightDp.dp,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Main vertical container: Deck Area above FOD + dedicated FOD Clearance Zone at bottom
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarPadding + 6.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val deckHeight = maxHeight
                val expandedClockHeight = if (deckHeight < 480.dp) 76.dp else 84.dp
                val collapsedClockHeight = (deckHeight * 0.58f)
                    .coerceIn(250.dp, 460.dp)
                    .coerceAtMost((deckHeight - 20.dp).coerceAtLeast(expandedClockHeight))
                val clockCardHeight = lerp(collapsedClockHeight, expandedClockHeight, expandProgress)

                val cardGap = 8.dp
                val bottomBreathing = 6.dp
                val utilityCardHeight = if (deckHeight < 540.dp) 96.dp else 104.dp
                val calendarCardHeight = (
                    deckHeight - expandedClockHeight - utilityCardHeight - cardGap * 2 - bottomBreathing
                ).coerceAtLeast(0.dp)

                // Empty backdrop tap target (above FOD, including side margins) toggles expand/collapse
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            isExpanded = !isExpanded
                        }
                )

                // Layer 3 — Utility Card (staggered slide-down behind Calendar & Clock)
                if (utilityProgress > 0.01f) {
                    StackedUtilityCard(
                        colors = colors,
                        quote = quoteState.second,
                        weather = weather,
                        onRotateQuote = {
                            quoteState = MotivationalQuotes.randomQuote(excludeIndex = quoteState.first)
                        },
                        onOpenWeather = onOpenWeather,
                        onLaunchCamera = {
                            launchSecureCamera(context, onDismissForAction)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp)
                            .padding(bottom = bottomBreathing)
                            .fillMaxWidth()
                            .height(utilityCardHeight)
                            .zIndex(1f)
                            .graphicsLayer {
                                translationY = -44.dp.toPx() * (1f - utilityProgress)
                                val scale = 0.94f + 0.06f * utilityProgress
                                scaleX = scale
                                scaleY = scale
                                alpha = utilityProgress
                            }
                    )
                }

                // Layer 2 — Calendar Card (slides out from behind Top Clock Card)
                if (expandProgress > 0.01f && calendarCardHeight > 48.dp) {
                    StackedCalendarCard(
                        colors = colors,
                        today = today,
                        currentMonth = currentMonth,
                        eventsMap = eventsMap,
                        todayEventsCount = todayEvents.size,
                        isSyncingCalendar = isSyncingCalendar,
                        syncStatusBadge = syncStatusBadge,
                        spinAngle = spinAngle,
                        cardHeight = calendarCardHeight,
                        onSyncCalendar = onSyncCalendar,
                        onSelectDay = onSelectDay,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 12.dp)
                            .padding(top = expandedClockHeight + cardGap)
                            .fillMaxWidth()
                            .height(calendarCardHeight)
                            .zIndex(2f)
                            .graphicsLayer {
                                translationY = -36.dp.toPx() * (1f - expandProgress)
                                val scale = 0.96f + 0.04f * expandProgress
                                scaleX = scale
                                scaleY = scale
                                alpha = expandProgress
                            }
                    )
                }

                // Layer 1 — Top Clock Card (front-most card in the deck)
                StackedClockCard(
                    colors = colors,
                    clockImageUri = settings.stackedDeckClockImageUri,
                    clockText = clockText,
                    weekdayText = weekdayText,
                    today = today,
                    todayLunar = todayLunar,
                    expandProgress = expandProgress,
                    onToggleExpand = { isExpanded = !isExpanded },
                    onSelectToday = { onSelectDay(today) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth()
                        .height(clockCardHeight)
                        .zIndex(3f)
                )
            }

            // Dedicated FOD Clearance Zone — always unobstructed in both collapsed & expanded states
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

@Composable
private fun CachedDeckImage(
    uriString: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var cachedBitmap by remember(uriString) {
        mutableStateOf(KLockRuntimeCache.getCachedWallpaper(uriString))
    }
    LaunchedEffect(uriString) {
        if (cachedBitmap == null) {
            cachedBitmap = KLockRuntimeCache.getOrDecodeWallpaper(context, uriString)
        }
    }
    val bmp = cachedBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = Uri.parse(uriString),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
private fun HardwareMinimalBackdropCanvas(
    baseColorArgb: Long,
    fodHeightDp: Dp,
    modifier: Modifier = Modifier
) {
    val isLight = isLightColor(baseColorArgb)
    val lineColor = if (isLight) Color(0xFF14181A) else Color(0xFFF5F7FA)
    val highlightColor = if (isLight) Color.White else Color.Black

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val fodPx = fodHeightDp.toPx()
        val safeBottomY = (h - fodPx - 14.dp.toPx()).coerceAtLeast(h * 0.62f)
        val dividerY = (h * 0.60f).coerceAtMost(safeBottomY - 96.dp.toPx()).coerceAtLeast(h * 0.50f)
        val sideInset = 18.dp.toPx()
        val strokePx = 0.85.dp.toPx()

        // Subtle matte hardware surface gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    highlightColor.copy(alpha = if (isLight) 0.04f else 0.06f),
                    Color.Transparent,
                    lineColor.copy(alpha = 0.04f)
                )
            )
        )

        // Horizontal machined hairline divider
        drawLine(
            color = lineColor.copy(alpha = 0.10f),
            start = Offset(sideInset, dividerY),
            end = Offset(w - sideInset, dividerY),
            strokeWidth = strokePx
        )
        drawLine(
            color = highlightColor.copy(alpha = 0.06f),
            start = Offset(sideInset, dividerY + strokePx),
            end = Offset(w - sideInset, dividerY + strokePx),
            strokeWidth = strokePx * 0.7f
        )

        // Vertical lower-half panel split
        val centerX = w * 0.5f
        drawLine(
            color = lineColor.copy(alpha = 0.09f),
            start = Offset(centerX, dividerY),
            end = Offset(centerX, safeBottomY),
            strokeWidth = strokePx
        )

        // Minimal hardware registration crosshair in left lower quadrant
        val leftCenterX = sideInset + (centerX - sideInset) * 0.5f
        val lowerMidY = (dividerY + safeBottomY) * 0.5f
        val tickArm = 7.dp.toPx()
        drawLine(
            color = lineColor.copy(alpha = 0.10f),
            start = Offset(leftCenterX - tickArm, lowerMidY),
            end = Offset(leftCenterX + tickArm, lowerMidY),
            strokeWidth = strokePx
        )
        drawLine(
            color = lineColor.copy(alpha = 0.10f),
            start = Offset(leftCenterX, lowerMidY - tickArm),
            end = Offset(leftCenterX, lowerMidY + tickArm),
            strokeWidth = strokePx
        )

        // Recessed 6x6 dot-matrix grille in right lower quadrant
        val rightSpanW = (w - sideInset) - centerX
        val lowerSpanH = (safeBottomY - dividerY).coerceAtLeast(48.dp.toPx())
        val gridSpan = minOf(rightSpanW * 0.62f, lowerSpanH * 0.68f).coerceIn(54.dp.toPx(), 132.dp.toPx())
        val gridCenterX = centerX + rightSpanW * 0.5f
        val gridStartX = gridCenterX - gridSpan * 0.5f
        val gridStartY = lowerMidY - gridSpan * 0.5f
        val step = gridSpan / 5f
        val dotRadius = 1.75.dp.toPx()
        val bevelOffset = 0.6.dp.toPx()

        for (row in 0 until 6) {
            for (col in 0 until 6) {
                val cx = gridStartX + col * step
                val cy = gridStartY + row * step
                drawCircle(
                    color = highlightColor.copy(alpha = 0.06f),
                    radius = dotRadius,
                    center = Offset(cx, cy + bevelOffset)
                )
                drawCircle(
                    color = lineColor.copy(alpha = 0.11f),
                    radius = dotRadius,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

@Composable
private fun StackedClockCard(
    colors: StackedDeckColors,
    clockImageUri: String?,
    clockText: String,
    weekdayText: String,
    today: LocalDate,
    todayLunar: LunarDate,
    expandProgress: Float,
    onToggleExpand: () -> Unit,
    onSelectToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(28.dp)
    val clockBg = Color(colors.clockCardColor)
    val accentColor = Color(colors.clockAccentColor)
    val clockTextColor = Color(colors.clockTextColor)

    val collapsedAlpha = (1f - expandProgress * 1.85f).coerceIn(0f, 1f)
    val expandedAlpha = ((expandProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .shadow(elevation = 10.dp, shape = cardShape, clip = false)
            .clip(cardShape)
            .background(clockBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleExpand
            )
    ) {
        if (!clockImageUri.isNullOrBlank()) {
            CachedDeckImage(
                uriString = clockImageUri,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.16f),
                                Color.Black.copy(alpha = 0.38f)
                            )
                        )
                    )
            )
        }

        // Collapsed tall layout
        if (collapsedAlpha > 0.01f) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .graphicsLayer {
                        alpha = collapsedAlpha
                        translationY = -14.dp.toPx() * expandProgress
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(clockTextColor.copy(alpha = 0.10f))
                        .border(0.8.dp, clockTextColor.copy(alpha = 0.18f), CircleShape)
                        .clickable { onSelectToday() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$weekdayText, ${today.dayOfMonth} Th${today.monthValue}",
                        color = clockTextColor.copy(alpha = 0.94f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .size(3.5.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = "${todayLunar.day}/${todayLunar.month}${if (todayLunar.isLeap) "N" else ""} ÂL",
                        color = clockTextColor.copy(alpha = 0.76f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1
                    )
                }

                StretchedCondensedClock(
                    clockText = clockText,
                    color = clockTextColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                // Subtle 3-dot expand cue in clockAccentColor
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.85f))
                        )
                    }
                }
            }
        }

        // Expanded compact horizontal header
        if (expandedAlpha > 0.01f) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .graphicsLayer {
                        alpha = expandedAlpha
                        translationY = 10.dp.toPx() * (1f - expandProgress)
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectToday() }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$weekdayText, ${today.dayOfMonth} Tháng ${today.monthValue}",
                        color = clockTextColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${todayLunar.day}/${todayLunar.month}${if (todayLunar.isLeap) " Nhuận" else ""} Âm lịch",
                        color = clockTextColor.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = clockText,
                        color = clockTextColor,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = ClockCondensedFamily,
                        letterSpacing = 1.sp,
                        lineHeight = 36.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.90f))
                            )
                        }
                    }
                }
            }
        }

        // Crisp outer accent border drawn above image/scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.5.dp, accentColor, cardShape)
        )
    }
}

@Composable
private fun StretchedCondensedClock(
    clockText: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val availW = constraints.maxWidth.toFloat()
        val availH = constraints.maxHeight.toFloat()
        if (availW <= 1f || availH <= 1f) return@BoxWithConstraints

        val textMeasurer = rememberTextMeasurer()
        val refStyle = remember {
            TextStyle(
                fontFamily = ClockCondensedFamily,
                fontWeight = FontWeight.Black,
                fontSize = 100.sp,
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            )
        }
        val refLayout = remember(textMeasurer, clockText, refStyle) {
            textMeasurer.measure(
                text = clockText,
                style = refStyle,
                maxLines = 1,
                softWrap = false
            )
        }

        val refW = refLayout.size.width.toFloat().coerceAtLeast(1f)
        val refH = refLayout.size.height.toFloat().coerceAtLeast(1f)
        val refBaseline = refLayout.firstBaseline.coerceIn(refH * 0.65f, refH)
        val refInkH = (refBaseline * 0.84f).coerceAtLeast(refH * 0.62f)

        val targetW = availW * 0.92f
        val targetInkH = availH * 0.80f

        val fontSizeSp = (100f * (targetW / refW)).coerceIn(28f, 360f)
        val scaleFromRef = fontSizeSp / 100f
        val renderedW = refW * scaleFromRef
        val renderedInkH = refInkH * scaleFromRef
        val renderedLineH = refH * scaleFromRef
        val renderedDescent = (refH - refBaseline) * scaleFromRef

        val safeScaleX = (targetW / renderedW).coerceAtMost(1.0f)
        val desiredScaleY = (targetInkH / renderedInkH).coerceIn(0.60f, 2.0f)
        val maxSafeScaleY = ((availH * 1.12f) / renderedLineH).coerceAtLeast(0.55f)
        val finalScaleY = desiredScaleY.coerceAtMost(maxSafeScaleY)
        val opticalOffsetY = renderedDescent * finalScaleY * 0.35f

        Text(
            text = clockText,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            style = refStyle.copy(fontSize = fontSizeSp.sp),
            modifier = Modifier
                .wrapContentSize(unbounded = true)
                .graphicsLayer {
                    scaleX = safeScaleX
                    scaleY = finalScaleY
                    translationY = opticalOffsetY
                }
        )
    }
}

@Composable
private fun StackedCalendarCard(
    colors: StackedDeckColors,
    today: LocalDate,
    currentMonth: YearMonth,
    eventsMap: Map<LocalDate, List<CalendarEventItem>>,
    todayEventsCount: Int,
    isSyncingCalendar: Boolean,
    syncStatusBadge: String?,
    spinAngle: Float,
    cardHeight: Dp,
    onSyncCalendar: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(24.dp)
    val cardBg = Color(colors.calendarCardColor)
    val isLight = isLightColor(colors.calendarCardColor)
    val ink = Color(contrastingInkColor(colors.calendarCardColor))
    val inkSecondary = ink.copy(alpha = 0.66f)
    val inkMuted = ink.copy(alpha = 0.48f)
    val chipBg = if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.10f)
    val chipBorder = if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.16f)
    val sundayColor = if (isLight) CoolPalette.SundayRed else Color(0xFFFF7B89)
    val lunarSpecialColor = if (isLight) CoolPalette.LunarAmber else Color(0xFFFBBF24)
    val accentColor = Color(colors.clockAccentColor)

    val cells = remember(currentMonth) { buildMonthCells(currentMonth) }
    val rows = remember(cells) { cells.chunked(7) }
    val cellLunars = remember(cells) {
        cells.associateWith { VietnameseLunarCalendar.convertSolarToLunar(it) }
    }
    val showEventChip = cardHeight >= 380.dp && rows.size <= 5

    Column(
        modifier = modifier
            .shadow(elevation = 8.dp, shape = cardShape, clip = false)
            .clip(cardShape)
            .background(cardBg)
            .border(1.dp, ink.copy(alpha = 0.10f), cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        // Header row: Month title + Sync button + Today events badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tháng ${currentMonth.monthValue}, ${currentMonth.year}",
                color = ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NunitoRoundedFamily,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(chipBg)
                    .border(0.8.dp, chipBorder, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(chipBg)
                        .border(0.8.dp, chipBorder, CircleShape)
                        .clickable { onSyncCalendar() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Cập nhật Google Calendar ngay",
                        tint = if (isSyncingCalendar) accentColor else ink,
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
                        .background(chipBg)
                        .border(0.8.dp, chipBorder, CircleShape)
                        .clickable { onSelectDay(today) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isSyncingCalendar) accentColor else CoolPalette.SyncGreen)
                    )
                    Text(
                        text = syncStatusBadge
                            ?: if (todayEventsCount > 0) "$todayEventsCount lịch hôm nay" else "Hôm nay",
                        color = ink,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1
                    )
                }
            }
        }

        // Weekday header: T2 .. CN
        val weekDays = remember { listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN") }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            weekDays.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    color = if (idx == 6) sundayColor else inkSecondary
                )
            }
        }

        // Full 7-column month grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    week.forEachIndexed { colIdx, date ->
                        val inMonth = date.monthValue == currentMonth.monthValue
                        val isToday = date == today
                        val isSun = colIdx == 6
                        val lunar = cellLunars[date]
                        val evs = if (inMonth) eventsMap[date].orEmpty() else emptyList()

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .alpha(if (inMonth) 1f else 0.26f)
                                .clickable(enabled = inMonth) { onSelectDay(date) }
                                .padding(horizontal = 1.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.5.dp)
                        ) {
                            // Solar day with today highlight ring in clockAccentColor
                            Box(
                                modifier = Modifier
                                    .size(width = 23.dp, height = 20.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isToday) {
                                            Modifier
                                                .background(accentColor.copy(alpha = 0.16f))
                                                .border(1.5.dp, accentColor, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${date.dayOfMonth}",
                                    fontSize = 10.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                                    fontFamily = NunitoRoundedFamily,
                                    color = when {
                                        isToday -> ink
                                        isSun -> sundayColor
                                        else -> ink
                                    }
                                )
                            }

                            // Compact Lunar day
                            if (lunar != null) {
                                val lunarLabel = VietnameseLunarCalendar.formatCompactLunar(lunar)
                                val isSpecialLunar = lunar.day == 1 || lunar.day == 15
                                Text(
                                    text = lunarLabel,
                                    fontSize = 7.5.sp,
                                    lineHeight = 9.sp,
                                    fontWeight = if (isSpecialLunar) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = NunitoRoundedFamily,
                                    color = if (isSpecialLunar) lunarSpecialColor else inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }

                            // Event chip or colored dots
                            if (evs.isNotEmpty()) {
                                if (showEventChip) {
                                    val firstEv = evs.first()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .background(chipBg)
                                            .padding(horizontal = 3.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(Color(firstEv.color))
                                        )
                                        Text(
                                            text = firstEv.title,
                                            fontSize = 6.5.sp,
                                            lineHeight = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily,
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                    if (evs.size > 1) {
                                        EventDotsRow(
                                            events = evs.drop(1),
                                            overflowInk = inkSecondary
                                        )
                                    }
                                } else {
                                    EventDotsRow(
                                        events = evs,
                                        overflowInk = inkSecondary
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

@Composable
private fun EventDotsRow(
    events: List<CalendarEventItem>,
    overflowInk: Color
) {
    val visibleDots = events.take(3)
    val overflow = events.size - visibleDots.size
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visibleDots.forEach { ev ->
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(Color(ev.color))
            )
        }
        if (overflow > 0) {
            Text(
                text = "+$overflow",
                fontSize = 6.5.sp,
                lineHeight = 7.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoRoundedFamily,
                color = overflowInk
            )
        }
    }
}

@Composable
private fun StackedUtilityCard(
    colors: StackedDeckColors,
    quote: MotivationalQuote,
    weather: WeatherSnapshot,
    onRotateQuote: () -> Unit,
    onOpenWeather: () -> Unit,
    onLaunchCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(22.dp)
    val cardBg = Color(colors.utilityCardColor)
    val isLight = isLightColor(colors.utilityCardColor)
    val ink = Color(contrastingInkColor(colors.utilityCardColor))
    val inkSecondary = ink.copy(alpha = 0.68f)
    val pillBg = if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.10f)
    val pillBorder = if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.16f)
    val accentColor = Color(colors.clockAccentColor)
    val accentInk = Color(contrastingInkColor(colors.clockAccentColor))

    Column(
        modifier = modifier
            .shadow(elevation = 8.dp, shape = cardShape, clip = false)
            .clip(cardShape)
            .background(cardBg)
            .border(1.dp, ink.copy(alpha = 0.12f), cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Motivational Quote (tap to rotate immediately)
        AnimatedContent(
            targetState = quote,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "stackedDeckQuote",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onRotateQuote() }
        ) { currentQuote ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "“${currentQuote.text}”",
                    color = ink,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "— ${currentQuote.author}",
                    color = inkSecondary,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Bottom Utility Row: Live Weather Pill + Accent Camera Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(0.8.dp, pillBorder, CircleShape)
                    .clickable { onOpenWeather() }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = weatherVector(weather.code, weather.isDay),
                    contentDescription = "Thời tiết",
                    tint = if (weather.code <= 2 && weather.isDay && !isLight) Color(0xFFFDE68A) else ink,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${weather.tempC}° · ${weather.label}",
                    color = ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable { onLaunchCamera() }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = "Mở Camera",
                    tint = accentInk,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Camera",
                    color = accentInk,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 1
                )
            }
        }
    }
}

private fun launchSecureCamera(
    context: Context,
    onDismissForAction: () -> Unit
) {
    val secureIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(secureIntent)
    } catch (_: ActivityNotFoundException) {
        launchFallbackCamera(context, onDismissForAction)
    } catch (_: SecurityException) {
        launchFallbackCamera(context, onDismissForAction)
    }
}

private fun launchFallbackCamera(
    context: Context,
    onDismissForAction: () -> Unit
) {
    onDismissForAction()
    val fallbackIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(fallbackIntent)
    } catch (_: Exception) {
        // Device has no camera activity available
    }
}
