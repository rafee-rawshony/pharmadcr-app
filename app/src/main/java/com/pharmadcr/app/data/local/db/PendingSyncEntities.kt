package com.pharmadcr.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

// Stores doctor visits made offline until synced to backend
@Entity(tableName = "pending_visits")
data class PendingVisitEntity(
    @PrimaryKey val clientUuid: String,
    val doctorId: Int,
    val doctorName: String = "",
    val planId: Int? = null,
    val visitDate: String,
    val checkInTime: String? = null,
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceMeters: Double? = null,
    val samplesJson: String = "[]",
    val giftsJson: String = "[]",
    val nameplatePhotoPath: String? = null,
    val syncStatus: String = "PENDING", // PENDING, SYNCED, FAILED
    val createdAt: Long = System.currentTimeMillis()
)

// Stores prescription captures made offline until synced to backend
@Entity(tableName = "pending_prescriptions")
data class PendingPrescriptionEntity(
    @PrimaryKey val clientUuid: String,
    val doctorId: Int,
    val doctorName: String = "",
    val captureDate: String = "",
    val photoPath: String,
    val uploadedImageUrl: String? = null,
    val productsJson: String = "[]",
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val syncStatus: String = "PENDING",
    val createdAt: Long = System.currentTimeMillis()
)

// Stores new doctor requests submitted from the field matching POST /api/v1/mpo/doctors
@Entity(tableName = "pending_new_doctors")
data class PendingNewDoctorEntity(
    @PrimaryKey val clientUuid: String,
    val taskId: Int? = null,
    val bmdcRegNo: String,
    val title: String = "Dr.",
    val fullName: String,
    val degree: String,
    val specialty: String,
    val doctorType: String = "NON_CORE",
    val dob: String? = null,
    val anniversaryDate: String? = null,
    val mobile: String? = null,
    val assistantName: String? = null,
    val assistantMobile: String? = null,
    val hospitalName: String? = null,
    val chamberAddress: String,
    val chamberLat: Double,
    val chamberLng: Double,
    val visitingDaysHours: String? = null,
    val nameplatePhotoPath: String,
    val uploadedImageUrl: String? = null,
    val syncStatus: String = "PENDING",
    val createdAt: Long = System.currentTimeMillis()
)
