package com.pharmadcr.app.ui.manager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.ActiveTourPlanAssignmentDto
import com.pharmadcr.app.data.remote.dto.ActivityLogItemDto
import com.pharmadcr.app.data.remote.dto.AssignTourPlanRequest
import com.pharmadcr.app.data.remote.dto.DoctorApprovalRequest
import com.pharmadcr.app.data.remote.dto.ManagerSummaryDto
import com.pharmadcr.app.data.remote.dto.MpoActivityDto
import com.pharmadcr.app.data.remote.dto.MpoChamberItemDto
import com.pharmadcr.app.data.remote.dto.MpoChamberSummaryDto
import com.pharmadcr.app.data.remote.dto.PendingDoctorRequestDto
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class MpoChambersUiState(
    val mpo: MpoActivityDto? = null,
    val isLoading: Boolean = false,
    val summary: MpoChamberSummaryDto = MpoChamberSummaryDto(),
    val visitedChambers: List<MpoChamberItemDto> = emptyList(),
    val notVisitedChambers: List<MpoChamberItemDto> = emptyList(),
    val errorMessage: String? = null
)

data class LogsUiState(
    val isLoading: Boolean = false,
    val platformFilter: String = "ALL", // "ALL", "APP", "WEB"
    val searchQuery: String = "",
    val totalCount: Int = 0,
    val logs: List<ActivityLogItemDto> = emptyList(),
    val errorMessage: String? = null
)

