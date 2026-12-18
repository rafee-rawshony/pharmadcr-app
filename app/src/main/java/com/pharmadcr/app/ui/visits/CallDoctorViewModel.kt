package com.pharmadcr.app.ui.visits

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.pharmadcr.app.data.local.SessionManager
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.ApiErrorResponse
import com.pharmadcr.app.data.remote.dto.DoctorChamberDto
import com.pharmadcr.app.data.remote.dto.DoctorSearchItemDto
import com.pharmadcr.app.data.remote.dto.PromotionalItemReferenceDto
import com.pharmadcr.app.data.remote.dto.ReferenceProductDto
import com.pharmadcr.app.data.remote.dto.TerritoryReferenceDto
import com.pharmadcr.app.ui.doctors.CreateDoctorViewModel
import com.pharmadcr.app.util.ImageCompressor
import com.pharmadcr.app.util.LocationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Calendar

data class SelectedPromoItem(
    val itemId: Int,
    val itemName: String,
    val quantity: Int = 1
)

data class NewChamberFormState(
    val chamberType: String = "",
    val chamberName: String = "",
    val chamberAddress: String = "",
    val chamberPhone: String = "",
    val chamberPhoneError: String? = null,
    val workLocation: String = "",
    val selectedTerritoryId: Int? = null,
    val selectedTerritoryName: String = "",
    val visitingShift: String = "",
    val visitingDays: List<String> = emptyList(),
    val patientsPerDay: String = "",
    val chamberCategory: String = "",
    val targetBrands: List<String> = listOf("", "", ""),
    val nameplatePhotoPath: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

data class CallDoctorUiState(
    // Reference data
    val isLoadingReference: Boolean = false,
    val referenceError: String? = null,
    val territories: List<TerritoryReferenceDto> = emptyList(),
    val products: List<ReferenceProductDto> = emptyList(),
    val promotionalItems: List<PromotionalItemReferenceDto> = emptyList(),
    val defaultTerritoryId: Int? = null,
    val defaultTerritoryName: String = "",

    // Doctor search & selection
    val searchQuery: String = "",
    val isSearchingDoctors: Boolean = false,
    val doctorSearchError: String? = null,
    val searchResults: List<DoctorSearchItemDto> = emptyList(),
    val showDoctorSearchDialog: Boolean = false,
    val selectedDoctor: DoctorSearchItemDto? = null,

    // Shift & Chamber
    val visitShift: String = defaultShiftForTimeOfDay(),
    val chambers: List<DoctorChamberDto> = emptyList(),
    val isRefreshingChambers: Boolean = false,
    val selectedChamber: DoctorChamberDto? = null,
    val showCreateChamberModal: Boolean = false,
    val newChamberForm: NewChamberFormState = NewChamberFormState(),
    val chamberSubmittedConfirmation: String? = null,

    // Brands & Promotional items
    val targetBrands: List<String> = listOf("", "", ""),
    val selectedPromoItems: List<SelectedPromoItem> = emptyList(),

    // GPS & Prescription photo
    val isFetchingGps: Boolean = false,
    val gpsLat: Double? = null,
    val gpsLng: Double? = null,
    val gpsAccuracy: Float? = null,
    val gpsLocationName: String = "",
    val gpsTimestamp: String = "",
    val gpsError: String? = null,
    val distanceMeters: Double? = null,
    val prescriptionPhotoPath: String? = null,

    // Submit state
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submitSuccessMessage: String? = null
) {
    val isGpsAcceptable: Boolean
        get() = gpsLat != null && gpsLng != null && gpsAccuracy != null && gpsAccuracy <= 50f

    val canSubmitCall: Boolean
        get() {
            val chamberApproved = selectedChamber?.status?.equals("APPROVED", ignoreCase = true) == true
            return !isSubmitting &&
                selectedDoctor != null &&
                selectedChamber != null &&
                chamberApproved &&
                visitShift.isNotBlank() &&
                isGpsAcceptable
        }

    val canSubmitNewChamber: Boolean
        get() {
            val f = newChamberForm
            val phoneOk = f.chamberPhone.isEmpty() || CreateDoctorViewModel.PHONE_REGEX.matches(f.chamberPhone)
            return !f.isSubmitting &&
                selectedDoctor != null &&
                f.chamberType.isNotBlank() &&
                f.chamberName.isNotBlank() &&
                f.chamberAddress.isNotBlank() &&
                phoneOk &&
                f.selectedTerritoryId != null &&
                f.visitingShift.isNotBlank() &&
                f.visitingDays.isNotEmpty() &&
                f.patientsPerDay.toIntOrNull() != null &&
                isGpsAcceptable &&
                !f.nameplatePhotoPath.isNullOrBlank()
        }

    companion object {
        fun defaultShiftForTimeOfDay(): String {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return if (hour < 15) "Morning" else "Evening"
        }
    }
}

class CallDoctorViewModel(
    private val api: PharmaDcrApi,
    private val sessionManager: SessionManager,
    private val appContext: Context
) : ViewModel() {

    private val gson = Gson()
    private val _uiState = MutableStateFlow(CallDoctorUiState())
    val uiState: StateFlow<CallDoctorUiState> = _uiState.asStateFlow()

    init {
        loadMasterReference()
    }

    fun loadMasterReference() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingReference = true, referenceError = null) }
            try {
                val session = runCatching { sessionManager.userSessionFlow.first() }.getOrNull()
                val response = api.getMasterReference()
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val territories = body.effectiveTerritories
                    val matchedTerritory = session?.territoryName?.takeIf { it.isNotBlank() }?.let { name ->
                        territories.firstOrNull { it.territoryName.equals(name, ignoreCase = true) }
                    }
                    val defaultId = matchedTerritory?.territoryId
                    val defaultName = matchedTerritory?.displayName ?: session?.territoryName.orEmpty()
                    _uiState.update { state ->
                        state.copy(
                            isLoadingReference = false,
                            territories = territories,
                            products = body.effectiveProducts,
                            promotionalItems = body.effectivePromotionalItems,
                            defaultTerritoryId = defaultId,
                            defaultTerritoryName = defaultName,
                            newChamberForm = state.newChamberForm.copy(
                                selectedTerritoryId = state.newChamberForm.selectedTerritoryId ?: defaultId,
                                selectedTerritoryName = state.newChamberForm.selectedTerritoryName.ifBlank { defaultName }
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingReference = false,
                            referenceError = body?.message ?: "Failed to load reference data."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingReference = false,
                        referenceError = e.message ?: "Unable to load reference data."
                    )
                }
            }
        }
    }

    // --- Doctor Search ---

    fun openDoctorSearchDialog() {
        _uiState.update {
            it.copy(showDoctorSearchDialog = true, doctorSearchError = null)
        }
        val currentQuery = _uiState.value.searchQuery.trim()
        if (currentQuery.length >= 2) {
            searchDoctors(currentQuery)
        }
    }

    fun closeDoctorSearchDialog() {
        _uiState.update { it.copy(showDoctorSearchDialog = false) }
    }

    fun searchDoctors(query: String) {
        _uiState.update { it.copy(searchQuery = query, doctorSearchError = null) }
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearchingDoctors = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSearchingDoctors = true, doctorSearchError = null) }
            try {
                val response = api.searchDoctors(
                    q = trimmed,
                    phone = null,
                    bmdc = null,
                    approvedOnly = true
                )
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    _uiState.update {
                        it.copy(
                            isSearchingDoctors = false,
                            searchResults = body.effectiveDoctors
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSearchingDoctors = false,
                            doctorSearchError = body?.message ?: "Search failed (${response.code()})."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearchingDoctors = false,
                        doctorSearchError = e.message ?: "Unable to search doctors."
                    )
                }
            }
        }
    }

    fun selectDoctor(doctor: DoctorSearchItemDto) {
        val doctorChambers = doctor.chambers.orEmpty()
        // Auto-select only if there is a single APPROVED chamber; pending chambers stay disabled until Manager approval.
        val approvedChambers = doctorChambers.filter { it.status.equals("APPROVED", ignoreCase = true) }
        val autoChamber = if (approvedChambers.size == 1) approvedChambers.first() else null

        _uiState.update { state ->
            val prefilledBrands = padBrandSlots(autoChamber?.targetBrands.orEmpty())
            val distance = computeChamberDistance(state.gpsLat, state.gpsLng, autoChamber)
            state.copy(
                selectedDoctor = doctor,
                chambers = doctorChambers,
                selectedChamber = autoChamber,
                targetBrands = prefilledBrands,
                distanceMeters = distance,
                showDoctorSearchDialog = false,
                submitError = null
            )
        }
    }

    fun refreshSelectedDoctorChambers() {
        val doctor = _uiState.value.selectedDoctor ?: return
        val query = doctor.bmdcRegNo?.takeIf { it.isNotBlank() }
            ?: doctor.phone?.takeIf { it.isNotBlank() }
            ?: doctor.fullName?.removePrefix("DR.")?.trim()
            ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingChambers = true) }
            try {
                val response = api.searchDoctors(
                    q = query,
                    phone = null,
                    bmdc = null,
                    approvedOnly = true
                )
                val updated = response.body()?.effectiveDoctors
                    ?.firstOrNull { it.doctorId == doctor.doctorId }
                if (response.isSuccessful && updated != null) {
                    _uiState.update { state ->
                        val updatedChambers = updated.chambers.orEmpty()
                        val keptSelection = state.selectedChamber?.let { prev ->
                            updatedChambers.firstOrNull {
                                it.chamberId == prev.chamberId && it.status.equals("APPROVED", ignoreCase = true)
                            }
                        }
                        state.copy(
                            isRefreshingChambers = false,
                            selectedDoctor = updated,
                            chambers = updatedChambers,
                            selectedChamber = keptSelection,
                            distanceMeters = computeChamberDistance(state.gpsLat, state.gpsLng, keptSelection)
                        )
                    }
                } else {
                    _uiState.update { it.copy(isRefreshingChambers = false) }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isRefreshingChambers = false) }
            }
        }
    }

    // --- Shift & Chamber Selection ---

    fun onVisitShiftSelected(shift: String) {
        _uiState.update { it.copy(visitShift = shift) }
    }

    fun selectChamber(chamber: DoctorChamberDto) {
        // Pending chambers cannot be called until Manager approval so unverified locations are blocked from DCRs.
        if (!chamber.status.equals("APPROVED", ignoreCase = true)) return

        _uiState.update { state ->
            state.copy(
                selectedChamber = chamber,
                targetBrands = padBrandSlots(chamber.targetBrands.orEmpty()),
                distanceMeters = computeChamberDistance(state.gpsLat, state.gpsLng, chamber),
                submitError = null
            )
        }
    }

    // --- Create New Chamber Modal ---

    fun openCreateChamberModal() {
        _uiState.update { state ->
            state.copy(
                showCreateChamberModal = true,
                newChamberForm = NewChamberFormState(
                    selectedTerritoryId = state.defaultTerritoryId,
                    selectedTerritoryName = state.defaultTerritoryName
                )
            )
        }
    }

    fun closeCreateChamberModal() {
        val oldPhoto = _uiState.value.newChamberForm.nameplatePhotoPath
        if (oldPhoto != null) {
            runCatching { File(oldPhoto).delete() }
        }
        _uiState.update {
            it.copy(
                showCreateChamberModal = false,
                newChamberForm = NewChamberFormState(
                    selectedTerritoryId = it.defaultTerritoryId,
                    selectedTerritoryName = it.defaultTerritoryName
                )
            )
        }
    }

    fun dismissChamberSubmittedConfirmation() {
        _uiState.update { it.copy(chamberSubmittedConfirmation = null) }
    }

    fun onNewChamberTypeSelected(type: String) {
        _uiState.update { it.copy(newChamberForm = it.newChamberForm.copy(chamberType = type)) }
    }

    fun onNewChamberNameChange(name: String) {
        _uiState.update { it.copy(newChamberForm = it.newChamberForm.copy(chamberName = name)) }
    }

    fun onNewChamberAddressChange(address: String) {
        _uiState.update { it.copy(newChamberForm = it.newChamberForm.copy(chamberAddress = address)) }
    }

    fun onNewChamberPhoneChange(input: String) {
        val digits = input.filter { it.isDigit() }.take(11)
        val error = if (digits.isNotEmpty() && !CreateDoctorViewModel.PHONE_REGEX.matches(digits)) {
            "Enter a valid 11-digit mobile number starting with 01"
        } else {
            null
        }
        _uiState.update {
            it.copy(
                newChamberForm = it.newChamberForm.copy(
                    chamberPhone = digits,
                    chamberPhoneError = error
                )
            )
        }
    }

    fun onNewChamberWorkLocationChange(location: String) {
        _uiState.update { it.copy(newChamberForm = it.newChamberForm.copy(workLocation = location)) }
    }

    fun onNewChamberTerritorySelected(territory: TerritoryReferenceDto) {
        _uiState.update {
            it.copy(
                newChamberForm = it.newChamberForm.copy(
                    selectedTerritoryId = territory.territoryId,
                    selectedTerritoryName = territory.displayName
                )
            )
        }
    }

    fun onNewChamberShiftSelected(shift: String) {
        _uiState.update { it.copy(newChamberForm = it.newChamberForm.copy(visitingShift = shift)) }
    }

    fun onNewChamberDaysSelected(days: List<String>) {
        _uiState.update { it.copy(newChamberForm = it.newChamberForm.copy(visitingDays = days)) }
    }

    fun onNewChamberPatientsChange(input: String) {
        val digits = input.filter { it.isDigit() }.take(4)
        val count = digits.toIntOrNull()
        val category = when {
            count == null -> ""
            count >= 21 -> "A"
            count >= 11 -> "B"
            else -> "C"
        }
        _uiState.update {
            it.copy(
                newChamberForm = it.newChamberForm.copy(
                    patientsPerDay = digits,
                    chamberCategory = category
                )
            )
        }
    }

    fun onNewChamberTargetBrandSelected(index: Int, brandName: String) {
        _uiState.update { state ->
            val updated = state.newChamberForm.targetBrands.toMutableList()
            if (index in updated.indices) updated[index] = brandName
            state.copy(newChamberForm = state.newChamberForm.copy(targetBrands = updated))
        }
    }

    fun addNewChamberBrandSlot() {
        _uiState.update { state ->
            state.copy(
                newChamberForm = state.newChamberForm.copy(
                    targetBrands = state.newChamberForm.targetBrands + ""
                )
            )
        }
    }

    fun onNewChamberNameplateCaptured(newPath: String) {
        val oldPath = _uiState.value.newChamberForm.nameplatePhotoPath
        // Remove previous temporary capture from app-private cache on retake to avoid orphan files.
        if (oldPath != null && oldPath != newPath) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update {
            it.copy(newChamberForm = it.newChamberForm.copy(nameplatePhotoPath = newPath))
        }
    }

    fun deleteNewChamberNameplate() {
        val oldPath = _uiState.value.newChamberForm.nameplatePhotoPath
        if (oldPath != null) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update {
            it.copy(newChamberForm = it.newChamberForm.copy(nameplatePhotoPath = null))
        }
    }

    fun submitNewChamber() {
        val state = _uiState.value
        val doctor = state.selectedDoctor ?: return
        val form = state.newChamberForm
        if (!state.canSubmitNewChamber) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(newChamberForm = form.copy(isSubmitting = true, errorMessage = null))
            }

            val compressedTempFiles = mutableListOf<File>()
            try {
                val originalFile = File(form.nameplatePhotoPath!!)
                if (!originalFile.exists()) {
                    _uiState.update {
                        it.copy(
                            newChamberForm = it.newChamberForm.copy(
                                isSubmitting = false,
                                errorMessage = "Nameplate photo file is missing. Please retake."
                            )
                        )
                    }
                    return@launch
                }

                val compressed = ImageCompressor.compressForUpload(appContext, originalFile.absolutePath)
                if (compressed.absolutePath != originalFile.absolutePath) {
                    compressedTempFiles += compressed
                }
                val nameplatePart = MultipartBody.Part.createFormData(
                    "nameplate_photo",
                    compressed.name,
                    compressed.asRequestBody("image/jpeg".toMediaType())
                )

                val textType = "text/plain".toMediaType()
                fun String.asTextBody(): RequestBody = toRequestBody(textType)

                val fields = linkedMapOf<String, RequestBody>(
                    "chamber_type" to form.chamberType.trim().asTextBody(),
                    "chamber_name" to form.chamberName.trim().asTextBody(),
                    "chamber_address" to form.chamberAddress.trim().asTextBody(),
                    "territory_id" to (form.selectedTerritoryId ?: 0).toString().asTextBody(),
                    "visiting_shift" to form.visitingShift.trim().asTextBody(),
                    "visiting_days" to gson.toJson(form.visitingDays).asTextBody(),
                    "patients_per_day" to form.patientsPerDay.trim().asTextBody(),
                    "chamber_category" to form.chamberCategory.trim().asTextBody(),
                    "target_brands" to gson.toJson(
                        form.targetBrands.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    ).asTextBody(),
                    "gps_lat" to (state.gpsLat ?: 0.0).toString().asTextBody(),
                    "gps_lng" to (state.gpsLng ?: 0.0).toString().asTextBody(),
                    "gps_location_name" to state.gpsLocationName.asTextBody(),
                    "gps_accuracy" to (state.gpsAccuracy ?: 0f).toString().asTextBody(),
                    "gps_timestamp" to state.gpsTimestamp.asTextBody()
                )
                if (form.chamberPhone.isNotBlank()) {
                    fields["chamber_phone"] = form.chamberPhone.trim().asTextBody()
                }
                if (form.workLocation.isNotBlank()) {
                    fields["work_location"] = form.workLocation.trim().asTextBody()
                }

                val response = api.createDoctorChamber(
                    doctorId = doctor.doctorId,
                    fields = fields,
                    nameplatePhoto = nameplatePart
                )
                val body = response.body()

                if (response.isSuccessful && body?.success == true) {
                    runCatching { originalFile.delete() }
                    _uiState.update {
                        it.copy(
                            showCreateChamberModal = false,
                            newChamberForm = NewChamberFormState(
                                selectedTerritoryId = it.defaultTerritoryId,
                                selectedTerritoryName = it.defaultTerritoryName
                            ),
                            chamberSubmittedConfirmation =
                                "Chamber submitted for Manager approval. You can log a call here once it is approved."
                        )
                    }
                    refreshSelectedDoctorChambers()
                } else {
                    val errMsg = body?.message ?: parseError(
                        response.errorBody()?.string(),
                        "Failed to create chamber (${response.code()})."
                    )
                    _uiState.update {
                        it.copy(
                            newChamberForm = it.newChamberForm.copy(
                                isSubmitting = false,
                                errorMessage = errMsg
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        newChamberForm = it.newChamberForm.copy(
                            isSubmitting = false,
                            errorMessage = e.message ?: "Network error while submitting chamber."
                        )
                    )
                }
            } finally {
                compressedTempFiles.forEach { file ->
                    if (file.exists()) runCatching { file.delete() }
                }
            }
        }
    }

    // --- Target Brands & Promotional Items ---

    fun onTargetBrandSelected(index: Int, brandName: String) {
        _uiState.update { state ->
            val updated = state.targetBrands.toMutableList()
            if (index in updated.indices) updated[index] = brandName
            state.copy(targetBrands = updated)
        }
    }

    fun addMoreBrandSlot() {
        _uiState.update { state -> state.copy(targetBrands = state.targetBrands + "") }
    }

    fun addPromotionalItem(item: PromotionalItemReferenceDto) {
        _uiState.update { state ->
            val existing = state.selectedPromoItems.firstOrNull { it.itemId == item.itemId }
            val updated = if (existing != null) {
                state.selectedPromoItems.map {
                    if (it.itemId == item.itemId) it.copy(quantity = it.quantity + 1) else it
                }
            } else {
                state.selectedPromoItems + SelectedPromoItem(
                    itemId = item.itemId,
                    itemName = item.displayName,
                    quantity = 1
                )
            }
            state.copy(selectedPromoItems = updated)
        }
    }

    fun updatePromotionalItemQty(itemId: Int, delta: Int) {
        _uiState.update { state ->
            val updated = state.selectedPromoItems.mapNotNull { entry ->
                if (entry.itemId == itemId) {
                    val nextQty = entry.quantity + delta
                    if (nextQty <= 0) null else entry.copy(quantity = nextQty)
                } else {
                    entry
                }
            }
            state.copy(selectedPromoItems = updated)
        }
    }

    // --- GPS & Prescription Photo ---

    fun refreshGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingGps = true, gpsError = null) }
            val info = LocationHelper.getCurrentLocationWithDetails(appContext)
            if (info == null) {
                _uiState.update {
                    it.copy(
                        isFetchingGps = false,
                        gpsError = "Unable to capture GPS fix. Enable high-accuracy location and try again."
                    )
                }
            } else {
                _uiState.update { state ->
                    // Enforce <= 50m GPS accuracy before allowing call submission so field coordinates stay trustworthy.
                    val error = if (info.accuracyMeters != null && info.accuracyMeters > 50f) {
                        "GPS accuracy (${info.accuracyMeters.toInt()}m) exceeds the 50m limit. Move near a window or outdoors and refresh."
                    } else {
                        null
                    }
                    state.copy(
                        isFetchingGps = false,
                        gpsLat = info.latitude,
                        gpsLng = info.longitude,
                        gpsAccuracy = info.accuracyMeters,
                        gpsLocationName = info.locationName,
                        gpsTimestamp = info.timestamp,
                        gpsError = error,
                        distanceMeters = computeChamberDistance(info.latitude, info.longitude, state.selectedChamber)
                    )
                }
            }
        }
    }

    fun setGpsPermissionDenied() {
        _uiState.update {
            it.copy(
                isFetchingGps = false,
                gpsError = "Location permission is required to verify call coordinates."
            )
        }
    }

    fun onPrescriptionPhotoCaptured(newPath: String) {
        val oldPath = _uiState.value.prescriptionPhotoPath
        // Delete previous temp prescription file on retake so cache stays clean.
        if (oldPath != null && oldPath != newPath) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update { it.copy(prescriptionPhotoPath = newPath) }
    }

    fun deletePrescriptionPhoto() {
        val oldPath = _uiState.value.prescriptionPhotoPath
        if (oldPath != null) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update { it.copy(prescriptionPhotoPath = null) }
    }

    // --- Submit Call ---

    fun submitCall() {
        val state = _uiState.value
        val doctor = state.selectedDoctor ?: return
        val chamber = state.selectedChamber ?: return
        if (!state.canSubmitCall) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submitError = null, submitSuccessMessage = null) }

            val compressedTempFiles = mutableListOf<File>()
            try {
                val prescriptionPart = state.prescriptionPhotoPath?.takeIf { it.isNotBlank() }?.let { path ->
                    val originalFile = File(path)
                    if (originalFile.exists()) {
                        val compressed = ImageCompressor.compressForUpload(appContext, originalFile.absolutePath)
                        if (compressed.absolutePath != originalFile.absolutePath) {
                            compressedTempFiles += compressed
                        }
                        MultipartBody.Part.createFormData(
                            "prescription_photo",
                            compressed.name,
                            compressed.asRequestBody("image/jpeg".toMediaType())
                        )
                    } else {
                        null
                    }
                }

                val textType = "text/plain".toMediaType()
                fun String.asTextBody(): RequestBody = toRequestBody(textType)

                val promoPayload = state.selectedPromoItems.map { item ->
                    mapOf(
                        "item_id" to item.itemId,
                        "item_name" to item.itemName,
                        "qty" to item.quantity
                    )
                }

                val fields = linkedMapOf<String, RequestBody>(
                    "doctor_id" to doctor.doctorId.toString().asTextBody(),
                    "chamber_id" to chamber.chamberId.toString().asTextBody(),
                    "visit_shift" to state.visitShift.trim().asTextBody(),
                    "target_brands" to gson.toJson(
                        state.targetBrands.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    ).asTextBody(),
                    "promotional_items" to gson.toJson(promoPayload).asTextBody(),
                    "gps_lat" to (state.gpsLat ?: 0.0).toString().asTextBody(),
                    "gps_lng" to (state.gpsLng ?: 0.0).toString().asTextBody(),
                    "gps_location_name" to state.gpsLocationName.asTextBody(),
                    "gps_accuracy" to (state.gpsAccuracy ?: 0f).toString().asTextBody(),
                    "gps_timestamp" to state.gpsTimestamp.asTextBody()
                )

                val response = api.submitDirectCall(
                    fields = fields,
                    prescriptionPhoto = prescriptionPart
                )
                val body = response.body()

                if (response.isSuccessful && body?.success == true) {
                    state.prescriptionPhotoPath?.let { path -> runCatching { File(path).delete() } }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitSuccessMessage = body.message ?: "Doctor call submitted successfully."
                        )
                    }
                } else {
                    val errMsg = body?.message ?: parseError(
                        response.errorBody()?.string(),
                        "Failed to submit call (${response.code()})."
                    )
                    _uiState.update { it.copy(isSubmitting = false, submitError = errMsg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitError = e.message ?: "Network error while submitting call."
                    )
                }
            } finally {
                compressedTempFiles.forEach { file ->
                    if (file.exists()) runCatching { file.delete() }
                }
            }
        }
    }

    private fun padBrandSlots(brands: List<String>): List<String> {
        val cleaned = brands.map { it.trim() }.filter { it.isNotEmpty() }
        return if (cleaned.size >= 3) cleaned else cleaned + List(3 - cleaned.size) { "" }
    }

    private fun computeChamberDistance(
        gpsLat: Double?,
        gpsLng: Double?,
        chamber: DoctorChamberDto?
    ): Double? {
        if (gpsLat == null || gpsLng == null || chamber == null) return null
        val cLat = chamber.gpsLat ?: return null
        val cLng = chamber.gpsLng ?: return null
        if (cLat == 0.0 || cLng == 0.0) return null
        return LocationHelper.calculateDistanceMeters(gpsLat, gpsLng, cLat, cLng)
    }

    private fun parseError(errorBody: String?, fallback: String): String {
        if (errorBody.isNullOrBlank()) return fallback
        return runCatching {
            gson.fromJson(errorBody, ApiErrorResponse::class.java)
                ?.message
                ?.takeIf { it.isNotBlank() }
                ?: fallback
        }.getOrDefault(fallback)
    }

    class Factory(
        private val api: PharmaDcrApi,
        private val sessionManager: SessionManager,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CallDoctorViewModel(api, sessionManager, appContext.applicationContext) as T
        }
    }
}
