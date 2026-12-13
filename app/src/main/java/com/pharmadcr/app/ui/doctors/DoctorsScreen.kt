package com.pharmadcr.app.ui.doctors

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pharmadcr.app.data.local.db.DoctorEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorsScreen(
    doctorsViewModel: DoctorsViewModel,
    onStartVisitClick: (DoctorEntity) -> Unit
) {
    val searchQuery by doctorsViewModel.searchQuery.collectAsState()
    val doctors by doctorsViewModel.filteredDoctors.collectAsState()
    var selectedDoctor by remember { mutableStateOf<DoctorEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Instant search box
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
            text = "${doctors.size} doctor(s) found",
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
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(doctors, key = { it.doctorId }) { doctor ->
                    DoctorListItem(
                        doctor = doctor,
                        onClick = { selectedDoctor = doctor }
                    )
                }
            }
        }
    }

    // Bottom sheet showing full chamber info when a doctor is tapped
    val activeDoctor = selectedDoctor
    if (activeDoctor != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedDoctor = null },
            sheetState = sheetState
        ) {
            DoctorDetailSheetContent(
                doctor = activeDoctor,
                onStartVisitClick = {
                    selectedDoctor = null
                    onStartVisitClick(activeDoctor)
                }
            )
        }
    }
}

@Composable
private fun DoctorListItem(
    doctor: DoctorEntity,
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
                Text(
                    text = doctor.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasGps) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = "GPS Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Degree and specialty line
            val subtitle = listOfNotNull(
                doctor.degree?.takeIf { it.isNotBlank() },
                doctor.specialty?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")

            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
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
    onStartVisitClick: () -> Unit
) {
    val context = LocalContext.current
    val hasGps = doctor.chamberLat != null && doctor.chamberLng != null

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
                label = { Text(if (hasGps) "GPS Verified" else "No GPS Pin") }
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
            DetailInfoRow(Icons.Outlined.LocationOn, "Chamber", doctor.chamberAddress)
        }
        if (!doctor.phone.isNullOrBlank()) {
            DetailInfoRow(Icons.Outlined.Phone, "Phone", doctor.phone)
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!doctor.phone.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        // Opens phone dialer without requiring direct call permission
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${doctor.phone}"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call")
                }
            }

            Button(
                onClick = onStartVisitClick,
                modifier = Modifier.weight(1f)
            ) {
                Text("Log Visit")
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
}
