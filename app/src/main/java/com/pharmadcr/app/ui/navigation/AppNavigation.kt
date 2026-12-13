package com.pharmadcr.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pharmadcr.app.data.local.UserSession
import com.pharmadcr.app.ui.auth.AuthViewModel
import com.pharmadcr.app.ui.auth.ChangePasswordScreen
import com.pharmadcr.app.ui.auth.LoginScreen
import com.pharmadcr.app.ui.auth.SessionState
import com.pharmadcr.app.ui.sync.OfflineSummary
import com.pharmadcr.app.ui.sync.SyncUiState
import com.pharmadcr.app.ui.sync.SyncViewModel

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel,
    syncViewModel: SyncViewModel
) {
    val sessionState by authViewModel.sessionState.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()
    val syncUiState by syncViewModel.uiState.collectAsState()
    val offlineSummary by syncViewModel.offlineSummary.collectAsState()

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
            // Pull fresh master data once when user enters the home screen
            LaunchedEffect(state.session.mpoId) {
                syncViewModel.syncMasterData()
            }

            SyncHomeDashboard(
                session = state.session,
                summary = offlineSummary,
                syncUiState = syncUiState,
                onSyncClick = syncViewModel::syncMasterData,
                onLogoutClick = authViewModel::logout
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SyncHomeDashboard(
    session: UserSession,
    summary: OfflineSummary,
    syncUiState: SyncUiState,
    onSyncClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PharmaDCR",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${session.fullName} (${session.role})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onLogoutClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = "Sign Out"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Territory & Sync status card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = session.territoryName.ifBlank { session.username },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        AssistChip(
                            onClick = {},
                            label = { Text(session.role) }
                        )
                    }

                    Text(
                        text = "Last Sync: ${summary.lastSyncedAt ?: "Not synced yet"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!syncUiState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = syncUiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (!syncUiState.statusMessage.isNullOrBlank()) {
                        Text(
                            text = syncUiState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = onSyncClick,
                        enabled = !syncUiState.isSyncing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (syncUiState.isSyncing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Syncing Master Data...")
                        } else {
                            Icon(Icons.Outlined.Sync, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Master Data Now")
                        }
                    }
                }
            }

            Text(
                text = "Offline Cached Data (Room DB)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            // 2-column summary grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryStatCard("Doctors", summary.doctorCount, Modifier.weight(1f))
                SummaryStatCard("Products", summary.productCount, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryStatCard("Sample Stocks", summary.sampleStockCount, Modifier.weight(1f))
                SummaryStatCard("Gift Items", summary.giftItemCount, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryStatCard("Tour Plans", summary.tourPlanCount, Modifier.weight(1f))
                SummaryStatCard("Doctor Tasks", summary.taskCount, Modifier.weight(1f))
            }

            // Pending offline uploads card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Pending Offline Uploads",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "${summary.pendingUploadCount}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
