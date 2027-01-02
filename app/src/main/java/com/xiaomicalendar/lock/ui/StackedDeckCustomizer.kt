package com.xiaomicalendar.lock.ui

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.xiaomicalendar.lock.data.AppSettings
import com.xiaomicalendar.lock.data.LockScreenTheme
import com.xiaomicalendar.lock.data.StackedDeckBackgroundStyle
import com.xiaomicalendar.lock.data.StackedDeckColorSwatches
import com.xiaomicalendar.lock.data.StackedDeckLayer
import com.xiaomicalendar.lock.data.StackedDeckPreset
import com.xiaomicalendar.lock.data.StackedDeckPresets
import com.xiaomicalendar.lock.data.argbLongToHsv
import com.xiaomicalendar.lock.data.contrastingInkColor
import com.xiaomicalendar.lock.data.formatHexColor
import com.xiaomicalendar.lock.data.hsvToArgbLong
import com.xiaomicalendar.lock.data.isLightColor
import com.xiaomicalendar.lock.data.parseHexColorOrNull
import com.xiaomicalendar.lock.ui.theme.ClockThinCondensedFamily
import com.xiaomicalendar.lock.ui.theme.CoolPalette
import com.xiaomicalendar.lock.ui.theme.KnPressScale
import com.xiaomicalendar.lock.ui.theme.KnRadius
import com.xiaomicalendar.lock.ui.theme.LocalAuroraTokens
import com.xiaomicalendar.lock.ui.theme.NunitoRoundedFamily
import com.xiaomicalendar.lock.ui.theme.knTactileClickable
import kotlin.math.roundToInt

private val HueSpectrumColors = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000)
)

private val DarkAccentText = Color(0xFF7BA4FF)
private val LightErrorText = Color(0xFFE11D48)
private val DarkErrorText = Color(0xFFFB7185)

@Composable
fun LockScreenThemeSelectorCard(
    selectedTheme: LockScreenTheme,
    onSelectTheme: (LockScreenTheme) -> Unit
) {
    val tokens = LocalAuroraTokens.current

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
            Text(
                text = "Phong cách màn hình khóa",
                color = tokens.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoRoundedFamily
            )
            Text(
                text = "Chuyển đổi trực tiếp giữa Kính Mờ và Xếp Lớp (Stacked Deck)",
                color = tokens.muted,
                fontSize = 11.sp,
                fontFamily = NunitoRoundedFamily
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeOptionTile(
                title = "Kính Mờ",
                subtitle = if (selectedTheme == LockScreenTheme.CLASSIC_GLASS) "Mặc định · Đang dùng" else "Mặc định",
                selected = selectedTheme == LockScreenTheme.CLASSIC_GLASS,
                onClick = { onSelectTheme(LockScreenTheme.CLASSIC_GLASS) },
                modifier = Modifier.weight(1f),
                preview = { ClassicGlassMiniPreview() }
            )
            ThemeOptionTile(
                title = "Xếp Lớp",
                subtitle = if (selectedTheme == LockScreenTheme.STACKED_DECK) "Stacked Deck · Đang dùng" else "Stacked Deck",
                selected = selectedTheme == LockScreenTheme.STACKED_DECK,
                onClick = { onSelectTheme(LockScreenTheme.STACKED_DECK) },
                modifier = Modifier.weight(1f),
                preview = { StackedDeckMiniPreview() }
            )
        }
    }
}

