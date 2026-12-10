package com.serick.trainerdiary.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.ClientNoteRepository
import com.serick.trainerdiary.data.repository.MeasurementRepository
import com.serick.trainerdiary.data.repository.MaxWeightRepository
import com.serick.trainerdiary.ui.clients.ClientDetailsRoute
import com.serick.trainerdiary.ui.clients.ClientDetailsViewModel
import com.serick.trainerdiary.ui.clients.ClientDetailsViewModelFactory
import com.serick.trainerdiary.ui.clients.ClientEditRoute
import com.serick.trainerdiary.ui.clients.ClientEditViewModel
import com.serick.trainerdiary.ui.clients.ClientEditViewModelFactory
import com.serick.trainerdiary.ui.clients.ClientCreateRoute
import com.serick.trainerdiary.ui.clients.ClientCreateViewModel
import com.serick.trainerdiary.ui.clients.ClientCreateViewModelFactory
import com.serick.trainerdiary.ui.clients.ClientsRoute
import com.serick.trainerdiary.ui.clients.ClientsViewModel
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository
import com.serick.trainerdiary.data.repository.WorkoutTemplateRepository
import com.serick.trainerdiary.data.reset.LocalDataResetService
import com.serick.trainerdiary.ui.exercises.ExerciseCreateRoute
import com.serick.trainerdiary.ui.exercises.ExerciseCreateViewModel
import com.serick.trainerdiary.ui.exercises.ExerciseCreateViewModelFactory
import com.serick.trainerdiary.ui.exercises.ExerciseEditRoute
import com.serick.trainerdiary.ui.exercises.ExerciseEditViewModel
import com.serick.trainerdiary.ui.exercises.ExerciseEditViewModelFactory
import com.serick.trainerdiary.ui.exercises.ExerciseGroupsRoute
import com.serick.trainerdiary.ui.exercises.ExerciseGroupsViewModel
import com.serick.trainerdiary.ui.exercises.ExerciseGroupsViewModelFactory
import com.serick.trainerdiary.ui.exercises.ExercisesRoute
import com.serick.trainerdiary.ui.exercises.ExercisesViewModel
import com.serick.trainerdiary.ui.exercises.ExercisesViewModelFactory
import com.serick.trainerdiary.ui.settings.SettingsRoute
import com.serick.trainerdiary.ui.settings.SettingsViewModel
import com.serick.trainerdiary.ui.settings.SettingsViewModelFactory
import com.serick.trainerdiary.ui.measurements.MeasurementHistoryViewModel
import com.serick.trainerdiary.ui.measurements.MeasurementHistoryViewModelFactory
import com.serick.trainerdiary.ui.measurements.ClientMeasurementsRoute
import com.serick.trainerdiary.ui.measurements.MeasurementCreateRoute
import com.serick.trainerdiary.ui.measurements.MeasurementCreateViewModel
import com.serick.trainerdiary.ui.measurements.MeasurementCreateViewModelFactory
import com.serick.trainerdiary.ui.measurements.MeasurementEditRoute
import com.serick.trainerdiary.ui.measurements.MeasurementEditViewModel
import com.serick.trainerdiary.ui.measurements.MeasurementEditViewModelFactory
import com.serick.trainerdiary.ui.measurements.MeasurementGraphsViewModel
import com.serick.trainerdiary.ui.measurements.MeasurementGraphsViewModelFactory
import com.serick.trainerdiary.ui.maxweights.MaxWeightsRoute
import com.serick.trainerdiary.ui.maxweights.MaxWeightsViewModel
import com.serick.trainerdiary.ui.maxweights.MaxWeightsViewModelFactory
import com.serick.trainerdiary.ui.notes.ClientNotesWorkspaceRoute
import com.serick.trainerdiary.ui.notes.ClientNotesWorkspaceViewModel
import com.serick.trainerdiary.ui.notes.ClientNotesWorkspaceViewModelFactory
import com.serick.trainerdiary.ui.workouts.WorkoutCreateRoute
import com.serick.trainerdiary.ui.workouts.WorkoutCreateViewModel
import com.serick.trainerdiary.ui.workouts.WorkoutCreateViewModelFactory
import com.serick.trainerdiary.ui.workouts.WorkoutCopyRoute
import com.serick.trainerdiary.ui.workouts.WorkoutCopyViewModel
import com.serick.trainerdiary.ui.workouts.WorkoutCopyViewModelFactory
import com.serick.trainerdiary.ui.workouts.WorkoutEditRoute
import com.serick.trainerdiary.ui.workouts.WorkoutEditViewModel
import com.serick.trainerdiary.ui.workouts.WorkoutEditViewModelFactory
import com.serick.trainerdiary.ui.workouts.WorkoutEditorRoute
import com.serick.trainerdiary.ui.workouts.WorkoutEditorViewModel
import com.serick.trainerdiary.ui.workouts.WorkoutEditorViewModelFactory
import com.serick.trainerdiary.ui.workouts.WorkoutExerciseEditorRoute
import com.serick.trainerdiary.ui.workouts.WorkoutsRoute
import com.serick.trainerdiary.ui.workouts.WorkoutsViewModel
import com.serick.trainerdiary.ui.workouts.WorkoutsViewModelFactory
import com.serick.trainerdiary.ui.workouts.WorkoutTemplateEditorRoute
import com.serick.trainerdiary.ui.workouts.WorkoutTemplateEditorViewModel
import com.serick.trainerdiary.ui.workouts.WorkoutTemplateEditorViewModelFactory
import com.serick.trainerdiary.ui.workouts.WorkoutTemplatesRoute
import com.serick.trainerdiary.ui.workouts.WorkoutTemplatesViewModel
import com.serick.trainerdiary.ui.workouts.WorkoutTemplatesViewModelFactory
import com.serick.trainerdiary.storage.ManagedImageStore
import com.serick.trainerdiary.pdf.ClientPdfExportService

