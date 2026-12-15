package com.carbonlift.app.ui.screens.profile

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carbonlift.app.MediaStorageHelper
import com.carbonlift.app.R
import com.carbonlift.app.data.model.BodyMeasurement
import com.carbonlift.app.data.model.MeasurementField
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.toInputDoubleOrNull
import com.carbonlift.app.ui.components.DateFormatters
import com.carbonlift.app.ui.components.LineChartPoint
import com.carbonlift.app.ui.components.SmoothLineChart
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Measurements overview screen matching Page 25 (all fields unlocked).
 */
@Composable
fun MeasurementsScreen(
    measurements: List<BodyMeasurement>,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onAddMeasurement: () -> Unit,
    onDeleteMeasurement: (Long) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var selectedField by remember { mutableStateOf(MeasurementField.BODY_WEIGHT) }
    val ranges = listOf(stringResource(R.string.last_3_months) to 90L, stringResource(R.string.last_6_months) to 180L, stringResource(R.string.last_year) to 365L, stringResource(R.string.all_time) to 36500L)
    var selectedRange by remember { mutableStateOf(ranges[0]) }
    var showDropdown by remember { mutableStateOf(false) }
    var confirmDeleteEntry by remember { mutableStateOf<BodyMeasurement?>(null) }

    val unitSuffix = when {
        selectedField.isWeight -> preferences.weightUnit.label
        selectedField.isPercent -> "%"
        else -> preferences.measurementUnit.label
    }

    val fieldEntries = remember(measurements, selectedField, preferences) {
        measurements.mapNotNull { m ->
            val raw = selectedField.getter(m) ?: return@mapNotNull null
            val displayVal = when {
                selectedField.isWeight -> UnitFormatter.kgToDisplay(raw, preferences.weightUnit)
                selectedField.isPercent -> raw
                else -> UnitFormatter.cmToDisplay(raw, preferences.measurementUnit)
            }
            Triple(m, displayVal, DateFormatters.formatShortDate(m.recordedAtMillis))
        }
    }

    val cutoffMillis = System.currentTimeMillis() - selectedRange.second * 86_400_000L
    val chartPoints = remember(fieldEntries, cutoffMillis) {
        fieldEntries
            .filter { (m, _, _) -> m.recordedAtMillis >= cutoffMillis }
            .sortedBy { it.first.recordedAtMillis }
            .map { (_, v, lbl) -> LineChartPoint(lbl, v.toFloat()) }
    }
    var selectedPointIndex by remember(chartPoints) { mutableStateOf<Int?>(null) }
    val activePoint = selectedPointIndex?.let { chartPoints.getOrNull(it) } ?: chartPoints.lastOrNull()
    val latest = fieldEntries.firstOrNull()

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.measurements), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = onAddMeasurement) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.log_measurement), tint = colors.textPrimary)
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayValue = activePoint?.let {
                        UnitFormatter.formatNumber(it.value.toDouble()) to it.label
                    } ?: latest?.let {
                        UnitFormatter.formatNumber(it.second) to it.third
                    }
                    Text(
                        text = if (displayValue != null) {
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.SemiBold)) {
                                    append("${displayValue.first} $unitSuffix")
                                }
                                append(" ")
                                withStyle(SpanStyle(color = colors.primaryBlue, fontWeight = FontWeight.Medium)) {
                                    append(displayValue.second)
                                }
                            }
                        } else {
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.SemiBold)) {
                                    append(stringResource(R.string.no_measurements_yet))
                                }
                            }
                        },
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        Row(
                            modifier = Modifier.clickable { showDropdown = true },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(selectedRange.first, color = colors.primaryBlue, fontSize = 14.sp)
                            Icon(Icons.Default.ArrowDropDown, null, tint = colors.primaryBlue)
                        }
                        DropdownMenu(
                            expanded = showDropdown,
                            onDismissRequest = { showDropdown = false },
                            containerColor = colors.sheetSurface
                        ) {
                            ranges.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r.first, color = colors.textPrimary) },
                                    onClick = { selectedRange = r; showDropdown = false }
                                )
                            }
                        }
                    }
                }
            }

            item {
                SmoothLineChart(
                    points = chartPoints,
                    yAxisFormatter = { v -> "${UnitFormatter.formatNumber(v.toDouble())}$unitSuffix" },
                    selectedIndex = selectedPointIndex,
                    onSelectIndex = { selectedPointIndex = it }
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MeasurementField.entries.toList()) { field ->
                        val selected = selectedField == field
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) colors.primaryBlue else colors.surfaceElevated)
                                .clickable { selectedField = field }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(field.labelRes).removePrefix("Body "),
                                color = if (selected) Color.White else colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.measurement_history, stringResource(selectedField.labelRes).removePrefix("Body ")),
                    color = colors.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (fieldEntries.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.first_measurement_prompt, stringResource(selectedField.labelRes)),
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                items(fieldEntries, key = { it.first.id }) { (m, value, dateStr) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!m.progressPhotoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = m.progressPhotoUri,
                                contentDescription = stringResource(R.string.progress),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(dateStr, color = colors.textSecondary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(
                            text = "${UnitFormatter.formatNumber(value)}$unitSuffix",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(onClick = { confirmDeleteEntry = m }) {
                            Icon(Icons.Default.DeleteOutline, null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                }
            }
        }
    }

    confirmDeleteEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { confirmDeleteEntry = null },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.delete_measurement), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.remove_this_measurement_entry), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteMeasurement(entry.id)
                    confirmDeleteEntry = null
                }) {
                    Text(stringResource(R.string.action_delete), color = colors.destructiveRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteEntry = null }) {
                    Text(stringResource(R.string.cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

/**
 * Log Measurements page matching Page 26 (all 17 metrics unlocked, no PRO locks).
 */
@Composable
fun LogMeasurementScreen(
    preferences: UserPreferences,
    onCancel: () -> Unit,
    onSave: (BodyMeasurement) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current
    var recordedAtMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var progressPhotoUri by remember { mutableStateOf<String?>(null) }
    val inputs = remember { mutableStateMapOf<MeasurementField, String>() }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            progressPhotoUri = MediaStorageHelper.persistPickedMedia(context, uri, "progress")
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.cancel), color = colors.primaryBlue, fontSize = 15.sp)
            }
            Text(
                text = stringResource(R.string.log_measurements),
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
                var model = BodyMeasurement(
                    recordedAtMillis = recordedAtMillis,
                    progressPhotoUri = progressPhotoUri
                )
                MeasurementField.entries.forEach { field ->
                    val raw = inputs[field]?.toInputDoubleOrNull()
                    if (raw != null) {
                        val stored = when {
                            field.isWeight -> UnitFormatter.displayToKg(raw, preferences.weightUnit)
                            field.isPercent -> raw
                            else -> UnitFormatter.displayToCm(raw, preferences.measurementUnit)
                        }
                        model = field.setter(model, stored)
                    }
                }
                onSave(model)
            }) {
                Text(stringResource(R.string.save), color = colors.primaryBlue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val zone = ZoneId.systemDefault()
                            val current = Instant.ofEpochMilli(recordedAtMillis).atZone(zone).toLocalDateTime()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val updated = LocalDateTime.of(y, m + 1, d, current.hour, current.minute)
                                    recordedAtMillis = updated.atZone(zone).toInstant().toEpochMilli()
                                },
                                current.year,
                                current.monthValue - 1,
                                current.dayOfMonth
                            ).show()
                        }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.date), color = colors.textPrimary, fontSize = 15.sp)
                    Text(DateFormatters.formatLongDate(recordedAtMillis), color = colors.textPrimary, fontSize = 15.sp)
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }

            item {
                Text(stringResource(R.string.progress_picture), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, colors.divider, RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!progressPhotoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = progressPhotoUri,
                            contentDescription = stringResource(R.string.progress_picture),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CameraAlt, null, tint = colors.primaryBlue)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.add_picture), color = colors.primaryBlue, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            item {
                Text(stringResource(R.string.measurements), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            items(MeasurementField.entries.toList()) { field ->
                val unitLabel = when {
                    field.isWeight -> preferences.weightUnit.label
                    field.isPercent -> "%"
                    else -> preferences.measurementUnit.label
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(field.labelRes)} ($unitLabel)",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    BasicTextField(
                        value = inputs[field] ?: "",
                        onValueChange = { inputs[field] = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            textAlign = TextAlign.End
                        ),
                        cursorBrush = SolidColor(colors.primaryBlue),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.width(96.dp)) {
                                if ((inputs[field] ?: "").isEmpty()) {
                                    Text("-", color = colors.textSecondary, fontSize = 15.sp)
                                }
                                inner()
                            }
                        }
                    )
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }
        }
    }
}
