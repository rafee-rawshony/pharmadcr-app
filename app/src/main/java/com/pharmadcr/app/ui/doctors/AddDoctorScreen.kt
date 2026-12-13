package com.pharmadcr.app.ui.doctors

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pharmadcr.app.ui.camera.InAppCameraScreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddDoctorScreen(
    addDoctorViewModel: AddDoctorViewModel,
    onBackClick: () -> Unit,
    onDoctorSubmitted: (String) -> Unit
) {
    val context = LocalContext.current
    val uiState by addDoctorViewModel.uiState.collectAsState()
    val pendingTasks by addDoctorViewModel.pendingTasks.collectAsState()

    var showCamera by remember { mutableStateOf(false) }

    val specialtyOptions = remember(uiState.degree) {
        DoctorFormOptions.specialtiesForDegree(uiState.degree)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            addDoctorViewModel.captureChamberGps()
        } else {
            addDoctorViewModel.setGpsPermissionDenied()
        }
    }

    fun requestChamberGps() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            addDoctorViewModel.captureChamberGps()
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
        addDoctorViewModel.resetForm()
        requestChamberGps()
    }

    if (showCamera) {
        InAppCameraScreen(
            title = "Chamber Nameplate",
            hintText = "Align the doctor's chamber nameplate clearly inside frame",
            onPhotoCaptured = { path ->
                addDoctorViewModel.onNameplatePhotoCaptured(path)
                showCamera = false
            },
            onCloseClick = { showCamera = false }
        )
        return
    }

    BackHandler(enabled = !uiState.isSubmitting) {
        addDoctorViewModel.resetForm()
        onBackClick()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add New Doctor") },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            addDoctorViewModel.resetForm()
                            onBackClick()
                        },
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
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Doctor Basic Information
            Text(
                text = "Doctor Information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = uiState.fullName,
                onValueChange = addDoctorViewModel::onFullNameChange,
                label = { Text("Doctor Full Name *") },
                placeholder = { Text("SHAFIQUL ISLAM") },
                prefix = {
                    Text(
                        text = "Dr. ",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.bmdcRegNo,
                onValueChange = addDoctorViewModel::onBmdcRegNoChange,
                label = { Text("BMDC Reg No *") },
                placeholder = { Text("A-61234") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelectorField(
                label = "Degree *",
                selectedValue = uiState.degree,
                options = DoctorFormOptions.DEGREES,
                onOptionSelected = addDoctorViewModel::onDegreeChange
            )

            DropdownSelectorField(
                label = "Specialty *",
                selectedValue = uiState.selectedSpecialty,
                options = specialtyOptions,
                onOptionSelected = addDoctorViewModel::onSpecialtyChange
            )

            // Doctor Category (Auto-selected by Specialty; read-only)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Doctor Category",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DoctorFormOptions.DOCTOR_CLASSES.forEach { classOption ->
                        FilterChip(
                            selected = uiState.doctorClass == classOption,
                            onClick = {},
                            label = { Text(classOption) }
                        )
                    }
                }
            }

            HorizontalDivider()

            // 2. Chamber Address & Live GPS
            Text(
                text = "Chamber Address & Location",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            DropdownSelectorField(
                label = "Division *",
                selectedValue = uiState.division,
                placeholder = "Select Division",
                options = DoctorFormOptions.DIVISIONS,
                onOptionSelected = addDoctorViewModel::onDivisionChange
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.district,
                    onValueChange = addDoctorViewModel::onDistrictChange,
                    label = { Text("District / City *") },
                    placeholder = { Text("e.g. Dhaka") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = uiState.thana,
                    onValueChange = addDoctorViewModel::onThanaChange,
                    label = { Text("Thana / Area *") },
                    placeholder = { Text("e.g. Uttara") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = uiState.streetAddress,
                onValueChange = addDoctorViewModel::onStreetAddressChange,
                label = { Text("House / Road / Market / Chamber *") },
                placeholder = { Text("e.g. House 52, Garib-E-Newaz Avenue, Sector 11") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.hospitalName,
                onValueChange = addDoctorViewModel::onHospitalNameChange,
                label = { Text("Hospital / Diagnostic Centre") },
                placeholder = { Text("e.g. Ibn Sina Diagnostic Centre") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.visitingDaysHours,
                onValueChange = addDoctorViewModel::onVisitingDaysHoursChange,
                label = { Text("Visiting Days & Hours") },
                placeholder = { Text("e.g. Sat-Thu 5:00 PM - 9:00 PM") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            ChamberGpsCard(
                uiState = uiState,
                onRefreshClick = ::requestChamberGps
            )

            HorizontalDivider()

            // 3. Chamber Nameplate Photo
            NameplateCaptureCard(
                photoPath = uiState.nameplatePhotoPath,
                onCaptureClick = { showCamera = true }
            )

            HorizontalDivider()

            // 4. Contact & Personal Details
            Text(
                text = "Contact & Personal Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = uiState.mobile,
                onValueChange = addDoctorViewModel::onMobileChange,
                label = { Text("Doctor Mobile") },
                placeholder = { Text("017XXXXXXXX") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.assistantName,
                    onValueChange = addDoctorViewModel::onAssistantNameChange,
                    label = { Text("Assistant Name") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = uiState.assistantMobile,
                    onValueChange = addDoctorViewModel::onAssistantMobileChange,
                    label = { Text("Assistant Mobile") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Date of Birth",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.dobDay,
                    onValueChange = addDoctorViewModel::onDobDayChange,
                    label = { Text("Date (1-31)") },
                    placeholder = { Text("14") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.38f)
                )

                Box(modifier = Modifier.weight(0.62f)) {
                    DropdownSelectorField(
                        label = "Month",
                        selectedValue = uiState.dobMonth,
                        placeholder = "Select Month",
                        options = DoctorFormOptions.MONTHS,
                        onOptionSelected = addDoctorViewModel::onDobMonthChange
                    )
                }
            }

            Text(
                text = "Anniversary Date",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.anniversaryDay,
                    onValueChange = addDoctorViewModel::onAnniversaryDayChange,
                    label = { Text("Date (1-31)") },
                    placeholder = { Text("20") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.38f)
                )

                Box(modifier = Modifier.weight(0.62f)) {
                    DropdownSelectorField(
                        label = "Month",
                        selectedValue = uiState.anniversaryMonth,
                        placeholder = "Select Month",
                        options = DoctorFormOptions.MONTHS,
                        onOptionSelected = addDoctorViewModel::onAnniversaryMonthChange
                    )
                }
            }

            if (pendingTasks.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Link to Assigned Discovery Task",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pendingTasks.forEach { task ->
                        FilterChip(
                            selected = uiState.selectedTaskId == task.taskId,
                            onClick = {
                                val next = if (uiState.selectedTaskId == task.taskId) null else task.taskId
                                addDoctorViewModel.selectTask(next)
                            },
                            label = { Text(task.title) }
                        )
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                Text(
                    text = uiState.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = { addDoctorViewModel.submitDoctor(onSuccess = onDoctorSubmitted) },
                enabled = !uiState.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text("Submit Doctor for Approval", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DropdownSelectorField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    placeholder: String = ""
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder) }
            } else {
                null
            },
            trailingIcon = {
                Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select $label")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ChamberGpsCard(
    uiState: AddDoctorUiState,
    onRefreshClick: () -> Unit
) {
    val containerColor = when {
        uiState.gpsReading != null -> MaterialTheme.colorScheme.primaryContainer
        uiState.gpsError != null -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    uiState.isFetchingGps -> {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    }
                    uiState.gpsReading != null -> {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                    }
                    uiState.gpsError != null -> {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null)
                    }
                    else -> {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null)
                    }
                }

                Column {
                    Text(
                        text = when {
                            uiState.isFetchingGps -> "Capturing Chamber GPS..."
                            uiState.gpsReading != null -> "Chamber GPS Captured"
                            uiState.gpsError != null -> "GPS Not Captured"
                            else -> "Chamber GPS Required *"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    val subtitle = uiState.gpsError ?: uiState.gpsReading?.let {
                        "Lat ${"%.6f".format(it.latitude)}, Lng ${"%.6f".format(it.longitude)}"
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = onRefreshClick,
                enabled = !uiState.isFetchingGps
            ) {
                Text(if (uiState.gpsReading == null) "Capture" else "Refresh")
            }
        }
    }
}

@Composable
private fun NameplateCaptureCard(
    photoPath: String?,
    onCaptureClick: () -> Unit
) {
    val previewBitmap = remember(photoPath) {
        photoPath?.let { path ->
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chamber Nameplate Photo *",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (previewBitmap != null) "Nameplate captured" else "Capture live photo at chamber",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(onClick = onCaptureClick) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (previewBitmap != null) "Retake" else "Capture")
                }
            }

            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "Captured Nameplate",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
        }
    }
}
