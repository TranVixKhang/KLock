package com.xiaomicalendar.lock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.xiaomicalendar.lock.MainActivity
import com.xiaomicalendar.lock.R
import com.xiaomicalendar.lock.lunar.VietnameseLunarCalendar
import java.time.LocalDate
import java.time.YearMonth

/**
 * Minimalist borderless Vietnamese Lunar & Solar Calendar Widget for Xiaomi Home Screen.
 * Supports browsing any past/future month & year without displaying cluttering event notes.
 */
class LunarCalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            renderWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        val appWidgetManager = AppWidgetManager.getInstance(context)

        when (action) {
            ACTION_PREV_MONTH,
            ACTION_NEXT_MONTH,
            ACTION_PREV_YEAR,
            ACTION_NEXT_YEAR,
            ACTION_TODAY -> {
                val widgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val current = loadDisplayedMonth(context, widgetId)
                    val updated = when (action) {
                        ACTION_PREV_MONTH -> current.minusMonths(1)
                        ACTION_NEXT_MONTH -> current.plusMonths(1)
                        ACTION_PREV_YEAR -> current.minusYears(1)
                        ACTION_NEXT_YEAR -> current.plusYears(1)
                        else -> YearMonth.now()
                    }
                    saveDisplayedMonth(context, widgetId, updated)
                    renderWidget(context, appWidgetManager, widgetId)
                }
            }
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val ids = appWidgetManager.getAppWidgetIds(
                    ComponentName(context, LunarCalendarWidgetProvider::class.java)
                )
                for (id in ids) {
                    renderWidget(context, appWidgetManager, id)
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        for (id in appWidgetIds) {
            prefs.remove("year_$id")
            prefs.remove("month_$id")
        }
        prefs.apply()
    }

    private fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_lunar_calendar)
        val displayedMonth = loadDisplayedMonth(context, widgetId)
        val today = LocalDate.now()

        // Header title & Vietnamese Can Chi year
        views.setTextViewText(
            R.id.widget_month_title,
            "Tháng ${displayedMonth.monthValue}, ${displayedMonth.year}"
        )
        val midLunar = VietnameseLunarCalendar.convertSolarToLunar(displayedMonth.atDay(15))
        val canChi = VietnameseLunarCalendar.getCanChi(midLunar)
        views.setTextViewText(
            R.id.widget_lunar_subtitle,
            "Năm ${canChi.year} • Âm lịch VN"
        )

        // Wire navigation buttons
        views.setOnClickPendingIntent(R.id.btn_prev_year, navIntent(context, widgetId, ACTION_PREV_YEAR, 1))
        views.setOnClickPendingIntent(R.id.btn_prev_month, navIntent(context, widgetId, ACTION_PREV_MONTH, 2))
        views.setOnClickPendingIntent(R.id.btn_next_month, navIntent(context, widgetId, ACTION_NEXT_MONTH, 3))
        views.setOnClickPendingIntent(R.id.btn_next_year, navIntent(context, widgetId, ACTION_NEXT_YEAR, 4))
        views.setOnClickPendingIntent(R.id.btn_today, navIntent(context, widgetId, ACTION_TODAY, 5))

        // Tapping header opens full app
        val openAppIntent = PendingIntent.getActivity(
            context,
            widgetId * 10 + 9,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        views.setOnClickPendingIntent(R.id.widget_title_area, openAppIntent)

        // Build 5 or 6 week rows (Monday -> Sunday)
        val firstOfMonth = displayedMonth.atDay(1)
        val startOffset = firstOfMonth.dayOfWeek.value - 1
        val daysInMonth = displayedMonth.lengthOfMonth()
        val needsSixRows = (startOffset + daysInMonth) > 35
        views.setViewVisibility(R.id.week_row_5, if (needsSixRows) View.VISIBLE else View.GONE)

        val firstCellDate = firstOfMonth.minusDays(startOffset.toLong())
        val totalCells = if (needsSixRows) 42 else 35

        for (i in 0 until totalCells) {
            val date = firstCellDate.plusDays(i.toLong())
            val inMonth = date.monthValue == displayedMonth.monthValue
            val isToday = date == today
            val isSunday = (i % 7) == 6
            val lunar = VietnameseLunarCalendar.convertSolarToLunar(date)
            val holiday = VietnameseLunarCalendar.getVietnamHoliday(date, lunar)
            val isSpecialLunar = lunar.day == 1 || lunar.day == 15

            val cellId = CELL_IDS[i]
            val solarId = SOLAR_IDS[i]
            val lunarId = LUNAR_IDS[i]

            views.setTextViewText(solarId, date.dayOfMonth.toString())
            views.setTextViewText(lunarId, VietnameseLunarCalendar.formatCompactLunar(lunar))

            val bgRes = when {
                isToday -> R.drawable.bg_widget_cell_today
                holiday != null && inMonth -> R.drawable.bg_widget_cell_holiday
                isSpecialLunar && inMonth -> R.drawable.bg_widget_cell_lunar
                else -> 0
            }
            views.setInt(cellId, "setBackgroundResource", bgRes)

            val solarColor = when {
                isToday -> Color.parseColor("#F2F7FC")
                !inMonth -> Color.parseColor("#9BA9B8")
                holiday != null || isSunday -> Color.parseColor("#D44455")
                else -> Color.parseColor("#17202A")
            }
            val lunarColor = when {
                isToday -> Color.parseColor("#B8C7D6")
                !inMonth -> Color.parseColor("#AEBAC7")
                holiday != null -> Color.parseColor("#D44455")
                isSpecialLunar -> Color.parseColor("#B45309")
                else -> Color.parseColor("#667686")
            }

            views.setTextColor(solarId, solarColor)
            views.setTextColor(lunarId, lunarColor)
        }

        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private fun navIntent(
        context: Context,
        widgetId: Int,
        action: String,
        codeOffset: Int
    ): PendingIntent {
        val intent = Intent(context, LunarCalendarWidgetProvider::class.java).apply {
            this.action = action
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            widgetId * 10 + codeOffset,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun loadDisplayedMonth(context: Context, widgetId: Int): YearMonth {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = YearMonth.now()
        val year = prefs.getInt("year_$widgetId", now.year)
        val month = prefs.getInt("month_$widgetId", now.monthValue)
        return runCatching { YearMonth.of(year, month) }.getOrDefault(now)
    }

    private fun saveDisplayedMonth(context: Context, widgetId: Int, ym: YearMonth) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("year_$widgetId", ym.year)
            .putInt("month_$widgetId", ym.monthValue)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "lunar_widget_state"
        const val ACTION_PREV_MONTH = "com.xiaomicalendar.lock.WIDGET_PREV_MONTH"
        const val ACTION_NEXT_MONTH = "com.xiaomicalendar.lock.WIDGET_NEXT_MONTH"
        const val ACTION_PREV_YEAR = "com.xiaomicalendar.lock.WIDGET_PREV_YEAR"
        const val ACTION_NEXT_YEAR = "com.xiaomicalendar.lock.WIDGET_NEXT_YEAR"
        const val ACTION_TODAY = "com.xiaomicalendar.lock.WIDGET_TODAY"

        private val CELL_IDS = intArrayOf(
            R.id.cell_0, R.id.cell_1, R.id.cell_2, R.id.cell_3, R.id.cell_4, R.id.cell_5, R.id.cell_6,
            R.id.cell_7, R.id.cell_8, R.id.cell_9, R.id.cell_10, R.id.cell_11, R.id.cell_12, R.id.cell_13,
            R.id.cell_14, R.id.cell_15, R.id.cell_16, R.id.cell_17, R.id.cell_18, R.id.cell_19, R.id.cell_20,
            R.id.cell_21, R.id.cell_22, R.id.cell_23, R.id.cell_24, R.id.cell_25, R.id.cell_26, R.id.cell_27,
            R.id.cell_28, R.id.cell_29, R.id.cell_30, R.id.cell_31, R.id.cell_32, R.id.cell_33, R.id.cell_34,
            R.id.cell_35, R.id.cell_36, R.id.cell_37, R.id.cell_38, R.id.cell_39, R.id.cell_40, R.id.cell_41
        )

        private val SOLAR_IDS = intArrayOf(
            R.id.solar_0, R.id.solar_1, R.id.solar_2, R.id.solar_3, R.id.solar_4, R.id.solar_5, R.id.solar_6,
            R.id.solar_7, R.id.solar_8, R.id.solar_9, R.id.solar_10, R.id.solar_11, R.id.solar_12, R.id.solar_13,
            R.id.solar_14, R.id.solar_15, R.id.solar_16, R.id.solar_17, R.id.solar_18, R.id.solar_19, R.id.solar_20,
            R.id.solar_21, R.id.solar_22, R.id.solar_23, R.id.solar_24, R.id.solar_25, R.id.solar_26, R.id.solar_27,
            R.id.solar_28, R.id.solar_29, R.id.solar_30, R.id.solar_31, R.id.solar_32, R.id.solar_33, R.id.solar_34,
            R.id.solar_35, R.id.solar_36, R.id.solar_37, R.id.solar_38, R.id.solar_39, R.id.solar_40, R.id.solar_41
        )

        private val LUNAR_IDS = intArrayOf(
            R.id.lunar_0, R.id.lunar_1, R.id.lunar_2, R.id.lunar_3, R.id.lunar_4, R.id.lunar_5, R.id.lunar_6,
            R.id.lunar_7, R.id.lunar_8, R.id.lunar_9, R.id.lunar_10, R.id.lunar_11, R.id.lunar_12, R.id.lunar_13,
            R.id.lunar_14, R.id.lunar_15, R.id.lunar_16, R.id.lunar_17, R.id.lunar_18, R.id.lunar_19, R.id.lunar_20,
            R.id.lunar_21, R.id.lunar_22, R.id.lunar_23, R.id.lunar_24, R.id.lunar_25, R.id.lunar_26, R.id.lunar_27,
            R.id.lunar_28, R.id.lunar_29, R.id.lunar_30, R.id.lunar_31, R.id.lunar_32, R.id.lunar_33, R.id.lunar_34,
            R.id.lunar_35, R.id.lunar_36, R.id.lunar_37, R.id.lunar_38, R.id.lunar_39, R.id.lunar_40, R.id.lunar_41
        )
    }
}
