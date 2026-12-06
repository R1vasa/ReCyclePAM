package com.example.recycle.feature.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recycle.core.data.model.WasteCategory
import com.example.recycle.core.data.model.WasteGroup
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.catalog.components.showCatalogSuccess
import com.example.recycle.feature.catalog.components.CatalogSnackbarHost
import com.example.recycle.feature.catalog.components.CatalogFeedback
import com.example.recycle.feature.catalog.components.CatalogItemCard
import com.example.recycle.feature.catalog.components.icon
import com.example.recycle.ui.theme.BackgroundLight
import com.example.recycle.ui.theme.Dimens
import com.example.recycle.ui.theme.InfoSurface
import com.example.recycle.ui.theme.OutlineLight
import com.example.recycle.ui.theme.Primary200
import com.example.recycle.ui.theme.Primary800
import com.example.recycle.ui.theme.Primary900
import com.example.recycle.ui.theme.PureWhite
import com.example.recycle.ui.theme.TextPrimary
import com.example.recycle.ui.theme.TextSecondary
import com.example.recycle.ui.components.EmptyView
import com.example.recycle.ui.components.ErrorView

// Pemilik: Anggota 3
// Katalog lengkap, LazyVerticalGrid 2 kolom (FR-F3-02).
@Composable
fun CatalogListScreen(
    isPengelola: Boolean,
    onNavigateBack: () -> Unit,
    onCategoryClick: (WasteCategory) -> Unit,
    onAddClick: () -> Unit,
    viewModel: CatalogViewModel = viewModel(factory = CatalogViewModel.Factory)
) {
    // Dimuat ulang setiap layar tampil, termasuk sesudah kembali dari form/detail.
    LaunchedEffect(Unit) { viewModel.loadCategories() }

    // Pesan sukses dari form Tambah atau setelah hapus di detail.
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        CatalogFeedback.consume()?.let { snackbarHostState.showCatalogSuccess(it) }
    }

    val state by viewModel.categoriesState.collectAsState()
    val visible by viewModel.visibleCategories.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val selectedGroup by viewModel.selectedGroup.collectAsState()

    CatalogListContent(
        state = state,
        categories = visible,
        searchQuery = query,
        selectedGroup = selectedGroup,
        isPengelola = isPengelola,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onGroupSelected = viewModel::onGroupSelected,
        onRetry = viewModel::loadCategories,
        onNavigateBack = onNavigateBack,
        onCategoryClick = onCategoryClick,
        onAddClick = onAddClick,
        snackbarHostState = snackbarHostState
    )
}

