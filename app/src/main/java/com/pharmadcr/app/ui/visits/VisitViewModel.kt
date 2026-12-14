package com.pharmadcr.app.ui.visits

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.local.db.DoctorEntity
import com.pharmadcr.app.data.local.db.GiftItemEntity
import com.pharmadcr.app.data.local.db.PendingVisitEntity
import com.pharmadcr.app.data.local.db.ProductEntity
import com.pharmadcr.app.data.local.db.SampleStockEntity
import com.pharmadcr.app.data.remote.dto.VisitGiftItemDto
import com.pharmadcr.app.data.remote.dto.VisitProductItemDto
import com.pharmadcr.app.data.repository.SyncRepository
import com.pharmadcr.app.data.repository.VisitRepository
import com.pharmadcr.app.util.GpsReading
import com.pharmadcr.app.util.LocationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class DoctorCallUiState(
    val isFetchingGps: Boolean = false,
    val gpsReading: GpsReading? = null,
    val distanceMeters: Double? = null,
    val isGpsVerified: Boolean = false,
    val gpsError: String? = null,
    val visitShift: String = defaultVisitShift(), // "MORNING" or "EVENING"
    val detailedProductIds: Set<Int> = emptySet(),
    val sampleQuantities: Map<Int, Int> = emptyMap(),
    val giftQuantities: Map<Int, Int> = emptyMap(),
    val remarks: String = "",
    val isSubmitting: Boolean = false,
    val submitError: String? = null
)

fun defaultVisitShift(): String {
    return if (LocalTime.now().hour < 15) "MORNING" else "EVENING"
}

