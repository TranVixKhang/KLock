package com.xiaomicalendar.lock.calendar

import android.Manifest
import android.accounts.Account
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Bundle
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
import java.util.concurrent.atomic.AtomicLong

data class DeviceCalendar(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val color: Int,
    val isWritable: Boolean = false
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

    fun hasWriteCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Triggers Android's Calendar SyncAdapter (Google Calendar / CalDAV) immediately
     * so events added on PC or another phone are pulled from Google Cloud right away.
     */
    fun requestCloudSync(): Int {
        if (!hasCalendarPermission()) return 0
        val accounts = LinkedHashSet<Pair<String, String>>()
        val projection = arrayOf(
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE
        )
        try {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                val nameCol = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
                val typeCol = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_TYPE)
                while (cursor.moveToNext()) {
                    val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                    val type = if (typeCol >= 0) cursor.getString(typeCol) else null
                    if (!name.isNullOrBlank() && !type.isNullOrBlank() &&
                        type != CalendarContract.ACCOUNT_TYPE_LOCAL
                    ) {
                        accounts.add(name to type)
                    }
                }
            }
        } catch (_: Exception) {
            return 0
        }

        val extras = Bundle().apply {
            putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
            putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
        }
        var triggered = 0
        accounts.forEach { (name, type) ->
            try {
                ContentResolver.requestSync(Account(name, type), CalendarContract.AUTHORITY, extras)
                triggered++
            } catch (_: Exception) {
                // Ignored if account sync disabled or restricted by OEM
            }
        }
        return triggered
    }

    /**
     * Emits a unique incrementing Long immediately and on EVERY Calendar Provider change
     * (including Google Calendar background sync and in-app KLock edits).
     * Using Long (not Unit!) ensures Jetpack Compose collectAsState always detects updates!
     */
    fun observeCalendarChanges(): Flow<Long> = callbackFlow {
        val counter = AtomicLong(1L)
        trySend(counter.get())
        if (!hasCalendarPermission()) {
            awaitClose { }
            return@callbackFlow
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(counter.incrementAndGet())
            }
        }
        val resolver = context.contentResolver
        try {
            resolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
            resolver.registerContentObserver(CalendarContract.Events.CONTENT_URI, true, observer)
            resolver.registerContentObserver(CalendarContract.Instances.CONTENT_URI, true, observer)
            resolver.registerContentObserver(CalendarContract.Calendars.CONTENT_URI, true, observer)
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
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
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
                val accessCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)
                while (cursor.moveToNext()) {
                    val access = cursor.getInt(accessCol)
                    result.add(
                        DeviceCalendar(
                            id = cursor.getLong(idCol),
                            displayName = cursor.getString(nameCol) ?: "Lịch",
                            accountName = cursor.getString(accCol) ?: "",
                            color = cursor.getInt(colorCol),
                            isWritable = access >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }
        return result
    }

    fun getWritableCalendars(): List<DeviceCalendar> =
        getDeviceCalendars().filter { it.isWritable }

    fun getEventsForMonth(
        yearMonth: YearMonth,
        disabledCalendarIds: Set<String>
    ): Map<LocalDate, List<CalendarEventItem>> {
        if (!hasCalendarPermission()) return emptyMap()
        val zone = ZoneId.systemDefault()
        val rangeStart = yearMonth.atDay(1).minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = yearMonth.atEndOfMonth().plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        return queryInstancesRange(
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            disabledCalendarIds = disabledCalendarIds,
            dateFilter = { it.year == yearMonth.year && it.monthValue == yearMonth.monthValue }
        )
    }

    fun getEventDatesForYear(
        year: Int,
        disabledCalendarIds: Set<String>
    ): Map<LocalDate, List<Int>> {
        if (!hasCalendarPermission()) return emptyMap()
        val zone = ZoneId.systemDefault()
        val rangeStart = LocalDate.of(year, 1, 1).minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = LocalDate.of(year, 12, 31).plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val events = queryInstancesRange(
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            disabledCalendarIds = disabledCalendarIds,
            dateFilter = { it.year == year }
        )
        return events.mapValues { (_, list) -> list.map { it.color }.distinct().take(3) }
    }

    private fun queryInstancesRange(
        rangeStart: Long,
        rangeEnd: Long,
        disabledCalendarIds: Set<String>,
        dateFilter: (LocalDate) -> Boolean
    ): Map<LocalDate, List<CalendarEventItem>> {
        val zone = ZoneId.systemDefault()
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
                        if (dateFilter(d)) {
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

    /**
     * Creates a new event directly in Android Calendar Provider (syncs automatically to Google Calendar).
     */
    fun insertEvent(
        calendarId: Long,
        title: String,
        description: String,
        location: String,
        date: LocalDate,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        allDay: Boolean
    ): Long? {
        if (!hasWriteCalendarPermission()) return null
        val values = buildEventValues(
            calendarId = calendarId,
            title = title,
            description = description,
            location = location,
            date = date,
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute,
            allDay = allDay
        )
        return try {
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            uri?.lastPathSegment?.toLongOrNull()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Updates an existing event directly in Android Calendar Provider (syncs automatically to Google Calendar).
     */
    fun updateEvent(
        eventId: Long,
        calendarId: Long,
        title: String,
        description: String,
        location: String,
        date: LocalDate,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        allDay: Boolean
    ): Boolean {
        if (!hasWriteCalendarPermission()) return false
        val values = buildEventValues(
            calendarId = calendarId,
            title = title,
            description = description,
            location = location,
            date = date,
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute,
            allDay = allDay
        )
        return try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.contentResolver.update(uri, values, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Deletes an event directly from Android Calendar Provider (syncs automatically to Google Calendar).
     */
    fun deleteEvent(eventId: Long): Boolean {
        if (!hasWriteCalendarPermission()) return false
        return try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.contentResolver.delete(uri, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }

    private fun buildEventValues(
        calendarId: Long,
        title: String,
        description: String,
        location: String,
        date: LocalDate,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        allDay: Boolean
    ): ContentValues {
        val zone = ZoneId.systemDefault()
        val startMs: Long
        val endMs: Long
        val tzId: String
        if (allDay) {
            startMs = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            endMs = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            tzId = "UTC"
        } else {
            val s = date.atTime(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59))
            val rawE = date.atTime(endHour.coerceIn(0, 23), endMinute.coerceIn(0, 59))
            val e = if (!rawE.isAfter(s)) s.plusHours(1) else rawE
            startMs = s.atZone(zone).toInstant().toEpochMilli()
            endMs = e.atZone(zone).toInstant().toEpochMilli()
            tzId = zone.id
        }
        return ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, title.trim())
            put(CalendarContract.Events.DESCRIPTION, description.trim())
            put(CalendarContract.Events.EVENT_LOCATION, location.trim())
            put(CalendarContract.Events.DTSTART, startMs)
            put(CalendarContract.Events.DTEND, endMs)
            put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
            put(CalendarContract.Events.EVENT_TIMEZONE, tzId)
        }
    }
}
