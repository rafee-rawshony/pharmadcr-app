package com.pharmadcr.app.ui.main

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pharmadcr.app.data.local.UserSession
import com.pharmadcr.app.data.local.db.DoctorEntity
import com.pharmadcr.app.data.local.db.TourPlanEntity
import com.pharmadcr.app.data.remote.dto.MpoActivityDto
import com.pharmadcr.app.ui.camera.InAppCameraScreen
import com.pharmadcr.app.ui.doctors.AddDoctorScreen
import com.pharmadcr.app.ui.doctors.AddDoctorViewModel
import com.pharmadcr.app.ui.doctors.DoctorsScreen
import com.pharmadcr.app.ui.doctors.DoctorsViewModel
import com.pharmadcr.app.ui.manager.ActivityLogsScreen
import com.pharmadcr.app.ui.manager.AssignTourPlanScreen
import com.pharmadcr.app.ui.manager.ManagerApprovalsTabContent
import com.pharmadcr.app.ui.manager.ManagerUiState
import com.pharmadcr.app.ui.manager.ManagerViewModel
import com.pharmadcr.app.ui.manager.MpoChamberProgressSheet
import com.pharmadcr.app.ui.prescriptions.DraftPrescriptionsScreen
import com.pharmadcr.app.ui.prescriptions.PrescriptionViewModel
import com.pharmadcr.app.ui.stock.StockInventoryScreen
import com.pharmadcr.app.ui.sync.DashboardSummary
import com.pharmadcr.app.ui.sync.SyncViewModel
import com.pharmadcr.app.ui.tasks.DoctorTasksScreen
import com.pharmadcr.app.ui.visits.DoctorCallScreen
import com.pharmadcr.app.ui.visits.VisitViewModel
import com.pharmadcr.app.ui.visits.VisitsScreen
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    APPROVALS("Approvals", Icons.Outlined.HowToReg),
    DOCTORS("Doctors", Icons.Outlined.LocalHospital),
    VISITS("Visits", Icons.AutoMirrored.Outlined.FactCheck),
    PROFILE("Profile", Icons.Outlined.Person)
}

