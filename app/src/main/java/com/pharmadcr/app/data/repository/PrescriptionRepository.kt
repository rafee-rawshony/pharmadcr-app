package com.pharmadcr.app.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pharmadcr.app.data.local.db.PendingPrescriptionEntity
import com.pharmadcr.app.data.local.db.PendingSyncDao
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.PrescriptionPayloadDto
import com.pharmadcr.app.data.remote.dto.PrescriptionProductItemDto
import com.pharmadcr.app.data.remote.dto.PrescriptionSyncRequest
import com.pharmadcr.app.data.sync.AutoSyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

// Manages quick draft photo captures and silent online/offline prescription uploads
class PrescriptionRepository(
    private val api: PharmaDcrApi,
    private val pendingSyncDao: PendingSyncDao,
    private val doctorRepository: DoctorRepository,
    private val appContext: Context
) {
    private val gson = Gson()
    private val productListType = object : TypeToken<List<PrescriptionProductItemDto>>() {}.type

    val draftPrescriptionsFlow: Flow<List<PendingPrescriptionEntity>> =
        pendingSyncDao.observeDraftPrescriptions()

    val calledDoctorIdsTodayFlow: Flow<Set<Int>> = pendingSyncDao.observeAllVisits()
        .map { visits ->
            val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            visits.filter { it.visitDate == today }.map { it.doctorId }.toSet()
        }

    val submittedPrescriptionsFlow: Flow<List<PendingPrescriptionEntity>> =
        pendingSyncDao.observeSubmittedPrescriptions()

    // Saves a newly captured prescription photo immediately as a local DRAFT
    suspend fun saveDraftPrescription(
        doctorId: Int?,
        doctorName: String?,
        photoPath: String,
        latitude: Double?,
        longitude: Double?
    ) {
        val captureDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val draft = PendingPrescriptionEntity(
            clientUuid = UUID.randomUUID().toString(),
            doctorId = doctorId ?: 0,
            doctorName = doctorName?.trim().orEmpty(),
            captureDate = captureDate,
            photoPath = photoPath,
            latitude = latitude,
            longitude = longitude,
            syncStatus = "DRAFT"
        )
        pendingSyncDao.insertPendingPrescription(draft)
    }

    // Finalizes a DRAFT prescription with doctor + tagged medicines and triggers sync
    suspend fun submitDraftPrescription(
        clientUuid: String,
        doctorId: Int,
        doctorName: String,
        productIds: List<Int>,
        notes: String?
    ): Result<String> {
        val items = productIds.distinct().map { PrescriptionProductItemDto(productId = it) }
        val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }

        pendingSyncDao.updatePrescriptionDraftDetails(
            uuid = clientUuid,
            doctorId = doctorId,
            doctorName = doctorName,
            productsJson = gson.toJson(items),
            notes = cleanNotes,
            syncStatus = "PENDING"
        )

        val synced = uploadPendingPrescriptions()
        if (!synced) {
            AutoSyncScheduler.enqueueWhenOnline(appContext)
        }

        return Result.success("Prescription submitted for $doctorName")
    }

    suspend fun deleteDraftPrescription(entity: PendingPrescriptionEntity) {
        runCatching { File(entity.photoPath).delete() }
        pendingSyncDao.deletePendingPrescription(entity.clientUuid)
    }

    // Uploads PENDING prescription photos to Cloudinary first, then syncs metadata
    suspend fun uploadPendingPrescriptions(): Boolean {
        val unsynced = pendingSyncDao.getUnsyncedPrescriptions()
        if (unsynced.isEmpty()) return true

        val readyPayloads = mutableListOf<Pair<PendingPrescriptionEntity, PrescriptionPayloadDto>>()
        var hasRetryableFailure = false

        for (entity in unsynced) {
            if (entity.doctorId <= 0) {
                pendingSyncDao.updatePrescriptionSyncStatus(entity.clientUuid, "FAILED")
                continue
            }

            val imageUrl = entity.uploadedImageUrl ?: when (
                val upload = doctorRepository.uploadImageFile(entity.photoPath, "prescription")
            ) {
                is DoctorRepository.ImageUploadResult.Success -> {
                    pendingSyncDao.updatePrescriptionUploadedUrl(entity.clientUuid, upload.imageUrl)
                    upload.imageUrl
                }
                is DoctorRepository.ImageUploadResult.ValidationError -> {
                    pendingSyncDao.updatePrescriptionSyncStatus(entity.clientUuid, "FAILED")
                    null
                }
                DoctorRepository.ImageUploadResult.RetryOffline -> {
                    hasRetryableFailure = true
                    null
                }
            }

            if (imageUrl != null) {
                val items: List<PrescriptionProductItemDto> = runCatching {
                    gson.fromJson<List<PrescriptionProductItemDto>>(entity.productsJson, productListType)
                }.getOrDefault(emptyList())

                readyPayloads += entity to PrescriptionPayloadDto(
                    prescriptionId = entity.clientUuid,
                    doctorId = entity.doctorId,
                    captureDate = entity.captureDate,
                    imageUrl = imageUrl,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    remarks = entity.notes,
                    items = items
                )
            }
        }

        if (readyPayloads.isEmpty()) {
            return !hasRetryableFailure
        }

        return try {
            val response = api.syncPrescriptions(
                PrescriptionSyncRequest(prescriptions = readyPayloads.map { it.second })
            )
            if (response.isSuccessful && response.body()?.success == true) {
                readyPayloads.forEach { (entity, _) ->
                    pendingSyncDao.updatePrescriptionSyncStatus(entity.clientUuid, "SYNCED")
                }
                !hasRetryableFailure
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}
