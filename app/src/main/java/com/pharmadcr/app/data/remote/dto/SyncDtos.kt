package com.pharmadcr.app.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.pharmadcr.app.data.local.db.DoctorEntity
import com.pharmadcr.app.data.local.db.DoctorTaskEntity
import com.pharmadcr.app.data.local.db.GiftItemEntity
import com.pharmadcr.app.data.local.db.ProductEntity
import com.pharmadcr.app.data.local.db.SampleStockEntity
import com.pharmadcr.app.data.local.db.TourPlanEntity

// Top-level response from GET /api/v1/sync/master-data
data class MasterDataResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("synced_at") val syncedAt: String? = null,
    @SerializedName("data") val data: MasterDataPayload? = null
)

data class MasterDataPayload(
    @SerializedName("doctors") val doctors: List<DoctorDto>? = null,
    @SerializedName("products") val products: List<ProductDto>? = null,
    @SerializedName("sample_stocks") val sampleStocks: List<SampleStockDto>? = null,
    @SerializedName(value = "gift_items", alternate = ["promotional_items", "gifts"])
    val giftItems: List<GiftItemDto>? = null,
    @SerializedName(value = "today_tour_plan", alternate = ["tour_plans", "daily_tour_plans"])
    val tourPlans: List<TourPlanDto>? = null,
    @SerializedName(value = "doctor_tasks", alternate = ["tasks"])
    val doctorTasks: List<DoctorTaskDto>? = null
)

data class DoctorDto(
    @SerializedName(value = "doctor_id", alternate = ["DOCTOR_ID"]) val doctorId: Int,
    @SerializedName(value = "bmdc_reg_no", alternate = ["BMDC_REG_NO"]) val bmdcRegNo: String? = null,
    @SerializedName(value = "full_name", alternate = ["FULL_NAME"]) val fullName: String? = null,
    @SerializedName(value = "degree", alternate = ["DEGREE", "QUALIFICATION"]) val degree: String? = null,
    @SerializedName(value = "specialty", alternate = ["SPECIALTY"]) val specialty: String? = null,
    @SerializedName(value = "chamber_address", alternate = ["CHAMBER_ADDRESS"]) val chamberAddress: String? = null,
    @SerializedName(value = "phone", alternate = ["PHONE", "MOBILE"]) val phone: String? = null,
    @SerializedName(value = "chamber_lat", alternate = ["CHAMBER_LAT"]) val chamberLat: Double? = null,
    @SerializedName(value = "chamber_lng", alternate = ["CHAMBER_LNG"]) val chamberLng: Double? = null,
    @SerializedName(value = "territory_id", alternate = ["TERRITORY_ID"]) val territoryId: Int? = null
)

data class ProductDto(
    @SerializedName(value = "product_id", alternate = ["PRODUCT_ID"]) val productId: Int,
    @SerializedName(value = "brand_name", alternate = ["BRAND_NAME"]) val brandName: String? = null,
    @SerializedName(value = "generic_name", alternate = ["GENERIC_NAME"]) val genericName: String? = null,
    @SerializedName(value = "strength", alternate = ["STRENGTH", "STRENGTH_DOSAGE", "strength_dosage"])
    val strength: String? = null,
    @SerializedName(value = "dosage_form", alternate = ["DOSAGE_FORM"]) val dosageForm: String? = null,
    @SerializedName(value = "category", alternate = ["CATEGORY"]) val category: String? = null
)

data class SampleStockDto(
    @SerializedName(value = "product_id", alternate = ["PRODUCT_ID"]) val productId: Int,
    @SerializedName(value = "brand_name", alternate = ["BRAND_NAME"]) val brandName: String? = null,
    @SerializedName(value = "strength", alternate = ["STRENGTH", "STRENGTH_DOSAGE", "strength_dosage"])
    val strength: String? = null,
    @SerializedName(value = "available_qty", alternate = ["AVAILABLE_QTY", "ALLOCATED_QTY", "allocated_qty"])
    val availableQty: Int? = 0
)

data class GiftItemDto(
    @SerializedName(value = "gift_id", alternate = ["GIFT_ID", "ITEM_ID", "item_id"]) val giftId: Int,
    @SerializedName(value = "gift_name", alternate = ["GIFT_NAME", "ITEM_NAME", "item_name"])
    val giftName: String? = null,
    @SerializedName(value = "category", alternate = ["CATEGORY"]) val category: String? = null,
    @SerializedName(value = "available_qty", alternate = ["AVAILABLE_QTY", "STOCK_QTY"])
    val availableQty: Int? = 0
)

data class TourPlanDto(
    @SerializedName(value = "plan_id", alternate = ["PLAN_ID"]) val planId: Int,
    @SerializedName(value = "plan_date", alternate = ["PLAN_DATE", "PLANNED_DATE", "planned_date"])
    val planDate: String? = null,
    @SerializedName(value = "doctor_id", alternate = ["DOCTOR_ID"]) val doctorId: Int,
    @SerializedName(value = "doctor_name", alternate = ["DOCTOR_NAME", "FULL_NAME", "full_name"])
    val doctorName: String? = null,
    @SerializedName(value = "status", alternate = ["STATUS"]) val status: String? = null,
    @SerializedName(value = "notes", alternate = ["NOTES", "REMARKS"]) val notes: String? = null
)

data class DoctorTaskDto(
    @SerializedName(value = "task_id", alternate = ["TASK_ID"]) val taskId: Int,
    @SerializedName(value = "doctor_id", alternate = ["DOCTOR_ID"]) val doctorId: Int,
    @SerializedName(value = "title", alternate = ["TITLE", "TASK_TITLE"]) val title: String? = null,
    @SerializedName(value = "description", alternate = ["DESCRIPTION", "NOTES"]) val description: String? = null,
    @SerializedName(value = "due_date", alternate = ["DUE_DATE"]) val dueDate: String? = null,
    @SerializedName(value = "status", alternate = ["STATUS"]) val status: String? = null
)

// Helper mappers to convert API DTOs into local Room entities
fun DoctorDto.toEntity() = DoctorEntity(
    doctorId = doctorId,
    bmdcRegNo = bmdcRegNo,
    fullName = fullName ?: "Unknown Doctor",
    degree = degree,
    specialty = specialty,
    chamberAddress = chamberAddress,
    phone = phone,
    chamberLat = chamberLat,
    chamberLng = chamberLng,
    territoryId = territoryId
)

fun ProductDto.toEntity() = ProductEntity(
    productId = productId,
    brandName = brandName ?: "Unknown Product",
    genericName = genericName,
    strength = strength,
    dosageForm = dosageForm,
    category = category
)

fun SampleStockDto.toEntity() = SampleStockEntity(
    productId = productId,
    brandName = brandName ?: "Product #$productId",
    strength = strength,
    availableQty = availableQty ?: 0
)

fun GiftItemDto.toEntity() = GiftItemEntity(
    giftId = giftId,
    giftName = giftName ?: "Gift #$giftId",
    category = category,
    availableQty = availableQty ?: 0
)

fun TourPlanDto.toEntity() = TourPlanEntity(
    planId = planId,
    planDate = planDate ?: "",
    doctorId = doctorId,
    doctorName = doctorName,
    status = status ?: "PLANNED",
    notes = notes
)

fun DoctorTaskDto.toEntity() = DoctorTaskEntity(
    taskId = taskId,
    doctorId = doctorId,
    title = title ?: "Task #$taskId",
    description = description,
    dueDate = dueDate,
    status = status ?: "PENDING"
)
