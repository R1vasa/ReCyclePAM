package com.example.recycle.feature.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recycle.core.data.model.DropPoint
import com.example.recycle.core.data.model.WasteCategory
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.catalog.components.showCatalogSuccess
import com.example.recycle.feature.catalog.components.CatalogFeedback
import com.example.recycle.feature.catalog.components.CatalogSnackbarHost
import com.example.recycle.feature.catalog.components.CATEGORY_IMAGE_RATIO
import com.example.recycle.feature.catalog.components.CategoryImage
import com.example.recycle.feature.catalog.components.WasteGroupLabel
import com.example.recycle.feature.catalog.components.formatRupiah
import com.example.recycle.feature.catalog.components.formatTanggal
import com.example.recycle.feature.catalog.components.preparationSteps
import com.example.recycle.ui.components.ErrorView
import com.example.recycle.ui.theme.BackgroundLight
import com.example.recycle.ui.theme.Dimens
import com.example.recycle.ui.theme.ErrorRed
import com.example.recycle.ui.theme.OutlineLight
import com.example.recycle.ui.theme.Primary200
import com.example.recycle.ui.theme.Primary700
import com.example.recycle.ui.theme.Primary800
import com.example.recycle.ui.theme.Primary900
import com.example.recycle.ui.theme.PureWhite
import com.example.recycle.ui.theme.SurfaceGreen
import com.example.recycle.ui.theme.TextPrimary
import com.example.recycle.ui.theme.TextSecondary

// Pemilik: Anggota 3
// Detail kategori: harga, kalkulator estimasi, cara menyiapkan, lokasi yang menerima.
@Composable
fun CatalogDetailScreen(
    categoryId: String,
    isPengelola: Boolean,
    onNavigateBack: () -> Unit,
    onEditClick: (String) -> Unit,
    onDropPointClick: (DropPoint) -> Unit,
    /** null = tombol "Ajukan Jemput" disembunyikan (mis. rute Anggota 1 belum ada). */
    onRequestPickup: ((WasteCategory) -> Unit)? = null,
    viewModel: CatalogViewModel = viewModel(factory = CatalogViewModel.Factory)
) {
    // Dimuat ulang setiap layar tampil, termasuk sesudah kembali dari form edit.
    LaunchedEffect(categoryId) { viewModel.loadCategory(categoryId) }

    val detailState by viewModel.detailState.collectAsState()
    val dropPoints by viewModel.acceptingDropPoints.collectAsState()
    val deleteState by viewModel.deleteState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Pesan sukses dari form Edit (Perubahan disimpan).
    LaunchedEffect(Unit) {
        CatalogFeedback.consume()?.let { snackbarHostState.showCatalogSuccess(it) }
    }

    LaunchedEffect(deleteState) {
        when (val state = deleteState) {
            is UiState.Success -> {
                val name = (detailState as? UiState.Success)?.data?.categoryName
                CatalogFeedback.post(if (name != null) "Kategori \"$name\" dihapus" else "Kategori dihapus")
                viewModel.resetDeleteState()
                onNavigateBack()
            }
            is UiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                viewModel.resetDeleteState()
            }
            else -> Unit
        }
    }

    if (showDeleteDialog) {
        val name = (detailState as? UiState.Success)?.data?.categoryName.orEmpty()
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus kategori ini?") },
            text = { Text("\"$name\" akan dihapus dari katalog dan tidak dapat dikembalikan.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteCategory(categoryId)
                }) { Text("Hapus", color = ErrorRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            }
        )
    }

    CatalogDetailContent(
        state = detailState,
        dropPoints = dropPoints,
        isPengelola = isPengelola,
        isDeleting = deleteState is UiState.Loading,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onEditClick = { onEditClick(categoryId) },
        onDeleteClick = { showDeleteDialog = true },
        onRetry = { viewModel.loadCategory(categoryId) },
        onDropPointClick = onDropPointClick,
        onRequestPickup = onRequestPickup
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogDetailContent(
    state: UiState<WasteCategory>,
    dropPoints: List<DropPoint>,
    isPengelola: Boolean,
    isDeleting: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onRetry: () -> Unit,
    onDropPointClick: (DropPoint) -> Unit,
    onRequestPickup: ((WasteCategory) -> Unit)?
) {
    val category = (state as? UiState.Success)?.data

    Scaffold(
        containerColor = BackgroundLight,
        snackbarHost = { CatalogSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Detail Kategori", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (isPengelola && category != null) {
                        IconButton(onClick = onEditClick, enabled = !isDeleting) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit kategori")
                        }
                        IconButton(onClick = onDeleteClick, enabled = !isDeleting) {
                            if (isDeleting) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.Delete, contentDescription = "Hapus kategori")
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundLight)
            )
        },
        bottomBar = {
            if (category != null && onRequestPickup != null) {
                Surface(color = PureWhite, shadowElevation = 8.dp) {
                    Button(
                        onClick = { onRequestPickup(category) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = Dimens.Space5, vertical = Dimens.Space3)
                            .height(Dimens.ButtonHeight),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary800)
                    ) {
                        Icon(Icons.Outlined.LocalShipping, contentDescription = null)
                        Spacer(Modifier.width(Dimens.Space2))
                        Text("Ajukan Jemput ${category.categoryName.substringBefore(' ')}", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state) {
                is UiState.Success -> DetailBody(state.data, dropPoints, onDropPointClick)
                is UiState.Error -> ErrorView(
                    title = "Kategori belum dapat dimuat",
                    message = state.message,
                    onRetry = onRetry,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(Dimens.Space5)
                )
                else -> CircularProgressIndicator(color = Primary800, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun DetailBody(
    category: WasteCategory,
    dropPoints: List<DropPoint>,
    onDropPointClick: (DropPoint) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.Space5)
            .padding(bottom = Dimens.Space6)
    ) {
        CategoryImage(
            imageUrl = category.imageUrl,
            group = category.group,
            placeholderIconSize = 64.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CATEGORY_IMAGE_RATIO)
                .clip(MaterialTheme.shapes.large)
        )

        Spacer(Modifier.height(Dimens.Space4))
        WasteGroupLabel(category.group)
        Spacer(Modifier.height(Dimens.Space2))
        Text(category.categoryName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

        Spacer(Modifier.height(Dimens.Space2))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = formatRupiah(category.pricePerUnit.toLong()),
                style = MaterialTheme.typography.displaySmall,
                color = Primary900
            )
            Spacer(Modifier.width(Dimens.Space2))
            Text(
                text = "/ ${category.unit}",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        val updated = formatTanggal(category.updatedAt ?: category.createdAt)
        Text(
            text = if (updated != null) "Harga estimasi · diperbarui $updated" else "Harga estimasi",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
            color = TextSecondary
        )

        Spacer(Modifier.height(Dimens.Space5))
        EstimateCalculator(pricePerUnit = category.pricePerUnit, unit = category.unit)

        if (!category.description.isNullOrBlank()) {
            Spacer(Modifier.height(Dimens.Space6))
            Text("Deskripsi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(Dimens.Space2))
            Text(category.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }

        Spacer(Modifier.height(Dimens.Space5))
        PreparationStepsCard(category.group.preparationSteps)

        if (dropPoints.isNotEmpty()) {
            Spacer(Modifier.height(Dimens.Space6))
            Text(
                "Diterima di ${dropPoints.size} lokasi",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(Dimens.Space3))
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
                dropPoints.take(5).forEach { dropPoint ->
                    DropPointRow(dropPoint, onClick = { onDropPointClick(dropPoint) })
                }
            }
        }
    }
}

/** Kalkulator "jumlah x harga" dengan tombol - / +. */
@Composable
private fun EstimateCalculator(pricePerUnit: Int, unit: String) {
    var quantity by rememberSaveable { mutableIntStateOf(1) }

    Column(
        Modifier
            .fillMaxWidth()
            .background(SurfaceGreen, MaterialTheme.shapes.large)
            .padding(Dimens.Space4)
    ) {
        Text("Hitung estimasi", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Spacer(Modifier.height(Dimens.Space3))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(PureWhite)
                    .border(1.dp, OutlineLight, CircleShape),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (quantity > 1) quantity-- }, enabled = quantity > 1) {
                    Icon(Icons.Default.Remove, contentDescription = "Kurangi")
                }
                Text(
                    text = "$quantity $unit",
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(56.dp)
                )
                IconButton(onClick = { if (quantity < 999) quantity++ }) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah")
                }
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("Estimasi", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = TextSecondary)
                Text(
                    text = formatRupiah(pricePerUnit.toLong() * quantity),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Primary900
                )
            }
        }
    }
}

