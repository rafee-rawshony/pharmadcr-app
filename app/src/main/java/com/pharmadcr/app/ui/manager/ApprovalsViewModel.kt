package com.pharmadcr.app.ui.manager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.pharmadcr.app.BuildConfig
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.ApiErrorResponse
import com.pharmadcr.app.data.remote.dto.ChamberApprovalRequest
import com.pharmadcr.app.data.remote.dto.DoctorApprovalRequest
import com.pharmadcr.app.data.remote.dto.PendingDoctorRequestDto
import com.pharmadcr.app.data.remote.dto.PendingDoctorsResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ApprovalProposalType(val label: String) {
    NEW_DOCTOR("New Doctor"),
    ADD_CHAMBER("Add Chamber")
}

enum class ApprovalFilter(val label: String) {
    ALL("All"),
    NEW_DOCTORS("New Doctors"),
    ADD_CHAMBERS("Add Chambers")
}

data class PendingApprovalItem(
    val key: String,
    val type: ApprovalProposalType,
    val doctorId: Int,
    val chamberId: Int?,
    val fullName: String,
    val phoneNumber: String,
    val bmdcCode: String,
    val dobDayMonth: String,
    val marriageDayMonth: String,
    val gender: String,
    val religion: String,
    val morningInstitute: String,
    val isQualified: Boolean?,
    val degree: String,
    val specializeDegrees: List<String>,
    val specialty: String,
    val designation: String,
    val doctorClass: String,
    val submittedByName: String,
    val chamberType: String,
    val chamberName: String,
    val chamberAddress: String,
    val chamberPhone: String,
    val workLocation: String,
    val territoryName: String,
    val visitingShift: String,
    val visitingDays: String,
    val patientsPerDay: Int?,
    val chamberCategory: String,
    val targetBrands: List<String>,
    val notes: String,
    val gpsLocationName: String,
    val gpsAccuracy: Double?,
    val gpsTimestamp: String,
    val gpsLat: Double?,
    val gpsLng: Double?,
    val nameplatePhotoUrl: String?,
    val visitingCardPhotoUrl: String?,
    val createdAt: String
)

data class ApprovalsUiState(
    val isLoading: Boolean = false,
    val isSubmittingAction: Boolean = false,
    val activeActionKey: String? = null,
    val allItems: List<PendingApprovalItem> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: ApprovalFilter = ApprovalFilter.ALL,
    val errorMessage: String? = null,
    val actionFeedback: String? = null
) {
    val filteredItems: List<PendingApprovalItem>
        get() {
            val byType = when (selectedFilter) {
                ApprovalFilter.ALL -> allItems
                ApprovalFilter.NEW_DOCTORS -> allItems.filter { it.type == ApprovalProposalType.NEW_DOCTOR }
                ApprovalFilter.ADD_CHAMBERS -> allItems.filter { it.type == ApprovalProposalType.ADD_CHAMBER }
            }
            val q = searchQuery.trim()
            if (q.isEmpty()) return byType
            return byType.filter { item ->
                item.fullName.contains(q, ignoreCase = true) ||
                    item.phoneNumber.contains(q, ignoreCase = true) ||
                    item.chamberName.contains(q, ignoreCase = true) ||
                    item.territoryName.contains(q, ignoreCase = true) ||
                    item.submittedByName.contains(q, ignoreCase = true)
            }
        }
}

