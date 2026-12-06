package com.example.recycle.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.pickup.components.AlertTone
import com.example.recycle.feature.pickup.components.Rc
import com.example.recycle.feature.pickup.components.RcActionBar
import com.example.recycle.feature.pickup.components.RcButton
import com.example.recycle.feature.pickup.components.RcButtonVariant
import com.example.recycle.feature.pickup.components.RcInlineAlert
import com.example.recycle.feature.pickup.components.RcText
import com.example.recycle.feature.pickup.components.RcTextField
import com.example.recycle.feature.pickup.components.RcTopBar

// Pemilik: Bersama
// Edit Profil (Figma 21): nama, nomor telepon, alamat. Email & peran tidak dapat diubah.

@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ProfileViewModel = viewModel(key = "profile_edit")
) {
    val state by viewModel.edit.collectAsState()

    LaunchedEffect(Unit) { viewModel.prepareEdit() }
    LaunchedEffect(state.save) { if (state.save is UiState.Success) onSaved() }

    Scaffold(
        containerColor = Rc.Bg,
        topBar = { RcTopBar("Edit Profil", onBack = onBack) },
        bottomBar = {
            RcActionBar {
                RcButton(
                    "Batal", onBack,
                    variant = RcButtonVariant.Outlined,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f)
                )
                RcButton(
                    "Simpan", viewModel::save,
                    icon = Icons.Outlined.Save,
                    loading = state.isSaving,
                    enabled = state.isDirty,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) { padding ->
        if (!state.isLoaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                val error = state.save as? UiState.Error
                if (error != null) {
                    Column(Modifier.padding(20.dp)) { RcInlineAlert(AlertTone.Error, error.message) }
                } else {
                    CircularProgressIndicator(color = Rc.P800)
                }
            }
            return@Scaffold
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Avatar inisial
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Rc.P800),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        initialsOf(state.name.ifBlank { "?" }),
                        color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Medium
                    )
                }
                Text("Inisial diambil dari nama lengkap", style = RcText.Small, modifier = Modifier.padding(top = 8.dp))
            }

            (state.save as? UiState.Error)?.let { RcInlineAlert(AlertTone.Error, it.message) }

            RcTextField(
                label = "Nama lengkap",
                value = state.name,
                onValueChange = viewModel::onNameChange,
                leading = Icons.Outlined.Person,
                required = true,
                error = state.errors.name
            )
            RcTextField(
                label = "Email",
                value = state.email,
                onValueChange = {},
                leading = Icons.Outlined.Mail,
                enabled = false,
                helper = "Email dipakai untuk masuk dan tidak dapat diubah di sini"
            )
            RcTextField(
                label = "Nomor telepon",
                value = state.phone,
                onValueChange = viewModel::onPhoneChange,
                leading = Icons.Outlined.Call,
                placeholder = "0812-3456-7890",
                required = true,
                error = state.errors.phone,
                helper = "Dipakai petugas untuk menghubungi saat penjemputan",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            RcTextField(
                label = "Alamat",
                value = state.address,
                onValueChange = viewModel::onAddressChange,
                leading = Icons.Outlined.Home,
                placeholder = "Nama jalan, nomor rumah, RT/RW, kelurahan, kecamatan",
                required = true,
                multilineRows = 3,
                error = state.errors.address,
                helper = "Otomatis terisi di formulir jemput"
            )
        }
    }
}
