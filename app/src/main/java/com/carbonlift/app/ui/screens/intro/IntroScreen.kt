package com.carbonlift.app.ui.screens.intro

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.MediaStorageHelper
import com.carbonlift.app.R
import com.carbonlift.app.data.model.DistanceUnit
import com.carbonlift.app.data.model.MeasurementUnit
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.ui.screens.profile.ProfileAvatar
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import java.time.DayOfWeek
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private enum class OnboardingStep {
    WELCOME,
    NAME,
    PHOTO,
    UNITS
}

/**
 * Custom CarbonLift hexagonal carbon-plate + lift-chevron logo rendered via Compose Canvas.
 */
@Composable
fun CarbonLiftLogo(
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = w * 0.44f

        // Ambient glow behind emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x4D2589F5), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.50f
            ),
            radius = w * 0.50f,
            center = Offset(cx, cy)
        )

        // Outer carbon hex plate
        val hexPath = Path().apply {
            for (i in 0 until 6) {
                val angle = Math.toRadians((60 * i - 90).toDouble())
                val px = cx + (r * kotlin.math.cos(angle)).toFloat()
                val py = cy + (r * kotlin.math.sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1A2232), Color(0xFF0E131D)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        drawPath(
            path = hexPath,
            color = Color(0xFF2589F5),
            style = Stroke(width = w * 0.042f, join = StrokeJoin.Round)
        )

        // Inner open hexagonal "C" arc
        val rInner = r * 0.56f
        val cPath = Path().apply {
            val topRight = Offset(cx + rInner * 0.866f, cy - rInner * 0.5f)
            val top = Offset(cx, cy - rInner)
            val topLeft = Offset(cx - rInner * 0.866f, cy - rInner * 0.5f)
            val botLeft = Offset(cx - rInner * 0.866f, cy + rInner * 0.5f)
            val bot = Offset(cx, cy + rInner)
            val botRight = Offset(cx + rInner * 0.866f, cy + rInner * 0.5f)
            moveTo(topRight.x, topRight.y)
            lineTo(top.x, top.y)
            lineTo(topLeft.x, topLeft.y)
            lineTo(botLeft.x, botLeft.y)
            lineTo(bot.x, bot.y)
            lineTo(botRight.x, botRight.y)
        }
        drawPath(
            path = cPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF60B2FF), Color(0xFF1D80E2))
            ),
            style = Stroke(width = w * 0.088f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Upward barbell lift chevron core
        val arrowPath = Path().apply {
            moveTo(cx, cy - w * 0.16f)
            lineTo(cx + w * 0.14f, cy - w * 0.01f)
            lineTo(cx + w * 0.055f, cy - w * 0.01f)
            lineTo(cx + w * 0.055f, cy + w * 0.14f)
            lineTo(cx - w * 0.055f, cy + w * 0.14f)
            lineTo(cx - w * 0.055f, cy - w * 0.01f)
            lineTo(cx - w * 0.14f, cy - w * 0.01f)
            close()
        }
        drawPath(path = arrowPath, color = Color(0xFFF3F4F6))

        // Right barbell plate bar accent closing the C silhouette rhythmically
        drawRect(
            color = Color(0xFF2589F5),
            topLeft = Offset(cx + rInner * 0.88f, cy - w * 0.07f),
            size = Size(w * 0.065f, w * 0.14f)
        )
    }
}

