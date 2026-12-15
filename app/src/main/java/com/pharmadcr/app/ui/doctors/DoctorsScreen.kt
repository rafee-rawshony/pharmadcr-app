package com.pharmadcr.app.ui.doctors

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pharmadcr.app.data.local.db.DoctorEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorsScreen(
    doctorsViewModel: DoctorsViewModel,
    calledDoctorIdsToday: Set<Int> = emptySet(),
    draftCountByDoctorId: Map<Int, Int> = emptyMap(),
    unassignedDraftCount: Int = 0,
    onStartVisitClick: (DoctorEntity) -> Unit,
    onOpenDraftPrescriptionsClick: (DoctorEntity) -> Unit = {},
    onCapturePrescriptionClick: (DoctorEntity) -> Unit,
    onAddDoctorClick: () -> Unit
) {
    val searchQuery by doctorsViewModel.searchQuery.collectAsState()
    val doctors by doctorsViewModel.filteredDoctors.collectAsState()
    var selectedDoctor by remember { mutableStateOf<DoctorEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .imePadding()
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = doctorsViewModel::onSearchQueryChange,
                placeholder = { Text("Search by name, specialty, chamber...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { doctorsViewModel.onSearchQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${doctors.size} assigned doctor(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (doctors.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) "No doctors assigned yet" else "No matching doctor found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(doctors, key = { it.doctorId }) { doctor ->
                        val isCalledToday = calledDoctorIdsToday.contains(doctor.doctorId)
                        val draftCount = draftCountByDoctorId[doctor.doctorId] ?: 0
                        DoctorListItem(
                            doctor = doctor,
                            isCalledToday = isCalledToday,
                            draftCount = draftCount,
                            onClick = { selectedDoctor = doctor }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddDoctorClick,
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("Add Doctor") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    val activeDoctor = selectedDoctor
    if (activeDoctor != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isCalledToday = calledDoctorIdsToday.contains(activeDoctor.doctorId)
        val draftCount = draftCountByDoctorId[activeDoctor.doctorId] ?: 0
        ModalBottomSheet(
            onDismissRequest = { selectedDoctor = null },
            sheetState = sheetState
        ) {
            DoctorDetailSheetContent(
                doctor = activeDoctor,
                isCalledToday = isCalledToday,
                draftCount = draftCount,
                unassignedDraftCount = unassignedDraftCount,
                onStartVisitClick = {
                    selectedDoctor = null
                    onStartVisitClick(activeDoctor)
                },
                onOpenDraftPrescriptionsClick = {
                    selectedDoctor = null
                    onOpenDraftPrescriptionsClick(activeDoctor)
                },
                onCapturePrescriptionClick = {
                    selectedDoctor = null
                    onCapturePrescriptionClick(activeDoctor)
                }
            )
        }
    }
}

@Composable
private fun DoctorListItem(
    doctor: DoctorEntity,
    isCalledToday: Boolean,
    draftCount: Int,
    onClick: () -> Unit
) {
    val hasGps = doctor.chamberLat != null && doctor.chamberLng != null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = doctor.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (draftCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    AssistChip(
                        onClick = onClick,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("$draftCount Draft Rx") }
                    )
                } else if (isCalledToday) {
                    Spacer(modifier = Modifier.width(8.dp))
                    AssistChip(
                        onClick = {},
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Called") }
                    )
                } else if (hasGps) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = "Chamber GPS Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val subtitle = listOfNotNull(
                doctor.degree?.takeIf { it.isNotBlank() },
                doctor.specialty?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")

            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!doctor.chamberAddress.isNullOrBlank()) {
                Text(
                    text = doctor.chamberAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DoctorDetailSheetContent(
    doctor: DoctorEntity,
    isCalledToday: Boolean,
    draftCount: Int,
    unassignedDraftCount: Int,
    onStartVisitClick: () -> Unit,
    onOpenDraftPrescriptionsClick: () -> Unit,
    onCapturePrescriptionClick: () -> Unit
) {
    val hasGps = doctor.chamberLat != null && doctor.chamberLng != null
    val pendingCount = if (draftCount > 0) draftCount else unassignedDraftCount

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = doctor.fullName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!doctor.specialty.isNullOrBlank()) {
                AssistChip(
                    onClick = {},
                    label = { Text(doctor.specialty) }
                )
            }
            AssistChip(
                onClick = {},
                label = { Text(if (hasGps) "Chamber GPS Ready" else "No GPS Pin") }
            )
        }

        HorizontalDivider()

        if (!doctor.degree.isNullOrBlank()) {
            DetailInfoRow(Icons.Outlined.MedicalServices, "Qualification", doctor.degree)
        }
        if (!doctor.bmdcRegNo.isNullOrBlank()) {
            DetailInfoRow(Icons.Outlined.Badge, "BMDC Reg No", doctor.bmdcRegNo)
        }
        if (!doctor.chamberAddress.isNullOrBlank()) {
            DetailInfoRow(Icons.Outlined.LocationOn, "Chamber Address", doctor.chamberAddress)
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 1. Start Doctor Call / Already Called
        Button(
            onClick = onStartVisitClick,
            enabled = !isCalledToday,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = if (isCalledToday) Icons.Outlined.CheckCircle else Icons.Outlined.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isCalledToday) "Already Called" else "Start Doctor Call (GPS Verify)")
        }

        // 2. Capture Prescription
        OutlinedButton(
            onClick = onCapturePrescriptionClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (draftCount > 0) "Capture More Prescriptions" else "Capture Prescription")
        }

        // 3. Submit Pending Prescriptions (only allowed if this doctor was called today)
        if (isCalledToday && pendingCount > 0) {
            FilledTonalButton(
                onClick = onOpenDraftPrescriptionsClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submit Pending Prescriptions ($pendingCount)")
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