@Composable
private fun PreparationStepsCard(steps: List<String>) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, OutlineLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(Dimens.Space4), verticalArrangement = Arrangement.spacedBy(Dimens.Space3)) {
            Text("Cara menyiapkan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            steps.forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .background(Primary200.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = Primary900)
                    }
                    Spacer(Modifier.width(Dimens.Space3))
                    Text(step, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun DropPointRow(dropPoint: DropPoint, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, OutlineLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(Dimens.Space4), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Storefront, contentDescription = null, tint = Primary700)
            Spacer(Modifier.width(Dimens.Space3))
            Column(Modifier.weight(1f)) {
                Text(
                    dropPoint.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    dropPoint.operatingHours,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
        }
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun PreviewCatalogDetail() {
    CatalogDetailContent(
        state = UiState.Success(
            WasteCategory(
                id = "1",
                categoryName = "Botol PET Bening",
                wasteGroup = "Plastik",
                pricePerUnit = 4500,
                unit = "kg",
                description = "Botol air mineral dan minuman ringan berbahan PET bening. Lepas label dan tutup agar harga lebih tinggi.",
                updatedAt = "2026-11-10T08:00:00+00:00"
            )
        ),
        dropPoints = listOf(
            DropPoint(id = "a", name = "Bank Sampah Melati Bersih", operatingHours = "Sen–Sab · 08.00–15.00"),
            DropPoint(id = "b", name = "TPS3R Hijau Lestari", operatingHours = "Sel–Min · 07.00–16.00")
        ),
        isPengelola = true,
        isDeleting = false,
        snackbarHostState = remember { SnackbarHostState() },
        onNavigateBack = {},
        onEditClick = {},
        onDeleteClick = {},
        onRetry = {},
        onDropPointClick = {},
        onRequestPickup = {}
    )
}
