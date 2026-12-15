package com.carbonlift.app.ui.screens.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.SheetMenuCard
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private enum class CalendarViewMode(@StringRes val labelRes: Int) {
    MONTH(R.string.month),
    YEAR(R.string.year),
    MULTI_YEAR(R.string.multi_year)
}

/**
 * Calendar screen matching Pages 27-29:
 * - Month, Year, Multi-year switcher
 * - Respects First Day of Week setting
 * - Tapping blue workout day opens Workout Detail (or asks which workout if multiple logged that day)
 */
@Composable
fun CalendarScreen(
    workouts: List<WorkoutWithExercises>,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenFirstWeekday: () -> Unit,
    onOpenWorkoutDetail: (Long) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val zone = ZoneId.systemDefault()
    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var showModeDropdown by remember { mutableStateOf(false) }
    var dayPickerWorkouts by remember { mutableStateOf<Pair<LocalDate, List<WorkoutWithExercises>>?>(null) }

    val workoutsByDate = remember(workouts) {
        workouts.groupBy { Instant.ofEpochMilli(it.startedAtMillis).atZone(zone).toLocalDate() }
    }
    val today = LocalDate.now(zone)
    val streakWeeks = remember(workoutsByDate, preferences.firstDayOfWeek, today) {
        computeWeekStreak(workoutsByDate.keys, preferences.firstDayOfWeek, today)
    }
    val restDays = remember(workoutsByDate, today) {
        val lastDate = workoutsByDate.keys.maxOrNull()
        if (lastDate == null) 0 else ChronoUnit.DAYS.between(lastDate, today).toInt().coerceAtLeast(0)
    }

    val orderedWeekdays = remember(preferences.firstDayOfWeek) {
        (0..6).map { preferences.firstDayOfWeek.plus(it.toLong()) }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Top Bar (Page 27 without share)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .clickable { showModeDropdown = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(viewMode.labelRes), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Default.ArrowDropDown, null, tint = colors.textPrimary)
                }
                DropdownMenu(
                    expanded = showModeDropdown,
                    onDismissRequest = { showModeDropdown = false },
                    containerColor = colors.sheetSurface
                ) {
                    CalendarViewMode.entries.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(stringResource(m.labelRes), color = colors.textPrimary) },
                            onClick = { viewMode = m; showModeDropdown = false }
                        )
                    }
                }
            }
            IconButton(onClick = onOpenFirstWeekday) {
                Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.calendar_settings), tint = colors.textPrimary)
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        when (viewMode) {
            CalendarViewMode.MONTH -> {
                val minMonth = workoutsByDate.keys.minOfOrNull { YearMonth.from(it) } ?: YearMonth.now().minusMonths(2)
                val currentMonth = YearMonth.now()
                val months = remember(minMonth, currentMonth) {
                    buildList {
                        var m = minMonth
                        while (!m.isAfter(currentMonth)) {
                            add(m)
                            m = m.plusMonths(1)
                        }
                    }
                }
                val listState = rememberLazyListState()
                LaunchedEffect(months.size) {
                    if (months.isNotEmpty()) listState.scrollToItem(months.lastIndex)
                }

                // Streak & Rest Days Banner (Page 27)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocalFireDepartment, null, tint = Color(0xFFFF7A00), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(pluralStringResource(R.plurals.week_streak, streakWeeks, streakWeeks), color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.divider))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.NightsStay, null, tint = colors.primaryBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(pluralStringResource(R.plurals.rest_day_count, restDays, restDays), color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }

                // Weekday Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(vertical = 8.dp, horizontal = 8.dp)
                ) {
                    orderedWeekdays.forEach { dow ->
                        Text(
                            text = dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(months, key = { it.toString() }) { ym ->
                        MonthGridBlock(
                            yearMonth = ym,
                            orderedWeekdays = orderedWeekdays,
                            workoutsByDate = workoutsByDate,
                            today = today,
                            onDayClick = { date, list ->
                                if (list.size == 1) {
                                    onOpenWorkoutDetail(list.first().id)
                                } else if (list.size > 1) {
                                    dayPickerWorkouts = date to list
                                }
                            }
                        )
                    }
                }
            }

            CalendarViewMode.YEAR -> {
                val minYear = workoutsByDate.keys.minOfOrNull { it.year } ?: today.year
                val years = (minYear..today.year).toList().reversed()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    items(years, key = { it }) { yr ->
                        YearGridBlock(
                            year = yr,
                            firstDayOfWeek = preferences.firstDayOfWeek,
                            workoutDates = workoutsByDate.keys,
                            onMonthClick = { viewMode = CalendarViewMode.MONTH }
                        )
                    }
                }
            }

            CalendarViewMode.MULTI_YEAR -> {
                val minYear = (workoutsByDate.keys.minOfOrNull { it.year } ?: today.year).coerceAtMost(today.year - 2)
                val years = (minYear..today.year).toList()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    items(years, key = { it }) { yr ->
                        MultiYearContributionBlock(
                            year = yr,
                            firstDayOfWeek = preferences.firstDayOfWeek,
                            workoutDates = workoutsByDate.keys
                        )
                    }
                }
            }
        }
    }

    // Multiple workouts on same day chooser
    dayPickerWorkouts?.let { (date, list) ->
        val fmt = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "d. MMMM yyyy" else "MMMM d, yyyy", Locale.getDefault())
        CarbonLiftModalSheet(
            onDismiss = { dayPickerWorkouts = null },
            title = stringResource(R.string.workouts_on_date, date.format(fmt))
        ) {
            SheetMenuCard {
                list.forEachIndexed { idx, w ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                dayPickerWorkouts = null
                                onOpenWorkoutDetail(w.id)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FitnessCenter, null, tint = colors.primaryBlue, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.name, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                pluralStringResource(
                                    R.plurals.duration_and_sets,
                                    w.totalCompletedSets,
                                    UnitFormatter.formatDurationCompact(w.durationSeconds),
                                    w.totalCompletedSets
                                ),
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (idx < list.lastIndex) HorizontalDivider(color = colors.divider)
                }
            }
        }
    }
}

