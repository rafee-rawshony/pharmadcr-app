package com.pharmadcr.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pharmadcr.app.data.repository.AuthRepository
import com.pharmadcr.app.ui.auth.AuthViewModel
import com.pharmadcr.app.ui.navigation.AppNavigation
import com.pharmadcr.app.ui.theme.PharmaDCRTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Reuse the single API client and SessionManager created in PharmaDcrApp
        val app = application as PharmaDcrApp
        val authRepository = AuthRepository(
            api = app.api,
            sessionManager = app.sessionManager
        )

        setContent {
            PharmaDCRTheme {
                // Keep auth state alive across screen rotations
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(authRepository)
                )

                // Decides whether to show Login, Change Password, or Home screen
                AppNavigation(authViewModel = authViewModel)
            }
        }
    }
}
