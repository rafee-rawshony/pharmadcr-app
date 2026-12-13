package com.pharmadcr.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MasterDataDao {

    @Query("SELECT * FROM doctors ORDER BY fullName ASC")
    fun observeDoctors(): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM products ORDER BY brandName ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM sample_stocks ORDER BY brandName ASC")
    fun observeSampleStocks(): Flow<List<SampleStockEntity>>

    @Query("SELECT * FROM gift_items ORDER BY giftName ASC")
    fun observeGiftItems(): Flow<List<GiftItemEntity>>

    @Query("SELECT * FROM tour_plans ORDER BY planId ASC")
    fun observeTourPlans(): Flow<List<TourPlanEntity>>

    @Query("SELECT * FROM doctor_tasks ORDER BY taskId ASC")
    fun observeDoctorTasks(): Flow<List<DoctorTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoctors(items: List<DoctorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(items: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSampleStocks(items: List<SampleStockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGiftItems(items: List<GiftItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTourPlans(items: List<TourPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoctorTasks(items: List<DoctorTaskEntity>)

    @Query("DELETE FROM doctors")
    suspend fun clearDoctors()

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("DELETE FROM sample_stocks")
    suspend fun clearSampleStocks()

    @Query("DELETE FROM gift_items")
    suspend fun clearGiftItems()

    @Query("DELETE FROM tour_plans")
    suspend fun clearTourPlans()

    @Query("DELETE FROM doctor_tasks")
    suspend fun clearDoctorTasks()

    @Query("UPDATE tour_plans SET status = :status WHERE planId = :planId")
    suspend fun updateTourPlanStatus(planId: Int, status: String)

    @Query("UPDATE doctor_tasks SET status = :status WHERE taskId = :taskId")
    suspend fun updateDoctorTaskStatus(taskId: Int, status: String)

    // Replaces all cached master tables together so partial data is never shown
    @Transaction
    suspend fun replaceAllMasterData(
        doctors: List<DoctorEntity>,
        products: List<ProductEntity>,
        sampleStocks: List<SampleStockEntity>,
        giftItems: List<GiftItemEntity>,
        tourPlans: List<TourPlanEntity>,
        doctorTasks: List<DoctorTaskEntity>
    ) {
        clearDoctors()
        clearProducts()
        clearSampleStocks()
        clearGiftItems()
        clearTourPlans()
        clearDoctorTasks()

        insertDoctors(doctors)
        insertProducts(products)
        insertSampleStocks(sampleStocks)
        insertGiftItems(giftItems)
        insertTourPlans(tourPlans)
        insertDoctorTasks(doctorTasks)
    }
}
