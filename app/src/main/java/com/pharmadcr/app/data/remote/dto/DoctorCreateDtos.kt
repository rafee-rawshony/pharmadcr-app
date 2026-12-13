package com.pharmadcr.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// Response from POST /api/v1/sync/upload-image
data class ImageUploadResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("type") val type: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null
)

// Request body for POST /api/v1/mpo/doctors
data class CreateDoctorRequest(
    @SerializedName("task_id") val taskId: Int? = null,
    @SerializedName("bmdc_reg_no") val bmdcRegNo: String,
    @SerializedName("title") val title: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("degree") val degree: String,
    @SerializedName("specialty") val specialty: String,
    @SerializedName("doctor_type") val doctorType: String = "NON_CORE",
    @SerializedName("dob") val dob: String? = null,
    @SerializedName("anniversary_date") val anniversaryDate: String? = null,
    @SerializedName("mobile") val mobile: String? = null,
    @SerializedName("assistant_name") val assistantName: String? = null,
    @SerializedName("assistant_mobile") val assistantMobile: String? = null,
    @SerializedName("hospital_name") val hospitalName: String? = null,
    @SerializedName("chamber_address") val chamberAddress: String,
    @SerializedName("chamber_lat") val chamberLat: Double,
    @SerializedName("chamber_lng") val chamberLng: Double,
    @SerializedName("visiting_days_hours") val visitingDaysHours: String? = null,
    @SerializedName("nameplate_image_url") val nameplateImageUrl: String
)

// Response from POST /api/v1/mpo/doctors
data class CreateDoctorResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("doctor_id") val doctorId: Int? = null,
    @SerializedName("approval_status") val approvalStatus: String? = null
)
