package com.pharmadcr.app.ui.visits

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.pharmadcr.app.data.remote.dto.DoctorChamberDto
import com.pharmadcr.app.data.remote.dto.DoctorSearchItemDto
import com.pharmadcr.app.ui.camera.InAppCameraScreen
import com.pharmadcr.app.ui.components.PhotoCaptureField
import com.pharmadcr.app.ui.components.SearchableMultiSelectDialog
import com.pharmadcr.app.ui.components.SearchableSingleSelectDialog
import com.pharmadcr.app.ui.doctors.CreateDoctorDefaults
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface CallPicker {
    data class CallTargetBrand(val index: Int) : CallPicker
    data object PromotionalItem : CallPicker
    data object NewChamberType : CallPicker
    data object NewChamberTerritory : CallPicker
    data object NewChamberShift : CallPicker
    data object NewChamberDays : CallPicker
    data class NewChamberTargetBrand(val index: Int) : CallPicker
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

    var activePicker by remember { mutableStateOf<CallPicker?>(null) }
    var activeCameraTarget by rememberSaveable { mutableStateOf<String?>(null) }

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

    if (activeCameraTarget != null) {
        val isChamberNameplate = activeCameraTarget == "CHAMBER_NAMEPLATE"
        InAppCameraScreen(
            title = if (isChamberNameplate) "Capture Nameplate" else "Capture Prescription",
            hintText = if (isChamberNameplate) {
                "Take a clear photo of the chamber nameplate"
            } else {
                "Take a clear photo of the prescription (optional)"
            },
            onPhotoCaptured = { path ->
                if (isChamberNameplate) {
                    viewModel.onNewChamberNameplateCaptured(path)
                } else {
                    viewModel.onPrescriptionPhotoCaptured(path)
                }
                activeCameraTarget = null
            },
            onCloseClick = { activeCameraTarget = null }
        )
        return
    }

    BackHandler(enabled = !uiState.isSubmitting && !uiState.showCreateChamberModal) {
        onBackClick()
    }

    Scaffold(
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
                        onClick = onBackClick,
                        enabled = !uiState.isSubmitting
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.isLoadingReference) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            uiState.referenceError?.let { error ->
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
                        TextButton(onClick = viewModel::loadMasterReference) {
                            Text("Retry")
                        }
                    }
                }
            }

            // 1. Doctor Search & Auto-Fill Summary
            CallSectionCard(title = "Select Doctor *") {
                OutlinedButton(
                    onClick = viewModel::openDoctorSearchDialog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.selectedDoctor == null) {
                            "Search Approved Doctor"
                        } else {
                            "Change Doctor"
                        }
                    )
                }

                uiState.selectedDoctor?.let { doc ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = doc.fullName ?: "DR.",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                doc.doctorClass?.takeIf { it.isNotBlank() }?.let { cls ->
                                    BadgePill(
                                        text = "Class $cls",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            val qual = listOfNotNull(
                                doc.degree?.takeIf { it.isNotBlank() },
                                doc.specialty?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (qual.isNotBlank()) {
                                Text(
                                    text = qual,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. Visit Shift
            CallSectionCard(title = "Visit Shift *") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CreateDoctorDefaults.VISITING_SHIFTS.forEachIndexed { idx, shift ->
                        SegmentedButton(
                            selected = uiState.visitShift == shift,
                            onClick = { viewModel.onVisitShiftSelected(shift) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = CreateDoctorDefaults.VISITING_SHIFTS.size
                            )
                        ) {
                            Text(shift)
                        }
                    }
                }
            }

            // 3. Chamber Selection + Create New Chamber
            CallSectionCard(
                title = "Select Chamber *",
                trailing = {
                    if (uiState.isRefreshingChambers) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
            ) {
                if (uiState.selectedDoctor == null) {
                    Text(
                        text = "Select a doctor above to view their chambers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (uiState.chambers.isEmpty()) {
                        Text(
                            text = "No chambers found for this doctor. Create a new chamber below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        uiState.chambers.forEach { chamber ->
                            val isApproved = chamber.status.equals("APPROVED", ignoreCase = true)
                            val isSelected = uiState.selectedChamber?.chamberId == chamber.chamberId
                            ChamberSelectionCard(
                                chamber = chamber,
                                isApproved = isApproved,
                                isSelected = isSelected,
                                onClick = { viewModel.selectChamber(chamber) }
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = viewModel::openCreateChamberModal,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create New Chamber")
                    }
                }
            }

            // 4. Target Brands
            CallSectionCard(title = "Target Brands") {
                uiState.targetBrands.forEachIndexed { index, brand ->
                    CallPickerField(
                        label = "Brand ${index + 1}",
                        value = brand,
                        onClick = { activePicker = CallPicker.CallTargetBrand(index) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(
                    onClick = viewModel::addMoreBrandSlot,
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add more brand")
                }
            }

            // 5. Promotional Items
            CallSectionCard(title = "Promotional Items") {
                OutlinedButton(
                    onClick = { activePicker = CallPicker.PromotionalItem },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Promotional Item")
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
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = promo.itemName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.updatePromotionalItemQty(promo.itemId, -1) }
                                    ) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease")
                                    }
                                    Text(
                                        text = "${promo.quantity}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    IconButton(
                                        onClick = { viewModel.updatePromotionalItemQty(promo.itemId, 1) }
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Increase")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. GPS Verification & Prescription Photo
            CallSectionCard(title = "GPS Verification & Prescription") {
                CallGpsStatusCard(
                    locationName = uiState.gpsLocationName,
                    lat = uiState.gpsLat,
                    lng = uiState.gpsLng,
                    accuracy = uiState.gpsAccuracy,
                    timestamp = uiState.gpsTimestamp,
                    distanceMeters = uiState.distanceMeters,
                    isFetching = uiState.isFetchingGps,
                    gpsError = uiState.gpsError,
                    onRefreshClick = { requestGpsCapture() }
                )

                PhotoCaptureField(
                    label = "Capture Prescription Photo (Optional)",
                    photoPath = uiState.prescriptionPhotoPath,
                    onCaptureClick = { activeCameraTarget = "PRESCRIPTION" },
                    onDeleteClick = viewModel::deletePrescriptionPhoto
                )
            }

            uiState.submitError?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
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
                OutlinedButton(
                    onClick = onBackClick,
                    enabled = !uiState.isSubmitting,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = viewModel::submitCall,
                    enabled = uiState.canSubmitCall,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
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
                        Text("Submit Call")
                    }
                }
            }
        }
    }

    // --- Approved Doctor Search Dialog ---
    if (uiState.showDoctorSearchDialog) {
        DoctorSearchDialog(
            query = uiState.searchQuery,
            onQueryChange = viewModel::searchDoctors,
            isLoading = uiState.isSearchingDoctors,
            errorMessage = uiState.doctorSearchError,
            results = uiState.searchResults,
            onSelectDoctor = viewModel::selectDoctor,
            onDismiss = viewModel::closeDoctorSearchDialog
        )
    }

    // --- Create New Chamber Modal ---
    if (uiState.showCreateChamberModal) {
        CreateNewChamberModal(
            form = uiState.newChamberForm,
            gpsLocationName = uiState.gpsLocationName,
            gpsLat = uiState.gpsLat,
            gpsLng = uiState.gpsLng,
            gpsAccuracy = uiState.gpsAccuracy,
            gpsTimestamp = uiState.gpsTimestamp,
            isFetchingGps = uiState.isFetchingGps,
            gpsError = uiState.gpsError,
            canSubmit = uiState.canSubmitNewChamber,
            onChamberNameChange = viewModel::onNewChamberNameChange,
            onChamberAddressChange = viewModel::onNewChamberAddressChange,
            onChamberPhoneChange = viewModel::onNewChamberPhoneChange,
            onWorkLocationChange = viewModel::onNewChamberWorkLocationChange,
            onPatientsChange = viewModel::onNewChamberPatientsChange,
            onOpenChamberTypePicker = { activePicker = CallPicker.NewChamberType },
            onOpenTerritoryPicker = { activePicker = CallPicker.NewChamberTerritory },
            onOpenShiftPicker = { activePicker = CallPicker.NewChamberShift },
            onOpenDaysPicker = { activePicker = CallPicker.NewChamberDays },
            onOpenBrandPicker = { idx -> activePicker = CallPicker.NewChamberTargetBrand(idx) },
            onAddMoreBrand = viewModel::addNewChamberBrandSlot,
            onRefreshGps = { requestGpsCapture() },
            onCaptureNameplate = { activeCameraTarget = "CHAMBER_NAMEPLATE" },
            onDeleteNameplate = viewModel::deleteNewChamberNameplate,
            onSubmit = viewModel::submitNewChamber,
            onDismiss = viewModel::closeCreateChamberModal
        )
    }

    // --- Chamber Pending Confirmation Dialog ---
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
        is CallPicker.CallTargetBrand -> {
            val productNames = uiState.products.map { it.displayName }.distinct()
            SearchableSingleSelectDialog(
                title = "Select Brand ${picker.index + 1}",
                items = productNames,
                selectedItem = uiState.targetBrands.getOrNull(picker.index),
                onItemSelected = { viewModel.onTargetBrandSelected(picker.index, it) },
                onDismissRequest = { activePicker = null }
            )
        }

        CallPicker.PromotionalItem -> {
            val itemNames = uiState.promotionalItems.map { it.displayName }
            SearchableSingleSelectDialog(
                title = "Select Promotional Item",
                items = itemNames,
                onItemSelected = { selectedName ->
                    val match = uiState.promotionalItems.firstOrNull { it.displayName == selectedName }
                    if (match != null) viewModel.addPromotionalItem(match)
                },
                onDismissRequest = { activePicker = null }
            )
        }

        CallPicker.NewChamberType -> SearchableSingleSelectDialog(
            title = "Select Chamber Type",
            items = CreateDoctorDefaults.CHAMBER_TYPES,
            selectedItem = uiState.newChamberForm.chamberType,
            onItemSelected = viewModel::onNewChamberTypeSelected,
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

        CallPicker.NewChamberShift -> SearchableSingleSelectDialog(
            title = "Select Visiting Shift",
            items = CreateDoctorDefaults.VISITING_SHIFTS,
            selectedItem = uiState.newChamberForm.visitingShift,
            onItemSelected = viewModel::onNewChamberShiftSelected,
            onDismissRequest = { activePicker = null }
        )

        CallPicker.NewChamberDays -> SearchableMultiSelectDialog(
            title = "Select Visiting Days",
            items = CreateDoctorDefaults.VISITING_DAYS,
            initialSelected = uiState.newChamberForm.visitingDays,
            onSelectionDone = viewModel::onNewChamberDaysSelected,
            onDismissRequest = { activePicker = null }
        )

        is CallPicker.NewChamberTargetBrand -> {
            val productNames = uiState.products.map { it.displayName }.distinct()
            SearchableSingleSelectDialog(
                title = "Select Brand ${picker.index + 1}",
                items = productNames,
                selectedItem = uiState.newChamberForm.targetBrands.getOrNull(picker.index),
                onItemSelected = { viewModel.onNewChamberTargetBrandSelected(picker.index, it) },
                onDismissRequest = { activePicker = null }
            )
        }

        null -> Unit
    }
}

@Composable
private fun ChamberSelectionCard(
    chamber: DoctorChamberDto,
    isApproved: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    // Non-approved chambers stay visible for context but remain unselectable until Manager approval.
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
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
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isApproved) {
                RadioButton(
                    selected = isSelected,
                    onClick = onClick
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.HourglassTop,
                    contentDescription = "Pending Approval",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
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
                        modifier = Modifier.weight(1f)
                    )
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
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DoctorSearchDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    results: List<DoctorSearchItemDto>,
    onSelectDoctor: (DoctorSearchItemDto) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Search Approved Doctors",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = { Text("Type name, phone, or BMDC...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    !errorMessage.isNullOrBlank() -> {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    query.trim().length < 2 -> {
                        Text(
                            text = "Enter at least 2 characters to search approved doctors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    results.isEmpty() -> {
                        Text(
                            text = "No approved doctors matched \"$query\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(results, key = { it.doctorId }) { doctor ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectDoctor(doctor) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = doctor.fullName ?: "DR.",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val info = listOfNotNull(
                                            doctor.degree?.takeIf { it.isNotBlank() },
                                            doctor.specialty?.takeIf { it.isNotBlank() },
                                            doctor.doctorClass?.takeIf { it.isNotBlank() }?.let { "Class $it" }
                                        ).joinToString(" • ")
                                        if (info.isNotBlank()) {
                                            Text(
                                                text = info,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${doctor.chambers?.size ?: 0} chamber(s)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateNewChamberModal(
    form: NewChamberFormState,
    gpsLocationName: String,
    gpsLat: Double?,
    gpsLng: Double?,
    gpsAccuracy: Float?,
    gpsTimestamp: String,
    isFetchingGps: Boolean,
    gpsError: String?,
    canSubmit: Boolean,
    onChamberNameChange: (String) -> Unit,
    onChamberAddressChange: (String) -> Unit,
    onChamberPhoneChange: (String) -> Unit,
    onWorkLocationChange: (String) -> Unit,
    onPatientsChange: (String) -> Unit,
    onOpenChamberTypePicker: () -> Unit,
    onOpenTerritoryPicker: () -> Unit,
    onOpenShiftPicker: () -> Unit,
    onOpenDaysPicker: () -> Unit,
    onOpenBrandPicker: (Int) -> Unit,
    onAddMoreBrand: () -> Unit,
    onRefreshGps: () -> Unit,
    onCaptureNameplate: () -> Unit,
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CallPickerField(
                    label = "Chamber Type *",
                    value = form.chamberType,
                    onClick = onOpenChamberTypePicker,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = form.chamberName,
                    onValueChange = onChamberNameChange,
                    label = { Text("Chamber Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = form.chamberAddress,
                    onValueChange = onChamberAddressChange,
                    label = { Text("Chamber Address *") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = form.chamberPhone,
                    onValueChange = onChamberPhoneChange,
                    label = { Text("Chamber Phone (Optional)") },
                    singleLine = true,
                    isError = form.chamberPhoneError != null,
                    supportingText = form.chamberPhoneError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = form.workLocation,
                    onValueChange = onWorkLocationChange,
                    label = { Text("Work Location (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                CallPickerField(
                    label = "Territory *",
                    value = form.selectedTerritoryName,
                    onClick = onOpenTerritoryPicker,
                    modifier = Modifier.fillMaxWidth()
                )

                CallPickerField(
                    label = "Visiting Shift *",
                    value = form.visitingShift,
                    onClick = onOpenShiftPicker,
                    modifier = Modifier.fillMaxWidth()
                )

                CallPickerField(
                    label = "Visiting Days *",
                    value = form.visitingDays.joinToString(", "),
                    enabled = form.visitingShift.isNotBlank(),
                    placeholder = if (form.visitingShift.isBlank()) "Select Visiting Shift first" else "",
                    onClick = onOpenDaysPicker,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = form.patientsPerDay,
                    onValueChange = onPatientsChange,
                    label = { Text("Patients Per Day *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        Text("0–10: Category C | 11–20: Category B | 21+: Category A")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text(
                    text = "Target Brands",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                form.targetBrands.forEachIndexed { idx, brand ->
                    CallPickerField(
                        label = "Brand ${idx + 1}",
                        value = brand,
                        onClick = { onOpenBrandPicker(idx) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(
                    onClick = onAddMoreBrand,
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add more brand")
                }

                HorizontalDivider()
                CallGpsStatusCard(
                    locationName = gpsLocationName,
                    lat = gpsLat,
                    lng = gpsLng,
                    accuracy = gpsAccuracy,
                    timestamp = gpsTimestamp,
                    distanceMeters = null,
                    isFetching = isFetchingGps,
                    gpsError = gpsError,
                    onRefreshClick = onRefreshGps
                )

                PhotoCaptureField(
                    label = "Capture Nameplate Photo *",
                    photoPath = form.nameplatePhotoPath,
                    onCaptureClick = onCaptureNameplate,
                    onDeleteClick = onDeleteNameplate
                )

                form.errorMessage?.let { error ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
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
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !form.isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onSubmit,
                        enabled = canSubmit,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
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
                            Text("Submit Chamber")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallSectionCard(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (trailing != null) {
                    trailing()
                }
            }
            content()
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
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CallPickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = ""
) {
    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            placeholder = if (placeholder.isNotBlank()) {
                { Text(placeholder) }
            } else {
                null
            },
            trailingIcon = {
                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(enabled = enabled, onClick = onClick)
        )
    }
}

@Composable
private fun CallGpsStatusCard(
    locationName: String,
    lat: Double?,
    lng: Double?,
    accuracy: Float?,
    timestamp: String,
    distanceMeters: Double?,
    isFetching: Boolean,
    gpsError: String?,
    onRefreshClick: () -> Unit
) {
    val accuracyColor = when {
        accuracy == null -> MaterialTheme.colorScheme.onSurfaceVariant
        accuracy <= 25f -> Color(0xFF1B8A4B)
        accuracy <= 50f -> Color(0xFFB26A00)
        else -> MaterialTheme.colorScheme.error
    }

    val accuracyLabel = when {
        accuracy == null -> "Not captured"
        accuracy <= 25f -> "${accuracy.roundToInt()}m (Excellent <= 25m)"
        accuracy <= 50f -> "${accuracy.roundToInt()}m (Acceptable <= 50m)"
        else -> "${accuracy.roundToInt()}m (Too low > 50m)"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.GpsFixed,
                    contentDescription = null,
                    tint = accuracyColor
                )
                Text(
                    text = if (locationName.isNotBlank()) locationName else "Fetching current location...",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
            }

            if (lat != null && lng != null) {
                Text(
                    text = String.format(Locale.US, "Coords: %.5f, %.5f", lat, lng),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Accuracy: $accuracyLabel",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = accuracyColor
            )

            if (distanceMeters != null) {
                Text(
                    text = "Distance from chamber pin: ${distanceMeters.roundToInt()}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (timestamp.isNotBlank()) {
                Text(
                    text = "Captured: $timestamp",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!gpsError.isNullOrBlank()) {
                Text(
                    text = gpsError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            OutlinedButton(
                onClick = onRefreshClick,
                enabled = !isFetching,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isFetching) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Capturing GPS...")
                } else {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Refresh GPS Location")
                }
            }
        }
    }
}
