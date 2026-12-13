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

// Stores prescription captures made offline
@Entity(tableName = "pending_prescriptions")
data class PendingPrescriptionEntity(
    @PrimaryKey val clientUuid: String,
    val doctorId: Int,
    val photoPath: String,
    val productsJson: String = "[]",
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val syncStatus: String = "PENDING",
    val createdAt: Long = System.currentTimeMillis()
)

// Stores new doctor requests submitted from the field
@Entity(tableName = "pending_new_doctors")
data class PendingNewDoctorEntity(
    @PrimaryKey val clientUuid: String,
    val fullName: String,
    val bmdcRegNo: String? = null,
    val degree: String? = null,
    val specialty: String? = null,
    val chamberAddress: String? = null,
    val phone: String? = null,
    val chamberLat: Double? = null,
    val chamberLng: Double? = null,
    val nameplatePhotoPath: String? = null,
    val syncStatus: String = "PENDING",
    val createdAt: Long = System.currentTimeMillis()
)
