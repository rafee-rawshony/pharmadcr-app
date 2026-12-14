package com.pharmadcr.app.ui.manager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
    var selectedDoctorIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val selectedMpo = remember(uiState.teamActivity, selectedMpoId) {
        uiState.teamActivity.find { it.mpoId == selectedMpoId }
            ?: uiState.teamActivity.firstOrNull()
    }

    val filteredDoctors = remember(doctors, searchQuery) {
        val q = searchQuery.trim()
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Assign Tour Plan") },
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.teamActivity.forEach { mpo ->
                        val isSelected = selectedMpo?.mpoId == mpo.mpoId
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedMpoId = mpo.mpoId },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = {
                                val label = listOfNotNull(
                                    mpo.fullName,
                                    mpo.territoryName?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                Text(label)
                            }
                        )
                    }
                }
            }

            Text(
                text = "2. Select Doctors & Chambers (${selectedDoctorIds.size} selected) *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search doctor name or chamber...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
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
                    val checked = selectedDoctorIds.contains(doctor.doctorId)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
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
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    val updated = selectedDoctorIds.toMutableSet()
                                    if (!updated.add(doctor.doctorId)) updated.remove(doctor.doctorId)
                                    selectedDoctorIds = updated
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doctor.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!doctor.chamberAddress.isNullOrBlank()) {
                                    Text(
                                        text = doctor.chamberAddress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        text = "Assign Tour Plan (${selectedDoctorIds.size} Doctors)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