class ApprovalsViewModel(
    private val api: PharmaDcrApi,
    private val userRole: String
) : ViewModel() {

    private val gson = Gson()
    private val _uiState = MutableStateFlow(ApprovalsUiState())
    val uiState: StateFlow<ApprovalsUiState> = _uiState.asStateFlow()

    companion object {
        // Role guard: only MANAGER and ADMIN accounts may review or approve/reject proposals.
        fun isApproverRole(role: String?): Boolean {
            return role?.trim()?.uppercase() in setOf("MANAGER", "ADMIN")
        }

        fun extractPendingItems(body: PendingDoctorsResponse): List<PendingApprovalItem> {
            val taggedFromChambers = body.chambers.map { dto ->
                if (dto.requestType.isNullOrBlank()) dto.copy(requestType = "ADD_CHAMBER") else dto
            }
            val combined = buildList {
                addAll(body.doctors)
                addAll(body.pendingDoctors)
                addAll(body.requests)
                addAll(body.data.orEmpty())
                addAll(taggedFromChambers)
            }
            return combined
                .map { mapDtoToItem(it) }
                .distinctBy { it.key }
        }

        private fun mapDtoToItem(dto: PendingDoctorRequestDto): PendingApprovalItem {
            val nestedChamber = dto.chamber ?: dto.chambers?.firstOrNull()
            val resolvedChamberId = dto.chamberId ?: nestedChamber?.chamberId?.takeIf { it > 0 }
            val resolvedType = classifyProposalType(dto, resolvedChamberId)

            val rawName = dto.fullName.trim().ifBlank { "Doctor #${dto.doctorId}" }
            val displayDoctorName = if (rawName.uppercase().startsWith("DR.")) {
                rawName.uppercase()
            } else {
                "DR. ${rawName.uppercase()}"
            }

            val resolvedClass = dto.doctorClass?.trim()?.takeIf { it.isNotBlank() }
                ?: dto.category?.trim()?.takeIf { it.isNotBlank() }
                ?: ""

            val resolvedChamberCategory = dto.chamberCategory?.trim()?.takeIf { it.isNotBlank() }
                ?: nestedChamber?.chamberCategory?.trim()?.takeIf { it.isNotBlank() }
                ?: ""

            val resolvedSubmittedBy = listOfNotNull(
                dto.submittedByName?.trim()?.takeIf { it.isNotBlank() },
                dto.submittedByCode?.trim()?.takeIf { it.isNotBlank() }?.let { "($it)" }
            ).joinToString(" ").ifBlank { "MPO" }

            return PendingApprovalItem(
                key = "${resolvedType.name}_${dto.doctorId}_${resolvedChamberId ?: 0}",
                type = resolvedType,
                doctorId = dto.doctorId,
                chamberId = resolvedChamberId,
                fullName = displayDoctorName,
                phoneNumber = dto.phoneNumber.orEmpty().trim(),
                bmdcCode = dto.bmdcRegNo.orEmpty().trim(),
                dobDayMonth = dto.dobDayMonth.orEmpty().trim(),
                marriageDayMonth = dto.marriageDayMonth.orEmpty().trim(),
                gender = dto.gender.orEmpty().trim(),
                religion = dto.religion.orEmpty().trim(),
                morningInstitute = dto.morningInstitute.orEmpty().trim(),
                isQualified = dto.isQualified,
                degree = dto.degree.orEmpty().trim(),
                specializeDegrees = dto.specializeDegrees.orEmpty().filter { it.isNotBlank() },
                specialty = dto.specialty.orEmpty().trim(),
                designation = dto.designation.orEmpty().trim(),
                doctorClass = resolvedClass,
                submittedByName = resolvedSubmittedBy,
                chamberType = dto.chamberType?.takeIf { it.isNotBlank() } ?: nestedChamber?.chamberType.orEmpty(),
                chamberName = dto.chamberName?.takeIf { it.isNotBlank() } ?: nestedChamber?.chamberName.orEmpty(),
                chamberAddress = dto.chamberAddress?.takeIf { it.isNotBlank() } ?: nestedChamber?.chamberAddress.orEmpty(),
                chamberPhone = dto.chamberPhone?.takeIf { it.isNotBlank() } ?: nestedChamber?.chamberPhone.orEmpty(),
                workLocation = dto.workLocation?.takeIf { it.isNotBlank() } ?: nestedChamber?.workLocation.orEmpty(),
                territoryName = dto.territoryName?.takeIf { it.isNotBlank() } ?: nestedChamber?.territoryName.orEmpty(),
                visitingShift = dto.visitingShift?.takeIf { it.isNotBlank() } ?: nestedChamber?.visitingShift.orEmpty(),
                visitingDays = dto.visitingDays?.takeIf { it.isNotBlank() } ?: nestedChamber?.visitingDays.orEmpty(),
                patientsPerDay = dto.patientsPerDay ?: nestedChamber?.patientsPerDay,
                chamberCategory = resolvedChamberCategory,
                targetBrands = (dto.targetBrands?.takeIf { it.isNotEmpty() } ?: nestedChamber?.targetBrands.orEmpty())
                    .map { it.trim() }
                    .filter { it.isNotEmpty() },
                notes = dto.notes?.takeIf { it.isNotBlank() } ?: nestedChamber?.notes.orEmpty(),
                gpsLocationName = dto.gpsLocationName?.takeIf { it.isNotBlank() } ?: nestedChamber?.gpsLocationName.orEmpty(),
                gpsAccuracy = dto.gpsAccuracy ?: nestedChamber?.gpsAccuracy,
                gpsTimestamp = dto.gpsTimestamp?.takeIf { it.isNotBlank() } ?: nestedChamber?.gpsTimestamp.orEmpty(),
                gpsLat = dto.chamberLat ?: nestedChamber?.gpsLat,
                gpsLng = dto.chamberLng ?: nestedChamber?.gpsLng,
                nameplatePhotoUrl = resolvePhotoUrl(dto.nameplateImageUrl ?: nestedChamber?.nameplatePhotoUrl),
                visitingCardPhotoUrl = resolvePhotoUrl(dto.visitingCardPhotoUrl ?: nestedChamber?.visitingCardPhotoUrl),
                createdAt = dto.createdAt.orEmpty()
            )
        }

        private fun classifyProposalType(
            dto: PendingDoctorRequestDto,
            chamberId: Int?
        ): ApprovalProposalType {
            val rawType = dto.requestType?.trim()?.uppercase().orEmpty()
            return when {
                "CHAMBER" in rawType -> ApprovalProposalType.ADD_CHAMBER
                "DOCTOR" in rawType -> ApprovalProposalType.NEW_DOCTOR
                dto.isNewDoctor == false -> ApprovalProposalType.ADD_CHAMBER
                dto.isNewDoctor == true -> ApprovalProposalType.NEW_DOCTOR
                dto.doctorStatus.equals("APPROVED", ignoreCase = true) && (chamberId ?: 0) > 0 ->
                    ApprovalProposalType.ADD_CHAMBER
                else -> ApprovalProposalType.NEW_DOCTOR
            }
        }

        private fun resolvePhotoUrl(rawUrl: String?): String? {
            val trimmed = rawUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
            if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                return trimmed
            }
            val base = BuildConfig.API_BASE_URL.trimEnd('/')
            val origin = base.removeSuffix("/api/v1").removeSuffix("/api")
            return if (trimmed.startsWith("/")) "$origin$trimmed" else "$origin/$trimmed"
        }
    }

    init {
        if (isApproverRole(userRole)) {
            loadPendingApprovals()
        } else {
            _uiState.update {
                it.copy(errorMessage = "Only Manager or Admin accounts can access approvals.")
            }
        }
    }

    fun loadPendingApprovals(silent: Boolean = false) {
        if (!isApproverRole(userRole)) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = if (silent) it.isLoading else true,
                    errorMessage = null
                )
            }
            try {
                val response = api.getPendingDoctorRequests()
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val items = extractPendingItems(body)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            allItems = items,
                            errorMessage = null
                        )
                    }
                } else {
                    val err = body?.message ?: parseError(
                        response.errorBody()?.string(),
                        "Failed to load pending approvals (${response.code()})."
                    )
                    _uiState.update { it.copy(isLoading = false, errorMessage = err) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Unable to load pending approvals."
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterSelected(filter: ApprovalFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(actionFeedback = null, errorMessage = null) }
    }

    fun approveItem(item: PendingApprovalItem, onChanged: () -> Unit) {
        submitVerification(item = item, action = "APPROVED", rejectionNote = null, onChanged = onChanged)
    }

    fun rejectItem(item: PendingApprovalItem, rejectionNote: String, onChanged: () -> Unit) {
        // Rejection requires a non-blank note so MPOs know why the doctor or chamber was declined.
        val cleanNote = rejectionNote.trim()
        if (cleanNote.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a rejection reason.") }
            return
        }
        submitVerification(item = item, action = "REJECTED", rejectionNote = cleanNote, onChanged = onChanged)
    }

    private fun submitVerification(
        item: PendingApprovalItem,
        action: String,
        rejectionNote: String?,
        onChanged: () -> Unit
    ) {
        if (!isApproverRole(userRole) || _uiState.value.isSubmittingAction) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingAction = true,
                    activeActionKey = item.key,
                    errorMessage = null,
                    actionFeedback = null
                )
            }

            try {
                // Route standalone chamber requests to /doctors/chambers/verify and new doctor proposals to /doctors/verify.
                val response = if (item.type == ApprovalProposalType.ADD_CHAMBER && item.chamberId != null) {
                    api.verifyChamberRequest(
                        ChamberApprovalRequest(
                            chamberId = item.chamberId,
                            doctorId = item.doctorId.takeIf { it > 0 },
                            action = action,
                            status = action,
                            rejectionReason = rejectionNote,
                            rejectionComment = rejectionNote,
                            comment = rejectionNote
                        )
                    )
                } else {
                    api.verifyDoctorRequest(
                        DoctorApprovalRequest(
                            doctorId = item.doctorId,
                            action = action,
                            status = action,
                            rejectionReason = rejectionNote,
                            rejectionComment = rejectionNote,
                            comment = rejectionNote
                        )
                    )
                }

                val body = response.body()
                if (response.isSuccessful && (body == null || body.success)) {
                    val verb = if (action == "APPROVED") "approved" else "rejected"
                    val target = if (item.type == ApprovalProposalType.ADD_CHAMBER) {
                        "Chamber for ${item.fullName}"
                    } else {
                        item.fullName
                    }
                    _uiState.update { state ->
                        state.copy(
                            isSubmittingAction = false,
                            activeActionKey = null,
                            allItems = state.allItems.filterNot { it.key == item.key },
                            actionFeedback = body?.message?.takeIf { it.isNotBlank() } ?: "$target $verb."
                        )
                    }
                    onChanged()
                    loadPendingApprovals(silent = true)
                } else {
                    val err = body?.message ?: parseError(
                        response.errorBody()?.string(),
                        "Verification failed (${response.code()})."
                    )
                    _uiState.update {
                        it.copy(
                            isSubmittingAction = false,
                            activeActionKey = null,
                            errorMessage = err
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingAction = false,
                        activeActionKey = null,
                        errorMessage = e.message ?: "Network error during verification."
                    )
                }
            }
        }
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
        private val userRole: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ApprovalsViewModel(api, userRole) as T
        }
    }
}
