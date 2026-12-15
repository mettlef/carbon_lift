package com.carbonlift.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import com.carbonlift.app.MainActivity
import com.carbonlift.app.R
import com.carbonlift.app.data.local.CarbonLiftDatabase
import com.carbonlift.app.data.local.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

internal data class WidgetDayCell(
    val dayOfMonth: Int?,
    val hasWorkout: Boolean,
    val isToday: Boolean
)

internal data class WidgetCalendarModel(
    val monthTitle: String,
    val weekdayHeaders: List<String>,
    val rowCount: Int,
    val rows: List<List<WidgetDayCell>>
)

open class CalendarWidgetBaseProvider(
    private val isDark: Boolean
) : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, this::class.java))
            if (ids.isNotEmpty()) {
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        CalendarWidgetUpdater.updateWidgetsSync(context.applicationContext, manager, ids, isDark)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                CalendarWidgetUpdater.updateWidgetsSync(context.applicationContext, appWidgetManager, appWidgetIds, isDark)
            } finally {
                pending.finish()
            }
        }
    }
}

class CalendarWidgetDarkProvider : CalendarWidgetBaseProvider(isDark = true)

class CalendarWidgetLightProvider : CalendarWidgetBaseProvider(isDark = false)

object CalendarWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val dowIds = intArrayOf(
        R.id.widget_dow_0, R.id.widget_dow_1, R.id.widget_dow_2,
        R.id.widget_dow_3, R.id.widget_dow_4, R.id.widget_dow_5, R.id.widget_dow_6
    )

    private val rowIds = intArrayOf(
        R.id.widget_row_0, R.id.widget_row_1, R.id.widget_row_2,
        R.id.widget_row_3, R.id.widget_row_4, R.id.widget_row_5
    )

    private val dayCellIds = arrayOf(
        intArrayOf(R.id.widget_day_0_0, R.id.widget_day_0_1, R.id.widget_day_0_2, R.id.widget_day_0_3, R.id.widget_day_0_4, R.id.widget_day_0_5, R.id.widget_day_0_6),
        intArrayOf(R.id.widget_day_1_0, R.id.widget_day_1_1, R.id.widget_day_1_2, R.id.widget_day_1_3, R.id.widget_day_1_4, R.id.widget_day_1_5, R.id.widget_day_1_6),
        intArrayOf(R.id.widget_day_2_0, R.id.widget_day_2_1, R.id.widget_day_2_2, R.id.widget_day_2_3, R.id.widget_day_2_4, R.id.widget_day_2_5, R.id.widget_day_2_6),
        intArrayOf(R.id.widget_day_3_0, R.id.widget_day_3_1, R.id.widget_day_3_2, R.id.widget_day_3_3, R.id.widget_day_3_4, R.id.widget_day_3_5, R.id.widget_day_3_6),
        intArrayOf(R.id.widget_day_4_0, R.id.widget_day_4_1, R.id.widget_day_4_2, R.id.widget_day_4_3, R.id.widget_day_4_4, R.id.widget_day_4_5, R.id.widget_day_4_6),
        intArrayOf(R.id.widget_day_5_0, R.id.widget_day_5_1, R.id.widget_day_5_2, R.id.widget_day_5_3, R.id.widget_day_5_4, R.id.widget_day_5_5, R.id.widget_day_5_6)
    )

    private const val COLOR_BLUE = 0xFF1A82FF.toInt()
    private const val COLOR_DARK_TEXT = 0xFFFFFFFF.toInt()
    private const val COLOR_DARK_SECONDARY = 0xFF8F949F.toInt()
    private const val COLOR_LIGHT_TEXT = 0xFF111318.toInt()
    private const val COLOR_LIGHT_SECONDARY = 0xFF6B7280.toInt()

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val darkIds = manager.getAppWidgetIds(ComponentName(appContext, CalendarWidgetDarkProvider::class.java))
        val lightIds = manager.getAppWidgetIds(ComponentName(appContext, CalendarWidgetLightProvider::class.java))
        if (darkIds.isEmpty() && lightIds.isEmpty()) return

        scope.launch {
            if (darkIds.isNotEmpty()) {
                updateWidgetsSync(appContext, manager, darkIds, isDark = true)
            }
            if (lightIds.isNotEmpty()) {
                updateWidgetsSync(appContext, manager, lightIds, isDark = false)
            }
        }
    }

    internal suspend fun updateWidgetsSync(
        appContext: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        isDark: Boolean
    ) {
        if (appWidgetIds.isEmpty()) return
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val month = YearMonth.from(today)

        val monthStartMillis = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEndMillis = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val firstDayOfWeek = runCatching {
            PreferencesRepository(appContext).preferencesFlow.first().firstDayOfWeek
        }.getOrDefault(DayOfWeek.MONDAY)

        val timestamps = runCatching {
            CarbonLiftDatabase.getInstance(appContext)
                .workoutDao()
                .getWorkoutTimestampsInRange(monthStartMillis, monthEndMillis)
        }.getOrDefault(emptyList())

        val workoutDates = timestamps.map {
            Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
        }.toSet()

        val model = buildMonthGridModel(
            month = month,
            today = today,
            firstDayOfWeek = firstDayOfWeek,
            workoutDates = workoutDates
        )

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val clickPendingIntent = PendingIntent.getActivity(
            appContext,
            if (isDark) 1001 else 1002,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val views = buildRemoteViews(appContext, model, isDark, clickPendingIntent)
        for (id in appWidgetIds) {
            manager.updateAppWidget(id, views)
        }
    }

    internal fun buildMonthGridModel(
        month: YearMonth,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
        workoutDates: Set<LocalDate>
    ): WidgetCalendarModel {
        val orderedDays = (0..6).map { firstDayOfWeek.plus(it.toLong()) }
        val weekdayHeaders = orderedDays.map { it.getDisplayName(TextStyle.NARROW, Locale.getDefault()) }
        val monthTitle = month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())

        val firstDay = month.atDay(1)
        val offset = (firstDay.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val totalDays = month.lengthOfMonth()
        val rowCount = ((offset + totalDays) + 6) / 7

        val rows = (0 until 6).map { r ->
            (0 until 7).map { c ->
                val dayNum = r * 7 + c - offset + 1
                if (dayNum in 1..totalDays) {
                    val date = month.atDay(dayNum)
                    WidgetDayCell(
                        dayOfMonth = dayNum,
                        hasWorkout = date in workoutDates,
                        isToday = date == today
                    )
                } else {
                    WidgetDayCell(dayOfMonth = null, hasWorkout = false, isToday = false)
                }
            }
        }

        return WidgetCalendarModel(
            monthTitle = monthTitle,
            weekdayHeaders = weekdayHeaders,
            rowCount = rowCount,
            rows = rows
        )
    }

    private fun buildRemoteViews(
        context: Context,
        model: WidgetCalendarModel,
        isDark: Boolean,
        clickPendingIntent: PendingIntent
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_calendar_month)
        val primaryText = if (isDark) COLOR_DARK_TEXT else COLOR_LIGHT_TEXT
        val secondaryText = if (isDark) COLOR_DARK_SECONDARY else COLOR_LIGHT_SECONDARY

        views.setInt(
            R.id.widget_root,
            "setBackgroundResource",
            if (isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
        )
        views.setOnClickPendingIntent(R.id.widget_root, clickPendingIntent)

        views.setTextViewText(R.id.widget_month_title, model.monthTitle)
        views.setTextColor(R.id.widget_month_title, primaryText)
        views.setImageViewResource(
            R.id.widget_logo,
            if (isDark) R.drawable.ic_carbonlift_widget else R.drawable.ic_carbonlift_widget_light
        )

        model.weekdayHeaders.forEachIndexed { idx, letter ->
            views.setTextViewText(dowIds[idx], letter)
            views.setTextColor(dowIds[idx], secondaryText)
        }

        for (r in 0 until 6) {
            views.setViewVisibility(rowIds[r], if (r < model.rowCount) View.VISIBLE else View.GONE)
            for (c in 0 until 7) {
                val cellId = dayCellIds[r][c]
                val cell = model.rows[r][c]
                if (cell.dayOfMonth == null) {
                    views.setViewVisibility(cellId, View.INVISIBLE)
                    views.setTextViewText(cellId, "")
                    views.setInt(cellId, "setBackgroundResource", 0)
                } else {
                    views.setViewVisibility(cellId, View.VISIBLE)
                    val label = cell.dayOfMonth.toString()
                    when {
                        cell.hasWorkout -> {
                            views.setInt(cellId, "setBackgroundResource", R.drawable.widget_day_circle)
                            views.setTextColor(cellId, Color.WHITE)
                            views.setTextViewText(cellId, boldSpan(label))
                        }
                        cell.isToday -> {
                            views.setInt(cellId, "setBackgroundResource", 0)
                            views.setTextColor(cellId, COLOR_BLUE)
                            views.setTextViewText(cellId, boldSpan(label))
                        }
                        else -> {
                            views.setInt(cellId, "setBackgroundResource", 0)
                            views.setTextColor(cellId, primaryText)
                            views.setTextViewText(cellId, label)
                        }
                    }
                }
            }
        }
        return views
    }

    private fun boldSpan(text: String): CharSequence =
        SpannableString(text).apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
}
