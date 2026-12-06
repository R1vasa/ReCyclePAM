package com.example.recycle.feature.catalog

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recycle.core.data.model.DropPoint
import com.example.recycle.core.data.model.WasteCategory
import com.example.recycle.core.data.model.WasteGroup
import com.example.recycle.core.data.remote.SupabaseProvider
import com.example.recycle.core.util.ImageCompressor
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.droppoint.DropPointRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Pemilik: Anggota 3
// FR-F3-01..03. State UI katalog memakai StateFlow (PRD Bagian 3).
class CatalogViewModel(
    private val repository: CatalogRepository,
    private val dropPointRepository: DropPointRepository
) : ViewModel() {

    // ---------- Daftar (FR-F3-02) ----------
    private val _categoriesState = MutableStateFlow<UiState<List<WasteCategory>>>(UiState.Idle)
    val categoriesState: StateFlow<UiState<List<WasteCategory>>> = _categoriesState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** null = chip "Semua". */
    private val _selectedGroup = MutableStateFlow<WasteGroup?>(null)
    val selectedGroup: StateFlow<WasteGroup?> = _selectedGroup.asStateFlow()

    /** Hasil pencarian + filter chip yang ditampilkan di grid. */
    val visibleCategories: StateFlow<List<WasteCategory>> =
        combine(_categoriesState, _searchQuery, _selectedGroup) { state, query, group ->
            val all = (state as? UiState.Success)?.data.orEmpty()
            all.filter { category ->
                (group == null || category.group == group) &&
                    (query.isBlank() || category.categoryName.contains(query.trim(), ignoreCase = true))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun loadCategories() {
        viewModelScope.launch {
            // Tampilkan loading layar penuh hanya jika belum ada data sama sekali.
            if (_categoriesState.value !is UiState.Success) _categoriesState.value = UiState.Loading
            _categoriesState.value = repository.getCategories().fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Gagal memuat katalog") }
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onGroupSelected(group: WasteGroup?) {
        _selectedGroup.value = group
    }

    // ---------- Detail ----------
    private val _detailState = MutableStateFlow<UiState<WasteCategory>>(UiState.Idle)
    val detailState: StateFlow<UiState<WasteCategory>> = _detailState.asStateFlow()

    /** Bank sampah yang menerima kelompok sampah kategori ini (data milik Anggota 2, hanya dibaca). */
    private val _acceptingDropPoints = MutableStateFlow<List<DropPoint>>(emptyList())
    val acceptingDropPoints: StateFlow<List<DropPoint>> = _acceptingDropPoints.asStateFlow()

    fun loadCategory(id: String) {
        viewModelScope.launch {
            _detailState.value = UiState.Loading
            repository.getCategory(id)
                .onSuccess { category ->
                    _detailState.value = UiState.Success(category)
                    loadAcceptingDropPoints(category.group)
                }
                .onFailure { _detailState.value = UiState.Error(it.message ?: "Gagal memuat kategori") }
        }
    }

    private suspend fun loadAcceptingDropPoints(group: WasteGroup) {
        // Gagal memuat lokasi tidak menggagalkan layar detail; bagian lokasi cukup disembunyikan.
        _acceptingDropPoints.value = dropPointRepository.getDaftarLokasi()
            .getOrDefault(emptyList())
            .filter { it.acceptedWaste.contains(group.label, ignoreCase = true) }
    }

    // ---------- Tambah / Edit (FR-F3-01, FR-F3-03) ----------
    private val _saveState = MutableStateFlow<UiState<WasteCategory>>(UiState.Idle)
    val saveState: StateFlow<UiState<WasteCategory>> = _saveState.asStateFlow()

    /**
     * Menyimpan kategori. [id] null = tambah baru, selain itu = edit.
     * [newImage] diisi jika pengguna memilih foto baru; foto dikompres (ImageCompressor bersama)
     * lalu diunggah dulu. Berikan applicationContext, bukan Activity.
     */
    fun saveCategory(
        id: String?,
        input: WasteCategory,
        newImage: Uri?,
        context: Context
    ) {
        if (_saveState.value is UiState.Loading) return
        viewModelScope.launch {
            _saveState.value = UiState.Loading

            var imageUrl = input.imageUrl
            if (newImage != null) {
                val uploaded = runCatching {
                    ImageCompressor.compressFromUri(context, newImage)
                        ?: error("gambar tidak dapat dibaca")
                }.mapCatching { bytes -> repository.uploadImage(bytes).getOrThrow() }

                imageUrl = uploaded.getOrElse {
                    _saveState.value = UiState.Error("Foto gagal diunggah: ${it.message}")
                    return@launch
                }
            }

            // updated_at diisi dari aplikasi karena kolom ini tidak punya default/trigger di database.
            val data = input.copy(id = null, createdAt = null, updatedAt = nowIsoUtc(), imageUrl = imageUrl)
            val result = if (id == null) repository.addCategory(data) else repository.updateCategory(id, data)
            _saveState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Gagal menyimpan kategori") }
            )
        }
    }

    fun resetSaveState() {
        _saveState.value = UiState.Idle
    }

    // ---------- Hapus (FR-F3-03) ----------
    private val _deleteState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val deleteState: StateFlow<UiState<Unit>> = _deleteState.asStateFlow()

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            _deleteState.value = UiState.Loading
            _deleteState.value = repository.deleteCategory(id).fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.message ?: "Gagal menghapus kategori") }
            )
        }
    }

    fun resetDeleteState() {
        _deleteState.value = UiState.Idle
    }

    private fun nowIsoUtc(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .format(java.util.Date())

    companion object {
        /** Factory default yang dipakai semua layar katalog. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CatalogViewModel(
                    repository = CatalogRepository(SupabaseProvider.catalogService),
                    dropPointRepository = DropPointRepository(SupabaseProvider.dropPointService)
                )
            }
        }
    }
}
