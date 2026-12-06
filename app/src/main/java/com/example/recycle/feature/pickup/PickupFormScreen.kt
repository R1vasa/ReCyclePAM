package com.example.recycle.feature.pickup

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EditOff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonPinCircle
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recycle.core.data.model.PickupCategoryOption
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.pickup.PickupViewModel.Companion.MAX_NOTES
import com.example.recycle.feature.pickup.components.AlertTone
import com.example.recycle.feature.pickup.components.IconCircle
import com.example.recycle.feature.pickup.components.PhotoSourceOptions
import com.example.recycle.feature.pickup.components.PhotoUploadSection
import com.example.recycle.feature.pickup.components.Rc
import com.example.recycle.feature.pickup.components.RcSnackbarHost
import com.example.recycle.feature.pickup.components.RcActionBar
import com.example.recycle.feature.pickup.components.RcBottomSheet
import com.example.recycle.feature.pickup.components.RcButton
import com.example.recycle.feature.pickup.components.RcButtonVariant
import com.example.recycle.feature.pickup.components.RcDialog
import com.example.recycle.feature.pickup.components.RcInlineAlert
import com.example.recycle.feature.pickup.components.RcOption
import com.example.recycle.feature.pickup.components.RcSelectField
import com.example.recycle.feature.pickup.components.RcText
import com.example.recycle.feature.pickup.components.RcTextField
import com.example.recycle.feature.pickup.components.RcTopBar
import com.example.recycle.feature.pickup.components.categoryIcon
import com.example.recycle.feature.pickup.components.estimateRupiah
import com.example.recycle.feature.pickup.components.isPerKg
import com.example.recycle.feature.pickup.components.rupiah
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Pemilik: Anggota 1
// Form ajukan jemput + kamera/galeri (FR-F1-01).

