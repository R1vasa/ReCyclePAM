package com.example.recycle.core.data.remote

import com.example.recycle.core.data.model.PickupCategoryOption
import com.example.recycle.core.data.model.PickupRequest
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

// Pemilik: Anggota 1
// Tabel pickup_requests (rest/v1/pickup_requests) + upload foto ke bucket pickup-photos.
// Filter memakai format PostgREST, contoh: "eq.<uuid>".
interface PickUpApiService {

    /** userIdFilter = null → semua pengajuan (Pengelola; tetap dibatasi RLS). */
    @GET("pickup_requests")
    suspend fun getPickups(
        @Query("user_id") userIdFilter: String? = null,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<PickupRequest>>

    @GET("pickup_requests")
    suspend fun getPickupById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*"
    ): Response<List<PickupRequest>>

    /**
     * Body berupa JSON mentah agar kolom bernilai null (drop_point_id, notes) tetap dikirim
     * sebagai null. Gson membuang field null, sehingga database memakai default kolomnya.
     */
    @POST("pickup_requests")
    suspend fun createPickup(
        @Body body: RequestBody
    ): Response<List<PickupRequest>>

    /**
     * Ubah status. statusFilter berisi status lama ("eq.menunggu") agar perubahan
     * ditolak bila status di server sudah berubah lebih dulu.
     */
    @PATCH("pickup_requests")
    suspend fun updateStatus(
        @Query("id") idFilter: String,
        @Query("status") statusFilter: String,
        @Body fields: Map<String, String>
    ): Response<List<PickupRequest>>

    /** Hanya dibaca untuk dropdown jenis sampah (tabel milik Anggota 3). */
    @GET("waste_categories")
    suspend fun getCategoryOptions(
        @Query("select") select: String = "id,category_name,price_per_unit,unit",
        @Query("order") order: String = "category_name.asc"
    ): Response<List<PickupCategoryOption>>

    /**
     * Supabase Storage. url relatif terhadap base URL Retrofit (<SUPABASE_URL>/rest/v1/),
     * contoh: "../../storage/v1/object/pickup-photos/<user_id>/<uuid>.jpg".
     */
    @POST
    suspend fun uploadPhoto(
        @Url url: String,
        @Body image: RequestBody
    ): Response<ResponseBody>

    @DELETE
    suspend fun deletePhoto(
        @Url url: String
    ): Response<ResponseBody>
}
