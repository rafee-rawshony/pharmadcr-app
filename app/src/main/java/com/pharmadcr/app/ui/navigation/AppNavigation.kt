package com.pharmadcr.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.pharmadcr.app.data.remote.RetrofitClient
import com.pharmadcr.app.ui.auth.AuthViewModel
import com.pharmadcr.app.ui.auth.ChangePasswordScreen
import com.pharmadcr.app.ui.auth.LoginScreen
import com.pharmadcr.app.ui.auth.SessionState
import com.pharmadcr.app.ui.doctors.AddDoctorViewModel
import com.pharmadcr.app.ui.doctors.DoctorsViewModel
import com.pharmadcr.app.ui.main.MainShellScreen
import com.pharmadcr.app.ui.prescriptions.PrescriptionViewModel
import com.pharmadcr.app.ui.sync.SyncViewModel
import com.pharmadcr.app.ui.visits.VisitViewModel

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel,
    syncViewModel: SyncViewModel,
    doctorsViewModel: DoctorsViewModel,
    addDoctorViewModel: AddDoctorViewModel,
    visitViewModel: VisitViewModel,
    prescriptionViewModel: PrescriptionViewModel
) {
    val sessionState by authViewModel.sessionState.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()

    when (val state = sessionState) {
        SessionState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        SessionState.Unauthenticated -> {
            LoginScreen(
                uiState = authUiState,
                onLoginClick = authViewModel::login,
                onClearError = authViewModel::clearError
            )
        }

        is SessionState.MustChangePassword -> {
            ChangePasswordScreen(
                fullName = state.session.fullName,
                uiState = authUiState,
                onSubmitClick = authViewModel::changePassword,
                onLogoutClick = authViewModel::logout,
                onClearError = authViewModel::clearError
            )
        }

        is SessionState.Authenticated -> {
            LaunchedEffect(state.session.mpoId) {
                syncViewModel.refreshSilently()
            }

            val isManagerOrAdmin = state.session.role.equals("MANAGER", ignoreCase = true) ||
                state.session.role.equals("ADMIN", ignoreCase = true)

            if (isManagerOrAdmin) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val api = (context.applicationContext as com.pharmadcr.app.PharmaDcrApp).api
                val managerViewModel: com.pharmadcr.app.ui.manager.ManagerViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                    factory = com.pharmadcr.app.ui.manager.ManagerViewModel.Factory(api = api)
                )
                com.pharmadcr.app.ui.manager.ManagerShellScreen(
                    session = state.session,
                    managerViewModel = managerViewModel,
                    onLogoutClick = authViewModel::logout
                )
            } else {
                MainShellScreen(
                    session = state.session,
                    syncViewModel = syncViewModel,
                    doctorsViewModel = doctorsViewModel,
                    addDoctorViewModel = addDoctorViewModel,
                    visitViewModel = visitViewModel,
                    prescriptionViewModel = prescriptionViewModel,
                    onLogoutClick = authViewModel::logout
                )
            }
        }
    }
}
