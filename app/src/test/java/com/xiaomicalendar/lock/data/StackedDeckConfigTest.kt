package com.xiaomicalendar.lock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StackedDeckConfigTest {

    @Test
    fun themeFromKey_defaultsToClassicGlass() {
        assertEquals(LockScreenTheme.CLASSIC_GLASS, LockScreenTheme.fromKey(null))
        assertEquals(LockScreenTheme.CLASSIC_GLASS, LockScreenTheme.fromKey("unknown"))
        assertEquals(LockScreenTheme.STACKED_DECK, LockScreenTheme.fromKey("stacked_deck"))
    }

    @Test
    fun backgroundStyleFromKey_defaultsToOp1ConsoleAndRoundTripsAllStyles() {
        assertEquals(4, StackedDeckBackgroundStyle.entries.size)
        assertEquals(StackedDeckBackgroundStyle.OP1_CONSOLE, StackedDeckBackgroundStyle.fromKey(null))
        assertEquals(StackedDeckBackgroundStyle.OP1_CONSOLE, StackedDeckBackgroundStyle.fromKey(""))
        assertEquals(StackedDeckBackgroundStyle.OP1_CONSOLE, StackedDeckBackgroundStyle.fromKey("unknown"))

        assertEquals(StackedDeckBackgroundStyle.OP1_CONSOLE, StackedDeckBackgroundStyle.fromKey("op1_console"))
        assertEquals(StackedDeckBackgroundStyle.FB02_SPLIT, StackedDeckBackgroundStyle.fromKey("fb02_split"))
        assertEquals(StackedDeckBackgroundStyle.MINIMAL_SOLID, StackedDeckBackgroundStyle.fromKey("minimal_solid"))
        assertEquals(StackedDeckBackgroundStyle.CUSTOM_PHOTO, StackedDeckBackgroundStyle.fromKey("custom_photo"))

        for (style in StackedDeckBackgroundStyle.entries) {
            assertEquals(style, StackedDeckBackgroundStyle.fromKey(style.key))
            assertTrue("Label should not be blank for $style", style.label.isNotBlank())
        }
    }

    @Test
    fun presets_hasFiveDistinctEntriesAndMatchesSpecIds() {
        assertEquals(5, StackedDeckPresets.size)
        assertEquals(5, StackedDeckPresets.map { it.id }.toSet().size)
        assertEquals("cream_amber", StackedDeckPresets.first().id)
        assertEquals(
            listOf(
                "cream_amber",
                "silver_charcoal",
                "concrete_gray",
                "industrial_orange",
                "midnight_snow"
            ),
            StackedDeckPresets.map { it.id }
        )
        assertEquals(18, StackedDeckColorSwatches.size)
        assertEquals(18, StackedDeckColorSwatches.toSet().size)
    }

    @Test
    fun parseHexColorOrNull_handlesValidAndMalformedInputs() {
        assertEquals(0xFFE9D9BEL, parseHexColorOrNull("#E9D9BE"))
        assertEquals(0xFFE9D9BEL, parseHexColorOrNull("  e9d9be "))
        assertEquals("#E9D9BE", formatHexColor(0xFFE9D9BEL))
        assertEquals("#00000F", formatHexColor(0xFF00000FL))
        assertNull(parseHexColorOrNull(""))
        assertNull(parseHexColorOrNull("#12345"))
        assertNull(parseHexColorOrNull("#ZZZZZZ"))
        assertNull(parseHexColorOrNull("#1234567"))
        assertNull(parseHexColorOrNull("-12345"))
        assertNull(parseHexColorOrNull("+12345"))
    }

    @Test
    fun hsvRoundTrip_preservesOpaqueColorAndClampsInputs() {
        val pureRed = hsvToArgbLong(0f, 1f, 1f)
        assertEquals(0xFFFF0000L, pureRed)
        val (h, s, v) = argbLongToHsv(pureRed)
        assertEquals(0f, h, 0.5f)
        assertEquals(1f, s, 0.01f)
        assertEquals(1f, v, 0.01f)

        val clamped = hsvToArgbLong(400f, 2f, -0.5f)
        assertEquals(0xFF000000L, clamped)

        val samples = listOf(0xFF00FF00L, 0xFF0000FFL, 0xFFFF00FFL, 0xFFE07A3FL, 0xFF60A5FAL)
        for (sample in samples) {
            val (sh, ss, sv) = argbLongToHsv(sample)
            val roundTripped = hsvToArgbLong(sh, ss, sv)
            assertEquals(0xFFL, (roundTripped ushr 24) and 0xFFL)
            val origR = ((sample shr 16) and 0xFFL).toInt()
            val origG = ((sample shr 8) and 0xFFL).toInt()
            val origB = (sample and 0xFFL).toInt()
            val rtR = ((roundTripped shr 16) and 0xFFL).toInt()
            val rtG = ((roundTripped shr 8) and 0xFFL).toInt()
            val rtB = (roundTripped and 0xFFL).toInt()
            assertTrue(kotlin.math.abs(origR - rtR) <= 1)
            assertTrue(kotlin.math.abs(origG - rtG) <= 1)
            assertTrue(kotlin.math.abs(origB - rtB) <= 1)
        }
    }

    @Test
    fun contrastingInkColor_picksDarkOnLightAndLightOnDark() {
        assertTrue(isLightColor(0xFFF6EFE2L))
        assertEquals(0xFF14181AL, contrastingInkColor(0xFFF6EFE2L))
        assertFalse(isLightColor(0xFF0E1113L))
        assertEquals(0xFFF5F7FAL, contrastingInkColor(0xFF0E1113L))
        assertEquals(0xFF14181AL, contrastingInkColor(0xFFFFFFFFL))
        assertEquals(0xFFF5F7FAL, contrastingInkColor(0xFF000000L))
    }

    @Test
    fun colorsWithLayerColor_updatesOnlyTargetLayer() {
        val initial = StackedDeckPresets.first().colors
        val updated = initial.withLayerColor(StackedDeckLayer.CLOCK_ACCENT, 0xFF112233L)
        assertEquals(0xFF112233L, updated.colorFor(StackedDeckLayer.CLOCK_ACCENT))
        assertEquals(initial.baseColor, updated.baseColor)
        assertEquals(initial.clockCardColor, updated.clockCardColor)
        assertEquals(initial.clockTextColor, updated.clockTextColor)
        assertEquals(initial.calendarCardColor, updated.calendarCardColor)
        assertEquals(initial.utilityCardColor, updated.utilityCardColor)

        for (layer in StackedDeckLayer.entries) {
            val modified = initial.withLayerColor(layer, 0xFFABCDEFL)
            assertEquals(0xFFABCDEFL, modified.colorFor(layer))
        }
    }

    @Test
    fun presets_matchSpecHexValues() {
        val byId = StackedDeckPresets.associateBy { it.id }

        assertEquals(
            StackedDeckColors(
                baseColor = 0xFFE9D9BEL,
                clockCardColor = 0xFF0E1113L,
                clockAccentColor = 0xFFE07A3FL,
                clockTextColor = 0xFFF5E6D3L,
                calendarCardColor = 0xFFF6EFE2L,
                utilityCardColor = 0xFF171A1DL
            ),
            byId.getValue("cream_amber").colors
        )
        assertEquals(
            StackedDeckColors(
                baseColor = 0xFFE5E7EBL,
                clockCardColor = 0xFF0B0C0EL,
                clockAccentColor = 0xFFD1D5DBL,
                clockTextColor = 0xFFF9FAFBL,
                calendarCardColor = 0xFFFFFFFFL,
                utilityCardColor = 0xFF181A1FL
            ),
            byId.getValue("silver_charcoal").colors
        )
        assertEquals(
            StackedDeckColors(
                baseColor = 0xFF23262BL,
                clockCardColor = 0xFF0E0F12L,
                clockAccentColor = 0xFF4B5563L,
                clockTextColor = 0xFFD8DEE9L,
                calendarCardColor = 0xFFC8D0D8L,
                utilityCardColor = 0xFF17191DL
            ),
            byId.getValue("concrete_gray").colors
        )
        assertEquals(
            StackedDeckColors(
                baseColor = 0xFFF97316L,
                clockCardColor = 0xFF0D0E10L,
                clockAccentColor = 0xFFFB923CL,
                clockTextColor = 0xFFFFF7EDL,
                calendarCardColor = 0xFFFFFBF5L,
                utilityCardColor = 0xFF18181BL
            ),
            byId.getValue("industrial_orange").colors
        )
        assertEquals(
            StackedDeckColors(
                baseColor = 0xFF172554L,
                clockCardColor = 0xFF090E1AL,
                clockAccentColor = 0xFF60A5FAL,
                clockTextColor = 0xFFEFF6FFL,
                calendarCardColor = 0xFFF1F5F9L,
                utilityCardColor = 0xFF1E293BL
            ),
            byId.getValue("midnight_snow").colors
        )
    }
}
