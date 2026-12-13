package com.pharmadcr.app.ui.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.repository.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Summary of offline Room DB records for the dashboard
data class OfflineSummary(
    val doctorCount: Int = 0,
    val productCount: Int = 0,
    val sampleStockCount: Int = 0,
    val giftItemCount: Int = 0,
    val tourPlanCount: Int = 0,
    val taskCount: Int = 0,
    val pendingUploadCount: Int = 0,
    val lastSyncedAt: String? = null
)

data class SyncUiState(
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class SyncViewModel(
    private val syncRepository: SyncRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SyncUiState())
    val uiState: StateFlow<SyncUiState> = _uiState.asStateFlow()

    // Group master counts first to stay type-safe with Flow combine
    private val masterCountsFlow = combine(
        syncRepository.doctorsFlow,
        syncRepository.productsFlow,
        syncRepository.sampleStocksFlow,
        syncRepository.giftItemsFlow,
        syncRepository.tourPlansFlow
    ) { doctors, products, samples, gifts, tourPlans ->
        listOf(doctors.size, products.size, samples.size, gifts.size, tourPlans.size)
    }

    private val queueCountsFlow = combine(
        syncRepository.doctorTasksFlow,
        syncRepository.pendingVisitCountFlow,
        syncRepository.pendingPrescriptionCountFlow,
        syncRepository.pendingNewDoctorCountFlow
    ) { tasks, visits, prescriptions, newDoctors ->
        Pair(tasks.size, visits + prescriptions + newDoctors)
    }

    val offlineSummary: StateFlow<OfflineSummary> = combine(
        masterCountsFlow,
        queueCountsFlow,
        syncRepository.lastSyncedAtFlow
    ) { masterCounts, (taskCount, pendingCount), lastSyncedAt ->
        OfflineSummary(
            doctorCount = masterCounts[0],
            productCount = masterCounts[1],
            sampleStockCount = masterCounts[2],
            giftItemCount = masterCounts[3],
            tourPlanCount = masterCounts[4],
            taskCount = taskCount,
            pendingUploadCount = pendingCount,
            lastSyncedAt = lastSyncedAt
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OfflineSummary()
    )

    fun syncMasterData() {
        if (_uiState.value.isSyncing) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, errorMessage = null, statusMessage = null) }
            val result = syncRepository.syncMasterData()
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isSyncing = false,
                        statusMessage = result.getOrNull(),
                        errorMessage = null
                    )
                } else {
                    it.copy(
                        isSyncing = false,
                        errorMessage = result.exceptionOrNull()?.message
                    )
                }
            }
        }
    }

    class Factory(private val syncRepository: SyncRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SyncViewModel(syncRepository) as T
        }
    }
}
