package com.example.recycle.feature.catalog.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Hardware
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.WineBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.recycle.core.data.model.WasteGroup
import com.example.recycle.ui.theme.Primary700
import com.example.recycle.ui.theme.SurfaceGreen
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

// Pemilik: Anggota 3
// Fungsi & composable kecil yang dipakai bersama oleh layar-layar katalog.

private val localeId: Locale = Locale.forLanguageTag("id-ID")

/** 4500 -> "Rp 4.500" */
fun formatRupiah(amount: Long): String =
    "Rp " + NumberFormat.getIntegerInstance(localeId).format(amount)

/** "2026-11-10T08:00:00+00:00" -> "10 Nov 2026". Mengembalikan null jika format tidak dikenal. */
fun formatTanggal(isoTimestamp: String?): String? {
    if (isoTimestamp.isNullOrBlank() || isoTimestamp.length < 10) return null
    return runCatching {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoTimestamp.take(10))
        date?.let { SimpleDateFormat("d MMM yyyy", localeId).format(it) }
    }.getOrNull()
}

val WasteGroup.icon: ImageVector
    get() = when (this) {
        WasteGroup.PLASTIK -> Icons.Outlined.LocalDrink
        WasteGroup.KERTAS -> Icons.Outlined.Description
        WasteGroup.LOGAM -> Icons.Outlined.Hardware
        WasteGroup.KACA -> Icons.Outlined.WineBar
        WasteGroup.ELEKTRONIK -> Icons.Outlined.Devices
        WasteGroup.ORGANIK -> Icons.Outlined.Eco
        WasteGroup.LAINNYA -> Icons.Outlined.Category
    }

/** Langkah "Cara menyiapkan" di layar detail, per kelompok sampah. */
val WasteGroup.preparationSteps: List<String>
    get() = when (this) {
        WasteGroup.PLASTIK -> listOf("Bilas sisa minuman", "Lepas tutup dan label", "Pipihkan agar hemat tempat")
        WasteGroup.KERTAS -> listOf("Pastikan kering dan tidak berminyak", "Lepas selotip atau staples", "Lipat dan ikat rapi")
        WasteGroup.LOGAM -> listOf("Bilas sisa isi kaleng", "Pisahkan dari plastik atau kayu", "Pipihkan kaleng")
        WasteGroup.KACA -> listOf("Bilas hingga bersih", "Jangan dipecahkan", "Bungkus agar aman dibawa")
        WasteGroup.ELEKTRONIK -> listOf("Lepas baterai bila bisa", "Hapus data pribadi", "Kemas agar tidak pecah")
        WasteGroup.ORGANIK -> listOf("Pisahkan dari plastik", "Tiriskan air berlebih", "Simpan di wadah tertutup")
        WasteGroup.LAINNYA -> listOf("Bersihkan dari sisa kotoran", "Pisahkan per jenis bahan", "Kemas rapi sebelum disetor")
    }

/** Label kecil "ikon + Plastik" berwarna hijau. */
@Composable
fun WasteGroupLabel(group: WasteGroup, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(group.icon, contentDescription = null, tint = Primary700, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = group.label,
            style = MaterialTheme.typography.labelSmall,
            color = Primary700,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Foto kategori dari Cloud Storage (Coil). Jika tidak ada URL, sedang memuat,
 * atau gagal, tampilkan ikon kelompok di atas latar hijau muda.
 */
@Composable
fun CategoryImage(
    imageUrl: String?,
    group: WasteGroup,
    modifier: Modifier = Modifier,
    placeholderIconSize: Dp = 40.dp
) {
    val placeholder = @Composable { boxModifier: Modifier ->
        Box(boxModifier.background(SurfaceGreen), contentAlignment = Alignment.Center) {
            Icon(group.icon, contentDescription = null, tint = Primary700, modifier = Modifier.size(placeholderIconSize))
        }
    }
    if (imageUrl.isNullOrBlank()) {
        placeholder(modifier)
    } else {
        SubcomposeAsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            loading = { placeholder(Modifier.fillMaxSize()) },
            error = { placeholder(Modifier.fillMaxSize()) }
        )
    }
}
