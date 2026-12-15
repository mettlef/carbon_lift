package com.carbonlift.app.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carbonlift.app.MediaStorageHelper
import com.carbonlift.app.R
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.ui.components.BarChartEntry
import com.carbonlift.app.ui.components.WeeklyBarChart
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

private enum class ProfileMetric(@StringRes val labelRes: Int) {
    DURATION(R.string.duration),
    VOLUME(R.string.volume),
    REPS(R.string.reps)
}

private enum class ProfileTimeline(@StringRes val labelRes: Int, val weeks: Int) {
    THREE_MONTHS(R.string.last_3_months, 12),
    SIX_MONTHS(R.string.last_6_months, 26),
    ONE_YEAR(R.string.last_year, 52),
    TWO_YEARS(R.string.last_2_years, 104)
}

/**
 * Profile screen matching Page 20, omitting Followers/Following and bottom Workouts log.
 */
@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    workouts: List<WorkoutWithExercises>,
    onOpenEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenExercises: () -> Unit,
    onOpenMeasurements: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalCarbonLiftColors.current
    val profileName = if (preferences.profileName == "Athlete") stringResource(R.string.athlete) else preferences.profileName
    var selectedMetric by remember { mutableStateOf(ProfileMetric.DURATION) }
    var selectedTimeline by remember { mutableStateOf(ProfileTimeline.THREE_MONTHS) }
    var showTimelineDropdown by remember { mutableStateOf(false) }

    val weekEntries = remember(workouts, selectedMetric, selectedTimeline, preferences.firstDayOfWeek, preferences.weightUnit) {
        buildWeeklyEntries(workouts, selectedMetric, selectedTimeline.weeks, preferences)
    }
    var selectedBarIndex by remember(weekEntries) { mutableStateOf<Int?>(null) }
    val activeBarIdx = selectedBarIndex?.takeIf { it in weekEntries.indices } ?: weekEntries.lastIndex
    val activeWeekValue = weekEntries.getOrNull(activeBarIdx)?.value ?: 0f
    val weeksAgo = (weekEntries.lastIndex - activeBarIdx).coerceAtLeast(0)
    val timeAgoText = when (weeksAgo) {
        0 -> stringResource(R.string.this_week)
        1 -> stringResource(R.string.one_week_ago)
        else -> stringResource(R.string.weeks_ago, weeksAgo)
    }
    val metricValueText = when (selectedMetric) {
        ProfileMetric.DURATION -> {
            val num = UnitFormatter.formatNumber(activeWeekValue.toDouble())
            if (num == "1") stringResource(R.string.one_hour) else stringResource(R.string.hour_count, num)
        }
        ProfileMetric.VOLUME -> UnitFormatter.formatVolume(
            UnitFormatter.displayToKg(activeWeekValue.toDouble(), preferences.weightUnit),
            preferences.weightUnit
        )
        ProfileMetric.REPS -> stringResource(R.string.rep_count, activeWeekValue.roundToInt())
    }
    val weekHeaderText = buildAnnotatedString {
        withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) {
            append(metricValueText)
        }
        append(" ")
        withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Normal)) {
            append(timeAgoText)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Bar (Page 20 without share)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = profileName,
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenEditProfile) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_profile), tint = colors.textPrimary)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings), tint = colors.textPrimary)
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Avatar + Name + Workout count only
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(
                        name = profileName,
                        photoUri = preferences.profilePhotoUri,
                        size = 70.dp
                    )
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text(
                            text = profileName,
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.workouts), color = colors.textSecondary, fontSize = 12.sp)
                        Text(
                            text = workouts.size.toString(),
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Weekly Graph Section (Page 20)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = weekHeaderText,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            Row(
                                modifier = Modifier
                                    .clickable { showTimelineDropdown = true }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(selectedTimeline.labelRes), color = colors.primaryBlue, fontSize = 14.sp)
                                Icon(Icons.Default.ArrowDropDown, null, tint = colors.primaryBlue)
                            }
                            DropdownMenu(
                                expanded = showTimelineDropdown,
                                onDismissRequest = { showTimelineDropdown = false },
                                containerColor = colors.sheetSurface
                            ) {
                                ProfileTimeline.entries.forEach { tl ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(tl.labelRes), color = colors.textPrimary) },
                                        onClick = {
                                            selectedTimeline = tl
                                            showTimelineDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    WeeklyBarChart(
                        entries = weekEntries,
                        yAxisFormatter = { v ->
                            when (selectedMetric) {
                                ProfileMetric.DURATION -> context.getString(R.string.hour_count_short, UnitFormatter.formatNumber(v.toDouble()))
                                ProfileMetric.VOLUME -> if (v >= 1000) "${UnitFormatter.formatNumber((v / 1000f).toDouble())}k" else "${v.roundToInt()}"
                                ProfileMetric.REPS -> "${v.roundToInt()}"
                            }
                        },
                        selectedIndex = selectedBarIndex,
                        onSelectIndex = { selectedBarIndex = it }
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileMetric.entries.forEach { m ->
                            val selected = selectedMetric == m
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) colors.primaryBlue else colors.surfaceElevated)
                                    .clickable { selectedMetric = m }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(m.labelRes),
                                    color = if (selected) Color.White else colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Dashboard 2x2 Grid (Page 20)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard),
                        color = colors.textSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardTile(
                            icon = Icons.AutoMirrored.Outlined.ShowChart,
                            label = stringResource(R.string.statistics),
                            onClick = onOpenStatistics,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardTile(
                            icon = Icons.Default.FitnessCenter,
                            label = stringResource(R.string.exercises),
                            onClick = onOpenExercises,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardTile(
                            icon = Icons.Outlined.AccessibilityNew,
                            label = stringResource(R.string.measures),
                            onClick = onOpenMeasurements,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardTile(
                            icon = Icons.Default.CalendarMonth,
                            label = stringResource(R.string.calendar),
                            onClick = onOpenCalendar,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.divider, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ProfileAvatar(
    name: String,
    photoUri: String?,
    size: androidx.compose.ui.unit.Dp
) {
    if (!photoUri.isNullOrBlank()) {
        AsyncImage(
            model = photoUri,
            contentDescription = stringResource(R.string.profile_photo),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFFB33B14)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = Color.White,
                fontSize = (size.value * 0.44f).sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun EditProfileScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSave: (name: String, photoUri: String?) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current

    val useDefaultName = preferences.profileName == "Athlete"
    var name by remember(preferences) {
        mutableStateOf(if (useDefaultName) "" else preferences.profileName)
    }
    var photoUri by remember(preferences) { mutableStateOf(preferences.profilePhotoUri) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoUri = MediaStorageHelper.persistPickedMedia(context, uri, "profile")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(
                text = stringResource(R.string.edit_profile),
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onSave(name, photoUri); onBack() },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.done), color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            ProfileAvatar(name = name, photoUri = photoUri, size = 84.dp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = if (photoUri == null) stringResource(R.string.add_picture) else stringResource(R.string.change_picture),
                    color = colors.primaryBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                if (photoUri != null) {
                    Text(
                        text = stringResource(R.string.remove),
                        color = colors.destructiveRed,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { photoUri = null }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))

            val hint = stringResource(if (useDefaultName) R.string.athlete else R.string.your_name)
            ProfileFieldRow(stringResource(R.string.name), name, hint) { name = it }
            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
        }
    }
}

@Composable
private fun ProfileFieldRow(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.width(100.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = colors.textPrimary, fontSize = 15.sp),
            cursorBrush = SolidColor(colors.primaryBlue),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, color = colors.textTertiary, fontSize = 15.sp)
                inner()
            },
            modifier = Modifier.weight(1f)
        )
    }
}

private fun buildWeeklyEntries(
    workouts: List<WorkoutWithExercises>,
    metric: ProfileMetric,
    weeksCount: Int,
    prefs: UserPreferences
): List<BarChartEntry> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(prefs.firstDayOfWeek))
    val fmt = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "d. MMM" else "MMM d", Locale.getDefault())

    return (0 until weeksCount).map { offset ->
        val weekStart = currentWeekStart.minusWeeks((weeksCount - 1 - offset).toLong())
        val weekEnd = weekStart.plusDays(7)
        val inWeek = workouts.filter { w ->
            val d = Instant.ofEpochMilli(w.startedAtMillis).atZone(zone).toLocalDate()
            !d.isBefore(weekStart) && d.isBefore(weekEnd)
        }
        val value = when (metric) {
            ProfileMetric.DURATION -> inWeek.sumOf { it.durationSeconds } / 3600f
            ProfileMetric.VOLUME -> UnitFormatter.kgToDisplay(inWeek.sumOf { it.totalVolumeKg }, prefs.weightUnit).toFloat()
            ProfileMetric.REPS -> inWeek.sumOf { it.totalReps }.toFloat()
        }
        BarChartEntry(label = weekStart.format(fmt), value = value)
    }
}
