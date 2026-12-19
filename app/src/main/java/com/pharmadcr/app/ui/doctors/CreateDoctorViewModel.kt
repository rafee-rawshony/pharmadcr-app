package com.pharmadcr.app.ui.doctors

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.pharmadcr.app.data.local.SessionManager
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.dto.ApiErrorResponse
import com.pharmadcr.app.data.remote.dto.DoctorChamberDto
import com.pharmadcr.app.data.remote.dto.DoctorSearchItemDto
import com.pharmadcr.app.data.remote.dto.MorningInstituteDto
import com.pharmadcr.app.data.remote.dto.QualificationReferenceDto
import com.pharmadcr.app.data.remote.dto.ReferenceProductDto
import com.pharmadcr.app.data.remote.dto.TerritoryReferenceDto
import com.pharmadcr.app.ui.components.SearchableSelectItem
import com.pharmadcr.app.util.ImageCompressor
import com.pharmadcr.app.util.LocationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

object CreateDoctorDefaults {
    val GENDERS = listOf("Male", "Female", "Other")
    val RELIGIONS = listOf("Islam", "Hinduism", "Christianity", "Buddhism", "Other")
    val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val NON_QUALIFIED_DEGREES = listOf(
        "BAMS", "BHMS", "BHS", "DDT", "DHMS", "DMA",
        "DMF", "DMS", "LMAF", "LMP", "MVBV", "RMP"
    )
    val QUALIFIED_DEGREES = listOf("MBBS", "BDS")
    const val GENERAL_NONE_SPECIALIZED_DEGREE = "General / None"

    val MBBS_SPECIALIZED_DEGREES = listOf(
        GENERAL_NONE_SPECIALIZED_DEGREE,
        "FCPS", "MD", "MS", "MRCP", "FRCP", "MRCS", "FRCS",
        "DGO", "DCH", "DDV", "DVD", "CCD", "MPH"
    )

    val BDS_SPECIALIZED_DEGREES = listOf(
        GENERAL_NONE_SPECIALIZED_DEGREE,
        "FCPS (Dental)", "MS (Dental)", "MDS", "DDS"
    )

    // Dependent MBBS/BDS cascading qualification map: Degree -> Specialized Degree -> Speciality.
    val MBBS_SPECIALTY_MAP: Map<String, List<String>> = mapOf(
        GENERAL_NONE_SPECIALIZED_DEGREE to listOf("General Physician", "Medical Officer"),
        "FCPS" to listOf(
            "Medicine", "Cardiology", "Neurology", "Nephrology",
            "Gastroenterology", "Endocrinology", "Paediatrics",
            "Gynaecology & Obstetrics", "Dermatology", "General Surgery",
            "Orthopaedics", "ENT", "Ophthalmology", "Psychiatry",
            "Haematology", "Pulmonology", "Oncology",
            "Physical Medicine & Rehabilitation", "Radiology & Imaging", "Anaesthesiology"
        ),
        "MD" to listOf(
            "Medicine", "Cardiology", "Neurology", "Nephrology",
            "Gastroenterology", "Endocrinology", "Paediatrics", "Dermatology",
            "Pulmonology", "Psychiatry", "Hepatology", "Rheumatology",
            "Haematology", "Oncology", "Critical Care Medicine",
            "Physical Medicine & Rehabilitation"
        ),
        "MS" to listOf(
            "General Surgery", "Orthopaedics", "Urology", "Neurosurgery",
            "ENT", "Ophthalmology", "Cardiothoracic & Vascular Surgery",
            "Paediatric Surgery", "Plastic & Reconstructive Surgery",
            "Gynaecology & Obstetrics", "Colorectal Surgery"
        ),
        "MRCP" to listOf(
            "Medicine", "Cardiology", "Neurology", "Nephrology",
            "Gastroenterology", "Endocrinology", "Paediatrics",
            "Gynaecology & Obstetrics", "Dermatology", "Pulmonology",
            "Rheumatology", "Acute Medicine"
        ),
        "FRCP" to listOf(
            "Medicine", "Cardiology", "Neurology", "Nephrology",
            "Gastroenterology", "Endocrinology", "Paediatrics",
            "Gynaecology & Obstetrics", "Dermatology", "Pulmonology", "Rheumatology"
        ),
        "MRCS" to listOf(
            "General Surgery", "Orthopaedics", "Urology", "Neurosurgery",
            "ENT", "Ophthalmology", "Plastic & Reconstructive Surgery"
        ),
        "FRCS" to listOf(
            "General Surgery", "Orthopaedics", "Urology", "Neurosurgery",
            "ENT", "Ophthalmology", "Cardiothoracic Surgery", "Plastic & Reconstructive Surgery"
        ),
        "DGO" to listOf("Gynaecology & Obstetrics", "Infertility Specialist"),
        "DCH" to listOf("Paediatrics & Neonatology"),
        "DDV" to listOf("Dermatology & Venereology"),
        "DVD" to listOf("Dermatology & Venereology"),
        "CCD" to listOf("Diabetology", "Endocrinology"),
        "MPH" to listOf(
            "Public Health", "Epidemiology", "Community Medicine",
            "Preventive Medicine", "General Physician"
        )
    )

    val BDS_SPECIALTY_MAP: Map<String, List<String>> = mapOf(
        GENERAL_NONE_SPECIALIZED_DEGREE to listOf("General Dental Surgeon", "Dental Officer"),
        "FCPS (Dental)" to listOf(
            "Oral & Maxillofacial Surgery",
            "Conservative Dentistry & Endodontics",
            "Orthodontics",
            "Prosthodontics"
        ),
        "MS (Dental)" to listOf(
            "Oral & Maxillofacial Surgery",
            "Conservative Dentistry & Endodontics",
            "Orthodontics",
            "Prosthodontics"
        ),
        "MDS" to listOf(
            "Conservative Dentistry & Endodontics",
            "Orthodontics & Dentofacial Orthopedics",
            "Periodontology",
            "Oral Pathology",
            "Oral & Maxillofacial Surgery",
            "Prosthodontics",
            "Pediatric Dentistry"
        ),
        "DDS" to listOf(
            "Oral & Maxillofacial Surgery",
            "Conservative Dentistry & Endodontics",
            "Orthodontics",
            "Prosthodontics",
            "Periodontology",
            "General Dental Surgeon"
        )
    )

