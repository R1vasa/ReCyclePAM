package com.example.recycle.core.data.model

import com.google.gson.annotations.SerializedName

// Pemilik: Anggota 1
// Data class tabel pickup_requests (PRD v1.1 Bagian 5.1).
data class PickupRequest(
    val id: String = "",
    @SerializedName("user_id")
    val userId: String = "",
    @SerializedName("category_id")
    val categoryId: String? = null,
    @SerializedName("drop_point_id")
    val dropPointId: String? = null,
    @SerializedName("estimated_weight")
    val estimatedWeight: Double = 0.0,
    @SerializedName("pickup_address")
    val pickupAddress: String = "",
    val notes: String? = null,
    @SerializedName("photo_url")
    val photoUrl: String = "",
    /** menunggu | dijemput | selesai | dibatalkan (lihat [PickupStatus]). */
    val status: String = PickupStatus.MENUNGGU,
    @SerializedName("created_at")
    val createdAt: String? = null,
    @SerializedName("updated_at")
    val updatedAt: String? = null
)

/** Body INSERT. id, status, created_at, updated_at diisi database. Field null tidak dikirim Gson. */
data class NewPickupRequest(
    @SerializedName("user_id")
    val userId: String,
    @SerializedName("category_id")
    val categoryId: String,
    @SerializedName("drop_point_id")
    val dropPointId: String?,
    @SerializedName("estimated_weight")
    val estimatedWeight: Double,
    @SerializedName("pickup_address")
    val pickupAddress: String,
    val notes: String?,
    @SerializedName("photo_url")
    val photoUrl: String,
    /** Dikirim eksplisit agar tidak bergantung pada default kolom di database. */
    val status: String = PickupStatus.MENUNGGU
)

/**
 * Kolom waste_categories yang dibaca Anggota 1 untuk dropdown jenis sampah.
 * Sengaja terpisah dari WasteCategory (milik Anggota 3) agar file mereka tidak tersentuh.
 */
data class PickupCategoryOption(
    val id: String = "",
    @SerializedName("category_name")
    val name: String = "",
    @SerializedName("price_per_unit")
    val pricePerUnit: Int? = null,
    val unit: String? = null
)

object PickupStatus {
    const val MENUNGGU = "menunggu"
    const val DIJEMPUT = "dijemput"
    const val SELESAI = "selesai"
    const val DIBATALKAN = "dibatalkan"

    val ALL = listOf(MENUNGGU, DIJEMPUT, SELESAI, DIBATALKAN)

    /** "menunggu" -> "Menunggu" untuk tampilan. */
    fun label(status: String): String = status.replaceFirstChar { it.uppercase() }

    /** Urutan ubah status oleh Pengelola (FR-F1-04): menunggu -> dijemput -> selesai. */
    fun next(status: String): String? = when (status) {
        MENUNGGU -> DIJEMPUT
        DIJEMPUT -> SELESAI
        else -> null
    }
}
