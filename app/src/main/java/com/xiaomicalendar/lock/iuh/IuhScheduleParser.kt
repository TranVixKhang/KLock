package com.xiaomicalendar.lock.iuh

import org.json.JSONObject
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class IuhSessionType(val prefix: String) {
    THEORY("[LT]"),
    PRACTICE("[TH]"),
    EXAM("[Thi]"),
    SUSPENDED("[Nghỉ]")
}

data class IuhParsedSession(
    val date: LocalDate,
    val subjectName: String,
    val type: IuhSessionType,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val periodLabel: String,
    val room: String,
    val lecturer: String,
    val groupInfo: String
) {
    val formattedTitle: String
        get() = "${type.prefix} $subjectName".trim()

    fun buildDescription(): String {
        val parts = mutableListOf<String>()
        if (periodLabel.isNotBlank()) parts.add("Tiết: $periodLabel")
        if (lecturer.isNotBlank()) parts.add("GV: $lecturer")
        if (groupInfo.isNotBlank()) parts.add(groupInfo)
        parts.add(KLOCK_IUH_MARKER)
        return parts.joinToString("\n")
    }

    companion object {
        const val KLOCK_IUH_MARKER = "[KLock-IUH]"
    }
}

data class IuhWeekParseResult(
    val hasTable: Boolean,
    val weekStartDate: LocalDate?,
    val weekEndDate: LocalDate?,
    val sessions: List<IuhParsedSession>
)

data class IuhSyncSummary(
    val weeksScanned: Int,
    val added: Int,
    val updated: Int,
    val deleted: Int,
    val skippedDuplicates: Int
) {
    fun formatVietnamese(): String =
        "Đã quét $weeksScanned tuần · Thêm $added · Cập nhật $updated · Xóa $deleted · Bỏ trùng $skippedDuplicates"
}

/**
 * Official IUH (Industrial University of Ho Chi Minh City) class period timetable & DOM parser
 * for https://sv.iuh.edu.vn/lich-theo-tuan.html (ASC Soft student portal).
 */
object IuhScheduleParser {

    // Official IUH period schedule (1..16): Triple(startHour, startMinute, Pair(endHour, endMinute))
    private val PERIOD_TIMES: Map<Int, Pair<Pair<Int, Int>, Pair<Int, Int>>> = mapOf(
        1 to ((6 to 30) to (7 to 20)),
        2 to ((7 to 20) to (8 to 10)),
        3 to ((8 to 10) to (9 to 0)),
        4 to ((9 to 10) to (10 to 0)),
        5 to ((10 to 0) to (10 to 50)),
        6 to ((10 to 50) to (11 to 40)),
        7 to ((12 to 30) to (13 to 20)),
        8 to ((13 to 20) to (14 to 10)),
        9 to ((14 to 10) to (15 to 0)),
        10 to ((15 to 10) to (16 to 0)),
        11 to ((16 to 0) to (16 to 50)),
        12 to ((16 to 50) to (17 to 40)),
        13 to ((18 to 0) to (18 to 50)),
        14 to ((18 to 50) to (19 to 40)),
        15 to ((19 to 40) to (20 to 30)),
        16 to ((20 to 30) to (21 to 20))
    )

    private val DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun periodRangeToTime(startPeriod: Int, endPeriod: Int): Pair<Pair<Int, Int>, Pair<Int, Int>> {
        val s = startPeriod.coerceIn(1, 16)
        val e = endPeriod.coerceIn(s, 16)
        val start = PERIOD_TIMES[s]?.first ?: (7 to 0)
        val end = PERIOD_TIMES[e]?.second ?: ((start.first + 2).coerceAtMost(22) to start.second)
        return start to end
    }

