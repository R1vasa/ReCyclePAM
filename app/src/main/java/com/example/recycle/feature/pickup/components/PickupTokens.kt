package com.example.recycle.feature.pickup.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Hardware
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.WineBar
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.recycle.ui.theme.BackgroundLight
import com.example.recycle.ui.theme.ErrorRed
import com.example.recycle.ui.theme.ErrorSurface
import com.example.recycle.ui.theme.InfoSurface
import com.example.recycle.ui.theme.OutlineLight
import com.example.recycle.ui.theme.Primary200
import com.example.recycle.ui.theme.Primary700
import com.example.recycle.ui.theme.Primary800
import com.example.recycle.ui.theme.Primary900
import com.example.recycle.ui.theme.SurfaceGreen
import com.example.recycle.ui.theme.TextPrimary
import com.example.recycle.ui.theme.TextSecondary
import com.example.recycle.ui.theme.WarningSurface
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

// Pemilik: Anggota 1
// Warna mengambil dari ui/theme (Bersama); yang belum ada di tema diambil dari Figma ReCycle.
internal object Rc {
    val P900 = Primary900
    val P800 = Primary800
    val P700 = Primary700
    val P200 = Primary200
    val P100 = Color(0xFFC8E6C9)
    val SGreen = SurfaceGreen
    val Info = InfoSurface
    val InfoInk = Color(0xFF0D47A1)
    val Amber = WarningSurface
    val AmberInk = Color(0xFF6D4C00)
    val ErrS = ErrorSurface
    val Err = ErrorRed
    val Bg = BackgroundLight
    val Outline = OutlineLight
    val Outline2 = Color(0xFFC3C8BC)
    val Ink = TextPrimary
    val Ink2 = TextSecondary
    val Ink3 = Color(0xFF73796E)
    val Neutral = Color(0xFFECEFE8)
    val Sheet = Color(0xFFFBFCF8)
    val Skeleton = Color(0xFFE6E9E2)
}

private val localeId: Locale = Locale.forLanguageTag("id-ID")

/** 15750.0 -> "Rp 15.750" */
internal fun rupiah(value: Double): String =
    "Rp " + NumberFormat.getIntegerInstance(localeId).format(value.roundToLong())

/** 3.5 -> "3,5 kg" */
internal fun kg(value: Double): String {
    val nf = NumberFormat.getNumberInstance(localeId).apply { maximumFractionDigits = 2 }
    return nf.format(value) + " kg"
}

/** 1_234_567 -> "1,2 MB" */
internal fun fileSize(bytes: Long?): String {
    if (bytes == null) return "-"
    val nf = NumberFormat.getNumberInstance(localeId).apply { maximumFractionDigits = 1 }
    return if (bytes >= 1_000_000) nf.format(bytes / 1_000_000.0) + " MB" else nf.format(bytes / 1_000.0) + " KB"
}

private fun parseIso(iso: String?): Date? {
    if (iso.isNullOrBlank() || iso.length < 19) return null
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC") // timestamptz dari Supabase dalam UTC
        }.parse(iso.take(19))
    }.getOrNull()
}

/** "12 Nov 2026" */
internal fun fmtDate(iso: String?): String =
    parseIso(iso)?.let { SimpleDateFormat("d MMM yyyy", localeId).format(it) } ?: "-"

/** "12 Nov 2026, 08.15" */
internal fun fmtDateTime(iso: String?): String =
    parseIso(iso)?.let { SimpleDateFormat("d MMM yyyy, HH.mm", localeId).format(it) } ?: "-"

internal fun isPerKg(unit: String?): Boolean = unit?.trim()?.lowercase() == "kg"

/** Estimasi Rupiah hanya untuk kategori per kg. */
internal fun estimateRupiah(price: Int?, unit: String?, weight: Double?): Double? =
    if (price != null && isPerKg(unit) && weight != null && weight > 0) price * weight else null

/** Ikon kategori dari nama (waste_categories tidak punya kolom grup). */
internal fun categoryIcon(name: String?): ImageVector {
    val n = name.orEmpty().lowercase()
    return when {
        listOf("plastik", "botol", "gelas", "pet").any { n.contains(it) } -> Icons.Outlined.LocalDrink
        listOf("kertas", "kardus", "koran", "hvs", "buku").any { n.contains(it) } -> Icons.Outlined.Description
        listOf("logam", "kaleng", "besi", "aluminium", "tembaga").any { n.contains(it) } -> Icons.Outlined.Hardware
        listOf("kaca", "beling").any { n.contains(it) } -> Icons.Outlined.WineBar
        listOf("elektronik", "ponsel", "komponen", "kabel", "baterai").any { n.contains(it) } -> Icons.Outlined.Devices
        listOf("minyak", "jelantah").any { n.contains(it) } -> Icons.Outlined.Opacity
        else -> Icons.Outlined.Category
    }
}
