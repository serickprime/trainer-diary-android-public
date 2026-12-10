package com.serick.trainerdiary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.serick.trainerdiary.navigation.TrainerDiaryApp
import com.serick.trainerdiary.ui.clients.ClientsViewModel
import com.serick.trainerdiary.ui.clients.ClientsViewModelFactory
import com.serick.trainerdiary.ui.clients.ClientCreateViewModelFactory
import com.serick.trainerdiary.ui.theme.TrainerDiaryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val application = application as TrainerDiaryApplication
        val clientsViewModel = ViewModelProvider(
            this,
            ClientsViewModelFactory(application.container.clientRepository),
        )[ClientsViewModel::class.java]
        val clientCreateViewModelFactory = ClientCreateViewModelFactory(application.container.clientRepository)

        setContent {
            TrainerDiaryTheme {
                TrainerDiaryApp(
                    clientsViewModel = clientsViewModel,
                    clientCreateViewModelFactory = clientCreateViewModelFactory,
                    clientRepository = application.container.clientRepository,
                    clientNoteRepository = application.container.clientNoteRepository,
                    measurementRepository = application.container.measurementRepository,
                    exerciseRepository = application.container.exerciseRepository,
                    workoutRepository = application.container.workoutRepository,
                    workoutTemplateRepository = application.container.workoutTemplateRepository,
                    maxWeightRepository = application.container.maxWeightRepository,
                    imageStore = application.container.imageStore,
                    clientPdfExportService = application.container.clientPdfExportService,
                    localDataResetService = application.container.localDataResetService,
                )
            }
        }
    }
}