/** Bagian UI tanpa ViewModel, supaya bisa dipakai di Preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogListContent(
    state: UiState<List<WasteCategory>>,
    categories: List<WasteCategory>,
    searchQuery: String,
    selectedGroup: WasteGroup?,
    isPengelola: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onGroupSelected: (WasteGroup?) -> Unit,
    onRetry: () -> Unit,
    onNavigateBack: () -> Unit,
    onCategoryClick: (WasteCategory) -> Unit,
    onAddClick: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        containerColor = BackgroundLight,
        snackbarHost = { CatalogSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Katalog Harga Sampah", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundLight)
            )
        },
        floatingActionButton = {
            if (isPengelola) {
                ExtendedFloatingActionButton(
                    onClick = onAddClick,
                    containerColor = Primary800,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Tambah Kategori", fontWeight = FontWeight.SemiBold) },
                    shape = MaterialTheme.shapes.large
                )
            }
        }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Space5),
                placeholder = { Text("Cari jenis sampah", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                shape = CircleShape,
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = OutlineLight.copy(alpha = 0.6f),
                    unfocusedContainerColor = OutlineLight.copy(alpha = 0.6f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            Spacer(Modifier.height(Dimens.Space3))

            GroupFilterRow(selectedGroup = selectedGroup, onGroupSelected = onGroupSelected)

            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    state is UiState.Loading || state is UiState.Idle -> CircularProgressIndicator(
                        color = Primary800,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    state is UiState.Error -> ErrorView(
                        title = "Katalog belum dapat dimuat",
                        message = state.message,
                        onRetry = onRetry,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(Dimens.Space5)
                    )

                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = Dimens.Space5,
                            end = Dimens.Space5,
                            top = Dimens.Space3,
                            bottom = 96.dp // ruang untuk FAB
                        ),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.Space3),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space3)
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) { PriceInfoBanner() }

                        if (categories.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                val isFiltering = searchQuery.isNotBlank() || selectedGroup != null
                                EmptyView(
                                    title = if (isFiltering) "Tidak ada yang cocok" else "Belum ada kategori sampah",
                                    message = when {
                                        isFiltering -> "Coba kata kunci lain atau pilih \"Semua\"."
                                        isPengelola -> "Tambahkan kategori pertama agar warga tahu nilai sampahnya."
                                        else -> "Katalog harga akan tampil setelah pengelola menambahkannya."
                                    },
                                    icon = Icons.Default.Search,
                                    actionLabel = if (isFiltering) "Tampilkan semua" else null,
                                    onAction = if (isFiltering) {
                                        {
                                            onSearchQueryChange("")
                                            onGroupSelected(null)
                                        }
                                    } else null,
                                    modifier = Modifier.padding(top = Dimens.Space6)
                                )
                            }
                        }

                        items(categories, key = { it.id ?: it.categoryName }) { category ->
                            CatalogItemCard(category = category, onClick = { onCategoryClick(category) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupFilterRow(selectedGroup: WasteGroup?, onGroupSelected: (WasteGroup?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.Space5),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space2)
    ) {
        item {
            GroupChip(label = "Semua", icon = null, selected = selectedGroup == null) { onGroupSelected(null) }
        }
        items(WasteGroup.entries) { group ->
            GroupChip(label = group.label, icon = group.icon, selected = selectedGroup == group) {
                // Ketuk chip yang sedang aktif untuk kembali ke "Semua".
                onGroupSelected(if (selectedGroup == group) null else group)
            }
        }
    }
}

@Composable
private fun GroupChip(label: String, icon: ImageVector?, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = {
            when {
                selected -> Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        },
        shape = MaterialTheme.shapes.small,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = PureWhite,
            selectedContainerColor = Primary200.copy(alpha = 0.6f),
            selectedLabelColor = Primary900,
            selectedLeadingIconColor = Primary900
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = OutlineLight,
            selectedBorderColor = Color.Transparent
        )
    )
}

@Composable
private fun PriceInfoBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(InfoSurface, MaterialTheme.shapes.medium)
            .padding(Dimens.Space4),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Default.Info,
            contentDescription = null,
            tint = TextPrimary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(Dimens.Space3))
        Text(
            text = "Harga adalah estimasi rata-rata bank sampah mitra. " +
                "Harga final ditentukan saat penimbangan.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun PreviewCatalogList() {
    val sample = listOf(
        WasteCategory("1", "Botol PET Bening", "Plastik", 4500, "kg", "Botol air mineral dan minuman ringan berbahan PET bening."),
        WasteCategory("2", "Gelas Plastik PP", "Plastik", 3000, "kg", "Gelas air mineral dan wadah minuman berbahan PP."),
        WasteCategory("3", "Kardus", "Kertas", 2000, "kg", "Kardus bekas kemasan dalam kondisi kering."),
        WasteCategory("4", "Koran & HVS", "Kertas", 2500, "kg", "Koran dan kertas HVS bekas.")
    )
    CatalogListContent(
        state = UiState.Success(sample),
        categories = sample,
        searchQuery = "",
        selectedGroup = null,
        isPengelola = true,
        onSearchQueryChange = {},
        onGroupSelected = {},
        onRetry = {},
        onNavigateBack = {},
        onCategoryClick = {},
        onAddClick = {}
    )
}
