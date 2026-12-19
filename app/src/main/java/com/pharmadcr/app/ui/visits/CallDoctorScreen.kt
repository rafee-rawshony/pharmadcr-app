package com.pharmadcr.app.ui.visits

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.pharmadcr.app.data.remote.dto.DoctorChamberDto
import com.pharmadcr.app.data.remote.dto.DoctorSearchItemDto
import com.pharmadcr.app.data.remote.dto.MpoCallItemDto
import com.pharmadcr.app.ui.camera.InAppCameraScreen
import com.pharmadcr.app.ui.components.SearchableMultiSelectDialog
import com.pharmadcr.app.ui.components.SearchableSingleSelectDialog
import com.pharmadcr.app.ui.components.ZoomableImageDialog
import com.pharmadcr.app.ui.doctors.CreateDoctorDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface CallPicker {
    data class CallTargetBrand(val index: Int) : CallPicker
    data object PromotionalItem : CallPicker
    data object NewChamberTerritory : CallPicker
    data object NewChamberDays : CallPicker
    data class NewChamberTargetBrand(val index: Int) : CallPicker
    data class CallPhotoMedicineTag(val photoId: String) : CallPicker
    data class RxPhotoMedicineTag(val photoId: String) : CallPicker
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallDoctorScreen(
    viewModel: CallDoctorViewModel,
    onBackClick: () -> Unit,
    onCallSubmitted: (String) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Hoist scroll states so camera overlays never unmount the form or reset scroll position.
    val callScrollState = rememberScrollState()
    val rxScrollState = rememberScrollState()

    var activePicker by remember { mutableStateOf<CallPicker?>(null) }
    var activeCameraTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var zoomPreviewPath by remember { mutableStateOf<Pair<String, String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.refreshGpsLocation()
        } else {
            viewModel.setGpsPermissionDenied()
        }
    }

    fun requestGpsCapture() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            viewModel.refreshGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        requestGpsCapture()
    }

    LaunchedEffect(uiState.submitSuccessMessage) {
        val msg = uiState.submitSuccessMessage
        if (!msg.isNullOrBlank()) {
            onCallSubmitted(msg)
        }
    }

    LaunchedEffect(uiState.rxSubmitSuccessMessage) {
        val msg = uiState.rxSubmitSuccessMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun handleExit() {
        viewModel.clearAllCapturedPhotos()
        onBackClick()
    }

    BackHandler(
        enabled = activeCameraTarget == null &&
            !uiState.isSubmitting &&
            !uiState.isSubmittingRx &&
            !uiState.showCreateChamberModal
    ) {
        handleExit()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Call a Doctor",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { handleExit() },
                            enabled = !uiState.isSubmitting && !uiState.isSubmittingRx
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                // Compact 2-segment mode bar directly below the TopAppBar
                CompactModeSwitcher(
                    selectedMode = uiState.selectedMode,
                    onModeSelected = viewModel::onModeSelected,
                    enabled = !uiState.isSubmitting && !uiState.isSubmittingRx,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )

                if (uiState.isLoadingReference) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                uiState.referenceError?.let { error ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::loadMasterReference) {
                                Text("Retry")
                            }
                        }
                    }
                }

                when (uiState.selectedMode) {
                    CallScreenMode.DOCTOR_CALL -> DoctorCallTabContent(
                        uiState = uiState,
                        scrollState = callScrollState,
                        onOpenDoctorSearch = viewModel::openDoctorSearchDialog,
                        onSelectChamber = viewModel::selectChamber,
                        onOpenCreateChamber = viewModel::openCreateChamberModal,
                        onVisitShiftSelected = viewModel::onVisitShiftSelected,
                        onToggleWorkWith = viewModel::toggleWorkWith,
                        onToggleChamberBrandChip = viewModel::toggleChamberBrandChip,
                        onOpenCallBrandPicker = { idx -> activePicker = CallPicker.CallTargetBrand(idx) },
                        onAddMoreCallBrand = viewModel::addMoreBrandSlot,
                        onRemoveLastExtraCallBrand = viewModel::removeLastExtraBrandSlot,
                        onOpenPromoPicker = { activePicker = CallPicker.PromotionalItem },
                        onUpdatePromoQty = viewModel::updatePromotionalItemQty,
                        onRefreshGps = { requestGpsCapture() },
                        onTakePrescriptionPhoto = { activeCameraTarget = "PRESCRIPTION" },
                        onPreviewPhoto = { path -> zoomPreviewPath = "Prescription Preview" to path },
                        onDeletePrescriptionPhoto = viewModel::deletePrescriptionPhoto,
                        onAddMedicineToPhoto = { photoId ->
                            activePicker = CallPicker.CallPhotoMedicineTag(photoId)
                        },
                        onRemoveMedicineFromPhoto = viewModel::removeMedicineFromCallPhoto,
                        onCancel = { handleExit() },
                        onSubmit = viewModel::submitCall
                    )

                    CallScreenMode.CAPTURE_RX -> CaptureRxTabContent(
                        uiState = uiState,
                        scrollState = rxScrollState,
                        onOpenTodayCallPicker = viewModel::openTodayCallPickerDialog,
                        onRefreshTodayCalls = viewModel::loadTodayCalls,
                        onTakeRxPhoto = { activeCameraTarget = "RX_CAPTURE" },
                        onOpenLocalVault = viewModel::openRxVaultDialog,
                        onPreviewPhoto = { path -> zoomPreviewPath = "Prescription Preview" to path },
                        onDeleteRxPhoto = viewModel::deleteRxPhoto,
                        onAddMedicineToPhoto = { photoId ->
                            activePicker = CallPicker.RxPhotoMedicineTag(photoId)
                        },
                        onRemoveMedicineFromPhoto = viewModel::removeMedicineFromRxPhoto,
                        onNotesChange = viewModel::onRxNotesChange,
                        onDismissSuccess = viewModel::dismissRxSuccessMessage,
                        onSubmitRx = viewModel::submitRx
                    )
                }
            }
        }

        // --- Approved Doctor Search Dialog (Doctor Call Tab) ---
        if (uiState.showDoctorSearchDialog) {
            ApprovedDoctorSearchDialog(
                query = uiState.searchQuery,
                onQueryChange = viewModel::searchDoctors,
                isLoading = uiState.isSearchingDoctors,
                errorMessage = uiState.doctorSearchError,
                results = uiState.searchResults,
                onSelectDoctor = viewModel::selectDoctor,
                onDismiss = viewModel::closeDoctorSearchDialog
            )
        }

        // --- Today's Called Doctor Picker Dialog (Capture Rx Tab) ---
        if (uiState.showTodayCallPickerDialog) {
            TodayCalledDoctorPickerDialog(
                query = uiState.todayCallSearchQuery,
                onQueryChange = viewModel::onTodayCallSearchQueryChange,
                isLoading = uiState.isLoadingTodayCalls,
                errorMessage = uiState.todayCallsError,
                calls = uiState.todayCalls,
                onRefresh = viewModel::loadTodayCalls,
                onSelectCall = viewModel::selectTodayCall,
                onDismiss = viewModel::closeTodayCallPickerDialog
            )
        }

        // --- App-Private Local Rx Storage Dialog (Capture Rx Tab) ---
        if (uiState.showRxVaultDialog) {
            AppLocalRxVaultDialog(
                isLoading = uiState.isLoadingRxVault,
                photos = uiState.availableRxVaultPhotos,
                onSelectPhoto = viewModel::attachRxVaultPhoto,
                onPreviewPhoto = { path -> zoomPreviewPath = "Local Rx Preview" to path },
                onDeletePhoto = viewModel::deleteRxVaultPhoto,
                onRefresh = viewModel::loadRxVaultPhotos,
                onDismiss = viewModel::closeRxVaultDialog
            )
        }

        // --- Create New Chamber Modal ---
        if (uiState.showCreateChamberModal) {
            CreateNewChamberModal(
                form = uiState.newChamberForm,
                canAddMoreBrand = uiState.canAddMoreChamberBrandSlot,
                canRemoveExtraBrand = uiState.canRemoveExtraChamberBrandSlot,
                gpsLocationName = uiState.gpsLocationName,
                gpsAccuracy = uiState.gpsAccuracy,
                gpsTimestamp = uiState.gpsTimestamp,
                isFetchingGps = uiState.isFetchingGps,
                gpsError = uiState.gpsError,
                canSubmit = uiState.canSubmitNewChamber,
                onChamberTypeSelected = viewModel::onNewChamberTypeSelected,
                onChamberNameChange = viewModel::onNewChamberNameChange,
                onChamberAddressChange = viewModel::onNewChamberAddressChange,
                onChamberPhoneChange = viewModel::onNewChamberPhoneChange,
                onWorkLocationSelected = viewModel::onNewChamberWorkLocationSelected,
                onOpenTerritoryPicker = { activePicker = CallPicker.NewChamberTerritory },
                onShiftSelected = viewModel::onNewChamberShiftSelected,
                onOpenDaysPicker = { activePicker = CallPicker.NewChamberDays },
                onPatientsChange = viewModel::onNewChamberPatientsChange,
                onOpenBrandPicker = { idx -> activePicker = CallPicker.NewChamberTargetBrand(idx) },
                onAddMoreBrand = viewModel::addNewChamberBrandSlot,
                onRemoveLastExtraBrand = viewModel::removeLastExtraNewChamberBrandSlot,
                onNotesChange = viewModel::onNewChamberNotesChange,
                onRefreshGps = { requestGpsCapture() },
                onCaptureNameplate = { activeCameraTarget = "CHAMBER_NAMEPLATE" },
                onPreviewNameplate = { path -> zoomPreviewPath = "Nameplate Preview" to path },
                onDeleteNameplate = viewModel::deleteNewChamberNameplate,
                onSubmit = viewModel::submitNewChamber,
                onDismiss = viewModel::closeCreateChamberModal
            )
        }

        // --- Chamber Submitted Confirmation Dialog ---
        uiState.chamberSubmittedConfirmation?.let { message ->
            AlertDialog(
                onDismissRequest = viewModel::dismissChamberSubmittedConfirmation,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF1B8A4B)
                    )
                },
                title = { Text("Chamber Submitted") },
                text = { Text(message) },
                confirmButton = {
                    Button(onClick = viewModel::dismissChamberSubmittedConfirmation) {
                        Text("OK")
                    }
                }
            )
        }

        // --- Reusable Searchable Pickers ---
        when (val picker = activePicker) {
            is CallPicker.CallTargetBrand -> SearchableSingleSelectDialog(
                title = "Select Brand ${picker.index + 1}",
                items = viewModel.callTargetBrandItems(picker.index),
                selectedTitle = uiState.targetBrands.getOrNull(picker.index),
                onItemSelected = { selected ->
                    viewModel.onTargetBrandSelected(picker.index, selected.title)
                },
                onDismissRequest = { activePicker = null }
            )

            CallPicker.PromotionalItem -> SearchableSingleSelectDialog(
                title = "Select Promotional Item",
                items = viewModel.promotionalSelectItems(),
                onItemSelected = { selected ->
                    val match = uiState.promotionalItems.firstOrNull {
                        it.displayName.equals(selected.title, ignoreCase = true)
                    }
                    if (match != null) viewModel.addPromotionalItem(match)
                },
                onDismissRequest = { activePicker = null }
            )

            CallPicker.NewChamberTerritory -> {
                val territoryNames = uiState.territories.map { it.displayName }
                SearchableSingleSelectDialog(
                    title = "Select Territory",
                    items = territoryNames,
                    selectedItem = uiState.newChamberForm.selectedTerritoryName,
                    onItemSelected = { selectedName ->
                        val match = uiState.territories.firstOrNull { it.displayName == selectedName }
                        if (match != null) viewModel.onNewChamberTerritorySelected(match)
                    },
                    onDismissRequest = { activePicker = null }
                )
            }

            CallPicker.NewChamberDays -> SearchableMultiSelectDialog(
                title = "Select Visiting Days",
                items = CreateDoctorDefaults.VISITING_DAYS,
                initialSelected = uiState.newChamberForm.visitingDays,
                onSelectionDone = viewModel::onNewChamberDaysSelected,
                onDismissRequest = { activePicker = null }
            )

            is CallPicker.NewChamberTargetBrand -> SearchableSingleSelectDialog(
                title = "Select Brand ${picker.index + 1}",
                items = viewModel.newChamberTargetBrandItems(picker.index),
                selectedTitle = uiState.newChamberForm.targetBrands.getOrNull(picker.index),
                onItemSelected = { selected ->
                    viewModel.onNewChamberTargetBrandSelected(picker.index, selected.title)
                },
                onDismissRequest = { activePicker = null }
            )

            is CallPicker.CallPhotoMedicineTag -> SearchableSingleSelectDialog(
                title = "Add Medicine to Prescription",
                items = viewModel.callPhotoMedicineSelectItems(picker.photoId),
                onItemSelected = { selected ->
                    viewModel.addMedicineToCallPhoto(picker.photoId, selected.title)
                },
                onDismissRequest = { activePicker = null }
            )

            is CallPicker.RxPhotoMedicineTag -> SearchableSingleSelectDialog(
                title = "Add Medicine to Prescription",
                items = viewModel.rxPhotoMedicineSelectItems(picker.photoId),
                onItemSelected = { selected ->
                    viewModel.addMedicineToRxPhoto(picker.photoId, selected.title)
                },
                onDismissRequest = { activePicker = null }
            )

            null -> Unit
        }

        // --- Zoomable Image Preview Dialog ---
        zoomPreviewPath?.let { (title, path) ->
            ZoomableImageDialog(
                photoPath = path,
                title = title,
                onDismiss = { zoomPreviewPath = null }
            )
        }

        // Render camera as a full-screen overlay so the underlying form stays mounted and preserves scroll position.
        // Capture Rx writes straight to app-private rx_vault so unsubmitted photos persist without public gallery access.
        if (activeCameraTarget != null) {
            val isChamberNameplate = activeCameraTarget == "CHAMBER_NAMEPLATE"
            val isRxCapture = activeCameraTarget == "RX_CAPTURE"
            InAppCameraScreen(
                title = when {
                    isChamberNameplate -> "Capture Nameplate"
                    else -> "Capture Prescription"
                },
                hintText = when {
                    isChamberNameplate -> "Take a clear photo of the chamber nameplate"
                    else -> "Take a clear photo of the prescription"
                },
                outputDirName = if (isRxCapture) CallDoctorViewModel.RX_VAULT_DIR else "captures",
                filePrefix = if (isRxCapture) "rx" else "capture",
                onPhotoCaptured = { path ->
                    when {
                        isChamberNameplate -> viewModel.onNewChamberNameplateCaptured(path)
                        isRxCapture -> viewModel.onRxPhotoCaptured(path)
                        else -> viewModel.onPrescriptionPhotoCaptured(path)
                    }
                    activeCameraTarget = null
                },
                onCloseClick = { activeCameraTarget = null }
            )
        }
    }
}

