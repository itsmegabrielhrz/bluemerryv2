package id.my.bluemerry.nativeapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.bluemerry.nativeapp.BuildConfig
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.MainTab
import id.my.bluemerry.nativeapp.ui.components.ActivityStatusLine
import id.my.bluemerry.nativeapp.ui.components.AvatarCircle
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuSettingsScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val me = state.me
    val isPrem = me.isPremium || me.isOwner
    val isBbm = LocalIsBbmClassic.current
    val cardShape = RoundedCornerShape(if (isBbm) 6.dp else 16.dp)
    var showUpdateConfigDialog by remember { mutableStateOf(false) }

    val themeBadge = when (state.appTheme) {
        "bbm_classic" -> "📟 BBM Old"
        "bbm_classic_dark" -> "📟 BBM Dark"
        "light" -> "☀️ Terang"
        else -> "🌙 Gelap"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                actionIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            title = { Text("Menu Utama", fontWeight = FontWeight.Bold) },
            actions = {
                TextButton(onClick = { vm.toggleDarkTheme() }) {
                    Text(
                        themeBadge,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBbm) Color.White else MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { vm.toggleDarkTheme() }) {
                    Icon(Icons.Filled.Brightness6, contentDescription = "Ganti Tema")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Kartu Profil (Ketuk untuk masuk ke Menu -> Profil)
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.openProfileScreen(0) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarCircle(
                        name = me.displayName,
                        avatarUrl = me.avatarUrl,
                        presenceStatus = me.presenceStatus,
                        size = 60.dp,
                        isAnimated = me.avatarIsAnimated
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        UserBadgesRow(
                            name = me.displayName,
                            isVerified = me.isVerifiedBadge,
                            badgeLabel = me.badgeLabel,
                            isPremium = isPrem,
                            showBadgeLabel = true,
                            fontSizeSp = 17f
                        )
                        Text(
                            "PIN: ${me.pin}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Ketuk untuk buka Profil, PIN, QR & Setting",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = "Buka Profil",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Kelompok Profil & Pengaturan
            Text(
                "Akun & Profil",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    MenuTileRow(
                        icon = Icons.Filled.Person,
                        title = "Profil Saya",
                        subtitle = "Edit nama, PM, status & foto profil bergerak (GIF)",
                        onClick = { vm.openProfileScreen(0) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    MenuTileRow(
                        icon = Icons.Filled.QrCode2,
                        title = "PIN & QR Code Saya",
                        subtitle = "Tampilkan QR asli, scan QR teman & atur Custom PIN",
                        onClick = { vm.openProfileScreen(1) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    MenuTileRow(
                        icon = Icons.Filled.Settings,
                        title = "Setting (Pengaturan)",
                        subtitle = "Tema Klasik BBM Old ($themeBadge), nada PING! & privasi",
                        onClick = { vm.openProfileScreen(2) }
                    )
                }
            }

            // 3. Kelompok Akses Aktivitas & Updates (Terpisah dari Profil)
            Text(
                "Aktivitas & Sosial",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    MenuTileRow(
                        icon = Icons.Filled.SportsEsports,
                        title = "Akses Aktivitas Realtime",
                        subtitle = if (me.activity != null && me.shareActivity) me.activity.displayShort()
                        else "Atur status Game, Lagu, Film & Auto-Detect Spotify",
                        onClick = { vm.openActivityScreen() }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    MenuTileRow(
                        icon = Icons.Filled.DynamicFeed,
                        title = "Updates & Linimasa",
                        subtitle = "Bagikan dan lihat status terbaru kontak Anda",
                        onClick = { vm.selectTab(MainTab.UPDATES) }
                    )
                }
            }

            // 4. Layanan & Aplikasi
            Text(
                "Layanan & Aplikasi",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    MenuTileRow(
                        icon = Icons.Filled.ShoppingBag,
                        title = "Digital Shop & QRIS",
                        subtitle = "Upgrade Premium Custom PIN, stiker & riwayat bayar",
                        onClick = { vm.openShopScreen() }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    MenuTileRow(
                        icon = Icons.Filled.Notifications,
                        title = if (state.unreadNotifCount > 0) "Notifikasi (${state.unreadNotifCount} baru)" else "Notifikasi",
                        subtitle = "Lihat pemberitahuan PING!, pesan & keamanan",
                        onClick = { vm.openNotificationsScreen() }
                    )
                    if (me.canAccessAdmin || me.isOwner) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                        MenuTileRow(
                            icon = Icons.Filled.AdminPanelSettings,
                            title = "🛡️ Admin Panel",
                            subtitle = "Dashboard, kelola pengguna, verifikasi QRIS & Google OAuth",
                            onClick = { vm.openAdminScreen() }
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    MenuTileRow(
                        icon = Icons.Filled.SystemUpdate,
                        title = "Pembaruan Aplikasi (v${BuildConfig.VERSION_NAME})",
                        subtitle = if (state.checkingUpdate) "Sedang memeriksa pembaruan..." else "Cek update rilis terbaru dari Mierunai",
                        onClick = { showUpdateConfigDialog = true }
                    )
                }
            }

            if (me.activity != null && me.shareActivity) {
                Surface(
                    shape = cardShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().clickable { vm.openActivityScreen() }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Aktivitas Saat Ini", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ActivityStatusLine(activity = me.activity, userName = me.displayName, fullFormat = true)
                    }
                }
            }

            // 5. Logout
            Button(
                onClick = { vm.logout() },
                colors = ButtonDefaults.buttonColors(containerColor = BmPing, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Keluar (Logout)", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showUpdateConfigDialog) {
        var updUrlInput by remember(state.updateCheckUrl) { mutableStateOf(state.updateCheckUrl) }
        AlertDialog(
            onDismissRequest = { showUpdateConfigDialog = false },
            title = { Text("🚀 Pembaruan Aplikasi (v${BuildConfig.VERSION_NAME})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Versi terpasang: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}).",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = updUrlInput,
                        onValueChange = { updUrlInput = it },
                        label = { Text("URL API Update (api/bluemerry.php)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.saveUpdateCheckUrl(updUrlInput)
                        showUpdateConfigDialog = false
                    },
                    enabled = !state.checkingUpdate
                ) { Text("🔄 Cek Update") }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateConfigDialog = false }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun MenuTileRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
