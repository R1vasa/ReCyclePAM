package com.example.recycle.feature.droppoint

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.recycle.core.data.model.DropPoint
import com.example.recycle.core.data.remote.SupabaseProvider
import com.example.recycle.core.util.getCurrentLocation
import com.example.recycle.feature.droppoint.components.DropPointItemCard
import com.example.recycle.ui.components.EmptyView
import com.example.recycle.ui.components.ErrorView
import com.example.recycle.ui.theme.BackgroundLight
import com.example.recycle.ui.theme.Dimens
import com.example.recycle.ui.theme.Primary800
import com.example.recycle.ui.theme.TextSecondary
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

private val categories = listOf("Buka sekarang", "Plastik", "Kertas", "Logam", "Kaca")

// Pemilik: Anggota 2
// Daftar bank sampah, LazyColumn.
@Composable
fun DropPointListScreen(
    onNavigateToAdd: () -> Unit = {},
    isPengelola: Boolean = false,
    modifier: Modifier = Modifier,
    viewModel: DropPointViewModel = viewModel(
        factory = DropPointViewModel.provideFactory(
            DropPointRepository(SupabaseProvider.dropPointService)
        )
    ),
    onDropPointClick: (DropPoint) -> Unit = {}
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val fetchCurrentLocation: () -> Unit = {
        coroutineScope.launch {
            try {
                val location = getCurrentLocation(context)
                if (location != null) {
                    viewModel.updateUserLocation(location.latitude, location.longitude)
                } else {
                    viewModel.clearUserLocation()
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                viewModel.clearUserLocation()
            }
        }
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) fetchCurrentLocation() else viewModel.clearUserLocation()
    }

    LaunchedEffect(viewModel) {
        val hasLocationPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        when {
            hasLocationPermission -> fetchCurrentLocation()
            !uiState.hasAttemptedLocationPermission -> {
                viewModel.markLocationPermissionAttempted()
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            else -> viewModel.clearUserLocation()
        }
    }

    DropPointListContent(
        daftarLokasi = uiState.daftarLokasi,
        searchQuery = uiState.searchQuery,
        selectedCategory = uiState.selectedCategory,
        isLoading = uiState.isLoading,
        isPengelola = isPengelola,
        modifier = modifier,
        errorMessage = uiState.errorMessage,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onCategorySelected = viewModel::onCategorySelected,
        onRetry = viewModel::fetchDaftarLokasi,
        distanceOf = viewModel::hitungJarakKm,
        isOpen = { viewModel.isSedangBuka(it.operatingHours) },
        onDropPointClick = onDropPointClick,
        onAddClick = onNavigateToAdd
    )
}

/** Bagian UI tanpa ViewModel, supaya bisa dipakai di Preview. */
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun DropPointListContent(
    daftarLokasi: List<DropPoint>,
    searchQuery: String,
    selectedCategory: String,
    isLoading: Boolean,
    isPengelola: Boolean = false,
    isOffline: Boolean = false,
    modifier: Modifier = Modifier,
    errorMessage: String?,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onRetry: () -> Unit,
    distanceOf: (DropPoint) -> Double?,
    isOpen: (DropPoint) -> Boolean,
    onDropPointClick: (DropPoint) -> Unit,
    onAddClick: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = BackgroundLight,
        floatingActionButton = {
            if (isPengelola) {
                ExtendedFloatingActionButton(
                    onClick = onAddClick,
                    containerColor = Primary800,
                    contentColor = Color.White,
                    icon = {
                        Icon(
                            Icons.Outlined.AddLocationAlt,
                            contentDescription = null,
                            tint = Color.White
                        )
                    },
                    text = {
                        Text(
                            "Tambah Lokasi",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = BackgroundLight)
                    .statusBarsPadding()
                    .padding(top = 16.dp, bottom = 16.dp)
            ) {
                Text(
                    text = "Lokasi Setor",
                    modifier = Modifier.padding(horizontal = Dimens.Space5),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Bank sampah & titik pengumpulan terdekat",
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .padding(horizontal = Dimens.Space5),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundLight)
                    .padding(top = 12.dp, bottom = 12.dp)
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.Space5),
                    placeholder = {
                        Text("Cari nama atau kecamatan", color = Color(0xFF5A5D56))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cari",
                            tint = Color(0xFF5A5D56)
                        )
                    },
                    shape = CircleShape,
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFECEEE8),
                        unfocusedContainerColor = Color(0xFFECEEE8),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = Dimens.Space5),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { onCategorySelected(category) },
                            label = { Text(category) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White
                            )
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(BackgroundLight)
                ) {
                    when {
                        isLoading && daftarLokasi.isEmpty() -> {
                            CircularProgressIndicator(
                                color = Primary800,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }

                        errorMessage != null && daftarLokasi.isEmpty() -> {
                            ErrorView(
                                title = "Gagal memuat data",
                                message = errorMessage,
                                onRetry = onRetry,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }

                        daftarLokasi.isEmpty() -> {
                            val hasActiveFilter = searchQuery.isNotBlank() || selectedCategory.isNotBlank()
                            EmptyView(
                                title = if (hasActiveFilter) "Lokasi tidak ditemukan" else "Belum ada lokasi",
                                message = if (hasActiveFilter) {
                                    "Coba ubah kata kunci atau filter untuk melihat lokasi lain."
                                } else {
                                    "Belum ada bank sampah terdaftar di sekitar Anda."
                                },
                                icon = Icons.Outlined.LocationOff,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(Dimens.Space4),
                                verticalArrangement = Arrangement.spacedBy(Dimens.Space3)
                            ) {
                                items(daftarLokasi, key = { it.id ?: it.name }) { dropPoint ->
                                    DropPointItemCard(
                                        dropPoint = dropPoint,
                                        distanceKm = distanceOf(dropPoint),
                                        isOpen = isOpen(dropPoint),
                                        onClick = { onDropPointClick(dropPoint) }
                                    )
                                }
                            }
                        }
                    }
                }

            }
        }
    }
}

@Preview
@Composable
fun PreviewDropPointList(){
    DropPointListContent(
        daftarLokasi = listOf(
            DropPoint(
                id = "dp-1",
                name = "Bank Sampah Melati",
                address = "Jl. Melati Raya No. 12, Cipete Utara, Jakarta Selatan",
                operatingHours = "Sen–Sab · 08.00–15.00",
                acceptedWaste = "Plastik, Kertas, Logam"
            ),
            DropPoint(
                id = "dp-2",
                name = "Pengepul Maju Jaya",
                address = "Jl. Kenanga No. 5, Kebayoran Baru, Jakarta Selatan",
                operatingHours = "Setiap hari · 07.00–17.00",
                acceptedWaste = "Kaca, Elektronik"
            )
        ),
        searchQuery = "",
        selectedCategory = "",
        isLoading = false,
        errorMessage = null,
        onSearchQueryChange = {},
        onCategorySelected = {},
        onRetry = {},
        distanceOf = { 1.2 },
        isOpen = { it.id == "dp-2" },
        onDropPointClick = {},
        onAddClick = {},
        isPengelola = true
    )
}
