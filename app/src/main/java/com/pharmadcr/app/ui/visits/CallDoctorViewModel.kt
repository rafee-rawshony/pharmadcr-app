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
import com.pharmadcr.app.data.remote.dto.MpoCallItemDto
import com.pharmadcr.app.data.remote.dto.PrescriptionPayloadDto
import com.pharmadcr.app.data.remote.dto.PrescriptionProductItemDto
import com.pharmadcr.app.data.remote.dto.PrescriptionSyncRequest
import com.pharmadcr.app.data.remote.dto.PromotionalItemReferenceDto
import com.pharmadcr.app.data.remote.dto.ReferenceProductDto
import com.pharmadcr.app.data.remote.dto.TerritoryReferenceDto
import com.pharmadcr.app.ui.components.SearchableSelectItem
import com.pharmadcr.app.util.ImageCompressor
import com.pharmadcr.app.util.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class CallScreenMode(val label: String) {
    DOCTOR_CALL("Doctor Call"),
    CAPTURE_RX("Capture Rx")
}

data class CapturedRxPhoto(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String,
    val taggedProducts: List<ReferenceProductDto> = emptyList()
)

data class LocalRxVaultPhoto(
    val filePath: String,
    val fileName: String,
    val capturedAtMillis: Long
)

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
    val notes: String = "",
    val nameplatePhotoPath: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

