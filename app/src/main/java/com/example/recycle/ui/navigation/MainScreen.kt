package com.example.recycle.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recycle.core.data.model.EducationTip
import com.example.recycle.core.data.model.DropPoint
import com.example.recycle.core.util.rememberHasInternetConnection
import com.example.recycle.feature.auth.SessionState
import com.example.recycle.feature.droppoint.DropPointListScreen
import com.example.recycle.feature.droppoint.DropPointViewModel
import com.example.recycle.feature.education.EducationNavGraph
import com.example.recycle.feature.education.EducationViewModel
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.catalog.CatalogViewModel
import com.example.recycle.feature.catalog.components.formatRupiah
import com.example.recycle.feature.home.CatalogItemSummary
import com.example.recycle.feature.home.HomeScreen
import com.example.recycle.feature.pickup.PickupListScreen
import com.example.recycle.feature.profile.ProfileScreen
import com.example.recycle.feature.profile.ProfileViewModel
import com.example.recycle.feature.profile.initialsOf
import com.example.recycle.ui.theme.Dimens
import com.example.recycle.ui.theme.Primary800
import com.example.recycle.ui.theme.ReCycleTheme
import com.example.recycle.ui.theme.TextPrimary
import com.example.recycle.ui.theme.TextSecondary

@Composable
fun MainScreen(
    session: SessionState.LoggedIn,
    onLogout: () -> Unit,
    onDropPointClick: (DropPoint) -> Unit = {},
    onAddDropPoint: () -> Unit = {},
    onAddPickup: () -> Unit = {},
    onPickupClick: (String) -> Unit = {},
    selectTabRequest: Int? = null,
    onTabRequestHandled: () -> Unit = {},
    dropPointViewModel: DropPointViewModel,
    educationViewModel: EducationViewModel = viewModel(),
    // Anggota 3 — Katalog Harga
    onOpenCatalog: () -> Unit = {},
    onCatalogItemClick: (String) -> Unit = {},
    catalogViewModel: CatalogViewModel = viewModel(key = "catalog_home", factory = CatalogViewModel.Factory),
    // Bersama — Profil
    onEditProfile: () -> Unit = {},
    profileViewModel: ProfileViewModel = viewModel(key = "profile_main")
) {
    val hasInternetConnection = rememberHasInternetConnection()

    // Anggota 3: 4 kategori pertama dari waste_categories untuk grid di Beranda.
    LaunchedEffect(hasInternetConnection) {
        if (hasInternetConnection) catalogViewModel.loadCategories()
    }
    val catalogState by catalogViewModel.categoriesState.collectAsState()
    val catalogItems = (catalogState as? UiState.Success)?.data.orEmpty().take(4).map { category ->
        CatalogItemSummary(
            id = category.id.orEmpty(),
            name = category.categoryName,
            category = category.group.label,
            priceFormatted = formatRupiah(category.pricePerUnit.toLong()),
            description = category.description.orEmpty(),
            imageUrl = category.imageUrl?.takeIf { it.isNotBlank() }
        )
    }

    // Profil: nama lengkap untuk sapaan Beranda + data tab Profil (dimuat ulang saat kembali dari Edit Profil).
    LaunchedEffect(Unit) { profileViewModel.loadProfile() }
    val profileState by profileViewModel.state.collectAsState()
    val profileName = profileState.data?.name?.takeIf { it.isNotBlank() }

    // Sinkronisasi data tips saat MainScreen dimuat (setelah user login)
    LaunchedEffect(hasInternetConnection) {
        if (hasInternetConnection) {
            educationViewModel.loadTips()
        }
    }

    MainScreenContent(
        session = session,
        educationTips = educationViewModel.featuredTips.ifEmpty { educationViewModel.allTips.take(5) },
        onLogout = onLogout,
        onDropPointClick = onDropPointClick,
        onAddDropPoint = onAddDropPoint,
        onAddPickup = onAddPickup,
        onPickupClick = onPickupClick,
        selectTabRequest = selectTabRequest,
        onTabRequestHandled = onTabRequestHandled,
        dropPointViewModel = dropPointViewModel,
        isOffline = !hasInternetConnection,
        onRetry = educationViewModel::loadTips,
        educationViewModel = educationViewModel,
        catalogItems = catalogItems,
        onOpenCatalog = onOpenCatalog,
        onCatalogItemClick = onCatalogItemClick,
        profileName = profileName,
        profileViewModel = profileViewModel,
        onEditProfile = onEditProfile
    )
}

