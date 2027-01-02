package com.xiaomicalendar.lock.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared Knowns UI motion scale and easing curves.
 * Enforces GPU-only transforms, no ease-in on UI interactions, and asymmetric open/close timing.
 */
object KnMotion {
    const val FastMs = 120
    const val BaseMs = 180
    const val SlowMs = 280
    const val GlideMs = 410
    const val TravelMs = 420

    val EaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseInOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

    val SpringGlide = spring<Float>(dampingRatio = 0.87f, stiffness = 380f)
    val SpringSnappy = spring<Float>(dampingRatio = 1.0f, stiffness = 460f)
}

/**
 * Strict 4dp spacing scale and concentric radius tokens.
 */
object KnSpace {
    val Xxs = 4.dp
    val Xs = 8.dp
    val Sm = 12.dp
    val Md = 16.dp
    val Lg = 20.dp
    val Xl = 24.dp
}

object KnRadius {
    val CardOuter = 16.dp
    val CardInset = 4.dp
    val CardInner = 12.dp
    val WellInset = 8.dp
    val WellInner = 8.dp
    val Control = 12.dp
    val Chip = 8.dp
    val Badge = 6.dp
    val Floor = 2.dp

    fun concentric(outer: Dp, inset: Dp): Dp = (outer - inset).coerceAtLeast(Floor)
}

/**
 * Canonical Knowns UI press scales.
 * Rows, tabs, segments, menu items, and calendar cells MUST use NONE.
 */
enum class KnPressScale(val targetScale: Float) {
    BUTTON(0.97f),
    CHIP(0.94f),
    HANDLE(0.90f),
    NONE(1.0f)
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

/**
 * Tactile clickable modifier with asymmetric press-down (120ms) / release (180ms) scale
 * strictly on GPU graphicsLayer. Automatically bypasses scaling for NONE or reduced motion.
 */
fun Modifier.knTactileClickable(
    pressScale: KnPressScale = KnPressScale.BUTTON,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    if (pressScale == KnPressScale.NONE || rememberReducedMotion()) {
        this.clickable(enabled = enabled, onClick = onClick)
    } else {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed && enabled) pressScale.targetScale else 1f,
            animationSpec = tween(
                durationMillis = if (isPressed) KnMotion.FastMs else KnMotion.BaseMs,
                easing = KnMotion.EaseOut
            ),
            label = "knPressScale"
        )
        this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    }
}

/**
 * Single GPU-translated sliding pill segmented control.
 * Never animates on first composition; segments never scale on press.
 */
@Composable
fun KnSlidingSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    outerRadius: Dp = KnRadius.Control,
    inset: Dp = KnSpace.Xxs,
    controlHeight: Dp = 40.dp
) {
    if (items.isEmpty()) return
    val tokens = LocalAuroraTokens.current
    val reduceMotion = rememberReducedMotion()
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val innerRadius = KnRadius.concentric(outerRadius, inset)

    val animatedIndex = remember { Animatable(safeIndex.toFloat()) }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(safeIndex, reduceMotion) {
        if (!hasInitialized || reduceMotion) {
            animatedIndex.snapTo(safeIndex.toFloat())
            hasInitialized = true
        } else {
            animatedIndex.animateTo(safeIndex.toFloat(), KnMotion.SpringGlide)
        }
    }

    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .height(controlHeight)
            .clip(RoundedCornerShape(outerRadius))
            .background(tokens.subTile)
            .padding(inset)
    ) {
        val segmentWidth = maxWidth / items.size
        val segmentWidthPx = with(density) { segmentWidth.toPx() }

        // Single sliding indicator pill moved purely via translationX
        Box(
            modifier = Modifier
                .width(segmentWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = animatedIndex.value * segmentWidthPx
                }
                .clip(RoundedCornerShape(innerRadius))
                .background(tokens.tabActiveBg)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, label ->
                val isSelected = idx == safeIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(innerRadius))
                        .knTactileClickable(pressScale = KnPressScale.NONE) {
                            onSelect(idx)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) tokens.tabActiveFg else tokens.ink2,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontFamily = NunitoRoundedFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
