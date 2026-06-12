package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.RecordEntity
import com.example.data.RecordRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface Screen {
    object Main : Screen
    data class AddEdit(val recordId: Long?) : Screen
}

data class Stats(
    val apartmentsCount: Int = 0,
    val localsCount: Int = 0,
    val maintenanceCount: Int = 0
)

class ParkingViewModel(private val repository: RecordRepository) : ViewModel() {

    // All records reactively
    val allRecords: StateFlow<List<RecordEntity>> = repository.allRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Derived reactive stats
    val stats: StateFlow<Stats> = allRecords.map { list ->
        Stats(
            apartmentsCount = list.count { it.category == "Aparcamiento" },
            localsCount = list.count { it.category == "Local" },
            maintenanceCount = list.count { it.category == "Mantenimiento" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Stats())

    // Search queries
    private val _parkingQuery = MutableStateFlow("")
    val parkingQuery = _parkingQuery.asStateFlow()

    private val _localQuery = MutableStateFlow("")
    val localQuery = _localQuery.asStateFlow()

    private val _maintenanceQuery = MutableStateFlow("")
    val maintenanceQuery = _maintenanceQuery.asStateFlow()

    // Search results (Flows matching the queries)
    val parkingResults: StateFlow<List<RecordEntity>> = combine(allRecords, parkingQuery) { records, query ->
        if (query.isBlank()) emptyList() else {
            records.filter { it.category == "Aparcamiento" && it.number.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localResults: StateFlow<List<RecordEntity>> = combine(allRecords, localQuery) { records, query ->
        if (query.isBlank()) emptyList() else {
            records.filter { it.category == "Local" && it.number.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val maintenanceResults: StateFlow<List<RecordEntity>> = combine(allRecords, maintenanceQuery) { records, query ->
        if (query.isBlank()) emptyList() else {
            records.filter { it.category == "Mantenimiento" && it.number.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Screen state
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Main)
    val currentScreen = _currentScreen.asStateFlow()

    fun setParkingQuery(query: String) {
        _parkingQuery.value = query
    }

    fun setLocalQuery(query: String) {
        _localQuery.value = query
    }

    fun setMaintenanceQuery(query: String) {
        _maintenanceQuery.value = query
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun insertRecord(record: RecordEntity) {
        viewModelScope.launch {
            repository.insert(record)
        }
    }

    fun updateRecord(record: RecordEntity) {
        viewModelScope.launch {
            repository.update(record)
        }
    }

    fun deleteRecord(record: RecordEntity) {
        viewModelScope.launch {
            repository.delete(record)
        }
    }

    fun clearSearchQueries() {
        _parkingQuery.value = ""
        _localQuery.value = ""
        _maintenanceQuery.value = ""
    }
}

class ParkingViewModelFactory(private val repository: RecordRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ParkingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ParkingViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
