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
import com.xiaomicalendar.lock.iuh.IuhParsedSession
import com.xiaomicalendar.lock.iuh.IuhScheduleParser
import com.xiaomicalendar.lock.iuh.IuhSyncSummary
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
        allDay: Boolean,
        triggerCloudSync: Boolean = true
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
            allDay = allDay,
            isRecurring = false
        )
        return try {
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val id = uri?.lastPathSegment?.toLongOrNull()
            if (id != null && triggerCloudSync) requestCloudSync()
            id
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Updates an existing event directly in Android Calendar Provider (handles both single and recurring events)
     * and triggers an immediate Google Calendar SyncAdapter push.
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
        allDay: Boolean,
        triggerCloudSync: Boolean = true
    ): Boolean {
        if (!hasWriteCalendarPermission()) return false
        val isRecurring = isEventRecurring(eventId)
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
            allDay = allDay,
            isRecurring = isRecurring
        )
        return try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            val updatedRows = context.contentResolver.update(uri, values, null, null)
            if (updatedRows > 0 && triggerCloudSync) requestCloudSync()
            updatedRows > 0
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Deletes an event directly from Android Calendar Provider and triggers immediate Google Calendar sync.
     */
    fun deleteEvent(eventId: Long, triggerCloudSync: Boolean = true): Boolean {
        if (!hasWriteCalendarPermission()) return false
        return try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            val deletedRows = context.contentResolver.delete(uri, null, null)
            if (deletedRows > 0 && triggerCloudSync) requestCloudSync()
            deletedRows > 0
        } catch (_: Exception) {
            false
        }
    }

    private fun isEventRecurring(eventId: Long): Boolean {
        return try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.contentResolver.query(
                uri,
                arrayOf(CalendarContract.Events.RRULE, CalendarContract.Events.RDATE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val rrule = cursor.getString(0)
                    val rdate = cursor.getString(1)
                    !rrule.isNullOrBlank() || !rdate.isNullOrBlank()
                } else {
                    false
                }
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Reconciles parsed IUH sessions across [startDate..endDate] into the target Google Calendar:
     * - Updates room/time/description for existing [KLock-IUH] events if changed.
     * - Deletes stale [KLock-IUH] events that were cancelled/suspended (never touches personal events).
     * - Skips inserting if an external event on the same date & start time already matches the subject.
     * - Creates events without automatic reminders (per user preference) and triggers cloud sync.
     */
    fun syncIuhSchedule(
        calendarId: Long,
        startDate: LocalDate,
        endDate: LocalDate,
        weeksScanned: Int,
        parsedSessions: List<IuhParsedSession>
    ): IuhSyncSummary {
        if (!hasCalendarPermission() || !hasWriteCalendarPermission() || calendarId < 0L) {
            return IuhSyncSummary(weeksScanned, 0, 0, 0, 0)
        }

        val zone = ZoneId.systemDefault()
        val rangeStart = startDate.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = endDate.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()

        val existingByDate = queryInstancesRange(
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            disabledCalendarIds = emptySet(),
            dateFilter = { !it.isBefore(startDate) && !it.isAfter(endDate) }
        )

        val existingInTarget = existingByDate.values.flatten().filter { it.calendarId == calendarId }
        val existingKlock = existingInTarget.filter {
            it.description.contains(IuhParsedSession.KLOCK_IUH_MARKER)
        }.toMutableList()
        val existingExternal = existingInTarget.filter {
            !it.description.contains(IuhParsedSession.KLOCK_IUH_MARKER)
        }

        // Deduplicate parsed sessions in case two consecutive week scrapes overlapped
        val uniqueSessions = parsedSessions.distinctBy {
            "${it.date}_${it.startHour}:${it.startMinute}_${IuhScheduleParser.normalizeSubjectForDedup(it.subjectName)}"
        }

        val matchedKlockIds = HashSet<Long>()
        var added = 0
        var updated = 0
        var skippedDuplicates = 0

        for (s in uniqueSessions) {
            val normSubj = IuhScheduleParser.normalizeSubjectForDedup(s.subjectName)
            val targetTitle = s.formattedTitle
            val targetDesc = s.buildDescription()
            val targetStartMs = s.date.atTime(s.startHour, s.startMinute).atZone(zone).toInstant().toEpochMilli()
            val targetEndMs = s.date.atTime(s.endHour, s.endMinute).atZone(zone).toInstant().toEpochMilli()

            // 1. Check existing [KLock-IUH] event on same date + same subject (or same start time)
            val klockMatch = existingKlock.firstOrNull { ev ->
                ev.eventId !in matchedKlockIds &&
                    ev.date == s.date &&
                    IuhScheduleParser.normalizeSubjectForDedup(ev.title) == normSubj
            }
            if (klockMatch != null) {
                matchedKlockIds.add(klockMatch.eventId)
                val changed = klockMatch.title != targetTitle ||
                    klockMatch.location != s.room ||
                    klockMatch.description != targetDesc ||
                    klockMatch.startMillis != targetStartMs ||
                    klockMatch.endMillis != targetEndMs
                if (changed) {
                    val ok = updateEvent(
                        eventId = klockMatch.eventId,
                        calendarId = calendarId,
                        title = targetTitle,
                        description = targetDesc,
                        location = s.room,
                        date = s.date,
                        startHour = s.startHour,
                        startMinute = s.startMinute,
                        endHour = s.endHour,
                        endMinute = s.endMinute,
                        allDay = false,
                        triggerCloudSync = false
                    )
                    if (ok) updated++
                }
                continue
            }

            // 2. Check existing external event (e.g. older [Lý thuyết] import) on same date & overlapping start (~30 min window)
            val externalDup = existingExternal.any { ev ->
                ev.date == s.date &&
                    kotlin.math.abs(ev.startMillis - targetStartMs) <= 30 * 60 * 1000L &&
                    IuhScheduleParser.normalizeSubjectForDedup(ev.title) == normSubj
            }
            if (externalDup) {
                skippedDuplicates++
                continue
            }

            // 3. Insert new IUH event (no reminder)
            val newId = insertEvent(
                calendarId = calendarId,
                title = targetTitle,
                description = targetDesc,
                location = s.room,
                date = s.date,
                startHour = s.startHour,
                startMinute = s.startMinute,
                endHour = s.endHour,
                endMinute = s.endMinute,
                allDay = false,
                triggerCloudSync = false
            )
            if (newId != null) added++
        }

        // 4. Delete stale [KLock-IUH] events in [startDate..endDate] that are no longer on IUH portal (e.g., suspended)
        var deleted = 0
        for (ev in existingKlock) {
            if (ev.eventId !in matchedKlockIds) {
                if (deleteEvent(ev.eventId, triggerCloudSync = false)) deleted++
            }
        }

        requestCloudSync()
        return IuhSyncSummary(
            weeksScanned = weeksScanned,
            added = added,
            updated = updated,
            deleted = deleted,
            skippedDuplicates = skippedDuplicates
        )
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
        allDay: Boolean,
        isRecurring: Boolean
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
            if (isRecurring) {
                val mins = ((endMs - startMs) / 60_000L).coerceAtLeast(15L)
                put(CalendarContract.Events.DURATION, if (allDay) "P1D" else "PT${mins}M")
                putNull(CalendarContract.Events.DTEND)
            } else {
                put(CalendarContract.Events.DTEND, endMs)
                putNull(CalendarContract.Events.DURATION)
            }
            put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
            put(CalendarContract.Events.EVENT_TIMEZONE, tzId)
        }
    }
}
