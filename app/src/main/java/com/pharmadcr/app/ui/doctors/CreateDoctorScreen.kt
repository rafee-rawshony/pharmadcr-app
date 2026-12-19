package com.pharmadcr.app.ui.doctors

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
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
import java.util.Locale

private sealed interface ActivePicker {
    data object DobPicker : ActivePicker
    data object MarriagePicker : ActivePicker
    data object MorningInstitute : ActivePicker
    data object Degree : ActivePicker
    data object Specialty : ActivePicker
    data object SpecializeDegrees : ActivePicker
    data object Designation : ActivePicker
    data object Territory : ActivePicker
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
    val scrollState = rememberScrollState()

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

    BackHandler(enabled = !uiState.isSubmitting && activeCameraTarget == null) {
        onBackClick()
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                    .verticalScroll(scrollState)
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

            // 1. Doctor Personal Information (Compact Reference Layout)
            CompactSectionContainer(title = "Doctor Personal Information") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (uiState.isPersonalLocked) {
                        Arrangement.SpaceBetween
                    } else {
                        Arrangement.End
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.isPersonalLocked) {
                        TextButton(
                            onClick = viewModel::unlockExistingDoctor,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Locked",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Unlock", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(
                        onClick = viewModel::openLiveSearchDialog,
                        enabled = !uiState.isSubmitting,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search existing doctors",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                CompactOutlinedTextField(
                    value = uiState.fullName,
                    onValueChange = viewModel::onFullNameChange,
                    label = "Name of the Doctor *",
                    readOnly = uiState.isPersonalLocked,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )

                CompactOutlinedTextField(
                    value = uiState.bmdcCode,
                    onValueChange = viewModel::onBmdcCodeChange,
                    label = "BMDC Code",
                    readOnly = uiState.isPersonalLocked,
                    isError = uiState.bmdcError != null,
                    errorMessage = uiState.bmdcError,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )

                CompactOutlinedTextField(
                    value = uiState.phoneNumber,
                    onValueChange = viewModel::onPhoneNumberChange,
                    label = "Phone Number *",
                    readOnly = uiState.isPersonalLocked,
                    isError = uiState.phoneError != null,
                    errorMessage = uiState.phoneError,
                    showErrorIcon = uiState.phoneError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )

                CompactDateRow(
                    label = "Birth Date",
                    selectedValue = uiState.dobDayMonth,
                    enabled = !uiState.isPersonalLocked,
                    onOpenPicker = { activePicker = ActivePicker.DobPicker },
                    onClear = viewModel::clearDob
                )

                CompactDateRow(
                    label = "Marriage Date",
                    selectedValue = uiState.marriageDayMonth,
                    enabled = !uiState.isPersonalLocked,
                    onOpenPicker = { activePicker = ActivePicker.MarriagePicker },
                    onClear = viewModel::clearMarriageDate
                )

                CompactDropdownSelectorBox(
                    label = "Gender *",
                    selectedValue = uiState.gender,
                    options = CreateDoctorDefaults.GENDERS,
                    enabled = !uiState.isPersonalLocked,
                    onOptionSelected = viewModel::onGenderSelected,
                    modifier = Modifier.fillMaxWidth()
                )

                CompactDropdownSelectorBox(
                    label = "Religion *",
                    selectedValue = uiState.religion,
                    options = CreateDoctorDefaults.RELIGIONS,
                    enabled = !uiState.isPersonalLocked,
                    onOptionSelected = viewModel::onReligionSelected,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 2. Doctor Qualification Information (Compact Reference Layout)
            CompactSectionContainer(title = "Doctor Qualification Information") {
                MorningInstituteSelectorBox(
                    value = uiState.morningInstitute,
                    enabled = !uiState.isPersonalLocked,
                    onClick = { activePicker = ActivePicker.MorningInstitute }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !uiState.isPersonalLocked) {
                            viewModel.onQualifiedToggle(!uiState.isQualified)
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.isQualified,
                        onCheckedChange = { viewModel.onQualifiedToggle(it) },
                        enabled = !uiState.isPersonalLocked,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Is A Qualified Doctor",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.isPersonalLocked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                if (uiState.isQualified) {
                    CompactDropdownSelectorBox(
                        label = "Degree *",
                        selectedValue = uiState.degree,
                        options = viewModel.availableDegrees(),
                        onOptionSelected = viewModel::onDegreeSelected,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isPersonalLocked,
                        placeholder = "Select Degree"
                    )
                } else {
                    CompactDialogSelectorBox(
                        label = "Degree *",
                        value = uiState.degree,
                        placeholder = "Select Degree",
                        enabled = !uiState.isPersonalLocked,
                        onClick = { activePicker = ActivePicker.Degree }
                    )
                }

                if (uiState.isQualified) {
                    // Cascading qualified flow: Degree -> Specialized Degrees (max 2) -> Speciality (single).
                    CompactDialogSelectorBox(
                        label = "Specialized Degrees",
                        value = uiState.specializeDegrees.joinToString(", "),
                        placeholder = if (uiState.degree.isBlank()) {
                            "Select Degree first"
                        } else {
                            "Select Specialized Degrees (Max 2)"
                        },
                        enabled = !uiState.isPersonalLocked && uiState.degree.isNotBlank(),
                        onClick = { activePicker = ActivePicker.SpecializeDegrees }
                    )

                    CompactDialogSelectorBox(
                        label = "Speciality",
                        value = uiState.specialty,
                        placeholder = if (uiState.degree.isBlank()) {
                            "Select Degree first"
                        } else {
                            "Select Speciality"
                        },
                        enabled = !uiState.isPersonalLocked && uiState.degree.isNotBlank(),
                        onClick = { activePicker = ActivePicker.Specialty }
                    )
                }

                CompactDialogSelectorBox(
                    label = "Designation *",
                    value = uiState.designation,
                    placeholder = "Select Designation",
                    enabled = !uiState.isPersonalLocked,
                    onClick = { activePicker = ActivePicker.Designation }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Class : ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = uiState.doctorClass,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 3. Full-Width Check Duplicate Doctor Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = viewModel::checkDuplicate,
                    enabled = !uiState.isCheckingDuplicate && !uiState.isSubmitting,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (uiState.isCheckingDuplicate && !uiState.isLiveSearchMode) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking Duplicate Doctor...")
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Assignment,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Check Duplicate Doctor",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                val inlineError = uiState.duplicateInlineError
                if (!inlineError.isNullOrBlank()) {
                    Text(
                        text = inlineError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                } else if (uiState.duplicateChecked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF1B8A4B),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (uiState.existingDoctorId != null) {
                                "Existing doctor selected (#${uiState.existingDoctorId}) — add new chamber below"
                            } else {
                                "Duplicate check passed — ready to add chamber"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. Chamber Information (Compact Wireframe Layout, unlocked after Check Duplicate)
            val chamberEnabled = uiState.duplicateChecked && uiState.isChamberUnlocked
            CompactSectionContainer(title = "Chamber Information") {
                if (!chamberEnabled) {
                    Text(
                        text = "Please tap Check Duplicate Doctor first to unlock Chamber Information",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                CompactDropdownSelectorBox(
                    label = "Chamber Type *",
                    selectedValue = uiState.chamberType,
                    options = CreateDoctorDefaults.CHAMBER_TYPES,
                    onOptionSelected = viewModel::onChamberTypeSelected,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = chamberEnabled,
                    placeholder = "Select"
                )

                CompactChamberNameRow(
                    value = uiState.chamberName,
                    onValueChange = viewModel::onChamberNameChange,
                    enabled = chamberEnabled,
                    onOpenChamberList = { showExistingChambersDialog = true }
                )

                uiState.duplicateChamberWarning?.let { warning ->
                    Text(
                        text = warning,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB26A00),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }

                CompactOutlinedTextField(
                    value = uiState.chamberAddress,
                    onValueChange = viewModel::onChamberAddressChange,
                    label = "Address *",
                    enabled = chamberEnabled,
                    readOnly = !chamberEnabled,
                    modifier = Modifier.fillMaxWidth()
                )

                CompactOutlinedTextField(
                    value = uiState.chamberPhone,
                    onValueChange = viewModel::onChamberPhoneChange,
                    label = "Chamber Phone Number *",
                    enabled = chamberEnabled,
                    readOnly = !chamberEnabled,
                    isError = uiState.chamberPhoneError != null,
                    errorMessage = uiState.chamberPhoneError,
                    showErrorIcon = uiState.chamberPhoneError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )

                CompactDropdownSelectorBox(
                    label = "Work Location *",
                    selectedValue = uiState.workLocation,
                    options = CreateDoctorDefaults.WORK_LOCATIONS,
                    onOptionSelected = viewModel::onWorkLocationSelected,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = chamberEnabled,
                    placeholder = "Select"
                )

                CompactDialogSelectorBox(
                    label = "Territory *",
                    value = uiState.selectedTerritoryName,
                    placeholder = "Select Territory",
                    enabled = chamberEnabled,
                    onClick = { activePicker = ActivePicker.Territory },
                    showDropdownArrow = true
                )

                // Visiting Shift must be selected first, then Visiting Days multi-select.
                CompactDropdownSelectorBox(
                    label = "Visiting Shift *",
                    selectedValue = uiState.visitingShift,
                    options = CreateDoctorDefaults.VISITING_SHIFTS,
                    onOptionSelected = viewModel::onVisitingShiftSelected,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = chamberEnabled,
                    placeholder = "Select Visiting Shift"
                )

                CompactDialogSelectorBox(
                    label = "Visiting Days *",
                    value = uiState.visitingDays.joinToString(", "),
                    placeholder = "-- Select Visiting Day --",
                    enabled = chamberEnabled && uiState.visitingShift.isNotBlank(),
                    onClick = { activePicker = ActivePicker.VisitingDays }
                )

                CompactOutlinedTextField(
                    value = uiState.patientsPerDay,
                    onValueChange = viewModel::onPatientsPerDayChange,
                    label = "Patient Per Day *",
                    enabled = chamberEnabled,
                    readOnly = !chamberEnabled,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Category : ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = uiState.chamberCategory,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 5. Target Brand (Compact Wireframe Layout, unlocked after Check Duplicate)
            val targetBrandEnabled = uiState.duplicateChecked && uiState.isChamberUnlocked
            CompactSectionContainer(title = "Target Brand") {
                if (!targetBrandEnabled) {
                    Text(
                        text = "Please tap Check Duplicate Doctor first to unlock Target Brand",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                uiState.targetBrands.forEachIndexed { index, brand ->
                    val brandLabel = if (index < 3) "Brand ${index + 1}*" else "Brand ${index + 1}"
                    CompactTargetBrandRow(
                        label = brandLabel,
                        selectedBrand = brand,
                        enabled = targetBrandEnabled,
                        onClick = { activePicker = ActivePicker.TargetBrand(index) }
                    )
                }

                val canAddBrand = targetBrandEnabled && uiState.canAddMoreBrandSlot
                val canDeleteBrand = targetBrandEnabled && uiState.canRemoveExtraBrandSlot

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (targetBrandEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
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
                                color = MaterialTheme.colorScheme.onPrimary.copy(
                                    alpha = if (canAddBrand) 1f else 0.45f
                                ),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable(enabled = canAddBrand, onClick = viewModel::addMoreBrandSlot)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Add more brand",
                                        tint = MaterialTheme.colorScheme.primary.copy(
                                            alpha = if (canAddBrand) 1f else 0.55f
                                        ),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onPrimary.copy(
                                    alpha = if (canDeleteBrand) 1f else 0.45f
                                ),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable(
                                        enabled = canDeleteBrand,
                                        onClick = viewModel::removeLastExtraBrandSlot
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Remove last extra brand",
                                        tint = MaterialTheme.colorScheme.primary.copy(
                                            alpha = if (canDeleteBrand) 1f else 0.55f
                                        ),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. GPS, Photos & Notes (Compact Bordered Container)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactGpsStatusBlock(
                        locationName = uiState.gpsLocationName,
                        accuracy = uiState.gpsAccuracy,
                        timestamp = uiState.gpsTimestamp,
                        isFetching = uiState.isFetchingGps,
                        gpsError = uiState.gpsError,
                        onRefreshClick = { requestGpsCapture() }
                    )

                    PhotoCaptureField(
                        fieldTitle = "Name Plate/Signboard View Photo*",
                        label = "Take Nameplate/Signboard Photo",
                        photoPath = uiState.nameplatePhotoPath,
                        onCaptureClick = { launchCamera("NAMEPLATE") },
                        onDeleteClick = viewModel::deleteNameplatePhoto,
                        useCompactSolidButton = true
                    )

                    PhotoCaptureField(
                        fieldTitle = "Visiting Card/RX Pad Photo",
                        label = "Take Visiting Card/RX Pad Photo",
                        photoPath = uiState.visitingCardPhotoPath,
                        onCaptureClick = { launchCamera("VISITING_CARD") },
                        onDeleteClick = viewModel::deleteVisitingCardPhoto,
                        useCompactSolidButton = true
                    )

                    OutlinedTextField(
                        value = uiState.notes,
                        onValueChange = viewModel::onNotesChange,
                        placeholder = {
                            Text(
                                text = "Notes",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        minLines = 1,
                        maxLines = 3,
                        shape = RoundedCornerShape(4.dp),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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
                Button(
                    onClick = {
                        viewModel.clearCapturedPhotos()
                        onBackClick()
                    },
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
                    onClick = viewModel::submitProposal,
                    enabled = uiState.canSubmit,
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

    // --- Reusable Searchable Picker Dialogs ---
    when (val picker = activePicker) {
        ActivePicker.DobPicker -> DayMonthPickerDialog(
            title = "Select Birth Date",
            initialDay = uiState.dobDay,
            initialMonth = uiState.dobMonth,
            onConfirm = { day, month ->
                viewModel.onDobChange(day, month)
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )

        ActivePicker.MarriagePicker -> DayMonthPickerDialog(
            title = "Select Marriage Date",
            initialDay = uiState.marriageDay,
            initialMonth = uiState.marriageMonth,
            onConfirm = { day, month ->
                viewModel.onMarriageDateChange(day, month)
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )

        ActivePicker.MorningInstitute -> SearchableSingleSelectDialog(
            title = "Select Morning Institute",
            items = viewModel.morningInstituteSelectItems(),
            selectedTitle = uiState.morningInstitute,
            onItemSelected = { selected ->
                viewModel.onMorningInstituteSelected(selected.title)
            },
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
            title = "Select Speciality",
            items = viewModel.availableSpecialties(),
            selectedItem = uiState.specialty,
            onItemSelected = viewModel::onSpecialtySelected,
            onDismissRequest = { activePicker = null }
        )

        ActivePicker.SpecializeDegrees -> SearchableMultiSelectDialog(
            title = "Select Specialized Degrees (Max 2)",
            items = viewModel.availableSpecializeDegrees(),
            initialSelected = uiState.specializeDegrees,
            maxSelections = 2,
            maxLimitMessage = "You can select up to 2 specialized degrees",
            exclusiveOption = CreateDoctorDefaults.GENERAL_NONE_SPECIALIZED_DEGREE,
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

        ActivePicker.VisitingDays -> SearchableMultiSelectDialog(
            title = "Select Visiting Days",
            items = CreateDoctorDefaults.VISITING_DAYS,
            initialSelected = uiState.visitingDays,
            onSelectionDone = viewModel::onVisitingDaysSelected,
            onDismissRequest = { activePicker = null }
        )

        is ActivePicker.TargetBrand -> {
            SearchableSingleSelectDialog(
                title = "Select Brand ${picker.index + 1}",
                items = viewModel.targetBrandSelectItems(picker.index),
                selectedTitle = uiState.targetBrands.getOrNull(picker.index),
                onItemSelected = { selected ->
                    viewModel.onTargetBrandSelected(picker.index, selected.title)
                },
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

    // Render camera as a full-screen overlay so the underlying form stays mounted and preserves scroll position.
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
    }
    }
}

@Composable
private fun CompactGpsStatusBlock(
    locationName: String,
    accuracy: Float?,
    timestamp: String,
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
                Text(
                    text = "Capturing GPS...",
                    style = MaterialTheme.typography.labelLarge
                )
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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorMessage: String? = null,
    showErrorIcon: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
        errorBorderColor = MaterialTheme.colorScheme.error,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        errorLabelColor = MaterialTheme.colorScheme.error
    )

    Column(modifier = modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            readOnly = readOnly,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ),
            keyboardOptions = keyboardOptions,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            decorationBox = { innerTextField ->
                OutlinedTextFieldDefaults.DecorationBox(
                    value = value,
                    innerTextField = innerTextField,
                    enabled = enabled,
                    singleLine = true,
                    visualTransformation = VisualTransformation.None,
                    interactionSource = interactionSource,
                    isError = isError,
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingIcon = if (showErrorIcon && isError) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Error,
                                contentDescription = "Invalid input",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        null
                    },
                    colors = colors,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    container = {
                        OutlinedTextFieldDefaults.Container(
                            enabled = enabled,
                            isError = isError,
                            interactionSource = interactionSource,
                            colors = colors,
                            shape = RoundedCornerShape(4.dp)
                        )
                    }
                )
            }
        )
        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 6.dp, top = 2.dp)
            )
        }
    }
}

@Composable
private fun CompactDateRow(
    label: String,
    selectedValue: String,
    enabled: Boolean,
    onOpenPicker: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 36.dp)
            .clickable(enabled = enabled, onClick = onOpenPicker),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (selectedValue.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = 8.dp,
                            end = if (enabled) 2.dp else 8.dp,
                            top = 2.dp,
                            bottom = 2.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedValue,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (enabled) {
                            IconButton(
                                onClick = onClear,
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear $label",
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = onOpenPicker,
            enabled = enabled,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = "Pick $label",
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactDropdownSelectorBox(
    label: String,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "Select"
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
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

@Composable
private fun MorningInstituteSelectorBox(
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Morning Institute Name *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = value.ifBlank { " " },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            IconButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Assignment,
                    contentDescription = "Select Morning Institute",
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
}

@Composable
private fun CompactChamberNameRow(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    onOpenChamberList: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Chamber Name *",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
            onClick = onOpenChamberList,
            enabled = enabled,
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Assignment,
                contentDescription = "Open Chamber List",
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
private fun CompactTargetBrandRow(
    label: String,
    selectedBrand: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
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
private fun CompactDialogSelectorBox(
    label: String,
    value: String,
    placeholder: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDropdownArrow: Boolean = false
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
                if (showDropdownArrow) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayMonthPickerDialog(
    title: String,
    initialDay: String,
    initialMonth: String,
    onConfirm: (day: String, month: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDay by remember(initialDay) { mutableStateOf(initialDay.ifBlank { "1" }) }
    var selectedMonth by remember(initialMonth) {
        mutableStateOf(initialMonth.ifBlank { CreateDoctorDefaults.MONTHS.first() })
    }
    var dayExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = dayExpanded,
                    onExpandedChange = { dayExpanded = !dayExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedDay,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Day") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dayExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = dayExpanded,
                        onDismissRequest = { dayExpanded = false }
                    ) {
                        (1..31).forEach { d ->
                            val dayStr = d.toString()
                            DropdownMenuItem(
                                text = { Text(dayStr) },
                                onClick = {
                                    selectedDay = dayStr
                                    dayExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = monthExpanded,
                    onExpandedChange = { monthExpanded = !monthExpanded },
                    modifier = Modifier.weight(2f)
                ) {
                    OutlinedTextField(
                        value = selectedMonth,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Month") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(monthExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = monthExpanded,
                        onDismissRequest = { monthExpanded = false }
                    ) {
                        CreateDoctorDefaults.MONTHS.forEach { month ->
                            DropdownMenuItem(
                                text = { Text(month) },
                                onClick = {
                                    selectedMonth = month
                                    monthExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedDay, selectedMonth) }) {
                Text("Set")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun normalizeDoctorFilterText(value: String): String {
    return value
        .replace(".", "")
        .replace(" ", "")
        .lowercase()
}

private fun matchesDoctorPopupFilter(doctor: DoctorSearchItemDto, rawQuery: String): Boolean {
    val trimmed = rawQuery.trim()
    if (trimmed.isEmpty()) return true
    val normalizedQuery = normalizeDoctorFilterText(trimmed)
    if (normalizedQuery.isEmpty()) return true

    val searchableFields = listOfNotNull(
        doctor.fullName,
        doctor.phone,
        doctor.morningInstitute,
        doctor.specialty
    )
    return searchableFields.any { field ->
        field.contains(trimmed, ignoreCase = true) ||
            normalizeDoctorFilterText(field).contains(normalizedQuery)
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
    var localFilterQuery by remember(results, isLiveSearch) { mutableStateOf("") }
    var selectedDoctor by remember(results) { mutableStateOf<DoctorSearchItemDto?>(null) }

    val activeQuery = if (isLiveSearch) searchQuery else localFilterQuery
    val displayedResults = remember(results, isLiveSearch, localFilterQuery) {
        if (isLiveSearch || localFilterQuery.isBlank()) {
            results
        } else {
            results.filter { matchesDoctorPopupFilter(it, localFilterQuery) }
        }
    }

    val maxDialogHeight = with(LocalDensity.current) {
        (LocalWindowInfo.current.containerSize.height * 0.82f).toDp()
    }

    Dialog(
        onDismissRequest = onClose,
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
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                // Top compact Search here... input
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
                            if (activeQuery.isEmpty()) {
                                Text(
                                    text = "Search here...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = activeQuery,
                                onValueChange = { next ->
                                    if (isLiveSearch) {
                                        onSearchQueryChange(next)
                                    } else {
                                        localFilterQuery = next
                                    }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (activeQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    if (isLiveSearch) {
                                        onSearchQueryChange("")
                                    } else {
                                        localFilterQuery = ""
                                    }
                                },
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
                    text = "Total : ${displayedResults.size}",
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
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    !errorMessage.isNullOrBlank() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    displayedResults.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Not Found",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isLiveSearch) {
                                    "No matching doctor found."
                                } else {
                                    "No matching doctor found. Tap Close to continue creating this new doctor."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(displayedResults, key = { it.doctorId }) { doctor ->
                                val isSelected = selectedDoctor?.doctorId == doctor.doctorId
                                val displayName = doctor.fullName.orEmpty().trim().uppercase().let { raw ->
                                    when {
                                        raw.isEmpty() -> "DR."
                                        raw.startsWith("DR.") -> raw
                                        else -> "DR. $raw"
                                    }
                                }
                                val idAndClass = listOfNotNull(
                                    "ID: ${doctor.doctorId}",
                                    doctor.doctorClass?.takeIf { it.isNotBlank() }?.let { "Class: $it" }
                                ).joinToString(" • ")
                                val metaLine = listOfNotNull(
                                    doctor.designation?.takeIf { it.isNotBlank() }?.let { "Desig: $it" },
                                    doctor.specialty?.takeIf { it.isNotBlank() }?.let { "Speciality: $it" },
                                    doctor.degree?.takeIf { it.isNotBlank() }?.let { "Degree: $it" }
                                ).joinToString(", ")
                                val instituteName = doctor.morningInstitute?.takeIf { it.isNotBlank() }
                                val phoneAndBmdc = listOfNotNull(
                                    doctor.phone?.takeIf { it.isNotBlank() }?.let { "Phone: $it" },
                                    doctor.bmdcRegNo?.takeIf { it.isNotBlank() }?.let { "BMDC: $it" }
                                ).joinToString(" • ")
                                val chambersSummary = doctor.chambers.orEmpty()
                                    .mapNotNull { chamber ->
                                        val cName = chamber.chamberName?.takeIf { it.isNotBlank() }
                                            ?: return@mapNotNull null
                                        val tName = chamber.territoryName?.takeIf { it.isNotBlank() }
                                        if (tName != null) "$cName ($tName)" else cName
                                    }
                                    .joinToString(", ")

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    tonalElevation = 1.dp,
                                    shadowElevation = if (isSelected) 3.dp else 1.dp,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) {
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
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
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = if (isSelected) {
                                                    Icons.Filled.CheckCircle
                                                } else {
                                                    Icons.Outlined.Check
                                                },
                                                contentDescription = if (isSelected) "Selected" else "Select doctor",
                                                tint = if (isSelected) {
                                                    Color(0xFF1B8A4B)
                                                } else {
                                                    Color(0xFF1B8A4B).copy(alpha = 0.65f)
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Text(
                                            text = idAndClass,
                                            style = MaterialTheme.typography.bodySmall,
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

                                        if (instituteName != null) {
                                            Text(
                                                text = "Inst: $instituteName",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                            )
                                        }

                                        if (phoneAndBmdc.isNotBlank()) {
                                            Text(
                                                text = phoneAndBmdc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        if (chambersSummary.isNotBlank()) {
                                            Text(
                                                text = "Chambers: $chambersSummary",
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onClose,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Button(
                        onClick = { selectedDoctor?.let(onDone) },
                        enabled = selectedDoctor != null,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExistingChambersDialog(
    chambers: List<DoctorChamberDto>,
    onSelectChamber: (DoctorChamberDto) -> Unit,
    onCreateNewChamber: () -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredChambers = remember(chambers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            chambers
        } else {
            chambers.filter { chamber ->
                chamber.chamberName?.contains(q, ignoreCase = true) == true ||
                    chamber.chamberAddress?.contains(q, ignoreCase = true) == true ||
                    chamber.territoryName?.contains(q, ignoreCase = true) == true
            }
        }
    }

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
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Chamber List",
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
                            contentDescription = "Search chambers",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search here...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Count: ${filteredChambers.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 10.dp)
                )

                if (filteredChambers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (chambers.isEmpty()) {
                                "No existing chambers found for this doctor"
                            } else {
                                "No matching chambers"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredChambers) { chamber ->
                            val statusText = chamber.status?.trim()?.uppercase().orEmpty()
                            val isApproved = statusText == "APPROVED"

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                shadowElevation = 1.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = chamber.chamberName?.takeIf { it.isNotBlank() }
                                                ?: "Chamber #${chamber.chamberId}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (statusText.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isApproved) {
                                                    Color(0xFF1B8A4B).copy(alpha = 0.14f)
                                                } else {
                                                    Color(0xFFB26A00).copy(alpha = 0.14f)
                                                }
                                            ) {
                                                Text(
                                                    text = statusText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isApproved) {
                                                        Color(0xFF1B8A4B)
                                                    } else {
                                                        Color(0xFFB26A00)
                                                    },
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    chamber.chamberAddress?.takeIf { it.isNotBlank() }?.let { addr ->
                                        Text(
                                            text = "Address: $addr",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    chamber.territoryName?.takeIf { it.isNotBlank() }?.let { territory ->
                                        Text(
                                            text = "Territory: $territory",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    chamber.visitingShift?.takeIf { it.isNotBlank() }?.let { shift ->
                                        Text(
                                            text = "Shift: $shift",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Button(
                                            onClick = { onSelectChamber(chamber) },
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text(
                                                text = "Add Chamber",
                                                style = MaterialTheme.typography.labelMedium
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
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCreateNewChamber,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text(
                            text = "Create New Chamber",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(0.75f)
                            .height(40.dp)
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
