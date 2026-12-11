package com.example.recycle.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.recycle.core.data.model.Profile
import com.example.recycle.feature.auth.AuthViewModel
import com.example.recycle.feature.auth.LoginScreen
import com.example.recycle.feature.auth.RegisterScreen
import com.example.recycle.feature.auth.SessionState
import com.example.recycle.feature.auth.SplashScreen
import com.example.recycle.feature.catalog.CatalogDetailScreen
import com.example.recycle.feature.catalog.CatalogFormScreen
import com.example.recycle.feature.catalog.CatalogListScreen
import com.example.recycle.feature.droppoint.DropPointDetailScreen
import com.example.recycle.feature.droppoint.DropPointFormScreen
import com.example.recycle.feature.droppoint.DropPointRepository
import com.example.recycle.feature.droppoint.DropPointViewModel
import com.example.recycle.core.data.remote.SupabaseProvider
import com.example.recycle.ui.components.ScreenWithStatusBar
import com.example.recycle.feature.education.EducationViewModel
import com.example.recycle.feature.pickup.PickupDetailScreen
import com.example.recycle.feature.pickup.PickupFormScreen
import com.example.recycle.feature.pickup.PickupSuccessScreen
import com.example.recycle.feature.profile.EditProfileScreen


// Pemilik: Bersama
// NavHost: Splash, Auth, Main, dan layar detail/form.
@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel = viewModel(),
    educationViewModel: EducationViewModel = viewModel()
){
    val navController = rememberNavController()
    val dropPointViewModel: DropPointViewModel = viewModel(
        factory = DropPointViewModel.provideFactory(
            DropPointRepository(SupabaseProvider.dropPointService)
        )
    )
    val sessionState by authViewModel.sessionState.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val isPengelola = (sessionState as? SessionState.LoggedIn)?.role == Profile.ROLE_PENGELOLA

    NavHost(
        navController = navController,
        startDestination = Routes.splash,
    ){
        composable(route = Routes.splash){
           SplashScreen(
               sessionState = sessionState,
               onSplashFinished = { isLoggedIn ->
                   navController.navigate(if (isLoggedIn) Routes.main else Routes.login){
                       popUpTo(Routes.splash){inclusive = true}
                   }
               }
           )
        }

        composable(route = Routes.login) {
            LaunchedEffect(sessionState) {
                if (sessionState is SessionState.LoggedIn) navController.goToMain()
            }
            ScreenWithStatusBar {
                LoginScreen(
                    authState = authState,
                    onLogin = authViewModel::login,
                    onRegisterClick = {
                        authViewModel.resetAuthState()
                        navController.navigate(Routes.register)
                    }
                )
            }
        }

        composable(route = Routes.register) {
            LaunchedEffect(sessionState) {
                if (sessionState is SessionState.LoggedIn) navController.goToMain()
            }
            ScreenWithStatusBar {
                RegisterScreen(
                    authState = authState,
                    onRegister = authViewModel::register,
                    onLoginClick = {
                        authViewModel.resetAuthState()
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(route = Routes.main) { mainEntry ->
            val session = sessionState
            // Permintaan pindah tab dari layar lain (mis. "Ke Beranda" di layar sukses pengajuan).
            val tabRequest by mainEntry.savedStateHandle.getStateFlow<Int?>(KEY_SELECT_TAB, null).collectAsState()
            LaunchedEffect(session) {
                if (session is SessionState.LoggedOut) {
                    navController.navigate(Routes.login) {
                        popUpTo(Routes.main) { inclusive = true }
                    }
                }
            }
            if (session is SessionState.LoggedIn) {
                ScreenWithStatusBar {
                    MainScreen(
                        session = session,
                        onLogout = authViewModel::logout,
                        onDropPointClick = { dropPoint ->
                            dropPoint.id?.let { navController.navigate(Routes.dropPointDetail(it)) }
                        },
                        onAddDropPoint = { navController.navigate(Routes.dropPointForm) },
                        onAddPickup = { navController.navigate(Routes.pickupForm()) },
                        onEditProfile = { navController.navigate(Routes.profileEdit) },
                        onPickupClick = { id -> navController.navigate(Routes.pickupDetail(id)) },
                        selectTabRequest = tabRequest,
                        onTabRequestHandled = { mainEntry.savedStateHandle[KEY_SELECT_TAB] = null },
                        dropPointViewModel = dropPointViewModel,
                        educationViewModel = educationViewModel,
                        onOpenCatalog = { navController.navigate(Routes.catalog) },
                        onCatalogItemClick = { id ->
                            if (id.isNotBlank()) navController.navigate(Routes.catalogDetail(id))
                        }
                    )
                }
            }
        }

        composable(
            route = Routes.dropPointDetail,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ){
            RedirectWhenLoggedOut(sessionState, navController)
            val dropPointId = it.arguments?.getString("id").orEmpty()
            ScreenWithStatusBar {
                DropPointDetailScreen(
                    dropPointId = dropPointId,
                    viewModel = dropPointViewModel,
                    isPengelola = isPengelola,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEdit = { id ->
                        navController.navigate(Routes.dropPointEdit(id))
                    },
                    onNavigateToCatalogDetail = { id ->
                        navController.navigate(Routes.catalogDetail(id))
                    }
                )
            }
        }

        composable(
            route = "drop_points/form?id={id}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ){ backStackEntry ->
            RedirectWhenLoggedOut(sessionState, navController)
            val editId = backStackEntry.arguments?.getString("id")
            ScreenWithStatusBar {
                DropPointFormScreen(
                    dropPointId = editId,
                    viewModel = dropPointViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSuccess = { navController.popBackStack() }
                )
            }
        }

        // ---------- Anggota 3: Katalog Harga Limbah ----------
        composable(route = Routes.catalog) {
            RedirectWhenLoggedOut(sessionState, navController)
            ScreenWithStatusBar {
                CatalogListScreen(
                    isPengelola = isPengelola,
                    onNavigateBack = { navController.popBackStack() },
                    onCategoryClick = { category ->
                        category.id?.let { navController.navigate(Routes.catalogDetail(it)) }
                    },
                    onAddClick = { navController.navigate(Routes.catalogAdd) }
                )
            }
        }

        composable(
            route = Routes.catalogDetail,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            RedirectWhenLoggedOut(sessionState, navController)
            val categoryId = backStackEntry.arguments?.getString("id").orEmpty()
            ScreenWithStatusBar {
                CatalogDetailScreen(
                    categoryId = categoryId,
                    isPengelola = isPengelola,
                    onNavigateBack = { navController.popBackStack() },
                    onEditClick = { id -> navController.navigate(Routes.catalogEdit(id)) },
                    onDropPointClick = { dropPoint ->
                        dropPoint.id?.let { navController.navigate(Routes.dropPointDetail(it)) }
                    },
                    // Anggota 1: ajukan jemput dengan jenis sampah ini terpilih.
                    onRequestPickup = { category ->
                        navController.navigate(Routes.pickupForm(category.id))
                    }
                )
            }
        }

        composable(
            route = Routes.catalogForm,
            arguments = listOf(
                navArgument("id") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            RedirectWhenLoggedOut(sessionState, navController)
            ScreenWithStatusBar {
                CatalogFormScreen(
                    categoryId = backStackEntry.arguments?.getString("id"),
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSuccess = { navController.popBackStack() }
                )
            }
        }

        // Bersama — Edit Profil.
        composable(route = Routes.profileEdit) {
            RedirectWhenLoggedOut(sessionState, navController)
            ScreenWithStatusBar {
                EditProfileScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
        }

        // Anggota 1 — Pengajuan Jemput Limbah (form, sukses, detail).
        composable(
            route = Routes.pickupForm,
            arguments = listOf(
                navArgument("categoryId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            RedirectWhenLoggedOut(sessionState, navController)
            ScreenWithStatusBar {
                PickupFormScreen(
                    presetCategoryId = backStackEntry.arguments?.getString("categoryId"),
                    onClose = { navController.popBackStack() },
                    onSubmitted = { id ->
                        navController.navigate(Routes.pickupSuccess(id)) {
                            popUpTo(Routes.pickupForm) { inclusive = true }
                        }
                    }
                )
            }
        }

        composable(
            route = Routes.pickupSuccess,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            RedirectWhenLoggedOut(sessionState, navController)
            val pickupId = backStackEntry.arguments?.getString("id").orEmpty()
            ScreenWithStatusBar {
                PickupSuccessScreen(
                    pickupId = pickupId,
                    onSeeHistory = { navController.popBackStack() },
                    onSeeDetail = {
                        navController.navigate(Routes.pickupDetail(pickupId)) {
                            popUpTo(Routes.pickupSuccess) { inclusive = true }
                        }
                    },
                    onGoHome = {
                        runCatching { navController.getBackStackEntry(Routes.main).savedStateHandle[KEY_SELECT_TAB] = 0 }
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(
            route = Routes.pickupDetail,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            RedirectWhenLoggedOut(sessionState, navController)
            ScreenWithStatusBar {
                PickupDetailScreen(
                    pickupId = backStackEntry.arguments?.getString("id").orEmpty(),
                    isPengelola = isPengelola,
                    onBack = { navController.popBackStack() },
                    onCancelled = {
                        runCatching { navController.getBackStackEntry(Routes.main).savedStateHandle[KEY_SELECT_TAB] = 1 }
                        navController.popBackStack(Routes.main, inclusive = false)
                    },
                    onRequestAgain = { categoryId ->
                        navController.navigate(Routes.pickupForm(categoryId)) {
                            popUpTo(Routes.pickupDetail) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

/** Kunci savedStateHandle untuk meminta MainScreen pindah tab. */
private const val KEY_SELECT_TAB = "select_tab"

/** Jika pengguna logout, kembali ke Login dan kosongkan back stack. */
@Composable
private fun RedirectWhenLoggedOut(sessionState: SessionState, navController: NavHostController) {
    LaunchedEffect(sessionState) {
        if (sessionState is SessionState.LoggedOut) {
            navController.navigate(Routes.login) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }
}



/** Ke Main dan hapus Login/Register dari back stack agar tombol Back tidak kembali ke sana. */
private fun NavHostController.goToMain() {
    navigate(Routes.main) {
        popUpTo(graph.id) { inclusive = true }
    }
}
