package com.carbonlift.app

import com.carbonlift.app.widget.CalendarWidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class CalendarWidgetTest {

    private val mondayFirstHeaders = DayOfWeek.values().map {
        it.getDisplayName(TextStyle.NARROW, Locale.getDefault())
    }

    @Test
    fun buildMonthGridModel_december2026MondayStart_hasFiveRowsAndCorrectOffset() {
        val month = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 4)
        val workoutDates = setOf(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 11, 30) // Out of month, ignored
        )

        val model = CalendarWidgetUpdater.buildMonthGridModel(
            month = month,
            today = today,
            firstDayOfWeek = DayOfWeek.MONDAY,
            workoutDates = workoutDates
        )

        val expectedTitle = month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        assertEquals(expectedTitle, model.monthTitle)
        assertEquals(mondayFirstHeaders, model.weekdayHeaders)
        assertEquals(5, model.rowCount)
        assertEquals(6, model.rows.size)

        // Dec 1, 2026 is a Tuesday -> column 1 when week starts Monday
        assertNull(model.rows[0][0].dayOfMonth)
        assertEquals(1, model.rows[0][1].dayOfMonth)
        assertTrue(model.rows[0][1].hasWorkout)
        assertFalse(model.rows[0][1].isToday)

        // Dec 4, 2026 is a Friday -> column 4, both today and hasWorkout
        assertEquals(4, model.rows[0][4].dayOfMonth)
        assertTrue(model.rows[0][4].hasWorkout)
        assertTrue(model.rows[0][4].isToday)

        // Dec 31, 2026 is a Thursday -> row 4, column 3
        assertEquals(31, model.rows[4][3].dayOfMonth)
        assertNull(model.rows[4][4].dayOfMonth)
        assertNull(model.rows[5][0].dayOfMonth)
    }

    @Test
    fun buildMonthGridModel_sundayStartSixRowMonth_reordersHeadersAndComputesSixRows() {
        // August 2026: Aug 1 is Saturday -> with Sunday start offset = 6, 6 + 31 = 37 cells -> 6 rows
        val month = YearMonth.of(2026, 8)
        val today = LocalDate.of(2026, 8, 15)
        val workoutDates = setOf(LocalDate.of(2026, 8, 10))

        val model = CalendarWidgetUpdater.buildMonthGridModel(
            month = month,
            today = today,
            firstDayOfWeek = DayOfWeek.SUNDAY,
            workoutDates = workoutDates
        )

        assertEquals(mondayFirstHeaders.takeLast(1) + mondayFirstHeaders.dropLast(1), model.weekdayHeaders)
        assertEquals(6, model.rowCount)

        // Aug 1 at row 0, col 6
        for (c in 0..5) {
            assertNull(model.rows[0][c].dayOfMonth)
        }
        assertEquals(1, model.rows[0][6].dayOfMonth)

        // Aug 10 (Monday) at row 2, col 1
        assertEquals(10, model.rows[2][1].dayOfMonth)
        assertTrue(model.rows[2][1].hasWorkout)
        assertFalse(model.rows[2][1].isToday)

        // Aug 15 (today, no workout) at row 2, col 6
        assertEquals(15, model.rows[2][6].dayOfMonth)
        assertFalse(model.rows[2][6].hasWorkout)
        assertTrue(model.rows[2][6].isToday)

        // Aug 31 (Monday) at row 5, col 1
        assertEquals(31, model.rows[5][1].dayOfMonth)
        assertNull(model.rows[5][2].dayOfMonth)
    }

    @Test
    fun buildMonthGridModel_todayWithoutWorkout_marksIsTodayOnly() {
        val month = YearMonth.of(2026, 2)
        val today = LocalDate.of(2026, 2, 14)

        val model = CalendarWidgetUpdater.buildMonthGridModel(
            month = month,
            today = today,
            firstDayOfWeek = DayOfWeek.MONDAY,
            workoutDates = emptySet()
        )

        // Feb 1, 2026 is Sunday -> offset 6 with Monday start; 6 + 28 = 34 -> 5 rows
        assertEquals(5, model.rowCount)
        val allDays = model.rows.flatten().filter { it.dayOfMonth != null }
        assertEquals(28, allDays.size)
        val todayCell = allDays.single { it.dayOfMonth == 14 }
        assertTrue(todayCell.isToday)
        assertFalse(todayCell.hasWorkout)
        assertEquals(1, allDays.count { it.isToday })
        assertEquals(0, allDays.count { it.hasWorkout })
    }
}