    fun specializedDegreesFor(degree: String): List<String> {
        return when {
            degree.equals("MBBS", ignoreCase = true) -> MBBS_SPECIALIZED_DEGREES
            degree.equals("BDS", ignoreCase = true) -> BDS_SPECIALIZED_DEGREES
            else -> emptyList()
        }
    }

    fun specialtiesFor(degree: String, specializedDegree: String): List<String> {
        val map = when {
            degree.equals("MBBS", ignoreCase = true) -> MBBS_SPECIALTY_MAP
            degree.equals("BDS", ignoreCase = true) -> BDS_SPECIALTY_MAP
            else -> return emptyList()
        }
        return map.entries
            .firstOrNull { it.key.equals(specializedDegree.trim(), ignoreCase = true) }
            ?.value
            .orEmpty()
    }

    fun allSpecialtiesForDegree(degree: String): List<String> {
        val map = when {
            degree.equals("MBBS", ignoreCase = true) -> MBBS_SPECIALTY_MAP
            degree.equals("BDS", ignoreCase = true) -> BDS_SPECIALTY_MAP
            else -> return emptyList()
        }
        return map.values.flatten().distinct()
    }

    fun specialtiesFor(degree: String, specializedDegrees: List<String>): List<String> {
        if (specializedDegrees.isEmpty()) return allSpecialtiesForDegree(degree)
        return specializedDegrees
            .flatMap { specialtiesFor(degree, it) }
            .distinct()
    }

    val CHAMBER_TYPES = listOf("Base/Regular", "Multiple/Additional", "Migratory/Guest")
    val WORK_LOCATIONS = listOf("Head Quarter", "Ex-Head Quarter")
    val VISITING_SHIFTS = listOf("Morning", "Evening", "Both")
    val VISITING_DAYS = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")
}

data class CreateDoctorUiState(
    // Reference data
    val isLoadingReference: Boolean = false,
    val referenceError: String? = null,
    val morningInstitutes: List<MorningInstituteDto> = emptyList(),
    val territories: List<TerritoryReferenceDto> = emptyList(),
    val products: List<ReferenceProductDto> = emptyList(),
    val qualificationReference: QualificationReferenceDto? = null,

    // Section 1: Personal Information
    val fullName: String = "DR. ",
    val bmdcCode: String = "",
    val bmdcError: String? = null,
    val phoneNumber: String = "",
    val phoneError: String? = null,
    val dobDay: String = "",
    val dobMonth: String = "",
    val marriageDay: String = "",
    val marriageMonth: String = "",
    val gender: String = "",
    val religion: String = "",
    val morningInstitute: String = "",

    // Section 2: Qualification Information
    val isQualified: Boolean = false,
    val degree: String = "",
    val specialty: String = "",
    val specializeDegrees: List<String> = emptyList(),
    val designation: String = "",
    val doctorClass: String = "C",

    // Section 3: Duplicate Check & Live Search
    val duplicateChecked: Boolean = false,
    val isCheckingDuplicate: Boolean = false,
    val showDuplicateDialog: Boolean = false,
    val duplicateResults: List<DoctorSearchItemDto> = emptyList(),
    val duplicateSearchError: String? = null,
    val duplicateInlineError: String? = null,
    val isLiveSearchMode: Boolean = false,
    val liveSearchQuery: String = "",
    val existingDoctorId: Int? = null,
    val isPersonalLocked: Boolean = false,
    val existingChambers: List<DoctorChamberDto> = emptyList(),

    // Section 4: Chamber Information
    val isChamberUnlocked: Boolean = false,
    val chamberType: String = "",
    val chamberName: String = "",
    val chamberAddress: String = "",
    val chamberPhone: String = "",
    val chamberPhoneError: String? = null,
    val workLocation: String = "",
    val selectedTerritoryId: Int? = null,
    val selectedTerritoryName: String = "",
    val visitingShift: String = "",
    val visitingDays: List<String> = emptyList(),
    val patientsPerDay: String = "",
    val chamberCategory: String = "",

    // Section 5: Target Brands (3 initial slots + add more)
    val targetBrands: List<String> = listOf("", "", ""),

    // Section 6: GPS, Photos & Submit
    val isFetchingGps: Boolean = false,
    val gpsLat: Double? = null,
    val gpsLng: Double? = null,
    val gpsAccuracy: Float? = null,
    val gpsLocationName: String = "",
    val gpsTimestamp: String = "",
    val gpsError: String? = null,
    val nameplatePhotoPath: String? = null,
    val visitingCardPhotoPath: String? = null,
    val notes: String = "",

    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submitSuccessMessage: String? = null
) {
    val dobDayMonth: String
        get() = if (dobDay.isNotBlank() && dobMonth.isNotBlank()) "${dobDay.trim()} $dobMonth" else ""

    val marriageDayMonth: String
        get() = if (marriageDay.isNotBlank() && marriageMonth.isNotBlank()) "${marriageDay.trim()} $marriageMonth" else ""

    // Gate submission on <= 50m GPS accuracy so coordinates reliably match the physical chamber.
    val isGpsAcceptable: Boolean
        get() = gpsLat != null && gpsLng != null && gpsAccuracy != null && gpsAccuracy <= 50f

    // Warns when the typed/prefilled chamber name + visiting shift matches an existing chamber on this doctor.
    val duplicateChamberWarning: String?
        get() {
            val trimmedName = chamberName.trim()
            if (trimmedName.isEmpty() || existingChambers.isEmpty()) return null
            val sameNameChambers = existingChambers.filter {
                it.chamberName?.trim().equals(trimmedName, ignoreCase = true)
            }
            if (sameNameChambers.isEmpty()) return null
            val shift = visitingShift.trim()
            return if (shift.isNotEmpty()) {
                val exactMatch = sameNameChambers.firstOrNull {
                    it.visitingShift?.trim().equals(shift, ignoreCase = true)
                }
                exactMatch?.let {
                    "Duplicate warning: \"$trimmedName\" for $shift shift already exists for this doctor."
                }
            } else {
                val shifts = sameNameChambers.mapNotNull { it.visitingShift?.takeIf { s -> s.isNotBlank() } }.distinct()
                if (shifts.isNotEmpty()) {
                    "Existing chamber prefilled (current shift: ${shifts.joinToString(", ")}). Choose shift or edit details."
                } else {
                    null
                }
            }
        }

    val uniqueProductCount: Int
        get() = products
            .map { (it.brandName?.trim()?.takeIf { b -> b.isNotBlank() } ?: it.displayName).lowercase() }
            .distinct()
            .size

    val canAddMoreBrandSlot: Boolean
        get() = targetBrands.size < uniqueProductCount

    val canRemoveExtraBrandSlot: Boolean
        get() = targetBrands.size > 3

    val canSubmit: Boolean
        get() {
            val nameValid = fullName.removePrefix("DR. ").trim().isNotEmpty()
            val phoneValid = CreateDoctorViewModel.PHONE_REGEX.matches(phoneNumber)
            // BMDC Code is optional for all doctors; validate format only when non-empty.
            val bmdcValid = bmdcCode.isEmpty() || CreateDoctorViewModel.BMDC_REGEX.matches(bmdcCode)
            val personalRequiredValid = nameValid &&
                phoneValid &&
                bmdcValid &&
                gender.isNotBlank() &&
                religion.isNotBlank()
            val qualificationValid = degree.isNotBlank() &&
                designation.isNotBlank() &&
                (!isQualified || specialty.isNotBlank())
            val chamberValid = isChamberUnlocked &&
                chamberType.isNotBlank() &&
                chamberName.isNotBlank() &&
                chamberAddress.isNotBlank() &&
                CreateDoctorViewModel.PHONE_REGEX.matches(chamberPhone) &&
                workLocation.isNotBlank() &&
                selectedTerritoryId != null &&
                visitingShift.isNotBlank() &&
                visitingDays.isNotEmpty() &&
                (patientsPerDay.toIntOrNull() != null)
            val mandatoryBrands = targetBrands.take(3).map { it.trim().lowercase() }
            val targetBrandsValid = targetBrands.size >= 3 &&
                mandatoryBrands.all { it.isNotEmpty() } &&
                mandatoryBrands.distinct().size == 3

            return !isSubmitting &&
                duplicateChecked &&
                isGpsAcceptable &&
                personalRequiredValid &&
                qualificationValid &&
                chamberValid &&
                targetBrandsValid &&
                !nameplatePhotoPath.isNullOrBlank()
        }
}

