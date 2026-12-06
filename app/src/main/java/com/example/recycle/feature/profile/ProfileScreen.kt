package com.example.recycle.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Help
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.recycle.core.data.model.Profile
import com.example.recycle.core.util.UiState
import com.example.recycle.feature.pickup.components.AlertTone
import com.example.recycle.feature.pickup.components.Rc
import com.example.recycle.feature.pickup.components.RcButton
import com.example.recycle.feature.pickup.components.RcButtonVariant
import com.example.recycle.feature.pickup.components.RcDialog
import com.example.recycle.feature.pickup.components.RcInlineAlert
import com.example.recycle.feature.pickup.components.RcLargeHeader
import com.example.recycle.feature.pickup.components.RcSection
import com.example.recycle.feature.pickup.components.RcSnackbarHost
import com.example.recycle.feature.pickup.components.RcText
import com.example.recycle.feature.pickup.components.kg
import com.example.recycle.ui.components.ErrorView
import kotlinx.coroutines.launch

// Pemilik: Bersama
// Tab Profil (Figma 20 + 22): kartu akun, statistik, info akun, menu, Keluar + konfirmasi.

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    isPengelola: Boolean,
    onEditProfile: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenEducation: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message by ProfileMessages.message.collectAsState()
    var confirmLogout by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadProfile() }
    LaunchedEffect(message) {
        val msg = message ?: return@LaunchedEffect
        scope.launch { snackbar.showSnackbar(msg) }
        ProfileMessages.consume()
    }
    val showMessage: (String) -> Unit = { text -> scope.launch { snackbar.showSnackbar(text) } }

    Box(
        modifier
            .fillMaxSize()
            .background(Rc.Bg)
    ) {
        when (val p = state.profile) {
            is UiState.Success -> ProfileContent(
                profile = p.data,
                stats = state.stats,
                isPengelola = isPengelola,
                onEditProfile = onEditProfile,
                onOpenHistory = onOpenHistory,
                onOpenCatalog = onOpenCatalog,
                onOpenEducation = onOpenEducation,
                onHelp = { showMessage("Hubungi kami di bantuan@recycle.id atau 0800-1-732925.") },
                onLogout = { confirmLogout = true }
            )

            is UiState.Error -> Column(Modifier.fillMaxSize()) {
                RcLargeHeader("Profil", null)
                ErrorView(
                    title = "Gagal memuat profil",
                    message = p.message,
                    onRetry = { viewModel.loadProfile(showLoading = true) }
                )
                RcButton(
                    "Keluar", { confirmLogout = true },
                    variant = RcButtonVariant.DangerOutlined,
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                )
            }

            else -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Rc.P800)
        }

        RcSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (confirmLogout) {
        RcDialog(
            icon = Icons.AutoMirrored.Outlined.Logout,
            title = "Keluar dari akun?",
            body = {
                Text(
                    "Anda yakin ingin keluar dari akun? Anda perlu masuk kembali untuk mengajukan jemput.",
                    style = RcText.BodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmLabel = "Keluar",
            cancelLabel = "Batal",
            destructive = true,
            onConfirm = {
                confirmLogout = false
                onLogout()
            },
            onDismiss = { confirmLogout = false }
        )
    }
}

@Composable
private fun ProfileContent(
    profile: Profile,
    stats: ProfileStats?,
    isPengelola: Boolean,
    onEditProfile: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenEducation: () -> Unit,
    onHelp: () -> Unit,
    onLogout: () -> Unit
) {
    val incomplete = profile.phone.isNullOrBlank() || profile.address.isNullOrBlank()
    val name = profile.name.ifBlank { profile.email.substringBefore("@") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        RcLargeHeader("Profil", null)
        Column(
            Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- Kartu akun + statistik ----------
            RcSection {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Rc.P800),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initialsOf(name), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            name, color = Rc.Ink, fontSize = 20.sp, lineHeight = 28.sp,
                            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        RoleBadge(isPengelola, Modifier.padding(top = 4.dp))
                    }
                }
                Row(
                    Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Rc.Bg)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Stat(stats?.total?.toString() ?: "–", "Pengajuan", Modifier.weight(1f))
                    StatDivider()
                    Stat(stats?.done?.toString() ?: "–", "Selesai", Modifier.weight(1f))
                    StatDivider()
                    Stat(stats?.let { kg(it.doneKg) } ?: "–", "Disetor", Modifier.weight(1f))
                }
            }

            if (incomplete) {
                Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onEditProfile)) {
                    RcInlineAlert(AlertTone.Warn, "Lengkapi nomor telepon dan alamat agar petugas mudah menjemput.")
                }
            }

            // ---------- Informasi akun ----------
            RcSection(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Row(
                    Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Informasi akun", style = RcText.TitleMedium, modifier = Modifier.weight(1f))
                    RcButton(
                        "Edit Profil", onEditProfile,
                        variant = RcButtonVariant.Text, small = true, icon = Icons.Outlined.Edit
                    )
                }
                Divider()
                InfoRow(Icons.Outlined.Mail, "Email", profile.email)
                Divider()
                InfoRow(Icons.Outlined.Call, "Nomor telepon", profile.phone)
                Divider()
                InfoRow(Icons.Outlined.Home, "Alamat", profile.address)
            }

            // ---------- Peran + menu ----------
            RcSection(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(Icons.Outlined.AdminPanelSettings, null, tint = Rc.Ink2)
                    Column(Modifier.weight(1f)) {
                        Text(if (isPengelola) "Mode pengelola aktif" else "Akun warga", color = Rc.Ink, fontSize = 16.sp)
                        Text(
                            if (isPengelola) "Kelola lokasi, harga, artikel, dan status jemput"
                            else "Peran pengelola diberikan oleh admin bank sampah",
                            style = RcText.Small
                        )
                    }
                }
                MenuRow(Icons.AutoMirrored.Outlined.ReceiptLong, if (isPengelola) "Pengajuan masuk" else "Riwayat setoran", onOpenHistory)
                MenuRow(Icons.Outlined.Sell, "Katalog harga sampah", onOpenCatalog)
                MenuRow(Icons.AutoMirrored.Outlined.MenuBook, "Edukasi pemilahan", onOpenEducation)
                MenuRow(Icons.AutoMirrored.Outlined.Help, "Bantuan & FAQ", onHelp)
            }

            RcButton(
                "Keluar", onLogout,
                variant = RcButtonVariant.DangerOutlined,
                icon = Icons.AutoMirrored.Outlined.Logout,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "ReCycle v1.0.0 · Sampahmu, Bernilai untuk Bumi",
                fontSize = 12.sp, color = Rc.Ink3, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RoleBadge(isPengelola: Boolean, modifier: Modifier = Modifier) {
    val bg = if (isPengelola) Color(0xFFFFF8E1) else Rc.SGreen
    val fg = if (isPengelola) Rc.AmberInk else Rc.P900
    Row(
        modifier
            .height(24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(if (isPengelola) Icons.Filled.VerifiedUser else Icons.Filled.Person, null, tint = fg, modifier = Modifier.size(14.dp))
        Text(if (isPengelola) "Pengelola" else "Warga", color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Rc.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, style = RcText.Small)
    }
}

@Composable
private fun StatDivider() = Box(
    Modifier
        .width(1.dp)
        .height(32.dp)
        .background(Rc.Outline)
)

@Composable
private fun Divider() = HorizontalDivider(color = Rc.Outline.copy(alpha = 0.7f))

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String?) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null, tint = Rc.Ink2, modifier = Modifier.padding(top = 2.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = RcText.Small)
            if (value.isNullOrBlank()) {
                Text("Belum diisi", color = Rc.Ink3, fontSize = 14.sp, fontStyle = FontStyle.Italic)
            } else {
                Text(value, color = Rc.Ink, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column {
        Divider()
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icon, null, tint = Rc.Ink2)
            Text(label, color = Rc.Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Outlined.ChevronRight, null, tint = Rc.Ink3)
        }
    }
}