class VisitViewModel(
    private val syncRepository: SyncRepository,
    private val visitRepository: VisitRepository,
    private val appContext: Context
) : ViewModel() {

    companion object {
        const val MAX_CHAMBER_DISTANCE_METERS = 50.0
    }

    private val _callState = MutableStateFlow(DoctorCallUiState())
    val callState: StateFlow<DoctorCallUiState> = _callState.asStateFlow()

    private val _productSearchQuery = MutableStateFlow("")
    val productSearchQuery: StateFlow<String> = _productSearchQuery.asStateFlow()

    val doctors: StateFlow<List<DoctorEntity>> = syncRepository.doctorsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val products: StateFlow<List<ProductEntity>> = syncRepository.productsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredProducts: StateFlow<List<ProductEntity>> = combine(
        syncRepository.productsFlow,
        _productSearchQuery
    ) { allProducts, query ->
        val clean = query.trim()
        if (clean.isEmpty()) {
            allProducts
        } else {
            allProducts.filter { product ->
                product.brandName.contains(clean, ignoreCase = true) ||
                    (product.genericName?.contains(clean, ignoreCase = true) == true) ||
                    (product.strength?.contains(clean, ignoreCase = true) == true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sampleStocks: StateFlow<List<SampleStockEntity>> = syncRepository.sampleStocksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val giftItems: StateFlow<List<GiftItemEntity>> = syncRepository.giftItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val visits: StateFlow<List<PendingVisitEntity>> = visitRepository.allVisitsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Tracks doctors already called in the Manager's current active Tour Plan list
    // Remains active across days until Manager assigns a new Tour Plan list
    val calledDoctorIdsToday: StateFlow<Set<Int>> = combine(
        syncRepository.tourPlansFlow,
        visitRepository.allVisitsFlow
    ) { tourPlans, visitList ->
        val tourPlanDoctorIds = tourPlans.map { it.doctorId }.toSet()
        val visitedPlanIds = visitList.mapNotNull { it.planId }.toSet()

        val completedPlanDoctorIds = tourPlans
            .filter {
                it.status.equals("COMPLETED", ignoreCase = true) ||
                    visitedPlanIds.contains(it.planId)
            }
            .map { it.doctorId }
            .toSet()

        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val extraTodayCalledDoctorIds = visitList
            .filter { it.visitDate == today && !tourPlanDoctorIds.contains(it.doctorId) }
            .map { it.doctorId }
            .toSet()

        completedPlanDoctorIds + extraTodayCalledDoctorIds
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun resetCallForm() {
        _callState.value = DoctorCallUiState(visitShift = defaultVisitShift())
        _productSearchQuery.value = ""
    }

    fun onVisitShiftChange(shift: String) {
        _callState.update { it.copy(visitShift = shift, submitError = null) }
    }

    fun onProductSearchQueryChange(query: String) {
        _productSearchQuery.value = query
    }

    fun verifyChamberGps(doctor: DoctorEntity) {
        viewModelScope.launch {
            _callState.update {
                it.copy(
                    isFetchingGps = true,
                    isGpsVerified = false,
                    gpsError = null,
                    submitError = null
                )
            }

            if (doctor.chamberLat == null || doctor.chamberLng == null) {
                _callState.update {
                    it.copy(
                        isFetchingGps = false,
                        isGpsVerified = false,
                        gpsError = "Chamber GPS location is not set for this doctor."
                    )
                }
                return@launch
            }

            val reading = LocationHelper.getCurrentLocation(appContext)
            if (reading == null) {
                _callState.update {
                    it.copy(
                        isFetchingGps = false,
                        isGpsVerified = false,
                        gpsError = "Could not fetch GPS. Make sure Location is turned on."
                    )
                }
                return@launch
            }

            val distance = LocationHelper.calculateDistanceMeters(
                startLat = reading.latitude,
                startLng = reading.longitude,
                endLat = doctor.chamberLat,
                endLng = doctor.chamberLng
            )

            val isWithin50m = distance <= MAX_CHAMBER_DISTANCE_METERS

            _callState.update {
                it.copy(
                    isFetchingGps = false,
                    gpsReading = reading,
                    distanceMeters = distance,
                    isGpsVerified = isWithin50m,
                    gpsError = if (isWithin50m) {
                        null
                    } else {
                        "You are ${distance.roundToInt()}m away. Must be within 50m of the chamber to verify."
                    }
                )
            }
        }
    }

    fun setGpsPermissionDenied() {
        _callState.update {
            it.copy(
                isFetchingGps = false,
                isGpsVerified = false,
                gpsError = "Location permission is required to verify chamber visit."
            )
        }
    }

    fun toggleProductDetailed(productId: Int) {
        _callState.update { state ->
            val updated = state.detailedProductIds.toMutableSet()
            if (!updated.add(productId)) {
                updated.remove(productId)
            }
            state.copy(detailedProductIds = updated, submitError = null)
        }
    }

    fun updateSampleQuantity(productId: Int, delta: Int, maxQty: Int) {
        _callState.update { state ->
            val current = state.sampleQuantities[productId] ?: 0
            val next = (current + delta).coerceIn(0, maxQty)
            val updatedMap = state.sampleQuantities.toMutableMap()
            val updatedDetailed = state.detailedProductIds.toMutableSet()

            if (next == 0) {
                updatedMap.remove(productId)
            } else {
                updatedMap[productId] = next
                updatedDetailed.add(productId)
            }

            state.copy(
                sampleQuantities = updatedMap,
                detailedProductIds = updatedDetailed,
                submitError = null
            )
        }
    }

    fun updateGiftQuantity(giftId: Int, delta: Int, maxQty: Int) {
        _callState.update { state ->
            val current = state.giftQuantities[giftId] ?: 0
            val next = (current + delta).coerceIn(0, maxQty)
            val updatedMap = state.giftQuantities.toMutableMap()

            if (next == 0) {
                updatedMap.remove(giftId)
            } else {
                updatedMap[giftId] = next
            }

            state.copy(giftQuantities = updatedMap, submitError = null)
        }
    }

    fun onRemarksChange(value: String) {
        _callState.update { it.copy(remarks = value) }
    }

    fun submitDoctorCall(
        doctor: DoctorEntity,
        planId: Int?,
        onSuccess: () -> Unit
    ) {
        val state = _callState.value
        val gps = state.gpsReading

        if (calledDoctorIdsToday.value.contains(doctor.doctorId)) {
            _callState.update {
                it.copy(submitError = "You have already completed a call with this doctor in the current plan.")
            }
            return
        }

        if (gps == null || !state.isGpsVerified) {
            _callState.update {
                it.copy(submitError = "Location must be verified within 50m of the chamber.")
            }
            return
        }

        viewModelScope.launch {
            _callState.update { it.copy(isSubmitting = true, submitError = null) }

            val allSelectedProductIds = (state.detailedProductIds + state.sampleQuantities.keys).distinct()
            val productPayloads = allSelectedProductIds.map { productId ->
                VisitProductItemDto(
                    productId = productId,
                    isDetailed = state.detailedProductIds.contains(productId),
                    sampleQtyGiven = state.sampleQuantities[productId] ?: 0
                )
            }

            val giftPayloads = state.giftQuantities.entries
                .filter { it.value > 0 }
                .map { (giftId, qty) ->
                    VisitGiftItemDto(giftId = giftId, qtyGiven = qty)
                }

            val result = visitRepository.submitDoctorCall(
                doctorId = doctor.doctorId,
                doctorName = doctor.fullName,
                planId = planId,
                visitShift = state.visitShift,
                latitude = gps.latitude,
                longitude = gps.longitude,
                distanceMeters = state.distanceMeters,
                remarks = state.remarks,
                productItems = productPayloads,
                giftItems = giftPayloads
            )

            if (result.isSuccess) {
                resetCallForm()
                onSuccess()
            } else {
                _callState.update {
                    it.copy(
                        isSubmitting = false,
                        submitError = result.exceptionOrNull()?.message ?: "Could not save doctor call"
                    )
                }
            }
        }
    }

    class Factory(
        private val syncRepository: SyncRepository,
        private val visitRepository: VisitRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VisitViewModel(
                syncRepository = syncRepository,
                visitRepository = visitRepository,
                appContext = appContext.applicationContext
            ) as T
        }
    }
}
