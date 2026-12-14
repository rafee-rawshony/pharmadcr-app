package com.pharmadcr.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ManagerDashboardResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: ManagerDashboardData? = null,
    @SerializedName("message") val message: String? = null
)

data class ManagerDashboardData(
    @SerializedName("summary") val summary: ManagerSummaryDto = ManagerSummaryDto(),
    @SerializedName("team_activity") val teamActivity: List<MpoActivityDto> = emptyList(),
    @SerializedName("pending_doctors") val pendingDoctors: List<PendingDoctorRequestDto> = emptyList(),
    @SerializedName("active_tour_plans") val activeTourPlans: List<ActiveTourPlanAssignmentDto> = emptyList()
)

data class ManagerSummaryDto(
    @SerializedName("total_mpos") val totalMpos: Int = 0,
    @SerializedName("today_visits") val todayVisits: Int = 0,
    @SerializedName("today_prescriptions") val todayPrescriptions: Int = 0,
    @SerializedName("pending_doctors") val pendingDoctors: Int = 0,
    @SerializedName("pending_tasks") val pendingTasks: Int = 0
)

data class MpoActivityDto(
    @SerializedName("mpo_id") val mpoId: Int,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("territory_name") val territoryName: String? = null,
    @SerializedName("visit_count") val visitCount: Int = 0,
    @SerializedName("prescription_count") val prescriptionCount: Int = 0
)

data class ActiveTourPlanAssignmentDto(
    @SerializedName("plan_id") val planId: Int = 0,
    @SerializedName("doctor_id") val doctorId: Int,
    @SerializedName("mpo_id") val mpoId: Int,
    @SerializedName("mpo_name") val mpoName: String? = null,
    @SerializedName("status") val status: String = "PENDING"
)

data class PendingDoctorsResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("doctors") val doctors: List<PendingDoctorRequestDto> = emptyList(),
    @SerializedName("data") val data: List<PendingDoctorRequestDto>? = null
)

data class PendingDoctorRequestDto(
    @SerializedName("doctor_id") val doctorId: Int,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("bmdc_reg_no") val bmdcRegNo: String? = null,
    @SerializedName("degree") val degree: String? = null,
    @SerializedName("specialty") val specialty: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("chamber_address") val chamberAddress: String? = null,
    @SerializedName("chamber_lat") val chamberLat: Double? = null,
    @SerializedName("chamber_lng") val chamberLng: Double? = null,
    @SerializedName("nameplate_image_url") val nameplateImageUrl: String? = null,
    @SerializedName("submitted_by_name") val submittedByName: String? = null,
    @SerializedName("territory_name") val territoryName: String? = null,
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("created_at") val createdAt: String? = null
)

data class DoctorApprovalRequest(
    @SerializedName("doctor_id") val doctorId: Int,
    @SerializedName("action") val action: String, // "APPROVED" or "REJECTED"
    @SerializedName("status") val status: String = action,
    @SerializedName("rejection_reason") val rejectionReason: String? = null
)

data class AssignTourPlanRequest(
    @SerializedName("mpo_id") val mpoId: Int,
    @SerializedName("planned_date") val plannedDate: String,
    @SerializedName("doctor_ids") val doctorIds: List<Int>
)

data class BasicApiResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("assigned_doctor_ids") val assignedDoctorIds: List<Int>? = null,
    @SerializedName("skipped_already_assigned_ids") val skippedAlreadyAssignedIds: List<Int>? = null
)