@Composable
private fun MainScreenContent(
    session: SessionState.LoggedIn,
    educationTips: List<EducationTip>,
    onLogout: () -> Unit,
    onDropPointClick: (DropPoint) -> Unit = {},
    onAddDropPoint: () -> Unit = {},
    onAddPickup: () -> Unit = {},
    onPickupClick: (String) -> Unit = {},
    selectTabRequest: Int? = null,
    onTabRequestHandled: () -> Unit = {},
    dropPointViewModel: DropPointViewModel? = null,
    isOffline: Boolean = false,
    onRetry: () -> Unit = {},
    educationViewModel: EducationViewModel = viewModel(),
    catalogItems: List<CatalogItemSummary> = previewCatalog,
    onOpenCatalog: () -> Unit = {},
    onCatalogItemClick: (String) -> Unit = {},
    profileName: String? = null,
    profileViewModel: ProfileViewModel? = null,
    onEditProfile: () -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isViewingEducation by rememberSaveable { mutableStateOf(false) }
    var educationInitialArticleId by rememberSaveable { mutableStateOf<String?>(null) }
    var showBottomBar by rememberSaveable { mutableStateOf(true) }

    // Permintaan pindah tab dari luar (mis. tombol "Ke Beranda" setelah kirim pengajuan).
    LaunchedEffect(selectTabRequest) {
        if (selectTabRequest != null) {
            selectedTab = selectTabRequest
            isViewingEducation = false
            showBottomBar = true
            onTabRequestHandled()
        }
    }

    LaunchedEffect(isViewingEducation) {
        if (isViewingEducation) {
            educationViewModel.loadTips()
        }
    }

    // Sapaan memakai nama lengkap dari profil; bila belum ada, pakai nama dari email.
    val displayName = profileName
        ?: session.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
        ?: "Rina"
    val userInitials = initialsOf(displayName)

    Scaffold(
        bottomBar = {
            if (showBottomBar && !isViewingEducation) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .navigationBarsPadding()
                ) {
                    NavigationBar(
                        modifier = Modifier.height(Dimens.BottomNavHeight),
                        windowInsets = WindowInsets(0.dp),
                        containerColor = Color.White,
                        tonalElevation = 0.dp
                    ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Primary800,
                        selectedTextColor = Primary800,
                        indicatorColor = Color(0xFFDCF3D5),
                        unselectedIconColor = Color(0xFF5F6368),
                        unselectedTextColor = Color(0xFF5F6368)
                    )

                    // 1. Tab Beranda
                    NavigationBarItem(
                        selected = selectedTab == 0 && !isViewingEducation,
                        onClick = {
                            selectedTab = 0
                            isViewingEducation = false
                            showBottomBar = true
                        },
                        icon = { Icon(Icons.Outlined.Home, contentDescription = "Beranda") },
                        label = { Text("Beranda") },
                        colors = navColors
                    )

                    // 2. Tab Setor Sampah
                    NavigationBarItem(
                        selected = selectedTab == 1 && !isViewingEducation,
                        onClick = {
                            selectedTab = 1
                            isViewingEducation = false
                            showBottomBar = true
                        },
                        icon = { Icon(Icons.Outlined.Recycling, contentDescription = if (session.isPengelola) "Pengajuan" else "Setor Sampah") },
                        label = { Text(if (session.isPengelola) "Pengajuan" else "Setor Sampah") },
                        colors = navColors
                    )

                    // 3. Tab Lokasi (Direktori Bank Sampah)
                    NavigationBarItem(
                        selected = selectedTab == 2 && !isViewingEducation,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Outlined.LocationOn, contentDescription = "Lokasi") },
                        label = { Text("Lokasi") },
                        colors = navColors
                    )

                    // 4. Tab Profil
                    NavigationBarItem(
                        selected = selectedTab == 3 && !isViewingEducation,
                        onClick = {
                            selectedTab = 3
                            isViewingEducation = false
                            showBottomBar = true
                        },
                        icon = { Icon(Icons.Outlined.Person, contentDescription = "Profil") },
                        label = { Text("Profil") },
                        colors = navColors
                    )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isViewingEducation) {
            Box(modifier = Modifier.padding(innerPadding)) {
                EducationNavGraph(
                    viewModel = educationViewModel,
                    isPengelola = session.isPengelola,
                    initialArticleId = educationInitialArticleId,
                    onExitEducation = {
                        isViewingEducation = false
                        educationInitialArticleId = null
                        selectedTab = 0
                        showBottomBar = true
                    },
                    onBottomBarVisibilityChanged = { visible ->
                        showBottomBar = visible
                    }
                )
            }
        } else {
            when (selectedTab) {
                0 -> {
                    HomeScreen(
                        userName = displayName,
                        userGreeting = "Selamat siang,",
                        userInitials = userInitials,
                        educationTips = educationTips,
                        catalogItems = catalogItems,
                        isOffline = isOffline,
                        onRetry = onRetry,
                        onNotificationClick = { /* Notifikasi */ },
                        onAjukanJemputClick = {
                            onAddPickup()
                        },
                        onPricesClick = onOpenCatalog,
                        onLocationClick = { selectedTab = 2 },
                        onEducationClick = {
                            educationInitialArticleId = null
                            isViewingEducation = true
                        },
                        onHistoryClick = {
                            selectedTab = 1
                        },
                        onSeeAllEducationClick = {
                            educationInitialArticleId = null
                            isViewingEducation = true
                        },
                        onEducationItemClick = { tip: EducationTip ->
                            educationViewModel.selectArticle(tip.id)
                            educationInitialArticleId = tip.id
                            isViewingEducation = true
                        },
                        onSeeAllCatalogClick = onOpenCatalog,
                        onCatalogItemClick = { item -> onCatalogItemClick(item.id) },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                1 -> PickupListScreen(
                    isPengelola = session.isPengelola,
                    onAddClick = onAddPickup,
                    onItemClick = onPickupClick,
                    modifier = Modifier.padding(innerPadding)
                )

                2 -> dropPointViewModel?.let { sharedDropPointViewModel ->
                    DropPointListScreen(
                        isPengelola = session.isPengelola,
                        viewModel = sharedDropPointViewModel,
                        onDropPointClick = onDropPointClick,
                        onNavigateToAdd = onAddDropPoint,
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                3 -> profileViewModel?.let { vm ->
                    ProfileScreen(
                        viewModel = vm,
                        isPengelola = session.isPengelola,
                        onEditProfile = onEditProfile,
                        onOpenHistory = { selectedTab = 1 },
                        onOpenCatalog = onOpenCatalog,
                        onOpenEducation = { isViewingEducation = true },
                        onLogout = onLogout,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

/** Data contoh katalog, hanya untuk Preview. Data asli datang dari CatalogViewModel. */
private val previewCatalog = listOf(
    CatalogItemSummary("1", "Botol PET Bening", "Plastik", "Rp 4.500", "Botol air mineral dan minuman ringan berbahan"),
    CatalogItemSummary("2", "Gelas Plastik PP", "Plastik", "Rp 3.000", "Gelas air mineral dan wadah minuman berbahan"),
    CatalogItemSummary("3", "Kardus", "Kertas", "Rp 2.000", "Kardus bekas kemasan dalam kondisi kering. Lipat"),
    CatalogItemSummary("4", "Koran & HVS", "Kertas", "Rp 2.500", "Koran bekas, kertas HVS, dan buku tulis. Hindari")
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewMain() {
    val previewTips = listOf(
        EducationTip(
            id = "1",
            title = "Panduan Memilah Sampah Rumah Tangga dalam 5 Langkah",
            category = "Pemilahan",
            content = "Memilah sampah dari rumah membantu proses daur ulang lebih cepat dan bernilai.",
            authorName = "Tim ReCycle",
            isFeatured = true
        ),
        EducationTip(
            id = "2",
            title = "Kenapa Botol Plastik Harus Dibilas Sebelum Disetor?",
            category = "Daur Ulang",
            content = "Sisa minuman dapat mencemari tumpukan plastik lainnya di bank sampah.",
            authorName = "Tim ReCycle",
            isFeatured = true
        )
    )

    ReCycleTheme {
        MainScreenContent(
            session = SessionState.LoggedIn("warga@contoh.com", "warga"),
            educationTips = previewTips,
            onLogout = {}
        )
    }
}
