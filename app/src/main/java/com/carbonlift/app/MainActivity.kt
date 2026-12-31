package com.carbonlift.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.CarbonLiftViewModel
import com.carbonlift.app.ui.WorkoutEditViewModel
import com.carbonlift.app.ui.WorkoutEditor
import com.carbonlift.app.ui.components.ClearFocusWhenKeyboardDismissed
import com.carbonlift.app.ui.screens.exercise.CreateExerciseScreen
import com.carbonlift.app.ui.screens.exercise.ExerciseBrowserMode
import com.carbonlift.app.ui.screens.exercise.ExerciseBrowserScreen
import com.carbonlift.app.ui.screens.exercise.ExerciseSummaryScreen
import com.carbonlift.app.ui.screens.home.HomeScreen
import com.carbonlift.app.ui.screens.home.WorkoutDetailScreen
import com.carbonlift.app.ui.screens.intro.CarbonLiftLogo
import com.carbonlift.app.ui.screens.intro.IntroScreen
import com.carbonlift.app.ui.screens.profile.BodyDistributionScreen
import com.carbonlift.app.ui.screens.profile.CalendarScreen
import com.carbonlift.app.ui.screens.profile.EditProfileScreen
import com.carbonlift.app.ui.screens.profile.ExportImportScreen
import com.carbonlift.app.ui.screens.profile.FirstWeekdayScreen
import com.carbonlift.app.ui.screens.profile.GuideScreen
import com.carbonlift.app.ui.screens.profile.LogMeasurementScreen
import com.carbonlift.app.ui.screens.profile.MeasurementsScreen
import com.carbonlift.app.ui.screens.profile.MuscleRadarScreen
import com.carbonlift.app.ui.screens.profile.NotificationsSettingsScreen
import com.carbonlift.app.ui.screens.profile.ProfileScreen
import com.carbonlift.app.ui.screens.profile.SetCountPerMuscleScreen
import com.carbonlift.app.ui.screens.profile.SettingsScreen
import com.carbonlift.app.ui.screens.profile.SoundsSettingsScreen
import com.carbonlift.app.ui.screens.profile.StatisticsScreen
import com.carbonlift.app.ui.screens.profile.UnitsSettingsScreen
import com.carbonlift.app.ui.screens.profile.WorkoutSettingsScreen
import com.carbonlift.app.ui.screens.workout.WorkoutEditorScreen
import com.carbonlift.app.ui.screens.workout.ClockBottomSheet
import com.carbonlift.app.ui.screens.workout.FinishWorkoutScreen
import com.carbonlift.app.ui.screens.workout.ReorderExercisesScreen
import com.carbonlift.app.ui.screens.workout.ReorderableExerciseRow
import com.carbonlift.app.ui.screens.workout.RoutineDetailScreen
import com.carbonlift.app.ui.screens.workout.RoutineEditorScreen
import com.carbonlift.app.ui.screens.workout.WorkoutHubScreen
import com.carbonlift.app.ui.theme.CarbonLiftTheme
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import com.carbonlift.app.widget.CalendarWidgetUpdater

class MainActivity : ComponentActivity() {
    private val vm: CarbonLiftViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        vm.refreshTimers()
        CalendarWidgetUpdater.refreshAll(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val loadedPrefs by vm.loadedPreferences.collectAsState()
            var showIntroOverlay by remember { mutableStateOf(false) }

            val activePrefs = loadedPrefs
            CarbonLiftTheme(appTheme = activePrefs?.appTheme ?: com.carbonlift.app.data.model.AppTheme.DARK) {
                ClearFocusWhenKeyboardDismissed()
                when {
                    activePrefs == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF070A0F)),
                            contentAlignment = Alignment.Center
                        ) {
                            CarbonLiftLogo(size = 96.dp)
                        }
                    }
                    !activePrefs.hasSeenIntro || showIntroOverlay -> {
                        IntroScreen(
                            preferences = activePrefs,
                            onCompleteOnboarding = { name, photoUri, weightUnit, distanceUnit, measurementUnit, firstDayOfWeek ->
                                showIntroOverlay = false
                                vm.completeOnboarding(name, photoUri, weightUnit, distanceUnit, measurementUnit, firstDayOfWeek)
                            }
                        )
                    }
                    else -> {
                        CarbonLiftRoot(
                            vm = vm,
                            onReplayIntro = { showIntroOverlay = true }
                        )
                    }
                }
            }
        }
    }
}

