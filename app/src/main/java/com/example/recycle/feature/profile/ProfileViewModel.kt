package com.example.recycle.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recycle.core.data.model.Profile
import com.example.recycle.core.util.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Pemilik: Bersama
// FR-PROF-01: lihat & ubah profil. Dipakai layar Profil (tab 4), Edit Profil, dan sapaan Beranda.

data class ProfileUiState(
    val profile: UiState<Profile> = UiState.Loading,
    val stats: ProfileStats? = null
) {
    val data: Profile? get() = (profile as? UiState.Success)?.data
}

data class EditProfileErrors(
    val name: String? = null,
    val phone: String? = null,
    val address: String? = null
) {
    val hasAny: Boolean get() = name != null || phone != null || address != null
}

data class EditProfileUiState(
    val original: Profile? = null,
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val errors: EditProfileErrors = EditProfileErrors(),
    val save: UiState<Unit> = UiState.Idle
) {
    val isLoaded: Boolean get() = original != null
    val isSaving: Boolean get() = save is UiState.Loading
    val isDirty: Boolean
        get() = original != null && (
            name.trim() != original.name ||
                phone.trim() != original.phone.orEmpty() ||
                address.trim() != original.address.orEmpty()
            )
}

/** Pesan lintas layar, mis. "Profil berhasil disimpan." tampil di layar Profil setelah kembali. */
object ProfileMessages {
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun post(text: String) { _message.value = text }
    fun consume() { _message.value = null }
}

class ProfileViewModel(
    private val repository: ProfileRepository = ProfileRepository()
) : ViewModel() {

    // ---------------- Profil + statistik ----------------

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun loadProfile(showLoading: Boolean = false) {
        viewModelScope.launch {
            val hasData = _state.value.profile is UiState.Success
            if (!hasData || showLoading) _state.update { it.copy(profile = UiState.Loading) }
            repository.getMyProfile()
                .onSuccess { p -> _state.update { it.copy(profile = UiState.Success(p)) } }
                .onFailure { e ->
                    if (!hasData || showLoading) {
                        _state.update { it.copy(profile = UiState.Error(e.message ?: LOAD_ERROR)) }
                    }
                }
        }
        viewModelScope.launch {
            repository.getStats().onSuccess { s -> _state.update { it.copy(stats = s) } }
        }
    }

    // ---------------- Edit profil ----------------

    private val _edit = MutableStateFlow(EditProfileUiState())
    val edit: StateFlow<EditProfileUiState> = _edit.asStateFlow()

    fun prepareEdit() {
        if (_edit.value.isLoaded) return
        viewModelScope.launch {
            repository.getMyProfile()
                .onSuccess { p ->
                    _edit.value = EditProfileUiState(
                        original = p,
                        name = p.name,
                        email = p.email,
                        phone = p.phone.orEmpty(),
                        address = p.address.orEmpty()
                    )
                }
                .onFailure { e -> _edit.update { it.copy(save = UiState.Error(e.message ?: LOAD_ERROR)) } }
        }
    }

    fun onNameChange(v: String) = _edit.update { it.copy(name = v.take(60), errors = it.errors.copy(name = null)) }

    fun onPhoneChange(v: String) {
        val cleaned = v.filter { it.isDigit() || it == '+' || it == '-' || it == ' ' }.take(18)
        _edit.update { it.copy(phone = cleaned, errors = it.errors.copy(phone = null)) }
    }

    fun onAddressChange(v: String) =
        _edit.update { it.copy(address = v.take(200), errors = it.errors.copy(address = null)) }

    fun save() {
        val s = _edit.value
        if (s.isSaving || !s.isLoaded) return
        val name = s.name.trim()
        val phone = s.phone.trim()
        val address = s.address.trim()
        val errors = EditProfileErrors(
            name = when {
                name.isEmpty() -> "Masukkan nama lengkap"
                name.length < 3 -> "Nama minimal 3 karakter"
                else -> null
            },
            phone = when {
                phone.isEmpty() -> "Masukkan nomor telepon"
                !PHONE_RE.matches(phone) -> "Gunakan nomor ponsel aktif, contoh: 0812-3456-7890"
                else -> null
            },
            address = when {
                address.isEmpty() -> "Masukkan alamat lengkap"
                address.length < 15 -> "Alamat terlalu singkat. Lengkapi dengan RT/RW dan kelurahan."
                else -> null
            }
        )
        if (errors.hasAny) {
            _edit.update { it.copy(errors = errors, save = UiState.Idle) }
            return
        }
        viewModelScope.launch {
            _edit.update { it.copy(errors = errors, save = UiState.Loading) }
            repository.updateProfile(name, phone, address)
                .onSuccess { updated ->
                    ProfileMessages.post("Profil berhasil disimpan.")
                    _edit.update { it.copy(original = updated, save = UiState.Success(Unit)) }
                }
                .onFailure { e ->
                    _edit.update { it.copy(save = UiState.Error(e.message ?: SAVE_ERROR)) }
                }
        }
    }

    companion object {
        private val PHONE_RE = Regex("""^(\+62|0)8[0-9\- ]{7,14}$""")
        const val LOAD_ERROR = "Data belum dapat dimuat. Periksa koneksi lalu coba lagi."
        const val SAVE_ERROR = "Profil gagal disimpan. Periksa koneksi lalu coba lagi."
    }
}

/** "Rina Wulandari" -> "RW"; "rina" -> "RI". */
fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}
