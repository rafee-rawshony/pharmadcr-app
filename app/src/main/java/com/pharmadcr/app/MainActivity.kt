package com.pharmadcr.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pharmadcr.app.data.repository.AuthRepository
import com.pharmadcr.app.ui.auth.AuthViewModel
import com.pharmadcr.app.ui.doctors.AddDoctorViewModel
import com.pharmadcr.app.ui.doctors.DoctorsViewModel
import com.pharmadcr.app.ui.navigation.AppNavigation
import com.pharmadcr.app.ui.prescriptions.PrescriptionViewModel
import com.pharmadcr.app.ui.sync.SyncViewModel
import com.pharmadcr.app.ui.theme.PharmaDCRTheme
import com.pharmadcr.app.ui.visits.VisitViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PharmaDcrApp
        val authRepository = AuthRepository(
            api = app.api,
            sessionManager = app.sessionManager
        )

        setContent {
            PharmaDCRTheme {
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(authRepository)
                )
                val syncViewModel: SyncViewModel = viewModel(
                    factory = SyncViewModel.Factory(
                        syncRepository = app.syncRepository,
                        appContext = app.applicationContext
                    )
                )
                val doctorsViewModel: DoctorsViewModel = viewModel(
                    factory = DoctorsViewModel.Factory(app.syncRepository)
                )
                val addDoctorViewModel: AddDoctorViewModel = viewModel(
                    factory = AddDoctorViewModel.Factory(
                        syncRepository = app.syncRepository,
                        doctorRepository = app.doctorRepository,
                        appContext = app.applicationContext
                    )
                )
                val visitViewModel: VisitViewModel = viewModel(
                    factory = VisitViewModel.Factory(
                        syncRepository = app.syncRepository,
                        visitRepository = app.visitRepository,
                        appContext = app.applicationContext
                    )
                )
                val prescriptionViewModel: PrescriptionViewModel = viewModel(
                    factory = PrescriptionViewModel.Factory(
                        syncRepository = app.syncRepository,
                        prescriptionRepository = app.prescriptionRepository,
                        appContext = app.applicationContext
                    )
                )

                AppNavigation(
                    authViewModel = authViewModel,
                    syncViewModel = syncViewModel,
                    doctorsViewModel = doctorsViewModel,
                    addDoctorViewModel = addDoctorViewModel,
                    visitViewModel = visitViewModel,
                    prescriptionViewModel = prescriptionViewModel
                )
            }
        }
    }
}
