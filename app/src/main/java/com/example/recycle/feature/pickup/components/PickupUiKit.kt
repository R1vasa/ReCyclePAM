package com.example.recycle.feature.pickup.components

// Pemilik: Anggota 1
// Komponen kecil (tombol, field, chip, sheet, dialog) bergaya Figma ReCycle untuk fitur pickup.

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.recycle.ui.theme.Dimens
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage

// =====================================================================
// Teks
// =====================================================================

object RcText {
    val Headline = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = Rc.Ink)
    val TitleLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium, color = Rc.Ink)
    val TitleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, color = Rc.Ink)
    val Body = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, color = Rc.Ink)
    val BodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = Rc.Ink2)
    val Label = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = Rc.Ink)
    val Small = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, color = Rc.Ink2)
}

// =====================================================================
// Top bar
// =====================================================================

/** Top bar standar 64dp; tombol kembali opsional; subtitle opsional (mis. nomor pengajuan). */
@Composable
fun RcTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Filled.ArrowBack,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Rc.Bg)
            .statusBarsPadding()
            .height(64.dp)
            .padding(start = if (onBack != null) 4.dp else 20.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(backIcon, contentDescription = "Kembali", tint = Rc.Ink2)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = RcText.TitleLarge, maxLines = 1)
            if (subtitle != null) Text(subtitle, style = RcText.Small, maxLines = 1)
        }
        actions()
    }
}

/** Judul besar halaman tab (mis. "Setor Sampah"). */
@Composable
fun RcLargeHeader(title: String, subtitle: String?) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)) {
        Text(title, style = RcText.Headline)
        if (subtitle != null) Text(subtitle, style = RcText.BodyMedium, modifier = Modifier.padding(top = 2.dp))
    }
}

// =====================================================================
// Tombol
// =====================================================================

enum class RcButtonVariant { Filled, Outlined, Text, Danger, DangerOutlined }

@Composable
fun RcButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: RcButtonVariant = RcButtonVariant.Filled,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    large: Boolean = false,
    small: Boolean = false,
    horizontalPadding: Dp = 24.dp,
) {
    val height: Dp = when {
        large -> Dimens.ButtonLargeHeight
        small -> 40.dp
        else -> 48.dp
    }
    val isEnabled = enabled && !loading
    // Warna ditetapkan eksplisit: gaya teks di ui/theme memakai warna TextPrimary
    // yang bisa menimpa warna isi tombol (mis. di dalam AlertDialog).
    val fg = when {
        !isEnabled && !loading -> Rc.Ink.copy(alpha = 0.38f)
        variant == RcButtonVariant.Filled || variant == RcButtonVariant.Danger -> Color.White
        variant == RcButtonVariant.DangerOutlined -> Rc.Err
        else -> Rc.P800
    }
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = fg)
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        }
        if (loading || icon != null) Spacer(Modifier.width(8.dp))
        Text(
            if (loading) "Memproses…" else text,
            color = fg,
            fontSize = if (large) 15.sp else 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
    val shape = CircleShape
    val padding = PaddingValues(horizontal = if (variant == RcButtonVariant.Text) 12.dp else horizontalPadding)
    val m = modifier.height(height)
    when (variant) {
        RcButtonVariant.Filled, RcButtonVariant.Danger -> Button(
            onClick = onClick, enabled = isEnabled, shape = shape, modifier = m, contentPadding = padding,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (variant == RcButtonVariant.Danger) Rc.Err else Rc.P800,
                contentColor = Color.White,
            ),
            content = content,
        )
        RcButtonVariant.Outlined, RcButtonVariant.DangerOutlined -> OutlinedButton(
            onClick = onClick, enabled = isEnabled, shape = shape, modifier = m, contentPadding = padding,
            border = BorderStroke(1.dp, Rc.Outline2),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (variant == RcButtonVariant.DangerOutlined) Rc.Err else Rc.P800,
            ),
            content = content,
        )
        RcButtonVariant.Text -> TextButton(
            onClick = onClick, enabled = isEnabled, shape = shape, modifier = m, contentPadding = padding,
            colors = ButtonDefaults.textButtonColors(contentColor = Rc.P800),
            content = content,
        )
    }
}

