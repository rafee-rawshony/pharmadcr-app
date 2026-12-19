package com.pharmadcr.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class PrescriptionSyncRequest(
    @SerializedName("prescriptions") val prescriptions: List<PrescriptionPayloadDto>
)

data class PrescriptionPayloadDto(
    @SerializedName("prescription_id") val prescriptionId: String,
    @SerializedName("doctor_id") val doctorId: Int,
    @SerializedName("visit_id") val visitId: String? = null,
    @SerializedName("capture_date") val captureDate: String,
    @SerializedName("image_url") val imageUrl: String,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("remarks") val remarks: String? = null,
    @SerializedName("items") val items: List<PrescriptionProductItemDto> = emptyList()
)

data class PrescriptionProductItemDto(
    @SerializedName("product_id") val productId: Int
)

data class PrescriptionSyncResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null
)
