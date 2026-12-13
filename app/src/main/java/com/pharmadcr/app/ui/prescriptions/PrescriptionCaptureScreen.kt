package com.pharmadcr.app.ui.prescriptions

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pharmadcr.app.data.local.db.DoctorEntity
import com.pharmadcr.app.ui.camera.InAppCameraScreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrescriptionCaptureScreen(
    preselectedDoctor: DoctorEntity?,
    prescriptionViewModel: PrescriptionViewModel,
    onBackClick: () -> Unit,
    onPrescriptionSubmitted: (String) -> Unit
) {
    val uiState by prescriptionViewModel.uiState.collectAsState()
    val doctors by prescriptionViewModel.doctors.collectAsState()
    val products by prescriptionViewModel.products.collectAsState()

    var showCamera by remember { mutableStateOf(false) }
    var doctorMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(preselectedDoctor?.doctorId) {
        prescriptionViewModel.startNewCapture(preselectedDoctor)
    }

    if (showCamera) {
        InAppCameraScreen(
            title = "Capture Prescription",
            hintText = "Place the prescription clearly inside the frame",
            onPhotoCaptured = { path ->
                prescriptionViewModel.onPhotoCaptured(path)
                showCamera = false
            },
            onCloseClick = { showCamera = false }
        )
        return
    }

    BackHandler(enabled = !uiState.isSubmitting) {
        prescriptionViewModel.startNewCapture(null)
        onBackClick()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Capture Prescription") },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            prescriptionViewModel.startNewCapture(null)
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
            // 1. Select Doctor
            Text(
                text = "Doctor *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = uiState.selectedDoctor?.fullName ?: "",
                    onValueChange = {},
                    readOnly = true,
                    placeholder = { Text("Select Doctor") },
                    trailingIcon = {
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select Doctor")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { doctorMenuExpanded = true }
                )
                DropdownMenu(
                    expanded = doctorMenuExpanded,
                    onDismissRequest = { doctorMenuExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.88f)
                ) {
                    doctors.forEach { doc ->
                        DropdownMenuItem(
                            text = { Text(doc.fullName) },
                            onClick = {
                                prescriptionViewModel.selectDoctor(doc)
                                doctorMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // 2. Prescription Photo Capture
            val previewBitmap = remember(uiState.photoPath) {
                uiState.photoPath?.let { path ->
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
                                text = "Prescription Photo *",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (previewBitmap != null) "Photo ready" else "Take a clear photo using camera",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(onClick = { showCamera = true }) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (previewBitmap != null) "Retake" else "Capture")
                        }
                    }

                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Captured Prescription",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }

            // 3. Tag Prescribed Products
            Text(
                text = "Prescribed Products *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (products.isEmpty()) {
                Text(
                    text = "No products available",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    products.forEach { product ->
                        val selected = uiState.selectedProductIds.contains(product.productId)
                        FilterChip(
                            selected = selected,
                            onClick = { prescriptionViewModel.toggleProduct(product.productId) },
                            label = { Text(product.brandName) }
                        )
                    }
                }
            }

            // 4. Optional Notes
            OutlinedTextField(
                value = uiState.notes,
                onValueChange = prescriptionViewModel::onNotesChange,
                label = { Text("Remarks (Optional)") },
                placeholder = { Text("Any note about this prescription...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (!uiState.errorMessage.isNullOrBlank()) {
                Text(
                    text = uiState.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    prescriptionViewModel.submitPrescription(onSuccess = onPrescriptionSubmitted)
                },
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
                    Text("Submit Prescription", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
