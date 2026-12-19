package com.pharmadcr.app.data.remote.dto

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type

// --- Master Reference Response (/api/v1/master/reference) ---

data class MasterReferenceResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName(value = "morning_institutes", alternate = ["MORNING_INSTITUTES", "institutes", "INSTITUTES"])
    val morningInstitutes: List<MorningInstituteDto>? = emptyList(),
    @SerializedName("territories") val territories: List<TerritoryReferenceDto>? = emptyList(),
    @SerializedName("products") val products: List<ReferenceProductDto>? = emptyList(),
    @SerializedName(value = "promotional_items", alternate = ["gift_items", "gifts"])
    val promotionalItems: List<PromotionalItemReferenceDto>? = emptyList(),
    @SerializedName("qualification_reference") val qualificationReference: QualificationReferenceDto? = null,
    @SerializedName("data") val data: MasterReferenceDataDto? = null
) {
    val effectiveMorningInstitutes: List<MorningInstituteDto>
        get() = morningInstitutes?.takeIf { it.isNotEmpty() } ?: data?.morningInstitutes.orEmpty()

    val effectiveTerritories: List<TerritoryReferenceDto>
        get() = territories?.takeIf { it.isNotEmpty() } ?: data?.territories.orEmpty()

    val effectiveProducts: List<ReferenceProductDto>
        get() = products?.takeIf { it.isNotEmpty() } ?: data?.products.orEmpty()

    val effectivePromotionalItems: List<PromotionalItemReferenceDto>
        get() = promotionalItems?.takeIf { it.isNotEmpty() } ?: data?.promotionalItems.orEmpty()

    val effectiveQualificationReference: QualificationReferenceDto?
        get() = qualificationReference ?: data?.qualificationReference
}

data class MasterReferenceDataDto(
    @SerializedName(value = "morning_institutes", alternate = ["MORNING_INSTITUTES", "institutes", "INSTITUTES"])
    val morningInstitutes: List<MorningInstituteDto>? = emptyList(),
    @SerializedName("territories") val territories: List<TerritoryReferenceDto>? = emptyList(),
    @SerializedName("products") val products: List<ReferenceProductDto>? = emptyList(),
    @SerializedName(value = "promotional_items", alternate = ["gift_items", "gifts"])
    val promotionalItems: List<PromotionalItemReferenceDto>? = emptyList(),
    @SerializedName("qualification_reference") val qualificationReference: QualificationReferenceDto? = null
)

@JsonAdapter(MorningInstituteDeserializer::class)
data class MorningInstituteDto(
    @SerializedName(value = "institute_id", alternate = ["id", "INSTITUTE_ID", "ID"])
    val instituteId: Int? = null,
    @SerializedName(
        value = "name",
        alternate = ["NAME", "institute_name", "INSTITUTE_NAME", "hospital_name", "HOSPITAL_NAME", "title", "TITLE"]
    )
    val instituteName: String? = null,
    @SerializedName(value = "short_name", alternate = ["code", "SHORT_NAME", "CODE", "acronym", "ACRONYM"])
    val shortName: String? = null,
    @SerializedName(value = "address", alternate = ["ADDRESS", "location", "LOCATION", "city", "CITY"])
    val location: String? = null
) {
    val displayName: String
        get() = instituteName?.takeIf { it.isNotBlank() }
            ?: shortName?.takeIf { it.isNotBlank() }
            ?: "Institute #${instituteId ?: 0}"
}

data class TerritoryReferenceDto(
    @SerializedName(value = "territory_id", alternate = ["id", "TERRITORY_ID"])
    val territoryId: Int = 0,
    @SerializedName(value = "territory_name", alternate = ["name", "TERRITORY_NAME"])
    val territoryName: String? = null,
    @SerializedName(value = "territory_code", alternate = ["code", "TERRITORY_CODE"])
    val territoryCode: String? = null,
    @SerializedName(value = "area_name", alternate = ["AREA_NAME"])
    val areaName: String? = null,
    @SerializedName(value = "region_name", alternate = ["REGION_NAME"])
    val regionName: String? = null
) {
    val displayName: String
        get() = territoryName?.takeIf { it.isNotBlank() } ?: "Territory #$territoryId"
}

