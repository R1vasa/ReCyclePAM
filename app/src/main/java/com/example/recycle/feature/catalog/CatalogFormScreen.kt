package com.example.recycle.feature.catalog

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.recycle.core.data.model.WasteCategory
import com.example.recycle.core.data.model.WasteGroup
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.catalog.components.CatalogFeedback
import com.example.recycle.feature.catalog.components.CatalogSnackbarHost
import com.example.recycle.feature.catalog.components.CATEGORY_IMAGE_RATIO
import com.example.recycle.feature.catalog.components.ImageCropDialog
import com.example.recycle.feature.catalog.components.icon
import com.example.recycle.ui.theme.BackgroundLight
import com.example.recycle.ui.theme.Dimens
import com.example.recycle.ui.theme.ErrorRed
import com.example.recycle.ui.theme.OutlineLight
import com.example.recycle.ui.theme.Primary200
import com.example.recycle.ui.theme.Primary500
import com.example.recycle.ui.theme.Primary700
import com.example.recycle.ui.theme.Primary800
import com.example.recycle.ui.theme.Primary900
import com.example.recycle.ui.theme.PureWhite
import com.example.recycle.ui.theme.SurfaceGreen
import com.example.recycle.ui.theme.TextSecondary

private const val DESCRIPTION_MAX = 200
private const val PRICE_MAX_DIGITS = 9

