package com.example.recycle.feature.pickup

import android.util.Log
import com.example.recycle.core.data.local.SessionManager
import com.example.recycle.core.data.model.DropPoint
import com.example.recycle.core.data.model.PickupCategoryOption
import com.example.recycle.core.data.model.PickupRequest
import com.example.recycle.core.data.model.PickupStatus
import com.example.recycle.core.data.model.Profile
import com.example.recycle.core.data.remote.DropPointApiService
import com.example.recycle.core.data.remote.PickUpApiService
import com.example.recycle.core.data.remote.ProfileApiService
import com.example.recycle.core.data.remote.SupabaseProvider
import com.example.recycle.core.data.remote.errorMessage
import com.example.recycle.core.data.remote.toUserMessage
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.util.UUID

// Pemilik: Anggota 1
// CRUD pickup_requests + upload foto ke bucket pickup-photos.
// Hanya membaca waste_categories (Anggota 3), drop_points (Anggota 2), dan profiles (Bersama).

/** Satu pengajuan beserta data tampilan dari tabel lain. */
data class PickupItem(
    val request: PickupRequest,
    val categoryName: String? = null,
    val pricePerUnit: Int? = null,
    val unit: String? = null,
    val dropPointName: String? = null,
    val requesterName: String? = null,
    val requesterPhone: String? = null
) {
    val id: String get() = request.id

    /** Nomor singkat untuk ditampilkan, mis. "#3F2A9C1B". */
    val shortCode: String get() = "#" + request.id.take(8).uppercase()

    val displayCategory: String get() = categoryName ?: "Kategori tidak tersedia"
}

data class UploadedPhoto(val path: String, val url: String)