@Composable
private fun MonthGridBlock(
    yearMonth: YearMonth,
    orderedWeekdays: List<DayOfWeek>,
    workoutsByDate: Map<LocalDate, List<WorkoutWithExercises>>,
    today: LocalDate,
    onDayClick: (LocalDate, List<WorkoutWithExercises>) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val titleFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    val firstDay = yearMonth.atDay(1)
    val offset = (firstDay.dayOfWeek.value - orderedWeekdays.first().value + 7) % 7
    val totalDays = yearMonth.lengthOfMonth()
    val rows = ((offset + totalDays) + 6) / 7

    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, start = 8.dp, end = 8.dp)) {
        Text(
            text = yearMonth.format(titleFmt),
            color = colors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        )

        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0..6) {
                    val dayIndex = r * 7 + c - offset + 1
                    if (dayIndex in 1..totalDays) {
                        val date = yearMonth.atDay(dayIndex)
                        val dayWorkouts = workoutsByDate[date].orEmpty()
                        val hasWorkout = dayWorkouts.isNotEmpty()
                        val isToday = date == today

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = hasWorkout) { onDayClick(date, dayWorkouts) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (hasWorkout) colors.primaryBlue else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayIndex.toString(),
                                    color = when {
                                        hasWorkout -> Color.White
                                        isToday -> colors.primaryBlue
                                        else -> colors.textPrimary
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = if (hasWorkout || isToday) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                            if (hasWorkout) {
                                Spacer(Modifier.height(2.dp))
                                val sub = if (dayWorkouts.size > 1) stringResource(R.string.workout_count, dayWorkouts.size) else dayWorkouts.first().name
                                Text(
                                    text = sub,
                                    color = colors.textSecondary,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).height(60.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun YearGridBlock(
    year: Int,
    firstDayOfWeek: DayOfWeek,
    workoutDates: Set<LocalDate>,
    onMonthClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(year.toString(), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        for (row in 0..3) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                for (col in 0..2) {
                    val ym = YearMonth.of(year, row * 3 + col + 1)
                    MiniMonthSquareGrid(
                        yearMonth = ym,
                        firstDayOfWeek = firstDayOfWeek,
                        workoutDates = workoutDates,
                        onClick = onMonthClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMonthSquareGrid(
    yearMonth: YearMonth,
    firstDayOfWeek: DayOfWeek,
    workoutDates: Set<LocalDate>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    val firstDay = yearMonth.atDay(1)
    val offset = (firstDay.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val totalDays = yearMonth.lengthOfMonth()
    val rows = ((offset + totalDays) + 6) / 7

    Column(modifier = modifier.clickable(onClick = onClick)) {
        Text(
            text = yearMonth.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(6.dp))
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (c in 0..6) {
                    val day = r * 7 + c - offset + 1
                    if (day in 1..totalDays) {
                        val worked = yearMonth.atDay(day) in workoutDates
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (worked) colors.primaryBlue else colors.surfaceElevated)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiYearContributionBlock(
    year: Int,
    firstDayOfWeek: DayOfWeek,
    workoutDates: Set<LocalDate>
) {
    val colors = LocalCarbonLiftColors.current
    val jan1 = LocalDate.of(year, 1, 1)
    val dec31 = LocalDate.of(year, 12, 31)
    val start = jan1.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    val totalWeeks = ((ChronoUnit.DAYS.between(start, dec31) + 7) / 7).toInt().coerceAtLeast(52)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(year.toString(), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            java.time.Month.values().map { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }.forEach { m ->
                Text(m, color = colors.textSecondary, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (dowIdx in 0..6) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (w in 0 until totalWeeks) {
                        val date = start.plusWeeks(w.toLong()).plusDays(dowIdx.toLong())
                        val inYear = date.year == year
                        val worked = inYear && date in workoutDates
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(1.dp))
                                .background(
                                    when {
                                        !inYear -> Color.Transparent
                                        worked -> colors.primaryBlue
                                        else -> colors.surfaceElevated
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

private fun computeWeekStreak(
    workoutDates: Set<LocalDate>,
    firstDayOfWeek: DayOfWeek,
    today: LocalDate
): Int {
    if (workoutDates.isEmpty()) return 0
    val workoutWeeks = workoutDates.map { it.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }.toSet()
    var cursor = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    if (cursor !in workoutWeeks) {
        cursor = cursor.minusWeeks(1)
    }
    var streak = 0
    while (cursor in workoutWeeks) {
        streak++
        cursor = cursor.minusWeeks(1)
    }
    return streak
}
