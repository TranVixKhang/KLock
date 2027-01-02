package com.xiaomicalendar.lock.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.xiaomicalendar.lock.calendar.CalendarEventItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap

data class WallpaperBleedData(
    val deep: Color,
    val primary: Color,
    val highlight: Color,
    val preBlurredBg: ImageBitmap? = null
)

/**
 * Process-wide in-memory cache so LockScreenActivity renders on frame 0 with zero
 * DataStore / SQLite / disk photo decode / GPU blur stall — even on double-tap to wake on budget phones.
 */
object KLockRuntimeCache {
    @Volatile
    var settings: AppSettings? = null

    @Volatile
    var eventsMonth: YearMonth? = null

    @Volatile
    var eventsMap: Map<LocalDate, List<CalendarEventItem>> = emptyMap()

    @Volatile
    var weather: WeatherSnapshot? = null

    private val bleedMap = ConcurrentHashMap<String, WallpaperBleedData>()
    private val wallpaperBitmapMap = ConcurrentHashMap<String, ImageBitmap>()

    fun getCachedBleed(uriString: String): WallpaperBleedData? = bleedMap[uriString]

    fun getCachedWallpaper(uriString: String): ImageBitmap? = wallpaperBitmapMap[uriString]

    suspend fun getOrDecodeWallpaper(context: Context, uriString: String): ImageBitmap? {
        wallpaperBitmapMap[uriString]?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / sample > 960) sample *= 2

                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@withContext null

                val img = bmp.asImageBitmap()
                if (wallpaperBitmapMap.size > 6) wallpaperBitmapMap.clear()
                wallpaperBitmapMap[uriString] = img
                img
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun prewarmAllSlots(context: Context, settings: AppSettings) {
        this.settings = settings
        for (slot in 0..2) {
            val uri = settings.slotUri(slot)
            if (!uri.isNullOrBlank()) {
                getOrDecodeWallpaper(context, uri)
                getOrComputeBleed(context, uri)
            }
        }
        settings.stackedDeckBaseImageUri?.takeIf { it.isNotBlank() }?.let { uri ->
            getOrDecodeWallpaper(context, uri)
        }
        settings.stackedDeckClockImageUri?.takeIf { it.isNotBlank() }?.let { uri ->
            getOrDecodeWallpaper(context, uri)
        }
    }

    suspend fun getOrComputeBleed(context: Context, uriString: String): WallpaperBleedData? {
        bleedMap[uriString]?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@withContext null

                val tinyW = 36
                val tinyH = 64
                val scaled = Bitmap.createScaledBitmap(raw, tinyW, tinyH, true)
                if (scaled != raw) raw.recycle()

                val pixels = IntArray(tinyW * tinyH)
                scaled.getPixels(pixels, 0, tinyW, 0, 0, tinyW, tinyH)

                var r1 = 0L; var g1 = 0L; var b1 = 0L; var c1 = 0L
                var r2 = 0L; var g2 = 0L; var b2 = 0L; var c2 = 0L
                for (y in 0 until tinyH) {
                    for (x in 0 until tinyW) {
                        val p = pixels[y * tinyW + x]
                        val r = (p shr 16) and 0xFF
                        val g = (p shr 8) and 0xFF
                        val b = p and 0xFF
                        if (y < tinyH / 2) { r1 += r; g1 += g; b1 += b; c1++ }
                        else { r2 += r; g2 += g; b2 += b; c2++ }
                    }
                }
                val blurredPixels = fastBoxBlur(pixels, tinyW, tinyH, radius = 4)
                val finalPixels = fastBoxBlur(blurredPixels, tinyW, tinyH, radius = 4)
                val outBmp = Bitmap.createBitmap(tinyW, tinyH, Bitmap.Config.ARGB_8888)
                outBmp.setPixels(finalPixels, 0, tinyW, 0, 0, tinyW, tinyH)
                scaled.recycle()

                val ar1 = (r1 / c1.coerceAtLeast(1L)).toInt()
                val ag1 = (g1 / c1.coerceAtLeast(1L)).toInt()
                val ab1 = (b1 / c1.coerceAtLeast(1L)).toInt()
                val ar2 = (r2 / c2.coerceAtLeast(1L)).toInt()
                val ag2 = (g2 / c2.coerceAtLeast(1L)).toInt()
                val ab2 = (b2 / c2.coerceAtLeast(1L)).toInt()

                val data = WallpaperBleedData(
                    deep = Color((ar1 * 0.48f).toInt(), (ag1 * 0.48f).toInt(), (ab1 * 0.48f).toInt()),
                    primary = Color(ar1, ag1, ab1),
                    highlight = Color(
                        (ar2 * 1.12f + 22f).toInt().coerceAtMost(238),
                        (ag2 * 1.12f + 22f).toInt().coerceAtMost(242),
                        (ab2 * 1.12f + 22f).toInt().coerceAtMost(246)
                    ),
                    preBlurredBg = outBmp.asImageBitmap()
                )
                if (bleedMap.size > 6) bleedMap.clear()
                bleedMap[uriString] = data
                data
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun fastBoxBlur(src: IntArray, w: Int, h: Int, radius: Int): IntArray {
        val temp = IntArray(w * h)
        val dst = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var r = 0; var g = 0; var b = 0; var cnt = 0
                val x0 = (x - radius).coerceAtLeast(0)
                val x1 = (x + radius).coerceAtMost(w - 1)
                for (ix in x0..x1) {
                    val p = src[row + ix]
                    r += (p shr 16) and 0xFF
                    g += (p shr 8) and 0xFF
                    b += p and 0xFF
                    cnt++
                }
                temp[row + x] = (0xFF shl 24) or ((r / cnt) shl 16) or ((g / cnt) shl 8) or (b / cnt)
            }
        }
        for (x in 0 until w) {
            for (y in 0 until h) {
                var r = 0; var g = 0; var b = 0; var cnt = 0
                val y0 = (y - radius).coerceAtLeast(0)
                val y1 = (y + radius).coerceAtMost(h - 1)
                for (iy in y0..y1) {
                    val p = temp[iy * w + x]
                    r += (p shr 16) and 0xFF
                    g += (p shr 8) and 0xFF
                    b += p and 0xFF
                    cnt++
                }
                dst[y * w + x] = (0xFF shl 24) or ((r / cnt) shl 16) or ((g / cnt) shl 8) or (b / cnt)
            }
        }
        return dst
    }
}
