package com.pharmadcr.app.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pharmadcr.app.data.local.SessionManager
import com.pharmadcr.app.data.local.UserSession
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.MpoCallItemDto
import com.pharmadcr.app.ui.auth.AuthUiState
import com.pharmadcr.app.ui.components.ZoomableImageDialog
import com.pharmadcr.app.ui.doctors.CreateDoctorScreen
import com.pharmadcr.app.ui.doctors.CreateDoctorViewModel
import com.pharmadcr.app.ui.manager.ApprovalsScreen
import com.pharmadcr.app.ui.manager.ApprovalsViewModel
import com.pharmadcr.app.ui.visits.CallDoctorScreen
import com.pharmadcr.app.ui.visits.CallDoctorViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    PROFILE("Profile", Icons.Outlined.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShellScreen(
    session: UserSession,
    api: PharmaDcrApi,
    sessionManager: SessionManager,
    homeViewModel: HomeViewModel,
    authUiState: AuthUiState,
    onChangePassword: (current: String, new: String, confirm: String, onSuccess: (String) -> Unit) -> Unit,
    onClearAuthError: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val context = LocalContext.current
    val homeUiState by homeViewModel.uiState.collectAsState()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showCreateDoctor by rememberSaveable { mutableStateOf(false) }
    var showCallDoctor by rememberSaveable { mutableStateOf(false) }
    var showApprovals by rememberSaveable { mutableStateOf(false) }
    var createFlowSeed by rememberSaveable { mutableIntStateOf(0) }
    var callFlowSeed by rememberSaveable { mutableIntStateOf(0) }
    var approvalsFlowSeed by rememberSaveable { mutableIntStateOf(0) }

    var showChangePasswordDialog by rememberSaveable { mutableStateOf(false) }
    var previewPrescriptionUrl by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isAdminRole = session.role.trim().equals("ADMIN", ignoreCase = true)

    if (showCreateDoctor && !isAdminRole) {
        val createViewModel: CreateDoctorViewModel = viewModel(
            key = "create_doctor_$createFlowSeed",
            factory = CreateDoctorViewModel.Factory(
                api = api,
                sessionManager = sessionManager,
                appContext = context.applicationContext
            )
        )
        CreateDoctorScreen(
            viewModel = createViewModel,
            onBackClick = { showCreateDoctor = false },
            onDoctorSubmitted = { message ->
                showCreateDoctor = false
                homeViewModel.refreshPendingApprovalsCount()
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        )
        return
    }

    if (showCallDoctor && !isAdminRole) {
        val callViewModel: CallDoctorViewModel = viewModel(
            key = "call_doctor_$callFlowSeed",
            factory = CallDoctorViewModel.Factory(
                api = api,
                sessionManager = sessionManager,
                appContext = context.applicationContext
            )
        )
        CallDoctorScreen(
            viewModel = callViewModel,
            onBackClick = {
                showCallDoctor = false
                homeViewModel.loadTodayCalls()
            },
            onCallSubmitted = { message ->
                showCallDoctor = false
                homeViewModel.loadTodayCalls()
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        )
        return
    }

    // Role guard: only MANAGER and ADMIN roles can open the full-screen Pending Approvals flow.
    if (showApprovals && ApprovalsViewModel.isApproverRole(session.role)) {
        val approvalsViewModel: ApprovalsViewModel = viewModel(
            key = "approvals_$approvalsFlowSeed",
            factory = ApprovalsViewModel.Factory(
                api = api,
                userRole = session.role
            )
        )
        ApprovalsScreen(
            viewModel = approvalsViewModel,
            onBackClick = {
                showApprovals = false
                homeViewModel.refreshPendingApprovalsCount()
            },
            onApprovalsChanged = {
                homeViewModel.refreshPendingApprovalsCount()
            }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (currentTab == MainTab.HOME) "PharmaDCR" else "Profile",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (currentTab == MainTab.HOME) {
                        IconButton(
                            onClick = { homeViewModel.refreshAll() },
                            enabled = !homeUiState.isLoading
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainTab.HOME -> HomeTabContent(
                    session = session,
                    homeUiState = homeUiState,
                    onCreateDoctorClick = {
                        createFlowSeed += 1
                        showCreateDoctor = true
                    },
                    onCallDoctorClick = {
                        callFlowSeed += 1
                        showCallDoctor = true
                    },
                    onOpenApprovalsClick = {
                        approvalsFlowSeed += 1
                        showApprovals = true
                    },
                    onRetryCalls = { homeViewModel.loadTodayCalls() },
                    onPreviewPhoto = { url -> previewPrescriptionUrl = url }
                )

                MainTab.PROFILE -> ProfileTabContent(
                    session = session,
                    onChangePasswordClick = {
                        onClearAuthError()
                        showChangePasswordDialog = true
                    },
                    onLogoutClick = onLogoutClick
                )
            }
        }
    }

    previewPrescriptionUrl?.let { url ->
        ZoomableImageDialog(
            photoPath = null,
            title = "Prescription Photo",
            imageUrl = url,
            onDismiss = { previewPrescriptionUrl = null }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            uiState = authUiState,
            onClearError = onClearAuthError,
            onDismiss = {
                if (!authUiState.isLoading) {
                    onClearAuthError()
                    showChangePasswordDialog = false
                }
            },
            onSubmit = { current, newPwd, confirm ->
                onChangePassword(current, newPwd, confirm) { msg ->
                    showChangePasswordDialog = false
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            }
        )
    }
}

@Composable
private fun HomeTabContent(
    session: UserSession,
    homeUiState: HomeUiState,
    onCreateDoctorClick: () -> Unit,
    onCallDoctorClick: () -> Unit,
    onOpenApprovalsClick: () -> Unit,
    onRetryCalls: () -> Unit,
    onPreviewPhoto: (String) -> Unit
) {
    // Role-based Home layout: MPO shows actions + Today's Calls; MANAGER adds Pending Approvals above actions;
    // ADMIN shows only Basic Info + Pending Approvals (hiding Create/Call Doctor and Today's Calls).
    val isAdmin = session.role.trim().equals("ADMIN", ignoreCase = true)
    val isApprover = ApprovalsViewModel.isApproverRole(session.role)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Compact Role-Based Basic Info Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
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
                        text = session.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = session.sapEmployeeCode.ifBlank { session.username },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                val metaItems = listOfNotNull(
                    if (isApprover && session.role.isNotBlank()) "Role: ${session.role.trim().uppercase()}" else null,
                    session.territoryName.takeIf { it.isNotBlank() }?.let { "Territory: $it" },
                    session.managerName.takeIf { it.isNotBlank() }?.let { "Manager: $it" }
                )
                if (metaItems.isNotEmpty()) {
                    Text(
                        text = metaItems.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Prominent Pending Approvals entry for MANAGER (above actions) and ADMIN (primary Home section).
        if (isApprover) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenApprovalsClick)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.FactCheck,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Pending Approvals",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Review doctor & chamber proposals",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (homeUiState.pendingApprovalsCount > 0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Text(
                                text = "${homeUiState.pendingApprovalsCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (homeUiState.pendingApprovalsCount > 0) {
                                    MaterialTheme.colorScheme.onError
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Open Pending Approvals",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            if (homeUiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            homeUiState.errorMessage?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetryCalls) {
                            Text("Retry")
                        }
                    }
                }
            }
        } else {
            // Primary Actions: Create a Doctor & Call a Doctor (MPO and MANAGER only)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onCreateDoctorClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create a Doctor", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                FilledTonalButton(
                    onClick = onCallDoctorClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call a Doctor", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Today's Calls Header + Count Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Calls",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${homeUiState.calls.size} Calls",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (homeUiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            homeUiState.errorMessage?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetryCalls) {
                            Text("Retry")
                        }
                    }
                }
            }

            if (!homeUiState.isLoading && homeUiState.calls.isEmpty() && homeUiState.errorMessage == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Text(
                        text = "No calls logged today yet. Tap \"Call a Doctor\" to submit your first visit.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                homeUiState.calls.forEach { call ->
                    TodayCallCard(
                        call = call,
                        onPreviewPhoto = onPreviewPhoto
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun TodayCallCard(
    call: MpoCallItemDto,
    onPreviewPhoto: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = call.doctorName?.takeIf { it.isNotBlank() } ?: "Doctor",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val rxCount = call.effectiveRxCount
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (rxCount > 0) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = "Rx: $rxCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (rxCount > 0) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    call.visitShift?.takeIf { it.isNotBlank() }?.let { shift ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = shift,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            call.chamberName?.takeIf { it.isNotBlank() }?.let { chamber ->
                Text(
                    text = chamber,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val workWithList = call.workWith.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
            if (workWithList.isNotEmpty()) {
                Text(
                    text = "Work with: ${workWithList.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val timeAndGps = listOfNotNull(
                call.visitTime?.takeIf { it.isNotBlank() } ?: call.visitDate?.takeIf { it.isNotBlank() },
                call.gpsAccuracyMeters?.let { "GPS ±${it.roundToInt()}m" },
                call.distanceMeters?.let { "${it.roundToInt()}m away" }
            ).joinToString(" • ")

            if (timeAndGps.isNotBlank()) {
                Text(
                    text = timeAndGps,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            call.prescriptionPhotoUrl?.takeIf { it.isNotBlank() }?.let { photoUrl ->
                TextButton(
                    onClick = { onPreviewPhoto(photoUrl) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Outlined.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Prescription")
                }
            }
        }
    }
}

@Composable
private fun ProfileTabContent(
    session: UserSession,
    onChangePasswordClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = session.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${session.sapEmployeeCode.ifBlank { session.username }} • ${session.role}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider()

                ProfileRow("Employee Code", session.sapEmployeeCode.ifBlank { session.username })
                if (session.mobile.isNotBlank()) {
                    ProfileRow("Phone", session.mobile)
                }
                if (session.territoryName.isNotBlank()) {
                    ProfileRow("Territory", session.territoryName)
                }
                if (session.managerName.isNotBlank()) {
                    ProfileRow("Reporting Manager", session.managerName)
                }
                ProfileRow("Role", session.role)
            }
        }

        OutlinedButton(
            onClick = onChangePasswordClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Outlined.LockReset, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Change Password")
        }

        Button(
            onClick = onLogoutClick,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Logout")
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    uiState: AuthUiState,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (current: String, newPwd: String, confirm: String) -> Unit
) {
    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPasswords by rememberSaveable { mutableStateOf(false) }

    val transformation = if (showPasswords) {
        VisualTransformation.None
    } else {
        PasswordVisualTransformation()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Change Password",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        if (uiState.errorMessage != null) onClearError()
                    },
                    label = { Text("Current Password") },
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    visualTransformation = transformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPasswords = !showPasswords }) {
                            Icon(
                                imageVector = if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        if (uiState.errorMessage != null) onClearError()
                    },
                    label = { Text("New Password (min 6 chars)") },
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    visualTransformation = transformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        if (uiState.errorMessage != null) onClearError()
                    },
                    label = { Text("Confirm New Password") },
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    visualTransformation = transformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!uiState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = uiState.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(currentPassword, newPassword, confirmPassword) },
                enabled = !uiState.isLoading
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Update")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !uiState.isLoading) {
                Text("Cancel")
            }
        }
    )
}