class PickupRepository(
    private val api: PickUpApiService = SupabaseProvider.pickupService,
    private val dropPointApi: DropPointApiService = SupabaseProvider.dropPointService,
    private val profileApi: ProfileApiService = SupabaseProvider.profileService
) {

    private fun currentUserId(): String =
        SessionManager.userId ?: throw PickupException(SESSION_ENDED)

    // ---------------- READ ----------------

    /** Warga: miliknya sendiri. Pengelola: seluruh pengajuan (FR-F1-02). */
    suspend fun getPickups(allUsers: Boolean): Result<List<PickupItem>> = safeCall {
        val filter = if (allUsers) null else "eq." + currentUserId()
        val list = api.getPickups(userIdFilter = filter).bodyOrThrow()
        enrich(list, includeRequester = allUsers)
    }

    suspend fun getPickup(id: String, includeRequester: Boolean): Result<PickupItem?> = safeCall {
        val request = api.getPickupById("eq.$id").bodyOrThrow().firstOrNull()
        request?.let { enrich(listOf(it), includeRequester).first() }
    }

    suspend fun getCategoryOptions(): Result<List<PickupCategoryOption>> = safeCall {
        api.getCategoryOptions().bodyOrThrow().filter { it.id.isNotBlank() && it.name.isNotBlank() }
    }

    /** Memakai DropPointApiService milik Anggota 2 (hanya baca). */
    suspend fun getDropPoints(): Result<List<DropPoint>> = safeCall {
        dropPointApi.getDropPoints().bodyOrThrow()
            .filter { !it.id.isNullOrBlank() }
            .sortedBy { it.name.lowercase() }
    }

    suspend fun getProfileAddress(): String? = runCatching {
        profileApi.getProfile(idFilter = "eq." + currentUserId(), select = "address")
            .bodyOrThrow().firstOrNull()?.address?.takeIf { it.isNotBlank() }
    }.getOrNull()

    /**
     * Gabungkan nama kategori, harga, bank sampah, dan (untuk Pengelola) nama pengaju.
     * Data pendukung yang gagal dimuat tidak membuat daftar utama gagal.
     */
    private suspend fun enrich(list: List<PickupRequest>, includeRequester: Boolean): List<PickupItem> {
        if (list.isEmpty()) return emptyList()

        val categories = runCatching { api.getCategoryOptions().bodyOrThrow() }
            .getOrDefault(emptyList()).associateBy { it.id }

        val dropPoints = if (list.any { it.dropPointId != null }) {
            runCatching { dropPointApi.getDropPoints().bodyOrThrow() }
                .getOrDefault(emptyList()).filter { it.id != null }.associateBy { it.id!! }
        } else emptyMap()

        val requesters: Map<String, Profile> = if (includeRequester) {
            val ids = list.map { it.userId }.distinct().joinToString(",")
            runCatching {
                profileApi.getProfile(idFilter = "in.($ids)", select = "id,full_name,phone").bodyOrThrow()
            }.getOrDefault(emptyList()).filter { it.id != null }.associateBy { it.id!! }
        } else emptyMap()

        return list.map { r ->
            val c = r.categoryId?.let(categories::get)
            val p = requesters[r.userId]
            PickupItem(
                request = r,
                categoryName = c?.name,
                pricePerUnit = c?.pricePerUnit,
                unit = c?.unit,
                dropPointName = r.dropPointId?.let { dropPoints[it]?.name },
                requesterName = p?.name?.takeIf { it.isNotBlank() },
                requesterPhone = p?.phone?.takeIf { it.isNotBlank() }
            )
        }
    }

    // ---------------- STORAGE ----------------

    /** Upload foto terkompres ke pickup-photos/{user_id}/{uuid}.jpg (PRD 5.2). */
    suspend fun uploadPhoto(bytes: ByteArray): Result<UploadedPhoto> = safeCall {
        val path = "${currentUserId()}/${UUID.randomUUID()}.jpg"
        val response = api.uploadPhoto(objectUrl(path), bytes.toRequestBody("image/jpeg".toMediaType()))
        if (!response.isSuccessful) {
            val raw = response.errorMessage()
            Log.e(TAG, "Upload foto gagal: HTTP ${response.code()} ${response.raw().request.url} -> $raw")
            throw PickupException(storageErrorMessage(response.code(), raw))
        }
        // URL request asli: <SUPABASE_URL>/storage/v1/object/pickup-photos/<path>
        val uploadedUrl = response.raw().request.url.toString()
        UploadedPhoto(path, uploadedUrl.replace("/storage/v1/object/", "/storage/v1/object/public/"))
    }

    suspend fun deletePhoto(path: String) {
        runCatching { api.deletePhoto(objectUrl(path)) }
    }

    /** Relatif terhadap <SUPABASE_URL>/rest/v1/ sehingga URL proyek cukup ada di SupabaseProvider. */
    private fun objectUrl(path: String) = "../../storage/v1/object/$BUCKET/$path"

    /** Terjemahkan error Storage Supabase menjadi pesan yang menunjukkan penyebabnya. */
    private fun storageErrorMessage(code: Int, raw: String): String {
        val r = raw.lowercase()
        return when {
            "bucket not found" in r ->
                "Bucket pickup-photos belum dibuat. Jalankan 005_pickup_requests.sql di Supabase."
            "row-level security" in r || "unauthorized" in r || code == 403 ->
                "Upload ditolak oleh policy Storage. Jalankan ulang 005_pickup_requests.sql (bagian Storage)."
            "jws" in r || "jwt" in r || code == 401 ->
                "Sesi login tidak valid untuk upload. Logout lalu masuk kembali."
            "mime" in r || "content type" in r ->
                "Format foto ditolak server. Gunakan foto JPG atau PNG."
            "too large" in r || "maximum allowed size" in r || code == 413 ->
                "Ukuran foto melebihi batas bucket (2 MB)."
            else -> "Upload gagal (HTTP $code): $raw"
        }
    }

    // ---------------- CREATE ----------------

    suspend fun createPickup(
        categoryId: String,
        dropPointId: String?,
        estimatedWeight: Double,
        pickupAddress: String,
        notes: String?,
        photoUrl: String
    ): Result<PickupRequest> = safeCall {
        // Semua kolom dikirim eksplisit (null tetap null) agar tidak bergantung pada default database.
        val json = JSONObject()
            .put("user_id", currentUserId())
            .put("category_id", categoryId)
            .put("drop_point_id", dropPointId?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .put("estimated_weight", estimatedWeight)
            .put("pickup_address", pickupAddress)
            .put("notes", notes ?: JSONObject.NULL)
            .put("photo_url", photoUrl)
            .put("status", PickupStatus.MENUNGGU)
        Log.d(TAG, "Kirim pengajuan: $json")
        api.createPickup(json.toString().toRequestBody("application/json".toMediaType()))
            .bodyOrThrow().firstOrNull() ?: throw PickupException("Pengajuan gagal disimpan. Coba lagi.")
    }

    // ---------------- UPDATE STATUS ----------------

    /** Warga: menunggu -> dibatalkan (FR-F1-03). Pengelola: status berikutnya (FR-F1-04). */
    suspend fun updateStatus(request: PickupRequest, newStatus: String): Result<PickupRequest> = safeCall {
        api.updateStatus(
            idFilter = "eq.${request.id}",
            statusFilter = "eq.${request.status}",
            fields = mapOf("status" to newStatus)
        ).bodyOrThrow().firstOrNull()
            ?: throw PickupException("Status pengajuan sudah berubah. Muat ulang halaman ini.")
    }

    // ---------------- Helper ----------------

    private fun <T> Response<T>.bodyOrThrow(): T {
        if (!isSuccessful) {
            Log.e(TAG, "HTTP ${code()} ${raw().request.method} ${raw().request.url}")
            if (code() == 401) throw PickupException(SESSION_ENDED)
            throw PickupException(errorMessage())
        }
        return body() ?: throw PickupException("Respons kosong dari server.")
    }

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: PickupException) {
        Result.failure(e)
    } catch (e: Exception) {
        Log.e(TAG, "Permintaan gagal: ${e.javaClass.simpleName}: ${e.message}", e)
        Result.failure(PickupException(e.toUserMessage(), e))
    }

    companion object {
        const val BUCKET = "pickup-photos"
        private const val TAG = "PickupRepository"
        const val SESSION_ENDED = "Sesi berakhir. Silakan masuk kembali."
    }
}

class PickupException(message: String, cause: Throwable? = null) : Exception(message, cause)
