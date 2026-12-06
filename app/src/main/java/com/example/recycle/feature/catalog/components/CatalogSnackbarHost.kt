package com.example.recycle.feature.catalog.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.recycle.ui.theme.Dimens
import com.example.recycle.ui.theme.ErrorRed
import com.example.recycle.ui.theme.ErrorSurface
import com.example.recycle.ui.theme.Primary200
import com.example.recycle.ui.theme.Primary900
import com.example.recycle.ui.theme.SurfaceGreen

// Pemilik: Anggota 3
// Snackbar katalog sesuai Design System Bagian 8 (status = warna + ikon + teks):
// - error  : latar ErrorSurface, teks & ikon ErrorRed
// - sukses : latar SurfaceGreen, teks & ikon Primary900
// Menggantikan snackbar bawaan Material 3 yang berwarna gelap.

/** Isi snackbar katalog. Pesan biasa lewat showSnackbar(String) dianggap error. */
class CatalogSnackbarVisuals(
    override val message: String,
    val isSuccess: Boolean
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Short
}

suspend fun SnackbarHostState.showCatalogSuccess(message: String) =
    showSnackbar(CatalogSnackbarVisuals(message, isSuccess = true))

/**
 * Pesan sukses yang dibawa ke layar berikutnya (form tertutup -> kembali ke detail/katalog,
 * detail tertutup setelah hapus -> kembali ke katalog). Dibaca sekali lalu dikosongkan.
 */
object CatalogFeedback {
    private var pending: String? = null

    fun post(message: String) {
        pending = message
    }

    fun consume(): String? = pending.also { pending = null }
}

@Composable
fun CatalogSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState, modifier) { data ->
        val isSuccess = (data.visuals as? CatalogSnackbarVisuals)?.isSuccess == true
        Surface(
            color = if (isSuccess) SurfaceGreen else ErrorSurface,
            contentColor = if (isSuccess) Primary900 else ErrorRed,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, if (isSuccess) Primary200 else ErrorRed.copy(alpha = 0.25f)),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Space5, vertical = Dimens.Space3)
        ) {
            Row(
                Modifier.padding(horizontal = Dimens.Space4, vertical = Dimens.Space3),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                    contentDescription = if (isSuccess) "Berhasil" else "Gagal",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(Dimens.Space3))
                Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
