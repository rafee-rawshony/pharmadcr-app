package com.pharmadcr.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pharmadcr.app.PharmaDcrApp
import com.pharmadcr.app.ui.auth.AuthViewModel
import com.pharmadcr.app.ui.auth.ChangePasswordScreen
import com.pharmadcr.app.ui.auth.LoginScreen
import com.pharmadcr.app.ui.auth.SessionState
import com.pharmadcr.app.ui.doctors.AddDoctorViewModel
import com.pharmadcr.app.ui.doctors.DoctorsViewModel
import com.pharmadcr.app.ui.main.MainShellScreen
import com.pharmadcr.app.ui.manager.ManagerViewModel
import com.pharmadcr.app.ui.prescriptions.PrescriptionViewModel
import com.pharmadcr.app.ui.sync.SyncViewModel
import com.pharmadcr.app.ui.visits.VisitViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val app = context.applicationContext as PharmaDcrApp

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
                onLogoutClick = {
                    scope.launch(Dispatchers.IO) {
                        app.database.clearAllTables()
                    }
                    authViewModel.logout()
                },
                onClearError = authViewModel::clearError
            )
        }

        is SessionState.Authenticated -> {
            val context = LocalContext.current
            val networkMonitor = remember { com.pharmadcr.app.util.NetworkMonitor(context) }
            val isOnline by networkMonitor.isOnline.collectAsState()

            DisposableEffect(Unit) {
                onDispose { networkMonitor.unregister() }
            }

            LaunchedEffect(isOnline) {
                if (isOnline) {
                    syncViewModel.refreshSilently()
                }
            }

            val app = context.applicationContext as PharmaDcrApp
            val api = app.api

            val isManagerOrAdmin = state.session.role.equals("MANAGER", ignoreCase = true) ||
                state.session.role.equals("ADMIN", ignoreCase = true)

            val managerViewModel: ManagerViewModel? = if (isManagerOrAdmin) {
                viewModel(factory = ManagerViewModel.Factory(api = api))
            } else {
                null
            }

            val approvalCount = managerViewModel?.approvalCount?.collectAsState()?.value ?: 0
            LaunchedEffect(approvalCount) {
                if (approvalCount > 0) {
                    syncViewModel.refreshSilently()
                }
            }

            MainShellScreen(
                session = state.session,
                syncViewModel = syncViewModel,
                doctorsViewModel = doctorsViewModel,
                addDoctorViewModel = addDoctorViewModel,
                visitViewModel = visitViewModel,
                prescriptionViewModel = prescriptionViewModel,
                managerViewModel = managerViewModel,
                onLogoutClick = {
                    scope.launch(Dispatchers.IO) {
                        app.database.clearAllTables()
                    }
                    authViewModel.logout()
                }
            )
        }
    }
}