/** Bar aksi menempel di bawah layar form/detail. */
@Composable
fun RcActionBar(content: @Composable RowScope.() -> Unit) {
    Column(Modifier.background(Color.White)) {
        HorizontalDivider(color = Rc.Outline.copy(alpha = 0.7f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

// =====================================================================
// Chip
// =====================================================================

@Composable
fun RcFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Rc.P100 else Color.White)
            .then(if (selected) Modifier else Modifier.border(1.dp, Rc.Outline2, RoundedCornerShape(8.dp)))
            .clickable(onClick = onClick)
            .padding(start = if (selected) 8.dp else 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) Icon(Icons.Filled.Check, null, tint = Rc.P900, modifier = Modifier.size(18.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (selected) Rc.P900 else Rc.Ink2)
    }
}

// =====================================================================
// Field
// =====================================================================

private fun requiredLabel(label: String, required: Boolean) = buildAnnotatedString {
    append(label)
    if (required) withStyle(SpanStyle(color = Rc.Err)) { append(" *") }
}

@Composable
private fun rcFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Rc.P800,
    unfocusedBorderColor = Rc.Outline2,
    errorBorderColor = Rc.Err,
    focusedLabelColor = Rc.P800,
    unfocusedLabelColor = Rc.Ink2,
    errorLabelColor = Rc.Err,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    errorContainerColor = Color.White,
    disabledContainerColor = Rc.Bg,
    cursorColor = Rc.P800,
    focusedLeadingIconColor = Rc.Ink2,
    unfocusedLeadingIconColor = Rc.Ink2,
    errorLeadingIconColor = Rc.Err,
)

@Composable
private fun SupportLine(error: String?, helper: String?, counter: String?) {
    if (error == null && helper == null && counter == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (error != null) Icon(Icons.Filled.Error, null, tint = Rc.Err, modifier = Modifier.size(16.dp))
        Text(error ?: helper.orEmpty(), style = RcText.Small.copy(color = if (error != null) Rc.Err else Rc.Ink2), modifier = Modifier.weight(1f))
        if (counter != null && error == null) Text(counter, style = RcText.Small)
    }
}

@Composable
fun RcTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    placeholder: String? = null,
    suffix: String? = null,
    error: String? = null,
    helper: String? = null,
    required: Boolean = false,
    multilineRows: Int = 0,
    maxLength: Int? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    enabled: Boolean = true,
) {
    Column(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = { v -> onValueChange(if (maxLength != null) v.take(maxLength) else v) },
            label = { Text(requiredLabel(label, required)) },
            placeholder = placeholder?.let { { Text(it, color = Rc.Ink3) } },
            leadingIcon = leading?.let { { Icon(it, contentDescription = null) } },
            suffix = suffix?.let { { Text(it, color = Rc.Ink2) } },
            isError = error != null,
            singleLine = multilineRows == 0,
            minLines = if (multilineRows > 0) multilineRows else 1,
            keyboardOptions = keyboardOptions,
            enabled = enabled,
            shape = RoundedCornerShape(12.dp),
            colors = rcFieldColors(),
            textStyle = RcText.Body,
            modifier = Modifier.fillMaxWidth(),
        )
        SupportLine(error, helper, maxLength?.let { "${value.length}/$it" })
    }
}

data class RcOption(val value: String, val label: String, val sub: String?, val icon: ImageVector)

/** Field pilihan yang membuka bottom sheet (Figma: SelectField). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RcSelectField(
    label: String,
    value: String?,
    options: List<RcOption>,
    onSelect: (String) -> Unit,
    sheetTitle: String,
    leading: ImageVector,
    error: String? = null,
    required: Boolean = false,
    loading: Boolean = false,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    val current = options.firstOrNull { it.value == value }
    Column(Modifier.fillMaxWidth()) {
        Box {
            OutlinedTextField(
                value = current?.label.orEmpty(),
                onValueChange = {},
                readOnly = true,
                label = { Text(requiredLabel(label, required)) },
                leadingIcon = {
                    Icon(current?.icon ?: leading, null, tint = if (error != null) Rc.Err else if (current != null) Rc.P800 else Rc.Ink2)
                },
                trailingIcon = {
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Filled.ArrowDropDown, null, tint = Rc.Ink2)
                },
                isError = error != null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = rcFieldColors(),
                textStyle = RcText.Body,
                modifier = Modifier.fillMaxWidth(),
            )
            // Lapisan klik di atas field read-only.
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !loading) { onExpandedChange(true) },
            )
        }
        SupportLine(error, null, null)
    }

    if (expanded) {
        RcBottomSheet(title = sheetTitle, onDismiss = { onExpandedChange(false) }) {
            options.forEach { o ->
                val selected = o.value == value
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (selected) Rc.SGreen else Color.Transparent)
                        .clickable {
                            onSelect(o.value)
                            onExpandedChange(false)
                        }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    IconCircle(o.icon, size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(o.label, style = RcText.Body)
                        if (o.sub != null) Text(o.sub, style = RcText.BodyMedium)
                    }
                    if (selected) Icon(Icons.Filled.Check, null, tint = Rc.P800)
                }
            }
        }
    }
}

// =====================================================================
// Overlay
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RcBottomSheet(title: String?, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Rc.Sheet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.padding(bottom = 24.dp)) {
            if (title != null) {
                Text(title, style = RcText.TitleLarge, modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp))
            }
            content()
        }
    }
}

/** Dialog konfirmasi bergaya Figma (ikon bulat, judul tengah, tombol teks + tombol utama). */
@Composable
fun RcDialog(
    icon: ImageVector,
    title: String,
    body: @Composable () -> Unit,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    redIcon: Boolean = destructive,
    loading: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        containerColor = Rc.Sheet,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (redIcon) Rc.ErrS else Rc.SGreen),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = if (redIcon) Rc.Err else Rc.P800) }
        },
        title = { Text(title, fontSize = 24.sp, lineHeight = 32.sp, color = Rc.Ink, textAlign = TextAlign.Center) },
        text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { body() } },
        dismissButton = {
            RcButton(cancelLabel, onDismiss, variant = RcButtonVariant.Text, small = true, enabled = !loading)
        },
        confirmButton = {
            RcButton(
                confirmLabel, onConfirm,
                variant = if (destructive) RcButtonVariant.Danger else RcButtonVariant.Filled,
                small = true, loading = loading,
            )
        },
    )
}