private data class ActiveCallTarget(
    val doctor: DoctorEntity,
    val planId: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShellScreen(
    session: UserSession,
    syncViewModel: SyncViewModel,
    doctorsViewModel: DoctorsViewModel,
    addDoctorViewModel: AddDoctorViewModel,
    visitViewModel: VisitViewModel,
    prescriptionViewModel: PrescriptionViewModel,
    managerViewModel: ManagerViewModel? = null,
    onLogoutClick: () -> Unit
) {
    val isManagerOrAdmin = session.role.equals("MANAGER", ignoreCase = true) ||
        session.role.equals("ADMIN", ignoreCase = true)
    val isAdmin = session.role.equals("ADMIN", ignoreCase = true)

    val visibleTabs = remember(isManagerOrAdmin) {
        if (isManagerOrAdmin) {
            listOf(MainTab.HOME, MainTab.APPROVALS, MainTab.DOCTORS, MainTab.VISITS, MainTab.PROFILE)
        } else {
            listOf(MainTab.HOME, MainTab.DOCTORS, MainTab.VISITS, MainTab.PROFILE)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var activeCall by remember { mutableStateOf<ActiveCallTarget?>(null) }
    var showAddDoctor by rememberSaveable { mutableStateOf(false) }
    var preselectedTaskId by rememberSaveable { mutableStateOf<Int?>(null) }

    // Doctor Tasks & Stock Inventory overlay states
    var showDoctorTasks by rememberSaveable { mutableStateOf(false) }
    var showStockInventory by rememberSaveable { mutableStateOf(false) }
    var stockInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var showAssignTourPlan by rememberSaveable { mutableStateOf(false) }
    var showActivityLogs by rememberSaveable { mutableStateOf(false) }

    // Batch prescription camera & draft tagging states
    var showBatchCamera by rememberSaveable { mutableStateOf(false) }
    var showDraftPrescriptions by rememberSaveable { mutableStateOf(false) }
    var postCallDoctorPrompt by remember { mutableStateOf<DoctorEntity?>(null) }

    val summary by syncViewModel.dashboardSummary.collectAsState()
    val tourPlans by syncViewModel.tourPlans.collectAsState()
    val allDoctors by visitViewModel.doctors.collectAsState()
    val allProducts by visitViewModel.products.collectAsState()
    val sampleStocks by visitViewModel.sampleStocks.collectAsState()
    val giftItems by visitViewModel.giftItems.collectAsState()
    val allTasks by addDoctorViewModel.allTasks.collectAsState()
    val calledDoctorIdsToday by visitViewModel.calledDoctorIdsToday.collectAsState()
    val draftPrescriptions by prescriptionViewModel.draftPrescriptions.collectAsState()
    val draftCountByDoctorId by prescriptionViewModel.draftCountByDoctorId.collectAsState()
    val unassignedDraftCount by prescriptionViewModel.unassignedDraftCount.collectAsState()
    val capturedInSessionCount by prescriptionViewModel.capturedInSessionCount.collectAsState()
    val managerUiState = managerViewModel?.uiState?.collectAsState()?.value
    val mpoChambersState = managerViewModel?.mpoChambersState?.collectAsState()?.value

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun openBatchPrescriptionCamera(doctor: DoctorEntity?) {
        prescriptionViewModel.startCaptureSession(doctor)
        showBatchCamera = true
    }

    fun openDraftPrescriptions(doctor: DoctorEntity?) {
        prescriptionViewModel.setDraftDoctorFilter(doctor)
        showDraftPrescriptions = true
    }

    // 1. Multi-shot In-App Camera for Prescriptions
    if (showBatchCamera) {
        InAppCameraScreen(
            title = "Capture Prescription",
            hintText = "Capture one or multiple prescriptions, then tap Done",
            capturedCount = capturedInSessionCount,
            onPhotoCaptured = { path ->
                prescriptionViewModel.onPhotoCapturedInSession(path)
            },
            onDoneClick = {
                showBatchCamera = false
                showDraftPrescriptions = true
            },
            onCloseClick = {
                showBatchCamera = false
                if (capturedInSessionCount > 0) {
                    showDraftPrescriptions = true
                }
            }
        )
        return
    }

    // 2. Draft Prescriptions List & Zoom + Medicine Search Tagging Screen
    if (showDraftPrescriptions) {
        DraftPrescriptionsScreen(
            prescriptionViewModel = prescriptionViewModel,
            onCaptureMoreClick = {
                val activeFilter = prescriptionViewModel.doctorFilter.value
                showDraftPrescriptions = false
                openBatchPrescriptionCamera(activeFilter)
            },
            onBackClick = {
                prescriptionViewModel.setDraftDoctorFilter(null)
                showDraftPrescriptions = false
            },
            onDraftSubmitted = { message ->
                scope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            }
        )
        return
    }

    // 3. Add New Doctor Screen
    if (showAddDoctor) {
        AddDoctorScreen(
            addDoctorViewModel = addDoctorViewModel,
            preselectedTaskId = preselectedTaskId,
            onBackClick = {
                showAddDoctor = false
                preselectedTaskId = null
            },
            onDoctorSubmitted = { message ->
                showAddDoctor = false
                preselectedTaskId = null
                managerViewModel?.loadDashboard()
                scope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            }
        )
        return
    }

    // 4. Doctor Discovery Tasks Screen
    if (showDoctorTasks) {
        DoctorTasksScreen(
            tasks = allTasks,
            onStartTaskClick = { taskId ->
                showDoctorTasks = false
                preselectedTaskId = taskId
                showAddDoctor = true
            },
            onBackClick = { showDoctorTasks = false }
        )
        return
    }

    // 5. Sample & Gift Stock Inventory Screen
    if (showStockInventory) {
        StockInventoryScreen(
            initialTab = stockInitialTab,
            products = allProducts,
            sampleStocks = sampleStocks,
            giftItems = giftItems,
            onBackClick = { showStockInventory = false }
        )
        return
    }

    // 6. Assign Tour Plan Screen (Manager & Admin)
    if (showAssignTourPlan && managerViewModel != null) {
        AssignTourPlanScreen(
            managerViewModel = managerViewModel,
            doctors = allDoctors,
            onBackClick = { showAssignTourPlan = false },
            onAssigned = { message ->
                showAssignTourPlan = false
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        )
        return
    }

    // 7. Activity Logs Screen (ADMIN only)
    if (showActivityLogs && isAdmin && managerViewModel != null) {
        ActivityLogsScreen(
            managerViewModel = managerViewModel,
            onBackClick = { showActivityLogs = false }
        )
        return
    }

    // 8. MPO Chamber Progress Bottom Sheet (Manager & Admin)
    if (mpoChambersState?.mpo != null && managerViewModel != null) {
        MpoChamberProgressSheet(
            state = mpoChambersState,
            onDismiss = { managerViewModel.closeMpoChamberProgress() }
        )
    }

    // 9. GPS-Verified Doctor Call Screen (Available for MPO, Manager, and Admin)
    val target = activeCall
    if (target != null) {
        DoctorCallScreen(
            doctor = target.doctor,
            planId = target.planId,
            visitViewModel = visitViewModel,
            onBackClick = { activeCall = null },
            onCallCompleted = {
                val completedDoctor = target.doctor
                activeCall = null
                currentTab = MainTab.VISITS
                postCallDoctorPrompt = completedDoctor
                scope.launch {
                    snackbarHostState.showSnackbar("Doctor call saved for ${completedDoctor.fullName}")
                }
            }
        )
        return
    }

    val promptDoctor = postCallDoctorPrompt
    if (promptDoctor != null) {
        AlertDialog(
            onDismissRequest = { postCallDoctorPrompt = null },
            title = { Text("Capture Prescriptions?") },
            text = {
                Text(
                    "Do you want to capture prescriptions for ${promptDoctor.fullName} now? " +
                        "You can take multiple photos and tag medicines later."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        postCallDoctorPrompt = null
                        openBatchPrescriptionCamera(promptDoctor)
                    }
                ) {
                    Text("Capture Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { postCallDoctorPrompt = null }) {
                    Text("Later")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val titleText = when {
                        currentTab == MainTab.HOME && isManagerOrAdmin -> "PharmaDCR Manager"
                        currentTab == MainTab.HOME -> "PharmaDCR"
                        currentTab == MainTab.APPROVALS ->
                            "Approvals (${managerUiState?.pendingDoctors?.size ?: 0})"
                        else -> currentTab.label
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (isManagerOrAdmin && managerViewModel != null && currentTab != MainTab.PROFILE) {
                        if (isAdmin) {
                            IconButton(onClick = { showActivityLogs = true }) {
                                Icon(Icons.Outlined.History, contentDescription = "Activity Logs")
                            }
                        }
                        IconButton(
                            onClick = { managerViewModel.loadDashboard() },
                            enabled = managerUiState?.isLoading != true
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Manager Data")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                visibleTabs.forEach { tab ->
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
                .imePadding()
        ) {
            when (currentTab) {
                MainTab.HOME -> HomeTabContent(
                    session = session,
                    isManagerOrAdmin = isManagerOrAdmin,
                    managerViewModel = managerViewModel,
                    managerUiState = managerUiState,
                    summary = summary,
                    tourPlans = tourPlans,
                    calledDoctorIdsToday = calledDoctorIdsToday,
                    draftPrescriptionCount = draftPrescriptions.size,
                    draftCountByDoctorId = draftCountByDoctorId,
                    onCapturePrescriptionClick = { openBatchPrescriptionCamera(null) },
                    onOpenDraftPrescriptionsClick = { openDraftPrescriptions(null) },
                    onOpenAssignTourPlanClick = { showAssignTourPlan = true },
                    onOpenApprovalsClick = { currentTab = MainTab.APPROVALS },
                    onOpenDoctorsClick = { currentTab = MainTab.DOCTORS },
                    onOpenSampleStocksClick = {
                        stockInitialTab = 0
                        showStockInventory = true
                    },
                    onOpenGiftItemsClick = {
                        stockInitialTab = 1
                        showStockInventory = true
                    },
                    onOpenTasksClick = { showDoctorTasks = true },
                    onTourPlanClick = { plan ->
                        val matchedDoctor = allDoctors.find { it.doctorId == plan.doctorId }
                            ?: DoctorEntity(
                                doctorId = plan.doctorId,
                                fullName = plan.doctorName ?: "Doctor #${plan.doctorId}"
                            )
                        val isCalled = plan.status.equals("COMPLETED", ignoreCase = true) || plan.status.equals("VISITED", ignoreCase = true) ||
                            calledDoctorIdsToday.contains(plan.doctorId)
                        val pendingDraftsForDoc = draftCountByDoctorId[plan.doctorId] ?: 0

                        if (isCalled && pendingDraftsForDoc > 0) {
                            openDraftPrescriptions(matchedDoctor)
                        } else if (isCalled) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Doctor Call already completed in the current Call Plan.")
                            }
                        } else {
                            activeCall = ActiveCallTarget(doctor = matchedDoctor, planId = plan.planId)
                        }
                    },
                    onOpenMpoChamberProgress = { mpo ->
                        managerViewModel?.openMpoChamberProgress(mpo)
                    }
                )

                MainTab.APPROVALS -> ManagerApprovalsTabContent(
                    uiState = managerUiState ?: ManagerUiState(),
                    onApproveClick = { doctor ->
                        managerViewModel?.approveDoctor(doctor) { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    },
                    onRejectClick = { doctor, reason ->
                        managerViewModel?.rejectDoctor(doctor, reason) { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    }
                )

                MainTab.DOCTORS -> DoctorsScreen(
                    doctorsViewModel = doctorsViewModel,
                    calledDoctorIdsToday = calledDoctorIdsToday,
                    draftCountByDoctorId = draftCountByDoctorId,
                    unassignedDraftCount = unassignedDraftCount,
                    onStartVisitClick = { doctor ->
                        val matchingPlanId = tourPlans
                            .firstOrNull { it.doctorId == doctor.doctorId && !it.status.equals("COMPLETED", true) }
                            ?.planId
                        activeCall = ActiveCallTarget(doctor = doctor, planId = matchingPlanId)
                    },
                    onOpenDraftPrescriptionsClick = { doctor ->
                        val hasDoctorSpecificDrafts = (draftCountByDoctorId[doctor.doctorId] ?: 0) > 0
                        if (hasDoctorSpecificDrafts) {
                            openDraftPrescriptions(doctor)
                        } else {
                            prescriptionViewModel.setDraftDoctorFilter(null)
                            prescriptionViewModel.rememberDoctorForUnassignedDrafts(doctor)
                            showDraftPrescriptions = true
                        }
                    },
                    onCapturePrescriptionClick = { doctor ->
                        openBatchPrescriptionCamera(doctor)
                    },
                    onAddDoctorClick = {
                        preselectedTaskId = null
                        showAddDoctor = true
                    }
                )

                MainTab.VISITS -> VisitsScreen(
                    visitViewModel = visitViewModel,
                    prescriptionViewModel = prescriptionViewModel,
                    onOpenDraftsClick = { openDraftPrescriptions(null) }
                )

                MainTab.PROFILE -> ProfileTabContent(
                    session = session,
                    onLogoutClick = onLogoutClick
                )
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    session: UserSession,
    isManagerOrAdmin: Boolean,
    managerViewModel: ManagerViewModel?,
    managerUiState: ManagerUiState?,
    summary: DashboardSummary,
    tourPlans: List<TourPlanEntity>,
    calledDoctorIdsToday: Set<Int>,
    draftPrescriptionCount: Int,
    draftCountByDoctorId: Map<Int, Int>,
    onCapturePrescriptionClick: () -> Unit,
    onOpenDraftPrescriptionsClick: () -> Unit,
    onOpenAssignTourPlanClick: () -> Unit,
    onOpenApprovalsClick: () -> Unit,
    onOpenDoctorsClick: () -> Unit,
    onOpenSampleStocksClick: () -> Unit,
    onOpenGiftItemsClick: () -> Unit,
    onOpenTasksClick: () -> Unit,
    onTourPlanClick: (TourPlanEntity) -> Unit,
    onOpenMpoChamberProgress: (MpoActivityDto) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Text(
                        text = session.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = session.areaName.ifBlank {
                        session.territoryName.ifBlank { session.username }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AssistChip(
                    onClick = {},
                    label = { Text(session.role) }
                )
            }
        }

        // Manager-specific Pending Doctor Approvals banner
        val pendingApprovalCount = managerUiState?.pendingDoctors?.size ?: 0
        if (isManagerOrAdmin && pendingApprovalCount > 0) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenApprovalsClick)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HowToReg,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Pending Doctor Approvals ($pendingApprovalCount)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap to verify BMDC, GPS & nameplate photo",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isManagerOrAdmin && managerViewModel != null) {
            OutlinedButton(
                onClick = onOpenAssignTourPlanClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Assign Call Plan to MPO")
            }
        }

        OutlinedButton(
            onClick = onCapturePrescriptionClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Capture Prescription")
        }

        if (draftPrescriptionCount > 0) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDraftPrescriptionsClick)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Draft Prescriptions ($draftPrescriptionCount)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap to zoom, assign doctor & tag medicines",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isManagerOrAdmin && managerUiState != null) {
            Text(
                text = "Team Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = "Pending Doctors",
                    count = pendingApprovalCount,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onOpenApprovalsClick
                )
                StatCard(
                    label = "Team MPOs",
                    count = managerUiState.summary.totalMpos,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            if (managerUiState.teamActivity.isNotEmpty() && managerViewModel != null) {
                Text(
                    text = "MPO Chamber Progress (Tap to Inspect)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                managerUiState.teamActivity.forEach { mpo ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMpoChamberProgress(mpo) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = mpo.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = listOfNotNull(
                                    mpo.territoryName?.takeIf { it.isNotBlank() },
                                    "${mpo.visitCount} Calls • ${mpo.prescriptionCount} Rx"
                                ).joinToString(" • ")
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            AssistChip(
                                onClick = { onOpenMpoChamberProgress(mpo) },
                                label = {
                                    Text("${mpo.effectiveCompletedCalls}/${mpo.effectiveAssignedCalls} Calls Done")
                                }
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "My Field Overview",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard("Doctors", summary.doctorCount, Modifier.weight(1f).fillMaxHeight(), onClick = onOpenDoctorsClick)
            StatCard("Physician Samples", summary.productCount, Modifier.weight(1f).fillMaxHeight(), onClick = onOpenSampleStocksClick)
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard("Physician Samples", summary.sampleStockCount, Modifier.weight(1f).fillMaxHeight(), onClick = onOpenSampleStocksClick)
            StatCard("Promotional Gifts", summary.giftItemCount, Modifier.weight(1f).fillMaxHeight(), onClick = onOpenGiftItemsClick)
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard("Call Plans", summary.tourPlanCount, Modifier.weight(1f).fillMaxHeight())
            StatCard("Tasks", summary.taskCount, Modifier.weight(1f).fillMaxHeight(), onClick = onOpenTasksClick)
        }

        Text(
            text = "Active Call Plan",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        if (tourPlans.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No scheduled doctor calls in the active Call Plan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            tourPlans.forEach { plan ->
                val isCompleted = plan.status.equals("COMPLETED", ignoreCase = true) || plan.status.equals("VISITED", ignoreCase = true) ||
                    calledDoctorIdsToday.contains(plan.doctorId)
                val pendingDrafts = draftCountByDoctorId[plan.doctorId] ?: 0
                val isActionable = !isCompleted || pendingDrafts > 0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = isActionable) { onTourPlanClick(plan) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = plan.doctorName ?: "Doctor #${plan.doctorId}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = when {
                                isCompleted && pendingDrafts > 0 -> "$pendingDrafts draft Rx pending — tap to submit"
                                isCompleted -> "Called"
                                else -> "Tap to start GPS chamber call"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCompleted && pendingDrafts > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AssistChip(
                            onClick = {},
                            label = {
                                val badge = when {
                                    isCompleted && pendingDrafts > 0 -> "$pendingDrafts Draft Rx"
                                    isCompleted -> "COMPLETED"
                                    else -> plan.status
                                }
                                Text(badge)
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun StatCard(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    ) {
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileTabContent(
    session: UserSession,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = session.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${session.username} • ${session.role}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                HorizontalDivider()

                if (session.territoryName.isNotBlank()) {
                    ProfileRow("Territory", session.territoryName)
                }
                if (session.areaName.isNotBlank()) {
                    ProfileRow("Area", session.areaName)
                }
                if (session.managerName.isNotBlank()) {
                    ProfileRow("Reporting Manager", session.managerName)
                }
            }
        }

        Button(
            onClick = onLogoutClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
            Text("Sign Out")
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