data class ReferenceProductDto(
    @SerializedName(value = "product_id", alternate = ["id", "PRODUCT_ID"])
    val productId: Int = 0,
    @SerializedName(value = "brand_name", alternate = ["name", "BRAND_NAME"])
    val brandName: String? = null,
    @SerializedName(value = "generic_name", alternate = ["GENERIC_NAME"])
    val genericName: String? = null,
    @SerializedName(value = "strength", alternate = ["STRENGTH", "STRENGTH_DOSAGE", "strength_dosage"])
    val strength: String? = null,
    @SerializedName(value = "dosage_form", alternate = ["DOSAGE_FORM"])
    val dosageForm: String? = null,
    @SerializedName(value = "category", alternate = ["CATEGORY"])
    val category: String? = null
) {
    val displayName: String
        get() = listOfNotNull(
            brandName?.takeIf { it.isNotBlank() },
            strength?.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifBlank { "Product #$productId" }
}

data class PromotionalItemReferenceDto(
    @SerializedName(value = "item_id", alternate = ["gift_id", "id", "ITEM_ID", "GIFT_ID"])
    val itemId: Int = 0,
    @SerializedName(value = "item_name", alternate = ["gift_name", "name", "ITEM_NAME", "GIFT_NAME"])
    val itemName: String? = null,
    @SerializedName(value = "item_type", alternate = ["type", "category", "ITEM_TYPE", "CATEGORY"])
    val itemType: String? = null,
    @SerializedName(value = "unit", alternate = ["UNIT"])
    val unit: String? = null,
    @SerializedName(value = "available_qty", alternate = ["stock_qty", "AVAILABLE_QTY", "STOCK_QTY"])
    val availableQty: Int? = null
) {
    val displayName: String
        get() = itemName?.takeIf { it.isNotBlank() } ?: "Item #$itemId"
}

data class QualificationReferenceDto(
    @SerializedName("non_qualified_map")
    val nonQualifiedMap: Map<String, Any>? = emptyMap(),
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName("qualified_degrees")
    val qualifiedDegrees: List<String>? = emptyList(),
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName("specialize_degrees")
    val specializeDegrees: List<String>? = emptyList(),
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName("specialties")
    val specialties: List<String>? = emptyList(),
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName("qualified_designations")
    val qualifiedDesignations: List<String>? = emptyList()
)

// --- Doctor Search Response (/api/v1/doctors/search) ---

data class DoctorSearchResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName(value = "doctors", alternate = ["results", "items"])
    val doctors: List<DoctorSearchItemDto>? = emptyList(),
    @SerializedName("data") val data: List<DoctorSearchItemDto>? = null
) {
    val effectiveDoctors: List<DoctorSearchItemDto>
        get() = doctors?.takeIf { it.isNotEmpty() } ?: data.orEmpty()
}

