package com.pharmadcr.app.ui.sync

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.local.db.TourPlanEntity
import com.pharmadcr.app.data.repository.SyncRepository
import com.pharmadcr.app.data.sync.AutoSyncScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Clean business overview counts for the home dashboard
data class DashboardSummary(
    val doctorCount: Int = 0,
    val productCount: Int = 0,
    val sampleStockCount: Int = 0,
    val giftItemCount: Int = 0,
    val tourPlanCount: Int = 0,
    val taskCount: Int = 0
)

class SyncViewModel(
    private val syncRepository: SyncRepository,
    private val appContext: Context
) : ViewModel() {

    private val primaryCountsFlow = combine(
        syncRepository.doctorsFlow,
        syncRepository.productsFlow,
        syncRepository.sampleStocksFlow,
        syncRepository.giftItemsFlow,
        syncRepository.tourPlansFlow
    ) { doctors, products, samples, gifts, tourPlans ->
        listOf(doctors.size, products.size, samples.size, gifts.size, tourPlans.size)
    }

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        primaryCountsFlow,
        syncRepository.doctorTasksFlow
    ) { counts, tasks ->
        DashboardSummary(
            doctorCount = counts[0],
            productCount = counts[1],
            sampleStockCount = counts[2],
            giftItemCount = counts[3],
            tourPlanCount = counts[4],
            taskCount = tasks.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardSummary()
    )

    // Exposes today's tour plan list for the Home tab
    val tourPlans: StateFlow<List<TourPlanEntity>> = syncRepository.tourPlansFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // Silently fetches latest data; schedules automatic retry if offline
    fun refreshSilently() {
        viewModelScope.launch {
            val result = syncRepository.syncMasterData()
            if (result.isFailure) {
                AutoSyncScheduler.enqueueWhenOnline(appContext)
            }
        }
    }

    class Factory(
        private val syncRepository: SyncRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SyncViewModel(syncRepository, appContext.applicationContext) as T
        }
    }
}
