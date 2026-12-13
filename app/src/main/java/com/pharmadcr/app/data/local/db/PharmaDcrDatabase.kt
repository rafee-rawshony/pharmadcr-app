package com.pharmadcr.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DoctorEntity::class,
        ProductEntity::class,
        SampleStockEntity::class,
        GiftItemEntity::class,
        TourPlanEntity::class,
        DoctorTaskEntity::class,
        PendingVisitEntity::class,
        PendingPrescriptionEntity::class,
        PendingNewDoctorEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class PharmaDcrDatabase : RoomDatabase() {

    abstract fun masterDataDao(): MasterDataDao
    abstract fun pendingSyncDao(): PendingSyncDao

    companion object {
        @Volatile
        private var INSTANCE: PharmaDcrDatabase? = null

        // Creates only one SQLite database instance for the entire app
        fun getInstance(context: Context): PharmaDcrDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PharmaDcrDatabase::class.java,
                    "pharmadcr_offline.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
