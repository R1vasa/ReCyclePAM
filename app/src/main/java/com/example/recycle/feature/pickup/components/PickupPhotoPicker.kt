package com.example.recycle.feature.pickup.components

// Pemilik: Anggota 1
// Area unggah foto (Design System 7.5) + pilihan sumber kamera/galeri.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.recycle.feature.pickup.PhotoStatus
import com.example.recycle.feature.pickup.PickupPhoto

private val BoxShape = RoundedCornerShape(16.dp)

/**
 * Area upload foto (Figma: PhotoUpload).
 * Kosong → kotak bergaris putus-putus. Terisi → preview + status (mengunggah / terunggah / gagal)
 * + nama file, ukuran, aksi Ganti / Coba Lagi / Hapus.
 */
@Composable
fun PhotoUploadSection(
    photo: PickupPhoto?,
    error: String?,
    onPick: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        if (photo == null) EmptyUpload(error != null, onPick) else FilledUpload(photo, error != null, onPick, onRetry, onRemove)
        if (error != null) {
            Row(
                Modifier.padding(start = 4.dp, top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Error, null, tint = Rc.Err, modifier = Modifier.size(16.dp))
                Text(error, fontSize = 12.sp, color = Rc.Err)
            }
        }
    }
}

@Composable
private fun EmptyUpload(isError: Boolean, onPick: () -> Unit) {
    val stroke = if (isError) Rc.Err else Rc.P200
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(BoxShape)
            .background(if (isError) Rc.ErrS.copy(alpha = 0.6f) else Color.White)
            .drawBehind {
                drawRoundRect(
                    color = stroke,
                    cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    ),
                )
            }
            .clickable(onClick = onPick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        IconCircle(
            Icons.Outlined.AddAPhoto, size = 48.dp,
            bg = if (isError) Color.White else Rc.SGreen,
            tint = if (isError) Rc.Err else Rc.P800,
        )
        Text(
            "Unggah foto sampah", fontSize = 14.sp, fontWeight = FontWeight.Medium,
            color = if (isError) Rc.Err else Rc.P800,
        )
        Text("Ambil foto atau pilih dari galeri", fontSize = 12.sp, color = Rc.Ink2)
    }
}

@Composable
private fun FilledUpload(
    photo: PickupPhoto,
    isError: Boolean,
    onPick: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
) {
    val failed = photo.status == PhotoStatus.FAILED
    Column(
        Modifier
            .fillMaxWidth()
            .clip(BoxShape)
            .background(Color.White)
            .border(1.dp, if (failed || isError) Rc.Err else Rc.Outline, BoxShape),
    ) {
        Box {
            RcImage(
                model = photo.uri,
                contentDescription = "Pratinjau foto sampah",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
            )
            if (photo.status != PhotoStatus.DONE) {
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.25f)))
            }
            when (photo.status) {
                PhotoStatus.UPLOADING -> Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text("Mengunggah & mengompres…", fontSize = 12.sp, color = Color.White)
                    LinearProgressIndicator(
                        color = Rc.P200,
                        trackColor = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                    )
                }
                PhotoStatus.DONE -> Badge(Icons.Filled.CheckCircle, "Foto terunggah", Rc.P800, Modifier.align(Alignment.TopStart))
                PhotoStatus.FAILED -> Badge(Icons.Filled.Error, "Gagal diunggah", Rc.Err, Modifier.align(Alignment.TopStart))
            }
        }
        Row(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Image, null, tint = Rc.Ink2, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(photo.name, fontSize = 14.sp, color = Rc.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when (photo.status) {
                        PhotoStatus.FAILED -> photo.errorMessage ?: "Periksa koneksi lalu coba lagi."
                        PhotoStatus.DONE -> "${fileSize(photo.sizeBytes)} · sudah dikompresi"
                        PhotoStatus.UPLOADING -> "Menyiapkan foto…"
                    },
                    fontSize = 12.sp, color = Rc.Ink2,
                )
            }
            if (failed) {
                RcButton("Coba Lagi", onRetry, variant = RcButtonVariant.Text, small = true, icon = Icons.Outlined.Refresh)
            } else {
                RcButton(
                    "Ganti", onPick, variant = RcButtonVariant.Text, small = true,
                    enabled = photo.status != PhotoStatus.UPLOADING,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Outlined.Delete, contentDescription = "Hapus foto", tint = Rc.Err)
            }
        }
    }
}

@Composable
private fun Badge(icon: ImageVector, text: String, color: Color, modifier: Modifier) {
    Row(
        modifier
            .padding(12.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.95f))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color)
    }
}

/** Isi bottom sheet "Tambah foto sampah": kamera atau galeri. */
@Composable
fun PhotoSourceOptions(onCamera: () -> Unit, onGallery: () -> Unit) {
    SourceRow(Icons.Outlined.PhotoCamera, "Ambil foto", "Gunakan kamera ponsel", onCamera)
    SourceRow(Icons.Outlined.PhotoLibrary, "Pilih dari galeri", "JPG atau PNG, maks. 10 MB", onGallery)
}

@Composable
private fun SourceRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconCircle(icon, size = 40.dp)
        Column {
            Text(title, style = RcText.Body)
            Text(sub, style = RcText.BodyMedium)
        }
    }
}