// Pemilik: Anggota 3
// Form tambah/edit kategori (Pengelola). FR-F3-01 & FR-F3-03.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogFormScreen(
    /** null = tambah kategori baru, selain itu = edit kategori dengan id ini. */
    categoryId: String?,
    onNavigateBack: () -> Unit,
    onSaveSuccess: () -> Unit,
    viewModel: CatalogViewModel = viewModel(factory = CatalogViewModel.Factory)
) {
    val isEdit = categoryId != null
    val context = LocalContext.current
    val saveState by viewModel.saveState.collectAsState()
    val detailState by viewModel.detailState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // ---- State form (bertahan saat layar diputar) ----
    var name by rememberSaveable { mutableStateOf("") }
    var groupLabel by rememberSaveable { mutableStateOf<String?>(null) }
    /** true setelah pengelola memilih kelompok sendiri; sejak itu tidak ditebak dari nama lagi. */
    var groupChosenManually by rememberSaveable { mutableStateOf(false) }
    var priceText by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable { mutableStateOf(WasteCategory.UNIT_KG) }
    var description by rememberSaveable { mutableStateOf("") }
    /** URL foto yang sudah tersimpan (mode edit). "" = foto dihapus pengguna. */
    var existingImageUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedImage by rememberSaveable { mutableStateOf<Uri?>(null) }
    /** Foto dari galeri yang sedang diatur di layar crop; null = layar crop tertutup. */
    var imageToCrop by rememberSaveable { mutableStateOf<Uri?>(null) }
    var prefilled by rememberSaveable { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    // ---- Mode edit: muat data lama sekali lalu isi form ----
    LaunchedEffect(categoryId) {
        if (categoryId != null && !prefilled) viewModel.loadCategory(categoryId)
    }
    LaunchedEffect(detailState) {
        val loaded = (detailState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (isEdit && !prefilled) {
            name = loaded.categoryName
            groupLabel = loaded.group.label
            groupChosenManually = true
            priceText = loaded.pricePerUnit.toString()
            unit = loaded.unit
            description = loaded.description.orEmpty()
            existingImageUrl = loaded.imageUrl
            prefilled = true
        }
    }

    LaunchedEffect(saveState) {
        when (val state = saveState) {
            is UiState.Success -> {
                CatalogFeedback.post(
                    if (isEdit) "Perubahan disimpan" else "Kategori \"${state.data.categoryName}\" ditambahkan"
                )
                viewModel.resetSaveState()
                onSaveSuccess()
            }
            is UiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                viewModel.resetSaveState()
            }
            else -> Unit
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageToCrop = uri
    }

    // Setelah memilih foto, pengelola mengatur bagian yang tampil (bingkai 16:9).
    imageToCrop?.let { source ->
        ImageCropDialog(
            source = source,
            onDismiss = { imageToCrop = null },
            onConfirm = { cropped ->
                pickedImage = cropped
                imageToCrop = null
            }
        )
    }

    // ---- Validasi ----
    val nameError = if (name.isBlank()) "Masukkan nama kategori" else null
    val groupError = if (groupLabel == null) "Pilih kelompok sampah" else null
    val price = priceText.toIntOrNull()
    // PRD FR-F3-01: harga bilangan bulat, minimal 0.
    val priceError = if (price == null || price < 0) "Masukkan harga (minimal Rp 0)" else null
    val descriptionError = if (description.isBlank()) "Masukkan deskripsi singkat" else null
    val isValid = listOf(nameError, groupError, priceError, descriptionError).all { it == null }

    val isSaving = saveState is UiState.Loading
    val isLoadingOld = isEdit && !prefilled

    Scaffold(
        containerColor = BackgroundLight,
        snackbarHost = { CatalogSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isEdit) "Edit Kategori" else "Tambah Kategori",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundLight)
            )
        },
        bottomBar = {
            Surface(color = PureWhite, shadowElevation = 8.dp) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = Dimens.Space5, vertical = Dimens.Space3),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space3)
                ) {
                    OutlinedButton(
                        onClick = onNavigateBack,
                        enabled = !isSaving,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (isSaving) OutlineLight else Primary800),
                        modifier = Modifier
                            .weight(1f)
                            .height(Dimens.ButtonHeight)
                    ) { Text("Batal", color = Primary800, fontWeight = FontWeight.SemiBold) }

                    Button(
                        onClick = {
                            showErrors = true
                            if (isValid && price != null) {
                                viewModel.saveCategory(
                                    id = categoryId,
                                    input = WasteCategory(
                                        categoryName = name.trim(),
                                        wasteGroup = groupLabel ?: WasteGroup.LAINNYA.label,
                                        pricePerUnit = price,
                                        unit = unit,
                                        description = description.trim(),
                                        imageUrl = existingImageUrl
                                    ),
                                    newImage = pickedImage,
                                    context = context.applicationContext
                                )
                            }
                        },
                        enabled = !isSaving && !isLoadingOld,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary800),
                        modifier = Modifier
                            .weight(1f)
                            .height(Dimens.ButtonHeight)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(Dimens.Space2))
                            Text("Simpan", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isLoadingOld) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                val error = (detailState as? UiState.Error)?.message
                if (error != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(Dimens.Space6)) {
                        Text(error, color = TextSecondary, textAlign = TextAlign.Center)
                        TextButton(onClick = { categoryId?.let(viewModel::loadCategory) }) { Text("Coba lagi") }
                    }
                } else {
                    CircularProgressIndicator(color = Primary800)
                }
            }
            return@Scaffold
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.Space5, vertical = Dimens.Space2),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space4)
        ) {
            // ---- Foto (opsional) ----
            Column {
                Text("Foto kategori (opsional)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(Dimens.Space2))
                PhotoPickerArea(
                    previewModel = pickedImage ?: existingImageUrl?.takeIf { it.isNotBlank() },
                    enabled = !isSaving,
                    onPick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemove = {
                        pickedImage = null
                        if (!existingImageUrl.isNullOrBlank()) existingImageUrl = ""
                    }
                )
            }

            // ---- Nama ----
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 60) {
                        name = it
                        // Usulan kelompok dari nama, selama pengelola belum memilih sendiri.
                        if (!groupChosenManually) {
                            groupLabel = WasteGroup.fromName(it).takeIf { g -> g != WasteGroup.LAINNYA }?.label
                        }
                    }
                },
                label = { RequiredLabel("Nama kategori") },
                placeholder = { Text("Contoh: Botol PET Bening") },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null) },
                singleLine = true,
                isError = showErrors && nameError != null,
                supportingText = errorText(showErrors, nameError),
                shape = MaterialTheme.shapes.medium,
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            // ---- Kelompok sampah (dropdown) ----
            GroupDropdown(
                selected = groupLabel,
                isError = showErrors && groupError != null,
                errorMessage = if (showErrors) groupError else null,
                onSelected = {
                    groupLabel = it.label
                    groupChosenManually = true
                }
            )

            // ---- Harga + satuan ----
            Row(verticalAlignment = Alignment.Top) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        // Hanya angka; buang nol di depan tetapi izinkan "0".
                        val digits = input.filter(Char::isDigit).trimStart('0')
                            .ifEmpty { if (input.any(Char::isDigit)) "0" else "" }
                        if (digits.length <= PRICE_MAX_DIGITS) priceText = digits
                    },
                    label = { RequiredLabel("Harga") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showErrors && priceError != null,
                    supportingText = errorText(showErrors, priceError),
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors(),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(Dimens.Space3))
                UnitSelector(
                    selected = unit,
                    onSelected = { unit = it },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // ---- Deskripsi ----
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= DESCRIPTION_MAX) description = it },
                label = { RequiredLabel("Deskripsi") },
                placeholder = { Text("Contoh: kondisi bersih, tanpa label") },
                minLines = 4,
                isError = showErrors && descriptionError != null,
                supportingText = {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            text = if (showErrors) descriptionError.orEmpty() else "",
                            color = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${description.length}/$DESCRIPTION_MAX")
                    }
                },
                shape = MaterialTheme.shapes.medium,
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(Dimens.Space4))
        }
    }
}

