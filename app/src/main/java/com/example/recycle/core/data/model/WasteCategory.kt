package com.example.recycle.core.data.model

import com.google.gson.annotations.SerializedName

// Pemilik: Anggota 3
// Data class tabel waste_categories. Juga dibaca Anggota 1 untuk dropdown.
// Kolom PRD v1.1 Bagian 5.1, ditambah waste_group & image_url (002_waste_categories.sql)
// untuk desain Figma. Semua parameter punya nilai default agar Gson bisa membuat objek
// dengan aman. Nilai null tidak ikut dikirim oleh Gson, jadi id dan created_at dibiarkan
// null saat insert & update (diisi otomatis oleh database).
data class WasteCategory(
    val id: String? = null,
    @SerializedName("category_name")
    val categoryName: String = "",
    /** Label [WasteGroup] yang dipilih pengelola. null untuk baris lama yang belum diisi. */
    @SerializedName("waste_group")
    val wasteGroup: String? = null,
    /** Harga dalam Rupiah per [unit]. */
    @SerializedName("price_per_unit")
    val pricePerUnit: Int = 0,
    /** "kg" atau "pcs". */
    val unit: String = UNIT_KG,
    val description: String? = null,
    /** URL publik foto di bucket catalog-images. null atau "" = tanpa foto. */
    @SerializedName("image_url")
    val imageUrl: String? = null,
    @SerializedName("created_at")
    val createdAt: String? = null,
    @SerializedName("updated_at")
    val updatedAt: String? = null
) {
    /**
     * Kelompok sampah. Memakai pilihan pengelola (kolom waste_group) jika ada; untuk baris
     * lama yang kolomnya masih kosong, ditebak dari nama kategori.
     */
    val group: WasteGroup
        get() = wasteGroup?.takeIf { it.isNotBlank() }?.let(WasteGroup::fromLabel)
            ?: WasteGroup.fromName(categoryName)

    companion object {
        const val UNIT_KG = "kg"
        const val UNIT_PCS = "pcs"
    }
}

/** Kelompok sampah untuk chip filter, label kartu, ikon, dropdown form, dan "Cara menyiapkan". */
enum class WasteGroup(val label: String, private val keywords: List<String>) {
    PLASTIK("Plastik", listOf("plastik", "pet", "pp", "hdpe", "ldpe", "pvc", "kresek", "galon", "ember", "sedotan", "styrofoam")),
    KERTAS("Kertas", listOf("kertas", "kardus", "karton", "koran", "hvs", "majalah", "buku", "duplex", "dus")),
    LOGAM("Logam", listOf("logam", "besi", "kaleng", "aluminium", "alumunium", "tembaga", "kuningan", "seng", "baja", "metal")),
    KACA("Kaca", listOf("kaca", "beling")),
    ELEKTRONIK("Elektronik", listOf("elektronik", "kabel", "baterai", "aki", "laptop", "ponsel", "hp", "charger")),
    ORGANIK("Organik", listOf("organik", "jelantah", "minyak", "daun", "kompos")),
    LAINNYA("Lainnya", emptyList());

    companion object {
        // KACA dicek lebih dulu agar "Botol Kaca" tidak dianggap plastik.
        private val matchOrder: List<WasteGroup> by lazy { listOf(KACA) + entries.filter { it != KACA } }

        /** Dari label yang tersimpan, mis. "Plastik". Label tak dikenal menjadi LAINNYA. */
        fun fromLabel(label: String?): WasteGroup =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: LAINNYA

        /** Tebakan dari kata utuh di [name], tidak peka huruf besar/kecil. */
        fun fromName(name: String?): WasteGroup {
            val words = name.orEmpty().lowercase().split(Regex("[^a-z0-9]+")).toSet()
            return matchOrder.firstOrNull { group -> group.keywords.any { it in words } } ?: LAINNYA
        }
    }
}
