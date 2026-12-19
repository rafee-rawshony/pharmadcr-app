package com.pharmadcr.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pharmadcr.app.PharmaDcrApp
import com.pharmadcr.app.ui.auth.AuthViewModel
import com.pharmadcr.app.ui.auth.ChangePasswordScreen
import com.pharmadcr.app.ui.auth.LoginScreen
import com.pharmadcr.app.ui.auth.SessionState
import com.pharmadcr.app.ui.main.HomeViewModel
import com.pharmadcr.app.ui.main.MainShellScreen

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel
) {
    val sessionState by authViewModel.sessionState.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()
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
                onSubmitClick = { current, newPwd, confirm ->
                    authViewModel.changePassword(current, newPwd, confirm)
                },
                onLogoutClick = {
                    authViewModel.logout()
                },
                onClearError = authViewModel::clearError
            )
        }

        is SessionState.Authenticated -> {
            val homeViewModel: HomeViewModel = viewModel(
                key = "home_${state.session.mpoId}_${state.session.role}",
                factory = HomeViewModel.Factory(
                    api = app.api,
                    userRole = state.session.role
                )
            )

            MainShellScreen(
                session = state.session,
                api = app.api,
                sessionManager = app.sessionManager,
                homeViewModel = homeViewModel,
                authUiState = authUiState,
                onChangePassword = authViewModel::changePassword,
                onClearAuthError = authViewModel::clearError,
                onLogoutClick = {
                    authViewModel.logout()
                }
            )
        }
    }
}