@Composable
private fun CompactModeSwitcher(
    selectedMode: CallScreenMode,
    onModeSelected: (CallScreenMode) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            CallScreenMode.entries.forEachIndexed { index, mode ->
                val selected = selectedMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                        .clickable(enabled = enabled) { onModeSelected(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (index == 0) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(40.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoctorCallTabContent(
    uiState: CallDoctorUiState,
    scrollState: androidx.compose.foundation.ScrollState,
    onOpenDoctorSearch: () -> Unit,
    onSelectChamber: (DoctorChamberDto) -> Unit,
    onOpenCreateChamber: () -> Unit,
    onVisitShiftSelected: (String) -> Unit,
    onToggleWorkWith: (String) -> Unit,
    onToggleChamberBrandChip: (String) -> Unit,
    onOpenCallBrandPicker: (Int) -> Unit,
    onAddMoreCallBrand: () -> Unit,
    onRemoveLastExtraCallBrand: () -> Unit,
    onOpenPromoPicker: () -> Unit,
    onUpdatePromoQty: (Int, Int) -> Unit,
    onRefreshGps: () -> Unit,
    onTakePrescriptionPhoto: () -> Unit,
    onPreviewPhoto: (String) -> Unit,
    onDeletePrescriptionPhoto: (String) -> Unit,
    onAddMedicineToPhoto: (String) -> Unit,
    onRemoveMedicineFromPhoto: (String, Int) -> Unit,
    onCancel: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section 1: Doctor & Chamber Selection
        CompactSectionContainer(title = "Doctor & Chamber Selection") {
            CompactSelectorBox(
                label = "Select Doctor *",
                value = uiState.selectedDoctor?.let(::formatDoctorDisplayName).orEmpty(),
                placeholder = "Search Approved Doctor",
                enabled = !uiState.isSubmitting,
                trailingIcon = Icons.Outlined.Search,
                onClick = onOpenDoctorSearch
            )

            uiState.selectedDoctor?.let { doc ->
                SelectedDoctorSummaryBox(doctor = doc)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Select Chamber *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (uiState.isRefreshingChambers) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }

            if (uiState.selectedDoctor == null) {
                Text(
                    text = "Select an approved doctor above to view their chambers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (uiState.chambers.isEmpty()) {
                    Text(
                        text = "No chambers found for this doctor. Add a new chamber below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    uiState.chambers.forEach { chamber ->
                        val isApproved = chamber.status.equals("APPROVED", ignoreCase = true)
                        val isSelected = uiState.selectedChamber?.chamberId == chamber.chamberId
                        CompactChamberCard(
                            chamber = chamber,
                            isApproved = isApproved,
                            isSelected = isSelected,
                            onClick = { onSelectChamber(chamber) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenCreateChamber,
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ Add New Chamber",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Section 2: Call Details & Target Brands
        CompactSectionContainer(title = "Call Details & Target Brands") {
            CompactInlineDropdown(
                label = "Visiting Shift *",
                selectedValue = uiState.visitShift,
                options = CallDoctorUiState.CALL_SHIFTS,
                placeholder = "Select Visiting Shift",
                enabled = !uiState.isSubmitting,
                onOptionSelected = onVisitShiftSelected
            )

            CompactMultiSelectDropdown(
                label = "Work With *",
                selectedValues = uiState.selectedWorkWith,
                options = CallDoctorUiState.WORK_WITH_OPTIONS,
                placeholder = "Select Work With",
                helperText = if (uiState.selectedWorkWith.isEmpty()) "Select at least 1 *" else null,
                enabled = !uiState.isSubmitting,
                onToggleOption = onToggleWorkWith
            )

            val chamberBrands = uiState.selectedChamber?.targetBrands
                .orEmpty()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            if (chamberBrands.isNotEmpty()) {
                Text(
                    text = "Chamber Target Brands (Tap to toggle)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    chamberBrands.forEach { brand ->
                        val active = uiState.targetBrands.any { it.equals(brand, ignoreCase = true) }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.clickable(enabled = !uiState.isSubmitting) {
                                onToggleChamberBrandChip(brand)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = brand,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Target Brands Discussed",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            uiState.targetBrands.forEachIndexed { index, brand ->
                CompactTargetBrandRow(
                    label = "Brand ${index + 1}",
                    selectedBrand = brand,
                    enabled = !uiState.isSubmitting,
                    onClick = { onOpenCallBrandPicker(index) }
                )
            }

            MoreBrandsControlBar(
                canAdd = !uiState.isSubmitting && uiState.canAddMoreCallBrandSlot,
                canDelete = !uiState.isSubmitting && uiState.canRemoveExtraCallBrandSlot,
                onAdd = onAddMoreCallBrand,
                onDelete = onRemoveLastExtraCallBrand
            )
        }

        // Section 3: Promotional Items
        CompactSectionContainer(title = "Promotional Items") {
            OutlinedButton(
                onClick = onOpenPromoPicker,
                enabled = !uiState.isSubmitting,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Promotional Item",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            if (uiState.selectedPromoItems.isEmpty()) {
                Text(
                    text = "No promotional items added.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                uiState.selectedPromoItems.forEach { promo ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = promo.itemName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdatePromoQty(promo.itemId, -1) },
                                    enabled = !uiState.isSubmitting,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Remove,
                                        contentDescription = "Decrease",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "${promo.quantity}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { onUpdatePromoQty(promo.itemId, 1) },
                                    enabled = !uiState.isSubmitting,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Increase",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 4: GPS & Prescription Photo (Mandatory Rx Photo)
        CompactSectionContainer(title = "GPS & Prescription Photo") {
            CompactGpsStatusBlock(
                locationName = uiState.gpsLocationName,
                accuracy = uiState.gpsAccuracy,
                timestamp = uiState.gpsTimestamp,
                chamberSelected = uiState.selectedChamber != null,
                hasChamberPin = uiState.hasSelectedChamberPin,
                chamberDistanceMeters = uiState.chamberDistanceMeters,
                isFetching = uiState.isFetchingGps,
                gpsError = uiState.gpsError,
                onRefreshClick = onRefreshGps
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Mandatory Prescription Photo * block with per-photo zoom, delete, and medicine tagging.
            CapturedRxPhotoListField(
                label = "Prescription Photo *",
                buttonText = "Take Prescription Photo",
                photos = uiState.prescriptionPhotos,
                enabled = !uiState.isSubmitting,
                onTakePhotoClick = onTakePrescriptionPhoto,
                onPreviewPhoto = onPreviewPhoto,
                onDeletePhoto = onDeletePrescriptionPhoto,
                onAddMedicineClick = onAddMedicineToPhoto,
                onRemoveMedicine = onRemoveMedicineFromPhoto
            )
        }

        uiState.submitError?.let { error ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Bottom Action Row matching CreateDoctorScreen.kt
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onCancel,
                enabled = !uiState.isSubmitting,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = onSubmit,
                enabled = uiState.canSubmitCall,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submitting...")
                } else {
                    Text(
                        text = "Submit",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CaptureRxTabContent(
    uiState: CallDoctorUiState,
    scrollState: androidx.compose.foundation.ScrollState,
    onOpenTodayCallPicker: () -> Unit,
    onRefreshTodayCalls: () -> Unit,
    onTakeRxPhoto: () -> Unit,
    onOpenLocalVault: () -> Unit,
    onPreviewPhoto: (String) -> Unit,
    onDeleteRxPhoto: (String) -> Unit,
    onAddMedicineToPhoto: (String) -> Unit,
    onRemoveMedicineFromPhoto: (String, Int) -> Unit,
    onNotesChange: (String) -> Unit,
    onDismissSuccess: () -> Unit,
    onSubmitRx: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        uiState.rxSubmitSuccessMessage?.let { successMsg ->
            Surface(
                color = Color(0xFFE8F5E9),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, Color(0xFF1B8A4B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF1B8A4B),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = successMsg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF145A32)
                        )
                    }
                    IconButton(
                        onClick = onDismissSuccess,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss",
                            tint = Color(0xFF145A32),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Section 1: Today's Called Doctor * (Call-First linkage, no GPS required)
        CompactSectionContainer(title = "Today's Called Doctor *") {
            if (uiState.isLoadingTodayCalls) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            uiState.todayCallsError?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRefreshTodayCalls) {
                            Text("Retry")
                        }
                    }
                }
            }

            if (!uiState.isLoadingTodayCalls && uiState.todayCalls.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFFFF8E1),
                    border = BorderStroke(1.dp, Color(0xFFF57C00).copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Call a doctor first before submitting post-call Rx.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE65100)
                            )
                        }
                        TextButton(
                            onClick = onRefreshTodayCalls,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Refresh", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            } else {
                CompactSelectorBox(
                    label = "Select Today's Called Doctor *",
                    value = uiState.rxSelectedCall?.let(::formatTodayCallDoctorName).orEmpty(),
                    placeholder = "Select Doctor from Today's Calls (${uiState.todayCalls.size})",
                    enabled = !uiState.isSubmittingRx,
                    trailingIcon = Icons.Outlined.ArrowDropDown,
                    onClick = onOpenTodayCallPicker
                )

                val selectedCall = uiState.rxSelectedCall
                if (selectedCall == null) {
                    Text(
                        text = "Select one of today's called doctors to link your Rx photo(s) to that visit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    SelectedTodayCallSummaryBox(call = selectedCall)
                }
            }
        }

        // Section 2: Prescription Photo * & Notes (In-App Camera + App-Private rx_vault + Min-1 Medicine)
        // External device gallery access is intentionally blocked; only app-captured rx_vault photos are allowed.
        CompactSectionContainer(title = "Prescription Photo * & Notes") {
            CapturedRxPhotoListField(
                label = "Prescription Photo *",
                buttonText = "Take Photo",
                photos = uiState.rxPhotos,
                enabled = !uiState.isSubmittingRx,
                onTakePhotoClick = onTakeRxPhoto,
                localVaultButtonText = "Pick from App Local Photos (${uiState.availableRxVaultPhotos.size})",
                onPickFromLocalVaultClick = onOpenLocalVault,
                onPreviewPhoto = onPreviewPhoto,
                onDeletePhoto = onDeleteRxPhoto,
                onAddMedicineClick = onAddMedicineToPhoto,
                onRemoveMedicine = onRemoveMedicineFromPhoto
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedTextField(
                value = uiState.rxNotes,
                onValueChange = onNotesChange,
                enabled = !uiState.isSubmittingRx,
                placeholder = {
                    Text(
                        text = "Notes (Optional, max 500 chars)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                supportingText = {
                    Text(
                        text = "${uiState.rxNotes.length}/${CallDoctorViewModel.MAX_NOTES_LENGTH}",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(4.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
        }

        uiState.rxSubmitError?.let { error ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = onSubmitRx,
            enabled = uiState.canSubmitRx,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .height(48.dp)
        ) {
            if (uiState.isSubmittingRx) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submitting Rx...")
            } else {
                Text(
                    text = "Submit Rx",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SelectedTodayCallSummaryBox(call: MpoCallItemDto) {
    val displayName = formatTodayCallDoctorName(call)
    val chamberName = call.chamberName?.takeIf { it.isNotBlank() }
        ?: call.chamberId?.let { "Chamber #$it" }
        ?: "Chamber"
    val shiftAndTime = listOfNotNull(
        call.visitShift?.takeIf { it.isNotBlank() },
        call.visitTime?.takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                BadgePill(
                    text = "Rx: ${call.effectiveRxCount}",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = chamberName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (shiftAndTime.isNotBlank()) {
                Text(
                    text = shiftAndTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun TodayCalledDoctorPickerDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    calls: List<MpoCallItemDto>,
    onRefresh: () -> Unit,
    onSelectCall: (MpoCallItemDto) -> Unit,
    onDismiss: () -> Unit
) {
    val maxDialogHeight = with(LocalDensity.current) {
        (LocalWindowInfo.current.containerSize.height * 0.82f).toDp()
    }
    val trimmed = query.trim()
    val filteredCalls = remember(calls, trimmed) {
        if (trimmed.isEmpty()) {
            calls
        } else {
            calls.filter { call ->
                formatTodayCallDoctorName(call).contains(trimmed, ignoreCase = true) ||
                    call.chamberName?.contains(trimmed, ignoreCase = true) == true ||
                    call.visitShift?.contains(trimmed, ignoreCase = true) == true ||
                    call.visitTime?.contains(trimmed, ignoreCase = true) == true
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .heightIn(max = maxDialogHeight),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(12.dp)
            ) {
                Text(
                    text = "Select Today's Called Doctor",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Filter by doctor, chamber, or shift...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Today's Calls : ${filteredCalls.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 10.dp)
                )

                when {
                    isLoading && calls.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    !errorMessage.isNullOrBlank() && calls.isEmpty() -> {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        )
                    }

                    calls.isEmpty() -> {
                        Text(
                            text = "Call a doctor first before submitting post-call Rx.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 12.dp)
                        )
                    }

                    filteredCalls.isEmpty() -> {
                        Text(
                            text = "No matching calls found",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 12.dp)
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(
                                items = filteredCalls,
                                key = { call ->
                                    call.visitId ?: "${call.doctorId}_${call.chamberId}_${call.visitTime}"
                                }
                            ) { call ->
                                val displayName = formatTodayCallDoctorName(call)
                                val chamberName = call.chamberName?.takeIf { it.isNotBlank() }
                                    ?: call.chamberId?.let { "Chamber #$it" }
                                    ?: "Chamber"
                                val shiftAndTime = listOfNotNull(
                                    call.visitShift?.takeIf { it.isNotBlank() },
                                    call.visitTime?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectCall(call) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            BadgePill(
                                                text = "Rx: ${call.effectiveRxCount}",
                                                containerColor = if (call.effectiveRxCount > 0) {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                },
                                                contentColor = if (call.effectiveRxCount > 0) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                        Text(
                                            text = chamberName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (shiftAndTime.isNotBlank()) {
                                            Text(
                                                text = shiftAndTime,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onRefresh) {
                        Text("Refresh")
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLocalRxVaultDialog(
    isLoading: Boolean,
    photos: List<LocalRxVaultPhoto>,
    onSelectPhoto: (String) -> Unit,
    onPreviewPhoto: (String) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    // External device gallery access is intentionally blocked; only app-captured rx_vault photos are listed here.
    val maxDialogHeight = with(LocalDensity.current) {
        (LocalWindowInfo.current.containerSize.height * 0.82f).toDp()
    }
    val dateFormatter = remember { SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.US) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .heightIn(max = maxDialogHeight),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(12.dp)
            ) {
                Text(
                    text = "App Local Rx Photos",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                )

                Text(
                    text = "Available in app storage : ${photos.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                )

                when {
                    isLoading && photos.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    photos.isEmpty() -> {
                        Text(
                            text = "No unsubmitted local Rx photos saved yet.\nUse \"Take Photo\" to capture prescriptions into app-private storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 12.dp)
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(photos, key = { it.filePath }) { vaultPhoto ->
                                val capturedAtText = remember(vaultPhoto.capturedAtMillis) {
                                    dateFormatter.format(Date(vaultPhoto.capturedAtMillis))
                                }
                                VaultPhotoRowCard(
                                    photo = vaultPhoto,
                                    capturedAtText = capturedAtText,
                                    onSelect = { onSelectPhoto(vaultPhoto.filePath) },
                                    onPreview = { onPreviewPhoto(vaultPhoto.filePath) },
                                    onDelete = { onDeletePhoto(vaultPhoto.filePath) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onRefresh) {
                        Text("Refresh")
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultPhotoRowCard(
    photo: LocalRxVaultPhoto,
    capturedAtText: String,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
    onDelete: () -> Unit
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, photo.filePath, photo.capturedAtMillis) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(photo.filePath, options)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .size(72.dp)
                    .clickable(onClick = onPreview)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap!!,
                            contentDescription = "Saved Local Rx Thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ZoomIn,
                                contentDescription = "Preview Photo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = capturedAtText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = photo.fileName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap to attach to Rx",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete Local Rx Photo",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectedDoctorSummaryBox(doctor: DoctorSearchItemDto) {
    val displayName = formatDoctorDisplayName(doctor)
    val idAndClass = listOfNotNull(
        "ID: ${doctor.doctorId}",
        doctor.doctorClass?.takeIf { it.isNotBlank() }?.let { "Class: $it" }
    ).joinToString(" • ")
    val qualLine = listOfNotNull(
        doctor.specialty?.takeIf { it.isNotBlank() }?.let { "Speciality: $it" },
        doctor.degree?.takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = idAndClass,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            if (qualLine.isNotBlank()) {
                Text(
                    text = qualLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompactChamberCard(
    chamber: DoctorChamberDto,
    isApproved: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    // Non-approved chambers stay visible for context but remain unselectable until Manager approval.
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isApproved) 1f else 0.6f)
            .clickable(enabled = isApproved, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isApproved) {
                RadioButton(
                    selected = isSelected,
                    onClick = onClick,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.HourglassTop,
                    contentDescription = "Pending Approval",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chamber.chamberName ?: "Chamber #${chamber.chamberId}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    if (!isApproved) {
                        BadgePill(
                            text = "Pending Approval",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    } else if (!chamber.chamberCategory.isNullOrBlank()) {
                        BadgePill(
                            text = "Cat ${chamber.chamberCategory}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                chamber.chamberAddress?.takeIf { it.isNotBlank() }?.let { addr ->
                    Text(
                        text = addr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val meta = listOfNotNull(
                    chamber.chamberType?.takeIf { it.isNotBlank() },
                    chamber.visitingShift?.takeIf { it.isNotBlank() },
                    chamber.visitingDays?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ApprovedDoctorSearchDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    results: List<DoctorSearchItemDto>,
    onSelectDoctor: (DoctorSearchItemDto) -> Unit,
    onDismiss: () -> Unit
) {
    val maxDialogHeight = with(LocalDensity.current) {
        (LocalWindowInfo.current.containerSize.height * 0.82f).toDp()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .heightIn(max = maxDialogHeight),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(12.dp)
            ) {
                Text(
                    text = "Select Approved Doctor",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search by name or phone...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Total : ${results.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 10.dp)
                )

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    !errorMessage.isNullOrBlank() -> {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        )
                    }

                    results.isEmpty() -> {
                        Text(
                            text = "No approved doctors found",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 12.dp)
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(results, key = { it.doctorId }) { doctor ->
                                val displayName = formatDoctorDisplayName(doctor)
                                val idAndClass = listOfNotNull(
                                    "ID: ${doctor.doctorId}",
                                    doctor.doctorClass?.takeIf { it.isNotBlank() }?.let { "Class: $it" }
                                ).joinToString(" • ")
                                val metaLine = listOfNotNull(
                                    doctor.designation?.takeIf { it.isNotBlank() }?.let { "Desig: $it" },
                                    doctor.specialty?.takeIf { it.isNotBlank() }?.let { "Speciality: $it" },
                                    doctor.degree?.takeIf { it.isNotBlank() }?.let { "Degree: $it" }
                                ).joinToString(", ")
                                val phoneAndBmdc = listOfNotNull(
                                    doctor.phone?.takeIf { it.isNotBlank() }?.let { "Phone: $it" },
                                    doctor.bmdcRegNo?.takeIf { it.isNotBlank() }?.let { "BMDC: $it" }
                                ).joinToString(" • ")

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectDoctor(doctor) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = idAndClass,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                text = metaLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (phoneAndBmdc.isNotBlank()) {
                                            Text(
                                                text = phoneAndBmdc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${doctor.chambers?.size ?: 0} chamber(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateNewChamberModal(
    form: NewChamberFormState,
    canAddMoreBrand: Boolean,
    canRemoveExtraBrand: Boolean,
    gpsLocationName: String,
    gpsAccuracy: Float?,
    gpsTimestamp: String,
    isFetchingGps: Boolean,
    gpsError: String?,
    canSubmit: Boolean,
    onChamberTypeSelected: (String) -> Unit,
    onChamberNameChange: (String) -> Unit,
    onChamberAddressChange: (String) -> Unit,
    onChamberPhoneChange: (String) -> Unit,
    onWorkLocationSelected: (String) -> Unit,
    onOpenTerritoryPicker: () -> Unit,
    onShiftSelected: (String) -> Unit,
    onOpenDaysPicker: () -> Unit,
    onPatientsChange: (String) -> Unit,
    onOpenBrandPicker: (Int) -> Unit,
    onAddMoreBrand: () -> Unit,
    onRemoveLastExtraBrand: () -> Unit,
    onNotesChange: (String) -> Unit,
    onRefreshGps: () -> Unit,
    onCaptureNameplate: () -> Unit,
    onPreviewNameplate: (String) -> Unit,
    onDeleteNameplate: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!form.isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Create New Chamber") },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            enabled = !form.isSubmitting
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        if (form.chamberCategory.isNotBlank()) {
                            Box(modifier = Modifier.padding(end = 12.dp)) {
                                BadgePill(
                                    text = "Category: ${form.chamberCategory}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompactSectionContainer(title = "Chamber Information") {
                    CompactInlineDropdown(
                        label = "Chamber Type *",
                        selectedValue = form.chamberType,
                        options = CreateDoctorDefaults.CHAMBER_TYPES,
                        placeholder = "Select Chamber Type",
                        enabled = !form.isSubmitting,
                        onOptionSelected = onChamberTypeSelected
                    )

                    CompactModalTextField(
                        label = "Chamber Name *",
                        value = form.chamberName,
                        onValueChange = onChamberNameChange,
                        enabled = !form.isSubmitting
                    )

                    CompactModalTextField(
                        label = "Address *",
                        value = form.chamberAddress,
                        onValueChange = onChamberAddressChange,
                        enabled = !form.isSubmitting,
                        singleLine = false,
                        minLines = 2
                    )

                    CompactModalTextField(
                        label = "Chamber Phone Number *",
                        value = form.chamberPhone,
                        onValueChange = onChamberPhoneChange,
                        enabled = !form.isSubmitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = form.chamberPhoneError != null,
                        errorMessage = form.chamberPhoneError
                    )

                    CompactInlineDropdown(
                        label = "Work Location",
                        selectedValue = form.workLocation,
                        options = CreateDoctorDefaults.WORK_LOCATIONS,
                        placeholder = "Select Work Location",
                        enabled = !form.isSubmitting,
                        onOptionSelected = onWorkLocationSelected
                    )

                    CompactSelectorBox(
                        label = "Territory *",
                        value = form.selectedTerritoryName,
                        placeholder = "Select Territory",
                        enabled = !form.isSubmitting,
                        trailingIcon = Icons.Outlined.ArrowDropDown,
                        onClick = onOpenTerritoryPicker
                    )

                    CompactInlineDropdown(
                        label = "Visiting Shift *",
                        selectedValue = form.visitingShift,
                        options = CreateDoctorDefaults.VISITING_SHIFTS,
                        placeholder = "Select Visiting Shift",
                        enabled = !form.isSubmitting,
                        onOptionSelected = onShiftSelected
                    )

                    CompactSelectorBox(
                        label = "Visiting Days *",
                        value = form.visitingDays.joinToString(", "),
                        placeholder = if (form.visitingShift.isBlank()) {
                            "Select Visiting Shift first"
                        } else {
                            "-- Select Visiting Days --"
                        },
                        enabled = !form.isSubmitting && form.visitingShift.isNotBlank(),
                        trailingIcon = Icons.Outlined.ArrowDropDown,
                        onClick = onOpenDaysPicker
                    )

                    CompactModalTextField(
                        label = "Patient Per Day *",
                        value = form.patientsPerDay,
                        onValueChange = onPatientsChange,
                        enabled = !form.isSubmitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingHint = "0–10: Category C | 11–20: Category B | 21+: Category A"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category : ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = form.chamberCategory.ifBlank { "--" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Mandatory 3 distinct Target Brands + More Brands
                CompactSectionContainer(title = "Target Brand") {
                    form.targetBrands.forEachIndexed { idx, brand ->
                        val brandLabel = if (idx < 3) "Brand ${idx + 1}*" else "Brand ${idx + 1}"
                        CompactTargetBrandRow(
                            label = brandLabel,
                            selectedBrand = brand,
                            enabled = !form.isSubmitting,
                            onClick = { onOpenBrandPicker(idx) }
                        )
                    }

                    MoreBrandsControlBar(
                        canAdd = !form.isSubmitting && canAddMoreBrand,
                        canDelete = !form.isSubmitting && canRemoveExtraBrand,
                        onAdd = onAddMoreBrand,
                        onDelete = onRemoveLastExtraBrand
                    )
                }

                // GPS, Nameplate Photo & Optional Notes
                CompactSectionContainer(title = "GPS, Photo & Notes") {
                    CompactGpsStatusBlock(
                        locationName = gpsLocationName,
                        accuracy = gpsAccuracy,
                        timestamp = gpsTimestamp,
                        chamberSelected = false,
                        hasChamberPin = false,
                        chamberDistanceMeters = null,
                        isFetching = isFetchingGps,
                        gpsError = gpsError,
                        onRefreshClick = onRefreshGps
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SinglePhotoCaptureField(
                        label = "Name Plate/Signboard Photo *",
                        buttonText = if (form.nameplatePhotoPath.isNullOrBlank()) {
                            "Take Nameplate/Signboard Photo"
                        } else {
                            "Retake Nameplate/Signboard Photo"
                        },
                        photoPath = form.nameplatePhotoPath,
                        enabled = !form.isSubmitting,
                        onTakePhotoClick = onCaptureNameplate,
                        onPreviewPhoto = onPreviewNameplate,
                        onDeletePhoto = onDeleteNameplate
                    )

                    OutlinedTextField(
                        value = form.notes,
                        onValueChange = onNotesChange,
                        enabled = !form.isSubmitting,
                        placeholder = {
                            Text(
                                text = "Notes (Optional, max 500 chars)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        supportingText = {
                            Text(
                                text = "${form.notes.length}/${CallDoctorViewModel.MAX_NOTES_LENGTH}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        minLines = 1,
                        maxLines = 3,
                        shape = RoundedCornerShape(4.dp),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                form.errorMessage?.let { error ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        enabled = !form.isSubmitting,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = onSubmit,
                        enabled = canSubmit,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        if (form.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving...")
                        } else {
                            Text(
                                text = "Submit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- Shared Compact Bordered UI Building Blocks (Matching CreateDoctorScreen.kt) ---

@Composable
private fun CompactSectionContainer(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

@Composable
private fun CompactSelectorBox(
    label: String,
    value: String,
    placeholder: String,
    enabled: Boolean,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = if (enabled) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clickable(enabled = enabled, onClick = onClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (value.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactInlineDropdown(
    label: String,
    selectedValue: String,
    options: List<String>,
    placeholder: String,
    enabled: Boolean,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { if (enabled) expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (enabled) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled)
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedValue.ifBlank { placeholder },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selectedValue.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            }

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (option == selectedValue) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactMultiSelectDropdown(
    label: String,
    selectedValues: List<String>,
    options: List<String>,
    placeholder: String,
    enabled: Boolean,
    onToggleOption: (String) -> Unit,
    modifier: Modifier = Modifier,
    helperText: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = selectedValues.joinToString(", ")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { if (enabled) expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (enabled) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled)
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = displayText.ifBlank { placeholder },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (displayText.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            }

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    val isSelected = selectedValues.contains(option)
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = null
                                )
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        },
                        onClick = { onToggleOption(option) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { expanded = false },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun CompactModalTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false,
    errorMessage: String? = null,
    supportingHint: String? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            isError = isError,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(4.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            supportingText = when {
                !errorMessage.isNullOrBlank() -> {
                    { Text(text = errorMessage, style = MaterialTheme.typography.labelSmall) }
                }
                !supportingHint.isNullOrBlank() -> {
                    { Text(text = supportingHint, style = MaterialTheme.typography.labelSmall) }
                }
                else -> null
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CompactTargetBrandRow(
    label: String,
    selectedBrand: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = selectedBrand.ifBlank { " " },
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp)
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = if (enabled) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        }

        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Assignment,
                contentDescription = "Select $label",
                tint = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun MoreBrandsControlBar(
    canAdd: Boolean,
    canDelete: Boolean,
    onAdd: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "More Brands",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = if (canAdd) 1f else 0.45f),
                    modifier = Modifier
                        .size(34.dp)
                        .clickable(enabled = canAdd, onClick = onAdd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add more brand",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = if (canAdd) 1f else 0.55f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = if (canDelete) 1f else 0.45f),
                    modifier = Modifier
                        .size(34.dp)
                        .clickable(enabled = canDelete, onClick = onDelete)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Remove last extra brand",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = if (canDelete) 1f else 0.55f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactGpsStatusBlock(
    locationName: String,
    accuracy: Float?,
    timestamp: String,
    chamberSelected: Boolean,
    hasChamberPin: Boolean,
    chamberDistanceMeters: Float?,
    isFetching: Boolean,
    gpsError: String?,
    onRefreshClick: () -> Unit
) {
    val accuracyColor = when {
        accuracy == null -> MaterialTheme.colorScheme.onSurfaceVariant
        accuracy <= 25f -> Color(0xFF2E7D32)
        accuracy <= 50f -> Color(0xFFEF6C00)
        else -> MaterialTheme.colorScheme.error
    }

    val locationText = when {
        isFetching && locationName.isBlank() -> "Fetching..."
        locationName.isNotBlank() -> locationName
        else -> "Not captured"
    }

    val accuracyText = if (accuracy != null) {
        String.format(Locale.US, "Accuracy: %.3f meters", accuracy)
    } else {
        "Accuracy: Not captured"
    }

    val displayTimestamp = timestamp.replace(", ", " ").ifBlank { "--" }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Location: $locationText",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.error
        )

        Text(
            text = accuracyText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accuracyColor
        )

        // 50m chamber geofence check against selected chamber pin; falls back to live-GPS-only when pin is absent.
        if (chamberSelected) {
            if (!hasChamberPin) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFFFFF8E1),
                    border = BorderStroke(1.dp, Color(0xFFF57C00).copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Chamber GPS pin not set — verifying live location only",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE65100)
                        )
                    }
                }
            } else if (chamberDistanceMeters != null) {
                val roundedMeters = chamberDistanceMeters.roundToInt()
                val withinRange = chamberDistanceMeters <= 50f
                val bgColor = if (withinRange) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.errorContainer
                val borderColor = if (withinRange) Color(0xFF1B8A4B) else MaterialTheme.colorScheme.error
                val textColor = if (withinRange) Color(0xFF145A32) else MaterialTheme.colorScheme.onErrorContainer
                val icon = if (withinRange) Icons.Outlined.CheckCircle else Icons.Outlined.Warning
                val message = if (withinRange) {
                    "Verified: Within chamber range (${roundedMeters}m away)"
                } else {
                    "Outside chamber range (${roundedMeters}m away) — move within 50m to submit"
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (withinRange) Color(0xFF1B8A4B) else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                    }
                }
            }
        }

        if (accuracy != null && accuracy > 50f) {
            Text(
                text = "Accuracy must be <= 50m to submit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        } else if (!gpsError.isNullOrBlank()) {
            Text(
                text = gpsError,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "Timestamp",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = displayTimestamp,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Button(
            onClick = onRefreshClick,
            enabled = !isFetching,
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            if (isFetching) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Capturing GPS...", style = MaterialTheme.typography.labelLarge)
            } else {
                Icon(
                    imageVector = Icons.Outlined.GpsFixed,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Refresh GPS Location",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// Per-photo Rx list: each prescription requires at least 1 tagged medicine before submission.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CapturedRxPhotoListField(
    label: String,
    buttonText: String,
    photos: List<CapturedRxPhoto>,
    enabled: Boolean,
    onTakePhotoClick: () -> Unit,
    localVaultButtonText: String? = null,
    onPickFromLocalVaultClick: (() -> Unit)? = null,
    onPreviewPhoto: (String) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onAddMedicineClick: (String) -> Unit,
    onRemoveMedicine: (String, Int) -> Unit
) {
    val hasUntaggedPhoto = photos.any { it.taggedProducts.isEmpty() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Button(
            onClick = onTakePhotoClick,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = buttonText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (onPickFromLocalVaultClick != null && !localVaultButtonText.isNullOrBlank()) {
            OutlinedButton(
                onClick = onPickFromLocalVaultClick,
                enabled = enabled,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = localVaultButtonText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        photos.forEachIndexed { index, photo ->
            val missingMedicine = photo.taggedProducts.isEmpty()
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (missingMedicine) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ZoomablePhotoThumbnail(
                            photoPath = photo.filePath,
                            enabled = enabled,
                            onPreviewClick = { onPreviewPhoto(photo.filePath) },
                            onDeleteClick = { onDeletePhoto(photo.id) },
                            thumbnailSize = 96.dp
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Rx #${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { onDeletePhoto(photo.id) },
                                    enabled = enabled,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete Rx #${index + 1}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onAddMedicineClick(photo.id) },
                                enabled = enabled,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Add Medicine",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (missingMedicine) {
                                Text(
                                    text = "Tag at least 1 medicine *",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (photo.taggedProducts.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            photo.taggedProducts.forEach { product ->
                                val chipLabel = product.brandName
                                    ?.trim()
                                    ?.takeIf { it.isNotBlank() }
                                    ?: product.displayName
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            start = 8.dp,
                                            end = 4.dp,
                                            top = 3.dp,
                                            bottom = 3.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        IconButton(
                                            onClick = { onRemoveMedicine(photo.id, product.productId) },
                                            enabled = enabled,
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Remove $chipLabel",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (hasUntaggedPhoto) {
            Text(
                text = "Please tag at least 1 medicine for every prescription photo.",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SinglePhotoCaptureField(
    label: String,
    buttonText: String,
    photoPath: String?,
    enabled: Boolean,
    onTakePhotoClick: () -> Unit,
    onPreviewPhoto: (String) -> Unit,
    onDeletePhoto: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Button(
            onClick = onTakePhotoClick,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = buttonText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!photoPath.isNullOrBlank()) {
            ZoomablePhotoThumbnail(
                photoPath = photoPath,
                enabled = enabled,
                onPreviewClick = { onPreviewPhoto(photoPath) },
                onDeleteClick = onDeletePhoto
            )
        }
    }
}

@Composable
private fun ZoomablePhotoThumbnail(
    photoPath: String,
    enabled: Boolean,
    onPreviewClick: () -> Unit,
    onDeleteClick: () -> Unit,
    thumbnailSize: androidx.compose.ui.unit.Dp? = null
) {
    val fileStamp = remember(photoPath) {
        File(photoPath).let { "${it.lastModified()}_${it.length()}" }
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, photoPath, fileStamp) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(photoPath, options)?.asImageBitmap()
            }.getOrNull()
        }
    }

    val boxModifier = if (thumbnailSize != null) {
        Modifier.size(thumbnailSize)
    } else {
        Modifier.size(width = 132.dp, height = 140.dp)
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = boxModifier
            .clickable(enabled = enabled, onClick = onPreviewClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = "Captured Photo Thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Text(
                    text = "Preview unavailable",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(8.dp)
                )
            }

            // Zoom badge hint
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.ZoomIn,
                        contentDescription = "Zoom Photo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            IconButton(
                onClick = onDeleteClick,
                enabled = enabled,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(30.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete Photo",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun BadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun formatDoctorDisplayName(doctor: DoctorSearchItemDto): String {
    val raw = doctor.fullName.orEmpty().trim().uppercase()
    return when {
        raw.isEmpty() -> "DR."
        raw.startsWith("DR.") -> raw
        else -> "DR. $raw"
    }
}

private fun formatTodayCallDoctorName(call: MpoCallItemDto): String {
    val raw = call.doctorName.orEmpty().trim().uppercase()
    return when {
        raw.isEmpty() -> "DR."
        raw.startsWith("DR.") -> raw
        else -> "DR. $raw"
    }
}
