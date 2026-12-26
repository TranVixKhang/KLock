package com.xiaomicalendar.lock.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class DeviceCalendar(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val color: Int
)

data class CalendarEventItem(
    val eventId: Long,
    val calendarId: Long,
    val calendarName: String,
    val title: String,
    val description: String,
    val location: String,
    val color: Int,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val date: LocalDate
) {
    fun formattedTimeRange(zoneId: ZoneId = ZoneId.systemDefault()): String {
        if (allDay) return "Cả ngày"
        val fmt = DateTimeFormatter.ofPattern("HH:mm")
        val startStr = Instant.ofEpochMilli(startMillis).atZone(zoneId).format(fmt)
        val endStr = Instant.ofEpochMilli(endMillis).atZone(zoneId).format(fmt)
        return if (endMillis > startMillis) "$startStr – $endStr" else startStr
    }
}

class CalendarRepository(private val context: Context) {

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Emits Unit immediately and whenever Android's Calendar Provider changes
     * (including background Google Calendar sync updates).
     */
    fun observeCalendarChanges(): Flow<Unit> = callbackFlow {
        trySend(Unit)
        if (!hasCalendarPermission()) {
            awaitClose { }
            return@callbackFlow
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val resolver = context.contentResolver
        try {
            resolver.registerContentObserver(CalendarContract.Events.CONTENT_URI, true, observer)
            resolver.registerContentObserver(CalendarContract.Instances.CONTENT_URI, true, observer)
        } catch (_: SecurityException) {
            // Permission revoked mid-session
        }
        awaitClose {
            resolver.unregisterContentObserver(observer)
        }
    }

    fun getDeviceCalendars(): List<DeviceCalendar> {
        if (!hasCalendarPermission()) return emptyList()
        val result = mutableListOf<DeviceCalendar>()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.VISIBLE
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1"
        try {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                null,
                "${CalendarContract.Calendars.ACCOUNT_NAME} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val colorCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)
                while (cursor.moveToNext()) {
                    result.add(
                        DeviceCalendar(
                            id = cursor.getLong(idCol),
                            displayName = cursor.getString(nameCol) ?: "Lịch",
                            accountName = cursor.getString(accCol) ?: "",
                            color = cursor.getInt(colorCol)
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }
        return result
    }

    fun getEventsForMonth(
        yearMonth: YearMonth,
        disabledCalendarIds: Set<String>
    ): Map<LocalDate, List<CalendarEventItem>> {
        if (!hasCalendarPermission()) return emptyMap()

        val zone = ZoneId.systemDefault()
        // Query with a 1-day buffer on both sides so UTC all-day events are never clipped
        val rangeStart = yearMonth.atDay(1).minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = yearMonth.atEndOfMonth().plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()

        val calMap = getDeviceCalendars().associateBy { it.id }

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, rangeStart)
        ContentUris.appendId(uriBuilder, rangeEnd)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )

        val grouped = mutableMapOf<LocalDate, MutableList<CalendarEventItem>>()

        try {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.ALL_DAY} DESC, ${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val eventIdCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val calIdCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_ID)
                val titleCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val descCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DESCRIPTION)
                val locCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val colorCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)
                val beginCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)

                while (cursor.moveToNext()) {
                    val calId = cursor.getLong(calIdCol)
                    if (calId.toString() in disabledCalendarIds) continue

                    val title = cursor.getString(titleCol)?.trim().takeUnless { it.isNullOrEmpty() } ?: "(Không tiêu đề)"
                    val allDay = cursor.getInt(allDayCol) == 1
                    val beginMs = cursor.getLong(beginCol)
                    val endMs = cursor.getLong(endCol)
                    val color = cursor.getInt(colorCol).takeIf { it != 0 } ?: 0xFF2563EB.toInt()
                    val calName = calMap[calId]?.displayName ?: "Google Calendar"

                    // Android stores ALL_DAY boundaries at UTC midnight
                    val eventZone = if (allDay) ZoneOffset.UTC else zone
                    val startDate = Instant.ofEpochMilli(beginMs).atZone(eventZone).toLocalDate()
                    val rawEndDate = Instant.ofEpochMilli((endMs - 1).coerceAtLeast(beginMs))
                        .atZone(eventZone)
                        .toLocalDate()
                    val endDate = if (rawEndDate.isBefore(startDate)) startDate else rawEndDate

                    var d = startDate
                    val maxDays = 31
                    var count = 0
                    while (!d.isAfter(endDate) && count < maxDays) {
                        if (d.year == yearMonth.year && d.monthValue == yearMonth.monthValue) {
                            grouped.getOrPut(d) { mutableListOf() }.add(
                                CalendarEventItem(
                                    eventId = cursor.getLong(eventIdCol),
                                    calendarId = calId,
                                    calendarName = calName,
                                    title = title,
                                    description = cursor.getString(descCol)?.trim().orEmpty(),
                                    location = cursor.getString(locCol)?.trim().orEmpty(),
                                    color = color,
                                    startMillis = beginMs,
                                    endMillis = endMs,
                                    allDay = allDay,
                                    date = d
                                )
                            )
                        }
                        d = d.plusDays(1)
                        count++
                    }
                }
            }
        } catch (_: SecurityException) {
            return emptyMap()
        }

        return grouped
    }
}