data class CallDoctorUiState(
    val selectedMode: CallScreenMode = CallScreenMode.DOCTOR_CALL,

    // Reference data
    val isLoadingReference: Boolean = false,
    val referenceError: String? = null,
    val territories: List<TerritoryReferenceDto> = emptyList(),
    val products: List<ReferenceProductDto> = emptyList(),
    val promotionalItems: List<PromotionalItemReferenceDto> = emptyList(),
    val defaultTerritoryId: Int? = null,
    val defaultTerritoryName: String = "",

    // Shared Approved Doctor Search Dialog
    val searchQuery: String = "",
    val isSearchingDoctors: Boolean = false,
    val doctorSearchError: String? = null,
    val searchResults: List<DoctorSearchItemDto> = emptyList(),
    val showDoctorSearchDialog: Boolean = false,

    // Tab 1: Doctor Call state
    val selectedDoctor: DoctorSearchItemDto? = null,
    val visitShift: String = defaultShiftForTimeOfDay(),
    val selectedWorkWith: List<String> = emptyList(),
    val chambers: List<DoctorChamberDto> = emptyList(),
    val isRefreshingChambers: Boolean = false,
    val selectedChamber: DoctorChamberDto? = null,
    val showCreateChamberModal: Boolean = false,
    val newChamberForm: NewChamberFormState = NewChamberFormState(),
    val chamberSubmittedConfirmation: String? = null,
    val targetBrands: List<String> = listOf("", "", ""),
    val selectedPromoItems: List<SelectedPromoItem> = emptyList(),

    // GPS (shared between Doctor Call, New Chamber, and Capture Rx metadata)
    val isFetchingGps: Boolean = false,
    val gpsLat: Double? = null,
    val gpsLng: Double? = null,
    val gpsAccuracy: Float? = null,
    val gpsLocationName: String = "",
    val gpsTimestamp: String = "",
    val gpsIsoTimestamp: String = "",
    val gpsError: String? = null,
    val chamberDistanceMeters: Float? = null,

    // Mandatory Prescription Photos for Doctor Call (each with independent tagged medicines)
    val prescriptionPhotos: List<CapturedRxPhoto> = emptyList(),

    // Tab 1 submit state
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submitSuccessMessage: String? = null,

    // Tab 2: Post-Call Capture Rx state (linked to Today's Called Doctors, app-private rx_vault, no GPS required)
    val todayCalls: List<MpoCallItemDto> = emptyList(),
    val isLoadingTodayCalls: Boolean = false,
    val todayCallsError: String? = null,
    val showTodayCallPickerDialog: Boolean = false,
    val todayCallSearchQuery: String = "",
    val rxSelectedCall: MpoCallItemDto? = null,
    val rxPhotos: List<CapturedRxPhoto> = emptyList(),
    val rxVaultPhotos: List<LocalRxVaultPhoto> = emptyList(),
    val isLoadingRxVault: Boolean = false,
    val showRxVaultDialog: Boolean = false,
    val rxNotes: String = "",
    val isSubmittingRx: Boolean = false,
    val rxSubmitError: String? = null,
    val rxSubmitSuccessMessage: String? = null
) {
    val uniqueProductCount: Int
        get() = products
            .map { (it.brandName?.trim()?.takeIf { b -> b.isNotBlank() } ?: it.displayName).lowercase() }
            .distinct()
            .size

    val canAddMoreCallBrandSlot: Boolean
        get() = targetBrands.size < uniqueProductCount

    val canRemoveExtraCallBrandSlot: Boolean
        get() = targetBrands.size > 3

    val canAddMoreChamberBrandSlot: Boolean
        get() = newChamberForm.targetBrands.size < uniqueProductCount

    val canRemoveExtraChamberBrandSlot: Boolean
        get() = newChamberForm.targetBrands.size > 3

    val isGpsAcceptable: Boolean
        get() = gpsLat != null && gpsLng != null && gpsAccuracy != null && gpsAccuracy <= 50f

    val hasSelectedChamberPin: Boolean
        get() = selectedChamber?.let {
            it.gpsLat != null && it.gpsLng != null && it.gpsLat != 0.0 && it.gpsLng != 0.0
        } == true

    // 50m chamber geofence: block Doctor Call only when the selected chamber has a saved pin and distance exceeds 50m.
    val isWithinChamberRange: Boolean
        get() = chamberDistanceMeters == null || chamberDistanceMeters <= 50f

    val allCallRxTagged: Boolean
        get() = prescriptionPhotos.isNotEmpty() && prescriptionPhotos.all { it.taggedProducts.isNotEmpty() }

    val allCaptureRxTagged: Boolean
        get() = rxPhotos.isNotEmpty() && rxPhotos.all { it.taggedProducts.isNotEmpty() }

    val availableRxVaultPhotos: List<LocalRxVaultPhoto>
        get() {
            val attachedPaths = rxPhotos.map { it.filePath }.toSet()
            return rxVaultPhotos.filterNot { it.filePath in attachedPaths }
        }

    // Enforce approved chamber, shift, >= 1 Work With, <= 50m GPS accuracy, <= 50m chamber geofence (when pin exists), and >= 1 tagged Rx photo.
    val canSubmitCall: Boolean
        get() {
            val chamberApproved = selectedChamber?.status?.equals("APPROVED", ignoreCase = true) == true
            return !isSubmitting &&
                selectedDoctor != null &&
                selectedChamber != null &&
                chamberApproved &&
                visitShift.isNotBlank() &&
                selectedWorkWith.isNotEmpty() &&
                isGpsAcceptable &&
                isWithinChamberRange &&
                allCallRxTagged
        }

    // Synced with backend rules: mandatory Chamber Phone (7–15 digits, 11 if starting with 01) & 3 distinct Target Brands.
    val canSubmitNewChamber: Boolean
        get() {
            val f = newChamberForm
            val phoneOk = CallDoctorViewModel.isValidChamberPhone(f.chamberPhone)
            val mandatoryBrands = f.targetBrands.take(3).map { it.trim().lowercase() }
            val brandsOk = f.targetBrands.size >= 3 &&
                mandatoryBrands.all { it.isNotEmpty() } &&
                mandatoryBrands.distinct().size == 3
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
                brandsOk &&
                isGpsAcceptable &&
                !f.nameplatePhotoPath.isNullOrBlank()
        }

    // Capture Rx requires at least 1 today's call selected and >= 1 medicine tagged per Rx photo.
    val canSubmitRx: Boolean
        get() = !isSubmittingRx &&
            todayCalls.isNotEmpty() &&
            rxSelectedCall != null &&
            allCaptureRxTagged

    companion object {
        val CALL_SHIFTS = listOf("Morning", "Evening")
        val WORK_WITH_OPTIONS = listOf(
            "Area Manager",
            "Regional Manager",
            "General Head",
            "National Sales Manager"
        )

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

    companion object {
        const val MAX_NOTES_LENGTH = 500
        const val RX_VAULT_DIR = "rx_vault"

        // Matches latest backend validation: 7–15 digits total, and strictly 11 digits when starting with "01".
        fun isValidChamberPhone(digits: String): Boolean {
            if (digits.length !in 7..15) return false
            return if (digits.startsWith("01")) digits.length == 11 else true
        }
    }

    private val gson = Gson()
    private val _uiState = MutableStateFlow(CallDoctorUiState())
    val uiState: StateFlow<CallDoctorUiState> = _uiState.asStateFlow()
    private var doctorSearchJob: Job? = null

    init {
        loadMasterReference()
        loadTodayCalls()
        loadRxVaultPhotos()
    }

    fun onModeSelected(mode: CallScreenMode) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                submitError = null,
                rxSubmitError = null
            )
        }
        if (mode == CallScreenMode.CAPTURE_RX) {
            loadTodayCalls()
            loadRxVaultPhotos()
        }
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

    private var cachedApprovedDoctors: List<DoctorSearchItemDto> = emptyList()

    // --- Approved Doctor Search ---

    fun openDoctorSearchDialog() {
        _uiState.update {
            it.copy(showDoctorSearchDialog = true, doctorSearchError = null)
        }
        loadApprovedDoctors(query = _uiState.value.searchQuery, debounce = false)
    }

    fun closeDoctorSearchDialog() {
        doctorSearchJob?.cancel()
        _uiState.update { it.copy(showDoctorSearchDialog = false) }
    }

    fun searchDoctors(query: String) {
        _uiState.update { it.copy(searchQuery = query, doctorSearchError = null) }
        val trimmed = query.trim()

        // Instant client-side filter over cached approved doctors while debounced API search runs.
        if (cachedApprovedDoctors.isNotEmpty()) {
            val localFiltered = if (trimmed.isEmpty()) {
                cachedApprovedDoctors
            } else {
                filterDoctorsLocally(cachedApprovedDoctors, trimmed)
            }
            _uiState.update { it.copy(searchResults = localFiltered) }
        }

        loadApprovedDoctors(query = query, debounce = true)
    }

    fun loadApprovedDoctors(query: String = "", debounce: Boolean = false) {
        doctorSearchJob?.cancel()
        val trimmed = query.trim()

        doctorSearchJob = viewModelScope.launch {
            if (debounce) {
                delay(250L)
            }
            val showSpinner = _uiState.value.searchResults.isEmpty()
            _uiState.update {
                it.copy(
                    isSearchingDoctors = showSpinner,
                    doctorSearchError = null
                )
            }
            try {
                val response = api.searchDoctors(
                    q = trimmed.ifEmpty { null },
                    phone = null,
                    bmdc = null,
                    approvedOnly = true
                )
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val doctors = body.effectiveDoctors
                    if (trimmed.isEmpty()) {
                        cachedApprovedDoctors = doctors
                    }
                    _uiState.update {
                        it.copy(
                            isSearchingDoctors = false,
                            searchResults = doctors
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
                        doctorSearchError = e.message ?: "Unable to load approved doctors."
                    )
                }
            }
        }
    }

    private fun filterDoctorsLocally(
        doctors: List<DoctorSearchItemDto>,
        query: String
    ): List<DoctorSearchItemDto> {
        return doctors.filter { doc ->
            doc.fullName?.contains(query, ignoreCase = true) == true ||
                doc.phone?.contains(query, ignoreCase = true) == true ||
                doc.bmdcRegNo?.contains(query, ignoreCase = true) == true ||
                doc.specialty?.contains(query, ignoreCase = true) == true ||
                doc.doctorId.toString().contains(query)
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
                chamberDistanceMeters = distance,
                searchQuery = "",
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
                        } ?: updatedChambers
                            .filter { it.status.equals("APPROVED", ignoreCase = true) }
                            .takeIf { it.size == 1 }
                            ?.firstOrNull()

                        val activeBrands = if (state.targetBrands.all { it.isBlank() } && keptSelection != null) {
                            padBrandSlots(keptSelection.targetBrands.orEmpty())
                        } else {
                            state.targetBrands
                        }

                        state.copy(
                            isRefreshingChambers = false,
                            selectedDoctor = updated,
                            chambers = updatedChambers,
                            selectedChamber = keptSelection,
                            targetBrands = activeBrands,
                            chamberDistanceMeters = computeChamberDistance(state.gpsLat, state.gpsLng, keptSelection)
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

    fun toggleWorkWith(role: String) {
        _uiState.update { state ->
            val current = state.selectedWorkWith
            val updated = if (current.contains(role)) {
                current - role
            } else {
                current + role
            }
            state.copy(selectedWorkWith = updated, submitError = null)
        }
    }

    fun selectChamber(chamber: DoctorChamberDto) {
        // Pending chambers cannot be called until Manager approval so unverified locations are blocked from DCRs.
        if (!chamber.status.equals("APPROVED", ignoreCase = true)) return

        _uiState.update { state ->
            state.copy(
                selectedChamber = chamber,
                targetBrands = padBrandSlots(chamber.targetBrands.orEmpty()),
                chamberDistanceMeters = computeChamberDistance(state.gpsLat, state.gpsLng, chamber),
                submitError = null
            )
        }
    }

    // --- Create New Chamber Modal (Synced with Backend Rules) ---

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
        val digits = input.filter { it.isDigit() }.take(15)
        val error = when {
            digits.isEmpty() -> null
            digits.startsWith("01") && digits.length != 11 -> "Must be 11 digits when starting with 01"
            digits.length !in 7..15 -> "Enter 7–15 digits (11 digits if starting with 01)"
            else -> null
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

    fun onNewChamberWorkLocationSelected(location: String) {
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

    fun newChamberTargetBrandItems(slotIndex: Int): List<SearchableSelectItem> {
        val selectedInOtherSlots = _uiState.value.newChamberForm.targetBrands
            .filterIndexed { idx, value -> idx != slotIndex && value.isNotBlank() }
            .map { it.trim().lowercase() }
            .toSet()

        return buildProductSelectItems().filterNot { it.title.lowercase() in selectedInOtherSlots }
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
            if (state.newChamberForm.targetBrands.size >= state.uniqueProductCount) {
                state
            } else {
                state.copy(
                    newChamberForm = state.newChamberForm.copy(
                        targetBrands = state.newChamberForm.targetBrands + ""
                    )
                )
            }
        }
    }

    fun removeLastExtraNewChamberBrandSlot() {
        _uiState.update { state ->
            if (state.newChamberForm.targetBrands.size <= 3) {
                state
            } else {
                state.copy(
                    newChamberForm = state.newChamberForm.copy(
                        targetBrands = state.newChamberForm.targetBrands.dropLast(1)
                    )
                )
            }
        }
    }

    fun onNewChamberNotesChange(input: String) {
        _uiState.update {
            it.copy(newChamberForm = it.newChamberForm.copy(notes = input.take(MAX_NOTES_LENGTH)))
        }
    }

    fun onNewChamberNameplateCaptured(newPath: String) {
        val oldPath = _uiState.value.newChamberForm.nameplatePhotoPath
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
                    "chamber_phone" to form.chamberPhone.trim().asTextBody(),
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
                if (form.workLocation.isNotBlank()) {
                    fields["work_location"] = form.workLocation.trim().asTextBody()
                }
                if (form.notes.isNotBlank()) {
                    fields["notes"] = form.notes.trim().asTextBody()
                }

                val response = api.createDoctorChamber(
                    doctorId = doctor.doctorId,
                    fields = fields,
                    nameplatePhoto = nameplatePart
                )
                val body = response.body()

                if (response.isSuccessful && body?.success == true) {
                    runCatching { originalFile.delete() }
                    val confirmMessage = body.message?.takeIf { it.isNotBlank() }
                        ?: "Chamber submitted successfully."
                    _uiState.update {
                        it.copy(
                            showCreateChamberModal = false,
                            newChamberForm = NewChamberFormState(
                                selectedTerritoryId = it.defaultTerritoryId,
                                selectedTerritoryName = it.defaultTerritoryName
                            ),
                            chamberSubmittedConfirmation = confirmMessage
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

    // --- Target Brands & Promotional Items (Doctor Call) ---

    fun callTargetBrandItems(slotIndex: Int): List<SearchableSelectItem> {
        val selectedInOtherSlots = _uiState.value.targetBrands
            .filterIndexed { idx, value -> idx != slotIndex && value.isNotBlank() }
            .map { it.trim().lowercase() }
            .toSet()

        return buildProductSelectItems().filterNot { it.title.lowercase() in selectedInOtherSlots }
    }

    fun toggleChamberBrandChip(brandName: String) {
        val trimmed = brandName.trim()
        if (trimmed.isEmpty()) return

        _uiState.update { state ->
            val current = state.targetBrands.toMutableList()
            val existingIndex = current.indexOfFirst { it.equals(trimmed, ignoreCase = true) }
            if (existingIndex >= 0) {
                current[existingIndex] = ""
            } else {
                val emptyIdx = current.indexOfFirst { it.isBlank() }
                if (emptyIdx >= 0) {
                    current[emptyIdx] = trimmed
                } else if (current.size < state.uniqueProductCount) {
                    current.add(trimmed)
                }
            }
            state.copy(targetBrands = current)
        }
    }

    fun onTargetBrandSelected(index: Int, brandName: String) {
        _uiState.update { state ->
            val updated = state.targetBrands.toMutableList()
            if (index in updated.indices) updated[index] = brandName
            state.copy(targetBrands = updated)
        }
    }

    fun addMoreBrandSlot() {
        _uiState.update { state ->
            if (state.targetBrands.size >= state.uniqueProductCount) {
                state
            } else {
                state.copy(targetBrands = state.targetBrands + "")
            }
        }
    }

    fun removeLastExtraBrandSlot() {
        _uiState.update { state ->
            if (state.targetBrands.size <= 3) {
                state
            } else {
                state.copy(targetBrands = state.targetBrands.dropLast(1))
            }
        }
    }

    fun promotionalSelectItems(): List<SearchableSelectItem> {
        return _uiState.value.promotionalItems
            .map { item ->
                val subtitle = listOfNotNull(
                    item.itemType?.trim()?.takeIf { it.isNotBlank() },
                    item.unit?.trim()?.takeIf { it.isNotBlank() },
                    item.availableQty?.let { "Stock: $it" }
                ).joinToString(" • ").takeIf { it.isNotBlank() }
                SearchableSelectItem(
                    title = item.displayName,
                    subtitle = subtitle
                )
            }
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

    // --- GPS & Prescription Photos ---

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
                        gpsIsoTimestamp = info.isoTimestamp,
                        gpsError = error,
                        chamberDistanceMeters = computeChamberDistance(info.latitude, info.longitude, state.selectedChamber)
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
        _uiState.update { state ->
            if (state.prescriptionPhotos.any { it.filePath == newPath }) {
                state
            } else {
                state.copy(
                    prescriptionPhotos = state.prescriptionPhotos + CapturedRxPhoto(filePath = newPath),
                    submitError = null
                )
            }
        }
    }

    fun deletePrescriptionPhoto(photoId: String) {
        val target = _uiState.value.prescriptionPhotos.firstOrNull { it.id == photoId }
        if (target != null) {
            runCatching { File(target.filePath).delete() }
        }
        _uiState.update { state ->
            state.copy(
                prescriptionPhotos = state.prescriptionPhotos.filterNot { it.id == photoId },
                submitError = null
            )
        }
    }

    // Per-photo medicine tagging for Doctor Call prescriptions (excludes medicines already tagged on that photo).
    fun callPhotoMedicineSelectItems(photoId: String): List<SearchableSelectItem> {
        val taggedIds = _uiState.value.prescriptionPhotos
            .firstOrNull { it.id == photoId }
            ?.taggedProducts
            ?.map { it.productId }
            ?.toSet()
            .orEmpty()
        return buildProductTagSelectItems(excludedProductIds = taggedIds)
    }

    fun addMedicineToCallPhoto(photoId: String, displayName: String) {
        val product = findProductByTagTitle(displayName) ?: return
        _uiState.update { state ->
            val updated = state.prescriptionPhotos.map { photo ->
                if (photo.id == photoId && photo.taggedProducts.none { it.productId == product.productId }) {
                    photo.copy(taggedProducts = photo.taggedProducts + product)
                } else {
                    photo
                }
            }
            state.copy(prescriptionPhotos = updated, submitError = null)
        }
    }

    fun removeMedicineFromCallPhoto(photoId: String, productId: Int) {
        _uiState.update { state ->
            val updated = state.prescriptionPhotos.map { photo ->
                if (photo.id == photoId) {
                    photo.copy(taggedProducts = photo.taggedProducts.filterNot { it.productId == productId })
                } else {
                    photo
                }
            }
            state.copy(prescriptionPhotos = updated)
        }
    }

    // --- Tab 2: Post-Call Capture Rx (Today's Called Doctors + App-Private rx_vault, No GPS Check) ---
    // Anti-fraud rule: External device gallery access is intentionally blocked; only app-captured rx_vault photos are allowed.

    fun loadRxVaultPhotos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRxVault = true) }
            val photos = withContext(Dispatchers.IO) {
                val vaultDir = File(appContext.filesDir, RX_VAULT_DIR).apply { mkdirs() }
                vaultDir.listFiles()
                    .orEmpty()
                    .filter { file ->
                        file.isFile &&
                            file.length() > 0L &&
                            (file.extension.equals("jpg", ignoreCase = true) ||
                                file.extension.equals("jpeg", ignoreCase = true) ||
                                file.extension.equals("png", ignoreCase = true))
                    }
                    .sortedByDescending { it.lastModified() }
                    .map { file ->
                        LocalRxVaultPhoto(
                            filePath = file.absolutePath,
                            fileName = file.name,
                            capturedAtMillis = file.lastModified()
                        )
                    }
            }
            _uiState.update { state ->
                val existingPaths = photos.map { it.filePath }.toSet()
                state.copy(
                    rxVaultPhotos = photos,
                    isLoadingRxVault = false,
                    rxPhotos = state.rxPhotos.filter { it.filePath in existingPaths }
                )
            }
        }
    }

    fun openRxVaultDialog() {
        _uiState.update { it.copy(showRxVaultDialog = true) }
        loadRxVaultPhotos()
    }

    fun closeRxVaultDialog() {
        _uiState.update { it.copy(showRxVaultDialog = false) }
    }

    fun attachRxVaultPhoto(filePath: String) {
        _uiState.update { state ->
            val updatedPhotos = if (state.rxPhotos.any { it.filePath == filePath }) {
                state.rxPhotos
            } else {
                state.rxPhotos + CapturedRxPhoto(filePath = filePath)
            }
            state.copy(
                rxPhotos = updatedPhotos,
                showRxVaultDialog = false,
                rxSubmitError = null,
                rxSubmitSuccessMessage = null
            )
        }
    }

    fun deleteRxVaultPhoto(filePath: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { File(filePath).delete() }
            }
            _uiState.update { state ->
                state.copy(
                    rxVaultPhotos = state.rxVaultPhotos.filterNot { it.filePath == filePath },
                    rxPhotos = state.rxPhotos.filterNot { it.filePath == filePath }
                )
            }
        }
    }

    fun loadTodayCalls() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingTodayCalls = it.todayCalls.isEmpty(),
                    todayCallsError = null
                )
            }
            try {
                val response = api.getMpoCalls(todayOnly = true)
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val calls = body.effectiveVisits
                    _uiState.update { state ->
                        val updatedSelection = state.rxSelectedCall?.let { prev ->
                            calls.firstOrNull {
                                (prev.visitId != null && it.visitId == prev.visitId) ||
                                    (it.doctorId == prev.doctorId && it.chamberId == prev.chamberId)
                            }
                        }
                        state.copy(
                            todayCalls = calls,
                            isLoadingTodayCalls = false,
                            todayCallsError = null,
                            rxSelectedCall = updatedSelection
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingTodayCalls = false,
                            todayCallsError = body?.message ?: "Failed to load today's calls (${response.code()})."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingTodayCalls = false,
                        todayCallsError = e.message ?: "Unable to load today's calls."
                    )
                }
            }
        }
    }

    fun openTodayCallPickerDialog() {
        _uiState.update {
            it.copy(
                showTodayCallPickerDialog = true,
                todayCallSearchQuery = "",
                todayCallsError = null
            )
        }
        loadTodayCalls()
    }

    fun closeTodayCallPickerDialog() {
        _uiState.update { it.copy(showTodayCallPickerDialog = false) }
    }

    fun onTodayCallSearchQueryChange(query: String) {
        _uiState.update { it.copy(todayCallSearchQuery = query) }
    }

    fun selectTodayCall(call: MpoCallItemDto) {
        _uiState.update {
            it.copy(
                rxSelectedCall = call,
                showTodayCallPickerDialog = false,
                todayCallSearchQuery = "",
                rxSubmitError = null,
                rxSubmitSuccessMessage = null
            )
        }
    }

    fun onRxPhotoCaptured(newPath: String) {
        _uiState.update { state ->
            if (state.rxPhotos.any { it.filePath == newPath }) {
                state
            } else {
                state.copy(
                    rxPhotos = state.rxPhotos + CapturedRxPhoto(filePath = newPath),
                    rxSubmitError = null,
                    rxSubmitSuccessMessage = null
                )
            }
        }
        loadRxVaultPhotos()
    }

    // Detach from the current form without deleting the persistent rx_vault file so it remains selectable later.
    fun deleteRxPhoto(photoId: String) {
        _uiState.update { state ->
            state.copy(
                rxPhotos = state.rxPhotos.filterNot { it.id == photoId },
                rxSubmitError = null
            )
        }
    }

    // Per-photo medicine tagging for Capture Rx photos.
    fun rxPhotoMedicineSelectItems(photoId: String): List<SearchableSelectItem> {
        val taggedIds = _uiState.value.rxPhotos
            .firstOrNull { it.id == photoId }
            ?.taggedProducts
            ?.map { it.productId }
            ?.toSet()
            .orEmpty()
        return buildProductTagSelectItems(excludedProductIds = taggedIds)
    }

    fun addMedicineToRxPhoto(photoId: String, displayName: String) {
        val product = findProductByTagTitle(displayName) ?: return
        _uiState.update { state ->
            val updated = state.rxPhotos.map { photo ->
                if (photo.id == photoId && photo.taggedProducts.none { it.productId == product.productId }) {
                    photo.copy(taggedProducts = photo.taggedProducts + product)
                } else {
                    photo
                }
            }
            state.copy(rxPhotos = updated, rxSubmitError = null)
        }
    }

    fun removeMedicineFromRxPhoto(photoId: String, productId: Int) {
        _uiState.update { state ->
            val updated = state.rxPhotos.map { photo ->
                if (photo.id == photoId) {
                    photo.copy(taggedProducts = photo.taggedProducts.filterNot { it.productId == productId })
                } else {
                    photo
                }
            }
            state.copy(rxPhotos = updated)
        }
    }

    fun onRxNotesChange(input: String) {
        _uiState.update { it.copy(rxNotes = input.take(MAX_NOTES_LENGTH)) }
    }

    fun dismissRxSuccessMessage() {
        _uiState.update { it.copy(rxSubmitSuccessMessage = null) }
    }

    fun clearAllCapturedPhotos() {
        val state = _uiState.value
        state.prescriptionPhotos.forEach { photo -> runCatching { File(photo.filePath).delete() } }
        // Intentionally preserve rx_vault files across screen close so unsubmitted Rx photos stay available locally.
        state.newChamberForm.nameplatePhotoPath?.let { path -> runCatching { File(path).delete() } }
    }

    // --- Submit Call (Doctor Call Tab) ---

    fun submitCall() {
        val state = _uiState.value
        val doctor = state.selectedDoctor ?: return
        val chamber = state.selectedChamber ?: return

        // Enforce 50m chamber geofence when the selected chamber has a saved GPS pin.
        val chamberDistance = state.chamberDistanceMeters
        if (chamberDistance != null && chamberDistance > 50f) {
            _uiState.update {
                it.copy(
                    submitError = "Outside chamber range (${chamberDistance.toInt()}m away) — move within 50m to submit"
                )
            }
            return
        }
        if (state.selectedWorkWith.isEmpty()) {
            _uiState.update {
                it.copy(submitError = "Please select at least 1 'Work With' person.")
            }
            return
        }
        if (state.prescriptionPhotos.isNotEmpty() && state.prescriptionPhotos.any { it.taggedProducts.isEmpty() }) {
            _uiState.update {
                it.copy(submitError = "Please tag at least 1 medicine for every prescription photo.")
            }
            return
        }
        if (!state.canSubmitCall) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submitError = null, submitSuccessMessage = null) }

            val compressedTempFiles = mutableListOf<File>()
            try {
                // Mandatory prescription enforcement: attach primary Rx photo directly to /api/v1/visits.
                val primaryPhoto = state.prescriptionPhotos.firstOrNull()
                val primaryFile = primaryPhoto?.filePath?.let { File(it) }?.takeIf { it.exists() }
                if (primaryPhoto == null || primaryFile == null) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = "At least 1 prescription photo is required to submit a call."
                        )
                    }
                    return@launch
                }

                val compressed = ImageCompressor.compressForUpload(appContext, primaryFile.absolutePath)
                if (compressed.absolutePath != primaryFile.absolutePath) {
                    compressedTempFiles += compressed
                }
                val prescriptionPart = MultipartBody.Part.createFormData(
                    "prescription_photo",
                    compressed.name,
                    compressed.asRequestBody("image/jpeg".toMediaType())
                )

                val textType = "text/plain".toMediaType()
                fun String.asTextBody(): RequestBody = toRequestBody(textType)

                val promoPayload = state.selectedPromoItems.map { item ->
                    mapOf(
                        "item_id" to item.itemId,
                        "item_name" to item.itemName,
                        "qty" to item.quantity
                    )
                }

                val primaryPrescriptionItems = primaryPhoto.taggedProducts
                    .distinctBy { it.productId }
                    .map { product ->
                        mapOf(
                            "product_id" to product.productId,
                            "brand_name" to (product.brandName?.takeIf { b -> b.isNotBlank() } ?: product.displayName)
                        )
                    }

                // Send ISO-8601 timestamp for backend check_in_time parsing while keeping UI gpsTimestamp formatted for display.
                val isoCheckInTime = state.gpsIsoTimestamp.ifBlank { LocationHelper.formatIsoTimestamp() }

                val fields = linkedMapOf<String, RequestBody>(
                    "doctor_id" to doctor.doctorId.toString().asTextBody(),
                    "chamber_id" to chamber.chamberId.toString().asTextBody(),
                    "visit_shift" to state.visitShift.trim().asTextBody(),
                    "work_with" to gson.toJson(state.selectedWorkWith).asTextBody(),
                    "target_brands" to gson.toJson(
                        state.targetBrands.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    ).asTextBody(),
                    "promotional_items" to gson.toJson(promoPayload).asTextBody(),
                    "gps_lat" to (state.gpsLat ?: 0.0).toString().asTextBody(),
                    "gps_lng" to (state.gpsLng ?: 0.0).toString().asTextBody(),
                    "gps_location_name" to state.gpsLocationName.asTextBody(),
                    "gps_accuracy" to (state.gpsAccuracy ?: 0f).toString().asTextBody(),
                    "check_in_time" to isoCheckInTime.asTextBody(),
                    "gps_timestamp" to isoCheckInTime.asTextBody()
                )
                if (primaryPrescriptionItems.isNotEmpty()) {
                    fields["prescription_items"] = gson.toJson(primaryPrescriptionItems).asTextBody()
                }

                val response = api.submitDirectCall(
                    fields = fields,
                    prescriptionPhoto = prescriptionPart
                )
                val body = response.body()

                if (response.isSuccessful && body?.success == true) {
                    // Upload any extra prescription photos along with their per-photo tagged medicines.
                    val extraPhotos = state.prescriptionPhotos.drop(1)
                    if (extraPhotos.isNotEmpty()) {
                        uploadExtraPrescriptionsBestEffort(
                            photos = extraPhotos,
                            doctorId = doctor.doctorId,
                            remarks = "Chamber: ${chamber.chamberName ?: "#${chamber.chamberId}"}",
                            lat = state.gpsLat,
                            lng = state.gpsLng,
                            compressedTempFiles = compressedTempFiles
                        )
                    }

                    state.prescriptionPhotos.forEach { photo -> runCatching { File(photo.filePath).delete() } }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedWorkWith = emptyList(),
                            submitSuccessMessage = body.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: "Doctor call submitted successfully."
                        )
                    }
                    loadTodayCalls()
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

    // --- Submit Post-Call Rx (Capture Rx Tab: Call-First, No GPS Check) ---

    fun submitRx() {
        val state = _uiState.value
        if (state.isSubmittingRx) return
        if (state.todayCalls.isEmpty()) {
            _uiState.update { it.copy(rxSubmitError = "Call a doctor first before submitting post-call Rx.") }
            return
        }
        if (state.rxPhotos.isEmpty()) {
            _uiState.update { it.copy(rxSubmitError = "Please capture or pick at least 1 prescription photo.") }
            return
        }
        if (state.rxPhotos.any { it.taggedProducts.isEmpty() }) {
            _uiState.update {
                it.copy(rxSubmitError = "Please tag at least 1 medicine for every prescription photo.")
            }
            return
        }
        val selectedCall = state.rxSelectedCall
        if (selectedCall == null) {
            _uiState.update { it.copy(rxSubmitError = "Please select a doctor before submitting") }
            return
        }
        val doctorId = selectedCall.doctorId ?: 0
        if (doctorId <= 0) {
            _uiState.update { it.copy(rxSubmitError = "Selected call is missing doctor details.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingRx = true,
                    rxSubmitError = null,
                    rxSubmitSuccessMessage = null
                )
            }

            val compressedTempFiles = mutableListOf<File>()
            try {
                val captureDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val visitId = selectedCall.visitId?.takeIf { it.isNotBlank() }
                val remarks = buildList {
                    selectedCall.chamberName?.takeIf { it.isNotBlank() }?.let {
                        add("Chamber: $it")
                    }
                    state.rxNotes.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                }.joinToString(" | ").takeIf { it.isNotBlank() }

                val payloads = mutableListOf<PrescriptionPayloadDto>()
                for (photo in state.rxPhotos) {
                    val originalFile = File(photo.filePath)
                    if (!originalFile.exists()) {
                        _uiState.update {
                            it.copy(
                                isSubmittingRx = false,
                                rxSubmitError = "A selected prescription photo is missing. Please add it again."
                            )
                        }
                        return@launch
                    }

                    val compressed = ImageCompressor.compressForUpload(appContext, originalFile.absolutePath)
                    if (compressed.absolutePath != originalFile.absolutePath) {
                        compressedTempFiles += compressed
                    }

                    val imagePart = MultipartBody.Part.createFormData(
                        "image",
                        compressed.name,
                        compressed.asRequestBody("image/jpeg".toMediaType())
                    )
                    val typeBody = "prescription".toRequestBody("text/plain".toMediaType())

                    val uploadResp = api.uploadImage(image = imagePart, type = typeBody)
                    val uploadBody = uploadResp.body()
                    if (!uploadResp.isSuccessful || uploadBody?.success != true || uploadBody.imageUrl.isNullOrBlank()) {
                        val errMsg = uploadBody?.message ?: parseError(
                            uploadResp.errorBody()?.string(),
                            "Failed to upload prescription image (${uploadResp.code()})."
                        )
                        _uiState.update { it.copy(isSubmittingRx = false, rxSubmitError = errMsg) }
                        return@launch
                    }

                    val photoItems = photo.taggedProducts
                        .distinctBy { it.productId }
                        .map { PrescriptionProductItemDto(productId = it.productId) }

                    // Post-call Capture Rx intentionally omits GPS verification & coordinates.
                    payloads += PrescriptionPayloadDto(
                        prescriptionId = UUID.randomUUID().toString(),
                        doctorId = doctorId,
                        visitId = visitId,
                        captureDate = captureDate,
                        imageUrl = uploadBody.imageUrl,
                        latitude = null,
                        longitude = null,
                        remarks = remarks,
                        items = photoItems
                    )
                }

                val syncResp = api.syncPrescriptions(PrescriptionSyncRequest(prescriptions = payloads))
                val syncBody = syncResp.body()
                if (syncResp.isSuccessful && syncBody?.success == true) {
                    // Delete submitted Rx photos from rx_vault so the same local photo cannot be submitted twice.
                    withContext(Dispatchers.IO) {
                        state.rxPhotos.forEach { photo -> runCatching { File(photo.filePath).delete() } }
                    }
                    val doctorLabel = selectedCall.doctorName?.takeIf { it.isNotBlank() } ?: "Doctor"
                    val msg = syncBody.message?.takeIf { it.isNotBlank() }
                        ?: "Prescription captured for $doctorLabel."
                    _uiState.update {
                        it.copy(
                            isSubmittingRx = false,
                            rxSelectedCall = null,
                            rxPhotos = emptyList(),
                            rxNotes = "",
                            rxSubmitSuccessMessage = msg
                        )
                    }
                    loadTodayCalls()
                    loadRxVaultPhotos()
                } else {
                    val errMsg = syncBody?.message ?: parseError(
                        syncResp.errorBody()?.string(),
                        "Failed to submit prescription (${syncResp.code()})."
                    )
                    _uiState.update { it.copy(isSubmittingRx = false, rxSubmitError = errMsg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingRx = false,
                        rxSubmitError = e.message ?: "Network error while submitting prescription."
                    )
                }
            } finally {
                compressedTempFiles.forEach { file ->
                    if (file.exists()) runCatching { file.delete() }
                }
            }
        }
    }

    private suspend fun uploadExtraPrescriptionsBestEffort(
        photos: List<CapturedRxPhoto>,
        doctorId: Int,
        remarks: String?,
        lat: Double?,
        lng: Double?,
        compressedTempFiles: MutableList<File>
    ) {
        val captureDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val payloads = mutableListOf<PrescriptionPayloadDto>()
        for (photo in photos) {
            val file = File(photo.filePath)
            if (!file.exists()) continue
            val compressed = ImageCompressor.compressForUpload(appContext, file.absolutePath)
            if (compressed.absolutePath != file.absolutePath) {
                compressedTempFiles += compressed
            }
            val imagePart = MultipartBody.Part.createFormData(
                "image",
                compressed.name,
                compressed.asRequestBody("image/jpeg".toMediaType())
            )
            val typeBody = "prescription".toRequestBody("text/plain".toMediaType())
            val resp = runCatching { api.uploadImage(image = imagePart, type = typeBody) }.getOrNull()
            val url = resp?.takeIf { it.isSuccessful }?.body()?.takeIf { it.success }?.imageUrl
            if (!url.isNullOrBlank()) {
                val photoItems = photo.taggedProducts
                    .distinctBy { it.productId }
                    .map { PrescriptionProductItemDto(productId = it.productId) }
                payloads += PrescriptionPayloadDto(
                    prescriptionId = UUID.randomUUID().toString(),
                    doctorId = doctorId,
                    captureDate = captureDate,
                    imageUrl = url,
                    latitude = lat,
                    longitude = lng,
                    remarks = remarks,
                    items = photoItems
                )
            }
        }
        if (payloads.isNotEmpty()) {
            runCatching { api.syncPrescriptions(PrescriptionSyncRequest(prescriptions = payloads)) }
        }
    }

    private fun buildProductTagSelectItems(excludedProductIds: Set<Int>): List<SearchableSelectItem> {
        return _uiState.value.products
            .filterNot { it.productId in excludedProductIds }
            .map { product ->
                val brand = product.brandName?.trim()?.takeIf { it.isNotBlank() } ?: product.displayName
                val subtitle = listOfNotNull(
                    product.genericName?.trim()?.takeIf { it.isNotBlank() },
                    product.strength?.trim()?.takeIf { it.isNotBlank() }
                ).joinToString(" / ").takeIf { it.isNotBlank() }
                SearchableSelectItem(
                    title = product.displayName,
                    subtitle = subtitle ?: brand,
                    keywords = listOfNotNull(brand, product.dosageForm, product.category).joinToString(" ")
                )
            }
    }

    private fun findProductByTagTitle(displayName: String): ReferenceProductDto? {
        return _uiState.value.products.firstOrNull {
            it.displayName.equals(displayName, ignoreCase = true)
        }
    }

    private fun buildProductSelectItems(): List<SearchableSelectItem> {
        return _uiState.value.products
            .map { product ->
                val brand = product.brandName?.trim()?.takeIf { it.isNotBlank() } ?: product.displayName
                val subtitle = listOfNotNull(
                    product.genericName?.trim()?.takeIf { it.isNotBlank() },
                    product.strength?.trim()?.takeIf { it.isNotBlank() }
                ).joinToString(" / ").takeIf { it.isNotBlank() }
                SearchableSelectItem(
                    title = brand,
                    subtitle = subtitle,
                    keywords = listOfNotNull(product.dosageForm, product.category).joinToString(" ")
                )
            }
            .distinctBy { "${it.title.lowercase()}|${it.subtitle.orEmpty().lowercase()}" }
    }

    private fun padBrandSlots(brands: List<String>): List<String> {
        val cleaned = brands.map { it.trim() }.filter { it.isNotEmpty() }
        return if (cleaned.size >= 3) cleaned else cleaned + List(3 - cleaned.size) { "" }
    }

    private fun computeChamberDistance(
        gpsLat: Double?,
        gpsLng: Double?,
        chamber: DoctorChamberDto?
    ): Float? {
        if (gpsLat == null || gpsLng == null || chamber == null) return null
        val cLat = chamber.gpsLat ?: return null
        val cLng = chamber.gpsLng ?: return null
        if (cLat == 0.0 || cLng == 0.0) return null
        return LocationHelper.calculateDistanceMeters(gpsLat, gpsLng, cLat, cLng).toFloat()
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
