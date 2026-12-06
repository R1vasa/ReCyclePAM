package com.example.recycle.feature.pickup

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recycle.core.data.model.PickupStatus
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.pickup.components.PickupStatusChip
import com.example.recycle.feature.pickup.components.Rc
import com.example.recycle.feature.pickup.components.RcSnackbarHost
import com.example.recycle.feature.pickup.components.RcActionBar
import com.example.recycle.feature.pickup.components.RcButton
import com.example.recycle.feature.pickup.components.RcButtonVariant
import com.example.recycle.feature.pickup.components.RcDialog
import com.example.recycle.feature.pickup.components.RcImage
import com.example.recycle.feature.pickup.components.RcSection
import com.example.recycle.feature.pickup.components.RcText
import com.example.recycle.feature.pickup.components.RcTopBar
import com.example.recycle.feature.pickup.components.categoryIcon
import com.example.recycle.feature.pickup.components.estimateRupiah
import com.example.recycle.feature.pickup.components.fmtDateTime
import com.example.recycle.feature.pickup.components.kg
import com.example.recycle.feature.pickup.components.rupiah
import com.example.recycle.ui.components.EmptyView
import com.example.recycle.ui.components.ErrorView
import kotlinx.coroutines.launch

// Pemilik: Anggota 1
// Detail + Batalkan (Warga, FR-F1-03) / Ubah Status (Pengelola, FR-F1-04).

private val STATUS_COPY = mapOf(
    PickupStatus.MENUNGGU to "Pengajuan diterima dan menunggu konfirmasi petugas bank sampah.",
    PickupStatus.DIJEMPUT to "Petugas sedang menjemput sampah di alamat penjemputan.",
    PickupStatus.SELESAI to "Sampah sudah dijemput dan ditimbang. Terima kasih telah memilah sampah!",
    PickupStatus.DIBATALKAN to "Pengajuan ini dibatalkan. Riwayatnya tetap disimpan."
)

