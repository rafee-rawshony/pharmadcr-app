package com.pharmadcr.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// Response from POST /api/v1/sync/upload-image
data class ImageUploadResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("type") val type: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null
)
