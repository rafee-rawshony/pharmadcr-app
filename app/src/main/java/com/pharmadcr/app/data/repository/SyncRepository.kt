package com.pharmadcr.app.data.repository

import com.google.gson.Gson
import com.pharmadcr.app.data.local.SessionManager
import com.pharmadcr.app.data.local.db.MasterDataDao
import com.pharmadcr.app.data.local.db.PendingSyncDao
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.ApiErrorResponse
import com.pharmadcr.app.data.remote.dto.toEntity
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Downloads master data from backend and caches it inside Room DB
class SyncRepository(
    private val api: PharmaDcrApi,
    private val masterDataDao: MasterDataDao,
    private val pendingSyncDao: PendingSyncDao,
    private val sessionManager: SessionManager
) {
    private val gson = Gson()

    val doctorsFlow = masterDataDao.observeDoctors()
    val productsFlow = masterDataDao.observeProducts()
    val sampleStocksFlow = masterDataDao.observeSampleStocks()
    val giftItemsFlow = masterDataDao.observeGiftItems()
    val tourPlansFlow = masterDataDao.observeTourPlans()
    val doctorTasksFlow = masterDataDao.observeDoctorTasks()

    val pendingVisitCountFlow = pendingSyncDao.observeUnsyncedVisitCount()
    val pendingPrescriptionCountFlow = pendingSyncDao.observeUnsyncedPrescriptionCount()
    val pendingNewDoctorCountFlow = pendingSyncDao.observeUnsyncedNewDoctorCount()
    val lastSyncedAtFlow: Flow<String?> = sessionManager.lastSyncedAtFlow

    suspend fun syncMasterData(): Result<String> {
        return try {
            val response = api.getMasterData()
            val body = response.body()

            if (response.isSuccessful && body?.success == true && body.data != null) {
                val payload = body.data

                // Replace all cached tables atomically inside a single transaction
                masterDataDao.replaceAllMasterData(
                    doctors = payload.doctors.orEmpty().map { it.toEntity() },
                    products = payload.products.orEmpty().map { it.toEntity() },
                    sampleStocks = payload.sampleStocks.orEmpty().map { it.toEntity() },
                    giftItems = payload.giftItems.orEmpty().map { it.toEntity() },
                    tourPlans = payload.tourPlans.orEmpty().map { it.toEntity() },
                    doctorTasks = payload.doctorTasks.orEmpty().map { it.toEntity() }
                )

                val syncTime = formatLocalTime()
                sessionManager.saveLastSyncedAt(syncTime)
                Result.success("Synced at $syncTime")
            } else {
                val message = body?.message
                    ?: parseError(response.errorBody()?.string(), "Failed to sync master data")
                Result.failure(Exception(message))
            }
        } catch (_: IOException) {
            Result.failure(Exception("Offline mode: showing last saved local data"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Master data sync failed"))
        }
    }

    private fun formatLocalTime(): String {
        val formatter = DateTimeFormatter.ofPattern("dd MMM, hh:mm a")
        return LocalDateTime.now().format(formatter)
    }

    private fun parseError(errorBody: String?, fallback: String): String {
        if (errorBody.isNullOrBlank()) return fallback
        return try {
            gson.fromJson(errorBody, ApiErrorResponse::class.java)
                ?.message
                ?.takeIf { it.isNotBlank() }
                ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }
}
