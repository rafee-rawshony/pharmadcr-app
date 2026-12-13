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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PrescriptionUiState(
    val selectedDoctor: DoctorEntity? = null,
    val photoPath: String? = null,
    val selectedProductIds: Set<Int> = emptySet(),
    val notes: String = "",
    val gpsReading: GpsReading? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class PrescriptionViewModel(
    syncRepository: SyncRepository,
    private val prescriptionRepository: PrescriptionRepository,
    private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrescriptionUiState())
    val uiState: StateFlow<PrescriptionUiState> = _uiState.asStateFlow()

    val doctors: StateFlow<List<DoctorEntity>> = syncRepository.doctorsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val products: StateFlow<List<ProductEntity>> = syncRepository.productsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val prescriptions: StateFlow<List<PendingPrescriptionEntity>> =
        prescriptionRepository.allPrescriptionsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun startNewCapture(preselectedDoctor: DoctorEntity?) {
        _uiState.value.photoPath?.let { path ->
            runCatching { File(path).delete() }
        }
        _uiState.value = PrescriptionUiState(selectedDoctor = preselectedDoctor)
        captureOptionalGps()
    }

    fun selectDoctor(doctor: DoctorEntity) {
        _uiState.update { it.copy(selectedDoctor = doctor, errorMessage = null) }
    }

    fun onPhotoCaptured(newPath: String) {
        val oldPath = _uiState.value.photoPath
        if (oldPath != null && oldPath != newPath) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update { it.copy(photoPath = newPath, errorMessage = null) }
    }

    fun toggleProduct(productId: Int) {
        _uiState.update { state ->
            val updated = state.selectedProductIds.toMutableSet()
            if (!updated.add(productId)) {
                updated.remove(productId)
            }
            state.copy(selectedProductIds = updated, errorMessage = null)
        }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    private fun captureOptionalGps() {
        viewModelScope.launch {
            val reading = LocationHelper.getCurrentLocation(appContext)
            if (reading != null) {
                _uiState.update { it.copy(gpsReading = reading) }
            }
        }
    }

    fun submitPrescription(onSuccess: (String) -> Unit) {
        val s = _uiState.value
        val doctor = s.selectedDoctor
        val photo = s.photoPath

        val validationError = when {
            doctor == null -> "Please select a doctor."
            photo.isNullOrBlank() -> "Please capture a prescription photo."
            s.selectedProductIds.isEmpty() -> "Please select at least one prescribed product."
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            val result = prescriptionRepository.submitPrescription(
                doctorId = doctor!!.doctorId,
                doctorName = doctor.fullName,
                photoPath = photo!!,
                productIds = s.selectedProductIds.toList(),
                notes = s.notes,
                latitude = s.gpsReading?.latitude,
                longitude = s.gpsReading?.longitude
            )

            if (result.isSuccess) {
                _uiState.value = PrescriptionUiState()
                onSuccess(result.getOrDefault("Prescription saved"))
            } else {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Could not save prescription"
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