class CreateDoctorViewModel(
    private val api: PharmaDcrApi,
    private val sessionManager: SessionManager,
    private val appContext: Context
) : ViewModel() {

    companion object {
        val BMDC_REGEX = Regex("^[ABDF][0-9]{3,6}$")
        val PHONE_REGEX = Regex("^01[0-9]{9}$")
    }

    private val gson = Gson()
    private val _uiState = MutableStateFlow(CreateDoctorUiState())
    val uiState: StateFlow<CreateDoctorUiState> = _uiState.asStateFlow()
    private var liveSearchJob: Job? = null

    init {
        loadMasterReference()
    }

    fun loadMasterReference() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingReference = true, referenceError = null) }
            try {
                val session = runCatching { sessionManager.userSessionFlow.first() }.getOrNull()
                val response = api.getMasterReference()
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val territories = body.effectiveTerritories
                    val matchedTerritory = session?.territoryName?.takeIf { it.isNotBlank() }?.let { name ->
                        territories.firstOrNull { it.territoryName.equals(name, ignoreCase = true) }
                    }
                    _uiState.update { state ->
                        state.copy(
                            isLoadingReference = false,
                            morningInstitutes = body.effectiveMorningInstitutes,
                            territories = territories,
                            products = body.effectiveProducts,
                            qualificationReference = body.effectiveQualificationReference,
                            selectedTerritoryId = state.selectedTerritoryId ?: matchedTerritory?.territoryId,
                            selectedTerritoryName = state.selectedTerritoryName.ifBlank {
                                matchedTerritory?.displayName ?: session?.territoryName.orEmpty()
                            }
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingReference = false,
                            referenceError = body?.message ?: "Failed to load reference data."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingReference = false,
                        referenceError = e.message ?: "Unable to load reference data."
                    )
                }
            }
        }
    }

    // --- Section 1: Personal Info ---

    fun onFullNameChange(input: String) {
        if (_uiState.value.isPersonalLocked) return
        // Always retain non-removable "DR. " prefix and uppercase so doctor records stay uniform.
        val upper = input.uppercase()
        val body = when {
            upper.startsWith("DR. ") -> upper.removePrefix("DR. ")
            upper.startsWith("DR.") -> upper.removePrefix("DR.").trimStart()
            upper.startsWith("DR ") -> upper.removePrefix("DR ").trimStart()
            upper in listOf("", "D", "DR") -> ""
            else -> upper
        }
        val formatted = "DR. $body"
        _uiState.update { state ->
            // Editing Name invalidates prior duplicate check so stale submissions are prevented.
            state.copy(
                fullName = formatted,
                duplicateChecked = false,
                duplicateInlineError = null,
                isChamberUnlocked = state.existingDoctorId != null
            )
        }
    }

    fun onBmdcCodeChange(input: String) {
        if (_uiState.value.isPersonalLocked) return
        // Strip spaces and hyphens and force uppercase because BMDC IDs follow ^[ABDF][0-9]{3,6}$.
        val normalized = input.replace(" ", "").replace("-", "").uppercase()
        // Expose BMDC validation error only when non-empty and invalid so optional fields stay quiet when blank.
        val error = if (normalized.isNotEmpty() && !BMDC_REGEX.matches(normalized)) {
            "Must start with A, B, D, or F followed by 3–6 digits (no hyphen)"
        } else {
            null
        }
        // Editing BMDC Code does not reset duplicateChecked because duplicate search relies on Name + Phone.
        _uiState.update { state ->
            state.copy(
                bmdcCode = normalized,
                bmdcError = error
            )
        }
    }

    fun onPhoneNumberChange(input: String) {
        if (_uiState.value.isPersonalLocked) return
        // Enforce 11-digit BD mobile format (^01[0-9]{9}$) for reliable doctor contact records.
        val digits = input.filter { it.isDigit() }.take(11)
        val error = if (digits.isNotEmpty() && !PHONE_REGEX.matches(digits)) {
            "Invalid phone number (must start with 01 and be 11 digits)"
        } else {
            null
        }
        _uiState.update { state ->
            // Editing Phone invalidates prior duplicate check so stale submissions are prevented.
            state.copy(
                phoneNumber = digits,
                phoneError = error,
                duplicateChecked = false,
                duplicateInlineError = null,
                isChamberUnlocked = state.existingDoctorId != null
            )
        }
    }

    fun onDobChange(day: String, month: String) {
        if (_uiState.value.isPersonalLocked) return
        val cleanDay = day.filter { it.isDigit() }.take(2).let { raw ->
            val num = raw.toIntOrNull()
            if (num != null && num > 31) "31" else raw
        }
        _uiState.update { it.copy(dobDay = cleanDay, dobMonth = month) }
    }

    fun clearDob() {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { it.copy(dobDay = "", dobMonth = "") }
    }

    fun onMarriageDateChange(day: String, month: String) {
        if (_uiState.value.isPersonalLocked) return
        val cleanDay = day.filter { it.isDigit() }.take(2).let { raw ->
            val num = raw.toIntOrNull()
            if (num != null && num > 31) "31" else raw
        }
        _uiState.update { it.copy(marriageDay = cleanDay, marriageMonth = month) }
    }

    fun clearMarriageDate() {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { it.copy(marriageDay = "", marriageMonth = "") }
    }

    fun onGenderSelected(gender: String) {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { it.copy(gender = gender) }
    }

    fun onReligionSelected(religion: String) {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { it.copy(religion = religion) }
    }

    fun onMorningInstituteSelected(institute: String) {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { it.copy(morningInstitute = institute) }
    }

    // --- Section 2: Qualification & Auto-Class ---

    private fun isNaInstitute(inst: MorningInstituteDto): Boolean {
        val normName = inst.displayName
            .replace("/", "")
            .replace("-", "")
            .replace(".", "")
            .replace(" ", "")
            .lowercase()
        val normShort = inst.shortName.orEmpty()
            .replace("/", "")
            .replace(".", "")
            .replace(" ", "")
            .lowercase()
        return normName == "na" ||
            normName == "privatechamberonly" ||
            normName.startsWith("na(") ||
            normShort == "na"
    }

    fun morningInstituteSelectItems(): List<SearchableSelectItem> {
        val list = _uiState.value.morningInstitutes
        val naEntry = list.firstOrNull(::isNaInstitute)
        val pinnedNa = SearchableSelectItem(
            title = "N/A",
            subtitle = naEntry?.location?.takeIf { it.isNotBlank() } ?: "Private Chamber Only",
            keywords = "NA N/A Private Chamber Only"
        )
        val others = list
            .asSequence()
            .filterNot(::isNaInstitute)
            .distinctBy { it.displayName.trim().lowercase() }
            .map { inst ->
                SearchableSelectItem(
                    title = inst.displayName,
                    subtitle = inst.location,
                    keywords = buildInstituteAliases(inst)
                )
            }
            .toList()
        return listOf(pinnedNa) + others
    }

    // Combines backend shortName with irregular Bangladesh hospital aliases so acronym search always resolves them.
    private fun buildInstituteAliases(institute: MorningInstituteDto): String {
        val name = institute.displayName
        val lower = name.lowercase()
        val aliases = mutableListOf<String>()
        institute.shortName?.takeIf { it.isNotBlank() }?.let { aliases += it }

        if ("cardiovascular" in lower) aliases += "NICVD"
        if ("suhrawardy" in lower) aliases += "ShSMC"
        if ("bangabandhu" in lower || "bangladesh medical university" in lower || "bsmmu" in lower || "bmu" in lower) {
            aliases += "BMU BSMMU PG"
        }
        if ("salimullah" in lower || "mitford" in lower) aliases += "SSMC Mitford"
        if ("osmani" in lower) aliases += "SOMCH"
        if ("neurosciences" in lower) aliases += "NINS"
        if ("traumatology" in lower || "orthopaedic" in lower) aliases += "NITOR Pangu"
        if ("ophthalmology" in lower) aliases += "NIO"
        if ("cancer" in lower) aliases += "NICRH"
        if ("kidney" in lower) aliases += "NIKDU"
        if ("chest" in lower) aliases += "NIDCH"
        if ("mental" in lower) aliases += "NIMH"
        if ("birdem" in lower || "ibrahim" in lower) aliases += "BIRDEM"
        if ("icddr" in lower) aliases += "ICDDRB"
        if ("combined military" in lower) aliases += "CMH"
        if ("kurmitola" in lower) aliases += "KGH"
        if ("mugda" in lower) aliases += "MuMCH"
        if ("dhaka medical" in lower) aliases += "DMC DMCH"
        if ("rajshahi medical" in lower) aliases += "RMCH"
        if ("chittagong medical" in lower || "chattogram medical" in lower) aliases += "CMCH"
        if ("mymensingh medical" in lower) aliases += "MMCH"
        if ("khulna medical" in lower) aliases += "KMCH"
        if ("sher-e-bangla" in lower || "barishal" in lower || "barisal" in lower) aliases += "SBMCH"
        if ("ziaur rahman" in lower) aliases += "SZMCH"

        return aliases.joinToString(" ")
    }

    fun availableDegrees(): List<String> {
        val state = _uiState.value
        return if (state.isQualified) {
            state.qualificationReference?.qualifiedDegrees?.takeIf { it.isNotEmpty() }
                ?: CreateDoctorDefaults.QUALIFIED_DEGREES
        } else {
            state.qualificationReference?.nonQualifiedMap?.keys?.toList()?.sorted()?.takeIf { it.isNotEmpty() }
                ?: CreateDoctorDefaults.NON_QUALIFIED_DEGREES
        }
    }

    fun availableSpecialties(): List<String> {
        val state = _uiState.value
        return CreateDoctorDefaults.specialtiesFor(state.degree, state.specializeDegrees)
    }

    fun availableSpecializeDegrees(): List<String> {
        return CreateDoctorDefaults.specializedDegreesFor(_uiState.value.degree)
    }

    fun availableDesignations(): List<String> {
        val state = _uiState.value
        return if (state.isQualified) {
            state.qualificationReference?.qualifiedDesignations?.takeIf { it.isNotEmpty() }
                ?: listOf(
                    "Professor", "Associate Professor", "Assistant Professor",
                    "Senior Consultant", "Junior Consultant", "Consultant",
                    "Registrar", "Assistant Registrar", "Medical Officer", "General Practitioner"
                )
        } else if (state.degree.isBlank()) {
            val allMapped = state.qualificationReference?.nonQualifiedMap?.keys
                ?.flatMap { extractNonQualifiedDesignations(state.qualificationReference.nonQualifiedMap, it) }
                ?.distinct()
                ?.sorted()
            allMapped?.takeIf { it.isNotEmpty() } ?: extractNonQualifiedDesignations(null, "")
        } else {
            extractNonQualifiedDesignations(state.qualificationReference?.nonQualifiedMap, state.degree)
        }
    }

    fun onQualifiedToggle(qualified: Boolean) {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { state ->
            // Clear dependent qualification fields on mode switch and immediately update Class (B vs C).
            state.copy(
                isQualified = qualified,
                degree = "",
                specializeDegrees = emptyList(),
                specialty = "",
                designation = "",
                doctorClass = if (qualified) "B" else "C"
            )
        }
    }

    fun onDegreeSelected(degree: String) {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { state ->
            if (state.isQualified) {
                val allowedSpecialized = CreateDoctorDefaults.specializedDegreesFor(degree)
                val retainedSpecialized = state.specializeDegrees.filter { chosen ->
                    allowedSpecialized.any { it.equals(chosen, ignoreCase = true) }
                }.take(2)
                val allowedSpecialties = CreateDoctorDefaults.specialtiesFor(degree, retainedSpecialized)
                val retainedSpecialty = if (
                    state.specialty.isNotBlank() &&
                    allowedSpecialties.any { it.equals(state.specialty, ignoreCase = true) }
                ) {
                    state.specialty
                } else {
                    ""
                }
                val hasRealSpecialized = retainedSpecialized.any {
                    !it.equals(CreateDoctorDefaults.GENERAL_NONE_SPECIALIZED_DEGREE, ignoreCase = true)
                }
                state.copy(
                    degree = degree,
                    specializeDegrees = retainedSpecialized,
                    specialty = retainedSpecialty,
                    doctorClass = if (hasRealSpecialized) "A" else "B"
                )
            } else {
                val mapped = extractNonQualifiedDesignations(state.qualificationReference?.nonQualifiedMap, degree)
                state.copy(
                    degree = degree,
                    doctorClass = "C",
                    designation = when {
                        mapped.size == 1 -> mapped.first()
                        state.designation in mapped -> state.designation
                        else -> ""
                    }
                )
            }
        }
    }

    fun onSpecialtySelected(specialty: String) {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { it.copy(specialty = specialty) }
    }

    fun onSpecializeDegreesSelected(degrees: List<String>) {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { state ->
            val hasNone = degrees.any {
                it.equals(CreateDoctorDefaults.GENERAL_NONE_SPECIALIZED_DEGREE, ignoreCase = true)
            }
            // Allow up to 2 specialized degrees; "General / None" is mutually exclusive with postgraduate degrees.
            val cleaned = if (hasNone && degrees.size > 1) {
                degrees.filterNot {
                    it.equals(CreateDoctorDefaults.GENERAL_NONE_SPECIALIZED_DEGREE, ignoreCase = true)
                }.distinct().take(2)
            } else {
                degrees.distinct().take(2)
            }
            val hasRealSpecialized = cleaned.any {
                !it.equals(CreateDoctorDefaults.GENERAL_NONE_SPECIALIZED_DEGREE, ignoreCase = true)
            }
            // Real postgraduate degrees elevate Class to A; "General / None" or empty keeps Class B.
            val newClass = when {
                !state.isQualified -> "C"
                hasRealSpecialized -> "A"
                else -> "B"
            }
            state.copy(
                specializeDegrees = cleaned,
                doctorClass = newClass
            )
        }
    }

    fun onDesignationSelected(designation: String) {
        if (_uiState.value.isPersonalLocked) return
        _uiState.update { it.copy(designation = designation) }
    }

    private fun defaultSpecialtyForDegree(degree: String): String {
        return if (degree.equals("BDS", ignoreCase = true)) {
            "General Dental Surgeon"
        } else {
            "General Physician"
        }
    }

    private fun extractNonQualifiedDesignations(
        nonQualifiedMap: Map<String, Any>?,
        degree: String
    ): List<String> {
        val raw = nonQualifiedMap?.get(degree) ?: return listOf(
            "Sub-Assistant Community Medical Officer",
            "Rural Medical Practitioner",
            "Paramedic",
            "Village Doctor"
        )
        return when (raw) {
            is List<*> -> raw.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
            is Map<*, *> -> {
                val nested = raw["designations"] ?: raw["designation"]
                when (nested) {
                    is List<*> -> nested.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                    else -> listOfNotNull(nested?.toString()?.trim()?.takeIf { it.isNotEmpty() })
                }
            }
            else -> raw.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
    }

    // --- Section 3: Live Search & Duplicate Check ---

    fun openLiveSearchDialog() {
        val initialQuery = _uiState.value.fullName.removePrefix("DR. ").trim()
        _uiState.update {
            it.copy(
                showDuplicateDialog = true,
                isLiveSearchMode = true,
                liveSearchQuery = initialQuery,
                duplicateSearchError = null
            )
        }
        searchLiveDoctors(initialQuery, immediate = true)
    }

    fun searchLiveDoctors(query: String, immediate: Boolean = false) {
        _uiState.update { it.copy(liveSearchQuery = query) }
        liveSearchJob?.cancel()
        liveSearchJob = viewModelScope.launch {
            if (!immediate) delay(250L)
            _uiState.update { it.copy(isCheckingDuplicate = true, duplicateSearchError = null) }
            try {
                val response = api.searchDoctors(
                    q = query.trim().takeIf { it.isNotEmpty() },
                    phone = null,
                    bmdc = null,
                    approvedOnly = null
                )
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    _uiState.update {
                        it.copy(
                            isCheckingDuplicate = false,
                            duplicateResults = body.effectiveDoctors
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isCheckingDuplicate = false,
                            duplicateSearchError = body?.message ?: "Search failed (${response.code()})."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCheckingDuplicate = false,
                        duplicateSearchError = e.message ?: "Network error while searching doctors."
                    )
                }
            }
        }
    }

    // Duplicate check relies on Name similarity (Priority 1) + Phone (Priority 2), ignores BMDC,
    // and locks Personal/Qualification fields when an existing doctor is picked.
    fun checkDuplicate() {
        val state = _uiState.value
        val cleanName = state.fullName.removePrefix("DR. ").trim()
        val cleanPhone = state.phoneNumber.filter { it.isDigit() }
        val hasValidName = cleanName.isNotBlank()
        val hasValidPhone = cleanPhone.isNotBlank() && PHONE_REGEX.matches(cleanPhone)

        if (!hasValidName && !hasValidPhone) {
            _uiState.update {
                it.copy(
                    duplicateInlineError = "Enter a valid Doctor Name or 11-digit Phone Number before checking duplicates."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingDuplicate = true,
                    isLiveSearchMode = false,
                    duplicateSearchError = null,
                    duplicateInlineError = null,
                    submitError = null
                )
            }
            try {
                val response = api.searchDoctors(
                    q = cleanName.ifBlank { null },
                    phone = cleanPhone.ifBlank { null },
                    bmdc = null,
                    approvedOnly = null
                )
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    _uiState.update {
                        it.copy(
                            isCheckingDuplicate = false,
                            duplicateResults = body.effectiveDoctors,
                            showDuplicateDialog = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isCheckingDuplicate = false,
                            duplicateSearchError = body?.message ?: "Duplicate check failed.",
                            showDuplicateDialog = true
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCheckingDuplicate = false,
                        duplicateSearchError = e.message ?: "Unable to reach server for duplicate check.",
                        showDuplicateDialog = true
                    )
                }
            }
        }
    }

    // Selecting an existing doctor locks identity & qualification fields so only a new chamber is proposed.
    fun confirmExistingDoctor(doctor: DoctorSearchItemDto) {
        val rawName = doctor.fullName.orEmpty().trim().uppercase()
        val formattedName = if (rawName.startsWith("DR.")) {
            "DR. ${rawName.removePrefix("DR.").trimStart()}"
        } else {
            "DR. $rawName"
        }
        val bmdc = doctor.bmdcRegNo.orEmpty().replace(" ", "").replace("-", "").uppercase()
        val phone = doctor.phone.orEmpty().filter { it.isDigit() }.take(11)
        val qualified = doctor.isQualified ?: (
            doctor.qualificationType?.equals("NON_QUALIFIED", ignoreCase = true) != true &&
                (doctor.degree.equals("MBBS", ignoreCase = true) || doctor.degree.equals("BDS", ignoreCase = true))
            )
        val degree = doctor.degree.orEmpty().ifBlank { if (qualified) "MBBS" else "" }
        val specDegrees = doctor.specializeDegrees.orEmpty()
        val hasRealSpecDegrees = specDegrees.any {
            !it.equals(CreateDoctorDefaults.GENERAL_NONE_SPECIALIZED_DEGREE, ignoreCase = true)
        }
        val computedClass = doctor.doctorClass?.takeIf { it.isNotBlank() } ?: when {
            !qualified -> "C"
            hasRealSpecDegrees -> "A"
            else -> "B"
        }
        val (dobD, dobM) = splitDayMonth(doctor.dobDayMonth)
        val (marD, marM) = splitDayMonth(doctor.marriageDayMonth)

        _uiState.update { state ->
            state.copy(
                fullName = formattedName,
                bmdcCode = bmdc,
                bmdcError = null,
                phoneNumber = phone,
                phoneError = null,
                dobDay = dobD,
                dobMonth = dobM,
                marriageDay = marD,
                marriageMonth = marM,
                gender = doctor.gender.orEmpty(),
                religion = doctor.religion.orEmpty(),
                morningInstitute = doctor.morningInstitute.orEmpty(),
                isQualified = qualified,
                degree = degree,
                specializeDegrees = specDegrees,
                specialty = doctor.specialty.orEmpty().ifBlank {
                    if (qualified && specDegrees.isEmpty()) defaultSpecialtyForDegree(degree) else ""
                },
                designation = doctor.designation.orEmpty(),
                doctorClass = computedClass,
                existingDoctorId = doctor.doctorId,
                isPersonalLocked = true,
                existingChambers = doctor.chambers.orEmpty(),
                duplicateChecked = true,
                duplicateInlineError = null,
                isChamberUnlocked = true,
                showDuplicateDialog = false
            )
        }
    }

    // Closing the duplicate popup without selecting keeps typed inputs intact and unlocks Chamber entry.
    fun closeDuplicateDialog() {
        _uiState.update { state ->
            if (state.isLiveSearchMode) {
                state.copy(showDuplicateDialog = false)
            } else {
                state.copy(
                    showDuplicateDialog = false,
                    existingDoctorId = null,
                    isPersonalLocked = false,
                    existingChambers = emptyList(),
                    duplicateChecked = true,
                    isChamberUnlocked = true
                )
            }
        }
    }

    fun unlockExistingDoctor() {
        _uiState.update {
            it.copy(
                existingDoctorId = null,
                isPersonalLocked = false,
                existingChambers = emptyList(),
                duplicateChecked = false,
                isChamberUnlocked = false
            )
        }
    }

    private fun splitDayMonth(raw: String?): Pair<String, String> {
        if (raw.isNullOrBlank()) return "" to ""
        val parts = raw.trim().split(Regex("\\s+"), limit = 2)
        return if (parts.size == 2) parts[0] to parts[1] else parts[0] to ""
    }

    // --- Section 4: Chamber Information ---

    // Prefills Chamber Name, Address, Phone, and Territory from an existing chamber reference.
    fun selectExistingChamberForReference(chamber: DoctorChamberDto) {
        val prefilledPhone = chamber.chamberPhone.orEmpty().filter { it.isDigit() }.take(11)
        val phoneErr = if (prefilledPhone.isNotEmpty() && !PHONE_REGEX.matches(prefilledPhone)) {
            "Invalid phone number (must start with 01 and be 11 digits)"
        } else {
            null
        }
        _uiState.update { state ->
            state.copy(
                chamberName = chamber.chamberName.orEmpty(),
                chamberAddress = chamber.chamberAddress.orEmpty(),
                chamberPhone = prefilledPhone,
                chamberPhoneError = phoneErr,
                selectedTerritoryId = chamber.territoryId ?: state.selectedTerritoryId,
                selectedTerritoryName = chamber.territoryName?.takeIf { it.isNotBlank() } ?: state.selectedTerritoryName
            )
        }
    }

    fun startNewChamberEntry() {
        _uiState.update { state ->
            state.copy(
                chamberType = "",
                chamberName = "",
                chamberAddress = "",
                chamberPhone = "",
                chamberPhoneError = null,
                workLocation = "",
                visitingShift = "",
                visitingDays = emptyList(),
                patientsPerDay = "",
                chamberCategory = "",
                targetBrands = listOf("", "", "")
            )
        }
    }

    fun onChamberTypeSelected(type: String) {
        _uiState.update { it.copy(chamberType = type) }
    }

    fun onChamberNameChange(name: String) {
        _uiState.update { it.copy(chamberName = name) }
    }

    fun onChamberAddressChange(address: String) {
        _uiState.update { it.copy(chamberAddress = address) }
    }

    fun onChamberPhoneChange(input: String) {
        val digits = input.filter { it.isDigit() }.take(11)
        val error = if (digits.isNotEmpty() && !PHONE_REGEX.matches(digits)) {
            "Invalid phone number (must start with 01 and be 11 digits)"
        } else {
            null
        }
        _uiState.update { it.copy(chamberPhone = digits, chamberPhoneError = error) }
    }

    fun onWorkLocationSelected(location: String) {
        _uiState.update { it.copy(workLocation = location) }
    }

    fun onTerritorySelected(territory: TerritoryReferenceDto) {
        _uiState.update {
            it.copy(
                selectedTerritoryId = territory.territoryId,
                selectedTerritoryName = territory.displayName
            )
        }
    }

    fun onVisitingShiftSelected(shift: String) {
        _uiState.update { it.copy(visitingShift = shift) }
    }

    fun onVisitingDaysSelected(days: List<String>) {
        _uiState.update { it.copy(visitingDays = days) }
    }

    fun onPatientsPerDayChange(input: String) {
        val digits = input.filter { it.isDigit() }.take(4)
        val count = digits.toIntOrNull()
        _uiState.update {
            it.copy(
                patientsPerDay = digits,
                chamberCategory = computeChamberCategory(count)
            )
        }
    }

    // Auto-ranks chamber potential based on daily patient load (0–10: C, 11–20: B, 21+: A).
    private fun computeChamberCategory(patientsPerDay: Int?): String {
        if (patientsPerDay == null) return ""
        return when {
            patientsPerDay >= 21 -> "A"
            patientsPerDay >= 11 -> "B"
            else -> "C"
        }
    }

    // --- Section 5: Target Brands ---

    fun targetBrandSelectItems(slotIndex: Int): List<SearchableSelectItem> {
        // Exclude brands already selected in other slots so the MPO cannot accidentally pick the same medicine twice.
        val selectedInOtherSlots = _uiState.value.targetBrands
            .filterIndexed { idx, value -> idx != slotIndex && value.isNotBlank() }
            .map { it.trim().lowercase() }
            .toSet()

        return _uiState.value.products
            .map { product ->
                val brand = product.brandName?.trim()?.takeIf { it.isNotBlank() } ?: product.displayName
                val subtitle = listOfNotNull(
                    product.genericName?.trim()?.takeIf { it.isNotBlank() },
                    product.strength?.trim()?.takeIf { it.isNotBlank() }
                ).joinToString(" / ").takeIf { it.isNotBlank() }
                SearchableSelectItem(
                    title = brand,
                    subtitle = subtitle,
                    keywords = listOfNotNull(product.dosageForm, product.category).joinToString(" ")
                )
            }
            .distinctBy { "${it.title.lowercase()}|${it.subtitle.orEmpty().lowercase()}" }
            .filterNot { it.title.lowercase() in selectedInOtherSlots }
    }

    fun onTargetBrandSelected(index: Int, brandName: String) {
        _uiState.update { state ->
            val updated = state.targetBrands.toMutableList()
            if (index in updated.indices) {
                updated[index] = brandName
            }
            state.copy(targetBrands = updated)
        }
    }

    fun addMoreBrandSlot() {
        _uiState.update { state ->
            if (state.targetBrands.size >= state.uniqueProductCount) {
                state
            } else {
                state.copy(targetBrands = state.targetBrands + "")
            }
        }
    }

    fun removeLastExtraBrandSlot() {
        _uiState.update { state ->
            if (state.targetBrands.size > 3) {
                state.copy(targetBrands = state.targetBrands.dropLast(1))
            } else {
                state
            }
        }
    }

    // --- Section 6: GPS, Photos & Submit ---

    // Uses FusedLocationProviderClient + Geocoder via LocationHelper to fetch coordinates, place name, and timestamp; >50m accuracy blocks Submit.
    fun refreshGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingGps = true, gpsError = null) }
            val info = LocationHelper.getCurrentLocationWithDetails(appContext)
            if (info == null) {
                _uiState.update {
                    it.copy(
                        isFetchingGps = false,
                        gpsError = "Unable to capture GPS fix. Enable high-accuracy location and try again."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isFetchingGps = false,
                        gpsLat = info.latitude,
                        gpsLng = info.longitude,
                        gpsAccuracy = info.accuracyMeters,
                        gpsLocationName = info.locationName,
                        gpsTimestamp = info.timestamp,
                        gpsError = if (info.accuracyMeters != null && info.accuracyMeters > 50f) {
                            "GPS accuracy (${info.accuracyMeters.toInt()}m) exceeds the 50m limit. Move near a window or outdoors and refresh."
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    fun setGpsPermissionDenied() {
        _uiState.update {
            it.copy(
                isFetchingGps = false,
                gpsError = "Location permission is required to verify chamber coordinates."
            )
        }
    }

    // CameraX writes captures to app-private cache; replace/delete immediately removes old temp files.
    fun onNameplatePhotoCaptured(newPath: String) {
        val oldPath = _uiState.value.nameplatePhotoPath
        if (oldPath != null && oldPath != newPath) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update { it.copy(nameplatePhotoPath = newPath) }
    }

    fun deleteNameplatePhoto() {
        val oldPath = _uiState.value.nameplatePhotoPath
        if (oldPath != null) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update { it.copy(nameplatePhotoPath = null) }
    }

    fun onVisitingCardPhotoCaptured(newPath: String) {
        val oldPath = _uiState.value.visitingCardPhotoPath
        if (oldPath != null && oldPath != newPath) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update { it.copy(visitingCardPhotoPath = newPath) }
    }

    fun deleteVisitingCardPhoto() {
        val oldPath = _uiState.value.visitingCardPhotoPath
        if (oldPath != null) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update { it.copy(visitingCardPhotoPath = null) }
    }

    fun clearCapturedPhotos() {
        _uiState.value.nameplatePhotoPath?.let { path -> runCatching { File(path).delete() } }
        _uiState.value.visitingCardPhotoPath?.let { path -> runCatching { File(path).delete() } }
        _uiState.update { it.copy(nameplatePhotoPath = null, visitingCardPhotoPath = null) }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(submitError = null, submitSuccessMessage = null) }
    }

    fun submitProposal() {
        val state = _uiState.value
        if (!state.canSubmit) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submitError = null, submitSuccessMessage = null) }

            val compressedTempFiles = mutableListOf<File>()
            try {
                val nameplateOriginal = File(state.nameplatePhotoPath!!)
                if (!nameplateOriginal.exists()) {
                    _uiState.update {
                        it.copy(isSubmitting = false, submitError = "Nameplate photo file is missing. Please retake.")
                    }
                    return@launch
                }

                val compressedNameplate = ImageCompressor.compressForUpload(appContext, nameplateOriginal.absolutePath)
                if (compressedNameplate.absolutePath != nameplateOriginal.absolutePath) {
                    compressedTempFiles += compressedNameplate
                }
                val nameplatePart = MultipartBody.Part.createFormData(
                    "nameplate_photo",
                    compressedNameplate.name,
                    compressedNameplate.asRequestBody("image/jpeg".toMediaType())
                )

                val visitingCardPart = state.visitingCardPhotoPath?.takeIf { it.isNotBlank() }?.let { cardPath ->
                    val cardOriginal = File(cardPath)
                    if (cardOriginal.exists()) {
                        val compressedCard = ImageCompressor.compressForUpload(appContext, cardOriginal.absolutePath)
                        if (compressedCard.absolutePath != cardOriginal.absolutePath) {
                            compressedTempFiles += compressedCard
                        }
                        MultipartBody.Part.createFormData(
                            "visiting_card_photo",
                            compressedCard.name,
                            compressedCard.asRequestBody("image/jpeg".toMediaType())
                        )
                    } else {
                        null
                    }
                }

                val fields = buildMultipartFields(state)
                val response = api.createDoctorProposal(
                    fields = fields,
                    nameplatePhoto = nameplatePart,
                    visitingCardPhoto = visitingCardPart
                )
                val body = response.body()

                if (response.isSuccessful && body?.success == true) {
                    // Clean up local captured photos once proposal is accepted by the server.
                    runCatching { nameplateOriginal.delete() }
                    state.visitingCardPhotoPath?.let { path -> runCatching { File(path).delete() } }

                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitSuccessMessage = body.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: "Doctor proposal submitted successfully."
                        )
                    }
                } else {
                    val errMsg = body?.message ?: parseError(
                        response.errorBody()?.string(),
                        "Submission failed (${response.code()})."
                    )
                    _uiState.update { it.copy(isSubmitting = false, submitError = errMsg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitError = e.message ?: "Network error while submitting doctor proposal."
                    )
                }
            } finally {
                compressedTempFiles.forEach { file ->
                    if (file.exists()) runCatching { file.delete() }
                }
            }
        }
    }

    private fun buildMultipartFields(state: CreateDoctorUiState): Map<String, RequestBody> {
        val textType = "text/plain".toMediaType()
        fun String.asTextBody(): RequestBody = toRequestBody(textType)

        val backendSpecializeDegrees = state.specializeDegrees
            .filterNot { it.equals(CreateDoctorDefaults.GENERAL_NONE_SPECIALIZED_DEGREE, ignoreCase = true) }
            .take(2)

        val map = linkedMapOf<String, RequestBody>(
            "full_name" to state.fullName.trim().asTextBody(),
            "phone_number" to state.phoneNumber.trim().asTextBody(),
            "is_qualified" to state.isQualified.toString().asTextBody(),
            "degree" to state.degree.trim().asTextBody(),
            "specialize_degrees" to backendSpecializeDegrees.joinToString(", ").asTextBody(),
            "specialty" to state.specialty.trim().asTextBody(),
            "designation" to state.designation.trim().asTextBody(),
            "doctor_class" to state.doctorClass.trim().asTextBody(),
            "chamber_type" to state.chamberType.trim().asTextBody(),
            "chamber_name" to state.chamberName.trim().asTextBody(),
            "chamber_address" to state.chamberAddress.trim().asTextBody(),
            "territory_id" to (state.selectedTerritoryId ?: 0).toString().asTextBody(),
            "visiting_shift" to state.visitingShift.trim().asTextBody(),
            "visiting_days" to gson.toJson(state.visitingDays).asTextBody(),
            "patients_per_day" to state.patientsPerDay.trim().asTextBody(),
            "chamber_category" to state.chamberCategory.trim().asTextBody(),
            "target_brands" to gson.toJson(
                state.targetBrands.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            ).asTextBody(),
            "gps_lat" to (state.gpsLat ?: 0.0).toString().asTextBody(),
            "gps_lng" to (state.gpsLng ?: 0.0).toString().asTextBody(),
            "gps_location_name" to state.gpsLocationName.asTextBody(),
            "gps_accuracy" to (state.gpsAccuracy ?: 0f).toString().asTextBody(),
            "gps_timestamp" to state.gpsTimestamp.asTextBody()
        )

        if (state.bmdcCode.isNotBlank()) map["bmdc_code"] = state.bmdcCode.trim().asTextBody()
        if (state.dobDayMonth.isNotBlank()) map["dob_day_month"] = state.dobDayMonth.asTextBody()
        if (state.marriageDayMonth.isNotBlank()) map["marriage_day_month"] = state.marriageDayMonth.asTextBody()
        if (state.gender.isNotBlank()) map["gender"] = state.gender.asTextBody()
        if (state.religion.isNotBlank()) map["religion"] = state.religion.asTextBody()
        if (state.morningInstitute.isNotBlank()) map["morning_institute"] = state.morningInstitute.asTextBody()
        if (state.existingDoctorId != null) map["existing_doctor_id"] = state.existingDoctorId.toString().asTextBody()
        if (state.chamberPhone.isNotBlank()) map["chamber_phone"] = state.chamberPhone.trim().asTextBody()
        if (state.workLocation.isNotBlank()) map["work_location"] = state.workLocation.trim().asTextBody()
        if (state.notes.isNotBlank()) map["notes"] = state.notes.trim().asTextBody()

        return map
    }

    private fun parseError(errorBody: String?, fallback: String): String {
        if (errorBody.isNullOrBlank()) return fallback
        return runCatching {
            gson.fromJson(errorBody, ApiErrorResponse::class.java)
                ?.message
                ?.takeIf { it.isNotBlank() }
                ?: fallback
        }.getOrDefault(fallback)
    }

    class Factory(
        private val api: PharmaDcrApi,
        private val sessionManager: SessionManager,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CreateDoctorViewModel(api, sessionManager, appContext.applicationContext) as T
        }
    }
}
