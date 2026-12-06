package com.example.recycle.feature.catalog.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.recycle.ui.theme.Dimens
import com.example.recycle.ui.theme.Primary200
import com.example.recycle.ui.theme.Primary800
import com.example.recycle.ui.theme.PureWhite
import com.example.recycle.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

// Pemilik: Anggota 3
// Layar "Atur foto": geser & zoom foto di dalam bingkai 16:9, lalu hasil crop disimpan
// sebagai file JPEG sementara. Rasio sama dengan kartu, detail, dan preview form, jadi
// bagian yang dipilih tampil sama di semua tempat. Tanpa library tambahan.

/** Rasio bingkai foto kategori di seluruh fitur katalog. */
const val CATEGORY_IMAGE_RATIO = 16f / 9f

private const val MAX_ZOOM = 5f
private const val MAX_SOURCE_SIDE = 2048

/**
 * @param source foto asli dari galeri.
 * @param onConfirm menerima Uri file hasil crop (di cacheDir), siap diunggah.
 */
@Composable
fun ImageCropDialog(
    source: Uri,
    onDismiss: () -> Unit,
    onConfirm: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bitmap by remember(source) { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember(source) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    var frame by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember(source) { mutableFloatStateOf(1f) }
    /** Pergeseran pusat foto dari pusat bingkai, dalam piksel layar. */
    var offset by remember(source) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(source) {
        val loaded = withContext(Dispatchers.IO) { runCatching { loadUpright(context, source) }.getOrNull() }
        if (loaded == null) loadFailed = true else bitmap = loaded
    }

    // Skala "cover": foto selalu menutupi seluruh bingkai pada zoom 1.
    fun baseScale(b: Bitmap): Float =
        if (frame.width == 0) 1f else max(frame.width / b.width.toFloat(), frame.height / b.height.toFloat())

    fun clamped(raw: Offset, b: Bitmap, z: Float): Offset {
        val s = baseScale(b) * z
        // coerceAtLeast(0): pembulatan float bisa membuat hasil sedikit di bawah nol
        // (mis. foto hampir persegi 700x699), dan coerceIn dengan batas terbalik membuat crash.
        val maxX = ((b.width * s - frame.width) / 2f).coerceAtLeast(0f)
        val maxY = ((b.height * s - frame.height) / 2f).coerceAtLeast(0f)
        return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(TextPrimary)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // ---- Bar atas ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Space2, vertical = Dimens.Space2),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Batal", color = PureWhite) }
                Text(
                    "Atur foto",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(72.dp))
            }

            // ---- Bingkai 16:9 ----
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Space5),
                contentAlignment = Alignment.Center
            ) {
                val b = bitmap
                when {
                    loadFailed -> Text("Foto tidak dapat dibuka. Coba pilih foto lain.", color = PureWhite, textAlign = TextAlign.Center)
                    b == null -> CircularProgressIndicator(color = Primary200)
                    else -> {
                        val image = remember(b) { b.asImageBitmap() }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(CATEGORY_IMAGE_RATIO)
                                .clipToBounds()
                                .border(1.dp, PureWhite)
                                .onSizeChanged { frame = it }
                                .pointerInput(b) {
                                    detectTransformGestures { _, pan, gestureZoom, _ ->
                                        zoom = (zoom * gestureZoom).coerceIn(1f, MAX_ZOOM)
                                        offset = clamped(offset + pan, b, zoom)
                                    }
                                }
                        ) {
                            CropCanvas(image, b, frame, baseScale(b) * zoom, offset)
                            ThirdsGrid()
                        }
                    }
                }
            }

            // ---- Zoom (slider memudahkan di emulator; di HP bisa juga cubit dua jari) ----
            Text(
                "Geser foto untuk mengatur bagian yang tampil",
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Space5, vertical = Dimens.Space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space2)
            ) {
                Icon(Icons.Default.ZoomOut, contentDescription = null, tint = PureWhite)
                Slider(
                    value = zoom,
                    onValueChange = { z ->
                        zoom = z
                        bitmap?.let { offset = clamped(offset, it, z) }
                    },
                    valueRange = 1f..MAX_ZOOM,
                    enabled = bitmap != null && !isSaving,
                    colors = SliderDefaults.colors(thumbColor = PureWhite, activeTrackColor = Primary200),
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ZoomIn, contentDescription = null, tint = PureWhite)
            }

            Button(
                onClick = {
                    val b = bitmap ?: return@Button
                    isSaving = true
                    scope.launch {
                        val uri = withContext(Dispatchers.IO) {
                            runCatching { cropToFile(context, b, frame, baseScale(b) * zoom, offset) }.getOrNull()
                        }
                        isSaving = false
                        if (uri != null) onConfirm(uri) else loadFailed = true
                    }
                },
                enabled = bitmap != null && !isSaving && frame.width > 0,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Primary800),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Space5, vertical = Dimens.Space3)
                    .height(Dimens.ButtonHeight)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text("Pakai foto ini", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Menggambar foto berskala [scale] dengan pusat bergeser [offset] dari pusat bingkai. */
@Composable
private fun CropCanvas(image: ImageBitmap, b: Bitmap, frame: IntSize, scale: Float, offset: Offset) {
    Canvas(Modifier.fillMaxSize()) {
        val w = (b.width * scale).roundToInt()
        val h = (b.height * scale).roundToInt()
        val left = (frame.width / 2f - w / 2f + offset.x).roundToInt()
        val top = (frame.height / 2f - h / 2f + offset.y).roundToInt()
        drawImage(image, dstOffset = IntOffset(left, top), dstSize = IntSize(w, h))
    }
}

/** Garis bantu sepertiga. */
@Composable
private fun ThirdsGrid() {
    Canvas(Modifier.fillMaxSize()) {
        val line = Color.White.copy(alpha = 0.35f)
        for (i in 1..2) {
            val x = size.width * i / 3f
            val y = size.height * i / 3f
            drawLine(line, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
    }
}

/** Memuat foto dengan sisi terpanjang <= MAX_SOURCE_SIDE dan memutarnya sesuai EXIF. */
private fun loadUpright(context: Context, uri: Uri): Bitmap {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Foto tidak dapat dibaca" }

    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SOURCE_SIDE) sample *= 2
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: error("Foto tidak dapat dibaca")

    val degrees = runCatching {
        resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)

    if (degrees == 0f) return decoded
    val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, Matrix().apply { postRotate(degrees) }, true)
    if (rotated !== decoded) decoded.recycle()
    return rotated
}

/** Memotong bagian foto yang terlihat di bingkai, menyimpannya sebagai JPEG di cacheDir. */
private fun cropToFile(context: Context, b: Bitmap, frame: IntSize, scale: Float, offset: Offset): Uri {
    val displayedW = b.width * scale
    val displayedH = b.height * scale
    // Tepi kiri/atas bingkai dalam koordinat foto yang ditampilkan, lalu dibagi skala.
    val left = ((displayedW / 2f - frame.width / 2f - offset.x) / scale).roundToInt().coerceIn(0, b.width - 1)
    val top = ((displayedH / 2f - frame.height / 2f - offset.y) / scale).roundToInt().coerceIn(0, b.height - 1)
    val width = (frame.width / scale).roundToInt().coerceIn(1, b.width - left)
    val height = (frame.height / scale).roundToInt().coerceIn(1, b.height - top)

    val cropped = Bitmap.createBitmap(b, left, top, width, height)
    val file = File(context.cacheDir, "catalog_crop_${System.currentTimeMillis()}.jpg")
    file.outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    if (cropped !== b) cropped.recycle()
    return Uri.fromFile(file)
}
