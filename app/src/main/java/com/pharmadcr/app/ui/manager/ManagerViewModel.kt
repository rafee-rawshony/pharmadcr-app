package com.pharmadcr.app.ui.manager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.ActivityLogItemDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LogsUiState(
    val isLoading: Boolean = false,
    val platformFilter: String = "ALL", // "ALL", "APP", "WEB"
    val searchQuery: String = "",
    val totalCount: Int = 0,
    val logs: List<ActivityLogItemDto> = emptyList(),
    val errorMessage: String? = null
)

class ManagerViewModel(
    private val api: PharmaDcrApi
) : ViewModel() {

    private val _logsState = MutableStateFlow(LogsUiState())
    val logsState: StateFlow<LogsUiState> = _logsState.asStateFlow()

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

    class Factory(
        private val api: PharmaDcrApi
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ManagerViewModel(api = api) as T
        }
    }
}