@Composable
private fun ThemeOptionTile(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    val tokens = LocalAuroraTokens.current
    val shape = RoundedCornerShape(12.dp)
    val tileBg = if (selected) tokens.accentSoft else tokens.subTile

    Column(
        modifier = modifier
            .clip(shape)
            .background(tileBg)
            .then(
                if (selected) Modifier.border(1.5.dp, tokens.accent, shape) else Modifier
            )
            .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(0.75.dp, tokens.line, RoundedCornerShape(8.dp))
        ) {
            preview()
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(tokens.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Đang chọn",
                        tint = tokens.accentFg,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                color = tokens.ink,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoRoundedFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = if (selected) tokens.accent else tokens.muted,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFamily = NunitoRoundedFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ClassicGlassMiniPreview() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF163350),
                        Color(0xFF37688E),
                        Color(0xFF84ACC7)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top glass clock split
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.38f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "12:58",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NunitoRoundedFamily,
                    lineHeight = 14.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f))
                )
            }

            // Frosted calendar glass card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.50f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.48f), RoundedCornerShape(9.dp))
                    .padding(5.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 7
                    val rows = 4
                    val stepX = size.width / cols
                    val stepY = size.height / rows
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val isToday = r == 1 && c == 3
                            drawCircle(
                                color = if (isToday) Color.White else Color.White.copy(alpha = 0.52f),
                                radius = if (isToday) 2.6.dp.toPx() else 1.4.dp.toPx(),
                                center = Offset(stepX * (c + 0.5f), stepY * (r + 0.5f))
                            )
                        }
                    }
                }
            }

            // FOD subtle ring
            Box(
                modifier = Modifier
                    .weight(0.12f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .border(0.9.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun StackedDeckMiniPreview() {
    val baseColor = Color(0xFFE9D9BE)
    val clockBg = Color(0xFF0E1113)
    val accent = Color(0xFFE07A3F)
    val clockText = Color(0xFFF5E6D3)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        // Subtle hardware lines + dot-matrix on lower half
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineColor = Color(0xFF14181A).copy(alpha = 0.14f)
            val dotColor = Color(0xFF14181A).copy(alpha = 0.18f)
            val yLine = size.height * 0.72f
            drawLine(
                color = lineColor,
                start = Offset(size.width * 0.08f, yLine),
                end = Offset(size.width * 0.92f, yLine),
                strokeWidth = 0.8.dp.toPx()
            )
            val startY = size.height * 0.77f
            val endY = size.height * 0.93f
            val rows = 3
            val cols = 9
            val stepX = (size.width * 0.78f) / (cols - 1)
            val stepY = (endY - startY) / (rows - 1)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    drawCircle(
                        color = dotColor,
                        radius = 0.9.dp.toPx(),
                        center = Offset(size.width * 0.11f + c * stepX, startY + r * stepY)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Tall dark clock card with accent border (thin clock + solar date only, no 3 dots)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.64f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(clockBg)
                    .border(1.2.dp, accent, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "T7, 2 Th1",
                    color = clockText.copy(alpha = 0.78f),
                    fontSize = 6.sp,
                    lineHeight = 7.sp,
                    fontFamily = NunitoRoundedFamily,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Text(
                    text = "09:41",
                    color = clockText,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = ClockThinCondensedFamily,
                    lineHeight = 27.sp,
                    style = TextStyle(
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    modifier = Modifier.graphicsLayer { scaleY = 1.24f }
                )
                Spacer(modifier = Modifier.height(1.dp))
            }

            // Subtle stacked deck lip peeking under clock card
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .fillMaxWidth(0.84f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(Color(0xFF14181A).copy(alpha = 0.16f))
            )

            Spacer(modifier = Modifier.weight(0.36f))
        }
    }
}

@Composable
fun StackedDeckCustomizerSection(
    settings: AppSettings,
    onApplyPreset: (StackedDeckPreset) -> Unit,
    onSelectBackgroundStyle: (StackedDeckBackgroundStyle) -> Unit,
    onSetLayerColor: (StackedDeckLayer, Long) -> Unit,
    onPickBaseImage: () -> Unit,
    onClearBaseImage: () -> Unit,
    onPickClockImage: () -> Unit,
    onClearClockImage: () -> Unit,
    onPreviewLockScreen: () -> Unit
) {
    val tokens = LocalAuroraTokens.current
    val accentTextColor = tokens.accent

    var selectedLayer by remember { mutableStateOf(StackedDeckLayer.BASE) }
    val currentLayerArgb = settings.stackedDeckColors.colorFor(selectedLayer)

    // Keep local HSV + Hex state keyed per layer so dragging Saturation/Value to 0
    // never snaps Hue back to 0 mid-drag, and free typing in Hex never fights cursor.
    val initialHsv = remember(selectedLayer) { argbLongToHsv(currentLayerArgb) }
    var hue by remember(selectedLayer) { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember(selectedLayer) { mutableFloatStateOf(initialHsv.second) }
    var brightness by remember(selectedLayer) { mutableFloatStateOf(initialHsv.third) }
    var hexText by remember(selectedLayer) { mutableStateOf(formatHexColor(currentLayerArgb)) }
    var isHexError by remember(selectedLayer) { mutableStateOf(false) }
    var hasUncommittedSliderEdit by remember(selectedLayer) { mutableStateOf(false) }
    var pendingCommitArgb by remember(selectedLayer) { mutableStateOf<Long?>(null) }
    var lastObservedStoreArgb by remember(selectedLayer) { mutableLongStateOf(currentLayerArgb) }

    // Sync local controls ONLY on genuine external DataStore updates, never during
    // an active/uncommitted slider drag, invalid Hex edit, or while an in-flight local commit awaits echo.
    LaunchedEffect(selectedLayer, currentLayerArgb) {
        val previousObserved = lastObservedStoreArgb
        lastObservedStoreArgb = currentLayerArgb

        val pending = pendingCommitArgb
        if (pending != null) {
            if (currentLayerArgb == pending) {
                pendingCommitArgb = null
            }
            return@LaunchedEffect
        }

        if (hasUncommittedSliderEdit || isHexError) {
            return@LaunchedEffect
        }

        if (currentLayerArgb != previousObserved || currentLayerArgb != hsvToArgbLong(hue, saturation, brightness)) {
            val (h, s, v) = argbLongToHsv(currentLayerArgb)
            hue = h
            saturation = s
            brightness = v
            hexText = formatHexColor(currentLayerArgb)
            isHexError = false
        }
    }

    val liveLayerArgb = hsvToArgbLong(hue, saturation, brightness)

    fun flushUncommittedSliderEdit() {
        if (!hasUncommittedSliderEdit) return
        hasUncommittedSliderEdit = false
        val argb = hsvToArgbLong(hue, saturation, brightness)
        if (argb != currentLayerArgb || pendingCommitArgb != null) {
            pendingCommitArgb = if (argb != currentLayerArgb) argb else null
            onSetLayerColor(selectedLayer, argb)
        }
    }

    val isShowingCustomState = settings.stackedDeckPresetId == "custom" ||
        (hasUncommittedSliderEdit && liveLayerArgb != currentLayerArgb)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 5 Bộ phối màu chuẩn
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "5 Bộ phối màu chuẩn",
                        color = tokens.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                    Text(
                        text = "Chạm để áp dụng bảng màu đồng bộ cho cả 6 lớp",
                        color = tokens.muted,
                        fontSize = 11.sp,
                        fontFamily = NunitoRoundedFamily
                    )
                }
                if (isShowingCustomState) {
                    Text(
                        text = "Tùy chỉnh",
                        color = accentTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.accentSoft)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StackedDeckPresets.forEach { preset ->
                    val isSelected = !isShowingCustomState && settings.stackedDeckPresetId == preset.id
                    PresetChip(
                        preset = preset,
                        selected = isSelected,
                        onClick = {
                            val targetArgb = preset.colors.colorFor(selectedLayer)
                            val (h, s, v) = argbLongToHsv(targetArgb)
                            hue = h
                            saturation = s
                            brightness = v
                            hexText = formatHexColor(targetArgb)
                            isHexError = false
                            hasUncommittedSliderEdit = false
                            pendingCommitArgb = if (targetArgb != currentLayerArgb || pendingCommitArgb != null) {
                                targetArgb
                            } else {
                                null
                            }
                            onApplyPreset(preset)
                        }
                    )
                }
            }
        }

        // 2. Kiểu hình nền (OP-1 Focus, FB-02 Split, Trơn tối giản, Ảnh tải lên)
        BackgroundStyleSelectorCard(
            selectedStyle = settings.stackedDeckBackgroundStyle,
            baseArgb = if (selectedLayer == StackedDeckLayer.BASE) liveLayerArgb else settings.stackedDeckColors.baseColor,
            accentArgb = if (selectedLayer == StackedDeckLayer.CLOCK_ACCENT) liveLayerArgb else settings.stackedDeckColors.clockAccentColor,
            clockCardArgb = if (selectedLayer == StackedDeckLayer.CLOCK_CARD) liveLayerArgb else settings.stackedDeckColors.clockCardColor,
            baseImageUri = settings.stackedDeckBaseImageUri,
            onSelectStyle = { style ->
                onSelectBackgroundStyle(style)
                if (style == StackedDeckBackgroundStyle.CUSTOM_PHOTO && settings.stackedDeckBaseImageUri.isNullOrBlank()) {
                    onPickBaseImage()
                }
            }
        )

        // 3. Tải ảnh nền (2 ô cạnh nhau: Ảnh lớp Nền & Ảnh thẻ Đồng hồ)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(KnRadius.CardOuter))
                .background(tokens.cardStrongBg)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "Tải ảnh nền tùy chọn",
                    color = tokens.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily
                )
                Text(
                    text = "Dùng ảnh riêng cho lớp Nền hoặc thẻ Đồng hồ (để trống để dùng màu trơn)",
                    color = tokens.muted,
                    fontSize = 11.sp,
                    fontFamily = NunitoRoundedFamily
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val baseFallbackArgb = if (selectedLayer == StackedDeckLayer.BASE) {
                    liveLayerArgb
                } else {
                    settings.stackedDeckColors.baseColor
                }
                val clockFallbackArgb = if (selectedLayer == StackedDeckLayer.CLOCK_CARD) {
                    liveLayerArgb
                } else {
                    settings.stackedDeckColors.clockCardColor
                }
                val clockAccentPreviewArgb = if (selectedLayer == StackedDeckLayer.CLOCK_ACCENT) {
                    liveLayerArgb
                } else {
                    settings.stackedDeckColors.clockAccentColor
                }
                DeckImageSlotCard(
                    title = "Ảnh lớp Nền",
                    imageUri = settings.stackedDeckBaseImageUri,
                    fallbackColorArgb = baseFallbackArgb,
                    accentBorderArgb = null,
                    onPick = onPickBaseImage,
                    onClear = onClearBaseImage,
                    modifier = Modifier.weight(1f)
                )
                DeckImageSlotCard(
                    title = "Ảnh thẻ Đồng hồ",
                    imageUri = settings.stackedDeckClockImageUri,
                    fallbackColorArgb = clockFallbackArgb,
                    accentBorderArgb = clockAccentPreviewArgb,
                    onPick = onPickClockImage,
                    onClear = onClearClockImage,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Chỉnh màu riêng 6 lớp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(KnRadius.CardOuter))
                .background(tokens.cardStrongBg)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(KnRadius.CardOuter))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section header + live color badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Chỉnh màu riêng 6 lớp",
                        color = tokens.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                    Text(
                        text = layerDescription(selectedLayer),
                        color = tokens.muted,
                        fontSize = 11.sp,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.subTile)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(liveLayerArgb))
                            .border(
                                width = 0.75.dp,
                                color = Color(contrastingInkColor(liveLayerArgb)).copy(alpha = 0.24f),
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                    Text(
                        text = formatHexColor(liveLayerArgb),
                        color = tokens.ink,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            // 6 Layer Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StackedDeckLayer.entries.forEach { layer ->
                    val active = layer == selectedLayer
                    val dotArgb = if (active) liveLayerArgb else settings.stackedDeckColors.colorFor(layer)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) tokens.tabActiveBg else tokens.subTile)
                            .knTactileClickable(pressScale = KnPressScale.CHIP) {
                                if (layer != selectedLayer) {
                                    flushUncommittedSliderEdit()
                                    selectedLayer = layer
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(dotArgb))
                                .border(
                                    width = 1.dp,
                                    color = if (active) {
                                        tokens.tabActiveFg.copy(alpha = 0.45f)
                                    } else {
                                        tokens.ink.copy(alpha = 0.20f)
                                    },
                                    shape = CircleShape
                                )
                        )
                        Text(
                            text = layer.label,
                            color = if (active) tokens.tabActiveFg else tokens.ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily
                        )
                    }
                }
            }

            // 18-Swatch Curated Grid (3 rows x 6 columns)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StackedDeckColorSwatches.chunked(6).forEach { rowSwatches ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowSwatches.forEach { swatchArgb ->
                            val isSwatchActive = (liveLayerArgb and 0xFFFFFFL) == (swatchArgb and 0xFFFFFFL)
                            val checkColor = Color(contrastingInkColor(swatchArgb))
                            val neutralBorder = if (tokens.isDark) {
                                Color.White.copy(alpha = 0.16f)
                            } else {
                                Color.Black.copy(alpha = 0.10f)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(swatchArgb))
                                    .border(
                                        width = if (isSwatchActive) 2.dp else 0.75.dp,
                                        color = if (isSwatchActive) tokens.accent else neutralBorder,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .knTactileClickable(pressScale = KnPressScale.CHIP) {
                                        val (h, s, v) = argbLongToHsv(swatchArgb)
                                        hue = h
                                        saturation = s
                                        brightness = v
                                        hexText = formatHexColor(swatchArgb)
                                        isHexError = false
                                        hasUncommittedSliderEdit = false
                                        pendingCommitArgb = if (swatchArgb != currentLayerArgb || pendingCommitArgb != null) {
                                            swatchArgb
                                        } else {
                                            null
                                        }
                                        onSetLayerColor(selectedLayer, swatchArgb)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSwatchActive) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Đã chọn màu",
                                        tint = checkColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Divider before inline HSV + Hex fine-tuning
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(tokens.line)
            )

            // Inline Advanced Controls: Hue, Saturation, Value sliders + Hex OutlinedTextField
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Chỉnh màu chi tiết · ${selectedLayer.label}",
                    color = tokens.ink2,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily
                )

                val previewFromHsv: (Float, Float, Float) -> Unit = { h, s, v ->
                    hasUncommittedSliderEdit = true
                    pendingCommitArgb = null
                    hexText = formatHexColor(hsvToArgbLong(h, s, v))
                    isHexError = false
                }

                // Hue (0-360°)
                GradientColorSlider(
                    label = "Sắc độ (Hue)",
                    valueLabel = "${hue.roundToInt()}°",
                    value = hue,
                    valueRange = 0f..360f,
                    trackBrush = Brush.horizontalGradient(HueSpectrumColors),
                    onValueChange = { nextHue ->
                        hue = nextHue
                        previewFromHsv(nextHue, saturation, brightness)
                    },
                    onValueChangeFinished = { flushUncommittedSliderEdit() }
                )

                // Saturation (0-100%)
                GradientColorSlider(
                    label = "Độ bão hòa",
                    valueLabel = "${(saturation * 100f).roundToInt()}%",
                    value = saturation,
                    valueRange = 0f..1f,
                    trackBrush = Brush.horizontalGradient(
                        listOf(
                            Color(hsvToArgbLong(hue, 0f, brightness)),
                            Color(hsvToArgbLong(hue, 1f, brightness))
                        )
                    ),
                    onValueChange = { nextSat ->
                        saturation = nextSat
                        previewFromHsv(hue, nextSat, brightness)
                    },
                    onValueChangeFinished = { flushUncommittedSliderEdit() }
                )

                // Brightness / Value (0-100%)
                GradientColorSlider(
                    label = "Độ sáng",
                    valueLabel = "${(brightness * 100f).roundToInt()}%",
                    value = brightness,
                    valueRange = 0f..1f,
                    trackBrush = Brush.horizontalGradient(
                        listOf(
                            Color.Black,
                            Color(hsvToArgbLong(hue, saturation, 1f))
                        )
                    ),
                    onValueChange = { nextVal ->
                        brightness = nextVal
                        previewFromHsv(hue, saturation, nextVal)
                    },
                    onValueChangeFinished = { flushUncommittedSliderEdit() }
                )

                // #RRGGBB Hex OutlinedTextField
                val hexErrorColor = tokens.danger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(liveLayerArgb))
                            .border(
                                width = 1.dp,
                                color = if (isHexError) {
                                    hexErrorColor
                                } else {
                                    Color(contrastingInkColor(liveLayerArgb)).copy(alpha = 0.24f)
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                    )
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            hexText = raw
                            val parsed = parseHexColorOrNull(raw)
                            if (parsed != null) {
                                isHexError = false
                                val (h, s, v) = argbLongToHsv(parsed)
                                hue = h
                                saturation = s
                                brightness = v
                                hasUncommittedSliderEdit = false
                                if (parsed != currentLayerArgb || pendingCommitArgb != null) {
                                    pendingCommitArgb = if (parsed != currentLayerArgb) parsed else null
                                    onSetLayerColor(selectedLayer, parsed)
                                }
                            } else {
                                isHexError = true
                                pendingCommitArgb = null
                            }
                        },
                        label = {
                            Text(
                                text = "Mã màu Hex (#RRGGBB)",
                                fontFamily = NunitoRoundedFamily,
                                fontSize = 11.5.sp
                            )
                        },
                        placeholder = {
                            Text(
                                text = "#E07A3F",
                                fontFamily = NunitoRoundedFamily,
                                color = tokens.muted
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done
                        ),
                        isError = isHexError,
                        supportingText = if (isHexError) {
                            {
                                Text(
                                    text = "Định dạng hợp lệ: #RRGGBB (VD: #E07A3F)",
                                    fontSize = 10.5.sp,
                                    fontFamily = NunitoRoundedFamily
                                )
                            }
                        } else {
                            null
                        },
                        textStyle = TextStyle(
                            color = tokens.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NunitoRoundedFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = tokens.ink,
                            unfocusedTextColor = tokens.ink,
                            errorTextColor = tokens.ink,
                            focusedBorderColor = accentTextColor,
                            unfocusedBorderColor = tokens.line,
                            errorBorderColor = hexErrorColor,
                            focusedLabelColor = accentTextColor,
                            unfocusedLabelColor = tokens.muted,
                            errorLabelColor = hexErrorColor,
                            errorSupportingTextColor = hexErrorColor,
                            cursorColor = accentTextColor
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Nút Xem trước màn hình khóa (icon-side padding trim + KnPressScale.BUTTON)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(KnRadius.Control))
                .background(tokens.btnBg)
                .knTactileClickable(pressScale = KnPressScale.BUTTON) {
                    flushUncommittedSliderEdit()
                    onPreviewLockScreen()
                }
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = null,
                tint = tokens.btnFg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Xem trước màn hình khóa",
                color = tokens.btnFg,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoRoundedFamily
            )
        }
    }
}

