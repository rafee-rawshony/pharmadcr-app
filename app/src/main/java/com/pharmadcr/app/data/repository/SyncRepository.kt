package com.pharmadcr.app.data.repository

import com.pharmadcr.app.data.local.db.MasterDataDao
import com.pharmadcr.app.data.local.db.PendingSyncDao
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.toEntity

// Silently keeps local Room DB updated with backend data
class SyncRepository(
    private val api: PharmaDcrApi,
    private val masterDataDao: MasterDataDao,
    private val pendingSyncDao: PendingSyncDao
) {
    val doctorsFlow = masterDataDao.observeDoctors()
    val productsFlow = masterDataDao.observeProducts()
    val sampleStocksFlow = masterDataDao.observeSampleStocks()
    val giftItemsFlow = masterDataDao.observeGiftItems()
    val tourPlansFlow = masterDataDao.observeTourPlans()
    val doctorTasksFlow = masterDataDao.observeDoctorTasks()

    // Pulls fresh data silently and updates local cache
    suspend fun syncMasterData(): Result<Unit> {
        return try {
            val response = api.getMasterData()
            val body = response.body()

            if (response.isSuccessful && body?.success == true && body.data != null) {
                val payload = body.data
                masterDataDao.replaceAllMasterData(
                    doctors = payload.doctors.orEmpty().map { it.toEntity() },
                    products = payload.products.orEmpty().map { it.toEntity() },
                    sampleStocks = payload.sampleStocks.orEmpty().map { it.toEntity() },
                    giftItems = payload.giftItems.orEmpty().map { it.toEntity() },
                    tourPlans = payload.tourPlans.orEmpty().map { it.toEntity() },
                    doctorTasks = payload.doctorTasks.orEmpty().map { it.toEntity() }
                )
                Result.success(Unit)
            } else {
                Result.failure(Exception("Sync failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
