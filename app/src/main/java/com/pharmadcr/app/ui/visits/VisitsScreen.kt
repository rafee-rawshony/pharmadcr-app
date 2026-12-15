package com.pharmadcr.app.ui.visits

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pharmadcr.app.data.local.db.PendingPrescriptionEntity
import com.pharmadcr.app.data.local.db.PendingVisitEntity
import com.pharmadcr.app.data.local.db.ProductEntity
import com.pharmadcr.app.data.remote.dto.PrescriptionProductItemDto
import com.pharmadcr.app.ui.components.ZoomableImageDialog
import com.pharmadcr.app.ui.prescriptions.PrescriptionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import kotlin.math.roundToInt

@Composable
fun VisitsScreen(
    visitViewModel: VisitViewModel,
    prescriptionViewModel: PrescriptionViewModel,
    onOpenDraftsClick: () -> Unit
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    val visits by visitViewModel.visits.collectAsState()
    val drafts by prescriptionViewModel.draftPrescriptions.collectAsState()
    val submittedPrescriptions by prescriptionViewModel.submittedPrescriptions.collectAsState()
    val allProducts by prescriptionViewModel.allProducts.collectAsState()

    val productsById = remember(allProducts) {
        allProducts.associateBy { it.productId }
    }

    var selectedPrescriptionForZoom by remember { mutableStateOf<PendingPrescriptionEntity?>(null) }

    val zoomTarget = selectedPrescriptionForZoom
    if (zoomTarget != null) {
        ZoomableImageDialog(
            photoPath = zoomTarget.photoPath,
            imageUrl = zoomTarget.uploadedImageUrl,
            title = "Prescription Preview",
            onDismiss = { selectedPrescriptionForZoom = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedSubTab) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("Doctor Calls (${visits.size})") }
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text("Prescriptions (${submittedPrescriptions.size})") }
            )
        }

        // Sync banner if there are any pending items
        val hasPendingVisits = visits.any { it.syncStatus.equals("PENDING", ignoreCase = true) }
        val hasPendingPrescriptions = submittedPrescriptions.any { it.syncStatus.equals("PENDING", ignoreCase = true) }

        if (hasPendingVisits || hasPendingPrescriptions) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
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
                            text = "Offline Data Pending",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Some items wait for connection",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(onClick = { /* Will be handled by auto-sync when online */ }) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sync Now")
                    }
                }
            }
        }

        if (selectedSubTab == 0) {
            DoctorCallsList(visits = visits)
        } else {
            PrescriptionsList(
                draftCount = drafts.size,
                prescriptions = submittedPrescriptions,
                productsById = productsById,
                onOpenDraftsClick = onOpenDraftsClick,
                onPrescriptionClick = { item -> selectedPrescriptionForZoom = item }
            )
        }
    }
}

@Composable
private fun DoctorCallsList(visits: List<PendingVisitEntity>) {
    if (visits.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.FactCheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "No Doctor Calls Logged Yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Select a doctor from Active Call Plan or Doctors tab to start a call.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(visits, key = { it.clientUuid }) { visit ->
                VisitHistoryCard(visit = visit)
            }
        }
    }
}

@Composable
private fun PrescriptionsList(
    draftCount: Int,
    prescriptions: List<PendingPrescriptionEntity>,
    productsById: Map<Int, ProductEntity>,
    onOpenDraftsClick: () -> Unit,
    onPrescriptionClick: (PendingPrescriptionEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        if (draftCount > 0) {
            item(key = "draft_banner") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDraftsClick)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Draft Prescriptions ($draftCount)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap to zoom, assign doctor & tag medicines",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        if (prescriptions.isEmpty()) {
            item(key = "empty_prescriptions") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No Submitted Prescriptions Yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Capture prescriptions from Home or after a Doctor Call.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(prescriptions, key = { it.clientUuid }) { item ->
                PrescriptionHistoryCard(
                    item = item,
                    productsById = productsById,
                    onClick = { onPrescriptionClick(item) }
                )
            }
        }
    }
}

@Composable
private fun PrescriptionHistoryCard(
    item: PendingPrescriptionEntity,
    productsById: Map<Int, ProductEntity>,
    onClick: () -> Unit
) {
    val thumbBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        item.photoPath,
        item.uploadedImageUrl
    ) {
        value = withContext(Dispatchers.IO) {
            val localFile = File(item.photoPath)
            if (localFile.exists()) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 6 }
                    BitmapFactory.decodeFile(localFile.absolutePath, opts)?.asImageBitmap()
                }.getOrNull()
            } else if (!item.uploadedImageUrl.isNullOrBlank()) {
                runCatching {
                    URL(item.uploadedImageUrl).openStream().use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                    }
                }.getOrNull()
            } else {
                null
            }
        }
    }

    val medicineNames = remember(item.productsJson, productsById) {
        runCatching {
            val type = object : TypeToken<List<PrescriptionProductItemDto>>() {}.type
            val parsed: List<PrescriptionProductItemDto> = Gson().fromJson(item.productsJson, type)
            parsed.map { dto ->
                productsById[dto.productId]?.brandName ?: "Product #${dto.productId}"
            }.joinToString(", ")
        }.getOrDefault("")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                    .size(68.dp)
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

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.doctorName.ifBlank { "Doctor #${item.doctorId}" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (medicineNames.isNotBlank()) {
                    Text(
                        text = medicineNames,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "${item.captureDate} • Tap to zoom",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!item.notes.isNullOrBlank()) {
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Sync status badge
            val isSynced = item.syncStatus.equals("SYNCED", ignoreCase = true)
            Icon(
                imageVector = if (isSynced) Icons.Outlined.CheckCircle else Icons.Outlined.Sync,
                contentDescription = if (isSynced) "Synced" else "Pending Sync",
                tint = if (isSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun VisitHistoryCard(visit: PendingVisitEntity) {
    val shiftLabel = if (visit.visitShift.equals("EVENING", ignoreCase = true)) {
        "Evening"
    } else {
        "Morning"
    }

    Card(modifier = Modifier.fillMaxWidth()) {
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
                    text = visit.doctorName.ifBlank { "Doctor #${visit.doctorId}" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                // Sync status badge
                val isSynced = visit.syncStatus.equals("SYNCED", ignoreCase = true)
                AssistChip(
                    onClick = {},
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSynced) Icons.Outlined.CheckCircle else Icons.Outlined.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    },
                    label = {
                        Text(if (isSynced) "Synced" else "Pending Sync")
                    }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${visit.visitDate} • $shiftLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!visit.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = visit.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