@Composable
fun IntroScreen(
    preferences: UserPreferences,
    onCompleteOnboarding: (
        name: String,
        photoUri: String?,
        weightUnit: WeightUnit,
        distanceUnit: DistanceUnit,
        measurementUnit: MeasurementUnit,
        firstDayOfWeek: DayOfWeek
    ) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var nameInput by remember(preferences.profileName) {
        mutableStateOf(if (preferences.profileName == "Athlete") "" else preferences.profileName)
    }
    var photoUri by remember(preferences.profilePhotoUri) { mutableStateOf(preferences.profilePhotoUri) }
    var weightUnit by remember(preferences.weightUnit) { mutableStateOf(preferences.weightUnit) }
    var distanceUnit by remember(preferences.distanceUnit) { mutableStateOf(preferences.distanceUnit) }
    var measurementUnit by remember(preferences.measurementUnit) { mutableStateOf(preferences.measurementUnit) }
    var firstDayOfWeek by remember(preferences.firstDayOfWeek) { mutableStateOf(preferences.firstDayOfWeek) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoUri = MediaStorageHelper.persistPickedMedia(context, uri, "profile")
        }
    }

    BackHandler(enabled = step != OnboardingStep.WELCOME) {
        step = when (step) {
            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
            OnboardingStep.NAME -> OnboardingStep.WELCOME
            OnboardingStep.PHOTO -> OnboardingStep.NAME
            OnboardingStep.UNITS -> OnboardingStep.PHOTO
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.78f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "logo_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "content_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF070A0F), Color(0xFF0E141F), colors.background)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Top step bar on setup screens
        if (step != OnboardingStep.WELCOME) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        step = when (step) {
                            OnboardingStep.NAME -> OnboardingStep.WELCOME
                            OnboardingStep.PHOTO -> OnboardingStep.NAME
                            OnboardingStep.UNITS -> OnboardingStep.PHOTO
                            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.navigate_back),
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(OnboardingStep.NAME, OnboardingStep.PHOTO, OnboardingStep.UNITS).forEach { s ->
                        val active = s.ordinal <= step.ordinal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (active) colors.primaryBlue else Color(0xFF232C3C))
                        )
                    }
                }
                Spacer(Modifier.width(48.dp))
            }
            Spacer(Modifier.height(12.dp))
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            },
            modifier = Modifier.fillMaxSize(),
            label = "onboarding_step"
        ) { currentStep ->
            when (currentStep) {
                OnboardingStep.WELCOME -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.weight(0.6f))
                        Box(modifier = Modifier.scale(logoScale).alpha(contentAlpha)) {
                            CarbonLiftLogo(size = 104.dp)
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "CARBONLIFT",
                            color = Color.White,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 3.sp,
                            modifier = Modifier.alpha(contentAlpha)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.pure_strength_tracking_zero_clutter),
                            color = Color(0xFF9CA3AF),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.alpha(contentAlpha)
                        )
                        Spacer(Modifier.height(32.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().alpha(contentAlpha),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IntroFeatureCard(
                                icon = Icons.Default.FitnessCenter,
                                title = stringResource(R.string.intro_library),
                                subtitle = stringResource(R.string.intro_library_description)
                            )
                            IntroFeatureCard(
                                icon = Icons.Default.Analytics,
                                title = stringResource(R.string.live_prs_deep_analytics),
                                subtitle = stringResource(R.string.intro_analytics_description)
                            )
                            IntroFeatureCard(
                                icon = Icons.Default.OfflineBolt,
                                title = stringResource(R.string.intro_offline),
                                subtitle = stringResource(R.string.intro_offline_description)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(20.dp))
                        PrimaryOnboardingButton(
                            text = stringResource(R.string.get_started),
                            showArrow = true,
                            onClick = { step = OnboardingStep.NAME },
                            modifier = Modifier.alpha(contentAlpha)
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }

                OnboardingStep.NAME -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(24.dp))
                        StepIconHeader(
                            icon = Icons.Default.Person,
                            title = stringResource(R.string.what_should_we_call_you),
                            subtitle = stringResource(R.string.intro_name_hint)
                        )
                        Spacer(Modifier.height(32.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF141B27))
                                .border(1.dp, Color(0xFF232C3C), RoundedCornerShape(14.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.name),
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(colors.primaryBlue),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { step = OnboardingStep.PHOTO }
                                ),
                                decorationBox = { inner ->
                                    if (nameInput.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.enter_your_name_optional),
                                            color = Color(0xFF5A6373),
                                            fontSize = 17.sp
                                        )
                                    }
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(20.dp))
                        PrimaryOnboardingButton(
                            text = stringResource(R.string.action_continue),
                            showArrow = true,
                            onClick = { step = OnboardingStep.PHOTO }
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }

                OnboardingStep.PHOTO -> {
                    val displayName = nameInput.trim().ifBlank { "Athlete" }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(24.dp))
                        StepIconHeader(
                            icon = Icons.Default.AddAPhoto,
                            title = stringResource(R.string.add_a_profile_picture),
                            subtitle = stringResource(R.string.intro_photo_hint)
                        )
                        Spacer(Modifier.height(36.dp))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatar(name = displayName, photoUri = photoUri, size = 118.dp)
                        }
                        Spacer(Modifier.height(20.dp))

                        OutlinedButton(
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B364A)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF141B27),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = null,
                                tint = Color(0xFF4DA8FF),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (photoUri == null) stringResource(R.string.choose_photo) else stringResource(R.string.change_photo),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (photoUri != null) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { photoUri = null }) {
                                Text(
                                    text = stringResource(R.string.remove_photo),
                                    color = colors.destructiveRed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(20.dp))

                        PrimaryOnboardingButton(
                            text = if (photoUri == null) stringResource(R.string.skip) else stringResource(R.string.action_continue),
                            showArrow = true,
                            onClick = { step = OnboardingStep.UNITS }
                        )
                        if (photoUri != null) {
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = {
                                    photoUri = null
                                    step = OnboardingStep.UNITS
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.skip_without_photo),
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 13.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                OnboardingStep.UNITS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(24.dp))
                        StepIconHeader(
                            icon = Icons.Default.Straighten,
                            title = stringResource(R.string.choose_your_units),
                            subtitle = stringResource(R.string.intro_units_hint)
                        )
                        Spacer(Modifier.height(28.dp))

                        val weekdayOptions = remember {
                            listOf(
                                DayOfWeek.SUNDAY,
                                DayOfWeek.MONDAY,
                                DayOfWeek.TUESDAY,
                                DayOfWeek.WEDNESDAY,
                                DayOfWeek.THURSDAY,
                                DayOfWeek.FRIDAY,
                                DayOfWeek.SATURDAY
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            OnboardingUnitCard(
                                label = stringResource(R.string.weight),
                                options = WeightUnit.entries.toList(),
                                selected = weightUnit,
                                optionLabel = { it.label },
                                onSelect = { weightUnit = it }
                            )
                            OnboardingUnitCard(
                                label = stringResource(R.string.distance),
                                options = DistanceUnit.entries.toList(),
                                selected = distanceUnit,
                                optionLabel = { context.getString(it.fullLabelRes) },
                                onSelect = { distanceUnit = it }
                            )
                            OnboardingUnitCard(
                                label = stringResource(R.string.body_measurements),
                                options = MeasurementUnit.entries.toList(),
                                selected = measurementUnit,
                                optionLabel = { it.label },
                                onSelect = { measurementUnit = it }
                            )
                            OnboardingUnitCard(
                                label = stringResource(R.string.first_day_of_week),
                                selectedTrailingLabel = firstDayOfWeek.getDisplayName(JavaTextStyle.FULL, Locale.getDefault()),
                                options = weekdayOptions,
                                selected = firstDayOfWeek,
                                optionLabel = { it.getDisplayName(JavaTextStyle.NARROW, Locale.getDefault()) },
                                onSelect = { firstDayOfWeek = it }
                            )
                        }

                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(24.dp))

                        PrimaryOnboardingButton(
                            text = stringResource(R.string.start_training),
                            showArrow = true,
                            onClick = {
                                onCompleteOnboarding(
                                    nameInput.trim().ifBlank { "Athlete" },
                                    photoUri,
                                    weightUnit,
                                    distanceUnit,
                                    measurementUnit,
                                    firstDayOfWeek
                                )
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIconHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E88E5).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF4DA8FF), modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            color = Color(0xFF9CA3AF),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun <T> OnboardingUnitCard(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    selectedTrailingLabel: String? = null
) {
    val colors = LocalCarbonLiftColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF141B27))
            .border(1.dp, Color(0xFF232C3C), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color(0xFF9CA3AF),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            if (selectedTrailingLabel != null) {
                Text(
                    text = selectedTrailingLabel,
                    color = colors.primaryBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0E16))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSel = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSel) colors.primaryBlue else Color.Transparent)
                        .clickable { onSelect(option) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = optionLabel(option),
                        color = if (isSel) Color.White else Color(0xFF9CA3AF),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryOnboardingButton(
    text: String,
    showArrow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        if (showArrow) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun IntroFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF141B27))
            .border(1.dp, Color(0xFF222B3B), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E88E5).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF4DA8FF), modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Color(0xFF9CA3AF), fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}
