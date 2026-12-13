package com.pharmadcr.app.ui.doctors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pharmadcr.app.data.local.db.DoctorEntity
import com.pharmadcr.app.data.repository.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

// Manages doctor list and instant search filtering from local data
class DoctorsViewModel(
    syncRepository: SyncRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Filters doctors by name, specialty, chamber address, or BMDC reg no
    val filteredDoctors: StateFlow<List<DoctorEntity>> = combine(
        syncRepository.doctorsFlow,
        _searchQuery
    ) { doctors, query ->
        val term = query.trim()
        if (term.isEmpty()) {
            doctors
        } else {
            doctors.filter { doc ->
                doc.fullName.contains(term, ignoreCase = true) ||
                        (doc.specialty?.contains(term, ignoreCase = true) == true) ||
                        (doc.chamberAddress?.contains(term, ignoreCase = true) == true) ||
                        (doc.bmdcRegNo?.contains(term, ignoreCase = true) == true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    class Factory(private val syncRepository: SyncRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DoctorsViewModel(syncRepository) as T
        }
    }
}
