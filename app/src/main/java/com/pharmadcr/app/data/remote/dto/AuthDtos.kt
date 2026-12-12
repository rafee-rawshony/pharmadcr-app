package com.pharmadcr.app.data.remote.dto

import com.google.gson.annotations.SerializedName

// Common error body returned by the backend
data class ApiErrorResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null
)

data class HealthResponse(
    @SerializedName("status") val status: String,
    @SerializedName("message") val message: String,
    @SerializedName("doctors_count") val doctorsCount: Int? = null
)

data class LoginRequest(
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("token") val token: String?,
    @SerializedName("user") val user: UserDto?
)

data class UserDto(
    @SerializedName("mpo_id") val mpoId: Int,
    @SerializedName("username") val username: String,
    @SerializedName("sap_employee_code") val sapEmployeeCode: String?,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("mobile") val mobile: String?,
    @SerializedName("email") val email: String?,
    @SerializedName("role") val role: String,
    @SerializedName("must_change_password") val mustChangePassword: Boolean,
    @SerializedName("manager_id") val managerId: Int?,
    @SerializedName("manager_name") val managerName: String?,
    @SerializedName("territory_id") val territoryId: Int?,
    @SerializedName("territory_name") val territoryName: String?,
    @SerializedName("area_name") val areaName: String?,
    @SerializedName("region_name") val regionName: String?
)

data class ChangePasswordRequest(
    @SerializedName("current_password") val currentPassword: String,
    @SerializedName("new_password") val newPassword: String
)

data class ChangePasswordResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("must_change_password") val mustChangePassword: Boolean?
)
