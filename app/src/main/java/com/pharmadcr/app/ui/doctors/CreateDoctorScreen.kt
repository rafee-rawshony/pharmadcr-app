package com.pharmadcr.app.ui.doctors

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
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pharmadcr.app.data.remote.dto.DoctorChamberDto
import com.pharmadcr.app.data.remote.dto.DoctorSearchItemDto
import com.pharmadcr.app.ui.camera.InAppCameraScreen
import com.pharmadcr.app.ui.components.PhotoCaptureField
import com.pharmadcr.app.ui.components.SearchableMultiSelectDialog
import com.pharmadcr.app.ui.components.SearchableSingleSelectDialog
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface ActivePicker {
    data object DobMonth : ActivePicker
    data object MarriageMonth : ActivePicker
    data object Gender : ActivePicker
    data object Religion : ActivePicker
    data object MorningInstitute : ActivePicker
    data object Degree : ActivePicker
    data object Specialty : ActivePicker
    data object SpecializeDegrees : ActivePicker
    data object Designation : ActivePicker
    data object ChamberType : ActivePicker
    data object Territory : ActivePicker
    data object VisitingShift : ActivePicker
    data object VisitingDays : ActivePicker
    data class TargetBrand(val index: Int) : ActivePicker
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateDoctorScreen(
    viewModel: CreateDoctorViewModel,
    onBackClick: () -> Unit,
    onDoctorSubmitted: (String) -> Unit,
    onOpenCamera: ((target: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var activePicker by remember { mutableStateOf<ActivePicker?>(null) }
    var showExistingChambersDialog by remember { mutableStateOf(false) }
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
            onDoctorSubmitted(msg)
        }
    }

    fun launchCamera(target: String) {
        if (onOpenCamera != null) {
            onOpenCamera(target)
        } else {
            activeCameraTarget = target
        }
    }

    if (activeCameraTarget != null) {
        val isNameplate = activeCameraTarget == "NAMEPLATE"
        InAppCameraScreen(
            title = if (isNameplate) "Capture Nameplate" else "Capture Visiting Card / RX Pad",
            hintText = if (isNameplate) {
                "Capture a clear photo of the doctor's chamber nameplate"
            } else {
                "Capture visiting card or prescription pad (optional)"
            },
            onPhotoCaptured = { path ->
                if (isNameplate) {
                    viewModel.onNameplatePhotoCaptured(path)
                } else {
                    viewModel.onVisitingCardPhotoCaptured(path)
                }
                activeCameraTarget = null
            },
            onCloseClick = { activeCameraTarget = null }
        )
        return
    }

    BackHandler(enabled = !uiState.isSubmitting) {
        onBackClick()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Create a Doctor",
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

            // 1. Doctor Personal Information
            SectionCard(
                title = "Doctor Personal Information",
                trailing = {
                    if (uiState.isPersonalLocked) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Locked",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = viewModel::unlockExistingDoctor) {
                                Text("Unlock")
                            }
                        }
                    }
                }
            ) {
                OutlinedTextField(
                    value = uiState.fullName,
                    onValueChange = viewModel::onFullNameChange,
                    label = { Text("Doctor Name *") },
                    readOnly = uiState.isPersonalLocked,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    trailingIcon = {
                        IconButton(
                            onClick = viewModel::openLiveSearchDialog,
                            enabled = !uiState.isSubmitting
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search existing doctors")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.bmdcCode,
                    onValueChange = viewModel::onBmdcCodeChange,
                    label = {
                        Text(if (uiState.isQualified) "BMDC Code *" else "BMDC Code (Optional)")
                    },
                    readOnly = uiState.isPersonalLocked,
                    singleLine = true,
                    isError = uiState.bmdcError != null,
                    supportingText = uiState.bmdcError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.phoneNumber,
                    onValueChange = viewModel::onPhoneNumberChange,
                    label = { Text("Phone Number *") },
                    readOnly = uiState.isPersonalLocked,
                    singleLine = true,
                    isError = uiState.phoneError != null,
                    supportingText = uiState.phoneError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )

                DayMonthPickerRow(
                    label = "Date of Birth (Optional)",
                    day = uiState.dobDay,
                    month = uiState.dobMonth,
                    enabled = !uiState.isPersonalLocked,
                    onDayChange = { newDay -> viewModel.onDobChange(newDay, uiState.dobMonth) },
                    onMonthClick = { activePicker = ActivePicker.DobMonth }
                )

                DayMonthPickerRow(
                    label = "Marriage Date (Optional)",
                    day = uiState.marriageDay,
                    month = uiState.marriageMonth,
                    enabled = !uiState.isPersonalLocked,
                    onDayChange = { newDay -> viewModel.onMarriageDateChange(newDay, uiState.marriageMonth) },
                    onMonthClick = { activePicker = ActivePicker.MarriageMonth }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PickerTextField(
                        label = "Gender (Optional)",
                        value = uiState.gender,
                        enabled = !uiState.isPersonalLocked,
                        onClick = { activePicker = ActivePicker.Gender },
                        modifier = Modifier.weight(1f)
                    )
                    PickerTextField(
                        label = "Religion (Optional)",
                        value = uiState.religion,
                        enabled = !uiState.isPersonalLocked,
                        onClick = { activePicker = ActivePicker.Religion },
                        modifier = Modifier.weight(1f)
                    )
                }

                PickerTextField(
                    label = "Morning Institute (Optional)",
                    value = uiState.morningInstitute,
                    enabled = !uiState.isPersonalLocked,
                    onClick = { activePicker = ActivePicker.MorningInstitute },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 2. Doctor Qualification Information
            SectionCard(
                title = "Doctor Qualification Information",
                trailing = {
                    ClassificationBadge(label = "Class: ${uiState.doctorClass}")
                }
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = uiState.isQualified,
                        onClick = { viewModel.onQualifiedToggle(true) },
                        enabled = !uiState.isPersonalLocked,
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Qualified")
                    }
                    SegmentedButton(
                        selected = !uiState.isQualified,
                        onClick = { viewModel.onQualifiedToggle(false) },
                        enabled = !uiState.isPersonalLocked,
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Non-Qualified")
                    }
                }

                PickerTextField(
                    label = "Degree *",
                    value = uiState.degree,
                    enabled = !uiState.isPersonalLocked,
                    onClick = { activePicker = ActivePicker.Degree },
                    modifier = Modifier.fillMaxWidth()
                )

                if (uiState.isQualified) {
                    // Specialty appears above Specialize Degree per qualification flow requirements.
                    PickerTextField(
                        label = "Specialty *",
                        value = uiState.specialty,
                        enabled = !uiState.isPersonalLocked,
                        onClick = { activePicker = ActivePicker.Specialty },
                        modifier = Modifier.fillMaxWidth()
                    )

                    PickerTextField(
                        label = "Specialize Degree (Optional)",
                        value = uiState.specializeDegrees.joinToString(", "),
                        enabled = !uiState.isPersonalLocked,
                        onClick = { activePicker = ActivePicker.SpecializeDegrees },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                PickerTextField(
                    label = "Designation *",
                    value = uiState.designation,
                    enabled = !uiState.isPersonalLocked,
                    onClick = { activePicker = ActivePicker.Designation },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Mandatory Check Duplicate Button
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = viewModel::checkDuplicate,
                    enabled = !uiState.isCheckingDuplicate && !uiState.isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (uiState.isCheckingDuplicate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking Duplicates...")
                    } else {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (uiState.duplicateChecked) "Duplicate Checked (Re-check)" else "Check Duplicate *"
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.duplicateChecked) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.WarningAmber
                        },
                        contentDescription = null,
                        tint = if (uiState.duplicateChecked) {
                            Color(0xFF1B8A4B)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            uiState.existingDoctorId != null ->
                                "Adding new chamber to existing doctor (#${uiState.existingDoctorId})."
                            uiState.duplicateChecked ->
                                "Duplicate check completed. Chamber section unlocked."
                            else ->
                                "Run Check Duplicate to unlock Chamber Information and Submit."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4. Chamber Information (unlocked after Check Duplicate)
            SectionCard(
                title = "Chamber Information",
                trailing = {
                    if (uiState.chamberCategory.isNotBlank()) {
                        ClassificationBadge(label = "Category: ${uiState.chamberCategory}")
                    }
                }
            ) {
                if (!uiState.isChamberUnlocked) {
                    Text(
                        text = "Complete Check Duplicate above to unlock Chamber Information.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    PickerTextField(
                        label = "Chamber Type *",
                        value = uiState.chamberType,
                        onClick = { activePicker = ActivePicker.ChamberType },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.chamberName,
                        onValueChange = viewModel::onChamberNameChange,
                        label = { Text("Chamber Name *") },
                        singleLine = true,
                        trailingIcon = if (uiState.existingChambers.isNotEmpty() || uiState.existingDoctorId != null) {
                            {
                                IconButton(onClick = { showExistingChambersDialog = true }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                        contentDescription = "View existing chambers"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.chamberAddress,
                        onValueChange = viewModel::onChamberAddressChange,
                        label = { Text("Chamber Address *") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.chamberPhone,
                        onValueChange = viewModel::onChamberPhoneChange,
                        label = { Text("Chamber Phone (Optional)") },
                        singleLine = true,
                        isError = uiState.chamberPhoneError != null,
                        supportingText = uiState.chamberPhoneError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.workLocation,
                        onValueChange = viewModel::onWorkLocationChange,
                        label = { Text("Work Location (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    PickerTextField(
                        label = "Territory *",
                        value = uiState.selectedTerritoryName,
                        onClick = { activePicker = ActivePicker.Territory },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Visiting Shift must be selected first, then Visiting Days multi-select.
                    PickerTextField(
                        label = "Visiting Shift *",
                        value = uiState.visitingShift,
                        onClick = { activePicker = ActivePicker.VisitingShift },
                        modifier = Modifier.fillMaxWidth()
                    )

                    PickerTextField(
                        label = "Visiting Days *",
                        value = uiState.visitingDays.joinToString(", "),
                        enabled = uiState.visitingShift.isNotBlank(),
                        placeholder = if (uiState.visitingShift.isBlank()) "Select Visiting Shift first" else "",
                        onClick = { activePicker = ActivePicker.VisitingDays },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.patientsPerDay,
                        onValueChange = viewModel::onPatientsPerDayChange,
                        label = { Text("Patients Per Day *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            Text("0–10: Category C | 11–20: Category B | 21+: Category A")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 5. Target Brand
            SectionCard(title = "Target Brand") {
                uiState.targetBrands.forEachIndexed { index, brand ->
                    PickerTextField(
                        label = "Brand ${index + 1}",
                        value = brand,
                        onClick = { activePicker = ActivePicker.TargetBrand(index) },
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

            // 6. GPS, Photos & Submit
            SectionCard(title = "GPS Verification & Photos") {
                GpsStatusCard(
                    locationName = uiState.gpsLocationName,
                    lat = uiState.gpsLat,
                    lng = uiState.gpsLng,
                    accuracy = uiState.gpsAccuracy,
                    timestamp = uiState.gpsTimestamp,
                    isFetching = uiState.isFetchingGps,
                    gpsError = uiState.gpsError,
                    onRefreshClick = { requestGpsCapture() }
                )

                PhotoCaptureField(
                    label = "Capture Nameplate Photo *",
                    photoPath = uiState.nameplatePhotoPath,
                    onCaptureClick = { launchCamera("NAMEPLATE") },
                    onDeleteClick = viewModel::deleteNameplatePhoto
                )

                PhotoCaptureField(
                    label = "Capture Visiting Card / RX Pad (Optional)",
                    photoPath = uiState.visitingCardPhotoPath,
                    onCaptureClick = { launchCamera("VISITING_CARD") },
                    onDeleteClick = viewModel::deleteVisitingCardPhoto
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
                    onClick = viewModel::submitProposal,
                    enabled = uiState.canSubmit,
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
                        Text("Submit")
                    }
                }
            }
        }
    }

    // --- Reusable Searchable Picker Dialogs ---
    when (val picker = activePicker) {
        ActivePicker.DobMonth -> SearchableSingleSelectDialog(
            title = "Select Birth Month",
            items = CreateDoctorDefaults.MONTHS,
            selectedItem = uiState.dobMonth,
            onItemSelected = { viewModel.onDobChange(uiState.dobDay, it) },
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.MarriageMonth -> SearchableSingleSelectDialog(
            title = "Select Marriage Month",
            items = CreateDoctorDefaults.MONTHS,
            selectedItem = uiState.marriageMonth,
            onItemSelected = { viewModel.onMarriageDateChange(uiState.marriageDay, it) },
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.Gender -> SearchableSingleSelectDialog(
            title = "Select Gender",
            items = CreateDoctorDefaults.GENDERS,
            selectedItem = uiState.gender,
            onItemSelected = viewModel::onGenderSelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.Religion -> SearchableSingleSelectDialog(
            title = "Select Religion",
            items = CreateDoctorDefaults.RELIGIONS,
            selectedItem = uiState.religion,
            onItemSelected = viewModel::onReligionSelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.MorningInstitute -> SearchableSingleSelectDialog(
            title = "Select Morning Institute",
            items = uiState.morningInstitutes.map { it.displayName },
            selectedItem = uiState.morningInstitute,
            onItemSelected = viewModel::onMorningInstituteSelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.Degree -> SearchableSingleSelectDialog(
            title = "Select Degree",
            items = viewModel.availableDegrees(),
            selectedItem = uiState.degree,
            onItemSelected = viewModel::onDegreeSelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.Specialty -> SearchableSingleSelectDialog(
            title = "Select Specialty",
            items = viewModel.availableSpecialties(),
            selectedItem = uiState.specialty,
            onItemSelected = viewModel::onSpecialtySelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.SpecializeDegrees -> SearchableMultiSelectDialog(
            title = "Select Specialize Degrees",
            items = viewModel.availableSpecializeDegrees(),
            initialSelected = uiState.specializeDegrees,
            onSelectionDone = viewModel::onSpecializeDegreesSelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.Designation -> SearchableSingleSelectDialog(
            title = "Select Designation",
            items = viewModel.availableDesignations(),
            selectedItem = uiState.designation,
            onItemSelected = viewModel::onDesignationSelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.ChamberType -> SearchableSingleSelectDialog(
            title = "Select Chamber Type",
            items = CreateDoctorDefaults.CHAMBER_TYPES,
            selectedItem = uiState.chamberType,
            onItemSelected = viewModel::onChamberTypeSelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.Territory -> {
            val territoryOptions = uiState.territories.map { it.displayName }
            SearchableSingleSelectDialog(
                title = "Select Territory",
                items = territoryOptions,
                selectedItem = uiState.selectedTerritoryName,
                onItemSelected = { selectedName ->
                    val match = uiState.territories.firstOrNull { it.displayName == selectedName }
                    if (match != null) viewModel.onTerritorySelected(match)
                },
                onDismissRequest = { activePicker = null }
            )
        }

        ActivePicker.VisitingShift -> SearchableSingleSelectDialog(
            title = "Select Visiting Shift",
            items = CreateDoctorDefaults.VISITING_SHIFTS,
            selectedItem = uiState.visitingShift,
            onItemSelected = viewModel::onVisitingShiftSelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.VisitingDays -> SearchableMultiSelectDialog(
            title = "Select Visiting Days",
            items = CreateDoctorDefaults.VISITING_DAYS,
            initialSelected = uiState.visitingDays,
            onSelectionDone = viewModel::onVisitingDaysSelected,
            onDismissRequest = { activePicker = null }
        )

        is ActivePicker.TargetBrand -> {
            val productNames = uiState.products.map { it.displayName }.distinct()
            SearchableSingleSelectDialog(
                title = "Select Brand ${picker.index + 1}",
                items = productNames,
                selectedItem = uiState.targetBrands.getOrNull(picker.index),
                onItemSelected = { viewModel.onTargetBrandSelected(picker.index, it) },
                onDismissRequest = { activePicker = null }
            )
        }

        null -> Unit
    }

    // --- Duplicate Check / Live Name Search Popup ---
    if (uiState.showDuplicateDialog) {
        DuplicateDoctorResultsDialog(
            isLiveSearch = uiState.isLiveSearchMode,
            searchQuery = uiState.liveSearchQuery,
            onSearchQueryChange = viewModel::searchLiveDoctors,
            isLoading = uiState.isCheckingDuplicate,
            errorMessage = uiState.duplicateSearchError,
            results = uiState.duplicateResults,
            onDone = viewModel::confirmExistingDoctor,
            onClose = viewModel::closeDuplicateDialog
        )
    }

    // --- Existing Chambers Popup ---
    if (showExistingChambersDialog) {
        ExistingChambersDialog(
            chambers = uiState.existingChambers,
            onSelectChamber = { chamber ->
                viewModel.selectExistingChamberForReference(chamber)
                showExistingChambersDialog = false
            },
            onCreateNewChamber = {
                viewModel.startNewChamberEntry()
                showExistingChambersDialog = false
            },
            onDismiss = { showExistingChambersDialog = false }
        )
    }
}

@Composable
private fun SectionCard(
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
private fun ClassificationBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PickerTextField(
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
private fun DayMonthPickerRow(
    label: String,
    day: String,
    month: String,
    enabled: Boolean,
    onDayChange: (String) -> Unit,
    onMonthClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = day,
                onValueChange = onDayChange,
                label = { Text("Day") },
                enabled = enabled,
                readOnly = !enabled,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            PickerTextField(
                label = "Month",
                value = month,
                enabled = enabled,
                onClick = onMonthClick,
                modifier = Modifier.weight(2f)
            )
        }
    }
}

@Composable
private fun GpsStatusCard(
    locationName: String,
    lat: Double?,
    lng: Double?,
    accuracy: Float?,
    timestamp: String,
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
                    text = if (locationName.isNotBlank()) locationName else "Fetching chamber location...",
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

@Composable
private fun DuplicateDoctorResultsDialog(
    isLiveSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    results: List<DoctorSearchItemDto>,
    onDone: (DoctorSearchItemDto) -> Unit,
    onClose: () -> Unit
) {
    var selectedDoctor by remember(results) { mutableStateOf<DoctorSearchItemDto?>(null) }

    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(
                text = if (isLiveSearch) "Search Existing Doctors" else "Duplicate Check Results",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isLiveSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        placeholder = { Text("Type doctor name, phone, or BMDC...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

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

                    results.isEmpty() -> {
                        Text(
                            text = if (isLiveSearch) {
                                "No matching doctors found. Tap Close to continue creating a new doctor."
                            } else {
                                "No duplicates found. Tap Close to unlock Chamber Information and create a new doctor."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> {
                        Text(
                            text = "Select a doctor and tap Done to add a new chamber, or tap Close to continue as new:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(results, key = { it.doctorId }) { doctor ->
                                val isSelected = selectedDoctor?.doctorId == doctor.doctorId
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedDoctor = doctor }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = doctor.fullName ?: "Unnamed Doctor",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val meta = listOfNotNull(
                                            doctor.degree?.takeIf { it.isNotBlank() },
                                            doctor.specialty?.takeIf { it.isNotBlank() },
                                            doctor.bmdcRegNo?.takeIf { it.isNotBlank() }?.let { "BMDC: $it" }
                                        ).joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        val contact = listOfNotNull(
                                            doctor.phone?.takeIf { it.isNotBlank() },
                                            "${doctor.chambers?.size ?: 0} chamber(s)"
                                        ).joinToString(" • ")
                                        Text(
                                            text = contact,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedDoctor?.let(onDone) },
                enabled = selectedDoctor != null
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onClose) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun ExistingChambersDialog(
    chambers: List<DoctorChamberDto>,
    onSelectChamber: (DoctorChamberDto) -> Unit,
    onCreateNewChamber: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Existing Chambers",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (chambers.isEmpty()) {
                    Text(
                        text = "No existing chambers recorded for this doctor yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(chambers) { chamber ->
                            Card(
                                onClick = { onSelectChamber(chamber) },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                        Text(
                                            text = "Add Chamber",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    chamber.chamberAddress?.takeIf { it.isNotBlank() }?.let { addr ->
                                        Text(
                                            text = addr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val details = listOfNotNull(
                                        chamber.visitingShift?.takeIf { it.isNotBlank() },
                                        chamber.chamberCategory?.takeIf { it.isNotBlank() }?.let { "Cat $it" },
                                        chamber.status?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (details.isNotBlank()) {
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Button(
                    onClick = onCreateNewChamber,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create New Chamber")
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
