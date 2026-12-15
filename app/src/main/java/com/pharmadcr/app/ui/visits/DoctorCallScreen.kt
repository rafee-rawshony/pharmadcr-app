package com.pharmadcr.app.ui.visits

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pharmadcr.app.data.local.db.DoctorEntity
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorCallScreen(
    doctor: DoctorEntity,
    planId: Int?,
    visitViewModel: VisitViewModel,
    onBackClick: () -> Unit,
    onCallCompleted: () -> Unit
) {
    val context = LocalContext.current
    val uiState by visitViewModel.callState.collectAsState()
    val productQuery by visitViewModel.productSearchQuery.collectAsState()
    val filteredProducts by visitViewModel.filteredProducts.collectAsState()
    val sampleStocks by visitViewModel.sampleStocks.collectAsState()
    val giftItems by visitViewModel.giftItems.collectAsState()

    val stockByProductId = remember(sampleStocks) {
        sampleStocks.associateBy { it.productId }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            visitViewModel.verifyChamberGps(doctor)
        } else {
            visitViewModel.setGpsPermissionDenied()
        }
    }

    fun requestGpsVerification() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            visitViewModel.verifyChamberGps(doctor)
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(doctor.doctorId, planId) {
        visitViewModel.resetCallForm()
        requestGpsVerification()
    }

    BackHandler(enabled = !uiState.isSubmitting) {
        onBackClick()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = "Doctor Call",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Doctor & Chamber header card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = doctor.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!doctor.specialty.isNullOrBlank()) {
                        Text(
                            text = doctor.specialty,
                            style = MaterialTheme.typography.bodyMedium,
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

            // Strict 50m GPS Verification card
            GpsVerificationCard(
                uiState = uiState,
                onVerifyClick = ::requestGpsVerification
            )

            // Visit Time / Shift Selector (MORNING or EVENING)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Visit Time *",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isMorning = uiState.visitShift == "MORNING"
                    val isEvening = uiState.visitShift == "EVENING"

                    FilterChip(
                        selected = isMorning,
                        onClick = { visitViewModel.onVisitShiftChange("MORNING") },
                        leadingIcon = if (isMorning) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        label = { Text("Morning") },
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = isEvening,
                        onClick = { visitViewModel.onVisitShiftChange("EVENING") },
                        leadingIcon = if (isEvening) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        label = { Text("Evening") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Products detailed & Sample distribution (with search for 500+ medicines)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Products Detailed & Samples",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val selectedCount = (uiState.detailedProductIds + uiState.sampleQuantities.keys).distinct().size
                if (selectedCount > 0) {
                    Text(
                        text = "$selectedCount selected",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = productQuery,
                onValueChange = visitViewModel::onProductSearchQueryChange,
                placeholder = { Text("Search product by brand or generic...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (productQuery.isNotEmpty()) {
                        IconButton(onClick = { visitViewModel.onProductSearchQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (filteredProducts.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (productQuery.isBlank()) "No products available" else "No matching product found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                val visibleProducts = remember(filteredProducts) { filteredProducts.take(40) }
                visibleProducts.forEach { product ->
                    val availableQty = stockByProductId[product.productId]?.availableQty ?: 0
                    val isDetailed = uiState.detailedProductIds.contains(product.productId)
                    val sampleGiven = uiState.sampleQuantities[product.productId] ?: 0
                    val maxAllowed = if (availableQty > 0) availableQty else 50

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isDetailed,
                                onCheckedChange = { visitViewModel.toggleProductDetailed(product.productId) }
                            )

                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = product.brandName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = listOfNotNull(
                                    product.strength?.takeIf { it.isNotBlank() },
                                    "Stock: $availableQty"
                                ).joinToString(" • ")
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Sample",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                QuantityStepper(
                                    value = sampleGiven,
                                    onDecrease = {
                                        visitViewModel.updateSampleQuantity(product.productId, -1, maxAllowed)
                                    },
                                    onIncrease = {
                                        visitViewModel.updateSampleQuantity(product.productId, +1, maxAllowed)
                                    },
                                    canIncrease = sampleGiven < maxAllowed
                                )
                            }
                        }
                    }
                }

                if (filteredProducts.size > 40) {
                    Text(
                        text = "Showing 40 of ${filteredProducts.size} products. Type in search box to narrow down.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Promotional Gift items
            if (giftItems.isNotEmpty()) {
                Text(
                    text = "Promotional Gifts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                giftItems.forEach { gift ->
                    val qtyGiven = uiState.giftQuantities[gift.giftId] ?: 0
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = gift.giftName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Available: ${gift.availableQty}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            QuantityStepper(
                                value = qtyGiven,
                                onDecrease = {
                                    visitViewModel.updateGiftQuantity(gift.giftId, -1, gift.availableQty)
                                },
                                onIncrease = {
                                    visitViewModel.updateGiftQuantity(gift.giftId, +1, gift.availableQty)
                                },
                                canIncrease = qtyGiven < gift.availableQty
                            )
                        }
                    }
                }
            }

            // Remarks field
            OutlinedTextField(
                value = uiState.remarks,
                onValueChange = visitViewModel::onRemarksChange,
                label = { Text("Visit Remarks (Optional)") },
                placeholder = { Text("Doctor feedback or follow-up note...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            if (!uiState.submitError.isNullOrBlank()) {
                Text(
                    text = uiState.submitError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    visitViewModel.submitDoctorCall(
                        doctor = doctor,
                        planId = planId,
                        onSuccess = onCallCompleted
                    )
                },
                enabled = !uiState.isSubmitting && uiState.isGpsVerified,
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
                    Text("Complete Doctor Call", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GpsVerificationCard(
    uiState: DoctorCallUiState,
    onVerifyClick: () -> Unit
) {
    val containerColor = when {
        uiState.isGpsVerified -> MaterialTheme.colorScheme.primaryContainer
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
                    uiState.isGpsVerified -> {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                    }
                    uiState.gpsError != null -> {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null)
                    }
                    else -> {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null)
                    }
                }

                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    val title = when {
                        uiState.isFetchingGps -> "Verifying Chamber GPS..."
                        uiState.isGpsVerified -> {
                            val meters = uiState.distanceMeters?.roundToInt() ?: 0
                            "Location Verified (${meters}m)"
                        }
                        uiState.gpsError != null -> "Location Not Verified"
                        else -> "Chamber GPS Required (Within 50m)"
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val subtitle = uiState.gpsError ?: uiState.gpsReading?.let {
                        "Lat ${"%.5f".format(it.latitude)}, Lng ${"%.5f".format(it.longitude)}"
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
                onClick = onVerifyClick,
                enabled = !uiState.isFetchingGps
            ) {
                Text(if (uiState.isGpsVerified) "Refresh" else "Retry")
            }
        }
    }
}

@Composable
private fun QuantityStepper(
    value: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    canIncrease: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onDecrease,
            enabled = value > 0,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(Icons.Outlined.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
        }
        Text(
            text = "$value",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        IconButton(
            onClick = onIncrease,
            enabled = canIncrease,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
        }
    }
}
