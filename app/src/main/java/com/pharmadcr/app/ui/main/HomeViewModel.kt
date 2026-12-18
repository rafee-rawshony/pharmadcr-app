package com.pharmadcr.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.MpoCallItemDto
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val calls: List<MpoCallItemDto> = emptyList(),
    val errorMessage: String? = null
)

class HomeViewModel(
    private val api: PharmaDcrApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadTodayCalls()
    }

    fun loadTodayCalls() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = api.getMpoCalls(todayOnly = true)
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            calls = body.effectiveVisits
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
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

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val callsDeferred = async { api.getMpoCalls(todayOnly = true) }
                val refDeferred = async { runCatching { api.getMasterReference() }.getOrNull() }

                val callsResponse = callsDeferred.await()
                refDeferred.await()

                val body = callsResponse.body()
                if (callsResponse.isSuccessful && body != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            calls = body.effectiveVisits
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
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

    class Factory(private val api: PharmaDcrApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(api) as T
        }
    }
}
