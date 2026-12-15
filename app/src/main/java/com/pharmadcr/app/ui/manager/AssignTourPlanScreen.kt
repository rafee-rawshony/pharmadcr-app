package com.pharmadcr.app.ui.manager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pharmadcr.app.data.local.db.DoctorEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssignTourPlanScreen(
    managerViewModel: ManagerViewModel,
    doctors: List<DoctorEntity>,
    onBackClick: () -> Unit,
    onAssigned: (String) -> Unit
) {
    val uiState by managerViewModel.uiState.collectAsState()
    var selectedMpoId by rememberSaveable {
        mutableStateOf(uiState.teamActivity.firstOrNull()?.mpoId)
    }
    var showMpoPickerSheet by rememberSaveable { mutableStateOf(false) }
    var mpoSearchQuery by rememberSaveable { mutableStateOf("") }

    var selectedDoctorIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var doctorSearchQuery by rememberSaveable { mutableStateOf("") }

    val selectedMpo = remember(uiState.teamActivity, selectedMpoId) {
        uiState.teamActivity.find { it.mpoId == selectedMpoId }
            ?: uiState.teamActivity.firstOrNull()
    }

    val filteredMpos = remember(uiState.teamActivity, mpoSearchQuery) {
        val q = mpoSearchQuery.trim()
        if (q.isEmpty()) uiState.teamActivity
        else uiState.teamActivity.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                (it.territoryName?.contains(q, ignoreCase = true) == true)
        }
    }

    // Maps doctorId -> active assignment so already-assigned chambers are locked
    val activeAssignmentByDoctorId = remember(uiState.activeAssignments) {
        uiState.activeAssignments
            .filter { !it.status.equals("COMPLETED", ignoreCase = true) }
            .associateBy { it.doctorId }
    }

    val doctorsById = remember(doctors) {
        doctors.associateBy { it.doctorId }
    }

    val filteredDoctors = remember(doctors, doctorSearchQuery) {
        val q = doctorSearchQuery.trim()
        if (q.isEmpty()) doctors
        else doctors.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                (it.chamberAddress?.contains(q, ignoreCase = true) == true) ||
                (it.specialty?.contains(q, ignoreCase = true) == true)
        }
    }

    BackHandler(enabled = !uiState.isActionSubmitting) {
        onBackClick()
    }

    // Searchable Bottom Sheet for selecting from large lists of MPOs
    if (showMpoPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMpoPickerSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select MPO (${filteredMpos.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = mpoSearchQuery,
                    onValueChange = { mpoSearchQuery = it },
                    placeholder = { Text("Search MPO by name or territory...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (mpoSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { mpoSearchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (filteredMpos.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching MPO found",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(filteredMpos, key = { it.mpoId }) { mpo ->
                            val isSelected = selectedMpo?.mpoId == mpo.mpoId
                            Card(
                                colors = if (isSelected) {
                                    CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                } else {
                                    CardDefaults.cardColors()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (selectedMpoId != mpo.mpoId) {
                                            selectedMpoId = mpo.mpoId
                                            selectedDoctorIds = emptySet()
                                        }
                                        showMpoPickerSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mpo.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val details = listOfNotNull(
                                            mpo.territoryName?.takeIf { it.isNotBlank() },
                                            "${mpo.visitCount} Calls • ${mpo.prescriptionCount} Rx"
                                        ).joinToString(" • ")
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Assign Call Plan") },
                navigationIcon = {
                    IconButton(onClick = onBackClick, enabled = !uiState.isActionSubmitting) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Dropdown / Searchable Picker for MPOs
            Text(
                text = "1. Select MPO *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (uiState.teamActivity.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No MPOs assigned under your area yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            mpoSearchQuery = ""
                            showMpoPickerSheet = true
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = selectedMpo?.fullName ?: "Tap to search & select MPO",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = selectedMpo?.territoryName?.takeIf { it.isNotBlank() }
                                    ?: "${uiState.teamActivity.size} MPOs available — tap to search"
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = "Choose MPO"
                        )
                    }
                }
            }

            // 2. Doctors & Chambers Multi-Select (with lock for already-assigned chambers)
            Text(
                text = "2. Select Doctors & Chambers (${selectedDoctorIds.size} selected) *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            // Selected doctor chips stay pinned at top so Manager keeps track while searching
            if (selectedDoctorIds.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    selectedDoctorIds.forEach { docId ->
                        val docName = doctorsById[docId]?.fullName ?: "Doctor #$docId"
                        AssistChip(
                            onClick = {
                                val updated = selectedDoctorIds.toMutableSet()
                                updated.remove(docId)
                                selectedDoctorIds = updated
                            },
                            label = { Text(docName) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = doctorSearchQuery,
                onValueChange = { doctorSearchQuery = it },
                placeholder = { Text("Search doctor name or chamber...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (doctorSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { doctorSearchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (filteredDoctors.isEmpty()) {
                Text(
                    text = "No approved doctors found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filteredDoctors.forEach { doctor ->
                    val existingAssignment = activeAssignmentByDoctorId[doctor.doctorId]
                    val isLocked = existingAssignment != null
                    val checked = !isLocked && selectedDoctorIds.contains(doctor.doctorId)

                    Card(
                        colors = if (isLocked) {
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                        } else {
                            CardDefaults.cardColors()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLocked) {
                                val updated = selectedDoctorIds.toMutableSet()
                                if (!updated.add(doctor.doctorId)) updated.remove(doctor.doctorId)
                                selectedDoctorIds = updated
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isLocked) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Already Assigned",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        val updated = selectedDoctorIds.toMutableSet()
                                        if (!updated.add(doctor.doctorId)) updated.remove(doctor.doctorId)
                                        selectedDoctorIds = updated
                                    }
                                )
                            }

                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = doctor.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isLocked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!doctor.chamberAddress.isNullOrBlank()) {
                                    Text(
                                        text = doctor.chamberAddress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (existingAssignment != null) {
                                    val assigneeText = if (existingAssignment.mpoId == selectedMpo?.mpoId) {
                                        "Already assigned to ${selectedMpo.fullName}"
                                    } else {
                                        "Assigned to ${existingAssignment.mpoName ?: "another MPO"}"
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = assigneeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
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
                onClick = {
                    val mpo = selectedMpo ?: return@Button
                    managerViewModel.assignTourPlan(
                        mpoId = mpo.mpoId,
                        mpoName = mpo.fullName,
                        doctorIds = selectedDoctorIds.toList(),
                        onSuccess = onAssigned
                    )
                },
                enabled = !uiState.isActionSubmitting && selectedMpo != null && selectedDoctorIds.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (uiState.isActionSubmitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = "Assign Call Plan (${selectedDoctorIds.size} Doctors)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
