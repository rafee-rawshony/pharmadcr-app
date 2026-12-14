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
    @SerializedName("active_call_plans") val activeCallPlans: List<ActiveTourPlanAssignmentDto> = emptyList(),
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
    @SerializedName("prescription_count") val prescriptionCount: Int = 0,
    @SerializedName("assigned_calls") val assignedCalls: Int? = null,
    @SerializedName("completed_calls") val completedCalls: Int? = null,
    @SerializedName("pending_calls") val pendingCalls: Int? = null,
    @SerializedName("assigned_chambers") val assignedChambers: Int = 0,
    @SerializedName("visited_chambers") val visitedChambers: Int = 0,
    @SerializedName("pending_chambers") val pendingChambers: Int = 0
) {
    val effectiveAssignedCalls: Int get() = assignedCalls ?: assignedChambers
    val effectiveCompletedCalls: Int get() = completedCalls ?: visitedChambers
    val effectivePendingCalls: Int get() = pendingCalls ?: pendingChambers
}

data class ActiveTourPlanAssignmentDto(
    @SerializedName("plan_id") val planId: Int = 0,
    @SerializedName("doctor_id") val doctorId: Int,
    @SerializedName("mpo_id") val mpoId: Int,
    @SerializedName("mpo_name") val mpoName: String? = null,
    @SerializedName("status") val status: String = "PENDING"
)

data class MpoChambersResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("summary") val summary: MpoChamberSummaryDto = MpoChamberSummaryDto(),
    @SerializedName("visited_chambers") val visitedChambers: List<MpoChamberItemDto> = emptyList(),
    @SerializedName("not_visited_chambers") val notVisitedChambers: List<MpoChamberItemDto> = emptyList(),
    @SerializedName("message") val message: String? = null
)

data class MpoChamberSummaryDto(
    @SerializedName("total_assigned") val totalAssigned: Int = 0,
    @SerializedName("visited_count") val visitedCount: Int = 0,
    @SerializedName("not_visited_count") val notVisitedCount: Int = 0
)

data class MpoChamberItemDto(
    @SerializedName("plan_id") val planId: Int = 0,
    @SerializedName("doctor_id") val doctorId: Int,
    @SerializedName("doctor_name") val doctorName: String,
    @SerializedName("specialty") val specialty: String? = null,
    @SerializedName("chamber_address") val chamberAddress: String? = null,
    @SerializedName("planned_date") val plannedDate: String? = null,
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("visit_id") val visitId: Int? = null,
    @SerializedName("visit_date") val visitDate: String? = null,
    @SerializedName("visit_shift") val visitShift: String? = null,
    @SerializedName("distance_meters") val distanceMeters: Double? = null,
    @SerializedName("remarks") val remarks: String? = null,
    @SerializedName("prescription_count") val prescriptionCount: Int = 0
)

data class ActivityLogsResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("page") val page: Int = 1,
    @SerializedName("limit") val limit: Int = 30,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("total_pages") val totalPages: Int = 1,
    @SerializedName("logs") val logs: List<ActivityLogItemDto> = emptyList(),
    @SerializedName("message") val message: String? = null
)

data class ActivityLogItemDto(
    @SerializedName("log_id") val logId: Int,
    @SerializedName("actor_id") val actorId: Int? = null,
    @SerializedName("actor_name") val actorName: String = "System",
    @SerializedName("actor_code") val actorCode: String? = null,
    @SerializedName("actor_role") val actorRole: String? = null,
    @SerializedName("source_platform") val sourcePlatform: String = "WEB",
    @SerializedName("action_type") val actionType: String = "",
    @SerializedName("entity_type") val entityType: String? = null,
    @SerializedName("entity_id") val entityId: Int? = null,
    @SerializedName("territory_name") val territoryName: String? = null,
    @SerializedName("description") val description: String = "",
    @SerializedName("created_at") val createdAt: String? = null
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
    @SerializedName("action") val action: String,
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