    /**
     * Normalizes event titles for cross-source deduplication:
     * strips prefixes like [LT], [TH], [Thi], [Lý thuyết], [Thực hành], [Lịch thi],
     * removes Vietnamese diacritics, and lowercases.
     */
    fun normalizeSubjectForDedup(rawTitle: String): String {
        val stripped = rawTitle
            .replace(Regex("^\\s*\\[[^\\]]+\\]\\s*"), "")
            .replace(Regex("\\s*\\([^)]*\\)\\s*$"), "")
            .trim()
        val nfd = Normalizer.normalize(stripped, Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace("đ", "d")
            .replace("Đ", "d")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    /**
     * JavaScript injected into sv.iuh.edu.vn/lich-theo-tuan.html to extract the visible week's
     * column dates and schedule cards into a clean JSON string.
     */
    val EXTRACT_WEEK_JS: String = """
        (function() {
          try {
            var dateRe = /(\d{2}\/\d{2}\/\d{4})/;
            var tables = Array.prototype.slice.call(document.querySelectorAll('table'));
            var targetTable = null;
            var colDates = [];
            for (var t = 0; t < tables.length; t++) {
              var ths = tables[t].querySelectorAll('thead th, tr:first-child th, tr:first-child td');
              var foundDates = [];
              for (var c = 0; c < ths.length; c++) {
                var m = (ths[c].innerText || '').match(dateRe);
                foundDates.push(m ? m[1] : null);
              }
              var validCount = foundDates.filter(Boolean).length;
              if (validCount >= 5) {
                targetTable = tables[t];
                colDates = foundDates;
                break;
              }
            }
            if (!targetTable) {
              return JSON.stringify({ hasTable: false, dates: [], items: [] });
            }
            var items = [];
            var rows = targetTable.querySelectorAll('tbody tr');
            if (!rows.length) rows = targetTable.querySelectorAll('tr');
            for (var r = 0; r < rows.length; r++) {
              var cells = rows[r].querySelectorAll('td');
              for (var c = 0; c < cells.length; c++) {
                var dateStr = colDates[c] || null;
                if (!dateStr) continue;
                var cards = cells[c].querySelectorAll('div.content, div[class*="color-"], div.box-lich');
                if (!cards.length) {
                  var rawCell = (cells[c].innerText || '').trim();
                  if (rawCell.indexOf('Tiết') >= 0 || rawCell.indexOf('Phòng') >= 0) {
                    cards = [cells[c]];
                  }
                }
                for (var k = 0; k < cards.length; k++) {
                  var card = cards[k];
                  var txt = (card.innerText || '').trim();
                  if (!txt || txt.length < 4) continue;
                  var cls = (card.className || '') + ' ' + ((card.parentElement && card.parentElement.className) || '');
                  var bg = '';
                  try { bg = window.getComputedStyle(card).backgroundColor || ''; } catch(e) {}
                  var titleEl = card.querySelector('b, strong, a, .title, p:first-child');
                  var titleTxt = titleEl ? (titleEl.innerText || '').trim() : '';
                  items.push({
                    date: dateStr,
                    title: titleTxt,
                    text: txt,
                    cls: cls,
                    bg: bg
                  });
                }
              }
            }
            var validDates = colDates.filter(Boolean);
            return JSON.stringify({
              hasTable: true,
              dates: validDates,
              items: items
            });
          } catch (err) {
            return JSON.stringify({ hasTable: false, dates: [], items: [], error: String(err) });
          }
        })();
    """.trimIndent()

    /**
     * JavaScript to advance sv.iuh.edu.vn/lich-theo-tuan.html to the next week.
     */
    val CLICK_NEXT_WEEK_JS: String = """
        (function() {
          var byId = document.getElementById('btn_Tiep') || document.getElementById('btnNext');
          if (byId) { byId.click(); return 'clicked_id'; }
          var candidates = document.querySelectorAll('button, a, input[type="button"], input[type="submit"]');
          for (var i = 0; i < candidates.length; i++) {
            var el = candidates[i];
            var txt = ((el.innerText || el.value || el.title || '') + '').trim().toLowerCase();
            if (txt === 'tiếp' || txt.indexOf('tuần kế') >= 0 || txt.indexOf('tiếp >') >= 0 || txt === 'next') {
              el.click();
              return 'clicked_text:' + txt;
            }
            if (el.querySelector && (el.querySelector('.fa-angle-right') || el.querySelector('.fa-chevron-right'))) {
              el.click();
              return 'clicked_icon';
            }
          }
          return 'not_found';
        })();
    """.trimIndent()

    fun parseWeekJson(rawJson: String): IuhWeekParseResult {
        val cleaned = unquoteEvaluateJsResult(rawJson)
        if (cleaned.isBlank()) return IuhWeekParseResult(false, null, null, emptyList())
        return try {
            val root = JSONObject(cleaned)
            val hasTable = root.optBoolean("hasTable", false)
            if (!hasTable) return IuhWeekParseResult(false, null, null, emptyList())

            val datesArr = root.optJSONArray("dates")
            val parsedDates = mutableListOf<LocalDate>()
            if (datesArr != null) {
                for (i in 0 until datesArr.length()) {
                    parseDateOrNull(datesArr.optString(i))?.let { parsedDates.add(it) }
                }
            }
            val weekStart = parsedDates.minOrNull()
            val weekEnd = parsedDates.maxOrNull()

            val itemsArr = root.optJSONArray("items")
            val sessions = mutableListOf<IuhParsedSession>()
            if (itemsArr != null) {
                for (i in 0 until itemsArr.length()) {
                    val obj = itemsArr.optJSONObject(i) ?: continue
                    val date = parseDateOrNull(obj.optString("date")) ?: continue
                    val rawText = obj.optString("text").trim()
                    if (rawText.isBlank()) continue
                    val rawTitle = obj.optString("title").trim()
                    val cls = obj.optString("cls").lowercase()
                    val bg = obj.optString("bg").lowercase()

                    val parsed = parseCard(date, rawTitle, rawText, cls, bg)
                    if (parsed != null && parsed.type != IuhSessionType.SUSPENDED) {
                        sessions.add(parsed)
                    }
                }
            }
            IuhWeekParseResult(true, weekStart, weekEnd, sessions)
        } catch (_: Exception) {
            IuhWeekParseResult(false, null, null, emptyList())
        }
    }

    internal fun parseCard(
        date: LocalDate,
        rawTitle: String,
        rawText: String,
        cls: String,
        bg: String
    ): IuhParsedSession? {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        val lowerAll = rawText.lowercase()
        val type = when {
            cls.contains("tamngung") || cls.contains("tam-ngung") ||
                lowerAll.contains("tạm ngưng") || lowerAll.contains("tam ngung") -> IuhSessionType.SUSPENDED
            cls.contains("lichthi") || cls.contains("lich-thi") ||
                lowerAll.contains("lịch thi") || lowerAll.contains("thi cuối kỳ") ||
                lowerAll.contains("thi giữa kỳ") || lowerAll.contains("phòng thi") -> IuhSessionType.EXAM
            cls.contains("thuchanh") || cls.contains("thuc-hanh") || cls.contains("lichhoc-th") ||
                lowerAll.contains("thực hành") || lowerAll.contains("thí nghiệm") ||
                lowerAll.contains("nhóm:") || lowerAll.contains("nhom:") ||
                bg.contains("113, 203") || bg.contains("76, 175") -> IuhSessionType.PRACTICE
            else -> IuhSessionType.THEORY
        }
        if (type == IuhSessionType.SUSPENDED) {
            return IuhParsedSession(date, "", type, 0, 0, 0, 0, "", "", "", "")
        }

        // Extract subject name cleanly
        val subject = (rawTitle.takeIf { it.isNotBlank() && !it.lowercase().startsWith("tiết") }
            ?: lines.firstOrNull { l ->
                val ll = l.lowercase()
                !ll.startsWith("tiết") && !ll.startsWith("phòng") && !ll.startsWith("gv") && !ll.startsWith("giờ")
            }
            ?: lines.first())
            .replace(Regex("^\\s*\\[[^\\]]+\\]\\s*"), "")
            .trim()
        if (subject.isBlank()) return null

        // Extract period range (e.g. "Tiết: 1 - 3", "Tiết 7-9", "Tiết: 4 -> 6")
        val periodMatch = Regex("(?i)ti[ếe]t\\s*:?\\s*(\\d{1,2})\\s*(?:[-–>]|->|đến)?\\s*(\\d{1,2})?").find(rawText)
        val startPeriod = periodMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
        val endPeriod = periodMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: startPeriod

        // Explicit exam/class time (e.g. "Giờ: 07:30 - 09:00" or "07g30")
        val timeRangeMatch = Regex("(\\d{1,2})[:hHg](\\d{2})\\s*[-–]\\s*(\\d{1,2})[:hHg](\\d{2})").find(rawText)
        val singleTimeMatch = Regex("(?i)gi[ờo]\\s*:?\\s*(\\d{1,2})[:hHg](\\d{2})").find(rawText)

        val (startHM, endHM) = when {
            timeRangeMatch != null -> {
                val sh = timeRangeMatch.groupValues[1].toInt().coerceIn(0, 23)
                val sm = timeRangeMatch.groupValues[2].toInt().coerceIn(0, 59)
                val eh = timeRangeMatch.groupValues[3].toInt().coerceIn(0, 23)
                val em = timeRangeMatch.groupValues[4].toInt().coerceIn(0, 59)
                (sh to sm) to (eh to em)
            }
            singleTimeMatch != null -> {
                val sh = singleTimeMatch.groupValues[1].toInt().coerceIn(0, 23)
                val sm = singleTimeMatch.groupValues[2].toInt().coerceIn(0, 59)
                val endTotal = sh * 60 + sm + 90
                (sh to sm) to ((endTotal / 60).coerceAtMost(23) to (endTotal % 60))
            }
            startPeriod != null && endPeriod != null -> periodRangeToTime(startPeriod, endPeriod)
            else -> (7 to 0) to (9 to 0)
        }

        val periodLabel = when {
            startPeriod != null && endPeriod != null && endPeriod > startPeriod -> "$startPeriod - $endPeriod"
            startPeriod != null -> "$startPeriod"
            else -> ""
        }

        val room = Regex("(?i)ph[òo]ng(?:\\s*h[ọo]c|\\s*thi)?\\s*:?\\s*([^\\n]+)").find(rawText)
            ?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val lecturer = Regex("(?i)(?:gv|gi[ảa]ng\\s*vi[êe]n)\\s*:?\\s*([^\\n]+)").find(rawText)
            ?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val groupInfo = lines.firstOrNull { l ->
            val ll = l.lowercase()
            ll.startsWith("nhóm") || ll.startsWith("nhom") || ll.startsWith("lớp") ||
                Regex("^[A-Z]{2,}[0-9]{2,}").containsMatchIn(l)
        }.orEmpty()

        return IuhParsedSession(
            date = date,
            subjectName = subject,
            type = type,
            startHour = startHM.first,
            startMinute = startHM.second,
            endHour = endHM.first,
            endMinute = endHM.second,
            periodLabel = periodLabel,
            room = room,
            lecturer = lecturer,
            groupInfo = groupInfo
        )
    }

    private fun parseDateOrNull(str: String?): LocalDate? {
        if (str.isNullOrBlank()) return null
        return try {
            LocalDate.parse(str.trim(), DATE_FMT)
        } catch (_: Exception) {
            null
        }
    }

    private fun unquoteEvaluateJsResult(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed == "null" || trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            try {
                JSONObject("{\"v\":$trimmed}").getString("v")
            } catch (_: Exception) {
                trimmed.removeSurrounding("\"")
            }
        } else {
            trimmed
        }
    }
}
