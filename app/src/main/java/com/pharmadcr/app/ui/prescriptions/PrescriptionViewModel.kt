package com.pharmadcr.app.ui.prescriptions

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.local.db.DoctorEntity
import com.pharmadcr.app.data.local.db.PendingPrescriptionEntity
import com.pharmadcr.app.data.local.db.ProductEntity
import com.pharmadcr.app.data.repository.PrescriptionRepository
import com.pharmadcr.app.data.repository.SyncRepository
import com.pharmadcr.app.util.GpsReading
import com.pharmadcr.app.util.LocationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DraftTaggingUiState(
    val editingDraft: PendingPrescriptionEntity? = null,
    val selectedDoctor: DoctorEntity? = null,
    val selectedProductIds: Set<Int> = emptySet(),
    val notes: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class PrescriptionViewModel(
    syncRepository: SyncRepository,
    private val prescriptionRepository: PrescriptionRepository,
    private val appContext: Context
) : ViewModel() {

    // Batch camera session state
    private val _captureDoctor = MutableStateFlow<DoctorEntity?>(null)
    val captureDoctor: StateFlow<DoctorEntity?> = _captureDoctor.asStateFlow()

    private val _capturedInSessionCount = MutableStateFlow(0)
    val capturedInSessionCount: StateFlow<Int> = _capturedInSessionCount.asStateFlow()

    private var sessionGps: GpsReading? = null

    // Optional doctor filter when opening Draft Prescriptions from a specific Doctor
    private val _doctorFilter = MutableStateFlow<DoctorEntity?>(null)
    val doctorFilter: StateFlow<DoctorEntity?> = _doctorFilter.asStateFlow()

    // Remembers last tagged doctor so unassigned drafts can be assigned in 1 tap
    private val _lastAssignedDoctor = MutableStateFlow<DoctorEntity?>(null)
    val lastAssignedDoctor: StateFlow<DoctorEntity?> = _lastAssignedDoctor.asStateFlow()

    // Search queries for 500+ medicines and doctor list
    private val _doctorSearchQuery = MutableStateFlow("")
    val doctorSearchQuery: StateFlow<String> = _doctorSearchQuery.asStateFlow()

    private val _productSearchQuery = MutableStateFlow("")
    val productSearchQuery: StateFlow<String> = _productSearchQuery.asStateFlow()

    private val _taggingState = MutableStateFlow(DraftTaggingUiState())
    val taggingState: StateFlow<DraftTaggingUiState> = _taggingState.asStateFlow()

    val allDoctors: StateFlow<List<DoctorEntity>> = syncRepository.doctorsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredDoctors: StateFlow<List<DoctorEntity>> = combine(
        syncRepository.doctorsFlow,
        _doctorSearchQuery
    ) { docs, query ->
        val clean = query.trim()
        if (clean.isEmpty()) {
            docs
        } else {
            docs.filter { doc ->
                doc.fullName.contains(clean, ignoreCase = true) ||
                    (doc.specialty?.contains(clean, ignoreCase = true) == true) ||
                    (doc.chamberAddress?.contains(clean, ignoreCase = true) == true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allProducts: StateFlow<List<ProductEntity>> = syncRepository.productsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredProducts: StateFlow<List<ProductEntity>> = combine(
        syncRepository.productsFlow,
        _productSearchQuery
    ) { products, query ->
        val clean = query.trim()
        if (clean.isEmpty()) {
            products
        } else {
            products.filter { product ->
                product.brandName.contains(clean, ignoreCase = true) ||
                    (product.genericName?.contains(clean, ignoreCase = true) == true) ||
                    (product.strength?.contains(clean, ignoreCase = true) == true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val draftPrescriptions: StateFlow<List<PendingPrescriptionEntity>> =
        prescriptionRepository.draftPrescriptionsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Draft list filtered by selected doctor (or all drafts if no doctor filter is active)
    val visibleDraftPrescriptions: StateFlow<List<PendingPrescriptionEntity>> = combine(
        draftPrescriptions,
        _doctorFilter
    ) { drafts, filter ->
        if (filter == null) {
            drafts
        } else {
            drafts.filter { it.doctorId == filter.doctorId }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Maps doctorId -> count of unsubmitted draft prescriptions for quick badges & buttons
    val draftCountByDoctorId: StateFlow<Map<Int, Int>> = draftPrescriptions
        .map { drafts ->
            drafts.filter { it.doctorId > 0 }
                .groupingBy { it.doctorId }
                .eachCount()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val unassignedDraftCount: StateFlow<Int> = draftPrescriptions
        .map { drafts -> drafts.count { it.doctorId <= 0 } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val submittedPrescriptions: StateFlow<List<PendingPrescriptionEntity>> =
        prescriptionRepository.submittedPrescriptionsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setDraftDoctorFilter(doctor: DoctorEntity?) {
        _doctorFilter.value = doctor
        if (doctor != null) {
            _lastAssignedDoctor.value = doctor
        }
    }

    fun rememberDoctorForUnassignedDrafts(doctor: DoctorEntity) {
        _lastAssignedDoctor.value = doctor
    }

    // Starts a multi-photo capture session (with doctor if coming from Doctor Call/Sheet, or null from Home)
    fun startCaptureSession(preselectedDoctor: DoctorEntity?) {
        _captureDoctor.value = preselectedDoctor
        if (preselectedDoctor != null) {
            _doctorFilter.value = preselectedDoctor
            _lastAssignedDoctor.value = preselectedDoctor
        }
        _capturedInSessionCount.value = 0
        viewModelScope.launch {
            sessionGps = LocationHelper.getCurrentLocation(appContext)
        }
    }

    // Saves each shutter shot immediately as a local DRAFT so MPO can capture many prescriptions fast
    fun onPhotoCapturedInSession(photoPath: String) {
        val doc = _captureDoctor.value
        _capturedInSessionCount.update { it + 1 }
        viewModelScope.launch {
            prescriptionRepository.saveDraftPrescription(
                doctorId = doc?.doctorId,
                doctorName = doc?.fullName,
                photoPath = photoPath,
                latitude = sessionGps?.latitude,
                longitude = sessionGps?.longitude
            )
        }
    }

    // Opens a saved DRAFT prescription so MPO can zoom, review/pick doctor, search medicines & submit
    fun openDraftForTagging(draft: PendingPrescriptionEntity) {
        val matchedDoctor = when {
            draft.doctorId > 0 -> {
                allDoctors.value.find { it.doctorId == draft.doctorId }
                    ?: DoctorEntity(doctorId = draft.doctorId, fullName = draft.doctorName)
            }
            _doctorFilter.value != null -> _doctorFilter.value
            _lastAssignedDoctor.value != null -> _lastAssignedDoctor.value
            else -> null
        }
        _doctorSearchQuery.value = ""
        _productSearchQuery.value = ""
        _taggingState.value = DraftTaggingUiState(
            editingDraft = draft,
            selectedDoctor = matchedDoctor,
            selectedProductIds = emptySet(),
            notes = draft.notes.orEmpty()
        )
    }

    fun closeDraftTagging() {
        _taggingState.value = DraftTaggingUiState()
    }

    fun onDoctorSearchQueryChange(query: String) {
        _doctorSearchQuery.value = query
    }

    fun onProductSearchQueryChange(query: String) {
        _productSearchQuery.value = query
    }

    fun selectDoctorForDraft(doctor: DoctorEntity) {
        _lastAssignedDoctor.value = doctor
        _taggingState.update { it.copy(selectedDoctor = doctor, errorMessage = null) }
    }

    fun toggleProductForDraft(productId: Int) {
        _taggingState.update { state ->
            val updated = state.selectedProductIds.toMutableSet()
            if (!updated.add(productId)) {
                updated.remove(productId)
            }
            state.copy(selectedProductIds = updated, errorMessage = null)
        }
    }

    fun onNotesChange(value: String) {
        _taggingState.update { it.copy(notes = value) }
    }

    fun deleteDraft(draft: PendingPrescriptionEntity) {
        viewModelScope.launch {
            prescriptionRepository.deleteDraftPrescription(draft)
            if (_taggingState.value.editingDraft?.clientUuid == draft.clientUuid) {
                closeDraftTagging()
            }
        }
    }

    fun submitEditingDraft(onSuccess: (String) -> Unit) {
        val s = _taggingState.value
        val draft = s.editingDraft ?: return
        val doctor = s.selectedDoctor

        val validationError = when {
            doctor == null || doctor.doctorId <= 0 -> "Please select a doctor for this prescription."
            s.selectedProductIds.isEmpty() -> "Please search and select at least one medicine."
            else -> null
        }

        if (validationError != null) {
            _taggingState.update { it.copy(errorMessage = validationError) }
            return
        }

        _lastAssignedDoctor.value = doctor

        viewModelScope.launch {
            _taggingState.update { it.copy(isSubmitting = true, errorMessage = null) }

            val result = prescriptionRepository.submitDraftPrescription(
                clientUuid = draft.clientUuid,
                doctorId = doctor!!.doctorId,
                doctorName = doctor.fullName,
                productIds = s.selectedProductIds.toList(),
                notes = s.notes
            )

            if (result.isSuccess) {
                _taggingState.value = DraftTaggingUiState()
                onSuccess(result.getOrDefault("Prescription submitted"))
            } else {
                _taggingState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Could not submit prescription"
                    )
                }
            }
        }
    }

    class Factory(
        private val syncRepository: SyncRepository,
        private val prescriptionRepository: PrescriptionRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PrescriptionViewModel(
                syncRepository = syncRepository,
                prescriptionRepository = prescriptionRepository,
                appContext = appContext.applicationContext
            ) as T
        }
    }
}