@Composable
private fun PresetChip(
    preset: StackedDeckPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalAuroraTokens.current
    val shape = RoundedCornerShape(12.dp)
    val chipBg = if (selected) tokens.accentSoft else tokens.subTile

    Column(
        modifier = Modifier
            .width(108.dp)
            .clip(shape)
            .background(chipBg)
            .then(
                if (selected) Modifier.border(1.5.dp, tokens.accent, shape) else Modifier
            )
            .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Split mini preview of Base + Clock Card + Accent border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(preset.colors.baseColor))
                .border(0.75.dp, Color.Black.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                .padding(5.dp)
        ) {
            // Clock card swatch with accent border
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(26.dp)
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(preset.colors.clockCardColor))
                    .border(1.3.dp, Color(preset.colors.clockAccentColor), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color(preset.colors.clockTextColor))
                )
            }

            // Accent color dot in bottom-right
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(preset.colors.clockAccentColor))
                    .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
            )

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(CoolPalette.Cobalt)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Đang dùng",
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        Text(
            text = preset.name,
            color = if (selected) {
                if (tokens.isDark) DarkAccentText else CoolPalette.Cobalt
            } else {
                tokens.ink
            },
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = NunitoRoundedFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DeckImageSlotCard(
    title: String,
    imageUri: String?,
    fallbackColorArgb: Long,
    accentBorderArgb: Long?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAuroraTokens.current
    val hasImage = !imageUri.isNullOrBlank()
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(tokens.subTile)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .knTactileClickable(pressScale = KnPressScale.NONE, onClick = onPick)
        ) {
            if (hasImage) {
                AsyncImage(
                    model = Uri.parse(imageUri),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val inkOnFallback = Color(contrastingInkColor(fallbackColorArgb))
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(fallbackColorArgb))
                        .then(
                            if (accentBorderArgb != null) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = Color(accentBorderArgb),
                                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = inkOnFallback.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Màu trơn",
                            color = inkOnFallback.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = NunitoRoundedFamily
                        )
                    }
                }
            }

            Text(
                text = title,
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoRoundedFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tokens.cardStrongBg)
                    .border(1.dp, tokens.line, RoundedCornerShape(8.dp))
                    .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onPick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Chọn ảnh",
                    color = tokens.ink,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NunitoRoundedFamily,
                    maxLines = 1
                )
            }
            if (hasImage) {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.dangerSoft)
                        .knTactileClickable(pressScale = KnPressScale.CHIP, onClick = onClear)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Xóa",
                        color = tokens.danger,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NunitoRoundedFamily
                    )
                }
            }
        }
    }
}

