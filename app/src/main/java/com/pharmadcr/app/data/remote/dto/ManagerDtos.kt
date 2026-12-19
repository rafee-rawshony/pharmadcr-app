package com.pharmadcr.app.data.remote.dto

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type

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
    @SerializedName("message") val message: String? = null,
    @SerializedName(value = "doctors", alternate = ["DOCTORS"])
    val doctors: List<PendingDoctorRequestDto> = emptyList(),
    @SerializedName(value = "pending_doctors", alternate = ["PENDING_DOCTORS"])
    val pendingDoctors: List<PendingDoctorRequestDto> = emptyList(),
    @SerializedName(value = "chambers", alternate = ["pending_chambers", "add_chambers", "CHAMBERS", "PENDING_CHAMBERS"])
    val chambers: List<PendingDoctorRequestDto> = emptyList(),
    @SerializedName(value = "requests", alternate = ["items", "approvals", "REQUESTS", "ITEMS"])
    val requests: List<PendingDoctorRequestDto> = emptyList(),
    @JsonAdapter(FlexiblePendingListAdapter::class)
    @SerializedName("data")
    val data: List<PendingDoctorRequestDto>? = null
)

data class PendingDoctorRequestDto(
    @SerializedName(value = "request_type", alternate = ["proposal_type", "type", "item_type", "approval_type", "REQUEST_TYPE", "PROPOSAL_TYPE", "TYPE"])
    val requestType: String? = null,
    @JsonAdapter(FlexibleBooleanAdapter::class)
    @SerializedName(value = "is_new_doctor", alternate = ["IS_NEW_DOCTOR"])
    val isNewDoctor: Boolean? = null,
    @SerializedName(value = "doctor_id", alternate = ["DOCTOR_ID"])
    val doctorId: Int = 0,
    @SerializedName(value = "full_name", alternate = ["doctor_name", "name", "FULL_NAME", "DOCTOR_NAME"])
    val fullName: String = "",
    @SerializedName(value = "phone_number", alternate = ["phone", "mobile", "doctor_phone", "PHONE_NUMBER", "PHONE", "MOBILE"])
    val phoneNumber: String? = null,
    @SerializedName(value = "bmdc_reg_no", alternate = ["bmdc_code", "BMDC_REG_NO", "BMDC_CODE"])
    val bmdcRegNo: String? = null,
    @SerializedName(value = "dob_day_month", alternate = ["dob", "DOB_DAY_MONTH"])
    val dobDayMonth: String? = null,
    @SerializedName(value = "marriage_day_month", alternate = ["anniversary_date", "MARRIAGE_DAY_MONTH"])
    val marriageDayMonth: String? = null,
    @SerializedName(value = "gender", alternate = ["GENDER"])
    val gender: String? = null,
    @SerializedName(value = "religion", alternate = ["RELIGION"])
    val religion: String? = null,
    @SerializedName(value = "morning_institute", alternate = ["institute", "hospital_name", "MORNING_INSTITUTE"])
    val morningInstitute: String? = null,
    @JsonAdapter(FlexibleBooleanAdapter::class)
    @SerializedName(value = "is_qualified", alternate = ["IS_QUALIFIED"])
    val isQualified: Boolean? = null,
    @SerializedName(value = "degree", alternate = ["DEGREE"])
    val degree: String? = null,
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName(value = "specialize_degrees", alternate = ["specialize_degree", "SPECIALIZE_DEGREES"])
    val specializeDegrees: List<String>? = emptyList(),
    @SerializedName(value = "specialty", alternate = ["SPECIALTY"])
    val specialty: String? = null,
    @SerializedName(value = "designation", alternate = ["DESIGNATION"])
    val designation: String? = null,
    @SerializedName(value = "doctor_class", alternate = ["class", "DOCTOR_CLASS"])
    val doctorClass: String? = null,
    @SerializedName(value = "category", alternate = ["CATEGORY"])
    val category: String? = null,
    @SerializedName(value = "doctor_status", alternate = ["DOCTOR_STATUS"])
    val doctorStatus: String? = null,
    @SerializedName(value = "chamber_id", alternate = ["CHAMBER_ID"])
    val chamberId: Int? = null,
    @SerializedName(value = "chamber_type", alternate = ["CHAMBER_TYPE"])
    val chamberType: String? = null,
    @SerializedName(value = "chamber_name", alternate = ["CHAMBER_NAME"])
    val chamberName: String? = null,
    @SerializedName(value = "chamber_address", alternate = ["address", "CHAMBER_ADDRESS"])
    val chamberAddress: String? = null,
    @SerializedName(value = "chamber_phone", alternate = ["CHAMBER_PHONE"])
    val chamberPhone: String? = null,
    @SerializedName(value = "work_location", alternate = ["WORK_LOCATION"])
    val workLocation: String? = null,
    @SerializedName(value = "territory_name", alternate = ["TERRITORY_NAME"])
    val territoryName: String? = null,
    @SerializedName(value = "visiting_shift", alternate = ["VISITING_SHIFT"])
    val visitingShift: String? = null,
    @JsonAdapter(FlexibleStringAdapter::class)
    @SerializedName(value = "visiting_days", alternate = ["VISITING_DAYS"])
    val visitingDays: String? = null,
    @SerializedName(value = "patients_per_day", alternate = ["PATIENTS_PER_DAY"])
    val patientsPerDay: Int? = null,
    @SerializedName(value = "chamber_category", alternate = ["CHAMBER_CATEGORY"])
    val chamberCategory: String? = null,
    @SerializedName(value = "chamber_status", alternate = ["CHAMBER_STATUS"])
    val chamberStatus: String? = null,
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName(value = "target_brands", alternate = ["TARGET_BRANDS"])
    val targetBrands: List<String>? = emptyList(),
    @SerializedName(value = "notes", alternate = ["remarks", "NOTES", "REMARKS"])
    val notes: String? = null,
    @SerializedName(value = "gps_location_name", alternate = ["location_name", "GPS_LOCATION_NAME"])
    val gpsLocationName: String? = null,
    @SerializedName(value = "gps_accuracy", alternate = ["gps_accuracy_meters", "accuracy", "GPS_ACCURACY"])
    val gpsAccuracy: Double? = null,
    @SerializedName(value = "gps_timestamp", alternate = ["GPS_TIMESTAMP"])
    val gpsTimestamp: String? = null,
    @SerializedName(value = "chamber_lat", alternate = ["gps_lat", "latitude", "CHAMBER_LAT", "GPS_LAT"])
    val chamberLat: Double? = null,
    @SerializedName(value = "chamber_lng", alternate = ["gps_lng", "longitude", "CHAMBER_LNG", "GPS_LNG"])
    val chamberLng: Double? = null,
    @SerializedName(value = "nameplate_image_url", alternate = ["nameplate_photo_url", "NAMEPLATE_IMAGE_URL", "NAMEPLATE_PHOTO_URL"])
    val nameplateImageUrl: String? = null,
    @SerializedName(value = "visiting_card_photo_url", alternate = ["visiting_card_image_url", "visiting_card_url", "VISITING_CARD_PHOTO_URL"])
    val visitingCardPhotoUrl: String? = null,
    @SerializedName(value = "submitted_by_name", alternate = ["submitted_by", "mpo_name", "proposed_by_name", "SUBMITTED_BY_NAME", "SUBMITTED_BY", "MPO_NAME"])
    val submittedByName: String? = null,
    @SerializedName(value = "submitted_by_code", alternate = ["mpo_code", "sap_employee_code", "SUBMITTED_BY_CODE", "MPO_CODE"])
    val submittedByCode: String? = null,
    @SerializedName(value = "status", alternate = ["STATUS"])
    val status: String = "PENDING",
    @SerializedName(value = "created_at", alternate = ["CREATED_AT"])
    val createdAt: String? = null,
    @SerializedName(value = "chamber", alternate = ["CHAMBER"])
    val chamber: DoctorChamberDto? = null,
    @SerializedName(value = "chambers", alternate = ["CHAMBERS"])
    val chambers: List<DoctorChamberDto>? = emptyList()
)

