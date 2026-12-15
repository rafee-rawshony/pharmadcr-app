package com.pharmadcr.app.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pharmadcr.app.data.local.db.MasterDataDao
import com.pharmadcr.app.data.local.db.PendingSyncDao
import com.pharmadcr.app.data.local.db.PendingVisitEntity
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.VisitGiftItemDto
import com.pharmadcr.app.data.remote.dto.VisitPayloadDto
import com.pharmadcr.app.data.remote.dto.VisitProductItemDto
import com.pharmadcr.app.data.remote.dto.VisitSyncRequest
import com.pharmadcr.app.data.sync.AutoSyncScheduler
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

// Saves doctor calls locally first, then uploads immediately or silently when online
class VisitRepository(
    private val api: PharmaDcrApi,
    private val masterDataDao: MasterDataDao,
    private val pendingSyncDao: PendingSyncDao,
    private val syncRepository: SyncRepository,
    private val appContext: Context
) {
    private val gson = Gson()
    private val productListType = object : TypeToken<List<VisitProductItemDto>>() {}.type
    private val giftListType = object : TypeToken<List<VisitGiftItemDto>>() {}.type

    val allVisitsFlow: Flow<List<PendingVisitEntity>> = pendingSyncDao.observeAllVisits()

    suspend fun submitDoctorCall(
        doctorId: Int,
        doctorName: String,
        planId: Int?,
        visitShift: String,
        latitude: Double,
        longitude: Double,
        distanceMeters: Double?,
        remarks: String?,
        productItems: List<VisitProductItemDto>,
        giftItems: List<VisitGiftItemDto>
    ): Result<Unit> {
        val visitDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

        val visitEntity = PendingVisitEntity(
            clientUuid = UUID.randomUUID().toString(),
            doctorId = doctorId,
            doctorName = doctorName,
            planId = planId,
            visitDate = visitDate,
            visitShift = visitShift,
            notes = remarks?.trim()?.takeIf { it.isNotEmpty() },
            latitude = latitude,
            longitude = longitude,
            distanceMeters = distanceMeters,
            productsJson = gson.toJson(productItems),
            giftsJson = gson.toJson(giftItems),
            syncStatus = "PENDING"
        )

        // Try immediate upload to server
        val payload = VisitPayloadDto(
            visitId = visitEntity.clientUuid,
            doctorId = doctorId,
            planId = planId,
            visitDate = visitDate,
            visitShift = visitShift,
            distanceMeters = distanceMeters,
            remarks = remarks?.trim()?.takeIf { it.isNotEmpty() },
            items = productItems,
            giftItems = giftItems
        )

        val directUploadResult = try {
            val response = api.syncVisits(VisitSyncRequest(visits = listOf(payload)))
            response.isSuccessful && response.body()?.success == true
        } catch (_: Exception) {
            false
        }

        if (directUploadResult) {
            val completedEntity = visitEntity.copy(syncStatus = "SYNCED")
            pendingSyncDao.insertPendingVisit(completedEntity)
            if (planId != null) {
                masterDataDao.updateTourPlanStatus(planId, "COMPLETED")
            }
            syncRepository.syncMasterData()
        } else {
            pendingSyncDao.insertPendingVisit(visitEntity)
            if (planId != null) {
                masterDataDao.updateTourPlanStatus(planId, "COMPLETED")
            }
            AutoSyncScheduler.enqueueWhenOnline(appContext)
        }

        return Result.success(Unit)
    }

    // Uploads all unsynced visits in one batch and refreshes stocks/tour plans
    suspend fun uploadPendingVisits(): Boolean {
        val unsynced = pendingSyncDao.getUnsyncedVisits()
        if (unsynced.isEmpty()) return true

        val payloads = unsynced.map { entity ->
            val items: List<VisitProductItemDto> = runCatching {
                gson.fromJson<List<VisitProductItemDto>>(entity.productsJson, productListType)
            }.getOrDefault(emptyList())

            val gifts: List<VisitGiftItemDto> = runCatching {
                gson.fromJson<List<VisitGiftItemDto>>(entity.giftsJson, giftListType)
            }.getOrDefault(emptyList())

            VisitPayloadDto(
                visitId = entity.clientUuid,
                doctorId = entity.doctorId,
                planId = entity.planId,
                visitDate = entity.visitDate,
                visitShift = entity.visitShift,
                distanceMeters = entity.distanceMeters,
                remarks = entity.notes,
                items = items,
                giftItems = gifts
            )
        }

        return try {
            val response = api.syncVisits(VisitSyncRequest(visits = payloads))
            if (response.isSuccessful && response.body()?.success == true) {
                // Update local status instead of deleting since we don't have a delete method
                unsynced.forEach { entity ->
                    pendingSyncDao.updateVisitSyncStatus(entity.clientUuid, "SYNCED")
                }
                // Refresh master data silently so stock counts stay up to date
                syncRepository.syncMasterData()
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}