data class ManagerUiState(
    val isLoading: Boolean = false,
    val summary: ManagerSummaryDto = ManagerSummaryDto(),
    val teamActivity: List<MpoActivityDto> = emptyList(),
    val pendingDoctors: List<PendingDoctorRequestDto> = emptyList(),
    val activeAssignments: List<ActiveTourPlanAssignmentDto> = emptyList(),
    val isActionSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class ManagerViewModel(
    private val api: PharmaDcrApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManagerUiState())
    val uiState: StateFlow<ManagerUiState> = _uiState.asStateFlow()

    private val _mpoChambersState = MutableStateFlow(MpoChambersUiState())
    val mpoChambersState: StateFlow<MpoChambersUiState> = _mpoChambersState.asStateFlow()

    private val _logsState = MutableStateFlow(LogsUiState())
    val logsState: StateFlow<LogsUiState> = _logsState.asStateFlow()

    private val _approvalCount = MutableStateFlow(0)
    val approvalCount: StateFlow<Int> = _approvalCount.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val dashboardDeferred = async { runCatching { api.getManagerDashboard() } }
            val pendingDeferred = async { runCatching { api.getPendingDoctorRequests() } }

            val dashboardResult = dashboardDeferred.await()
            val pendingResult = pendingDeferred.await()

            val dashboardResp = dashboardResult.getOrNull()
            val pendingResp = pendingResult.getOrNull()

            val dashData = if (dashboardResp?.isSuccessful == true && dashboardResp.body()?.success == true) {
                dashboardResp.body()?.data
            } else {
                null
            }

            val pendingList = when {
                pendingResp?.isSuccessful == true && pendingResp.body()?.success == true -> {
                    val body = pendingResp.body()!!
                    body.data ?: body.doctors
                }
                dashData != null -> dashData.pendingDoctors
                else -> emptyList()
            }

            val computedSummary = (dashData?.summary ?: ManagerSummaryDto()).let { s ->
                if (s.pendingDoctors == 0 && pendingList.isNotEmpty()) {
                    s.copy(pendingDoctors = pendingList.size)
                } else {
                    s
                }
            }

            val failedUrl = dashboardResp?.raw()?.request?.url?.toString()
                ?: pendingResp?.raw()?.request?.url?.toString()
                ?: "/api/v1/manager/dashboard"

            val error = when {
                dashData != null || (pendingResp?.isSuccessful == true) -> null
                dashboardResp?.code() == 404 || pendingResp?.code() == 404 ->
                    "Endpoint not found (404) at: $failedUrl"
                dashboardResult.exceptionOrNull() != null ->
                    "Offline or server unreachable. Tap Refresh when online."
                else ->
                    "Could not load manager summary (HTTP ${dashboardResp?.code() ?: pendingResp?.code() ?: "Error"})."
            }

            _uiState.update { current ->
                val serverPlans = dashData?.activeCallPlans?.takeIf { it.isNotEmpty() }
                    ?: dashData?.activeTourPlans.orEmpty()
                val resolvedAssignments = if (serverPlans.isNotEmpty()) {
                    serverPlans
                } else {
                    current.activeAssignments
                }

                current.copy(
                    isLoading = false,
                    summary = computedSummary,
                    teamActivity = dashData?.teamActivity ?: current.teamActivity,
                    pendingDoctors = pendingList,
                    activeAssignments = resolvedAssignments,
                    errorMessage = error
                )
            }
        }
    }

    fun openMpoChamberProgress(mpo: MpoActivityDto) {
        _mpoChambersState.value = MpoChambersUiState(
            mpo = mpo,
            isLoading = true,
            summary = MpoChamberSummaryDto(
                totalAssigned = mpo.effectiveAssignedCalls,
                visitedCount = mpo.effectiveCompletedCalls,
                notVisitedCount = mpo.effectivePendingCalls
            )
        )

        viewModelScope.launch {
            try {
                val response = api.getMpoChamberProgress(mpo.mpoId)
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    _mpoChambersState.update {
                        it.copy(
                            isLoading = false,
                            summary = body.summary,
                            visitedChambers = body.visitedChambers,
                            notVisitedChambers = body.notVisitedChambers,
                            errorMessage = null
                        )
                    }
                } else {
                    _mpoChambersState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = body?.message ?: "Could not load chamber progress (${response.code()})"
                        )
                    }
                }
            } catch (e: Exception) {
                _mpoChambersState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Network error while loading chamber progress"
                    )
                }
            }
        }
    }

    fun closeMpoChamberProgress() {
        _mpoChambersState.value = MpoChambersUiState()
    }

    fun loadActivityLogs() {
        val current = _logsState.value
        val platformParam = if (current.platformFilter == "ALL") null else current.platformFilter
        val searchParam = current.searchQuery.trim().ifEmpty { null }

        viewModelScope.launch {
            _logsState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = api.getActivityLogs(
                    sourcePlatform = platformParam,
                    search = searchParam,
                    page = 1,
                    limit = 50
                )
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    _logsState.update {
                        it.copy(
                            isLoading = false,
                            totalCount = body.total,
                            logs = body.logs,
                            errorMessage = null
                        )
                    }
                } else {
                    _logsState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = body?.message ?: "Could not load activity logs (${response.code()})"
                        )
                    }
                }
            } catch (e: Exception) {
                _logsState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Network error while loading logs"
                    )
                }
            }
        }
    }

    fun onLogPlatformFilterChange(filter: String) {
        _logsState.update { it.copy(platformFilter = filter) }
        loadActivityLogs()
    }

    fun onLogSearchQueryChange(query: String) {
        _logsState.update { it.copy(searchQuery = query) }
    }

    fun approveDoctor(
        doctor: PendingDoctorRequestDto,
        onResult: (String) -> Unit
    ) {
        submitDoctorVerification(
            doctor = doctor,
            action = "APPROVED",
            rejectionReason = null,
            onResult = onResult
        )
    }

    fun rejectDoctor(
        doctor: PendingDoctorRequestDto,
        reason: String,
        onResult: (String) -> Unit
    ) {
        submitDoctorVerification(
            doctor = doctor,
            action = "REJECTED",
            rejectionReason = reason.trim().ifEmpty { "Rejected by manager" },
            onResult = onResult
        )
    }

    fun assignTourPlan(
        mpoId: Int,
        mpoName: String,
        doctorIds: List<Int>,
        onSuccess: (String) -> Unit
    ) {
        if (doctorIds.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please select at least one doctor chamber.") }
            return
        }

        val existingMap = _uiState.value.activeAssignments
            .filter { !it.status.equals("COMPLETED", ignoreCase = true) && !it.status.equals("VISITED", ignoreCase = true) }
            .associateBy { it.doctorId }

        val conflictingId = doctorIds.firstOrNull { existingMap.containsKey(it) }
        if (conflictingId != null) {
            val assignedTo = existingMap[conflictingId]?.mpoName ?: "another MPO"
            _uiState.update {
                it.copy(errorMessage = "One or more selected doctor chambers are already assigned in an active call plan.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionSubmitting = true, errorMessage = null) }

            try {
                val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                val response = api.assignTourPlan(
                    AssignTourPlanRequest(
                        mpoId = mpoId,
                        plannedDate = today,
                        doctorIds = doctorIds
                    )
                )

                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    val newlyAssignedIds = body.assignedDoctorIds ?: doctorIds
                    val skippedCount = body.skippedAlreadyAssignedIds?.size ?: 0

                    _uiState.update { current ->
                        val addedRecords = newlyAssignedIds.map { docId ->
                            ActiveTourPlanAssignmentDto(
                                doctorId = docId,
                                mpoId = mpoId,
                                mpoName = mpoName,
                                status = "PENDING"
                            )
                        }
                        val merged = (current.activeAssignments + addedRecords)
                            .associateBy { it.doctorId }
                            .values
                            .toList()

                        current.copy(
                            isActionSubmitting = false,
                            activeAssignments = merged
                        )
                    }

                    loadDashboard()

                    val msg = if (skippedCount > 0) {
                        "Assigned ${newlyAssignedIds.size} doctor chamber(s) to $mpoName ($skippedCount already assigned skipped)."
                    } else {
                        "Call plan (${newlyAssignedIds.size} doctor chamber(s)) assigned to $mpoName."
                    }
                    onSuccess(msg)
                } else {
                    _uiState.update {
                        it.copy(
                            isActionSubmitting = false,
                            errorMessage = body?.message ?: "Could not assign call plan (${response.code()})"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isActionSubmitting = false,
                        errorMessage = e.message ?: "Network error while assigning call plan"
                    )
                }
            }
        }
    }

    private fun submitDoctorVerification(
        doctor: PendingDoctorRequestDto,
        action: String,
        rejectionReason: String?,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionSubmitting = true, errorMessage = null) }

            try {
                val response = api.verifyDoctorRequest(
                    DoctorApprovalRequest(
                        doctorId = doctor.doctorId,
                        action = action,
                        status = action,
                        rejectionReason = rejectionReason
                    )
                )

                if (response.isSuccessful && response.body()?.success == true) {
                    _uiState.update { state ->
                        val remaining = state.pendingDoctors.filterNot { it.doctorId == doctor.doctorId }
                        state.copy(
                            isActionSubmitting = false,
                            pendingDoctors = remaining,
                            summary = state.summary.copy(pendingDoctors = remaining.size)
                        )
                    }
                    if (action == "APPROVED") {
                        _approvalCount.update { it + 1 }
                    }
                    val label = if (action == "APPROVED") "approved" else "rejected"
                    onResult("${doctor.fullName} $label successfully.")
                } else {
                    _uiState.update {
                        it.copy(
                            isActionSubmitting = false,
                            errorMessage = response.body()?.message ?: "Action failed (${response.code()})"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isActionSubmitting = false,
                        errorMessage = e.message ?: "Network error while updating doctor status"
                    )
                }
            }
        }
    }

    class Factory(
        private val api: PharmaDcrApi
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ManagerViewModel(api = api) as T
        }
    }
}