data class DoctorSearchItemDto(
    @SerializedName(value = "doctor_id", alternate = ["id", "DOCTOR_ID"])
    val doctorId: Int = 0,
    @SerializedName(value = "bmdc_code", alternate = ["bmdc_reg_no", "BMDC_CODE", "BMDC_REG_NO"])
    val bmdcRegNo: String? = null,
    @SerializedName(value = "title", alternate = ["TITLE"])
    val title: String? = null,
    @SerializedName(value = "full_name", alternate = ["doctor_name", "name", "FULL_NAME"])
    val fullName: String? = null,
    @SerializedName(value = "phone_number", alternate = ["phone", "mobile", "PHONE_NUMBER", "PHONE", "MOBILE"])
    val phone: String? = null,
    @SerializedName(value = "dob_day_month", alternate = ["dob", "DOB_DAY_MONTH"])
    val dobDayMonth: String? = null,
    @SerializedName(value = "marriage_day_month", alternate = ["anniversary_date", "MARRIAGE_DAY_MONTH"])
    val marriageDayMonth: String? = null,
    @SerializedName(value = "gender", alternate = ["GENDER"])
    val gender: String? = null,
    @SerializedName(value = "religion", alternate = ["RELIGION"])
    val religion: String? = null,
    @JsonAdapter(FlexibleBooleanAdapter::class)
    @SerializedName(value = "is_qualified", alternate = ["IS_QUALIFIED"])
    val isQualified: Boolean? = null,
    @SerializedName(value = "qualification_type", alternate = ["doctor_type", "category", "QUALIFICATION_TYPE"])
    val qualificationType: String? = null,
    @SerializedName(value = "degree", alternate = ["degrees", "qualification", "DEGREE"])
    val degree: String? = null,
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName(value = "specialize_degrees", alternate = ["specialize_degree", "SPECIALIZE_DEGREES", "SPECIALIZE_DEGREE"])
    val specializeDegrees: List<String>? = emptyList(),
    @SerializedName(value = "specialty", alternate = ["SPECIALTY"])
    val specialty: String? = null,
    @SerializedName(value = "designation", alternate = ["DESIGNATION"])
    val designation: String? = null,
    @SerializedName(value = "doctor_class", alternate = ["DOCTOR_CLASS"])
    val doctorClass: String? = null,
    @SerializedName(value = "morning_institute", alternate = ["institute", "hospital_name", "MORNING_INSTITUTE"])
    val morningInstitute: String? = null,
    @SerializedName(value = "status", alternate = ["approval_status", "STATUS"])
    val status: String? = null,
    @SerializedName(value = "nameplate_photo_url", alternate = ["nameplate_image_url", "NAMEPLATE_IMAGE_URL"])
    val nameplatePhotoUrl: String? = null,
    @SerializedName(value = "visiting_card_photo_url", alternate = ["visiting_card_url", "VISITING_CARD_PHOTO_URL"])
    val visitingCardPhotoUrl: String? = null,
    @SerializedName(value = "chambers", alternate = ["doctor_chambers", "CHAMBERS"])
    val chambers: List<DoctorChamberDto>? = emptyList()
)

data class DoctorChamberDto(
    @SerializedName(value = "chamber_id", alternate = ["id", "CHAMBER_ID"])
    val chamberId: Int = 0,
    @SerializedName(value = "chamber_name", alternate = ["CHAMBER_NAME"])
    val chamberName: String? = null,
    @SerializedName(value = "chamber_address", alternate = ["address", "CHAMBER_ADDRESS"])
    val chamberAddress: String? = null,
    @SerializedName(value = "chamber_type", alternate = ["CHAMBER_TYPE"])
    val chamberType: String? = null,
    @SerializedName(value = "chamber_phone", alternate = ["phone", "CHAMBER_PHONE"])
    val chamberPhone: String? = null,
    @SerializedName(value = "work_location", alternate = ["WORK_LOCATION"])
    val workLocation: String? = null,
    @SerializedName(value = "territory_id", alternate = ["TERRITORY_ID"])
    val territoryId: Int? = null,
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
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName(value = "target_brands", alternate = ["TARGET_BRANDS"])
    val targetBrands: List<String>? = emptyList(),
    @SerializedName(value = "status", alternate = ["STATUS"])
    val status: String? = null,
    @SerializedName(value = "gps_lat", alternate = ["chamber_lat", "latitude", "GPS_LAT"])
    val gpsLat: Double? = null,
    @SerializedName(value = "gps_lng", alternate = ["chamber_lng", "longitude", "GPS_LNG"])
    val gpsLng: Double? = null,
    @SerializedName(value = "gps_location_name", alternate = ["location_name", "GPS_LOCATION_NAME"])
    val gpsLocationName: String? = null,
    @SerializedName(value = "gps_accuracy", alternate = ["gps_accuracy_meters", "accuracy", "GPS_ACCURACY"])
    val gpsAccuracy: Double? = null,
    @SerializedName(value = "gps_timestamp", alternate = ["GPS_TIMESTAMP"])
    val gpsTimestamp: String? = null,
    @SerializedName(value = "notes", alternate = ["remarks", "NOTES", "REMARKS"])
    val notes: String? = null,
    @SerializedName(value = "nameplate_photo_url", alternate = ["nameplate_image_url", "NAMEPLATE_IMAGE_URL", "NAMEPLATE_PHOTO_URL"])
    val nameplatePhotoUrl: String? = null,
    @SerializedName(value = "visiting_card_photo_url", alternate = ["visiting_card_url", "VISITING_CARD_PHOTO_URL"])
    val visitingCardPhotoUrl: String? = null
)

