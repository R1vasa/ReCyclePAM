package com.example.recycle.feature.profile

import com.example.recycle.core.data.local.SessionManager
import com.example.recycle.core.data.model.PickupStatus
import com.example.recycle.core.data.model.Profile
import com.example.recycle.core.data.remote.PickUpApiService
import com.example.recycle.core.data.remote.ProfileApiService
import com.example.recycle.core.data.remote.SupabaseProvider
import com.example.recycle.core.data.remote.errorMessage
import com.example.recycle.core.data.remote.toUserMessage
import kotlinx.coroutines.CancellationException
import retrofit2.Response

// Pemilik: Bersama
// Baca/ubah profiles (FR-PROF-01) + ringkasan setoran dari pickup_requests (hanya baca).

/** Statistik kartu profil (Figma): jumlah pengajuan, yang selesai, dan total kg disetor. */
data class ProfileStats(
    val total: Int = 0,
    val done: Int = 0,
    val doneKg: Double = 0.0
)

class ProfileRepository(
    private val api: ProfileApiService = SupabaseProvider.profileService,
    private val pickupApi: PickUpApiService = SupabaseProvider.pickupService
) {

    private fun currentUserId(): String =
        SessionManager.userId ?: throw IllegalStateException(SESSION_ENDED)

    suspend fun getMyProfile(): Result<Profile> = safeCall {
        api.getProfile("eq." + currentUserId()).bodyOrThrow().firstOrNull()
            ?: throw IllegalStateException("Profil tidak ditemukan.")
    }

    /** Hitung dari pengajuan milik sendiri; pengajuan dibatalkan tidak dihitung. */
    suspend fun getStats(): Result<ProfileStats> = safeCall {
        val list = pickupApi.getPickups(
            userIdFilter = "eq." + currentUserId(),
            select = "status,estimated_weight"
        ).bodyOrThrow()
        val active = list.filter { it.status != PickupStatus.DIBATALKAN }
        val done = active.filter { it.status == PickupStatus.SELESAI }
        ProfileStats(total = active.size, done = done.size, doneKg = done.sumOf { it.estimatedWeight })
    }

    /** Hanya full_name, phone, address yang boleh diubah (role & email dikunci database). */
    suspend fun updateProfile(name: String, phone: String, address: String): Result<Profile> = safeCall {
        api.updateProfile(
            idFilter = "eq." + currentUserId(),
            fields = mapOf("full_name" to name, "phone" to phone, "address" to address)
        ).bodyOrThrow().firstOrNull() ?: throw IllegalStateException("Profil gagal disimpan. Coba lagi.")
    }

    private fun <T> Response<T>.bodyOrThrow(): T {
        if (!isSuccessful) {
            if (code() == 401) throw IllegalStateException(SESSION_ENDED)
            throw IllegalStateException(errorMessage())
        }
        return body() ?: throw IllegalStateException("Respons kosong dari server.")
    }

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalStateException) {
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(IllegalStateException(e.toUserMessage(), e))
    }

    companion object {
        const val SESSION_ENDED = "Sesi berakhir. Silakan masuk kembali."
    }
}
