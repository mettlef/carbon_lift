package com.carbonlift.app.ui.screens.exercise

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carbonlift.app.MediaStorageHelper
import com.carbonlift.app.R
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.ui.components.EquipmentIconBadge
import com.carbonlift.app.ui.components.MuscleAvatarBadge
import com.carbonlift.app.ui.components.rememberGifImageLoader
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

private enum class CreateExerciseSubStep {
    MAIN,
    EQUIPMENT,
    PRIMARY_MUSCLE,
    SECONDARY_MUSCLES,
    EXERCISE_TYPE
}

/**
 * Create / Edit Exercise screen matching Pages 31-35,
 * with Cable Machine as a separate Equipment option and all 8 Exercise Types.
 */
@Composable
fun CreateExerciseScreen(
    existingExercise: Exercise? = null,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSave: (
        id: Long,
        name: String,
        equipment: Equipment,
        primaryMuscle: MuscleGroup,
        secondaryMuscles: List<MuscleGroup>,
        exerciseType: ExerciseType,
        imageUri: String?
    ) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current
    val imageLoader = rememberGifImageLoader()

    var subStep by remember { mutableStateOf(CreateExerciseSubStep.MAIN) }
    var name by remember(existingExercise) { mutableStateOf(existingExercise?.name ?: "") }
    var equipment by remember(existingExercise) { mutableStateOf(existingExercise?.equipment) }
    var primaryMuscle by remember(existingExercise) { mutableStateOf(existingExercise?.primaryMuscle) }
    var secondaryMuscles by remember(existingExercise) { mutableStateOf(existingExercise?.secondaryMuscles ?: emptyList()) }
    var exerciseType by remember(existingExercise) { mutableStateOf(existingExercise?.exerciseType) }
    var imageUri by remember(existingExercise) { mutableStateOf(existingExercise?.imageUri) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            imageUri = MediaStorageHelper.persistPickedMedia(context, uri, prefix = "ex")
        }
    }

    when (subStep) {
        CreateExerciseSubStep.MAIN -> {
            val canSave = name.isNotBlank() && equipment != null && primaryMuscle != null && exerciseType != null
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
                        text = if (existingExercise == null) stringResource(R.string.create_exercise) else stringResource(R.string.edit_exercise),
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onSave(
                                existingExercise?.id ?: 0L,
                                name,
                                equipment!!,
                                primaryMuscle!!,
                                secondaryMuscles.filter { it != primaryMuscle },
                                exerciseType!!,
                                imageUri
                            )
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryBlue,
                            disabledContainerColor = colors.primaryBlue.copy(alpha = 0.35f)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(stringResource(R.string.save), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Add Asset (Page 31)
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, colors.divider, CircleShape)
                                    .background(colors.surface)
                                    .clickable { mediaPicker.launch("image/*") },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!imageUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = imageUri,
                                        imageLoader = imageLoader,
                                        contentDescription = stringResource(R.string.exercise_asset),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = stringResource(R.string.add_asset),
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.add_asset),
                                color = colors.primaryBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable { mediaPicker.launch("image/*") }
                            )
                        }
                    }

                    // Exercise Name
                    item {
                        Column {
                            BasicTextField(
                                value = name,
                                onValueChange = { name = it },
                                singleLine = true,
                                textStyle = TextStyle(color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(colors.primaryBlue),
                                decorationBox = { inner ->
                                    if (name.isEmpty()) {
                                        Text(stringResource(R.string.exercise_name), color = colors.textTertiary, fontSize = 18.sp)
                                    }
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            )
                            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                        }
                    }

                    item {
                        SelectorFieldRow(
                            title = stringResource(R.string.equipment),
                            selectedValue = equipment?.let { stringResource(it.displayNameRes) },
                            placeholder = stringResource(R.string.select),
                            onClick = { subStep = CreateExerciseSubStep.EQUIPMENT }
                        )
                    }
                    item {
                        SelectorFieldRow(
                            title = stringResource(R.string.primary_muscle_group),
                            selectedValue = primaryMuscle?.let { stringResource(it.displayNameRes) },
                            placeholder = stringResource(R.string.select),
                            onClick = { subStep = CreateExerciseSubStep.PRIMARY_MUSCLE }
                        )
                    }
                    item {
                        SelectorFieldRow(
                            title = stringResource(R.string.other_muscles),
                            selectedValue = if (secondaryMuscles.isEmpty()) null else secondaryMuscles.joinToString(", ") { context.getString(it.displayNameRes) },
                            placeholder = stringResource(R.string.select_optional),
                            onClick = { subStep = CreateExerciseSubStep.SECONDARY_MUSCLES }
                        )
                    }
                    item {
                        val isEditing = existingExercise != null
                        SelectorFieldRow(
                            title = stringResource(R.string.exercise_type),
                            selectedValue = exerciseType?.let { stringResource(it.displayNameRes) },
                            placeholder = stringResource(R.string.select),
                            enabled = !isEditing,
                            lockedHelper = if (isEditing) stringResource(R.string.exercise_type_locked) else null,
                            onClick = {
                                if (!isEditing) subStep = CreateExerciseSubStep.EXERCISE_TYPE
                            }
                        )
                    }
                }
            }
        }

        CreateExerciseSubStep.EQUIPMENT -> {
            EquipmentPickerScreen(
                selected = equipment,
                onBack = { subStep = CreateExerciseSubStep.MAIN },
                onSelect = {
                    equipment = it
                    subStep = CreateExerciseSubStep.MAIN
                }
            )
        }

        CreateExerciseSubStep.PRIMARY_MUSCLE -> {
            SingleMusclePickerScreen(
                selected = primaryMuscle,
                onBack = { subStep = CreateExerciseSubStep.MAIN },
                onSelect = {
                    primaryMuscle = it
                    secondaryMuscles = secondaryMuscles - it
                    subStep = CreateExerciseSubStep.MAIN
                }
            )
        }

        CreateExerciseSubStep.SECONDARY_MUSCLES -> {
            MultiMusclePickerScreen(
                primaryMuscle = primaryMuscle,
                selected = secondaryMuscles,
                onBack = { subStep = CreateExerciseSubStep.MAIN },
                onUpdate = { secondaryMuscles = it }
            )
        }

        CreateExerciseSubStep.EXERCISE_TYPE -> {
            if (existingExercise != null) {
                subStep = CreateExerciseSubStep.MAIN
            } else {
                ExerciseTypePickerScreen(
                    selected = exerciseType,
                    preferences = preferences,
                    onBack = { subStep = CreateExerciseSubStep.MAIN },
                    onSelect = {
                        exerciseType = it
                        subStep = CreateExerciseSubStep.MAIN
                    }
                )
            }
        }
    }
}