@Composable
private fun GradientColorSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    trackBrush: Brush,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val tokens = LocalAuroraTokens.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = tokens.ink,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = NunitoRoundedFamily
            )
            Text(
                text = valueLabel,
                color = tokens.accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoRoundedFamily,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(trackBrush)
                    .border(
                        width = 0.75.dp,
                        color = if (tokens.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f),
                        shape = CircleShape
                    )
            )
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.accent,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BackgroundStyleSelectorCard(
    selectedStyle: StackedDeckBackgroundStyle,
    baseArgb: Long,
    accentArgb: Long,
    clockCardArgb: Long,
    baseImageUri: String?,
    onSelectStyle: (StackedDeckBackgroundStyle) -> Unit
) {
    val tokens = LocalAuroraTokens.current
    val rows = remember { StackedDeckBackgroundStyle.entries.chunked(2) }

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
            Text(
                text = "Kiểu hình nền Xếp Lớp",
                color = tokens.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NunitoRoundedFamily
            )
            Text(
                text = "Các nút OP-1 / FB-02 chỉ để trang trí và tự đổi màu theo lớp Nền & Viền nhấn",
                color = tokens.muted,
                fontSize = 11.sp,
                fontFamily = NunitoRoundedFamily
            )
        }

        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { style ->
                    val isSelected = style == selectedStyle
                    val tileShape = RoundedCornerShape(12.dp)
                    val tileBg = if (isSelected) tokens.accentSoft else tokens.subTile
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(tileShape)
                            .background(tileBg)
                            .then(
                                if (isSelected) Modifier.border(1.5.dp, tokens.accent, tileShape) else Modifier
                            )
                            .knTactileClickable(pressScale = KnPressScale.CHIP) {
                                onSelectStyle(style)
                            }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.75.dp, tokens.line, RoundedCornerShape(8.dp))
                        ) {
                            when (style) {
                                StackedDeckBackgroundStyle.OP1_CONSOLE -> Op1StyleMiniPreview(
                                    baseArgb = baseArgb,
                                    accentArgb = accentArgb,
                                    clockCardArgb = clockCardArgb
                                )
                                StackedDeckBackgroundStyle.FB02_SPLIT -> Fb02StyleMiniPreview(
                                    baseArgb = baseArgb,
                                    accentArgb = accentArgb,
                                    clockCardArgb = clockCardArgb
                                )
                                StackedDeckBackgroundStyle.MINIMAL_SOLID -> MinimalSolidMiniPreview(
                                    baseArgb = baseArgb,
                                    accentArgb = accentArgb,
                                    clockCardArgb = clockCardArgb
                                )
                                StackedDeckBackgroundStyle.CUSTOM_PHOTO -> CustomPhotoMiniPreview(
                                    baseImageUri = baseImageUri,
                                    baseArgb = baseArgb,
                                    accentArgb = accentArgb,
                                    clockCardArgb = clockCardArgb
                                )
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(tokens.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Đang dùng",
                                        tint = tokens.accentFg,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = style.label,
                                color = tokens.ink,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NunitoRoundedFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = backgroundStyleSubtitle(style, !baseImageUri.isNullOrBlank()),
                                color = if (isSelected) tokens.accent else tokens.muted,
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = NunitoRoundedFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun backgroundStyleSubtitle(style: StackedDeckBackgroundStyle, hasPhoto: Boolean): String = when (style) {
    StackedDeckBackgroundStyle.OP1_CONSOLE -> "Núm xoay, OLED, loa"
    StackedDeckBackgroundStyle.FB02_SPLIT -> "Chia chữ T, nhãn 3 vạch"
    StackedDeckBackgroundStyle.MINIMAL_SOLID -> "Màu nền phẳng tinh gọn"
    StackedDeckBackgroundStyle.CUSTOM_PHOTO -> if (hasPhoto) "Đang dùng ảnh riêng" else "Chạm để chọn ảnh"
}

@Composable
private fun Op1StyleMiniPreview(
    baseArgb: Long,
    accentArgb: Long,
    clockCardArgb: Long
) {
    val isLight = isLightColor(baseArgb)
    val accent = Color(accentArgb)
    val base = Color(baseArgb)
    val clock = Color(clockCardArgb)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(base)
    ) {
        val w = size.width
        val h = size.height
        val pad = 5.dp.toPx()

        // Mini clock card
        val clkH = h * 0.34f
        drawRoundRect(
            color = clock,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, clkH),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, clkH),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(width = 0.9.dp.toPx())
        )

        val consoleTop = pad + clkH + 6.dp.toPx()
        val consoleH = (h - consoleTop - pad).coerceAtLeast(16.dp.toPx())

        // Left: knob + LEDs + OLED
        val knobR = 4.6.dp.toPx()
        val knobC = Offset(pad + knobR + 1.dp.toPx(), consoleTop + knobR + 0.5.dp.toPx())
        drawCircle(
            color = if (isLight) Color(0xFFD1D5DB) else Color(0xFF3F4654),
            radius = knobR,
            center = knobC
        )
        drawCircle(color = accent, radius = knobR * 0.45f, center = knobC)
        val ledMuted = if (isLight) Color(0xFF9CA3AF) else Color.White.copy(alpha = 0.25f)
        for (i in 0 until 4) {
            drawCircle(
                color = if (i < 2) accent else ledMuted,
                radius = 1.2.dp.toPx(),
                center = Offset(knobC.x + knobR + 4.dp.toPx() + i * 4.dp.toPx(), knobC.y)
            )
        }
        val oledY = consoleTop + consoleH * 0.46f
        val leftW = (w - pad * 2f) * 0.40f
        drawRoundRect(
            color = Color(0xFF0A0B0E),
            topLeft = Offset(pad, oledY),
            size = Size(leftW, consoleH * 0.52f),
            cornerRadius = CornerRadius(2.5.dp.toPx())
        )

        // Center: PLAY (accent) & PAUSE (charcoal)
        val midX = pad + leftW + 4.dp.toPx()
        val midW = (w - pad * 2f) * 0.20f
        val keyH = (consoleH - 3.dp.toPx()) * 0.5f
        drawRoundRect(
            color = accent,
            topLeft = Offset(midX, consoleTop),
            size = Size(midW, keyH),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF525866),
            topLeft = Offset(midX, consoleTop + keyH + 3.dp.toPx()),
            size = Size(midW, keyH),
            cornerRadius = CornerRadius(2.dp.toPx())
        )

        // Right: mini 6x5 speaker grille
        val rightX = midX + midW + 4.dp.toPx()
        val rightW = (w - pad - rightX).coerceAtLeast(10.dp.toPx())
        val dotColor = if (isLight) Color(0xFF272B33) else Color(0xFF0A0B0E)
        val stepX = rightW / 6f
        val stepY = consoleH / 5f
        for (r in 0 until 5) {
            for (c in 0 until 6) {
                drawCircle(
                    color = dotColor.copy(alpha = 0.78f),
                    radius = 1.dp.toPx(),
                    center = Offset(rightX + (c + 0.5f) * stepX, consoleTop + (r + 0.5f) * stepY)
                )
            }
        }
    }
}

