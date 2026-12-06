package com.example.recycle.feature.pickup

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.recycle.core.data.model.DropPoint
import com.example.recycle.core.data.model.PickupCategoryOption
import com.example.recycle.core.data.model.PickupStatus
import com.example.recycle.core.util.ImageCompressor
import com.example.recycle.core.util.UiState
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Pemilik: Anggota 1
// FR-F1-01..04. Satu ViewModel untuk Riwayat, Form, Detail, dan Sukses
// (tiap layar memakai instance sendiri lewat viewModel()).

const val FILTER_ALL = "semua"

// =====================================================================
// UI STATE
// =====================================================================

data class PickupListUiState(
    val items: UiState<List<PickupItem>> = UiState.Loading,
    val filter: String = FILTER_ALL
) {
    private val all: List<PickupItem> get() = (items as? UiState.Success)?.data.orEmpty()

    val visible: List<PickupItem>
        get() = if (filter == FILTER_ALL) all else all.filter { it.request.status == filter }

    val totalCount: Int get() = all.size

    fun count(f: String): Int = if (f == FILTER_ALL) all.size else all.count { it.request.status == f }
}

enum class PhotoStatus { UPLOADING, DONE, FAILED }

data class PickupPhoto(
    val uri: Uri,
    val name: String,
    val status: PhotoStatus,
    val sizeBytes: Long? = null,
    val url: String? = null,
    val path: String? = null,
    /** Alasan gagal unggah (ditampilkan di bawah nama file). */
    val errorMessage: String? = null
)

data class PickupFormErrors(
    val photo: String? = null,
    val category: String? = null,
    val weight: String? = null,
    val address: String? = null,
    val dropPoint: String? = null
) {
    val hasAny: Boolean get() = listOf(photo, category, weight, address, dropPoint).any { it != null }
}

data class PickupFormUiState(
    val categories: UiState<List<PickupCategoryOption>> = UiState.Loading,
    val dropPoints: List<DropPoint> = emptyList(),
    val dropPointsLoaded: Boolean = false,
    val presetCategoryId: String? = null,
    val categoryId: String? = null,
    val dropPointId: String? = null,
    val weight: String = "",
    val address: String = "",
    val profileAddress: String = "",
    val notes: String = "",
    val photo: PickupPhoto? = null,
    val errors: PickupFormErrors = PickupFormErrors(),
    /** Success berisi id pengajuan baru. */
    val submit: UiState<String> = UiState.Idle,
    val snackMessage: String? = null
) {
    val categoryList: List<PickupCategoryOption> get() = (categories as? UiState.Success)?.data.orEmpty()
    val selectedCategory: PickupCategoryOption? get() = categoryList.firstOrNull { it.id == categoryId }
    val weightValue: Double? get() = weight.replace(',', '.').toDoubleOrNull()
    val isSubmitting: Boolean get() = submit is UiState.Loading

    /** Ada isian yang akan hilang bila form ditutup (memicu dialog "Buang pengajuan?"). */
    val isDirty: Boolean
        get() = weight.isNotBlank() || notes.isNotBlank() || photo != null || dropPointId != null ||
            (categoryId != null && categoryId != presetCategoryId) || address != profileAddress
}

data class PickupDetailUiState(
    val item: UiState<PickupItem?> = UiState.Loading,
    val isUpdating: Boolean = false,
    val message: String? = null,
    /** true setelah Warga berhasil membatalkan → layar kembali ke Setor Sampah. */
    val cancelled: Boolean = false
)

/** Pesan lintas layar, mis. snackbar "Pengajuan jemput dibatalkan." di daftar Setor Sampah. */
object PickupMessages {
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun post(text: String) { _message.value = text }
    fun consume() { _message.value = null }
}

// =====================================================================
// VIEWMODEL
// =====================================================================

class PickupViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PickupRepository()

    // ------------------------- RIWAYAT (FR-F1-02) -------------------------

    private val _list = MutableStateFlow(PickupListUiState())
    val list: StateFlow<PickupListUiState> = _list.asStateFlow()

    fun loadPickups(isPengelola: Boolean, showLoading: Boolean = false) {
        viewModelScope.launch {
            val hasData = _list.value.items is UiState.Success
            if (!hasData || showLoading) _list.update { it.copy(items = UiState.Loading) }
            repository.getPickups(allUsers = isPengelola)
                .onSuccess { data -> _list.update { it.copy(items = UiState.Success(data)) } }
                .onFailure { e ->
                    // Gagal refresh diam-diam bila data lama masih ada.
                    if (!hasData || showLoading) {
                        _list.update { it.copy(items = UiState.Error(e.message ?: LOAD_ERROR)) }
                    }
                }
        }
    }

    fun setFilter(filter: String) = _list.update { it.copy(filter = filter) }

    // ------------------------- FORM (FR-F1-01) -------------------------

    private val _form = MutableStateFlow(PickupFormUiState())
    val form: StateFlow<PickupFormUiState> = _form.asStateFlow()
    private var formPrepared = false
    private var uploadJob: Job? = null

    fun prepareForm(presetCategoryId: String?) {
        if (formPrepared) return
        formPrepared = true
        _form.update { it.copy(presetCategoryId = presetCategoryId, categoryId = presetCategoryId) }
        loadCategories()
        viewModelScope.launch {
            repository.getDropPoints()
                .onSuccess { dp -> _form.update { it.copy(dropPoints = dp, dropPointsLoaded = true) } }
                .onFailure { _form.update { it.copy(dropPointsLoaded = true) } }
        }
        viewModelScope.launch {
            val address = repository.getProfileAddress().orEmpty()
            _form.update { s ->
                s.copy(profileAddress = address, address = s.address.ifBlank { address })
            }
        }
    }

    fun loadCategories() {
        viewModelScope.launch {
            _form.update { it.copy(categories = UiState.Loading) }
            repository.getCategoryOptions()
                .onSuccess { list ->
                    _form.update { s ->
                        s.copy(
                            categories = UiState.Success(list),
                            categoryId = s.categoryId?.takeIf { id -> list.any { it.id == id } }
                        )
                    }
                }
                .onFailure { e -> _form.update { it.copy(categories = UiState.Error(e.message ?: LOAD_ERROR)) } }
        }
    }

    fun onCategoryChange(id: String) =
        _form.update { it.copy(categoryId = id, errors = it.errors.copy(category = null)) }

    fun onDropPointChange(id: String) =
        _form.update { it.copy(dropPointId = id, errors = it.errors.copy(dropPoint = null)) }

    fun onWeightChange(value: String) {
        val cleaned = value.filter { it.isDigit() || it == ',' || it == '.' }
        if (cleaned.count { it == ',' || it == '.' } > 1 || cleaned.length > 6) return
        _form.update { it.copy(weight = cleaned, errors = it.errors.copy(weight = null)) }
    }

    fun onAddressChange(value: String) =
        _form.update { it.copy(address = value, errors = it.errors.copy(address = null)) }

    fun useProfileAddress() =
        _form.update { it.copy(address = it.profileAddress, errors = it.errors.copy(address = null)) }

    fun onNotesChange(value: String) = _form.update { it.copy(notes = value.take(MAX_NOTES)) }

    fun onSnackShown() = _form.update { it.copy(snackMessage = null) }

    fun onPhotoError(message: String) =
        _form.update { it.copy(errors = it.errors.copy(photo = message)) }

    /** Foto dari kamera/galeri: cek format & ukuran, lalu langsung dikompres dan diunggah. */
    fun onPhotoPicked(uri: Uri, nameHint: String? = null) {
        val resolver = getApplication<Application>().contentResolver
        val mime = resolver.getType(uri)
        if (mime != null && !mime.startsWith("image/")) {
            onPhotoError("Format tidak didukung. Gunakan foto JPG atau PNG.")
            return
        }
        var name: String? = nameHint
        var size: Long? = null
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val s = c.getColumnIndex(OpenableColumns.SIZE)
                        if (name == null && n >= 0) name = c.getString(n)
                        if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
                    }
                }
        }
        if ((size ?: 0L) > MAX_SOURCE_BYTES) {
            onPhotoError("Ukuran foto maksimal 10 MB.")
            return
        }
        discardUploadedPhoto()
        val photo = PickupPhoto(uri = uri, name = name ?: "foto_sampah.jpg", status = PhotoStatus.UPLOADING)
        _form.update { it.copy(photo = photo, errors = it.errors.copy(photo = null)) }
        startUpload(photo)
    }

    fun retryUpload() {
        val photo = _form.value.photo?.copy(status = PhotoStatus.UPLOADING, errorMessage = null) ?: return
        _form.update { it.copy(photo = photo, errors = it.errors.copy(photo = null)) }
        startUpload(photo)
    }

    fun removePhoto() {
        discardUploadedPhoto()
        _form.update { it.copy(photo = null) }
    }

    private fun startUpload(photo: PickupPhoto) {
        uploadJob?.cancel()
        uploadJob = viewModelScope.launch {
            val bytes = ImageCompressor.compressFromUri(getApplication<Application>(), photo.uri)
            if (bytes == null) {
                setPhotoFailed(photo, "Foto tidak dapat dibaca/dikompres. Pilih foto lain.")
                return@launch
            }
            repository.uploadPhoto(bytes)
                .onSuccess { uploaded ->
                    if (_form.value.photo?.uri != photo.uri) {
                        repository.deletePhoto(uploaded.path) // foto sudah diganti/dihapus
                        return@onSuccess
                    }
                    _form.update {
                        it.copy(
                            photo = photo.copy(
                                status = PhotoStatus.DONE,
                                sizeBytes = bytes.size.toLong(),
                                url = uploaded.url,
                                path = uploaded.path
                            )
                        )
                    }
                }
                .onFailure { e -> setPhotoFailed(photo, e.message) }
        }
    }

    private fun setPhotoFailed(photo: PickupPhoto, reason: String?) {
        if (_form.value.photo?.uri == photo.uri) {
            _form.update {
                it.copy(photo = photo.copy(status = PhotoStatus.FAILED, errorMessage = reason ?: UPLOAD_ERROR))
            }
        }
    }

    /** Hapus foto yang sudah terunggah tapi batal dipakai, agar Storage tidak menumpuk. */
    private fun discardUploadedPhoto() {
        uploadJob?.cancel()
        val path = _form.value.photo?.path ?: return
        viewModelScope.launch { repository.deletePhoto(path) }
    }

    fun submit() {
        val s = _form.value
        if (s.isSubmitting) return

        val w = s.weightValue
        val errors = PickupFormErrors(
            photo = when (s.photo?.status) {
                null -> "Unggah foto sampah terlebih dahulu."
                PhotoStatus.UPLOADING -> "Tunggu hingga foto selesai diunggah."
                PhotoStatus.FAILED -> "Foto gagal diunggah. Coba unggah ulang."
                PhotoStatus.DONE -> null
            },
            category = if (s.selectedCategory == null) "Pilih jenis sampah" else null,
            weight = when {
                s.weight.isBlank() -> "Masukkan perkiraan berat sampah"
                w == null || w <= 0.0 -> "Berat harus lebih dari 0 kg"
                w > MAX_WEIGHT_KG -> "Maksimal 100 kg per penjemputan"
                else -> null
            },
            address = when {
                s.address.isBlank() -> "Masukkan alamat penjemputan"
                s.address.trim().length < MIN_ADDRESS -> "Alamat terlalu singkat. Lengkapi dengan RT/RW dan kelurahan."
                else -> null
            },
            dropPoint = if (s.dropPointId.isNullOrBlank()) "Pilih bank sampah tujuan" else null
        )
        if (errors.hasAny) {
            _form.update {
                it.copy(errors = errors, submit = UiState.Idle, snackMessage = "Lengkapi data yang ditandai terlebih dahulu.")
            }
            return
        }

        viewModelScope.launch {
            _form.update { it.copy(errors = errors, submit = UiState.Loading) }
            repository.createPickup(
                categoryId = s.selectedCategory!!.id,
                dropPointId = s.dropPointId,
                estimatedWeight = w!!,
                pickupAddress = s.address.trim(),
                notes = s.notes.trim().ifBlank { null },
                photoUrl = s.photo!!.url!!
            )
                .onSuccess { created -> _form.update { it.copy(submit = UiState.Success(created.id)) } }
                .onFailure { e -> _form.update { it.copy(submit = UiState.Error(e.message ?: SUBMIT_ERROR)) } }
        }
    }

    // ------------------------- DETAIL, BATAL, UBAH STATUS -------------------------

    private val _detail = MutableStateFlow(PickupDetailUiState())
    val detail: StateFlow<PickupDetailUiState> = _detail.asStateFlow()

    fun loadDetail(id: String, isPengelola: Boolean, showLoading: Boolean = true) {
        viewModelScope.launch {
            if (showLoading) _detail.update { it.copy(item = UiState.Loading) }
            repository.getPickup(id, includeRequester = isPengelola)
                .onSuccess { item -> _detail.update { it.copy(item = UiState.Success(item)) } }
                .onFailure { e ->
                    if (showLoading) _detail.update { it.copy(item = UiState.Error(e.message ?: LOAD_ERROR)) }
                }
        }
    }

    /** Warga membatalkan (FR-F1-03) atau Pengelola memajukan status (FR-F1-04). */
    fun changeStatus(newStatus: String, isPengelola: Boolean) {
        val current = (_detail.value.item as? UiState.Success)?.data ?: return
        if (_detail.value.isUpdating) return
        viewModelScope.launch {
            _detail.update { it.copy(isUpdating = true) }
            repository.updateStatus(current.request, newStatus)
                .onSuccess { updated ->
                    if (newStatus == PickupStatus.DIBATALKAN) {
                        PickupMessages.post("Pengajuan jemput dibatalkan.")
                        _detail.update {
                            it.copy(
                                isUpdating = false,
                                item = UiState.Success(current.copy(request = updated)),
                                cancelled = true
                            )
                        }
                        return@onSuccess
                    }
                    _detail.update {
                        it.copy(
                            isUpdating = false,
                            item = UiState.Success(current.copy(request = updated)),
                            message = if (newStatus == PickupStatus.DIBATALKAN) "Pengajuan jemput dibatalkan."
                            else "Status diperbarui: ${PickupStatus.label(newStatus)}."
                        )
                    }
                }
                .onFailure { e ->
                    _detail.update { it.copy(isUpdating = false, message = e.message ?: UPDATE_ERROR) }
                    loadDetail(current.id, isPengelola, showLoading = false)
                }
        }
    }

    fun onDetailMessageShown() = _detail.update { it.copy(message = null) }

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCleared() {
        // Form ditutup tanpa dikirim → foto yang sempat diunggah dihapus dari Storage.
        val f = _form.value
        val path = f.photo?.path
        if (f.submit !is UiState.Success && path != null) {
            GlobalScope.launch(Dispatchers.IO) { repository.deletePhoto(path) }
        }
        super.onCleared()
    }

    companion object {
        const val MAX_NOTES = 200
        const val MAX_WEIGHT_KG = 100.0
        const val MIN_ADDRESS = 15
        const val MAX_SOURCE_BYTES = 10L * 1024 * 1024
        const val LOAD_ERROR = "Data belum dapat dimuat. Periksa koneksi lalu coba lagi."
        const val SUBMIT_ERROR = "Pengajuan gagal dikirim. Periksa koneksi lalu coba lagi."
        const val UPLOAD_ERROR = "Foto gagal diunggah. Periksa koneksi lalu coba lagi."
        const val UPDATE_ERROR = "Status gagal diperbarui. Periksa koneksi lalu coba lagi."
    }
}
