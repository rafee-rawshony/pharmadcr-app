package com.pharmadcr.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pharmadcr.app.data.repository.AuthRepository
import com.pharmadcr.app.data.repository.SyncRepository
import com.pharmadcr.app.ui.auth.AuthViewModel
import com.pharmadcr.app.ui.navigation.AppNavigation
import com.pharmadcr.app.ui.sync.SyncViewModel
import com.pharmadcr.app.ui.theme.PharmaDCRTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Reuse shared instances created in PharmaDcrApp
        val app = application as PharmaDcrApp
        val authRepository = AuthRepository(
            api = app.api,
            sessionManager = app.sessionManager
        )
        val syncRepository = SyncRepository(
            api = app.api,
            masterDataDao = app.database.masterDataDao(),
            pendingSyncDao = app.database.pendingSyncDao(),
            sessionManager = app.sessionManager
        )

        setContent {
            PharmaDCRTheme {
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(authRepository)
                )
                val syncViewModel: SyncViewModel = viewModel(
                    factory = SyncViewModel.Factory(syncRepository)
                )

                AppNavigation(
                    authViewModel = authViewModel,
                    syncViewModel = syncViewModel
                )
            }
        }
    }
}