@Composable
fun PickupFormScreen(
    presetCategoryId: String?,
    onClose: () -> Unit,
    onSubmitted: (pickupId: String) -> Unit,
    viewModel: PickupViewModel = viewModel()
) {
    val state by viewModel.form.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showPhotoSheet by rememberSaveable { mutableStateOf(false) }
    var showCategorySheet by rememberSaveable { mutableStateOf(false) }
    var showDropPointSheet by rememberSaveable { mutableStateOf(false) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var pendingCamera by rememberSaveable { mutableStateOf<String?>(null) } // "uri|namaFile"

    LaunchedEffect(Unit) { viewModel.prepareForm(presetCategoryId) }
    LaunchedEffect(state.submit) {
        (state.submit as? UiState.Success)?.let { onSubmitted(it.data) }
    }
    LaunchedEffect(state.snackMessage) {
        val msg = state.snackMessage ?: return@LaunchedEffect
        scope.launch { snackbar.showSnackbar(msg) }
        viewModel.onSnackShown()
    }

    // ---------- Galeri (Photo Picker, tanpa izin) ----------
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.onPhotoPicked(it) }
    }

    // ---------- Kamera (FileProvider + izin CAMERA bila dideklarasikan di manifest) ----------
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val pending = pendingCamera
        pendingCamera = null
        if (ok && pending != null) {
            val (uri, name) = pending.split("|", limit = 2)
            viewModel.onPhotoPicked(Uri.parse(uri), name)
        }
    }
    val launchCamera: () -> Unit = {
        try {
            val name = "IMG_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
            val dir = File(context.cacheDir, "pickup_photos").apply { mkdirs() }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.pickup.fileprovider", File(dir, name))
            pendingCamera = "$uri|$name"
            cameraLauncher.launch(uri)
        } catch (e: IllegalArgumentException) {
            // FileProvider belum didaftarkan di AndroidManifest.
            scope.launch { snackbar.showSnackbar("Kamera belum dapat digunakan. Pilih foto dari galeri.") }
        } catch (e: ActivityNotFoundException) {
            scope.launch { snackbar.showSnackbar("Aplikasi kamera tidak ditemukan. Pilih foto dari galeri.") }
        }
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera()
        else scope.launch { snackbar.showSnackbar("Izin kamera ditolak. Anda tetap bisa memilih foto dari galeri.") }
    }
    val openCamera: () -> Unit = {
        showPhotoSheet = false
        val needsPermission = context.declaresPermission(Manifest.permission.CAMERA) &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) cameraPermission.launch(Manifest.permission.CAMERA) else launchCamera()
    }
    val openGallery: () -> Unit = {
        showPhotoSheet = false
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val tryClose: () -> Unit = { if (state.isDirty) confirmLeave = true else onClose() }
    BackHandler(enabled = state.isDirty && !state.isSubmitting) { confirmLeave = true }

    Scaffold(
        containerColor = Rc.Bg,
        topBar = { RcTopBar("Ajukan Jemput", onBack = tryClose, backIcon = Icons.Filled.Close) },
        bottomBar = {
            RcActionBar {
                RcButton(
                    text = "Kirim Pengajuan",
                    onClick = viewModel::submit,
                    icon = Icons.AutoMirrored.Filled.Send,
                    loading = state.isSubmitting,
                    large = true,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        snackbarHost = { RcSnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            (state.submit as? UiState.Error)?.let { RcInlineAlert(AlertTone.Error, it.message) }

            // ---------- Foto ----------
            Column {
                Text(
                    buildAnnotatedString {
                        append("Foto sampah")
                        withStyle(SpanStyle(color = Rc.Err)) { append(" *") }
                    },
                    style = RcText.Label
                )
                Text(
                    "Wajib. Membantu petugas memperkirakan muatan kendaraan.",
                    style = RcText.Small,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                PhotoUploadSection(
                    photo = state.photo,
                    error = state.errors.photo,
                    onPick = { showPhotoSheet = true },
                    onRetry = viewModel::retryUpload,
                    onRemove = viewModel::removePhoto
                )
            }

            // ---------- Detail sampah ----------
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Detail sampah", style = RcText.Label)
                val categories = state.categories
                if (categories is UiState.Error) {
                    RcInlineAlert(AlertTone.Error, "Jenis sampah gagal dimuat. ${categories.message}")
                    RcButton("Muat ulang jenis sampah", viewModel::loadCategories, variant = RcButtonVariant.Outlined)
                } else if (categories is UiState.Success && categories.data.isEmpty()) {
                    RcInlineAlert(AlertTone.Info, "Belum ada jenis sampah di katalog. Minta Pengelola menambahkannya terlebih dahulu.")
                }
                RcSelectField(
                    label = "Jenis sampah",
                    value = state.categoryId,
                    options = state.categoryList.map { c ->
                        RcOption(
                            value = c.id,
                            label = c.name,
                            sub = c.pricePerUnit?.let { p -> "${rupiah(p.toDouble())}/${c.unit ?: "kg"}" },
                            icon = categoryIcon(c.name)
                        )
                    },
                    onSelect = viewModel::onCategoryChange,
                    sheetTitle = "Pilih jenis sampah",
                    leading = Icons.Outlined.Category,
                    error = state.errors.category,
                    required = true,
                    loading = categories is UiState.Loading,
                    expanded = showCategorySheet,
                    onExpandedChange = { showCategorySheet = it }
                )
                RcTextField(
                    label = "Perkiraan berat",
                    value = state.weight,
                    onValueChange = viewModel::onWeightChange,
                    leading = Icons.Outlined.Scale,
                    placeholder = "Contoh: 3,5",
                    suffix = "kg",
                    required = true,
                    error = state.errors.weight,
                    helper = "Perkiraan saja, berat final ditimbang oleh petugas",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                state.selectedCategory?.let { EstimateCard(it, state.weightValue) }
            }

            // ---------- Lokasi ----------
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Lokasi penjemputan", style = RcText.Label)
                Column {
                    RcTextField(
                        label = "Alamat penjemputan",
                        value = state.address,
                        onValueChange = viewModel::onAddressChange,
                        leading = Icons.Outlined.Home,
                        placeholder = "Nama jalan, nomor rumah, RT/RW, kelurahan",
                        required = true,
                        multilineRows = 3,
                        error = state.errors.address
                    )
                    if (state.profileAddress.isNotBlank() && state.address != state.profileAddress) {
                        Row(
                            Modifier
                                .padding(top = 8.dp)
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(1.dp, Rc.Outline2, RoundedCornerShape(8.dp))
                                .clickable(onClick = viewModel::useProfileAddress)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.PersonPinCircle, null, tint = Rc.Ink2, modifier = Modifier.size(18.dp))
                            Text("Gunakan alamat profil", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Rc.Ink2)
                        }
                    }
                }
                if (state.dropPointsLoaded && state.dropPoints.isEmpty()) {
                    RcInlineAlert(AlertTone.Info, "Daftar bank sampah belum tersedia. Periksa koneksi atau minta Pengelola menambahkannya.")
                }
                RcSelectField(
                    label = "Bank sampah tujuan",
                    value = state.dropPointId,
                    options = state.dropPoints.map { dp ->
                        RcOption(dp.id.orEmpty(), dp.name, dp.address.takeIf { it.isNotBlank() }, Icons.Outlined.Storefront)
                    },
                    onSelect = viewModel::onDropPointChange,
                    sheetTitle = "Pilih bank sampah tujuan",
                    leading = Icons.Outlined.Storefront,
                    error = state.errors.dropPoint,
                    required = true,
                    loading = !state.dropPointsLoaded,
                    expanded = showDropPointSheet,
                    onExpandedChange = { showDropPointSheet = it }
                )
                RcTextField(
                    label = "Catatan untuk petugas (opsional)",
                    value = state.notes,
                    onValueChange = viewModel::onNotesChange,
                    leading = Icons.Outlined.EditNote,
                    placeholder = "Contoh: Karung di depan pagar hijau",
                    multilineRows = 2,
                    maxLength = MAX_NOTES
                )
            }

            RcInlineAlert(
                AlertTone.Info,
                "Petugas akan mengonfirmasi jadwal penjemputan maksimal 1×24 jam setelah pengajuan dikirim."
            )
        }
    }

    if (showPhotoSheet) {
        RcBottomSheet(title = "Tambah foto sampah", onDismiss = { showPhotoSheet = false }) {
            PhotoSourceOptions(onCamera = openCamera, onGallery = openGallery)
        }
    }

    if (confirmLeave) {
        RcDialog(
            icon = Icons.Outlined.EditOff,
            title = "Buang pengajuan?",
            body = { Text("Data yang sudah Anda isi akan hilang.", style = RcText.BodyMedium) },
            confirmLabel = "Buang",
            cancelLabel = "Lanjut mengisi",
            destructive = true,
            redIcon = false,
            onConfirm = {
                confirmLeave = false
                viewModel.removePhoto()
                onClose()
            },
            onDismiss = { confirmLeave = false }
        )
    }
}

/** Kotak "Estimasi pendapatan" di bawah field berat (harga dari waste_categories). */
@Composable
private fun EstimateCard(cat: PickupCategoryOption, weight: Double?) {
    val estimate = estimateRupiah(cat.pricePerUnit, cat.unit, weight)
    val price = cat.pricePerUnit
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Rc.SGreen)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconCircle(Icons.Outlined.Payments, size = 40.dp, bg = Color.White)
        Column(Modifier.weight(1f)) {
            Text("Estimasi pendapatan", style = RcText.Small)
            Text(
                when {
                    estimate != null -> rupiah(estimate)
                    price != null && !isPerKg(cat.unit) -> "${rupiah(price.toDouble())}/${cat.unit ?: "pcs"}"
                    else -> "Rp –"
                },
                fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = Rc.P900
            )
            Text(
                when {
                    price == null -> "Harga ditentukan saat penimbangan oleh petugas."
                    !isPerKg(cat.unit) -> "Dihitung per buah saat verifikasi petugas."
                    else -> "${rupiah(price.toDouble())}/kg · harga final saat penimbangan"
                },
                style = RcText.Small
            )
        }
    }
}

/** true bila izin dideklarasikan di AndroidManifest (jika ya, wajib diminta saat runtime). */
private fun Context.declaresPermission(permission: String): Boolean = runCatching {
    @Suppress("DEPRECATION")
    packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
        .requestedPermissions?.contains(permission) == true
}.getOrDefault(false)
