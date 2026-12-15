package com.pharmadcr.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class VisitSyncRequest(
    @SerializedName("visits") val visits: List<VisitPayloadDto>
)

data class VisitPayloadDto(
    @SerializedName("visit_id") val visitId: String,
    @SerializedName("doctor_id") val doctorId: Int,
    @SerializedName("plan_id") val planId: Int? = null,
    @SerializedName("visit_date") val visitDate: String,
    @SerializedName("visit_shift") val visitShift: String = "MORNING",
    @SerializedName("check_in_time") val checkInTime: String? = null,
    @SerializedName("check_out_time") val checkOutTime: String? = null,
    @SerializedName("check_in_lat") val checkInLat: Double? = null,
    @SerializedName("check_in_lng") val checkInLng: Double? = null,
    @SerializedName("distance_meters") val distanceMeters: Double? = null,
    @SerializedName("remarks") val remarks: String? = null,
    @SerializedName("gift_image_url") val giftImageUrl: String? = null,
    @SerializedName("items") val items: List<VisitProductItemDto> = emptyList(),
    @SerializedName("gift_items") val giftItems: List<VisitGiftItemDto> = emptyList()
)

data class VisitProductItemDto(
    @SerializedName("product_id") val productId: Int,
    @SerializedName("is_detailed") val isDetailed: Boolean = true,
    @SerializedName("sample_qty_given") val sampleQtyGiven: Int = 0,
    @SerializedName("gift_item_name") val giftItemName: String? = null
)

data class VisitGiftItemDto(
    @SerializedName("gift_id") val giftId: Int,
    @SerializedName("qty_given") val qtyGiven: Int
)

data class FailedVisitDto(
    @SerializedName("visit_id") val visitId: String? = null,
    @SerializedName("error") val error: String? = null
)

data class VisitSyncResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("synced_visit_ids") val syncedVisitIds: List<String> = emptyList(),
    @SerializedName("failed_visits") val failedVisits: List<FailedVisitDto> = emptyList()
)