// --- MPO Calls Response (/api/v1/mpo/visits) ---

data class MpoCallsResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName(value = "visits", alternate = ["calls", "mpo_visits"])
    val visits: List<MpoCallItemDto>? = emptyList(),
    @SerializedName("data") val data: List<MpoCallItemDto>? = null
) {
    val effectiveVisits: List<MpoCallItemDto>
        get() = visits?.takeIf { it.isNotEmpty() } ?: data.orEmpty()
}

data class MpoCallItemDto(
    @SerializedName(value = "visit_id", alternate = ["call_id", "id", "VISIT_ID"])
    val visitId: String? = null,
    @SerializedName(value = "doctor_id", alternate = ["DOCTOR_ID"])
    val doctorId: Int? = null,
    @SerializedName(value = "doctor_name", alternate = ["full_name", "DOCTOR_NAME"])
    val doctorName: String? = null,
    @SerializedName(value = "chamber_id", alternate = ["CHAMBER_ID"])
    val chamberId: Int? = null,
    @SerializedName(value = "chamber_name", alternate = ["CHAMBER_NAME"])
    val chamberName: String? = null,
    @SerializedName(value = "chamber_address", alternate = ["CHAMBER_ADDRESS"])
    val chamberAddress: String? = null,
    @SerializedName(value = "visit_shift", alternate = ["shift", "VISIT_SHIFT"])
    val visitShift: String? = null,
    @SerializedName(value = "visit_date", alternate = ["call_date", "VISIT_DATE"])
    val visitDate: String? = null,
    @SerializedName(value = "visit_time", alternate = ["call_time", "check_in_time", "created_at", "VISIT_TIME"])
    val visitTime: String? = null,
    @SerializedName(value = "gps_accuracy_meters", alternate = ["gps_accuracy", "accuracy_meters", "GPS_ACCURACY"])
    val gpsAccuracyMeters: Double? = null,
    @SerializedName(value = "distance_meters", alternate = ["gps_distance", "DISTANCE_METERS"])
    val distanceMeters: Double? = null,
    @SerializedName(value = "check_in_lat", alternate = ["gps_lat", "latitude"])
    val checkInLat: Double? = null,
    @SerializedName(value = "check_in_lng", alternate = ["gps_lng", "longitude"])
    val checkInLng: Double? = null,
    @SerializedName(value = "prescription_photo_url", alternate = ["prescription_url", "prescription_image_url", "PRESCRIPTION_PHOTO_URL"])
    val prescriptionPhotoUrl: String? = null,
    @SerializedName(value = "rx_count", alternate = ["prescription_count", "prescriptions_count", "RX_COUNT"])
    val rxCount: Int? = null,
    @SerializedName(value = "prescriptions", alternate = ["rx_items", "PRESCRIPTIONS"])
    val prescriptions: List<JsonElement>? = null,
    @JsonAdapter(FlexibleStringListAdapter::class)
    @SerializedName(value = "work_with", alternate = ["WORK_WITH"])
    val workWith: List<String>? = emptyList(),
    @SerializedName(value = "remarks", alternate = ["notes", "REMARKS"])
    val remarks: String? = null,
    @SerializedName(value = "status", alternate = ["STATUS"])
    val status: String? = null
) {
    val effectiveRxCount: Int
        get() = rxCount
            ?: prescriptions?.size
            ?: if (!prescriptionPhotoUrl.isNullOrBlank()) 1 else 0
}

