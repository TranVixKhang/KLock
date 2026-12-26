package com.xiaomicalendar.lock.lunar

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class LunarDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeap: Boolean,
    val julianDay: Int
)

data class CanChiInfo(
    val year: String,
    val month: String,
    val day: String
)

/**
 * Exact Vietnamese Lunar Calendar converter (Ho Ngoc Duc astronomical algorithm, UTC+7 Vietnam).
 * Also provides Can Chi, Vietnamese holidays, and offline solar sunset calculation.
 */
object VietnameseLunarCalendar {

    private const val VIETNAM_TZ = 7.0

    private val CAN = arrayOf(
        "Giáp", "Ất", "Bính", "Đinh", "Mậu",
        "Kỷ", "Canh", "Tân", "Nhâm", "Quý"
    )

    private val CHI = arrayOf(
        "Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ",
        "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"
    )

    private fun intFloor(d: Double): Int = floor(d).toInt()

    fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    private fun getNewMoonDay(k: Int, timeZone: Double): Int {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 = c1 - 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 = c1 + 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 = c1 - 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 = c1 - 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 = c1 + 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltaT = if (t < -11) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        val jdNew = jd1 + c1 - deltaT
        return intFloor(jdNew + 0.5 + timeZone / 24.0)
    }

    private fun getSunLongitude(jdn: Int, timeZone: Double): Int {
        val t = (jdn - 2451545.5 - timeZone / 24.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * intFloor(l / (PI * 2))
        return intFloor(l / PI * 6)
    }

    private fun getLunarMonth11(yy: Int, timeZone: Double): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = intFloor(off / 29.530588853)
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm, timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int, timeZone: Double): Int {
        val k = intFloor((a11 - 2415021.076998695) / 29.530588853 + 0.5)
        var last: Int
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    fun convertSolarToLunar(day: Int, month: Int, year: Int, timeZone: Double = VIETNAM_TZ): LunarDate {
        val dayNumber = jdFromDate(day, month, year)
        val k = intFloor((dayNumber - 2415021.076998695) / 29.530588853)
        var monthStart = getNewMoonDay(k + 1, timeZone)
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, timeZone)
        }
        var a11 = getLunarMonth11(year, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = year
            a11 = getLunarMonth11(year - 1, timeZone)
        } else {
            lunarYear = year + 1
            b11 = getLunarMonth11(year + 1, timeZone)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = intFloor((monthStart - a11) / 29.0)
        var lunarLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) {
                    lunarLeap = true
                }
            }
        }
        if (lunarMonth > 12) {
            lunarMonth -= 12
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1
        }
        return LunarDate(lunarDay, lunarMonth, lunarYear, lunarLeap, dayNumber)
    }

    fun convertSolarToLunar(date: LocalDate): LunarDate =
        convertSolarToLunar(date.dayOfMonth, date.monthValue, date.year, VIETNAM_TZ)

    fun getCanChi(lunar: LunarDate): CanChiInfo {
        val yearCan = CAN[((lunar.year + 6) % 10 + 10) % 10]
        val yearChi = CHI[((lunar.year + 8) % 12 + 12) % 12]
        val monthCan = CAN[((lunar.year * 12 + lunar.month + 3) % 10 + 10) % 10]
        val monthChi = CHI[((lunar.month + 1) % 12 + 12) % 12]
        val dayCan = CAN[((lunar.julianDay + 9) % 10 + 10) % 10]
        val dayChi = CHI[((lunar.julianDay + 1) % 12 + 12) % 12]
        return CanChiInfo(
            year = "$yearCan $yearChi",
            month = "$monthCan $monthChi",
            day = "$dayCan $dayChi"
        )
    }

    fun getVietnamHoliday(date: LocalDate, lunar: LunarDate): String? {
        val solarHoliday = when (date.dayOfMonth to date.monthValue) {
            1 to 1 -> "Tết Dương Lịch"
            30 to 4 -> "Giải phóng miền Nam"
            1 to 5 -> "Quốc tế Lao động"
            2 to 9 -> "Quốc khánh VN"
            20 to 11 -> "Nhà giáo Việt Nam"
            25 to 12 -> "Giáng sinh"
            else -> null
        }
        if (solarHoliday != null) return solarHoliday

        if (!lunar.isLeap) {
            return when (lunar.day to lunar.month) {
                1 to 1 -> "Mùng 1 Tết Nguyên Đán"
                2 to 1 -> "Mùng 2 Tết Nguyên Đán"
                3 to 1 -> "Mùng 3 Tết Nguyên Đán"
                15 to 1 -> "Rằm Tháng Giêng"
                10 to 3 -> "Giỗ Tổ Hùng Vương"
                15 to 4 -> "Lễ Phật Đản"
                5 to 5 -> "Tết Đoan Ngọ"
                15 to 7 -> "Lễ Vu Lan"
                15 to 8 -> "Tết Trung Thu"
                23 to 12 -> "Ông Công Ông Táo"
                else -> null
            }
        }
        return null
    }

    fun formatCompactLunar(lunar: LunarDate): String =
        if (lunar.day == 1) "${lunar.day}/${lunar.month}" else "${lunar.day}"

    fun vietnameseWeekday(dayOfWeekValue: Int): String = when (dayOfWeekValue) {
        1 -> "Thứ 2"
        2 -> "Thứ 3"
        3 -> "Thứ 4"
        4 -> "Thứ 5"
        5 -> "Thứ 6"
        6 -> "Thứ 7"
        else -> "Chủ Nhật"
    }

    /**
     * Computes local sunset time (HH:mm) offline using NOAA solar approximation.
     * Defaults to Ho Chi Minh City (10.82°N, 106.63°E, UTC+7).
     */
    fun estimateSunsetTime(
        date: LocalDate,
        latitudeDeg: Double = 10.82,
        longitudeDeg: Double = 106.63,
        tzOffsetHours: Double = 7.0
    ): String {
        val dayOfYear = date.dayOfYear
        val gamma = 2.0 * PI / 365.0 * (dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)

        val latRad = Math.toRadians(latitudeDeg)
        val zenithRad = Math.toRadians(90.833)
        val cosHa = ((cos(zenithRad) / (cos(latRad) * cos(decl))) - tan(latRad) * tan(decl))
            .coerceIn(-1.0, 1.0)
        val haDeg = Math.toDegrees(acos(cosHa))
        val sunsetUtcMinutes = 720.0 - 4.0 * (longitudeDeg - haDeg) - eqTime
        val localMinutes = ((sunsetUtcMinutes + tzOffsetHours * 60.0).toInt() % 1440 + 1440) % 1440
        val hh = localMinutes / 60
        val mm = localMinutes % 60
        return String.format("%02d:%02d", hh, mm)
    }
}
