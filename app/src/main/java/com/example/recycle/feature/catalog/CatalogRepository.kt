package com.example.recycle.feature.catalog

import com.example.recycle.core.data.model.WasteCategory
import com.example.recycle.core.data.remote.CatalogApiService
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.util.UUID

// Pemilik: Anggota 3
// CRUD waste_categories + unggah foto ke bucket catalog-images.
class CatalogRepository(
    private val apiService: CatalogApiService
) {
    suspend fun getCategories(): Result<List<WasteCategory>> = safeCall("memuat katalog") {
        val response = apiService.getCategories()
        response.orFailure { it ?: emptyList() }
    }

    suspend fun getCategory(id: String): Result<WasteCategory> = safeCall("memuat kategori") {
        apiService.getCategoryById("eq.$id").orFailure { list ->
            list?.firstOrNull() ?: throw NoSuchElementException("Kategori tidak ditemukan")
        }
    }

    suspend fun addCategory(category: WasteCategory): Result<WasteCategory> = safeCall("menambah kategori") {
        apiService.addCategory(category).orFailure(conflictMessage = DUPLICATE_NAME) { list ->
            list?.firstOrNull() ?: throw IllegalStateException("Data kosong dari server")
        }
    }

    suspend fun updateCategory(id: String, category: WasteCategory): Result<WasteCategory> =
        safeCall("memperbarui kategori") {
            apiService.updateCategory("eq.$id", category).orFailure(conflictMessage = DUPLICATE_NAME) { list ->
                // List kosong berarti RLS menolak (akun bukan pengelola) atau id tidak ada.
                list?.firstOrNull() ?: throw IllegalStateException(
                    "Kategori tidak dapat diperbarui. Pastikan akun Anda berperan pengelola."
                )
            }
        }

    /**
     * FR-F3-03: kategori yang sudah dipakai pickup_requests ditolak database
     * (FK ON DELETE RESTRICT, HTTP 409), lalu ditampilkan sebagai pesan yang jelas.
     */
    suspend fun deleteCategory(id: String): Result<Unit> = safeCall("menghapus kategori") {
        apiService.deleteCategory("eq.$id").orFailure(conflictMessage = USED_BY_PICKUP) { list ->
            if (list.isNullOrEmpty()) throw IllegalStateException(
                "Kategori tidak dapat dihapus. Pastikan akun Anda berperan pengelola."
            )
        }
    }

    /** Mengunggah JPEG yang sudah dikompres, lalu mengembalikan URL publiknya. */
    suspend fun uploadImage(jpegBytes: ByteArray): Result<String> = safeCall("mengunggah foto") {
        val path = "${UUID.randomUUID()}.jpg"
        val body = jpegBytes.toRequestBody("image/jpeg".toMediaType())
        val response = apiService.uploadImage("../../storage/v1/object/$BUCKET/$path", body)
        response.orFailure {
            // Ambil https://<project>.supabase.co dari request yang barusan dikirim.
            val origin = response.raw().request.url.resolve("/").toString().trimEnd('/')
            "$origin/storage/v1/object/public/$BUCKET/$path"
        }
    }

    private inline fun <T> safeCall(action: String, block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e // jangan menelan pembatalan coroutine (mis. layar ditutup)
        } catch (e: java.io.IOException) {
            Result.failure(Exception("Data belum dapat dimuat. Periksa koneksi lalu coba lagi."))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Gagal $action"))
        }

    private inline fun <B, T> Response<B>.orFailure(
        conflictMessage: String = "Data bentrok dengan data lain.",
        map: (B?) -> T
    ): T {
        if (!isSuccessful) {
            val reason = when (code()) {
                401, 403 -> "Akses ditolak. Hanya pengelola yang dapat mengubah katalog."
                409 -> conflictMessage
                else -> "Error ${code()}: ${serverMessage() ?: message()}"
            }
            throw IllegalStateException(reason)
        }
        return map(body())
    }

    /** Pesan dari Supabase di body error, mis. {"message":"new row violates row-level security policy"}. */
    private fun <B> Response<B>.serverMessage(): String? = runCatching {
        val text = errorBody()?.string().orEmpty()
        Regex("\"(message|msg|error_description)\"\\s*:\\s*\"([^\"]+)\"").find(text)?.groupValues?.get(2)
    }.getOrNull()

    companion object {
        const val BUCKET = "catalog-images"
        private const val DUPLICATE_NAME = "Nama kategori sudah ada. Gunakan nama lain."
        private const val USED_BY_PICKUP =
            "Kategori ini sudah dipakai oleh pengajuan penjemputan, sehingga tidak dapat dihapus."
    }
}
