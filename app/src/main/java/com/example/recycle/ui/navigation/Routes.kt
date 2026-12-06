package com.example.recycle.ui.navigation

// Pemilik: Bersama
// Daftar route semua layar.
object Routes{
    val splash = "Splash"
    val login = "Login"
    val register = "Register"
    val main = "Main"

    // Anggota 2 — Direktori Bank Sampah. Setiap layar wajib punya route unik.
    val dropPointDetail = "drop_points/detail/{id}"
    val dropPointForm = "drop_points/form"

    /** id berupa uuid (String), sesuai kolom drop_points.id. */
    fun dropPointDetail(id: String) = "drop_points/detail/$id"
    fun dropPointEdit(id: String) = "drop_points/form?id=$id"

    // Bersama — Profil.
    val profileEdit = "profile/edit"

    // Anggota 1 — Pengajuan Jemput Limbah.
    val pickupForm = "pickup/form?categoryId={categoryId}"
    val pickupDetail = "pickup/detail/{id}"
    val pickupSuccess = "pickup/success/{id}"

    /** categoryId opsional: isi untuk "Ajukan Lagi" dengan jenis sampah yang sama. */
    fun pickupForm(categoryId: String? = null) =
        if (categoryId == null) "pickup/form" else "pickup/form?categoryId=$categoryId"
    fun pickupDetail(id: String) = "pickup/detail/$id"
    fun pickupSuccess(id: String) = "pickup/success/$id"

    // Anggota 4 — Edukasi & Tips Daur Ulang.
    val educationHub = "education_hub"
    val articleList = "article_list"
    val articleDetail = "article_detail/{articleId}"
    val articleForm = "article_form"
    val articleEdit = "article_form?articleId={articleId}"

    fun articleDetail(articleId: String) = "article_detail/$articleId"
    fun articleEdit(articleId: String) = "article_form?articleId=$articleId"

    // Anggota 3 — Katalog Harga Limbah.
    val catalog = "catalog"
    val catalogDetail = "catalog/detail/{id}"
    /** Satu rute untuk tambah (tanpa id) dan edit (dengan id). */
    val catalogForm = "catalog/form?id={id}"
    val catalogAdd = "catalog/form"

    fun catalogDetail(id: String) = "catalog/detail/$id"
    fun catalogEdit(id: String) = "catalog/form?id=$id"
}