// --- Tolerant Gson Deserializers ---

internal class MorningInstituteDeserializer : JsonDeserializer<MorningInstituteDto> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): MorningInstituteDto {
        if (json == null || json.isJsonNull) return MorningInstituteDto()
        if (json.isJsonPrimitive) {
            return MorningInstituteDto(instituteName = json.asString.trim())
        }
        val obj = json.asJsonObject
        val id = obj.firstIntIgnoreCase("institute_id", "id", "instituteId")
        val name = obj.firstStringIgnoreCase(
            "name",
            "institute_name",
            "hospital_name",
            "title",
            "institute",
            "instituteName",
            "hospitalName",
            "display_name",
            "label"
        )
        val shortName = obj.firstStringIgnoreCase("short_name", "shortName", "code", "acronym", "alias")
        val location = obj.firstStringIgnoreCase(
            "address",
            "location",
            "city",
            "district",
            "area",
            "institute_address",
            "hospital_address"
        )
        return MorningInstituteDto(
            instituteId = id,
            instituteName = name,
            shortName = shortName,
            location = location
        )
    }

    private fun com.google.gson.JsonObject.firstStringIgnoreCase(vararg keys: String): String? {
        for (k in keys) {
            val match = entrySet().firstOrNull { it.key.equals(k, ignoreCase = true) }?.value
            if (match != null && !match.isJsonNull && match.isJsonPrimitive) {
                val value = match.asString.trim()
                if (value.isNotEmpty()) return value
            }
        }
        return null
    }

    private fun com.google.gson.JsonObject.firstIntIgnoreCase(vararg keys: String): Int? {
        for (k in keys) {
            val match = entrySet().firstOrNull { it.key.equals(k, ignoreCase = true) }?.value
            if (match != null && !match.isJsonNull && match.isJsonPrimitive) {
                val parsed = runCatching { match.asInt }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        return null
    }
}

internal class FlexibleBooleanAdapter : JsonDeserializer<Boolean?> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): Boolean? {
        if (json == null || json.isJsonNull || !json.isJsonPrimitive) return null
        val prim = json.asJsonPrimitive
        return when {
            prim.isBoolean -> prim.asBoolean
            prim.isNumber -> prim.asInt != 0
            prim.isString -> when (prim.asString.trim().lowercase()) {
                "true", "1", "y", "yes" -> true
                "false", "0", "n", "no" -> false
                else -> null
            }
            else -> null
        }
    }
}

internal class FlexibleStringListAdapter : JsonDeserializer<List<String>> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): List<String> {
        if (json == null || json.isJsonNull) return emptyList()
        if (json.isJsonPrimitive) {
            val raw = json.asString.trim()
            if (raw.startsWith("[") && raw.endsWith("]")) {
                val parsedArray = runCatching { com.google.gson.JsonParser.parseString(raw) }.getOrNull()
                if (parsedArray != null && parsedArray.isJsonArray) {
                    return deserialize(parsedArray, typeOfT, context)
                }
            }
            return raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
        if (json.isJsonArray) {
            return json.asJsonArray.mapNotNull { el ->
                when {
                    el.isJsonNull -> null
                    el.isJsonPrimitive -> el.asString.trim().takeIf { it.isNotEmpty() }
                    el.isJsonObject -> {
                        val obj = el.asJsonObject
                        listOf("name", "label", "title", "value", "brand_name", "degree", "specialty", "designation")
                            .firstNotNullOfOrNull { key ->
                                obj.get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString
                            }
                    }
                    else -> null
                }
            }
        }
        return emptyList()
    }
}

internal class FlexibleStringAdapter : JsonDeserializer<String?> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): String? {
        if (json == null || json.isJsonNull) return null
        if (json.isJsonPrimitive) return json.asString
        if (json.isJsonArray) {
            return json.asJsonArray
                .mapNotNull { if (it.isJsonPrimitive) it.asString.trim().takeIf { s -> s.isNotEmpty() } else null }
                .joinToString(", ")
                .takeIf { it.isNotEmpty() }
        }
        return null
    }
}
