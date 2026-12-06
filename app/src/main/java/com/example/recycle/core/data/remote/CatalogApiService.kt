package com.example.recycle.core.data.remote

import com.example.recycle.core.data.model.WasteCategory
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

// Pemilik: Anggota 3
// Endpoint Supabase untuk tabel waste_categories dan bucket catalog-images.
interface CatalogApiService {
    @GET("waste_categories")
    suspend fun getCategories(
        @Query("select") select: String = "*",
        @Query("order") order: String = "category_name.asc"
    ): Response<List<WasteCategory>>

    /** Filter PostgREST: idFilter = "eq.<uuid>". */
    @GET("waste_categories")
    suspend fun getCategoryById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*"
    ): Response<List<WasteCategory>>

    @POST("waste_categories")
    suspend fun addCategory(
        @Body category: WasteCategory
    ): Response<List<WasteCategory>>

    @PATCH("waste_categories")
    suspend fun updateCategory(
        @Query("id") idFilter: String,
        @Body category: WasteCategory
    ): Response<List<WasteCategory>>

    /** Mengembalikan baris yang terhapus; list kosong berarti tidak ada yang terhapus (mis. ditolak RLS). */
    @DELETE("waste_categories")
    suspend fun deleteCategory(
        @Query("id") idFilter: String
    ): Response<List<WasteCategory>>

    /**
     * Unggah gambar ke Supabase Storage. Base URL Retrofit mengarah ke /rest/v1/, jadi
     * [url] diisi path relatif "../../storage/v1/object/<bucket>/<nama-file>"
     * agar tidak perlu mengubah SupabaseProvider (file bersama).
     * x-upsert "false": nama file selalu UUID baru, jadi tidak perlu menimpa. Upsert butuh
     * izin SELECT di storage.objects, yang tidak diberikan, sehingga Storage menjawab 400.
     */
    @POST
    suspend fun uploadImage(
        @Url url: String,
        @Body image: RequestBody,
        @Header("x-upsert") upsert: String = "false"
    ): Response<Unit>
}