// =====================================================================
// Media & state
// =====================================================================

@Composable
fun IconCircle(icon: ImageVector, size: Dp, bg: Color = Rc.SGreen, tint: Color = Rc.P800) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.55f)) }
}

/** Gambar dari URL dengan placeholder hijau + ikon (Figma: Img). */
@Composable
fun RcImage(model: Any?, contentDescription: String, modifier: Modifier = Modifier) {
    SubcomposeAsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(Rc.P100.copy(alpha = 0.6f)),
        loading = { ImagePlaceholder(pulse = true) },
        error = { ImagePlaceholder(pulse = false) },
    )
}

@Composable
private fun ImagePlaceholder(pulse: Boolean) {
    val alpha = if (pulse) pulseAlpha() else 1f
    Box(Modifier.fillMaxSize().alpha(alpha), contentAlignment = Alignment.Center) {
        Icon(Icons.Outlined.Image, null, tint = Rc.P700.copy(alpha = 0.7f), modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun pulseAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "pulse")
    val a by transition.animateFloat(
        initialValue = 1f, targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha",
    )
    return a
}

@Composable
fun Skeleton(modifier: Modifier, shape: RoundedCornerShape = RoundedCornerShape(8.dp)) {
    Box(
        modifier
            .alpha(pulseAlpha())
            .clip(shape)
            .background(Rc.Skeleton),
    )
}

enum class AlertTone { Info, Error, Warn }

@Composable
fun RcInlineAlert(tone: AlertTone, text: String) {
    val (bg, fg, icon) = when (tone) {
        AlertTone.Info -> Triple(Rc.Info, Rc.InfoInk, Icons.Filled.Info)
        AlertTone.Error -> Triple(Rc.ErrS, Rc.Err, Icons.Filled.Error)
        AlertTone.Warn -> Triple(Color(0xFFFFF8E1), Rc.AmberInk, Icons.Filled.Info)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = fg, modifier = Modifier.weight(1f))
    }
}

/** Kartu putih ber-border (radius 16) untuk section detail. */
@Composable
fun RcSection(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(16.dp), content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Rc.Outline, RoundedCornerShape(16.dp))
            .padding(padding),
    ) { Column { content() } }
}


// =====================================================================
// Snackbar (Figma: latar gelap, teks putih, ikon status)
// =====================================================================

private val SnackSuccessBg = Color(0xFF2F312D)
private val SnackErrorBg = Color(0xFF601410)

/** Pesan gagal ditandai dari kata kuncinya agar tampil merah. */
private fun isErrorMessage(text: String): Boolean {
    val t = text.lowercase()
    return listOf("gagal", "ditolak", "tidak dapat", "tidak bisa", "belum", "error", "sesi berakhir", "lengkapi")
        .any { it in t }
}

/** Pengganti SnackbarHost bawaan: warna teks ditetapkan eksplisit (tidak tertimpa Typography tim). */
@Composable
fun RcSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        val message = data.visuals.message
        val error = isErrorMessage(message)
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (error) SnackErrorBg else SnackSuccessBg)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                if (error) Icons.Filled.Error else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (error) Color(0xFFFFB4AB) else Rc.P200,
                modifier = Modifier.size(20.dp)
            )
            Text(
                message,
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
