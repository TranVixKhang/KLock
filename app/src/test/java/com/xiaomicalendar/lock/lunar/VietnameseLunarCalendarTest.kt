package com.xiaomicalendar.lock.lunar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VietnameseLunarCalendarTest {

    @Test
    fun testDec26_2026_lunarAndCanChi() {
        val date = LocalDate.of(2026, 12, 26)
        val lunar = VietnameseLunarCalendar.convertSolarToLunar(date)
        val canChi = VietnameseLunarCalendar.getCanChi(lunar)

        assertEquals(18, lunar.day)
        assertEquals(11, lunar.month)
        assertEquals(2026, lunar.year)
        assertFalse(lunar.isLeap)
        assertEquals("Bính Ngọ", canChi.year)
        assertEquals("Canh Tý", canChi.month)
        assertEquals("Giáp Tuất", canChi.day)
    }

    @Test
    fun testTet2027_DinhMui() {
        val date = LocalDate.of(2027, 2, 6)
        val lunar = VietnameseLunarCalendar.convertSolarToLunar(date)
        val canChi = VietnameseLunarCalendar.getCanChi(lunar)

        assertEquals(1, lunar.day)
        assertEquals(1, lunar.month)
        assertEquals(2027, lunar.year)
        assertEquals("Đinh Mùi", canChi.year)
        assertEquals("Mùng 1 Tết Nguyên Đán", VietnameseLunarCalendar.getVietnamHoliday(date, lunar))
    }

    @Test
    fun testGioToHungVuong_2027() {
        val date = LocalDate.of(2027, 4, 16)
        val lunar = VietnameseLunarCalendar.convertSolarToLunar(date)
        assertEquals(10, lunar.day)
        assertEquals(3, lunar.month)
        assertEquals("Giỗ Tổ Hùng Vương", VietnameseLunarCalendar.getVietnamHoliday(date, lunar))
    }

    @Test
    fun testSunsetTime_ReasonableVietnamRange() {
        val sunset = VietnameseLunarCalendar.estimateSunsetTime(LocalDate.of(2026, 12, 26))
        assertTrue("Expected HH:mm format, got $sunset", sunset.matches(Regex("\\d{2}:\\d{2}")))
        val hour = sunset.substring(0, 2).toInt()
        assertTrue("Vietnam sunset hour should be 17-18, got $sunset", hour in 17..18)
    }
}
