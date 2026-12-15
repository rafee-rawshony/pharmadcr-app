package com.pharmadcr.app.ui.prescriptions

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pharmadcr.app.data.local.db.PendingPrescriptionEntity
import com.pharmadcr.app.ui.components.ZoomableImageDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftPrescriptionsScreen(
    prescriptionViewModel: PrescriptionViewModel,
    onCaptureMoreClick: () -> Unit,
    onBackClick: () -> Unit,
    onDraftSubmitted: (String) -> Unit
) {
    val drafts by prescriptionViewModel.visibleDraftPrescriptions.collectAsState()
    val doctorFilter by prescriptionViewModel.doctorFilter.collectAsState()
    val taggingState by prescriptionViewModel.taggingState.collectAsState()

    val editingDraft = taggingState.editingDraft
    if (editingDraft != null) {
        DraftTaggingDetailScreen(
            draft = editingDraft,
            taggingState = taggingState,
            prescriptionViewModel = prescriptionViewModel,
            onBackClick = { prescriptionViewModel.closeDraftTagging() },
            onDraftSubmitted = onDraftSubmitted
        )
        return
    }

    BackHandler {
        onBackClick()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val titleText = if (doctorFilter != null) {
                        "${doctorFilter!!.fullName} (${drafts.size})"
                    } else {
                        "Draft Prescriptions (${drafts.size})"
                    }
                    Text(
                        text = titleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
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
        ) {
            if (doctorFilter != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Showing pending drafts for ${doctorFilter!!.fullName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { prescriptionViewModel.setDraftDoctorFilter(null) }) {
                        Text("Show All")
                    }
                }
            }

            OutlinedButton(
                onClick = onCaptureMoreClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (doctorFilter != null) {
                        "Capture More for ${doctorFilter!!.fullName}"
                    } else {
                        "Capture More Prescriptions"
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (drafts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (doctorFilter != null) {
                            "All prescriptions for ${doctorFilter!!.fullName} are submitted!"
                        } else {
                            "No pending draft prescriptions"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(drafts, key = { it.clientUuid }) { draft ->
                        DraftPrescriptionCard(
                            draft = draft,
                            onSelectClick = { prescriptionViewModel.openDraftForTagging(draft) },
                            onDeleteClick = { prescriptionViewModel.deleteDraft(draft) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftPrescriptionCard(
    draft: PendingPrescriptionEntity,
    onSelectClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val thumbBitmap by produceState<ImageBitmap?>(initialValue = null, draft.photoPath) {
        value = withContext(Dispatchers.IO) {
            val file = File(draft.photoPath)
            if (!file.exists()) return@withContext null
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 6 }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelectClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val loaded = thumbBitmap
                if (loaded != null) {
                    Image(
                        bitmap = loaded,
                        contentDescription = "Prescription Thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = draft.doctorName.ifBlank { "Doctor Not Selected" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (draft.doctorName.isBlank()) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Captured: ${draft.captureDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Tap to zoom & tag medicines",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete Draft",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DraftTaggingDetailScreen(
    draft: PendingPrescriptionEntity,
    taggingState: DraftTaggingUiState,
    prescriptionViewModel: PrescriptionViewModel,
    onBackClick: () -> Unit,
    onDraftSubmitted: (String) -> Unit
) {
    val doctorQuery by prescriptionViewModel.doctorSearchQuery.collectAsState()
    val filteredDoctors by prescriptionViewModel.filteredDoctors.collectAsState()
    val lastAssignedDoctor by prescriptionViewModel.lastAssignedDoctor.collectAsState()
    val allProducts by prescriptionViewModel.allProducts.collectAsState()
    val productQuery by prescriptionViewModel.productSearchQuery.collectAsState()
    val filteredProducts by prescriptionViewModel.filteredProducts.collectAsState()
    val visitedDoctorsToday by prescriptionViewModel.visitedDoctorsToday.collectAsState()
    val calledDoctorIdsToday by prescriptionViewModel.calledDoctorIdsToday.collectAsState()

    var showZoomViewer by remember { mutableStateOf(false) }
    var showDoctorPicker by remember { mutableStateOf(taggingState.selectedDoctor == null) }

    val productsById = remember(allProducts) {
        allProducts.associateBy { it.productId }
    }

    if (showZoomViewer) {
        ZoomableImageDialog(
            photoPath = draft.photoPath,
            title = "Zoom Prescription",
            onDismiss = { showZoomViewer = false }
        )
    }

    BackHandler(enabled = !taggingState.isSubmitting) {
        onBackClick()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = "Tag & Submit Prescription",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick, enabled = !taggingState.isSubmitting) {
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
            // 1. Prescription Image Preview (Loaded off main thread; tap to Pinch-to-Zoom)
            val previewBitmap by produceState<ImageBitmap?>(initialValue = null, draft.photoPath) {
                value = withContext(Dispatchers.IO) {
                    val file = File(draft.photoPath)
                    if (!file.exists()) return@withContext null
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 3 }
                        BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                    }.getOrNull()
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showZoomViewer = true }
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val loaded = previewBitmap
                    if (loaded != null) {
                        Image(
                            bitmap = loaded,
                            contentDescription = "Prescription Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tap photo to zoom and read medicine names",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2. Doctor Selection (Locked strictly to doctors visited in active plan)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Doctor (Visited in active Call Plan) *",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (taggingState.selectedDoctor != null && visitedDoctorsToday.size > 1) {
                    OutlinedButton(onClick = { showDoctorPicker = !showDoctorPicker }) {
                        Text(if (showDoctorPicker) "Done" else "Change")
                    }
                }
            }

            if (visitedDoctorsToday.isEmpty()) {
                Card(
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No visited doctor in the active Call Plan yet. Complete a Doctor Call first before submitting.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                val quickDoctor = lastAssignedDoctor
                if (
                    taggingState.selectedDoctor == null &&
                    quickDoctor != null &&
                    calledDoctorIdsToday.contains(quickDoctor.doctorId)
                ) {
                    AssistChip(
                        onClick = {
                            prescriptionViewModel.selectDoctorForDraft(quickDoctor)
                            showDoctorPicker = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Use ${quickDoctor.fullName}") }
                    )
                }

                if (taggingState.selectedDoctor != null) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = taggingState.selectedDoctor.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!taggingState.selectedDoctor.chamberAddress.isNullOrBlank()) {
                                Text(
                                    text = taggingState.selectedDoctor.chamberAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (showDoctorPicker || taggingState.selectedDoctor == null) {
                    OutlinedTextField(
                        value = doctorQuery,
                        onValueChange = prescriptionViewModel::onDoctorSearchQueryChange,
                        placeholder = { Text("Search visited doctor...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (doctorQuery.isNotEmpty()) {
                                IconButton(onClick = { prescriptionViewModel.onDoctorSearchQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    filteredDoctors.forEach { doc ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prescriptionViewModel.selectDoctorForDraft(doc)
                                    showDoctorPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = doc.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!doc.specialty.isNullOrBlank()) {
                                        Text(
                                            text = doc.specialty,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (taggingState.selectedDoctor?.doctorId == doc.doctorId) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // 3. Search & Tag Prescribed Medicines (Optimized for 500+ medicines)
            Text(
                text = "Search & Select Medicines (${taggingState.selectedProductIds.size} selected) *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (taggingState.selectedProductIds.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    taggingState.selectedProductIds.forEach { pid ->
                        val label = productsById[pid]?.brandName ?: "Product #$pid"
                        AssistChip(
                            onClick = { prescriptionViewModel.toggleProductForDraft(pid) },
                            label = { Text(label) },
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
                value = productQuery,
                onValueChange = prescriptionViewModel::onProductSearchQueryChange,
                placeholder = { Text("Search medicine by brand or generic...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (productQuery.isNotEmpty()) {
                        IconButton(onClick = { prescriptionViewModel.onProductSearchQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val matchingProducts = remember(filteredProducts) { filteredProducts.take(35) }
            if (matchingProducts.isEmpty()) {
                Text(
                    text = "No matching medicine found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    matchingProducts.forEach { product ->
                        val isSelected = taggingState.selectedProductIds.contains(product.productId)
                        FilterChip(
                            selected = isSelected,
                            onClick = { prescriptionViewModel.toggleProductForDraft(product.productId) },
                            label = {
                                val title = listOfNotNull(
                                    product.brandName,
                                    product.strength?.takeIf { it.isNotBlank() }
                                ).joinToString(" ")
                                Text(title)
                            }
                        )
                    }
                }

                if (filteredProducts.size > 35) {
                    Text(
                        text = "Showing 35 of ${filteredProducts.size} medicines. Type name to filter more.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4. Optional Remarks
            OutlinedTextField(
                value = taggingState.notes,
                onValueChange = prescriptionViewModel::onNotesChange,
                label = { Text("Remarks (Optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (!taggingState.errorMessage.isNullOrBlank()) {
                Text(
                    text = taggingState.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    prescriptionViewModel.submitEditingDraft(onSuccess = onDraftSubmitted)
                },
                enabled = !taggingState.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (taggingState.isSubmitting) {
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
