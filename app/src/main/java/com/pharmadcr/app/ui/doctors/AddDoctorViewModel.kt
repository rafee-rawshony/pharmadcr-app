package com.pharmadcr.app.ui.doctors

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.local.db.DoctorEntity
import com.pharmadcr.app.data.local.db.DoctorTaskEntity
import com.pharmadcr.app.data.repository.DoctorRepository
import com.pharmadcr.app.data.repository.SyncRepository
import com.pharmadcr.app.util.GpsReading
import com.pharmadcr.app.util.LocationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.MonthDay

object DoctorFormOptions {
    val DEGREES = listOf("MBBS", "BDS")

    const val NONE_MBBS_LABEL = "None (General Practitioner)"
    const val NONE_BDS_LABEL = "None (General Dental Surgeon)"

    val MBBS_SPECIALTIES = listOf(
        NONE_MBBS_LABEL,
        "Medicine",
        "Cardiology",
        "Pediatrics",
        "Gynecology & Obstetrics",
        "General Surgery",
        "Orthopedics",
        "Dermatology",
        "Neurology",
        "Gastroenterology",
        "Nephrology",
        "Endocrinology",
        "Pulmonology",
        "ENT",
        "Ophthalmology",
        "Psychiatry",
        "Urology",
        "Oncology",
        "Physical Medicine & Rehabilitation",
        "Hematology",
        "Rheumatology"
    )

    val BDS_SPECIALTIES = listOf(
        NONE_BDS_LABEL,
        "Orthodontics",
        "Oral & Maxillofacial Surgery",
        "Prosthodontics",
        "Conservative Dentistry & Endodontics",
        "Periodontology",
        "Pediatric Dentistry",
        "Oral Pathology"
    )

    val DOCTOR_CLASSES = listOf("A Class", "B Class")

    val DIVISIONS = listOf(
        "Dhaka",
        "Chattogram",
        "Rajshahi",
        "Khulna",
        "Barishal",
        "Sylhet",
        "Rangpur",
        "Mymensingh"
    )

    val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun specialtiesForDegree(degree: String): List<String> {
        return if (degree == "BDS") BDS_SPECIALTIES else MBBS_SPECIALTIES
    }

    fun defaultSpecialtyForDegree(degree: String): String {
        return if (degree == "BDS") NONE_BDS_LABEL else NONE_MBBS_LABEL
    }
}