@Composable
private fun RequiredLabel(text: String) {
    Row {
        Text(text)
        Text(" *", color = ErrorRed)
    }
}

private fun errorText(show: Boolean, message: String?): (@Composable () -> Unit)? {
    if (!show || message == null) return null
    return { Text(message) }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = PureWhite,
    unfocusedContainerColor = PureWhite,
    errorContainerColor = PureWhite,
    unfocusedBorderColor = OutlineLight,
    focusedBorderColor = Primary800,
    focusedLabelColor = Primary800
)

/** Area unggah dengan garis putus-putus; menampilkan preview jika foto sudah dipilih. */
@Composable
private fun PhotoPickerArea(
    previewModel: Any?,
    enabled: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit
) {
    val shape = MaterialTheme.shapes.large
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(CATEGORY_IMAGE_RATIO)
            .clip(shape)
            .background(PureWhite)
            .drawBehind {
                drawRoundRect(
                    color = Primary500,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    ),
                    cornerRadius = CornerRadius(16.dp.toPx())
                )
            }
            .clickable(enabled = enabled && previewModel == null, onClick = onPick),
        contentAlignment = Alignment.Center
    ) {
        if (previewModel == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(SurfaceGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = Primary700)
                }
                Spacer(Modifier.height(Dimens.Space2))
                Text("Pilih gambar", style = MaterialTheme.typography.labelLarge, color = Primary800)
                Spacer(Modifier.height(Dimens.Space1))
                Text(
                    "Bisa digeser & di-zoom setelah dipilih",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = TextSecondary
                )
            }
        } else {
            AsyncImage(
                model = previewModel,
                contentDescription = "Preview foto kategori",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Dimens.Space2),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space2)
            ) {
                SmallOverlayButton("Ganti", enabled, onPick)
                SmallOverlayButton("Hapus", enabled, onRemove)
            }
        }
    }
}

@Composable
private fun SmallOverlayButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = Primary900),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        modifier = Modifier.height(32.dp)
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun GroupDropdown(
    selected: String?,
    isError: Boolean,
    errorMessage: String?,
    onSelected: (WasteGroup) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedGroup = selected?.let(WasteGroup::fromLabel)

    Box {
        OutlinedTextField(
            value = selectedGroup?.label.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { RequiredLabel("Kelompok sampah") },
            leadingIcon = {
                Icon(selectedGroup?.icon ?: Icons.Outlined.Interests, contentDescription = null)
            },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
            isError = isError,
            supportingText = errorText(errorMessage != null, errorMessage),
            shape = MaterialTheme.shapes.medium,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        // Lapisan transparan agar seluruh field bisa diketuk (TextField readOnly menelan klik).
        Box(
            Modifier
                .matchParentSize()
                .padding(bottom = if (errorMessage != null) 24.dp else 0.dp)
                .clickable { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            WasteGroup.entries.forEach { group ->
                DropdownMenuItem(
                    text = { Text(group.label) },
                    leadingIcon = { Icon(group.icon, contentDescription = null) },
                    onClick = {
                        onSelected(group)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** Pilihan satuan "/kg" atau "/pcs". */
@Composable
private fun UnitSelector(selected: String, onSelected: (String) -> Unit, modifier: Modifier = Modifier) {
    val options = listOf(WasteCategory.UNIT_KG, WasteCategory.UNIT_PCS)
    SingleChoiceSegmentedButtonRow(modifier = modifier.height(Dimens.TextFieldHeight)) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = selected == option,
                onClick = { onSelected(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = Primary200.copy(alpha = 0.6f),
                    activeContentColor = Primary900,
                    inactiveContainerColor = PureWhite
                )
            ) { Text("/$option") }
        }
    }
}
