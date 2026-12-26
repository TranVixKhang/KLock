package com.xiaomicalendar.lock.iuh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class IuhScheduleParserTest {

    @Test
    fun periodRangeMapsToOfficialIuhHours() {
        val (s1, e1) = IuhScheduleParser.periodRangeToTime(1, 3)
        assertEquals(6 to 30, s1)
        assertEquals(9 to 0, e1)

        val (s2, e2) = IuhScheduleParser.periodRangeToTime(7, 9)
        assertEquals(12 to 30, s2)
        assertEquals(15 to 0, e2)

        val (s3, e3) = IuhScheduleParser.periodRangeToTime(13, 15)
        assertEquals(18 to 0, s3)
        assertEquals(20 to 30, e3)
    }

    @Test
    fun normalizeSubjectMatchesOldPrefixes() {
        val a = IuhScheduleParser.normalizeSubjectForDedup("[Lý thuyết] Lập trình Android")
        val b = IuhScheduleParser.normalizeSubjectForDedup("[LT] Lập trình Android")
        assertEquals(a, b)
        assertEquals("lap trinh android", a)
    }

    @Test
    fun parseCardClassifiesTheoryPracticeExamAndSuspended() {
        val date = LocalDate.of(2026, 12, 28)

        val lt = IuhScheduleParser.parseCard(
            date = date,
            rawTitle = "Lập trình Android",
            rawText = "Lập trình Android\nDHKTPM19A - 4203001\nTiết: 1 - 3\nPhòng: H3.1\nGV: Nguyễn Văn A",
            cls = "content color-lichhoc",
            bg = ""
        )
        assertNotNull(lt)
        assertEquals("[LT] Lập trình Android", lt!!.formattedTitle)
        assertEquals("H3.1", lt.room)
        assertEquals(6, lt.startHour)
        assertEquals(30, lt.startMinute)
        assertEquals(9, lt.endHour)
        assertEquals(0, lt.endMinute)
        assertTrue(lt.buildDescription().contains("[KLock-IUH]"))

        val th = IuhScheduleParser.parseCard(
            date = date,
            rawTitle = "Lập trình Android",
            rawText = "Lập trình Android\nNhóm: 1\nTiết: 7 - 9\nPhòng: H5.02\nGV: Trần B",
            cls = "content color-lichhoc",
            bg = ""
        )
        assertEquals(IuhSessionType.PRACTICE, th!!.type)
        assertEquals("[TH] Lập trình Android", th.formattedTitle)

        val exam = IuhScheduleParser.parseCard(
            date = date,
            rawTitle = "Cấu trúc dữ liệu",
            rawText = "Cấu trúc dữ liệu\nLịch thi cuối kỳ\nGiờ: 07:30 - 09:00\nPhòng: B2.05",
            cls = "content color-lichthi",
            bg = ""
        )
        assertEquals(IuhSessionType.EXAM, exam!!.type)
        assertEquals(7, exam.startHour)
        assertEquals(30, exam.startMinute)
        assertEquals(9, exam.endHour)
        assertEquals(0, exam.endMinute)

        val suspended = IuhScheduleParser.parseCard(
            date = date,
            rawTitle = "Toán cao cấp",
            rawText = "Toán cao cấp\nTạm ngưng\nTiết: 4 - 6",
            cls = "content color-tamngung",
            bg = ""
        )
        assertEquals(IuhSessionType.SUSPENDED, suspended!!.type)
    }
}
