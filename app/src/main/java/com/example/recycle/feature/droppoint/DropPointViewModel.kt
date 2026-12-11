package com.example.recycle.feature.droppoint

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recycle.core.data.model.DropPoint
import com.example.recycle.core.util.UiState
import com.example.recycle.core.util.distanceInKilometers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

data class DropPointUiState(
    val daftarLokasi: List<DropPoint> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "",
    val userLatitude: Double? = null,
    val userLongitude: Double? = null,
    val hasAttemptedLocationPermission: Boolean = false,
    val saveState: UiState<DropPoint> = UiState.Idle,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class DropPointViewModel(
    private val repository: DropPointRepository
) : ViewModel() {

    private var semuaLokasi: List<DropPoint> = emptyList()

    private val _uiState = MutableStateFlow(DropPointUiState())
    val uiState: StateFlow<DropPointUiState> = _uiState.asStateFlow()

    init {
        fetchDaftarLokasi()
    }

    fun fetchDaftarLokasi() {
        viewModelScope.launch { muatDaftarLokasi() }
    }

    private suspend fun muatDaftarLokasi() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        try {
            repository.getDaftarLokasi()
                .onSuccess { data ->
                    semuaLokasi = data
                    perbaruiDaftarLokasi()
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(errorMessage = exception.message ?: "Gagal memuat data lokasi")
                    }
                }
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun updateUserLocation(lat: Double, lng: Double) {
        _uiState.update { it.copy(userLatitude = lat, userLongitude = lng) }
        perbaruiDaftarLokasi()
    }

    fun clearUserLocation() {
        _uiState.update { it.copy(userLatitude = null, userLongitude = null) }
        perbaruiDaftarLokasi()
    }

    fun markLocationPermissionAttempted() {
        _uiState.update { it.copy(hasAttemptedLocationPermission = true) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        perbaruiDaftarLokasi()
    }

    fun onCategorySelected(category: String) {
        _uiState.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) "" else category)
        }
        perbaruiDaftarLokasi()
    }

    private fun perbaruiDaftarLokasi() {
        val state = _uiState.value
        val filtered = semuaLokasi.filter { dropPoint ->
            val cocokPencarian = state.searchQuery.isBlank() ||
                dropPoint.name.contains(state.searchQuery, ignoreCase = true) ||
                dropPoint.address.contains(state.searchQuery, ignoreCase = true)

            val cocokKategori = when (state.selectedCategory) {
                "" -> true
                "Buka sekarang" -> isSedangBuka(dropPoint.operatingHours)
                else -> dropPoint.acceptedWaste.contains(state.selectedCategory, ignoreCase = true)
            }
            cocokPencarian && cocokKategori
        }

        val sorted = if (state.userLatitude != null && state.userLongitude != null) {
            filtered.sortedWith(
                compareBy<DropPoint> { hitungJarakKm(it) ?: Double.POSITIVE_INFINITY }
                    .thenBy { it.name.lowercase(Locale.ROOT) }
            )
        } else {
            filtered.sortedBy { it.name.lowercase(Locale.ROOT) }
        }
        _uiState.update { it.copy(daftarLokasi = sorted) }
    }

    fun hitungJarakKm(dropPoint: DropPoint): Double? {
        val state = _uiState.value
        val uLat = state.userLatitude ?: return null
        val uLng = state.userLongitude ?: return null
        val dLat = dropPoint.latitude ?: return null
        val dLng = dropPoint.longitude ?: return null
        return distanceInKilometers(uLat, uLng, dLat, dLng)
    }

    fun isSedangBuka(operatingHours: String): Boolean {
        val match = Regex("""(\d{2})[.:](\d{2})\s*[-–]\s*(\d{2})[.:](\d{2})""")
            .find(operatingHours) ?: return false
        val values = match.groupValues.drop(1).map { it.toIntOrNull() ?: return false }
        val (jamBuka, menitBuka, jamTutup, menitTutup) = values
        if (jamBuka !in 0..23 || jamTutup !in 0..24 || menitBuka !in 0..59 || menitTutup !in 0..59) {
            return false
        }

        val buka = jamBuka * 60 + menitBuka
        val tutup = jamTutup * 60 + menitTutup
        val sekarang = Calendar.getInstance()
        val menitSekarang = sekarang.get(Calendar.HOUR_OF_DAY) * 60 + sekarang.get(Calendar.MINUTE)
        return menitSekarang in buka until tutup
    }

    fun resetSaveState() {
        _uiState.update { it.copy(saveState = UiState.Idle) }
    }

    fun tambahLokasi(dropPoint: DropPoint) {
        simpanLokasi { repository.addDaftarLokasi(dropPoint) }
    }

    fun updateLokasi(id: String, dropPoint: DropPoint) {
        simpanLokasi { repository.updateLokasi(id, dropPoint) }
    }

    private fun simpanLokasi(save: suspend () -> Result<DropPoint>) {
        if (_uiState.value.saveState is UiState.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(saveState = UiState.Loading) }
            try {
                save()
                    .onSuccess { saved ->
                        _uiState.update { it.copy(saveState = UiState.Success(saved)) }
                        muatDaftarLokasi()
                    }
                    .onFailure { exception ->
                        _uiState.update {
                            it.copy(saveState = UiState.Error(exception.message ?: "Gagal menyimpan lokasi"))
                        }
                    }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(saveState = UiState.Error(exception.message ?: "Gagal menyimpan lokasi"))
                }
            }
        }
    }

    fun hapusLokasi(id: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.deleteLokasi(id)
                    .onSuccess {
                        muatDaftarLokasi()
                        onSuccess()
                    }
                    .onFailure { exception ->
                        _uiState.update {
                            it.copy(errorMessage = exception.message ?: "Gagal menghapus lokasi")
                        }
                    }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    companion object {
        fun provideFactory(repository: DropPointRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { DropPointViewModel(repository) }
            }
    }
}
