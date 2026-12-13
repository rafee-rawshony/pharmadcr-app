package com.pharmadcr.app.data.repository

import android.content.Context
import com.google.gson.Gson
import com.pharmadcr.app.data.local.db.MasterDataDao
import com.pharmadcr.app.data.local.db.PendingNewDoctorEntity
import com.pharmadcr.app.data.local.db.PendingSyncDao
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.ApiErrorResponse
import com.pharmadcr.app.data.remote.dto.CreateDoctorRequest
import com.pharmadcr.app.data.sync.AutoSyncScheduler
import com.pharmadcr.app.util.ImageCompressor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.UUID

// Handles nameplate upload + new doctor submission (immediate online or silent offline sync)
class DoctorRepository(
    private val api: PharmaDcrApi,
    private val masterDataDao: MasterDataDao,
    private val pendingSyncDao: PendingSyncDao,
    private val syncRepository: SyncRepository,
    private val appContext: Context
) {
    private val gson = Gson()

    suspend fun submitNewDoctor(
        taskId: Int?,
        bmdcRegNo: String,
        title: String,
        fullName: String,
        degree: String,
        specialty: String,
        doctorType: String,
        dob: String?,
        anniversaryDate: String?,
        mobile: String?,
        assistantName: String?,
        assistantMobile: String?,
        hospitalName: String?,
        chamberAddress: String,
        chamberLat: Double,
        chamberLng: Double,
        visitingDaysHours: String?,
        nameplatePhotoPath: String
    ): Result<String> {
        val entity = PendingNewDoctorEntity(
            clientUuid = UUID.randomUUID().toString(),
            taskId = taskId,
            bmdcRegNo = bmdcRegNo.trim(),
            title = title.trim(),
            fullName = fullName.trim(),
            degree = degree.trim(),
            specialty = specialty.trim(),
            doctorType = doctorType.ifBlank { "NON_CORE" },
            dob = dob?.trim()?.takeIf { it.isNotEmpty() },
            anniversaryDate = anniversaryDate?.trim()?.takeIf { it.isNotEmpty() },
            mobile = mobile?.trim()?.takeIf { it.isNotEmpty() },
            assistantName = assistantName?.trim()?.takeIf { it.isNotEmpty() },
            assistantMobile = assistantMobile?.trim()?.takeIf { it.isNotEmpty() },
            hospitalName = hospitalName?.trim()?.takeIf { it.isNotEmpty() },
            chamberAddress = chamberAddress.trim(),
            chamberLat = chamberLat,
            chamberLng = chamberLng,
            visitingDaysHours = visitingDaysHours?.trim()?.takeIf { it.isNotEmpty() },
            nameplatePhotoPath = nameplatePhotoPath,
            syncStatus = "PENDING"
        )

        // Save locally first so no field capture is lost
        pendingSyncDao.insertPendingNewDoctor(entity)

        return when (val outcome = uploadSingleDoctor(entity)) {
            is UploadOutcome.Success -> {
                if (taskId != null) {
                    masterDataDao.updateDoctorTaskStatus(taskId, "COMPLETED")
                }
                syncRepository.syncMasterData()
                Result.success(outcome.message)
            }

            is UploadOutcome.ValidationError -> {
                // Remove invalid draft (e.g. duplicate BMDC) and show server message immediately
                pendingSyncDao.deletePendingNewDoctor(entity.clientUuid)
                Result.failure(Exception(outcome.message))
            }

            UploadOutcome.RetryOffline -> {
                // Keep queued locally and schedule silent background upload once online
                if (taskId != null) {
                    masterDataDao.updateDoctorTaskStatus(taskId, "COMPLETED")
                }
                AutoSyncScheduler.enqueueWhenOnline(appContext)
                Result.success("New doctor request submitted for approval")
            }
        }
    }

    // Called silently by AutoSyncWorker when internet reconnects
    suspend fun uploadPendingNewDoctors(): Boolean {
        val unsynced = pendingSyncDao.getUnsyncedNewDoctors()
        if (unsynced.isEmpty()) return true

        var allDone = true
        for (entity in unsynced) {
            when (uploadSingleDoctor(entity)) {
                is UploadOutcome.Success -> Unit
                is UploadOutcome.ValidationError -> {
                    // Mark failed so background worker does not retry an invalid request forever
                    pendingSyncDao.updateNewDoctorSyncStatus(entity.clientUuid, "FAILED")
                }
                UploadOutcome.RetryOffline -> {
                    allDone = false
                }
            }
        }
        return allDone
    }

    // Reusable image upload helper for nameplate, gift, and prescription photos
    suspend fun uploadImageFile(photoPath: String, type: String): ImageUploadResult {
        val originalFile = File(photoPath)
        if (!originalFile.exists()) {
            return ImageUploadResult.ValidationError("Captured photo file not found")
        }

        val fileToUpload = ImageCompressor.compressForUpload(appContext, photoPath)
        val shouldDeleteTemp = fileToUpload.absolutePath != originalFile.absolutePath

        return try {
            val imageBody = fileToUpload.asRequestBody("image/jpeg".toMediaType())
            val imagePart = MultipartBody.Part.createFormData("image", fileToUpload.name, imageBody)
            val typeBody = type.toRequestBody("text/plain".toMediaType())

            val response = api.uploadImage(image = imagePart, type = typeBody)
            val body = response.body()

            if (response.isSuccessful && body?.success == true && !body.imageUrl.isNullOrBlank()) {
                ImageUploadResult.Success(body.imageUrl)
            } else if (response.code() in 400..499) {
                val msg = body?.message ?: parseError(response.errorBody()?.string(), "Image upload rejected")
                ImageUploadResult.ValidationError(msg)
            } else {
                ImageUploadResult.RetryOffline
            }
        } catch (_: IOException) {
            ImageUploadResult.RetryOffline
        } catch (_: Exception) {
            ImageUploadResult.RetryOffline
        } finally {
            if (shouldDeleteTemp && fileToUpload.exists()) {
                fileToUpload.delete()
            }
        }
    }

    private suspend fun uploadSingleDoctor(entity: PendingNewDoctorEntity): UploadOutcome {
        // Step 1: Upload nameplate photo once if not already uploaded
        val imageUrl = entity.uploadedImageUrl ?: when (
            val uploadResult = uploadImageFile(entity.nameplatePhotoPath, "nameplate")
        ) {
            is ImageUploadResult.Success -> {
                pendingSyncDao.updateNewDoctorUploadedUrl(entity.clientUuid, uploadResult.imageUrl)
                uploadResult.imageUrl
            }
            is ImageUploadResult.ValidationError -> {
                return UploadOutcome.ValidationError(uploadResult.message)
            }
            ImageUploadResult.RetryOffline -> {
                return UploadOutcome.RetryOffline
            }
        }

        // Step 2: Submit new doctor details with Cloudinary image_url
        val request = CreateDoctorRequest(
            taskId = entity.taskId,
            bmdcRegNo = entity.bmdcRegNo,
            title = entity.title,
            fullName = entity.fullName,
            degree = entity.degree,
            specialty = entity.specialty,
            doctorType = entity.doctorType,
            dob = entity.dob,
            anniversaryDate = entity.anniversaryDate,
            mobile = entity.mobile,
            assistantName = entity.assistantName,
            assistantMobile = entity.assistantMobile,
            hospitalName = entity.hospitalName,
            chamberAddress = entity.chamberAddress,
            chamberLat = entity.chamberLat,
            chamberLng = entity.chamberLng,
            visitingDaysHours = entity.visitingDaysHours,
            nameplateImageUrl = imageUrl
        )

        return try {
            val response = api.createDoctor(request)
            val body = response.body()

            if (response.isSuccessful && body?.success == true) {
                pendingSyncDao.updateNewDoctorSyncStatus(entity.clientUuid, "SYNCED")
                // Delete local nameplate photo after successful cloud upload
                runCatching { File(entity.nameplatePhotoPath).delete() }
                UploadOutcome.Success(body.message ?: "New doctor request submitted for approval")
            } else if (response.code() in 400..499) {
                val msg = body?.message ?: parseError(response.errorBody()?.string(), "Invalid doctor details")
                UploadOutcome.ValidationError(msg)
            } else {
                UploadOutcome.RetryOffline
            }
        } catch (_: IOException) {
            UploadOutcome.RetryOffline
        } catch (_: Exception) {
            UploadOutcome.RetryOffline
        }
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

    sealed interface ImageUploadResult {
        data class Success(val imageUrl: String) : ImageUploadResult
        data class ValidationError(val message: String) : ImageUploadResult
        data object RetryOffline : ImageUploadResult
    }

    private sealed interface UploadOutcome {
        data class Success(val message: String) : UploadOutcome
        data class ValidationError(val message: String) : UploadOutcome
        data object RetryOffline : UploadOutcome
    }
}