private fun navigateToTab(navController: NavHostController, tabRoute: String) {
    val current = navController.currentBackStackEntry?.destination?.route
    if (current == tabRoute) return
    val poppedToRoot = navController.popBackStack(tabRoute, inclusive = false)
    if (!poppedToRoot) {
        navController.navigate(tabRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }
}

@Composable
private fun CarbonLiftRoot(
    vm: CarbonLiftViewModel,
    onReplayIntro: () -> Unit = {}
) {
    val colors = LocalCarbonLiftColors.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val prefs by vm.preferences.collectAsState()
    val allExercises by vm.allExercises.collectAsState()
    val recentExercises by vm.recentExercises.collectAsState()
    val customExercises by vm.customExercises.collectAsState()
    val folders by vm.folders.collectAsState()
    val routines by vm.routines.collectAsState()
    val workouts by vm.workouts.collectAsState()
    val measurements by vm.measurements.collectAsState()
    val activeWorkout by vm.activeWorkout.collectAsState()
    val routineDraft by vm.routineDraft.collectAsState()
    val restTarget by vm.restTimerTargetSeconds.collectAsState()
    val restRemaining by vm.restTimerRemainingSeconds.collectAsState()
    val isRestRunning by vm.isRestTimerRunning.collectAsState()
    val stopwatchSeconds by vm.stopwatchSeconds.collectAsState()
    val isStopwatchRunning by vm.isStopwatchRunning.collectAsState()

    var showClockSheet by remember { mutableStateOf(false) }
    var showDiscardMinimizedConfirm by remember { mutableStateOf(false) }

    val hideBottomBarRoutes = setOf(
        "active_workout",
        EDIT_WORKOUT_ROUTE,
        "finish_workout",
        "routine_editor",
        "routine_reorder",
        "workout_reorder/{target}",
        "log_measurement"
    )
    val isPickerOrCreate = currentRoute?.startsWith("exercise_picker") == true ||
        currentRoute?.startsWith("create_exercise") == true
    val showBottomBar = currentRoute !in hideBottomBarRoutes && !isPickerOrCreate

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        containerColor = colors.background,
        bottomBar = {
            if (showBottomBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.navBarBackground)
                        .navigationBarsPadding()
                ) {
                    // Floating Minimized Workout Bar matching Screenshot 3
                    if (activeWorkout != null) {
                        val session = activeWorkout!!
                        val currentExerciseName = session.exercises
                            .firstOrNull { ex -> ex.sets.any { !it.isCompleted } }?.exercise?.localizedName
                            ?: session.exercises.lastOrNull()?.exercise?.localizedName
                            ?: session.title

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(10.dp, RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.divider, RoundedCornerShape(16.dp))
                                    .clickable { navController.navigate("active_workout") }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceElevated)
                                        .clickable { navController.navigate("active_workout") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = stringResource(R.string.resume_workout),
                                        tint = colors.textPrimary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (isRestRunning) colors.primaryBlue else colors.successGreen)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        if (isRestRunning) {
                                            Text(
                                                text = stringResource(R.string.rest_prefix) + " ",
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = UnitFormatter.formatClockMmSs(restRemaining),
                                                color = colors.textSecondary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(R.string.workout_prefix) + " ",
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = UnitFormatter.formatDurationShort(session.elapsedSeconds),
                                                color = colors.primaryBlue,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                    Spacer(Modifier.padding(top = 2.dp))
                                    Text(
                                        text = currentExerciseName,
                                        color = colors.textSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceElevated)
                                        .clickable { showDiscardMinimizedConfirm = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.discard_workout),
                                        tint = colors.destructiveRed,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    NavigationBar(
                        containerColor = colors.navBarBackground,
                        tonalElevation = 0.dp
                    ) {
                        val isHome = currentRoute == "home" || currentRoute?.startsWith("workout_detail") == true
                        val isWorkout = currentRoute == "workout" || currentRoute?.startsWith("routine_detail") == true
                        val isProfile = !isHome && !isWorkout

                        NavigationBarItem(
                            selected = isHome,
                            onClick = { navigateToTab(navController, "home") },
                            icon = {
                                Icon(
                                    imageVector = if (isHome) Icons.Filled.Home else Icons.Outlined.Home,
                                    contentDescription = stringResource(R.string.home)
                                )
                            },
                            label = { Text(stringResource(R.string.home), fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.primaryBlue,
                                selectedTextColor = colors.primaryBlue,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary,
                                indicatorColor = colors.primaryBlue.copy(alpha = 0.14f)
                            )
                        )
                        NavigationBarItem(
                            selected = isWorkout,
                            onClick = { navigateToTab(navController, "workout") },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.FitnessCenter,
                                    contentDescription = stringResource(R.string.training_tab)
                                )
                            },
                            label = { Text(stringResource(R.string.training_tab), fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.primaryBlue,
                                selectedTextColor = colors.primaryBlue,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary,
                                indicatorColor = colors.primaryBlue.copy(alpha = 0.14f)
                            )
                        )
                        NavigationBarItem(
                            selected = isProfile,
                            onClick = { navigateToTab(navController, "profile") },
                            icon = {
                                Icon(
                                    imageVector = if (isProfile) Icons.Filled.Person else Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.profile)
                                )
                            },
                            label = { Text(stringResource(R.string.profile), fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.primaryBlue,
                                selectedTextColor = colors.primaryBlue,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary,
                                indicatorColor = colors.primaryBlue.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = "home"
            ) {
                // --- Tab 1: Home & Workout Detail ---
                composable("home") {
                    HomeScreen(
                        workouts = workouts,
                        preferences = prefs,
                        onOpenWorkoutDetail = { id -> navController.navigate("workout_detail/$id") },
                        onEditWorkout = { w -> navController.navigate("edit_workout/${w.id}") },
                        onDeleteWorkout = { id -> vm.deleteWorkout(id) },
                        onGoToWorkoutTab = { navigateToTab(navController, "workout") }
                    )
                }

                composable(
                    route = "workout_detail/{workoutId}",
                    arguments = listOf(navArgument("workoutId") { type = NavType.LongType })
                ) { entry ->
                    val workoutId = entry.arguments?.getLong("workoutId") ?: 0L
                    val workout by vm.observeWorkout(workoutId).collectAsState(initial = null)
                    WorkoutDetailScreen(
                        workout = workout,
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onEditWorkout = { w -> navController.navigate("edit_workout/${w.id}") },
                        onDeleteWorkout = { id -> vm.deleteWorkout(id) },
                        onOpenExercise = { exId -> navController.navigate("exercise_summary/$exId") }
                    )
                }

                // --- Tab 2: Workout Hub, Folders & Routines ---
                composable("workout") {
                    WorkoutHubScreen(
                        folders = folders,
                        routines = routines,
                        onStartEmptyWorkout = {
                            if (activeWorkout == null) vm.startEmptyWorkout()
                            navController.navigate("active_workout")
                        },
                        onCreateRoutineInFolder = { folderId ->
                            vm.beginNewRoutineDraft(folderId)
                            navController.navigate("routine_editor")
                        },
                        onOpenRoutineDetail = { id -> navController.navigate("routine_detail/$id") },
                        onEditRoutine = { id ->
                            val routine = routines.find { it.id == id }
                            if (routine != null) {
                                vm.beginEditRoutineDraft(routine)
                                navController.navigate("routine_editor")
                            }
                        },
                        onDeleteRoutine = { id -> vm.deleteRoutine(id) },
                        onStartRoutine = { routine ->
                            vm.startWorkoutFromRoutine(routine)
                            navController.navigate("active_workout")
                        },
                        onCreateFolder = { name -> vm.createFolder(name) },
                        onToggleFolderExpanded = { f -> vm.toggleFolderExpanded(f) },
                        onDeleteFolderAndRoutines = { id -> vm.deleteFolderAndRoutines(id) },
                        onDeleteFolderOnly = { id -> vm.deleteFolderOnly(id) },
                        onMoveOrReorderRoutine = { rId, fId, idx -> vm.moveOrReorderRoutine(rId, fId, idx) }
                    )
                }

                composable(
                    route = "routine_detail/{routineId}",
                    arguments = listOf(navArgument("routineId") { type = NavType.LongType })
                ) { entry ->
                    val routineId = entry.arguments?.getLong("routineId") ?: 0L
                    val routine by vm.observeRoutine(routineId).collectAsState(initial = null)
                    RoutineDetailScreen(
                        routine = routine,
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onStartRoutine = { r ->
                            vm.startWorkoutFromRoutine(r)
                            navController.navigate("active_workout")
                        },
                        onEditRoutine = { r ->
                            vm.beginEditRoutineDraft(r)
                            navController.navigate("routine_editor")
                        },
                        onDeleteRoutine = { id -> vm.deleteRoutine(id) },
                        onOpenExercise = { exId -> navController.navigate("exercise_summary/$exId") }
                    )
                }

                composable("routine_editor") {
                    RoutineEditorScreen(
                        onSetWeightPerSide = vm::setWeightPerSide,
                        draft = routineDraft,
                        preferences = prefs,
                        onCancel = {
                            vm.discardRoutineDraft()
                            navController.popBackStack()
                        },
                        onSave = {
                            vm.saveRoutineDraft {
                                navController.popBackStack()
                            }
                        },
                        onUpdateDraft = { vm.updateRoutineDraft(it) },
                        onAddExercisesClick = { navController.navigate("exercise_picker/routine/none") },
                        onReplaceExerciseClick = { localId -> navController.navigate("exercise_picker/routine/$localId") },
                        onReorderClick = { navController.navigate("routine_reorder") },
                        onOpenExercise = { exId -> navController.navigate("exercise_summary/$exId") }
                    )
                }

                composable("routine_reorder") {
                    val items = routineDraft?.exercises?.map { ReorderableExerciseRow(it.localId, it.exercise) }.orEmpty()
                    ReorderExercisesScreen(
                        initialItems = items,
                        onBack = { navController.popBackStack() },
                        onDone = { reordered ->
                            val byId = routineDraft?.exercises?.associateBy { it.localId }.orEmpty()
                            vm.updateRoutineDraft { d ->
                                d.copy(exercises = reordered.mapNotNull { byId[it.localId] })
                            }
                            navController.popBackStack()
                        }
                    )
                }

                composable("active_workout") {
                    WorkoutDestination(vm, vm.liveEditor, navController) { showClockSheet = true }
                }

                composable(
                    route = EDIT_WORKOUT_ROUTE,
                    arguments = listOf(navArgument("workoutId") { type = NavType.LongType })
                ) { entry ->
                    WorkoutDestination(vm, historyEditor(vm, entry), navController) { }
                }

                composable("workout_reorder/{target}") { entry ->
                    val editor = workoutEditorForTarget(vm, navController, entry)
                    val session by editor.session.collectAsState()
                    val items = session?.exercises?.map { ReorderableExerciseRow(it.localId, it.exercise) }.orEmpty()
                    ReorderExercisesScreen(
                        initialItems = items,
                        onBack = { navController.popBackStack() },
                        onDone = { reordered ->
                            val byId = session?.exercises?.associateBy { it.localId }.orEmpty()
                            editor.reorderExercises(reordered.mapNotNull { byId[it.localId] })
                            navController.popBackStack()
                        }
                    )
                }

                composable("finish_workout") {
                    val session = activeWorkout
                    if (session == null) {
                        Box(Modifier.fillMaxSize().background(colors.background))
                    } else {
                        FinishWorkoutScreen(
                            session = session,
                            preferences = prefs,
                            onBack = { navController.popBackStack() },
                            onUpdateMetadata = vm.liveEditor::updateMetadata,
                            onSaveWorkout = {
                                vm.saveActiveWorkout {
                                    navController.navigate("home") {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onDiscardWorkout = {
                                vm.discardActiveWorkout()
                                navController.navigate("home") {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }

                // --- Exercises (Picker, Directory, Create, Summary) ---
                composable(
                    route = "exercise_picker/{target}/{replaceLocalId}",
                    arguments = listOf(
                        navArgument("target") { type = NavType.StringType },
                        navArgument("replaceLocalId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val target = entry.arguments?.getString("target") ?: "workout"
                    val replaceLocalId = entry.arguments?.getString("replaceLocalId") ?: "none"
                    val isReplace = replaceLocalId != "none"
                    val editor = workoutEditorForTarget(vm, navController, entry)

                    ExerciseBrowserScreen(
                        mode = if (isReplace) ExerciseBrowserMode.REPLACE_SINGLE else ExerciseBrowserMode.PICK_MULTI,
                        allExercises = allExercises,
                        recentExercises = recentExercises,
                        customExercises = customExercises,
                        onBack = { navController.popBackStack() },
                        onCreateExercise = { navController.navigate("create_exercise/0") },
                        onOpenExerciseSummary = { exId -> navController.navigate("exercise_summary/$exId") },
                        onAddSelected = { chosen ->
                            if (target == "routine") {
                                vm.addExercisesToRoutineDraft(chosen)
                            } else {
                                editor.addExercises(chosen)
                            }
                            navController.popBackStack()
                        },
                        onReplaceSelected = { ex ->
                            if (target == "routine") {
                                vm.replaceExerciseInRoutineDraft(replaceLocalId, ex)
                            } else {
                                editor.replaceExercise(replaceLocalId, ex)
                            }
                            navController.popBackStack()
                        }
                    )
                }

                composable("exercise_directory") {
                    ExerciseBrowserScreen(
                        mode = ExerciseBrowserMode.DIRECTORY,
                        allExercises = allExercises,
                        recentExercises = recentExercises,
                        customExercises = customExercises,
                        onBack = { navController.popBackStack() },
                        onCreateExercise = { navController.navigate("create_exercise/0") },
                        onOpenExerciseSummary = { exId -> navController.navigate("exercise_summary/$exId") }
                    )
                }

                composable(
                    route = "create_exercise/{exerciseId}",
                    arguments = listOf(navArgument("exerciseId") { type = NavType.LongType })
                ) { entry ->
                    val exId = entry.arguments?.getLong("exerciseId") ?: 0L
                    val existing = allExercises.find { it.id == exId }
                    CreateExerciseScreen(
                        existingExercise = existing,
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onSave = { id, name, eq, primary, secondary, type, uri ->
                            vm.saveCustomExercise(id, name, eq, primary, secondary, type, uri) {
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable(
                    route = "exercise_summary/{exerciseId}",
                    arguments = listOf(navArgument("exerciseId") { type = NavType.LongType })
                ) { entry ->
                    val exId = entry.arguments?.getLong("exerciseId") ?: 0L
                    val exercise by vm.observeExercise(exId).collectAsState(initial = null)
                    ExerciseSummaryScreen(
                        onSetWeightPerSide = vm::setWeightPerSide,
                        exercise = exercise,
                        workouts = workouts,
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onOpenWorkoutDetail = { wId -> navController.navigate("workout_detail/$wId") },
                        onEditCustomExercise = { id -> navController.navigate("create_exercise/$id") },
                        onDeleteCustomExercise = { id ->
                            vm.deleteCustomExercise(id) { navController.popBackStack() }
                        }
                    )
                }

                // --- Tab 3: Profile, Stats, Measurements, Calendar & Settings ---
                composable("profile") {
                    ProfileScreen(
                        preferences = prefs,
                        workouts = workouts,
                        onOpenEditProfile = { navController.navigate("edit_profile") },
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenStatistics = { navController.navigate("statistics") },
                        onOpenExercises = { navController.navigate("exercise_directory") },
                        onOpenMeasurements = { navController.navigate("measurements") },
                        onOpenCalendar = { navController.navigate("calendar") }
                    )
                }

                composable("edit_profile") {
                    EditProfileScreen(
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onSave = { n, p -> vm.updateProfile(n, p) }
                    )
                }

                composable("statistics") {
                    StatisticsScreen(
                        workouts = workouts,
                        onOpenExercise = { id -> navController.navigate("exercise_summary/$id") },
                        onBack = { navController.popBackStack() },
                        onOpenSetCountPerMuscle = { navController.navigate("set_count_per_muscle") },
                        onOpenMuscleRadar = { navController.navigate("muscle_radar") },
                        onOpenBodyDistribution = { navController.navigate("body_distribution") }
                    )
                }

                composable("set_count_per_muscle") {
                    SetCountPerMuscleScreen(
                        workouts = workouts,
                        onOpenExercise = { id -> navController.navigate("exercise_summary/$id") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("muscle_radar") {
                    MuscleRadarScreen(
                        workouts = workouts,
                        preferences = prefs,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("body_distribution") {
                    BodyDistributionScreen(
                        workouts = workouts,
                        preferences = prefs,
                        onOpenExercise = { id -> navController.navigate("exercise_summary/$id") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("measurements") {
                    MeasurementsScreen(
                        measurements = measurements,
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onAddMeasurement = { navController.navigate("log_measurement") },
                        onDeleteMeasurement = { id -> vm.deleteMeasurement(id) }
                    )
                }

                composable("log_measurement") {
                    LogMeasurementScreen(
                        preferences = prefs,
                        onCancel = { navController.popBackStack() },
                        onSave = { m ->
                            vm.saveMeasurement(m) { navController.popBackStack() }
                        }
                    )
                }

                composable("calendar") {
                    CalendarScreen(
                        workouts = workouts,
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onOpenFirstWeekday = { navController.navigate("settings_first_weekday") },
                        onOpenWorkoutDetail = { wId -> navController.navigate("workout_detail/$wId") }
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onOpenEditProfile = { navController.navigate("edit_profile") },
                        onOpenNotifications = { navController.navigate("settings_notifications") },
                        onOpenWorkoutsSettings = { navController.navigate("settings_workouts") },
                        onOpenUnits = { navController.navigate("settings_units") },
                        onSelectTheme = { vm.setAppTheme(it) },
                        onOpenExportImport = { navController.navigate("settings_export_import") },
                        onOpenGuideGettingStarted = { navController.navigate("guide/false") },
                        onOpenGuideRoutineHelp = { navController.navigate("guide/true") },
                        onReplayIntro = onReplayIntro
                    )
                }

                composable("settings_notifications") {
                    NotificationsSettingsScreen(
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onToggleRestTimerNotification = { vm.setRestTimerNotification(it) }
                    )
                }

                composable("settings_workouts") {
                    WorkoutSettingsScreen(
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onOpenSounds = { navController.navigate("settings_sounds") },
                        onOpenFirstWeekday = { navController.navigate("settings_first_weekday") },
                        onSetDefaultRestTimer = { vm.setDefaultRestTimer(it) },
                        onSetPreviousWorkoutMode = { vm.setPreviousWorkoutMode(it) },
                        onSetKeepAwake = { vm.setKeepAwake(it) },
                        onSetPlateCalculator = { vm.setPlateCalculator(it) },
                        onSetRpeTracking = { vm.setRpeTracking(it) },
                        onSetInlineTimer = { vm.setInlineTimer(it) },
                        onSetLivePr = { vm.setLivePrNotification(it) }
                    )
                }

                composable("settings_sounds") {
                    SoundsSettingsScreen(
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onSetSoundsMuted = { vm.setSoundsMuted(it) },
                        onSetTimerSound = { vm.setTimerSound(it) },
                        onSetTimerVolume = { vm.setTimerVolume(it) },
                        onSetCheckSetVolume = { vm.setCheckSetVolume(it) },
                        onSetLivePrVolume = { vm.setLivePrVolume(it) }
                    )
                }

                composable("settings_units") {
                    UnitsSettingsScreen(
                        preferences = prefs,
                        onBack = { navController.popBackStack() },
                        onSetWeightUnit = { vm.setWeightUnit(it) },
                        onSetDistanceUnit = { vm.setDistanceUnit(it) },
                        onSetMeasurementUnit = { vm.setMeasurementUnit(it) }
                    )
                }

                composable("settings_first_weekday") {
                    FirstWeekdayScreen(
                        selectedDay = prefs.firstDayOfWeek,
                        onBack = { navController.popBackStack() },
                        onSelectDay = { vm.setFirstDayOfWeek(it) }
                    )
                }

                composable("settings_export_import") {
                    ExportImportScreen(
                        onBack = { navController.popBackStack() },
                        onExportCsv = { vm.exportWorkoutsHevyCsv() },
                        onExportBackup = vm.backups::export,
                        onImportData = vm.backups::importData
                    )
                }

                composable(
                    route = "guide/{isRoutineHelp}",
                    arguments = listOf(navArgument("isRoutineHelp") { type = NavType.BoolType })
                ) { entry ->
                    val isRoutine = entry.arguments?.getBoolean("isRoutineHelp") ?: false
                    GuideScreen(isRoutineHelp = isRoutine, onBack = { navController.popBackStack() })
                }
            }
        }
    }

    if (showClockSheet) {
        ClockBottomSheet(
            targetSeconds = restTarget,
            remainingSeconds = restRemaining,
            isTimerRunning = isRestRunning,
            stopwatchSeconds = stopwatchSeconds,
            isStopwatchRunning = isStopwatchRunning,
            onStartOrToggleTimer = { vm.toggleRestTimerRunning() },
            onResetTimer = { vm.resetRestTimer() },
            onAdjustTimer = { vm.adjustRestTimer(it) },
            onSetTimerDuration = { vm.startRestTimer(it) },
            onToggleStopwatch = { vm.toggleStopwatch() },
            onResetStopwatch = { vm.resetStopwatch() },
            onOpenSoundSettings = { navController.navigate("settings_sounds") },
            onDismiss = { showClockSheet = false }
        )
    }

    if (showDiscardMinimizedConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardMinimizedConfirm = false },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.discard_workout_question), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.discard_workout_message), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardMinimizedConfirm = false
                    vm.discardActiveWorkout()
                }) {
                    Text(stringResource(R.string.discard), color = colors.destructiveRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardMinimizedConfirm = false }) {
                    Text(stringResource(R.string.cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

private const val EDIT_WORKOUT_ROUTE = "edit_workout/{workoutId}"

@Composable
private fun historyEditor(vm: CarbonLiftViewModel, entry: NavBackStackEntry): WorkoutEditor {
    val edit = viewModel<WorkoutEditViewModel>(viewModelStoreOwner = entry) {
        WorkoutEditViewModel(vm, requireNotNull(entry.arguments).getLong("workoutId"))
    }
    return edit.editor
}

@Composable
private fun workoutEditorForTarget(
    vm: CarbonLiftViewModel,
    navController: NavHostController,
    entry: NavBackStackEntry
): WorkoutEditor {
    if (entry.arguments?.getString("target") != "edit") return vm.liveEditor
    val owner = remember(entry) { navController.getBackStackEntry(EDIT_WORKOUT_ROUTE) }
    return historyEditor(vm, owner)
}

@Composable
private fun WorkoutDestination(
    vm: CarbonLiftViewModel,
    editor: WorkoutEditor,
    navController: NavHostController,
    onOpenClock: () -> Unit
) {
    val state by editor.session.collectAsState()
    val session = state ?: return
    val editing = session.editingWorkoutId != null
    val target = if (editing) "edit" else "workout"
    val prefs by vm.preferences.collectAsState()
    val submit: () -> Unit = {
        if (editing) {
            editor.save { navController.popBackStack() }
        } else {
            navController.navigate("finish_workout")
        }
    }

    WorkoutEditorScreen(
        onSetWeightPerSide = vm::setWeightPerSide,
        session = session,
        preferences = prefs,
        restTimerTargetSeconds = vm.restTimerTargetSeconds.collectAsState().value,
        restTimerRemainingSeconds = vm.restTimerRemainingSeconds.collectAsState().value,
        isRestTimerRunning = !editing && vm.isRestTimerRunning.collectAsState().value,
        prBanner = if (editing) null else vm.prBanner.collectAsState().value,
        onDismissPrBanner = vm::dismissPrBanner,
        onClose = { navController.popBackStack() },
        onUpdateMetadata = editor::updateMetadata,
        onOpenClock = onOpenClock,
        onSubmit = submit,
        onCompleteAllSetsAndSubmit = {
            editor.completeAllUnfinishedSets()
            submit()
        },
        onDeleteUnfinishedSetsAndSubmit = {
            editor.removeAllUnfinishedSets()
            submit()
        },
        onOpenWorkoutSettings = { navController.navigate("settings_workouts") },
        onDiscardWorkout = {
            vm.discardActiveWorkout()
            navController.navigate("home") {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        },
        onAddExerciseClick = { navController.navigate("exercise_picker/$target/none") },
        onReplaceExerciseClick = { localId -> navController.navigate("exercise_picker/$target/$localId") },
        onRemoveExercise = editor::removeExercise,
        onReorderClick = { navController.navigate("workout_reorder/$target") },
        onOpenExerciseSummary = { exId -> navController.navigate("exercise_summary/$exId") },
        onUpdateRestTimer = editor::updateRestTimer,
        onToggleNote = editor::toggleWorkoutNoteVisible,
        onUpdateWorkoutNote = editor::updateWorkoutNote,
        onAddSet = editor::addSet,
        onUpdateSet = editor::updateSet,
        onRemoveSet = editor::removeSet,
        onToggleSetCompleted = editor::toggleSetCompleted,
        onToggleInlineTimer = editor::toggleInlineSetTimer,
        onAdjustRestTimer = vm::adjustRestTimer,
        onSkipRestTimer = vm::resetRestTimer
    )
}