data class AddDoctorUiState(
    val selectedTaskId: Int? = null,
    // Basic Info (Dr. prefix is fixed in UI)
    val fullName: String = "",
    val bmdcRegNo: String = "",
    val degree: String = "MBBS",
    val selectedSpecialty: String = DoctorFormOptions.NONE_MBBS_LABEL,
    val doctorClass: String = "B Class", // Locked auto-selection: B Class for None, A Class for any specialty
    // Structured Chamber Address
    val division: String = "",
    val district: String = "",
    val thana: String = "",
    val streetAddress: String = "",
    val hospitalName: String = "",
    val visitingDaysHours: String = "",
    // Direct Chamber GPS
    val isFetchingGps: Boolean = false,
    val gpsReading: GpsReading? = null,
    val gpsError: String? = null,
    // Nameplate Photo
    val nameplatePhotoPath: String? = null,
    // Personal & Assistant Details
    val mobile: String = "",
    val assistantName: String = "",
    val assistantMobile: String = "",
    val dobDay: String = "",
    val dobMonth: String = "",
    val anniversaryDay: String = "",
    val anniversaryMonth: String = "",
    // Submission State
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class AddDoctorViewModel(
    syncRepository: SyncRepository,
    private val doctorRepository: DoctorRepository,
    private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddDoctorUiState())
    val uiState: StateFlow<AddDoctorUiState> = _uiState.asStateFlow()

    private val existingDoctors: StateFlow<List<DoctorEntity>> = syncRepository.doctorsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pendingTasks: StateFlow<List<DoctorTaskEntity>> = syncRepository.doctorTasksFlow
        .map { tasks -> tasks.filter { !it.status.equals("COMPLETED", ignoreCase = true) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allTasks: StateFlow<List<DoctorTaskEntity>> = syncRepository.doctorTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun resetForm() {
        _uiState.value.nameplatePhotoPath?.let { path ->
            runCatching { File(path).delete() }
        }
        _uiState.value = AddDoctorUiState()
    }

    fun selectTask(taskId: Int?) {
        _uiState.update { it.copy(selectedTaskId = taskId) }
    }

    // Automatically converts small letters to CAPITAL LETTERS and strips duplicate "DR."
    fun onFullNameChange(value: String) {
        val cleaned = value
            .uppercase()
            .removePrefix("DR. ")
            .removePrefix("DR.")
        _uiState.update { it.copy(fullName = cleaned, errorMessage = null) }
    }

    fun onBmdcRegNoChange(value: String) {
        _uiState.update { it.copy(bmdcRegNo = value.uppercase(), errorMessage = null) }
    }

    // Updates dependent specialty list and resets category to B Class
    fun onDegreeChange(degree: String) {
        val defaultSpec = DoctorFormOptions.defaultSpecialtyForDegree(degree)
        _uiState.update {
            it.copy(
                degree = degree,
                selectedSpecialty = defaultSpec,
                doctorClass = "B Class",
                errorMessage = null
            )
        }
    }

    // Auto-selects B Class when None is chosen, or A Class when any specialty is chosen
    fun onSpecialtyChange(specialtyLabel: String) {
        val autoClass = if (specialtyLabel.startsWith("None")) "B Class" else "A Class"
        _uiState.update {
            it.copy(
                selectedSpecialty = specialtyLabel,
                doctorClass = autoClass,
                errorMessage = null
            )
        }
    }

    fun onDivisionChange(value: String) {
        _uiState.update { it.copy(division = value, errorMessage = null) }
    }

    fun onDistrictChange(value: String) {
        _uiState.update { it.copy(district = value, errorMessage = null) }
    }

    fun onThanaChange(value: String) {
        _uiState.update { it.copy(thana = value, errorMessage = null) }
    }

    fun onStreetAddressChange(value: String) {
        _uiState.update { it.copy(streetAddress = value, errorMessage = null) }
    }

    fun onHospitalNameChange(value: String) {
        _uiState.update { it.copy(hospitalName = value) }
    }

    fun onVisitingDaysHoursChange(value: String) {
        _uiState.update { it.copy(visitingDaysHours = value) }
    }

    fun onMobileChange(value: String) {
        _uiState.update { it.copy(mobile = value) }
    }

    fun onAssistantNameChange(value: String) {
        _uiState.update { it.copy(assistantName = value) }
    }

    fun onAssistantMobileChange(value: String) {
        _uiState.update { it.copy(assistantMobile = value) }
    }

    fun onDobDayChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(2)
        _uiState.update { it.copy(dobDay = digitsOnly, errorMessage = null) }
    }

    fun onDobMonthChange(value: String) {
        _uiState.update { it.copy(dobMonth = value, errorMessage = null) }
    }

    fun onAnniversaryDayChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(2)
        _uiState.update { it.copy(anniversaryDay = digitsOnly, errorMessage = null) }
    }

    fun onAnniversaryMonthChange(value: String) {
        _uiState.update { it.copy(anniversaryMonth = value, errorMessage = null) }
    }

    fun onNameplatePhotoCaptured(newPath: String) {
        val oldPath = _uiState.value.nameplatePhotoPath
        if (oldPath != null && oldPath != newPath) {
            runCatching { File(oldPath).delete() }
        }
        _uiState.update { it.copy(nameplatePhotoPath = newPath, errorMessage = null) }
    }

    fun captureChamberGps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingGps = true, gpsError = null, errorMessage = null) }
            val reading = LocationHelper.getCurrentLocation(appContext)
            if (reading == null) {
                _uiState.update {
                    it.copy(
                        isFetchingGps = false,
                        gpsError = "Could not capture GPS. Turn on Location and retry."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isFetchingGps = false,
                        gpsReading = reading,
                        gpsError = null
                    )
                }
            }
        }
    }

    fun setGpsPermissionDenied() {
        _uiState.update {
            it.copy(
                isFetchingGps = false,
                gpsError = "Location permission is required to capture chamber GPS."
            )
        }
    }

    fun submitDoctor(onSuccess: (String) -> Unit) {
        val s = _uiState.value

        val dobResult = parseDayMonthToDummyLeapDate(s.dobDay, s.dobMonth, "Date of Birth")
        if (dobResult.isFailure) {
            _uiState.update { it.copy(errorMessage = dobResult.exceptionOrNull()?.message) }
            return
        }

        val anniversaryResult = parseDayMonthToDummyLeapDate(
            s.anniversaryDay,
            s.anniversaryMonth,
            "Anniversary Date"
        )
        if (anniversaryResult.isFailure) {
            _uiState.update { it.copy(errorMessage = anniversaryResult.exceptionOrNull()?.message) }
            return
        }

        val validationError = when {
            s.fullName.isBlank() -> "Doctor's full name is required."
            s.bmdcRegNo.isBlank() -> "BMDC registration number is required."
            s.division.isBlank() -> "Please select a Division."
            s.district.isBlank() -> "District / City is required."
            s.thana.isBlank() -> "Thana / Area is required."
            s.streetAddress.isBlank() -> "House / Road / Chamber address is required."
            s.gpsReading == null -> "Please capture the chamber GPS location."
            s.nameplatePhotoPath.isNullOrBlank() -> "Please capture the chamber nameplate photo."
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        // Instant local duplicate check by unique BMDC Reg No (works offline too)
        val cleanBmdc = s.bmdcRegNo.trim().uppercase()
        val duplicateDoctor = existingDoctors.value.firstOrNull {
            it.bmdcRegNo?.trim()?.equals(cleanBmdc, ignoreCase = true) == true
        }
        if (duplicateDoctor != null) {
            _uiState.update {
                it.copy(
                    errorMessage = "Doctor with BMDC $cleanBmdc already exists (${duplicateDoctor.fullName})."
                )
            }
            return
        }

        val gps = s.gpsReading!!
        val photoPath = s.nameplatePhotoPath!!

        val backendSpecialty = when (s.selectedSpecialty) {
            DoctorFormOptions.NONE_MBBS_LABEL -> "General Practitioner"
            DoctorFormOptions.NONE_BDS_LABEL -> "General Dental Surgeon"
            else -> s.selectedSpecialty
        }
        val backendDoctorType = if (s.doctorClass == "A Class") "CATEGORY_A" else "CATEGORY_B"
        val combinedChamberAddress = listOf(
            s.streetAddress.trim(),
            s.thana.trim(),
            s.district.trim(),
            "${s.division.trim()} Division"
        ).filter { it.isNotBlank() }.joinToString(", ")

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            val result = doctorRepository.submitNewDoctor(
                taskId = s.selectedTaskId,
                bmdcRegNo = cleanBmdc,
                title = "Dr.",
                fullName = s.fullName.trim().uppercase(),
                degree = s.degree,
                specialty = backendSpecialty,
                doctorType = backendDoctorType,
                dob = dobResult.getOrNull(),
                anniversaryDate = anniversaryResult.getOrNull(),
                mobile = s.mobile,
                assistantName = s.assistantName,
                assistantMobile = s.assistantMobile,
                hospitalName = s.hospitalName,
                chamberAddress = combinedChamberAddress,
                chamberLat = gps.latitude,
                chamberLng = gps.longitude,
                visitingDaysHours = s.visitingDaysHours,
                nameplatePhotoPath = photoPath
            )

            if (result.isSuccess) {
                _uiState.value = AddDoctorUiState()
                onSuccess(result.getOrDefault("New doctor request submitted for approval"))
            } else {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to submit doctor"
                    )
                }
            }
        }
    }

    private fun parseDayMonthToDummyLeapDate(
        dayText: String,
        monthName: String,
        fieldLabel: String
    ): Result<String?> {
        val cleanDay = dayText.trim()
        val cleanMonth = monthName.trim()

        if (cleanDay.isEmpty() && cleanMonth.isEmpty()) {
            return Result.success(null)
        }
        if (cleanDay.isEmpty() || cleanMonth.isEmpty()) {
            return Result.failure(Exception("Please enter both Date and Month for $fieldLabel."))
        }

        val day = cleanDay.toIntOrNull()
            ?: return Result.failure(Exception("Invalid date for $fieldLabel."))
        val monthIndex = DoctorFormOptions.MONTHS.indexOf(cleanMonth) + 1
        if (monthIndex <= 0) {
            return Result.failure(Exception("Invalid month for $fieldLabel."))
        }

        return try {
            MonthDay.of(monthIndex, day)
            Result.success("2000-%02d-%02d".format(monthIndex, day))
        } catch (_: Exception) {
            Result.failure(Exception("$day $cleanMonth is not a valid calendar date."))
        }
    }

    class Factory(
        private val syncRepository: SyncRepository,
        private val doctorRepository: DoctorRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddDoctorViewModel(
                syncRepository = syncRepository,
                doctorRepository = doctorRepository,
                appContext = appContext.applicationContext
            ) as T
        }
    }
}
