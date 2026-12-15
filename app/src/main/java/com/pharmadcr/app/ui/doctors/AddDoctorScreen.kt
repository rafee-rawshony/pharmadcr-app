package com.pharmadcr.app.ui.doctors

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pharmadcr.app.ui.camera.InAppCameraScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddDoctorScreen(
    addDoctorViewModel: AddDoctorViewModel,
    preselectedTaskId: Int? = null,
    onBackClick: () -> Unit,
    onDoctorSubmitted: (String) -> Unit
) {
    val context = LocalContext.current
    val uiState by addDoctorViewModel.uiState.collectAsState()
    val pendingTasks by addDoctorViewModel.pendingTasks.collectAsState()

    var showCamera by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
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
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(preselectedTaskId) {
        addDoctorViewModel.resetForm()
        if (preselectedTaskId != null) {
            addDoctorViewModel.selectTask(preselectedTaskId)
        }
        requestChamberGps()
    }

    if (showCamera) {
        InAppCameraScreen(
            title = "Capture Nameplate",
            hintText = "Take a clear photo of the doctor's chamber nameplate",
            onPhotoCaptured = { path ->
                addDoctorViewModel.onNameplatePhotoCaptured(path)
                showCamera = false
            },
            onCloseClick = { showCamera = false }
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
                        text = "Doctor Enlistment",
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
                .padding(horizontal = 16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (pendingTasks.isNotEmpty()) {
                var expanded by remember { mutableStateOf(false) }
                val selectedTask = pendingTasks.find { it.taskId == uiState.selectedTaskId }

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedTask?.title ?: "Select Task (Optional)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Link to Pending Task") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = null) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Unsolicited Addition)") },
                            onClick = {
                                addDoctorViewModel.selectTask(null)
                                expanded = false
                            }
                        )
                        pendingTasks.forEach { task ->
                            DropdownMenuItem(
                                text = { Text(task.title) },
                                onClick = {
                                    addDoctorViewModel.selectTask(task.taskId)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            Text("Basic Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(
                value = uiState.fullName,
                onValueChange = addDoctorViewModel::onFullNameChange,
                label = { Text("Doctor's Full Name *") },
                prefix = { Text("Dr. ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.bmdcRegNo,
                onValueChange = addDoctorViewModel::onBmdcRegNoChange,
                label = { Text("BMDC Registration No *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Degree & Specialty *", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DoctorFormOptions.DEGREES.forEach { d ->
                        FilterChip(
                            selected = uiState.degree == d,
                            onClick = { addDoctorViewModel.onDegreeChange(d) },
                            label = { Text(d) }
                        )
                    }
                }

                val specialties = DoctorFormOptions.specialtiesForDegree(uiState.degree)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    specialties.forEach { s ->
                        FilterChip(
                            selected = uiState.selectedSpecialty == s,
                            onClick = { addDoctorViewModel.onSpecialtyChange(s) },
                            label = { Text(s) }
                        )
                    }
                }
            }

            Text("Chamber Address & Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            var divExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = divExpanded,
                onExpandedChange = { divExpanded = !divExpanded }
            ) {
                OutlinedTextField(
                    value = uiState.division,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Division *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(divExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = divExpanded, onDismissRequest = { divExpanded = false }) {
                    DoctorFormOptions.DIVISIONS.forEach { div ->
                        DropdownMenuItem(
                            text = { Text(div) },
                            onClick = {
                                addDoctorViewModel.onDivisionChange(div)
                                divExpanded = false
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = uiState.district,
                    onValueChange = addDoctorViewModel::onDistrictChange,
                    label = { Text("District/City *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = uiState.thana,
                    onValueChange = addDoctorViewModel::onThanaChange,
                    label = { Text("Thana/Area *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = uiState.streetAddress,
                onValueChange = addDoctorViewModel::onStreetAddressChange,
                label = { Text("House, Road, Block, Details *") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.hospitalName,
                onValueChange = addDoctorViewModel::onHospitalNameChange,
                label = { Text("Hospital/Clinic Name (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            GpsCaptureCard(
                uiState = uiState,
                onCaptureClick = ::requestChamberGps
            )

            PhotoCaptureCard(
                photoPath = uiState.nameplatePhotoPath,
                onCaptureClick = { showCamera = true }
            )

            Text("Personal & Chamber Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(
                value = uiState.visitingDaysHours,
                onValueChange = addDoctorViewModel::onVisitingDaysHoursChange,
                label = { Text("Visiting Days & Hours (Optional)") },
                placeholder = { Text("e.g. Sat-Wed 5 PM to 9 PM") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.mobile,
                onValueChange = addDoctorViewModel::onMobileChange,
                label = { Text("Doctor's Mobile No (Optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = uiState.assistantName,
                    onValueChange = addDoctorViewModel::onAssistantNameChange,
                    label = { Text("Assistant Name") },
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

            DateSelectorRow(
                label = "Date of Birth (Optional)",
                day = uiState.dobDay,
                onDayChange = addDoctorViewModel::onDobDayChange,
                month = uiState.dobMonth,
                onMonthChange = addDoctorViewModel::onDobMonthChange
            )

            DateSelectorRow(
                label = "Anniversary (Optional)",
                day = uiState.anniversaryDay,
                onDayChange = addDoctorViewModel::onAnniversaryDayChange,
                month = uiState.anniversaryMonth,
                onMonthChange = addDoctorViewModel::onAnniversaryMonthChange
            )

            if (!uiState.errorMessage.isNullOrBlank()) {
                Text(
                    text = uiState.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = { addDoctorViewModel.submitDoctor(onSuccess = onDoctorSubmitted) },
                enabled = !uiState.isSubmitting && uiState.gpsReading != null && uiState.nameplatePhotoPath != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text("Submit Doctor Request", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GpsCaptureCard(
    uiState: AddDoctorUiState,
    onCaptureClick: () -> Unit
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
                        Icon(Icons.Outlined.Map, contentDescription = null)
                    }
                }

                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (uiState.gpsReading != null) "Chamber GPS Captured" else "Chamber GPS Location *",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = uiState.gpsError ?: uiState.gpsReading?.let {
                        val acc = it.accuracyMeters?.roundToInt() ?: 0
                        "Lat ${"%.5f".format(it.latitude)}, Lng ${"%.5f".format(it.longitude)}\nAcc: ${acc}m"
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle, 
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = onCaptureClick,
                enabled = !uiState.isFetchingGps
            ) {
                Text(if (uiState.gpsReading != null) "Recapture" else "Capture")
            }
        }
    }
}

@Composable
private fun PhotoCaptureCard(
    photoPath: String?,
    onCaptureClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCaptureClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val thumbBitmap by produceState<ImageBitmap?>(initialValue = null, photoPath) {
                    value = if (photoPath != null) {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                BitmapFactory.decodeFile(photoPath, opts)?.asImageBitmap()
                            }.getOrNull()
                        }
                    } else null
                }

                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap!!,
                        contentDescription = "Nameplate Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (photoPath != null) "Nameplate Captured" else "Chamber Nameplate *",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (photoPath == null) MaterialTheme.colorScheme.error else Color.Unspecified,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Take a photo of the chamber board",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateSelectorRow(
    label: String,
    day: String,
    onDayChange: (String) -> Unit,
    month: String,
    onMonthChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                value = day,
                onValueChange = onDayChange,
                label = { Text("Day (DD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            var monthExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = monthExpanded,
                onExpandedChange = { monthExpanded = !monthExpanded },
                modifier = Modifier.weight(2f)
            ) {
                OutlinedTextField(
                    value = month,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Month") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(monthExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                    DoctorFormOptions.MONTHS.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m) },
                            onClick = {
                                onMonthChange(m)
                                monthExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}
