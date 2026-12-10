package com.serick.trainerdiary

import android.content.Context
import com.serick.trainerdiary.data.local.TrainerDiaryDatabase
import com.serick.trainerdiary.data.reset.LocalDataResetService
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.data.repository.ClientNoteRepository
import com.serick.trainerdiary.data.repository.MeasurementRepository
import com.serick.trainerdiary.data.repository.MaxWeightRepository
import com.serick.trainerdiary.data.repository.ExerciseRepository
import com.serick.trainerdiary.data.repository.WorkoutRepository
import com.serick.trainerdiary.data.repository.WorkoutTemplateRepository
import com.serick.trainerdiary.storage.LocalManagedImageStore
import com.serick.trainerdiary.storage.LocalManagedImageCleaner
import com.serick.trainerdiary.pdf.ClientPdfExportDataBuilder
import com.serick.trainerdiary.pdf.ClientPdfExportService
import com.serick.trainerdiary.pdf.ClientPdfWriter
import com.serick.trainerdiary.pdf.LocalClientPdfExportService

class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext

    val database: TrainerDiaryDatabase = TrainerDiaryDatabase.getInstance(applicationContext)
    val imageStore: LocalManagedImageStore = LocalManagedImageStore(applicationContext)
    private val managedImageCleaner = LocalManagedImageCleaner(applicationContext)
    val clientRepository: ClientRepository = ClientRepository(database.clientDao(), imageStore = imageStore)
    val clientNoteRepository: ClientNoteRepository = ClientNoteRepository(database.clientNoteDao())
    val measurementRepository: MeasurementRepository = MeasurementRepository(database.measurementDao())
    val maxWeightRepository: MaxWeightRepository = MaxWeightRepository(database.maxWeightDao())
    val exerciseRepository: ExerciseRepository = ExerciseRepository(
        database.exerciseGroupDao(),
        database.exerciseDao(),
        exerciseImageDao = database.exerciseImageDao(),
        imageStore = imageStore,
    )
    val workoutRepository: WorkoutRepository = WorkoutRepository(
        database.workoutDao(),
        database.workoutExerciseDao(),
        database.workoutSetDao(),
        copyDataSource = database.workoutCopyDao(),
        previousWeightsDataSource = database.workoutPreviousWeightsDao(),
        templateApplyDataSource = database.workoutTemplateApplyDao(),
    )
    val workoutTemplateRepository: WorkoutTemplateRepository = WorkoutTemplateRepository(
        database.workoutTemplateDao(),
        database.workoutTemplateExerciseDao(),
        database.workoutTemplateWriteDao(),
    )
    val clientPdfExportService: ClientPdfExportService = LocalClientPdfExportService(
        dataBuilder = ClientPdfExportDataBuilder(clientRepository, measurementRepository, workoutRepository, exerciseRepository),
        writer = ClientPdfWriter(imageStore),
        contentResolver = applicationContext.contentResolver,
        cacheDirectory = applicationContext.cacheDir,
    )
    val localDataResetService: LocalDataResetService = LocalDataResetService(
        clearStructuredData = { database.clearAllTables() },
        restoreSystemGroups = { exerciseRepository.restoreDefaultGroups() },
        managedImageCleaner = managedImageCleaner,
    )
}