@Composable
private fun Fb02StyleMiniPreview(
    baseArgb: Long,
    accentArgb: Long,
    clockCardArgb: Long
) {
    val isLight = isLightColor(baseArgb)
    val accent = Color(accentArgb)
    val base = Color(baseArgb)
    val clock = Color(clockCardArgb)
    val hairline = if (isLight) Color(0xFF14181A) else Color(0xFFF5F7FA)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(base)
    ) {
        val w = size.width
        val h = size.height
        val pad = 5.dp.toPx()
        val clkH = h * 0.36f
        drawRoundRect(
            color = clock,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, clkH),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, clkH),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(width = 0.9.dp.toPx())
        )

        val splitTop = pad + clkH + 2.dp.toPx()
        val splitBottom = h - 7.dp.toPx()
        drawLine(
            color = hairline.copy(alpha = 0.28f),
            start = Offset(w * 0.5f, splitTop),
            end = Offset(w * 0.5f, splitBottom),
            strokeWidth = 0.8.dp.toPx()
        )
        drawLine(
            color = hairline.copy(alpha = 0.42f),
            start = Offset(0f, splitBottom),
            end = Offset(w, splitBottom),
            strokeWidth = 1.dp.toPx()
        )

        // Black FB-02 badge in upper-right quadrant with 3 stepped bars
        val badgeW = 30.dp.toPx()
        val badgeH = 14.dp.toPx()
        val bx = w - pad - badgeW
        val by = splitTop + 6.dp.toPx()
        drawRoundRect(
            color = Color(0xFF0A0B0E),
            topLeft = Offset(bx, by),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        val barColors = listOf(Color(0xFFF8FAFC), Color(0xFF9CA3AF), Color(0xFF64748B).copy(alpha = 0.6f))
        barColors.forEachIndexed { idx, col ->
            drawLine(
                color = col,
                start = Offset(bx + 5.dp.toPx() + idx * 4.dp.toPx(), by + 3.dp.toPx()),
                end = Offset(bx + 5.dp.toPx() + idx * 4.dp.toPx(), by + badgeH - 3.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun MinimalSolidMiniPreview(
    baseArgb: Long,
    accentArgb: Long,
    clockCardArgb: Long
) {
    val accent = Color(accentArgb)
    val base = Color(baseArgb)
    val clock = Color(clockCardArgb)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(base)
    ) {
        val w = size.width
        val h = size.height
        val pad = 5.dp.toPx()
        val clkH = h * 0.46f
        drawRoundRect(
            color = clock,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, clkH),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, clkH),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(width = 0.9.dp.toPx())
        )
    }
}

@Composable
private fun CustomPhotoMiniPreview(
    baseImageUri: String?,
    baseArgb: Long,
    accentArgb: Long,
    clockCardArgb: Long
) {
    val accent = Color(accentArgb)
    val clock = Color(clockCardArgb)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(baseArgb))
    ) {
        if (!baseImageUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(baseImageUri),
                contentDescription = "Ảnh nền tùy chọn",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = Color(contrastingInkColor(baseArgb)).copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .size(20.dp)
            )
        }

        // Tiny clock card overlay matching stacked deck
        Box(
            modifier = Modifier
                .padding(5.dp)
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(clock)
                .border(0.9.dp, accent, RoundedCornerShape(4.dp))
        )
    }
}

private fun layerDescription(layer: StackedDeckLayer): String = when (layer) {
    StackedDeckLayer.BASE -> "Lớp nền phía sau các thẻ xếp lớp (áp dụng cho OP-1, FB-02, Trơn)"
    StackedDeckLayer.CLOCK_CARD -> "Mặt thẻ đồng hồ cỡ lớn phía trên"
    StackedDeckLayer.CLOCK_ACCENT -> "Viền thẻ đồng hồ, nút PLAY OP-1, đèn LED & ngày hôm nay"
    StackedDeckLayer.CLOCK_TEXT -> "Màu chữ số đồng hồ mảnh và dòng ngày dương lịch"
    StackedDeckLayer.CALENDAR_CARD -> "Màu nền thẻ Lịch tháng (chữ tự chỉnh tương phản)"
    StackedDeckLayer.UTILITY_CARD -> "Màu nền thẻ Câu nói, Thời tiết & Pin"
}
