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
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

// Saves prescription captures locally first, then uploads image + record silently
class PrescriptionRepository(
    private val api: PharmaDcrApi,
    private val pendingSyncDao: PendingSyncDao,
    private val doctorRepository: DoctorRepository,
    private val appContext: Context
) {
    private val gson = Gson()
    private val productListType = object : TypeToken<List<PrescriptionProductItemDto>>() {}.type

    val allPrescriptionsFlow: Flow<List<PendingPrescriptionEntity>> =
        pendingSyncDao.observeAllPrescriptions()

    suspend fun submitPrescription(
        doctorId: Int,
        doctorName: String,
        photoPath: String,
        productIds: List<Int>,
        notes: String?,
        latitude: Double?,
        longitude: Double?
    ): Result<String> {
        val captureDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val items = productIds.distinct().map { PrescriptionProductItemDto(productId = it) }

        val entity = PendingPrescriptionEntity(
            clientUuid = UUID.randomUUID().toString(),
            doctorId = doctorId,
            doctorName = doctorName,
            captureDate = captureDate,
            photoPath = photoPath,
            productsJson = gson.toJson(items),
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            latitude = latitude,
            longitude = longitude,
            syncStatus = "PENDING"
        )

        pendingSyncDao.insertPendingPrescription(entity)

        val synced = uploadPendingPrescriptions()
        if (!synced) {
            AutoSyncScheduler.enqueueWhenOnline(appContext)
        }

        return Result.success("Prescription saved for $doctorName")
    }

    // Uploads prescription photo to Cloudinary first, then syncs prescription metadata
    suspend fun uploadPendingPrescriptions(): Boolean {
        val unsynced = pendingSyncDao.getUnsyncedPrescriptions()
        if (unsynced.isEmpty()) return true

        val readyPayloads = mutableListOf<Pair<PendingPrescriptionEntity, PrescriptionPayloadDto>>()
        var hasRetryableFailure = false

        for (entity in unsynced) {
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
                    runCatching { File(entity.photoPath).delete() }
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
