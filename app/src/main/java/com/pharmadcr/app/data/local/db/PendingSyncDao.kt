package com.pharmadcr.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingSyncDao {

    // Visits
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingVisit(visit: PendingVisitEntity)

    @Query("SELECT * FROM pending_visits ORDER BY createdAt DESC")
    fun observeAllVisits(): Flow<List<PendingVisitEntity>>

    @Query("SELECT * FROM pending_visits WHERE syncStatus != 'SYNCED' ORDER BY createdAt ASC")
    suspend fun getUnsyncedVisits(): List<PendingVisitEntity>

    @Query("SELECT COUNT(*) FROM pending_visits WHERE syncStatus != 'SYNCED'")
    fun observeUnsyncedVisitCount(): Flow<Int>

    @Query("UPDATE pending_visits SET syncStatus = :status WHERE clientUuid = :uuid")
    suspend fun updateVisitSyncStatus(uuid: String, status: String)

    // Prescriptions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingPrescription(item: PendingPrescriptionEntity)

    @Query("SELECT * FROM pending_prescriptions WHERE syncStatus = 'DRAFT' ORDER BY createdAt DESC")
    fun observeDraftPrescriptions(): Flow<List<PendingPrescriptionEntity>>

    @Query("SELECT * FROM pending_prescriptions WHERE syncStatus != 'DRAFT' ORDER BY createdAt DESC")
    fun observeSubmittedPrescriptions(): Flow<List<PendingPrescriptionEntity>>

    @Query("SELECT * FROM pending_prescriptions WHERE syncStatus = 'PENDING' ORDER BY createdAt ASC")
    suspend fun getUnsyncedPrescriptions(): List<PendingPrescriptionEntity>

    @Query("SELECT COUNT(*) FROM pending_prescriptions WHERE syncStatus = 'PENDING'")
    fun observeUnsyncedPrescriptionCount(): Flow<Int>

    @Query(
        """
        UPDATE pending_prescriptions
        SET doctorId = :doctorId,
            doctorName = :doctorName,
            productsJson = :productsJson,
            notes = :notes,
            syncStatus = :syncStatus
        WHERE clientUuid = :uuid
        """
    )
    suspend fun updatePrescriptionDraftDetails(
        uuid: String,
        doctorId: Int,
        doctorName: String,
        productsJson: String,
        notes: String?,
        syncStatus: String
    )

    @Query("UPDATE pending_prescriptions SET uploadedImageUrl = :imageUrl WHERE clientUuid = :uuid")
    suspend fun updatePrescriptionUploadedUrl(uuid: String, imageUrl: String)

    @Query("UPDATE pending_prescriptions SET syncStatus = :status WHERE clientUuid = :uuid")
    suspend fun updatePrescriptionSyncStatus(uuid: String, status: String)

    @Query("DELETE FROM pending_prescriptions WHERE clientUuid = :uuid")
    suspend fun deletePendingPrescription(uuid: String)

    // New Doctors
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingNewDoctor(doctor: PendingNewDoctorEntity)

    @Query("SELECT * FROM pending_new_doctors WHERE syncStatus != 'SYNCED' ORDER BY createdAt ASC")
    suspend fun getUnsyncedNewDoctors(): List<PendingNewDoctorEntity>

    @Query("SELECT COUNT(*) FROM pending_new_doctors WHERE syncStatus != 'SYNCED'")
    fun observeUnsyncedNewDoctorCount(): Flow<Int>

    @Query("UPDATE pending_new_doctors SET uploadedImageUrl = :imageUrl WHERE clientUuid = :uuid")
    suspend fun updateNewDoctorUploadedUrl(uuid: String, imageUrl: String)

    @Query("UPDATE pending_new_doctors SET syncStatus = :status WHERE clientUuid = :uuid")
    suspend fun updateNewDoctorSyncStatus(uuid: String, status: String)

    @Query("DELETE FROM pending_new_doctors WHERE clientUuid = :uuid")
    suspend fun deletePendingNewDoctor(uuid: String)
}
