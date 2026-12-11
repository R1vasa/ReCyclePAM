package com.example.recycle.feature.droppoint

import com.example.recycle.core.data.model.DropPoint
import com.example.recycle.core.data.remote.DropPointApiService
import kotlinx.coroutines.CancellationException
import java.io.IOException

// Pemilik: Anggota 2
// CRUD drop_points.
class DropPointRepository(
    private val apiService: DropPointApiService
) {
    suspend fun getDaftarLokasi(): Result<List<DropPoint>> = safeCall {
        val response = apiService.getDropPoints()
        if (response.isSuccessful) {
            response.body().orEmpty()
        } else {
            throw IllegalStateException("Error ${response.code()}: ${response.message()}")
        }
    }

    suspend fun addDaftarLokasi(dropPoint: DropPoint): Result<DropPoint> = safeCall {
        val response = apiService.addDropPoints(dropPoint)
        if (!response.isSuccessful) {
            throw IllegalStateException("Gagal menambah lokasi: ${response.code()} ${response.message()}")
        }
        response.body()?.firstOrNull()
            ?: throw IllegalStateException("Data kosong dari server")
    }

    suspend fun updateLokasi(id: String, dropPoint: DropPoint): Result<DropPoint> = safeCall {
        val response = apiService.updateDropPoints("eq.$id", dropPoint)
        if (!response.isSuccessful) {
            throw IllegalStateException("Gagal update lokasi: ${response.code()} ${response.message()}")
        }
        response.body()?.firstOrNull()
            ?: throw IllegalStateException("Data kosong dari server")
    }

    suspend fun deleteLokasi(id: String): Result<Unit> = safeCall {
        val response = apiService.deleteDropPoints("eq.$id")
        if (response.isSuccessful) {
            Unit
        } else {
            throw IllegalStateException("Gagal menghapus lokasi: ${response.code()} ${response.message()}")
        }
    }

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (exception: CancellationException) {
        // Pembatalan harus tetap menghentikan coroutine, bukan berubah menjadi UI error.
        throw exception
    } catch (exception: IOException) {
        Result.failure(IOException("Data belum dapat dimuat. Periksa koneksi lalu coba lagi.", exception))
    } catch (exception: Exception) {
        Result.failure(exception)
    }
}
