package com.pharmadcr.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.MpoCallItemDto
import com.pharmadcr.app.ui.manager.ApprovalsViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val calls: List<MpoCallItemDto> = emptyList(),
    val pendingApprovalsCount: Int = 0,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val api: PharmaDcrApi,
    private val userRole: String = ""
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val isAdmin: Boolean
        get() = userRole.trim().equals("ADMIN", ignoreCase = true)

    private val isApprover: Boolean
        get() = ApprovalsViewModel.isApproverRole(userRole)

    init {
        refreshAll()
    }

    fun loadTodayCalls() {
        // Role-based Home data loading: ADMIN skips Today's Calls, MPO skips pending approvals, and MANAGER loads both.
        if (isAdmin) {
            refreshPendingApprovalsCount()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val callsDeferred = async { api.getMpoCalls(todayOnly = true) }
                val pendingDeferred = if (isApprover) {
                    async { runCatching { api.getPendingDoctorRequests() }.getOrNull() }
                } else {
                    null
                }

                val response = callsDeferred.await()
                val pendingCount = pendingDeferred?.await()
                    ?.takeIf { it.isSuccessful }
                    ?.body()
                    ?.let { ApprovalsViewModel.extractPendingItems(it).size }

                val body = response.body()
                if (response.isSuccessful && body != null) {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            calls = body.effectiveVisits,
                            pendingApprovalsCount = pendingCount ?: state.pendingApprovalsCount
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            pendingApprovalsCount = pendingCount ?: state.pendingApprovalsCount,
                            errorMessage = body?.message ?: "Failed to load today's calls (${response.code()})."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Unable to load today's calls."
                    )
                }
            }
        }
    }

    fun refreshPendingApprovalsCount() {
        if (!isApprover) return
        viewModelScope.launch {
            val response = runCatching { api.getPendingDoctorRequests() }.getOrNull()
            val body = response?.takeIf { it.isSuccessful }?.body() ?: return@launch
            val count = ApprovalsViewModel.extractPendingItems(body).size
            _uiState.update { it.copy(pendingApprovalsCount = count) }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                if (isAdmin) {
                    val refDeferred = async { runCatching { api.getMasterReference() }.getOrNull() }
                    val pendingDeferred = async { api.getPendingDoctorRequests() }

                    refDeferred.await()
                    val pendingResponse = pendingDeferred.await()
                    val pendingBody = pendingResponse.body()
                    if (pendingResponse.isSuccessful && pendingBody != null) {
                        val count = ApprovalsViewModel.extractPendingItems(pendingBody).size
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                calls = emptyList(),
                                pendingApprovalsCount = count
                            )
                        }
                    } else {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                calls = emptyList(),
                                errorMessage = pendingBody?.message
                                    ?: "Failed to load pending approvals (${pendingResponse.code()})."
                            )
                        }
                    }
                    return@launch
                }

                val callsDeferred = async { api.getMpoCalls(todayOnly = true) }
                val refDeferred = async { runCatching { api.getMasterReference() }.getOrNull() }
                val pendingDeferred = if (isApprover) {
                    async { runCatching { api.getPendingDoctorRequests() }.getOrNull() }
                } else {
                    null
                }

                val callsResponse = callsDeferred.await()
                refDeferred.await()
                val pendingCount = pendingDeferred?.await()
                    ?.takeIf { it.isSuccessful }
                    ?.body()
                    ?.let { ApprovalsViewModel.extractPendingItems(it).size }

                val body = callsResponse.body()
                if (callsResponse.isSuccessful && body != null) {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            calls = body.effectiveVisits,
                            pendingApprovalsCount = pendingCount ?: state.pendingApprovalsCount
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            pendingApprovalsCount = pendingCount ?: state.pendingApprovalsCount,
                            errorMessage = body?.message ?: "Failed to refresh calls (${callsResponse.code()})."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Network error while refreshing."
                    )
                }
            }
        }
    }

    class Factory(
        private val api: PharmaDcrApi,
        private val userRole: String = ""
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(api, userRole) as T
        }
    }
}