@Composable
fun PickupDetailScreen(
    pickupId: String,
    isPengelola: Boolean,
    onBack: () -> Unit,
    onCancelled: () -> Unit,
    onRequestAgain: (categoryId: String?) -> Unit,
    viewModel: PickupViewModel = viewModel()
) {
    val state by viewModel.detail.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    var confirmAdvance by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(pickupId, isPengelola) { viewModel.loadDetail(pickupId, isPengelola) }
    LaunchedEffect(state.cancelled) {
        if (state.cancelled) {
            confirmCancel = false
            onCancelled()
        }
    }
    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        confirmCancel = false
        confirmAdvance = false
        // Tampilkan di scope terpisah: menghapus pesan dari state tidak boleh membatalkan snackbar.
        scope.launch { snackbar.showSnackbar(msg, duration = SnackbarDuration.Long) }
        viewModel.onDetailMessageShown()
    }

    val item = (state.item as? UiState.Success)?.data
    val status = item?.request?.status
    val nextStatus = status?.let(PickupStatus::next)

    Scaffold(
        containerColor = Rc.Bg,
        topBar = { RcTopBar("Detail Pengajuan", onBack = onBack, subtitle = item?.shortCode) },
        snackbarHost = { RcSnackbarHost(snackbar) },
        bottomBar = {
            when {
                item == null -> Unit
                // Pengelola: menunggu -> [Batalkan] [Tandai Dijemput]; dijemput -> [Tandai Selesai]
                isPengelola && nextStatus != null -> RcActionBar {
                    if (status == PickupStatus.MENUNGGU) {
                        RcButton(
                            text = "Batalkan",
                            onClick = { confirmCancel = true },
                            variant = RcButtonVariant.DangerOutlined,
                            icon = Icons.Outlined.Cancel,
                            enabled = !state.isUpdating,
                            horizontalPadding = 12.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    RcButton(
                        text = if (nextStatus == PickupStatus.DIJEMPUT) "Tandai Dijemput" else "Tandai Selesai",
                        onClick = { confirmAdvance = true },
                        icon = if (nextStatus == PickupStatus.DIJEMPUT) Icons.Outlined.LocalShipping else Icons.Outlined.TaskAlt,
                        loading = state.isUpdating,
                        horizontalPadding = 12.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
                // Warga: batalkan selama menunggu
                !isPengelola && status == PickupStatus.MENUNGGU -> RcActionBar {
                    RcButton(
                        text = "Batalkan",
                        onClick = { confirmCancel = true },
                        variant = RcButtonVariant.DangerOutlined,
                        icon = Icons.Outlined.Cancel,
                        loading = state.isUpdating,
                        modifier = Modifier.weight(1f)
                    )
                }
                // Warga: ajukan lagi dengan jenis sampah yang sama
                !isPengelola && (status == PickupStatus.SELESAI || status == PickupStatus.DIBATALKAN) -> RcActionBar {
                    RcButton(
                        text = "Ajukan Lagi",
                        onClick = { onRequestAgain(item.request.categoryId) },
                        variant = RcButtonVariant.Outlined,
                        icon = Icons.Outlined.Replay,
                        modifier = Modifier.weight(1f)
                    )
                }
                else -> Unit
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val s = state.item) {
                is UiState.Success -> if (s.data != null) {
                    DetailContent(s.data, isPengelola)
                } else {
                    EmptyView(
                        title = "Pengajuan tidak ditemukan",
                        message = "Pengajuan ini tidak tersedia atau Anda tidak memiliki akses.",
                        icon = Icons.Outlined.SearchOff,
                        actionLabel = "Kembali",
                        onAction = onBack,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                is UiState.Error -> ErrorView(
                    title = "Gagal memuat data",
                    message = s.message,
                    onRetry = { viewModel.loadDetail(pickupId, isPengelola) }
                )

                else -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Rc.P800)
            }
        }
    }

    if (confirmCancel && item != null) {
        RcDialog(
            icon = Icons.Outlined.Cancel,
            title = "Batalkan pengajuan jemput ini?",
            body = {
                Text(
                    buildAnnotatedString {
                        append("Pengajuan ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = Rc.Ink)) { append(item.shortCode) }
                        append(" (${item.displayCategory}, ${kg(item.request.estimatedWeight)}) akan dibatalkan dan petugas tidak akan datang.")
                    },
                    style = RcText.BodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmLabel = "Ya, Batalkan",
            cancelLabel = "Kembali",
            destructive = true,
            loading = state.isUpdating,
            onConfirm = { viewModel.changeStatus(PickupStatus.DIBATALKAN, isPengelola) },
            onDismiss = { confirmCancel = false }
        )
    }

    if (confirmAdvance && item != null && nextStatus != null) {
        RcDialog(
            icon = if (nextStatus == PickupStatus.DIJEMPUT) Icons.Outlined.LocalShipping else Icons.Outlined.TaskAlt,
            title = "Ubah status ke ${PickupStatus.label(nextStatus)}?",
            body = {
                Text(
                    if (nextStatus == PickupStatus.DIJEMPUT)
                        "Tandai bahwa petugas sedang menjemput sampah ${item.shortCode}."
                    else
                        "Tandai bahwa penjemputan ${item.shortCode} sudah selesai. Status tidak dapat dikembalikan.",
                    style = RcText.BodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmLabel = "Ya, Ubah",
            cancelLabel = "Batal",
            loading = state.isUpdating,
            onConfirm = { viewModel.changeStatus(nextStatus, isPengelola) },
            onDismiss = { confirmAdvance = false }
        )
    }
}

@Composable
private fun DetailContent(item: PickupItem, isPengelola: Boolean) {
    val p = item.request
    val est = estimateRupiah(item.pricePerUnit, item.unit, p.estimatedWeight)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Foto dari Cloud Storage
        Box(Modifier.clip(RoundedCornerShape(16.dp))) {
            RcImage(p.photoUrl, "Foto ${item.displayCategory}", Modifier.fillMaxWidth().height(200.dp))
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Outlined.PhotoCamera, null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text("Foto dari pengaju", fontSize = 12.sp, color = Color.White)
            }
        }

        // Status + timeline
        RcSection {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Status", style = RcText.TitleMedium, modifier = Modifier.weight(1f))
                PickupStatusChip(p.status, large = true)
            }
            Text(STATUS_COPY[p.status].orEmpty(), style = RcText.BodyMedium, modifier = Modifier.padding(top = 8.dp))
            Timeline(item, Modifier.padding(top = 16.dp))
        }

        // Pengaju (khusus Pengelola) + tombol telepon
        if (isPengelola) RequesterCard(item)

        // Informasi sampah
        RcSection(padding = PaddingValues(horizontal = 16.dp)) {
            Text("Informasi sampah", style = RcText.TitleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
            InfoRow(categoryIcon(item.categoryName), "Jenis sampah", item.displayCategory)
            Divider()
            InfoRow(Icons.Outlined.Scale, "Perkiraan berat", kg(p.estimatedWeight))
            if (est != null && p.status != PickupStatus.DIBATALKAN) {
                Divider()
                InfoRow(Icons.Outlined.Payments, "Estimasi pendapatan", rupiah(est), highlight = true)
            }
            Divider()
            InfoRow(Icons.Outlined.Storefront, "Bank sampah tujuan", item.dropPointName ?: "Belum ditentukan")
            Divider()
            InfoBlock(Icons.Outlined.Home, "Alamat penjemputan", p.pickupAddress)
            Divider()
            InfoBlock(Icons.Outlined.EditNote, "Catatan", p.notes?.takeIf { it.isNotBlank() } ?: "Tidak ada catatan")
        }

        val price = item.pricePerUnit
        if (est != null && price != null && p.status != PickupStatus.SELESAI && p.status != PickupStatus.DIBATALKAN) {
            Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.Info, null, tint = Rc.Ink2, modifier = Modifier.size(14.dp).padding(top = 1.dp))
                Text(
                    "Estimasi berdasarkan ${rupiah(price.toDouble())}/kg. Harga final ditentukan saat penimbangan.",
                    fontSize = 12.sp, lineHeight = 16.sp, color = Rc.Ink2
                )
            }
        }
    }
}

/** Timeline 3 langkah. Waktu langkah terakhir yang tercapai diambil dari updated_at. */
@Composable
private fun Timeline(item: PickupItem, modifier: Modifier = Modifier) {
    val p = item.request
    data class Step(val label: String, val time: String?, val done: Boolean)

    val steps = if (p.status == PickupStatus.DIBATALKAN) {
        listOf(
            Step("Pengajuan dikirim", p.createdAt, true),
            Step("Dibatalkan", p.updatedAt, true)
        )
    } else {
        val picked = p.status == PickupStatus.DIJEMPUT || p.status == PickupStatus.SELESAI
        val done = p.status == PickupStatus.SELESAI
        listOf(
            Step("Pengajuan dikirim", p.createdAt, true),
            Step(
                if (picked) "Dijemput petugas" else "Menunggu penjemputan",
                if (p.status == PickupStatus.DIJEMPUT) p.updatedAt else null,
                picked
            ),
            Step("Selesai ditimbang", if (done) p.updatedAt else null, done)
        )
    }

    Column(modifier) {
        steps.forEachIndexed { i, s ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (s.done) Rc.P800 else Color.White)
                            .then(if (s.done) Modifier else Modifier.border(2.dp, Rc.Outline2, CircleShape)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (s.done) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    if (i < steps.lastIndex) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(28.dp)
                                .background(if (steps[i + 1].done) Rc.P700 else Rc.Outline)
                        )
                    }
                }
                Column(Modifier.padding(bottom = if (i < steps.lastIndex) 8.dp else 0.dp)) {
                    Text(
                        s.label, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        color = if (s.done) Rc.Ink else Rc.Ink3
                    )
                    Text(
                        when {
                            s.time != null -> fmtDateTime(s.time)
                            s.done -> "Selesai"
                            else -> "Belum dijadwalkan"
                        },
                        fontSize = 12.sp, color = Rc.Ink2
                    )
                }
            }
        }
    }
}

@Composable
private fun RequesterCard(item: PickupItem) {
    val context = LocalContext.current
    RcSection {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Rc.Info),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Person, null, tint = Rc.InfoInk) }
            Column(Modifier.weight(1f)) {
                Text("Pengaju", style = RcText.Small)
                Text(
                    item.requesterName ?: "Warga",
                    style = RcText.TitleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(item.requesterPhone ?: "Nomor HP belum diisi", style = RcText.Small)
            }
            val phone = item.requesterPhone?.filter { it.isDigit() || it == '+' }
            if (!phone.isNullOrBlank()) {
                IconButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Rc.P100, contentColor = Rc.P900),
                    modifier = Modifier.size(48.dp)
                ) { Icon(Icons.Filled.Call, contentDescription = "Telepon ${item.requesterName ?: "pengaju"}") }
            }
        }
    }
}

@Composable
private fun Divider() = HorizontalDivider(color = Rc.Outline.copy(alpha = 0.7f))

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, highlight: Boolean = false) {
    Row(
        Modifier.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = Rc.Ink3, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 14.sp, color = Rc.Ink2, modifier = Modifier.weight(1f))
        Text(
            value, fontSize = 14.sp, textAlign = TextAlign.End,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) Rc.P900 else Rc.Ink
        )
    }
}

@Composable
private fun InfoBlock(icon: ImageVector, label: String, value: String) {
    Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = Rc.Ink3, modifier = Modifier.size(20.dp).padding(top = 1.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, color = Rc.Ink2)
            Text(value, fontSize = 14.sp, lineHeight = 20.sp, color = Rc.Ink, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