data class DoctorApprovalRequest(
    @SerializedName("doctor_id") val doctorId: Int,
    @SerializedName("action") val action: String,
    @SerializedName("status") val status: String = action,
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("rejection_comment") val rejectionComment: String? = rejectionReason,
    @SerializedName("comment") val comment: String? = rejectionReason
)

data class ChamberApprovalRequest(
    @SerializedName("chamber_id") val chamberId: Int,
    @SerializedName("doctor_id") val doctorId: Int? = null,
    @SerializedName("action") val action: String,
    @SerializedName("status") val status: String = action,
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("rejection_comment") val rejectionComment: String? = rejectionReason,
    @SerializedName("comment") val comment: String? = rejectionReason
)

data class BasicApiResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null
)

// Handles both flat array `data` and wrapped `{ doctors, chambers }` payloads on /api/v1/doctors/pending.
internal class FlexiblePendingListAdapter : JsonDeserializer<List<PendingDoctorRequestDto>> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): List<PendingDoctorRequestDto> {
        if (json == null || json.isJsonNull || context == null) return emptyList()
        if (json.isJsonArray) {
            return json.asJsonArray.mapNotNull { el ->
                runCatching { context.deserialize<PendingDoctorRequestDto>(el, PendingDoctorRequestDto::class.java) }.getOrNull()
            }
        }
        if (json.isJsonObject) {
            val obj = json.asJsonObject
            val result = mutableListOf<PendingDoctorRequestDto>()
            listOf("doctors", "pending_doctors", "requests", "items").forEach { key ->
                val arr = obj.get(key)?.takeIf { it.isJsonArray }?.asJsonArray ?: return@forEach
                arr.forEach { el ->
                    runCatching {
                        context.deserialize<PendingDoctorRequestDto>(el, PendingDoctorRequestDto::class.java)
                    }.getOrNull()?.let { result += it }
                }
            }
            listOf("chambers", "pending_chambers", "add_chambers").forEach { key ->
                val arr = obj.get(key)?.takeIf { it.isJsonArray }?.asJsonArray ?: return@forEach
                arr.forEach { el ->
                    runCatching {
                        context.deserialize<PendingDoctorRequestDto>(el, PendingDoctorRequestDto::class.java)
                    }.getOrNull()?.let { dto ->
                        result += if (dto.requestType.isNullOrBlank()) {
                            dto.copy(requestType = "ADD_CHAMBER")
                        } else {
                            dto
                        }
                    }
                }
            }
            return result
        }
        return emptyList()
    }
}