@Composable
fun TrainerDiaryApp(
    clientsViewModel: ClientsViewModel,
    clientCreateViewModelFactory: ClientCreateViewModelFactory,
    clientRepository: ClientRepository,
    measurementRepository: MeasurementRepository,
    clientNoteRepository: ClientNoteRepository? = null,
    exerciseRepository: ExerciseRepository? = null,
    workoutRepository: WorkoutRepository? = null,
    workoutTemplateRepository: WorkoutTemplateRepository? = null,
    maxWeightRepository: MaxWeightRepository? = null,
    imageStore: ManagedImageStore? = null,
    clientPdfExportService: ClientPdfExportService? = null,
    localDataResetService: LocalDataResetService? = null,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isRootDestination = AppDestination.entries.any { it.route == currentDestination?.route }

    Scaffold(
        bottomBar = if (isRootDestination) {
            {
            NavigationBar {
                AppDestination.entries.forEach { destination ->
                    val isSelected = currentDestination
                        ?.hierarchy
                        ?.any { it.route == destination.route } == true

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label,
                            )
                        },
                        label = { Text(destination.label) },
                        modifier = Modifier.testTag("navigation_${destination.route}"),
                    )
                }
            }
            }
        } else {
            {}
        },
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Clients.route,
            modifier = Modifier.padding(contentPadding),
        ) {
            composable(AppDestination.Clients.route) {
                ClientsRoute(
                    viewModel = clientsViewModel,
                    onAddClient = { navController.navigate(CREATE_CLIENT_ROUTE) },
                    onClientClick = { clientId ->
                        navController.navigate("$CLIENT_DETAILS_ROUTE/$clientId")
                    },
                    imageStore = imageStore,
                )
            }
            composable(CREATE_CLIENT_ROUTE) { backStackEntry ->
                val clientCreateViewModel = ViewModelProvider(
                    backStackEntry,
                    clientCreateViewModelFactory,
                )[ClientCreateViewModel::class.java]
                ClientCreateRoute(
                    viewModel = clientCreateViewModel,
                    onBack = { navController.popBackStack() },
                    onCreated = { navController.popBackStack() },
                )
            }
            composable(
                route = "$CLIENT_DETAILS_ROUTE/{clientId}",
                arguments = listOf(navArgument("clientId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val clientDetailsViewModel = ViewModelProvider(
                    backStackEntry,
                    ClientDetailsViewModelFactory(clientRepository, clientId, clientPdfExportService),
                )[ClientDetailsViewModel::class.java]
                ClientDetailsRoute(
                    viewModel = clientDetailsViewModel,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate("$CLIENT_EDIT_ROUTE/$id") },
                    onMeasurements = { id -> navController.navigate("$CLIENT_MEASUREMENTS_ROUTE/$id") },
                    onNotes = { id -> navController.navigate("$CLIENT_NOTES_ROUTE/$id") },
                    onWorkouts = { id -> navController.navigate("$CLIENT_WORKOUTS_ROUTE/$id") },
                    onMaxWeights = { id -> navController.navigate("$CLIENT_MAX_WEIGHTS_ROUTE/$id") },
                    onDeleted = { navController.popBackStack() },
                    imageStore = imageStore,
                )
            }
            composable(
                route = "$CLIENT_MAX_WEIGHTS_ROUTE/{clientId}",
                arguments = listOf(navArgument("clientId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val maxWeightsViewModel = ViewModelProvider(
                    backStackEntry,
                    MaxWeightsViewModelFactory(
                        clientRepository,
                        requireNotNull(exerciseRepository),
                        requireNotNull(maxWeightRepository),
                        clientId,
                    ),
                )[MaxWeightsViewModel::class.java]
                MaxWeightsRoute(
                    viewModel = maxWeightsViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "$CLIENT_EDIT_ROUTE/{clientId}",
                arguments = listOf(navArgument("clientId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val clientEditViewModel = ViewModelProvider(
                    backStackEntry,
                    ClientEditViewModelFactory(clientRepository, clientId),
                )[ClientEditViewModel::class.java]
                ClientEditRoute(
                    viewModel = clientEditViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    imageStore = imageStore,
                )
            }
            composable(
                route = "$CLIENT_MEASUREMENTS_ROUTE/{clientId}",
                arguments = listOf(navArgument("clientId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val measurementHistoryViewModel = ViewModelProvider(
                    backStackEntry,
                    MeasurementHistoryViewModelFactory(measurementRepository, clientId),
                )[MeasurementHistoryViewModel::class.java]
                val measurementGraphsViewModel = ViewModelProvider(
                    backStackEntry,
                    MeasurementGraphsViewModelFactory(measurementRepository, clientRepository, clientId),
                )[MeasurementGraphsViewModel::class.java]
                ClientMeasurementsRoute(
                    historyViewModel = measurementHistoryViewModel,
                    graphsViewModel = measurementGraphsViewModel,
                    onBack = { navController.popBackStack() },
                    onAddMeasurement = { navController.navigate("$MEASUREMENT_CREATE_ROUTE/$clientId") },
                    onEditMeasurement = { measurementId ->
                        navController.navigate("$MEASUREMENT_EDIT_ROUTE/$clientId/$measurementId")
                    },
                )
            }
            composable(
                route = "$MEASUREMENT_CREATE_ROUTE/{clientId}",
                arguments = listOf(navArgument("clientId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val measurementCreateViewModel = ViewModelProvider(
                    backStackEntry,
                    MeasurementCreateViewModelFactory(measurementRepository, clientId),
                )[MeasurementCreateViewModel::class.java]
                MeasurementCreateRoute(
                    viewModel = measurementCreateViewModel,
                    onBack = { navController.popBackStack() },
                    onCreated = { navController.popBackStack() },
                )
            }
            composable(
                route = "$CLIENT_NOTES_ROUTE/{clientId}",
                arguments = listOf(navArgument("clientId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val notesViewModel = ViewModelProvider(
                    backStackEntry,
                    ClientNotesWorkspaceViewModelFactory(requireNotNull(clientNoteRepository), clientId),
                )[ClientNotesWorkspaceViewModel::class.java]
                ClientNotesWorkspaceRoute(
                    viewModel = notesViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "$MEASUREMENT_EDIT_ROUTE/{clientId}/{measurementId}",
                arguments = listOf(
                    navArgument("clientId") { type = NavType.LongType },
                    navArgument("measurementId") { type = NavType.LongType },
                ),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val measurementId = requireNotNull(backStackEntry.arguments?.getLong("measurementId"))
                val measurementEditViewModel = ViewModelProvider(
                    backStackEntry,
                    MeasurementEditViewModelFactory(measurementRepository, clientId, measurementId),
                )[MeasurementEditViewModel::class.java]
                MeasurementEditRoute(
                    viewModel = measurementEditViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(AppDestination.Workouts.route) { backStackEntry ->
                if (workoutTemplateRepository != null && exerciseRepository != null) {
                    val templatesViewModel = ViewModelProvider(
                        backStackEntry,
                        WorkoutTemplatesViewModelFactory(workoutTemplateRepository, exerciseRepository),
                    )[WorkoutTemplatesViewModel::class.java]
                    WorkoutTemplatesRoute(
                        viewModel = templatesViewModel,
                        onCreateTemplate = { navController.navigate(WORKOUT_TEMPLATE_CREATE_ROUTE) },
                        onOpenTemplate = { templateId -> navController.navigate("$WORKOUT_TEMPLATE_EDIT_ROUTE/$templateId") },
                    )
                } else {
                    val workoutsViewModel = ViewModelProvider(
                        backStackEntry,
                        WorkoutsViewModelFactory(requireNotNull(workoutRepository), clientRepository),
                    )[WorkoutsViewModel::class.java]
                    WorkoutsRoute(
                        viewModel = workoutsViewModel,
                        onCreateWorkout = { navController.navigate(WORKOUT_CREATE_ROUTE) },
                        onOpenWorkout = { workoutId -> navController.navigate("$WORKOUT_EDITOR_ROUTE/$workoutId") },
                    )
                }
            }
            composable(WORKOUT_TEMPLATE_CREATE_ROUTE) { backStackEntry ->
                val editorViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutTemplateEditorViewModelFactory(
                        requireNotNull(workoutTemplateRepository),
                        requireNotNull(exerciseRepository),
                    ),
                )[WorkoutTemplateEditorViewModel::class.java]
                WorkoutTemplateEditorRoute(
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    onDeleted = { navController.popBackStack() },
                )
            }
            composable(
                route = "$WORKOUT_TEMPLATE_EDIT_ROUTE/{templateId}",
                arguments = listOf(navArgument("templateId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val templateId = requireNotNull(backStackEntry.arguments?.getLong("templateId"))
                val editorViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutTemplateEditorViewModelFactory(
                        requireNotNull(workoutTemplateRepository),
                        requireNotNull(exerciseRepository),
                        templateId,
                    ),
                )[WorkoutTemplateEditorViewModel::class.java]
                WorkoutTemplateEditorRoute(
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    onDeleted = { navController.popBackStack() },
                )
            }
            composable(
                route = "$CLIENT_WORKOUTS_ROUTE/{clientId}",
                arguments = listOf(navArgument("clientId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val repository = requireNotNull(workoutRepository)
                val workoutsViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutsViewModelFactory(
                        workoutRepository = repository,
                        clientRepository = clientRepository,
                        clientId = clientId,
                        templateRepository = workoutTemplateRepository,
                    ),
                )[WorkoutsViewModel::class.java]
                WorkoutsRoute(
                    viewModel = workoutsViewModel,
                    onCreateWorkout = { navController.navigate("$CLIENT_WORKOUT_CREATE_ROUTE/$clientId") },
                    onOpenWorkout = { workoutId -> navController.navigate("$WORKOUT_EDITOR_ROUTE/$workoutId") },
                    onBack = { navController.popBackStack() },
                    onCreateWorkoutFromTemplate = { templateId ->
                        navController.navigate("$CLIENT_WORKOUT_CREATE_ROUTE/$clientId?templateId=$templateId")
                    },
                )
            }
            composable(WORKOUT_CREATE_ROUTE) { backStackEntry ->
                val createViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutCreateViewModelFactory(requireNotNull(workoutRepository), clientRepository),
                )[WorkoutCreateViewModel::class.java]
                WorkoutCreateRoute(
                    viewModel = createViewModel,
                    onBack = { navController.popBackStack() },
                    onCreated = { workoutId ->
                        navController.navigate("$WORKOUT_EDITOR_ROUTE/$workoutId") {
                            popUpTo(WORKOUT_CREATE_ROUTE) { inclusive = true }
                        }
                    },
                )
            }
            composable(
                route = "$CLIENT_WORKOUT_CREATE_ROUTE/{clientId}?templateId={templateId}",
                arguments = listOf(
                    navArgument("clientId") { type = NavType.LongType },
                    navArgument("templateId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { backStackEntry ->
                val clientId = requireNotNull(backStackEntry.arguments?.getLong("clientId"))
                val templateId = backStackEntry.arguments?.getLong("templateId")?.takeIf { it >= 0L }
                val createViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutCreateViewModelFactory(
                        workoutRepository = requireNotNull(workoutRepository),
                        clientRepository = clientRepository,
                        clientId = clientId,
                        templateRepository = workoutTemplateRepository,
                        templateId = templateId,
                    ),
                )[WorkoutCreateViewModel::class.java]
                WorkoutCreateRoute(
                    viewModel = createViewModel,
                    onBack = { navController.popBackStack() },
                    onCreated = { workoutId ->
                        navController.navigate("$WORKOUT_EDITOR_ROUTE/$workoutId") {
                            popUpTo("$CLIENT_WORKOUT_CREATE_ROUTE/$clientId") { inclusive = true }
                        }
                    },
                )
            }
            composable(
                route = "$WORKOUT_EDITOR_ROUTE/{workoutId}",
                arguments = listOf(navArgument("workoutId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val workoutId = requireNotNull(backStackEntry.arguments?.getLong("workoutId"))
                val editorViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutEditorViewModelFactory(
                        requireNotNull(workoutRepository),
                        clientRepository,
                        requireNotNull(exerciseRepository),
                        workoutId,
                    ),
                )[WorkoutEditorViewModel::class.java]
                val createdExerciseId by backStackEntry.savedStateHandle
                    .getStateFlow<Long?>(CREATED_EXERCISE_ID_KEY, null)
                    .collectAsStateWithLifecycle()
                LaunchedEffect(createdExerciseId) {
                    createdExerciseId?.let { exerciseId ->
                        editorViewModel.addExerciseById(exerciseId)
                        backStackEntry.savedStateHandle.remove<Long>(CREATED_EXERCISE_ID_KEY)
                    }
                }
                WorkoutEditorRoute(
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() },
                    onEditMetadata = { id -> navController.navigate("$WORKOUT_EDIT_ROUTE/$id") },
                    onDeleted = { navController.popBackStack() },
                    onCopyWorkout = { id -> navController.navigate("$WORKOUT_COPY_ROUTE/$id") },
                    onOpenExercise = { workoutExerciseId ->
                        navController.navigate("$WORKOUT_EXERCISE_EDITOR_ROUTE/$workoutId/$workoutExerciseId")
                    },
                    onCreateExercise = { currentWorkoutId, groupId ->
                        navController.navigate("$WORKOUT_EXERCISE_CREATE_ROUTE/$currentWorkoutId/$groupId")
                    },
                )
            }
            composable(
                route = "$WORKOUT_EXERCISE_CREATE_ROUTE/{workoutId}/{groupId}",
                arguments = listOf(
                    navArgument("workoutId") { type = NavType.LongType },
                    navArgument("groupId") { type = NavType.LongType },
                ),
            ) { backStackEntry ->
                val groupId = requireNotNull(backStackEntry.arguments?.getLong("groupId"))
                val createViewModel = ViewModelProvider(
                    backStackEntry,
                    ExerciseCreateViewModelFactory(requireNotNull(exerciseRepository), groupId),
                )[ExerciseCreateViewModel::class.java]
                ExerciseCreateRoute(
                    viewModel = createViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { exerciseId ->
                        navController.previousBackStackEntry?.savedStateHandle?.set(CREATED_EXERCISE_ID_KEY, exerciseId)
                        navController.popBackStack()
                    },
                )
            }
            composable(
                route = "$WORKOUT_EXERCISE_EDITOR_ROUTE/{workoutId}/{workoutExerciseId}",
                arguments = listOf(
                    navArgument("workoutId") { type = NavType.LongType },
                    navArgument("workoutExerciseId") { type = NavType.LongType },
                ),
            ) { backStackEntry ->
                val workoutId = requireNotNull(backStackEntry.arguments?.getLong("workoutId"))
                val workoutExerciseId = requireNotNull(backStackEntry.arguments?.getLong("workoutExerciseId"))
                val editorViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutEditorViewModelFactory(
                        requireNotNull(workoutRepository),
                        clientRepository,
                        requireNotNull(exerciseRepository),
                        workoutId,
                    ),
                )[WorkoutEditorViewModel::class.java]
                WorkoutExerciseEditorRoute(
                    viewModel = editorViewModel,
                    workoutExerciseId = workoutExerciseId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "$WORKOUT_COPY_ROUTE/{workoutId}",
                arguments = listOf(navArgument("workoutId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val workoutId = requireNotNull(backStackEntry.arguments?.getLong("workoutId"))
                val copyViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutCopyViewModelFactory(
                        requireNotNull(workoutRepository),
                        clientRepository,
                        workoutId,
                    ),
                )[WorkoutCopyViewModel::class.java]
                WorkoutCopyRoute(
                    viewModel = copyViewModel,
                    onBack = { navController.popBackStack() },
                    onCopied = { copiedWorkoutId ->
                        navController.navigate("$WORKOUT_EDITOR_ROUTE/$copiedWorkoutId") {
                            popUpTo("$WORKOUT_COPY_ROUTE/$workoutId") { inclusive = true }
                        }
                    },
                )
            }
            composable(
                route = "$WORKOUT_EDIT_ROUTE/{workoutId}",
                arguments = listOf(navArgument("workoutId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val workoutId = requireNotNull(backStackEntry.arguments?.getLong("workoutId"))
                val editViewModel = ViewModelProvider(
                    backStackEntry,
                    WorkoutEditViewModelFactory(requireNotNull(workoutRepository), workoutId),
                )[WorkoutEditViewModel::class.java]
                WorkoutEditRoute(
                    viewModel = editViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(AppDestination.Exercises.route) { backStackEntry ->
                val repository = requireNotNull(exerciseRepository)
                val exercisesViewModel = ViewModelProvider(
                    backStackEntry,
                    ExercisesViewModelFactory(repository),
                )[ExercisesViewModel::class.java]
                ExercisesRoute(
                    viewModel = exercisesViewModel,
                    onAddExercise = { navController.navigate(EXERCISE_CREATE_ROUTE) },
                    onOpenGroups = { navController.navigate(EXERCISE_GROUPS_ROUTE) },
                    onEditExercise = { exerciseId -> navController.navigate("$EXERCISE_EDIT_ROUTE/$exerciseId") },
                    imageStore = imageStore,
                )
            }
            composable(EXERCISE_CREATE_ROUTE) { backStackEntry ->
                val createViewModel = ViewModelProvider(
                    backStackEntry,
                    ExerciseCreateViewModelFactory(requireNotNull(exerciseRepository)),
                )[ExerciseCreateViewModel::class.java]
                ExerciseCreateRoute(
                    viewModel = createViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(EXERCISE_GROUPS_ROUTE) { backStackEntry ->
                val groupsViewModel = ViewModelProvider(
                    backStackEntry,
                    ExerciseGroupsViewModelFactory(requireNotNull(exerciseRepository)),
                )[ExerciseGroupsViewModel::class.java]
                ExerciseGroupsRoute(
                    viewModel = groupsViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "$EXERCISE_EDIT_ROUTE/{exerciseId}",
                arguments = listOf(navArgument("exerciseId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val exerciseId = requireNotNull(backStackEntry.arguments?.getLong("exerciseId"))
                val editViewModel = ViewModelProvider(
                    backStackEntry,
                    ExerciseEditViewModelFactory(requireNotNull(exerciseRepository), exerciseId),
                )[ExerciseEditViewModel::class.java]
                ExerciseEditRoute(
                    viewModel = editViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    imageStore = imageStore,
                )
            }
            composable(AppDestination.Settings.route) { backStackEntry ->
                val resetService = requireNotNull(localDataResetService)
                val settingsViewModel = ViewModelProvider(
                    backStackEntry,
                    SettingsViewModelFactory(resetService),
                )[SettingsViewModel::class.java]
                SettingsRoute(settingsViewModel)
            }
        }
    }
}

private const val CREATE_CLIENT_ROUTE = "client_create"
private const val CLIENT_DETAILS_ROUTE = "client_details"
private const val CLIENT_EDIT_ROUTE = "client_edit"
private const val CLIENT_MEASUREMENTS_ROUTE = "client_measurements"
private const val MEASUREMENT_CREATE_ROUTE = "client_measurement_create"
private const val MEASUREMENT_EDIT_ROUTE = "client_measurement_edit"
private const val CLIENT_NOTES_ROUTE = "client_notes"
private const val CLIENT_MAX_WEIGHTS_ROUTE = "client_max_weights"
private const val CLIENT_WORKOUTS_ROUTE = "client_workouts"
private const val EXERCISE_CREATE_ROUTE = "exercise_create"
private const val WORKOUT_EXERCISE_CREATE_ROUTE = "workout_exercise_create"
private const val EXERCISE_GROUPS_ROUTE = "exercise_groups"
private const val EXERCISE_EDIT_ROUTE = "exercise_edit"
private const val WORKOUT_CREATE_ROUTE = "workout_create"
private const val CLIENT_WORKOUT_CREATE_ROUTE = "client_workout_create"
private const val WORKOUT_EDITOR_ROUTE = "workout_editor"
private const val WORKOUT_EXERCISE_EDITOR_ROUTE = "workout_exercise_editor"
private const val WORKOUT_COPY_ROUTE = "workout_copy"
private const val WORKOUT_EDIT_ROUTE = "workout_edit"
private const val CREATED_EXERCISE_ID_KEY = "created_exercise_id"
private const val WORKOUT_TEMPLATE_CREATE_ROUTE = "workout_template_create"
private const val WORKOUT_TEMPLATE_EDIT_ROUTE = "workout_template_edit"
