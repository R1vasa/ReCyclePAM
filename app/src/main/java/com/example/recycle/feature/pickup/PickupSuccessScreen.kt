package com.example.recycle.feature.pickup

// Pemilik: Anggota 1
// Layar "Pengajuan berhasil dikirim" setelah FR-F1-01 sukses.

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.pickup.components.Rc
import com.example.recycle.feature.pickup.components.RcButton
import com.example.recycle.feature.pickup.components.RcButtonVariant
import com.example.recycle.feature.pickup.components.RcText
import com.example.recycle.feature.pickup.components.PickupStatusChip
import com.example.recycle.feature.pickup.components.estimateRupiah
import com.example.recycle.feature.pickup.components.fmtDateTime
import com.example.recycle.feature.pickup.components.kg
import com.example.recycle.feature.pickup.components.rupiah

/** Layar "Pengajuan berhasil dikirim" (Figma: 8. Submission Success). */
@Composable
fun PickupSuccessScreen(
    pickupId: String,
    onSeeHistory: () -> Unit,
    onSeeDetail: () -> Unit,
    onGoHome: () -> Unit,
    viewModel: PickupViewModel = viewModel(),
) {
    val state by viewModel.detail.collectAsState()
    LaunchedEffect(pickupId) { viewModel.loadDetail(pickupId, isPengelola = false) }
    BackHandler(onBack = onSeeHistory)

    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
                        .navigationBarsPadding(),
    ) {
        Box(Modifier.height(64.dp).padding(start = 4.dp), contentAlignment = Alignment.CenterStart) {
            IconButton(onClick = onSeeHistory) { Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = Rc.Ink2) }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(128.dp).scale(pop.value), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(Rc.SGreen))
                Box(Modifier.padding(12.dp).fillMaxSize().clip(CircleShape).background(Rc.P100))
                Box(Modifier.size(64.dp).clip(CircleShape).background(Rc.P800), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(40.dp))
                }
            }
            Text(
                "Pengajuan berhasil dikirim",
                style = RcText.Headline, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 24.dp),
            )
            Text(
                "Terima kasih telah memilah sampah! Petugas bank sampah akan mengonfirmasi jadwal penjemputan maksimal 1×24 jam.",
                style = RcText.BodyMedium, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )

            when (val s = state.item) {
                is UiState.Success -> s.data?.let { SummaryCard(it) }
                is UiState.Loading -> CircularProgressIndicator(Modifier.padding(top = 32.dp), color = Rc.P800)
                else -> Unit
            }
        }

        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RcButton(
                "Lihat Riwayat", onSeeHistory, large = true,
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RcButton("Lihat Detail", onSeeDetail, variant = RcButtonVariant.Outlined, modifier = Modifier.weight(1f))
                RcButton("Ke Beranda", onGoHome, variant = RcButtonVariant.Outlined, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryCard(item: PickupItem) {
    val p = item.request
    val est = estimateRupiah(item.pricePerUnit, item.unit, p.estimatedWeight)
    Column(
        Modifier
            .padding(top = 32.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Rc.Bg)
            .border(1.dp, Rc.Outline, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Nomor pengajuan", style = RcText.Small)
                Text(item.shortCode, fontSize = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp, color = Rc.Ink)
            }
            PickupStatusChip(p.status)
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Rc.Outline)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryRow("Jenis sampah", item.displayCategory)
            SummaryRow("Perkiraan berat", kg(p.estimatedWeight))
            if (est != null) SummaryRow("Estimasi", rupiah(est), highlight = true)
            item.dropPointName?.let { SummaryRow("Bank sampah tujuan", it) }
            SummaryRow("Dikirim", fmtDateTime(p.createdAt))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlight: Boolean = false) {
    Row {
        Text(label, fontSize = 14.sp, color = Rc.Ink2, modifier = Modifier.weight(1f))
        Text(
            value, fontSize = 14.sp, textAlign = TextAlign.End,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) Rc.P900 else Rc.Ink,
        )
    }
}
