package com.pharmadcr.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "doctors")
data class DoctorEntity(
    @PrimaryKey val doctorId: Int,
    val bmdcRegNo: String? = null,
    val fullName: String,
    val degree: String? = null,
    val specialty: String? = null,
    val chamberAddress: String? = null,
    val phone: String? = null,
    val chamberLat: Double? = null,
    val chamberLng: Double? = null,
    val territoryId: Int? = null
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val productId: Int,
    val brandName: String,
    val genericName: String? = null,
    val strength: String? = null,
    val dosageForm: String? = null,
    val category: String? = null
)

@Entity(tableName = "sample_stocks")
data class SampleStockEntity(
    @PrimaryKey val productId: Int,
    val brandName: String,
    val strength: String? = null,
    val availableQty: Int = 0
)

@Entity(tableName = "gift_items")
data class GiftItemEntity(
    @PrimaryKey val giftId: Int,
    val giftName: String,
    val category: String? = null,
    val availableQty: Int = 0
)

@Entity(tableName = "tour_plans")
data class TourPlanEntity(
    @PrimaryKey val planId: Int,
    val planDate: String,
    val doctorId: Int,
    val doctorName: String? = null,
    val status: String = "PLANNED",
    val notes: String? = null
)

@Entity(tableName = "doctor_tasks")
data class DoctorTaskEntity(
    @PrimaryKey val taskId: Int,
    val doctorId: Int,
    val title: String,
    val description: String? = null,
    val dueDate: String? = null,
    val status: String = "PENDING"
)
