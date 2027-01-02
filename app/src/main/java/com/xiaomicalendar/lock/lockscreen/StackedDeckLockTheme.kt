package com.xiaomicalendar.lock.lockscreen

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.xiaomicalendar.lock.calendar.CalendarEventItem
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.BatterySnapshot
import com.xiaomicalendar.lock.data.KLockRuntimeCache
import com.xiaomicalendar.lock.data.MotivationalQuote
import com.xiaomicalendar.lock.data.MotivationalQuotes
import com.xiaomicalendar.lock.data.StackedDeckBackgroundStyle
import com.xiaomicalendar.lock.data.StackedDeckColors
import com.xiaomicalendar.lock.data.WeatherSnapshot
import com.xiaomicalendar.lock.data.contrastingInkColor
import com.xiaomicalendar.lock.data.isLightColor
import com.xiaomicalendar.lock.lunar.VietnameseLunarCalendar
import com.xiaomicalendar.lock.ui.theme.ClockThinCondensedFamily
import com.xiaomicalendar.lock.ui.theme.CoolPalette
import com.xiaomicalendar.lock.ui.theme.KnMotion
import com.xiaomicalendar.lock.ui.theme.KnPressScale
import com.xiaomicalendar.lock.ui.theme.NunitoRoundedFamily
import com.xiaomicalendar.lock.ui.theme.knTactileClickable
import com.xiaomicalendar.lock.ui.theme.rememberReducedMotion
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
internal fun StackedDeckLockTheme(
    settings: AppSettings,
    wakeToken: Long,
    refreshToken: Long,
    today: LocalDate,
    currentMonth: YearMonth,
    nowTime: LocalTime,
    weather: WeatherSnapshot,
    battery: BatterySnapshot,
    eventsMap: Map<LocalDate, List<CalendarEventItem>>,
    isSyncingCalendar: Boolean,
    syncStatusBadge: String?,
    spinAngle: Float,
    onSyncCalendar: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onOpenWeather: () -> Unit,
    onOpenBattery: () -> Unit,
    onFingerprintHandoff: () -> Unit
) {
    val colors = settings.stackedDeckColors
    val backgroundStyle = settings.stackedDeckBackgroundStyle
    val reduceMotion = rememberReducedMotion()

    var isExpanded by remember { mutableStateOf(false) }
    var quoteState by remember { mutableStateOf(MotivationalQuotes.randomQuote()) }

    LaunchedEffect(wakeToken, refreshToken) {
        isExpanded = false
        quoteState = MotivationalQuotes.randomQuote(excludeIndex = quoteState.first)
    }

    // Knowns UI asymmetric reversible 2-tier cascade (exit ~2/3 of enter):
    // Expand: Clock + Calendar start at 0ms (420ms), Utility trails at 90ms (420ms).
    // Collapse: Utility tucks up first at 0ms (220ms), Calendar + Clock tuck at 45ms (280ms).
    val calProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else if (isExpanded) KnMotion.TravelMs else KnMotion.SlowMs,
            delayMillis = if (reduceMotion) 0 else if (isExpanded) 0 else 45,
            easing = KnMotion.EaseOut
        ),
        label = "stackedDeckCalendar"
    )
    val utilProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else if (isExpanded) KnMotion.TravelMs else 220,
            delayMillis = if (reduceMotion) 0 else if (isExpanded) 90 else 0,
            easing = KnMotion.EaseOut
        ),
        label = "stackedDeckUtility"
    )

    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val todayEvents = eventsMap[today].orEmpty()
    val weekdayText = remember(today) { VietnameseLunarCalendar.vietnameseWeekday(today.dayOfWeek.value) }
    val clockText = remember(nowTime.hour, nowTime.minute) {
        String.format(Locale.US, "%02d:%02d", nowTime.hour, nowTime.minute)
    }

    val isLightBase = isLightColor(colors.baseColor)
    val baseFillColor = Color(colors.baseColor)

    // Layer 0 — Base Backdrop (always paints baseColor first; CUSTOM_PHOTO overlays full-bleed)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseFillColor)
    ) {
        if (backgroundStyle == StackedDeckBackgroundStyle.CUSTOM_PHOTO &&
            !settings.stackedDeckBaseImageUri.isNullOrBlank()
        ) {
            CachedDeckImage(
                uriString = settings.stackedDeckBaseImageUri,
                modifier = Modifier.fillMaxSize()
            )
        } else if (backgroundStyle == StackedDeckBackgroundStyle.OP1_CONSOLE ||
            backgroundStyle == StackedDeckBackgroundStyle.FB02_SPLIT
        ) {
            // Subtle full-height matte hardware sheen so there is no seam at status bar or FOD
            val highlight = if (isLightBase) Color.White else Color.Black
            val shade = if (isLightBase) Color(0xFF14181A) else Color(0xFFF5F7FA)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                highlight.copy(alpha = if (isLightBase) 0.05f else 0.08f),
                                Color.Transparent,
                                shade.copy(alpha = 0.04f)
                            )
                        )
                    )
            )
        }

        // Main vertical container: Deck Area above FOD + dedicated FOD Clearance Zone at bottom
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarPadding + 8.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds()
            ) {
                val deckHeight = maxHeight
                val collapsedClockHeight = deckHeight * 0.54f
                val expandedClockHeight = deckHeight * 0.34f
                val clockHeight = lerp(collapsedClockHeight, expandedClockHeight, calProgress)

                val cardGap = 8.dp
                val utilityHeight = if (deckHeight < 560.dp) 92.dp else 100.dp
                val calendarHeight = (deckHeight - (deckHeight * 0.34f) - 24.dp - utilityHeight)
                    .coerceAtLeast(196.dp)

                val backdropArtAlpha = (1f - calProgress * 0.85f).coerceIn(0.15f, 1f)

                // Decorative backdrop art positioned cleanly below the collapsed clock card area
                StackedDeckBackdrop(
                    style = backgroundStyle,
                    colors = colors,
                    collapsedClockHeight = collapsedClockHeight,
                    deckHeight = deckHeight,
                    decorativeAlpha = backdropArtAlpha,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                )

                // Empty backdrop tap target (above FOD, including decorative art area) toggles expand/collapse
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0.5f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            isExpanded = !isExpanded
                        }
                )

                // Tier 3 (zIndex 1f) — Utility Card physically slides out from behind Calendar's bottom edge
                if (utilProgress > 0.01f) {
                    val utilSlotTop = clockHeight + cardGap + calendarHeight * calProgress + cardGap
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(utilityHeight + 6.dp)
                            .offset { IntOffset(0, utilSlotTop.roundToPx()) }
                            .zIndex(1f)
                            .clipToBounds()
                    ) {
                        StackedUtilityCard(
                            colors = colors,
                            quote = quoteState.second,
                            weather = weather,
                            battery = battery,
                            onRotateQuote = {
                                quoteState = MotivationalQuotes.randomQuote(excludeIndex = quoteState.first)
                            },
                            onOpenWeather = onOpenWeather,
                            onOpenBattery = onOpenBattery,
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .fillMaxWidth()
                                .height(utilityHeight)
                                .graphicsLayer {
                                    translationY = -(utilityHeight.toPx() + 16.dp.toPx()) * (1f - utilProgress)
                                    alpha = (utilProgress / 0.16f).coerceIn(0f, 1f)
                                }
                        )
                    }
                }

                // Tier 2 (zIndex 2f) — Compact Calendar Card physically slides out from behind Clock's bottom edge
                if (calProgress > 0.01f) {
                    val calSlotTop = clockHeight + cardGap
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(calendarHeight + 8.dp)
                            .offset { IntOffset(0, calSlotTop.roundToPx()) }
                            .zIndex(2f)
                            .clipToBounds()
                    ) {
                        StackedCalendarCard(
                            colors = colors,
                            today = today,
                            currentMonth = currentMonth,
                            eventsMap = eventsMap,
                            todayEventsCount = todayEvents.size,
                            isSyncingCalendar = isSyncingCalendar,
                            syncStatusBadge = syncStatusBadge,
                            spinAngle = spinAngle,
                            cardHeight = calendarHeight,
                            onSyncCalendar = onSyncCalendar,
                            onSelectDay = onSelectDay,
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .fillMaxWidth()
                                .height(calendarHeight)
                                .graphicsLayer {
                                    translationY = -(calendarHeight.toPx() + 16.dp.toPx()) * (1f - calProgress)
                                    alpha = (calProgress / 0.14f).coerceIn(0f, 1f)
                                }
                        )
                    }
                }

                // Tier 1 (zIndex 3f) — Top Clock Card (tall ultra-thin stretched clock in both states)
                StackedClockCard(
                    colors = colors,
                    clockImageUri = settings.stackedDeckClockImageUri,
                    clockText = clockText,
                    weekdayText = weekdayText,
                    today = today,
                    expandProgress = calProgress,
                    onToggleExpand = { isExpanded = !isExpanded },
                    onSelectToday = { onSelectDay(today) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth()
                        .height(clockHeight)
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
private fun StackedDeckBackdrop(
    style: StackedDeckBackgroundStyle,
    colors: StackedDeckColors,
    collapsedClockHeight: Dp,
    deckHeight: Dp,
    decorativeAlpha: Float,
    modifier: Modifier = Modifier
) {
    when (style) {
        StackedDeckBackgroundStyle.OP1_CONSOLE -> Op1ConsoleBackdrop(
            colors = colors,
            collapsedClockHeight = collapsedClockHeight,
            deckHeight = deckHeight,
            modifier = modifier.alpha(decorativeAlpha)
        )
        StackedDeckBackgroundStyle.FB02_SPLIT -> Fb02SplitBackdrop(
            baseColorArgb = colors.baseColor,
            collapsedClockHeight = collapsedClockHeight,
            deckHeight = deckHeight,
            modifier = modifier.alpha(decorativeAlpha)
        )
        StackedDeckBackgroundStyle.MINIMAL_SOLID,
        StackedDeckBackgroundStyle.CUSTOM_PHOTO -> Unit
    }
}

@Composable
private fun Op1ConsoleBackdrop(
    colors: StackedDeckColors,
    collapsedClockHeight: Dp,
    deckHeight: Dp,
    modifier: Modifier = Modifier
) {
    val isLight = isLightColor(colors.baseColor)
    val baseColor = Color(colors.baseColor)
    val accentColor = Color(colors.clockAccentColor)
    val accentInk = Color(contrastingInkColor(colors.clockAccentColor))

    val remainingHeight = (deckHeight - collapsedClockHeight).coerceAtLeast(110.dp)
    val topGap = (remainingHeight * 0.08f).coerceIn(14.dp, 22.dp)
    val consoleHeight = (remainingHeight * 0.44f).coerceIn(92.dp, 114.dp)

    val playKeyTop = lerpColor(accentColor, Color.White, 0.10f)
    val playKeyBottom = lerpColor(accentColor, Color.Black, 0.12f)
    val pauseKeyTop = if (isLight) Color(0xFF6B7077) else Color(0xFF424750)
    val pauseKeyBottom = if (isLight) Color(0xFF53575E) else Color(0xFF2D3138)
    val keyRim = if (isLight) Color(0xFF141619).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.92f)
    val oledBorder = if (isLight) Color(0xFF111317).copy(alpha = 0.32f) else Color.White.copy(alpha = 0.18f)

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = collapsedClockHeight + topGap, start = 12.dp, end = 12.dp)
                .height(consoleHeight),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left column: Tactile Rotary Knob + 6 LEDs over glossy black FOCUS 24 OLED mini-screen
            Column(
                modifier = Modifier
                    .weight(0.41f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top: Rotary knob + 6 horizontal LED dots (2 lit in accentColor, 4 muted)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.46f)
                ) {
                    val h = size.height
                    val w = size.width
                    val knobR = (h * 0.44f).coerceIn(12.dp.toPx(), 19.dp.toPx())
                    val knobCx = knobR + 2.dp.toPx()
                    val knobCy = h * 0.50f

                    // Soft tactile drop shadow under rotary knob
                    drawCircle(
                        color = Color.Black.copy(alpha = if (isLight) 0.22f else 0.45f),
                        radius = knobR * 1.03f,
                        center = Offset(knobCx + 1.4.dp.toPx(), knobCy + 2.8.dp.toPx())
                    )

                    // Outer metallic ring body
                    val knobLight = if (isLight) Color(0xFFF3F5F7) else Color(0xFF4C525C)
                    val knobDark = if (isLight) Color(0xFFC5CAD1) else Color(0xFF23272E)
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(knobLight, knobDark),
                            start = Offset(knobCx - knobR, knobCy - knobR),
                            end = Offset(knobCx + knobR, knobCy + knobR)
                        ),
                        radius = knobR,
                        center = Offset(knobCx, knobCy)
                    )
                    drawCircle(
                        color = if (isLight) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                        radius = knobR - 0.5.dp.toPx(),
                        center = Offset(knobCx, knobCy),
                        style = Stroke(width = 0.9.dp.toPx())
                    )

                    // Accent center core + right-pointing indicator notch
                    val coreR = knobR * 0.44f
                    val notchStart = Offset(knobCx + coreR * 0.55f, knobCy)
                    val notchEnd = Offset(knobCx + knobR - 1.dp.toPx(), knobCy)

                    // Subtle recessed groove shadow under notch & core
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.22f),
                        radius = coreR + 0.6.dp.toPx(),
                        center = Offset(knobCx, knobCy + 0.6.dp.toPx())
                    )
                    drawLine(
                        color = Color.Black.copy(alpha = 0.20f),
                        start = notchStart.copy(y = knobCy + 0.7.dp.toPx()),
                        end = notchEnd.copy(y = knobCy + 0.7.dp.toPx()),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    drawLine(
                        color = accentColor,
                        start = notchStart,
                        end = notchEnd,
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                lerpColor(accentColor, Color.White, 0.22f),
                                accentColor,
                                lerpColor(accentColor, Color.Black, 0.18f)
                            ),
                            center = Offset(knobCx - coreR * 0.25f, knobCy - coreR * 0.25f),
                            radius = coreR * 1.25f
                        ),
                        radius = coreR,
                        center = Offset(knobCx, knobCy)
                    )

                    // 6 horizontal LED dots to the right of the knob (first 2 lit, 4 muted)
                    val ledStartX = knobCx + knobR + 10.dp.toPx()
                    val ledEndX = (w - 3.dp.toPx()).coerceAtLeast(ledStartX + 20.dp.toPx())
                    val ledStep = (ledEndX - ledStartX) / 5f
                    val ledR = 2.4.dp.toPx()
                    val mutedLed = if (isLight) Color(0xFF8C919A).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.20f)

                    for (i in 0 until 6) {
                        val lx = ledStartX + i * ledStep
                        if (i < 2) {
                            drawCircle(
                                color = accentColor.copy(alpha = 0.26f),
                                radius = ledR * 1.85f,
                                center = Offset(lx, knobCy)
                            )
                            drawCircle(
                                color = accentColor,
                                radius = ledR,
                                center = Offset(lx, knobCy)
                            )
                        } else {
                            drawCircle(
                                color = mutedLed,
                                radius = ledR,
                                center = Offset(lx, knobCy)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom: Glossy black rounded OLED mini-screen ("FOCUS", "24", audio/battery glyphs)
                val oledShape = RoundedCornerShape(6.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.50f)
                        .shadow(elevation = 3.dp, shape = oledShape, clip = false)
                        .clip(oledShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF15171B), Color(0xFF07080A), Color(0xFF0B0C0F))
                            )
                        )
                        .border(0.8.dp, oledBorder, oledShape)
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FOCUS",
                            color = Color(0xFFF3F4F6),
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = NunitoRoundedFamily,
                            maxLines = 1,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(2.5.dp))
                                .border(0.75.dp, Color(0xFFE5E7EB).copy(alpha = 0.85f), RoundedCornerShape(2.5.dp))
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "24",
                                color = Color(0xFFF3F4F6),
                                fontSize = 6.5.sp,
                                lineHeight = 7.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NunitoRoundedFamily,
                                maxLines = 1,
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }

                    // Minimal OLED bottom audio & battery glyphs
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    ) {
                        val h = size.height
                        val w = size.width
                        val glyphColor = Color(0xFFE5E7EB)
                        val stroke = 1.dp.toPx()

                        // Left: minimal headphone arch + earcups
                        val hpCenter = Offset(4.5.dp.toPx(), h * 0.56f)
                        val hpRadius = 3.2.dp.toPx()
                        drawArc(
                            color = glyphColor,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(hpCenter.x - hpRadius, hpCenter.y - hpRadius),
                            size = Size(hpRadius * 2f, hpRadius * 2f),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(hpCenter.x - hpRadius - 0.6.dp.toPx(), hpCenter.y - 0.4.dp.toPx()),
                            size = Size(1.8.dp.toPx(), 3.2.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx())
                        )
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(hpCenter.x + hpRadius - 1.2.dp.toPx(), hpCenter.y - 0.4.dp.toPx()),
                            size = Size(1.8.dp.toPx(), 3.2.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx())
                        )

                        // Play triangle next to headphones (+1dp optical nudge toward light side)
                        val playX = 13.5.dp.toPx()
                        val playPath = Path().apply {
                            moveTo(playX, h * 0.22f)
                            lineTo(playX + 4.8.dp.toPx(), h * 0.54f)
                            lineTo(playX, h * 0.86f)
                            close()
                        }
                        drawPath(path = playPath, color = glyphColor)

                        // Right: tiny clock badge + battery glyph
                        val batW = 8.5.dp.toPx()
                        val batH = 5.2.dp.toPx()
                        val batX = w - batW - 2.dp.toPx()
                        val batY = (h - batH) * 0.55f
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(batX, batY),
                            size = Size(batW, batH),
                            cornerRadius = CornerRadius(1.2.dp.toPx()),
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(batX + 1.5.dp.toPx(), batY + 1.3.dp.toPx()),
                            size = Size(batW * 0.52f, batH - 2.6.dp.toPx()),
                            cornerRadius = CornerRadius(0.6.dp.toPx())
                        )
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(batX + batW + 0.5.dp.toPx(), batY + batH * 0.28f),
                            size = Size(1.1.dp.toPx(), batH * 0.44f),
                            cornerRadius = CornerRadius(0.5.dp.toPx())
                        )

                        // Tiny clock icon to the left of battery
                        val clkR = 2.8.dp.toPx()
                        val clkCenter = Offset(batX - clkR - 3.5.dp.toPx(), h * 0.55f)
                        drawCircle(
                            color = glyphColor.copy(alpha = 0.85f),
                            radius = clkR,
                            center = clkCenter,
                            style = Stroke(width = 0.85.dp.toPx())
                        )
                        drawLine(
                            color = glyphColor,
                            start = clkCenter,
                            end = Offset(clkCenter.x, clkCenter.y - clkR * 0.55f),
                            strokeWidth = 0.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = glyphColor,
                            start = clkCenter,
                            end = Offset(clkCenter.x + clkR * 0.45f, clkCenter.y + clkR * 0.25f),
                            strokeWidth = 0.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Center column: PLAY (accent) & PAUSE (charcoal) tactile rounded-square keys
            Column(
                modifier = Modifier
                    .weight(0.21f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val keyShape = RoundedCornerShape(5.dp)

                // Top key: PLAY
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .shadow(elevation = 3.dp, shape = keyShape, clip = false)
                        .clip(keyShape)
                        .background(Brush.verticalGradient(listOf(playKeyTop, playKeyBottom)))
                        .border(1.dp, keyRim, keyShape)
                        .padding(top = 4.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = "PLAY",
                        color = accentInk.copy(alpha = 0.90f),
                        fontSize = 7.5.sp,
                        lineHeight = 8.sp,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }

                // Bottom key: PAUSE
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .shadow(elevation = 3.dp, shape = keyShape, clip = false)
                        .clip(keyShape)
                        .background(Brush.verticalGradient(listOf(pauseKeyTop, pauseKeyBottom)))
                        .border(1.dp, keyRim, keyShape)
                        .padding(top = 4.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = "PAUSE",
                        color = Color(0xFFE5E7EB).copy(alpha = 0.88f),
                        fontSize = 7.5.sp,
                        lineHeight = 8.sp,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }

            // Right column: Recessed 10x10 circular speaker grille dot matrix with inner acoustic core shading
            Box(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterEnd
            ) {
                val grilleShape = RoundedCornerShape(6.dp)
                val plateTop = if (isLight) lerpColor(baseColor, Color.White, 0.14f) else lerpColor(baseColor, Color.White, 0.08f)
                val plateBottom = if (isLight) lerpColor(baseColor, Color.Black, 0.10f) else lerpColor(baseColor, Color.Black, 0.18f)
                val plateBorder = if (isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.14f)

                Canvas(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1.06f, matchHeightConstraintsFirst = true)
                        .shadow(elevation = 2.5.dp, shape = grilleShape, clip = false)
                        .clip(grilleShape)
                        .background(Brush.verticalGradient(listOf(plateTop, plateBottom)))
                        .border(0.8.dp, plateBorder, grilleShape)
                ) {
                    val pad = 5.dp.toPx()
                    val gridW = (size.width - pad * 2f).coerceAtLeast(1f)
                    val gridH = (size.height - pad * 2f).coerceAtLeast(1f)
                    val stepX = gridW / 9f
                    val stepY = gridH / 9f
                    val holeR = (minOf(stepX, stepY) * 0.34f).coerceAtLeast(1.2.dp.toPx())
                    val bevelOffset = 0.55.dp.toPx()
                    val bevelColor = if (isLight) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.10f)
                    val outerHoleColor = if (isLight) Color(0xFF636870) else Color(0xFF14171D)
                    val coreHoleColor = Color(0xFF07090C)

                    for (row in 0 until 10) {
                        for (col in 0 until 10) {
                            val cx = pad + col * stepX
                            val cy = pad + row * stepY
                            val distNorm = hypot((col - 4.5f).toDouble(), (row - 4.5f).toDouble()).toFloat() / 4.7f
                            val acousticCoreWeight = (1f - ((distNorm - 0.18f) / 0.58f).coerceIn(0f, 1f))
                            val holeColor = lerpColor(outerHoleColor, coreHoleColor, acousticCoreWeight)

                            // Subtle bottom-right machined bevel rim
                            drawCircle(
                                color = bevelColor,
                                radius = holeR,
                                center = Offset(cx + bevelOffset * 0.5f, cy + bevelOffset)
                            )
                            // Punched perforation hole
                            drawCircle(
                                color = holeColor.copy(alpha = 0.72f + 0.24f * acousticCoreWeight),
                                radius = holeR,
                                center = Offset(cx, cy)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Fb02SplitBackdrop(
    baseColorArgb: Long,
    collapsedClockHeight: Dp,
    deckHeight: Dp,
    modifier: Modifier = Modifier
) {
    val isLight = isLightColor(baseColorArgb)
    val hairlineColor = if (isLight) Color(0xFF14181A) else Color(0xFFF5F7FA)
    val highlightColor = if (isLight) Color.White else Color.Black

    Box(modifier = modifier) {
        // Crisp T-shaped hairline divider below collapsed clock card down to bottom horizontal rule above FOD
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val topY = (collapsedClockHeight + 2.dp).toPx()
            val bottomDividerY = (deckHeight - 14.dp).toPx().coerceAtLeast(topY + 64.dp.toPx())
            val centerX = w * 0.5f
            val vStroke = 0.9.dp.toPx()
            val hStroke = 1.4.dp.toPx()

            // Vertical center hairline
            drawLine(
                color = hairlineColor.copy(alpha = if (isLight) 0.22f else 0.20f),
                start = Offset(centerX, topY),
                end = Offset(centerX, bottomDividerY),
                strokeWidth = vStroke
            )
            drawLine(
                color = highlightColor.copy(alpha = if (isLight) 0.20f else 0.12f),
                start = Offset(centerX + vStroke, topY),
                end = Offset(centerX + vStroke, bottomDividerY),
                strokeWidth = vStroke * 0.7f
            )

            // Crisp horizontal hairline above FOD
            drawLine(
                color = hairlineColor.copy(alpha = if (isLight) 0.42f else 0.32f),
                start = Offset(0f, bottomDividerY),
                end = Offset(w, bottomDividerY),
                strokeWidth = hStroke
            )
            drawLine(
                color = highlightColor.copy(alpha = if (isLight) 0.24f else 0.14f),
                start = Offset(0f, bottomDividerY + hStroke),
                end = Offset(w, bottomDividerY + hStroke),
                strokeWidth = vStroke * 0.75f
            )
        }

        // Glossy black FB-02 status badge in the upper-right quadrant (concentric: 10 - 3 = 7dp)
        val outerFrameShape = RoundedCornerShape(10.dp)
        val innerBadgeShape = RoundedCornerShape(7.dp)
        val outerBezelColor = if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.16f)
        val outerWellColor = if (isLight) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.30f)

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = collapsedClockHeight + 16.dp, end = 12.dp)
                .clip(outerFrameShape)
                .background(outerWellColor)
                .border(0.8.dp, outerBezelColor, outerFrameShape)
                .padding(3.dp)
        ) {
            Row(
                modifier = Modifier
                    .width(74.dp)
                    .height(34.dp)
                    .shadow(elevation = 2.dp, shape = innerBadgeShape, clip = false)
                    .clip(innerBadgeShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF17191E), Color(0xFF07080A), Color(0xFF0D0F13))
                        )
                    )
                    .border(0.7.dp, Color.White.copy(alpha = 0.12f), innerBadgeShape)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 3 stepped vertical pill bars (bright white + 2 stepped gray/translucent bars)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.5.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0xFFF8FAFC))
                    )
                    Box(
                        modifier = Modifier
                            .width(4.5.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0xFF9CA3AF))
                    )
                    Box(
                        modifier = Modifier
                            .width(4.5.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0xFF64748B).copy(alpha = 0.55f))
                    )
                }

                // Tiny FB-02 label on the top-right
                Text(
                    text = "FB-02",
                    color = Color(0xFF9CA3AF).copy(alpha = 0.85f),
                    fontSize = 7.sp,
                    lineHeight = 8.sp,
                    letterSpacing = 0.4.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.Top),
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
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
    expandProgress: Float,
    onToggleExpand: () -> Unit,
    onSelectToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(20.dp)
    val clockBg = Color(colors.clockCardColor)
    val accentColor = Color(colors.clockAccentColor)
    val clockTextColor = Color(colors.clockTextColor)
    val verticalPad = lerp(16.dp, 8.dp, expandProgress)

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

        // Unified tall ultra-thin clock layout in BOTH collapsed (54%) and expanded (34%) states
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = verticalPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top solar date pill only (clickable -> opens today's day sheet)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(clockTextColor.copy(alpha = 0.10f))
                    .border(0.8.dp, clockTextColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                    .knTactileClickable(pressScale = KnPressScale.CHIP) { onSelectToday() }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$weekdayText, ${today.dayOfMonth} Th${today.monthValue}",
                    color = clockTextColor.copy(alpha = 0.94f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            StretchedCondensedClock(
                clockText = clockText,
                color = clockTextColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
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
                fontFamily = ClockThinCondensedFamily,
                fontWeight = FontWeight.Light,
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

        val targetW = availW * 0.90f
        val targetInkH = availH * 0.84f

        // Base font size depends only on width so vertical collapse/expand is 100% GPU graphicsLayer transform
        val fontSizeSp = (100f * (targetW / refW)).coerceIn(28f, 360f)
        val scaleFromRef = fontSizeSp / 100f
        val renderedW = refW * scaleFromRef
        val renderedInkH = refInkH * scaleFromRef
        val renderedLineH = refH * scaleFromRef
        val renderedDescent = (refH - refBaseline) * scaleFromRef

        val desiredScaleY = (targetInkH / renderedInkH).coerceIn(0.55f, 2.35f)
        val maxSafeScaleY = ((availH * 1.12f) / renderedLineH).coerceAtLeast(0.50f)
        val finalScaleY = desiredScaleY.coerceAtMost(maxSafeScaleY)

        // Preserve tall ultra-thin proportions if vertical height compresses below natural height
        val widthFitScaleX = (targetW / renderedW).coerceAtMost(1.0f)
        val proportionGuardX = if (finalScaleY < 0.92f) {
            (finalScaleY / 0.92f).coerceIn(0.72f, 1.0f)
        } else {
            1.0f
        }
        val finalScaleX = widthFitScaleX * proportionGuardX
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
                    scaleX = finalScaleX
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
    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = Color(colors.calendarCardColor)
    val isLight = isLightColor(colors.calendarCardColor)
    val ink = Color(contrastingInkColor(colors.calendarCardColor))
    val inkSecondary = ink.copy(alpha = 0.66f)
    val inkMuted = ink.copy(alpha = 0.50f)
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

    val estimatedRowHeight = ((cardHeight - 60.dp) / rows.size.coerceAtLeast(1))
    val showEventChip = estimatedRowHeight >= 30.dp
    val showOverflowBelowChip = estimatedRowHeight >= 45.dp
    val compactTextStyle = remember {
        TextStyle(
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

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
            .padding(12.dp)
    ) {
        // Compact header row: Month title + Sync button + Today events badge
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
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NunitoRoundedFamily,
                style = compactTextStyle,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(chipBg)
                    .border(0.8.dp, chipBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(chipBg)
                        .border(0.8.dp, chipBorder, RoundedCornerShape(8.dp))
                        .knTactileClickable(pressScale = KnPressScale.CHIP) { onSyncCalendar() },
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
                        .clip(RoundedCornerShape(8.dp))
                        .background(chipBg)
                        .border(0.8.dp, chipBorder, RoundedCornerShape(8.dp))
                        .knTactileClickable(pressScale = KnPressScale.CHIP) { onSelectDay(today) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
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
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1,
                        style = compactTextStyle
                    )
                }
            }
        }

        // Weekday header: T2 .. CN
        val weekDays = remember { listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN") }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.dp)
        ) {
            weekDays.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    color = if (idx == 6) sundayColor else inkSecondary,
                    style = compactTextStyle
                )
            }
        }

        // Compact 7-column month grid (5-6 rows)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.5.dp)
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
                                .clip(RoundedCornerShape(8.dp))
                                .alpha(if (inMonth) 1f else 0.26f)
                                .clickable(enabled = inMonth) { onSelectDay(date) }
                                .padding(horizontal = 1.dp, vertical = 1.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            // Solar day with today highlight ring in clockAccentColor
                            Box(
                                modifier = Modifier
                                    .size(width = 21.dp, height = 16.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isToday) {
                                            Modifier
                                                .background(accentColor.copy(alpha = 0.18f))
                                                .border(1.3.dp, accentColor, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${date.dayOfMonth}",
                                    fontSize = 10.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                                    fontFamily = NunitoRoundedFamily,
                                    style = compactTextStyle,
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
                                    fontSize = 7.sp,
                                    lineHeight = 8.sp,
                                    fontWeight = if (isSpecialLunar) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = NunitoRoundedFamily,
                                    color = if (isSpecialLunar) lunarSpecialColor else inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                    style = compactTextStyle
                                )
                            }

                            // 1 short event title chip per day (+N overflow if > 1 event)
                            if (evs.isNotEmpty()) {
                                if (showEventChip) {
                                    val firstEv = evs.first()
                                    val evColor = Color(firstEv.color)
                                    val overflowCount = evs.size - 1
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(evColor.copy(alpha = if (isLight) 0.15f else 0.24f))
                                            .padding(horizontal = 2.5.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(3.5.dp)
                                                .clip(CircleShape)
                                                .background(evColor)
                                        )
                                        Text(
                                            text = firstEv.title,
                                            fontSize = 6.2.sp,
                                            lineHeight = 7.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NunitoRoundedFamily,
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = compactTextStyle,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (overflowCount > 0 && !showOverflowBelowChip) {
                                            Text(
                                                text = "+$overflowCount",
                                                fontSize = 5.8.sp,
                                                lineHeight = 7.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = NunitoRoundedFamily,
                                                color = inkSecondary,
                                                maxLines = 1,
                                                style = compactTextStyle
                                            )
                                        }
                                    }
                                    if (overflowCount > 0 && showOverflowBelowChip) {
                                        Text(
                                            text = "+$overflowCount",
                                            fontSize = 6.2.sp,
                                            lineHeight = 7.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NunitoRoundedFamily,
                                            color = inkSecondary,
                                            maxLines = 1,
                                            style = compactTextStyle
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
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visibleDots.forEach { ev ->
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(Color(ev.color))
            )
        }
        if (overflow > 0) {
            Text(
                text = "+$overflow",
                fontSize = 6.sp,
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
    battery: BatterySnapshot,
    onRotateQuote: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenBattery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = Color(colors.utilityCardColor)
    val isLight = isLightColor(colors.utilityCardColor)
    val ink = Color(contrastingInkColor(colors.utilityCardColor))
    val inkSecondary = ink.copy(alpha = 0.68f)
    val pillBg = if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.10f)
    val pillBorder = if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.16f)
    val reduceMotion = rememberReducedMotion()
    val risePx = with(LocalDensity.current) { 4.dp.toPx().roundToInt() }

    val batteryTint = when {
        battery.isCharging -> if (isLight) Color(0xFF059669) else Color(0xFF6EE7B7)
        battery.level <= 20 -> if (isLight) CoolPalette.SundayRed else Color(0xFFFB7185)
        else -> ink
    }
    val batteryIcon = when {
        battery.isCharging -> Icons.Rounded.Bolt
        battery.level <= 20 -> Icons.Rounded.BatteryAlert
        else -> Icons.Rounded.BatteryFull
    }

    val chipRadius = RoundedCornerShape(8.dp)
    val tnumStyle = remember { TextStyle(fontFeatureSettings = "tnum") }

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
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        // Centered Motivational Quote (Knowns UI 4dp kinetic rise, maxLines = 3, tap to rotate across 178 quotes)
        AnimatedContent(
            targetState = quote,
            transitionSpec = {
                if (reduceMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(KnMotion.BaseMs, easing = KnMotion.EaseOut)) +
                        slideInVertically(tween(KnMotion.BaseMs, easing = KnMotion.EaseOut)) { risePx }) togetherWith
                        fadeOut(tween(KnMotion.FastMs, easing = KnMotion.EaseOut))
                }
            },
            contentAlignment = Alignment.Center,
            label = "stackedDeckQuote",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(8.dp))
                .knTactileClickable(pressScale = KnPressScale.NONE) { onRotateQuote() }
        ) { currentQuote ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
                Text(
                    text = "“${currentQuote.text}”",
                    color = ink,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = NunitoRoundedFamily,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                if (currentQuote.author.isNotBlank()) {
                    Text(
                        text = "— ${currentQuote.author}",
                        color = inkSecondary,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NunitoRoundedFamily,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Bottom Utility Row: Symmetrical Live Weather chip & Live Battery chip (concentric 20 - 12 = 8dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live Weather chip (icon-side padding trim: start=8, end=10)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(chipRadius)
                    .background(pillBg)
                    .border(0.8.dp, pillBorder, chipRadius)
                    .knTactileClickable(pressScale = KnPressScale.CHIP) { onOpenWeather() }
                    .padding(start = 8.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = weatherVector(weather.code, weather.isDay),
                    contentDescription = "Thời tiết",
                    tint = if (weather.code <= 2 && weather.isDay && !isLight) Color(0xFFFDE68A) else ink,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${weather.tempC}° · ${weather.label}",
                    color = ink,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tnumStyle
                )
            }

            // Live Battery chip (icon-side padding trim: start=8, end=10)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(chipRadius)
                    .background(pillBg)
                    .border(0.8.dp, pillBorder, chipRadius)
                    .knTactileClickable(pressScale = KnPressScale.CHIP) { onOpenBattery() }
                    .padding(start = 8.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = batteryIcon,
                    contentDescription = "Pin",
                    tint = batteryTint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${battery.level}% · ${if (battery.isCharging) "Đang sạc" else "Pin"}",
                    color = ink,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tnumStyle
                )
            }
        }
    }
}
