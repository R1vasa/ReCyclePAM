package com.example.recycle.feature.pickup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recycle.core.data.model.PickupStatus
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.pickup.components.PickupItemCard
import com.example.recycle.feature.pickup.components.PickupItemCardSkeleton
import com.example.recycle.feature.pickup.components.Rc
import com.example.recycle.feature.pickup.components.RcSnackbarHost
import com.example.recycle.feature.pickup.components.RcFilterChip
import com.example.recycle.feature.pickup.components.RcLargeHeader
import com.example.recycle.ui.components.EmptyView
import com.example.recycle.ui.components.ErrorView
import kotlinx.coroutines.launch

// Pemilik: Anggota 1
// Riwayat (Warga) / Pengajuan Masuk (Pengelola), LazyColumn (FR-F1-02).

private val FILTERS = listOf(FILTER_ALL) + PickupStatus.ALL

@Composable
fun PickupListScreen(
    isPengelola: Boolean,
    onAddClick: () -> Unit,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PickupViewModel = viewModel()
) {
    val state by viewModel.list.collectAsState()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message by PickupMessages.message.collectAsState()

    // Muat ulang setiap kali layar tampil lagi (setelah kirim, batal, atau ubah status).
    LaunchedEffect(isPengelola) { viewModel.loadPickups(isPengelola) }
    LaunchedEffect(message) {
        val msg = message ?: return@LaunchedEffect
        scope.launch { snackbar.showSnackbar(msg) }
        PickupMessages.consume()
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Rc.Bg)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                RcLargeHeader(
                    title = if (isPengelola) "Pengajuan Masuk" else "Setor Sampah",
                    subtitle = if (isPengelola) "Semua pengajuan jemput dari warga" else "Riwayat pengajuan jemput Anda"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FILTERS) { f ->
                        val label = if (f == FILTER_ALL) "Semua" else PickupStatus.label(f)
                        RcFilterChip(
                            label = if (state.items is UiState.Success) "$label (${state.count(f)})" else label,
                            selected = state.filter == f,
                            onClick = { viewModel.setFilter(f) }
                        )
                    }
                }
            }

            when (val items = state.items) {
                is UiState.Success -> when {
                    items.data.isEmpty() -> item(key = "empty") {
                        if (isPengelola) {
                            EmptyView(
                                title = "Belum ada pengajuan masuk",
                                message = "Pengajuan jemput dari warga akan tampil di sini.",
                                icon = Icons.Outlined.Inbox,
                                actionLabel = "Ajukan Jemput",
                                onAction = onAddClick,
                                modifier = Modifier.padding(top = 32.dp)
                            )
                        } else {
                            EmptyView(
                                title = "Belum ada pengajuan",
                                message = "Belum ada pengajuan. Mulai setor sampah dari rumah.",
                                icon = Icons.Outlined.Inventory2,
                                actionLabel = "Ajukan Jemput",
                                onAction = onAddClick,
                                modifier = Modifier.padding(top = 32.dp)
                            )
                        }
                    }

                    state.visible.isEmpty() -> item(key = "empty-filter") {
                        EmptyView(
                            title = "Tidak ada status ${PickupStatus.label(state.filter)}",
                            message = "Coba pilih filter lain untuk melihat pengajuan.",
                            icon = Icons.Outlined.SearchOff,
                            modifier = Modifier.padding(top = 32.dp)
                        )
                    }

                    else -> items(state.visible, key = { it.id }) { item ->
                        PickupItemCard(
                            item = item,
                            showRequester = isPengelola,
                            onClick = { onItemClick(item.id) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                is UiState.Error -> item(key = "error") {
                    ErrorView(
                        title = "Gagal memuat data",
                        message = items.message,
                        onRetry = { viewModel.loadPickups(isPengelola, showLoading = true) }
                    )
                }

                else -> items(4, key = { "skeleton$it" }) {
                    PickupItemCardSkeleton(Modifier.padding(horizontal = 20.dp))
                }
            }
        }

        // FAB "Ajukan Jemput" (Figma) — tersedia untuk Warga maupun Pengelola.
        ExtendedFloatingActionButton(
            onClick = onAddClick,
            icon = { Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White) },
            text = { Text("Ajukan Jemput", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium) },
            containerColor = Rc.P800,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .height(56.dp)
        )

        RcSnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )
    }
}