@Composable
private fun SelectorFieldRow(
    title: String,
    selectedValue: String?,
    placeholder: String,
    enabled: Boolean = true,
    lockedHelper: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = selectedValue ?: placeholder,
                    color = if (enabled) colors.primaryBlue else colors.textSecondary,
                    fontSize = 14.sp
                )
                if (!lockedHelper.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = lockedHelper,
                        color = colors.textTertiary,
                        fontSize = 11.sp
                    )
                }
            }
            if (enabled) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
            } else {
                Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.locked), tint = colors.textTertiary, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
    }
}

@Composable
private fun EquipmentPickerScreen(
    selected: Equipment?,
    onBack: () -> Unit,
    onSelect: (Equipment) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.select_equipment_type), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(Equipment.entries.toList()) { eq ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(eq) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EquipmentIconBadge(equipment = eq, size = 44.dp)
                    Spacer(Modifier.width(16.dp))
                    Text(stringResource(eq.displayNameRes), color = colors.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    if (selected == eq) {
                        Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun SingleMusclePickerScreen(
    selected: MuscleGroup?,
    onBack: () -> Unit,
    onSelect: (MuscleGroup) -> Unit
) {
    val labels = rememberSearchLabels()
    val colors = LocalCarbonLiftColors.current
    var query by remember { mutableStateOf("") }
    val search = remember(query) { ExerciseQuery(query) }
    val list = MuscleGroup.entries.filter {
        labels.matchesMuscle(it, search)
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.select_muscle_group), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        MuscleSearchBar(query) { query = it }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(list) { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(m) }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MuscleAvatarBadge(muscle = m, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(stringResource(m.displayNameRes), color = colors.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    if (selected == m) {
                        Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun MultiMusclePickerScreen(
    primaryMuscle: MuscleGroup?,
    selected: List<MuscleGroup>,
    onBack: () -> Unit,
    onUpdate: (List<MuscleGroup>) -> Unit
) {
    val labels = rememberSearchLabels()
    val colors = LocalCarbonLiftColors.current
    var query by remember { mutableStateOf("") }
    val search = remember(query) { ExerciseQuery(query) }
    val list = MuscleGroup.entries.filter {
        it != primaryMuscle && labels.matchesMuscle(it, search)
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.secondary_muscle_groups), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        MuscleSearchBar(query) { query = it }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(list) { m ->
                val checked = m in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdate(if (checked) selected - m else selected + m)
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MuscleAvatarBadge(muscle = m, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(stringResource(m.displayNameRes), color = colors.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onUpdate(if (it) selected + m else selected - m) },
                        colors = CheckboxDefaults.colors(checkedColor = colors.primaryBlue, uncheckedColor = colors.textSecondary)
                    )
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun MuscleSearchBar(query: String, onQueryChange: (String) -> Unit) {
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = colors.textPrimary, fontSize = 15.sp),
            cursorBrush = SolidColor(colors.primaryBlue),
            decorationBox = { inner ->
                if (query.isEmpty()) Text(stringResource(R.string.search_muscle), color = colors.textSecondary, fontSize = 15.sp)
                inner()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ExerciseTypePickerScreen(
    selected: ExerciseType?,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSelect: (ExerciseType) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val wLabel = preferences.weightUnit.label.replaceFirstChar { it.uppercaseChar() }
    val dLabel = preferences.distanceUnit.shortLabel.replaceFirstChar { it.uppercaseChar() }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.select_exercise_type), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(ExerciseType.entries.toList()) { type ->
                val chips = buildList {
                    if (type.hasReps) add(stringResource(R.string.reps))
                    if (type.hasWeight) add("${type.weightPrefix}$wLabel")
                    if (type.hasDuration) add(stringResource(R.string.time))
                    if (type.hasDistance) add(dLabel)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(type) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(type.displayNameRes), color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(type.exampleRes), color = colors.textSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            chips.forEach { chip ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.surfaceElevated)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(chip, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                    if (selected == type) {
                        Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }
        }
    }
}
