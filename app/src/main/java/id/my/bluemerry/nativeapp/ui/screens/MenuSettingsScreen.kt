package id.my.bluemerry.nativeapp.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import id.my.bluemerry.nativeapp.ui.theme.BmOnline
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.util.ApkUpdateInstaller

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuSettingsScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val me = state.me
    val isPrem = me.isPremium || me.isOwner
    val isBbm = LocalIsBbmClassic.current
    val cardShape = RoundedCornerShape(if (isBbm) 6.dp else 16.dp)
    var showUpdateConfigDialog by remember { mutableStateOf(false) }

    var profileSwipeOffset by remember { mutableStateOf(0f) }
    val animatedSwipeOffset by animateFloatAsState(
        targetValue = profileSwipeOffset.coerceIn(-68f, 12f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "menu_profile_swipe"
    )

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
            // 1. Kartu Profil Interaktif: Swipe ke ATAS pada ikon/kartu profil -> langsung buka Profil!
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = animatedSwipeOffset * 0.55f
                        val scale = 1f + ((-animatedSwipeOffset) / 480f).coerceIn(0f, 0.05f)
                        scaleX = scale
                        scaleY = scale
                    }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (profileSwipeOffset < -46f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    vm.openProfileScreen(0)
                                }
                                profileSwipeOffset = 0f
                            },
                            onDragCancel = { profileSwipeOffset = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                profileSwipeOffset = (profileSwipeOffset + dragAmount).coerceIn(-110f, 20f)
                            }
                        )
                    }
                    .clickable { vm.openProfileScreen(0) }
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.KeyboardArrowUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Geser ke atas atau ketuk untuk buka Profil",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = "Buka Profil",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                    val canInstallNow = ApkUpdateInstaller.canRequestPackageInstalls(context)
                    MenuTileRow(
                        icon = Icons.Filled.SystemUpdate,
                        title = "Pembaruan Aplikasi (v${BuildConfig.VERSION_NAME})",
                        subtitle = when {
                            state.checkingUpdate -> "Sedang memeriksa pembaruan dari web..."
                            !canInstallNow -> "⚠️ Izin instal update otomatis belum aktif — ketuk untuk atur"
                            else -> "✅ Auto-deteksi web & instal langsung siap"
                        },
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
        val canInstall = ApkUpdateInstaller.canRequestPackageInstalls(context)
        AlertDialog(
            onDismissRequest = { showUpdateConfigDialog = false },
            title = { Text("🚀 Pembaruan Aplikasi (v${BuildConfig.VERSION_NAME})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Versi terpasang: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}).",
                        fontSize = 13.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (canInstall) BmOnline.copy(alpha = 0.14f) else BmPing.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (canInstall) "✅ Izin Instal Update APK: AKTIF"
                                else "⚠️ Izin Instal Update APK Belum Aktif",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (canInstall) BmOnline else BmPing
                            )
                            Text(
                                if (canInstall) "Saat versi baru terdeteksi dari web, APK bisa langsung mengunduh dan memasang pembaruan secara otomatis."
                                else "Aktifkan izin 'Instal aplikasi tidak dikenal' agar BlueMerry bisa memasang update APK secara langsung tanpa keluar aplikasi.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!canInstall) {
                                OutlinedButton(
                                    onClick = { ApkUpdateInstaller.openUnknownAppSourcesSettings(context) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("🔓 Berikan Izin Instal Sekarang", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Deteksi Update Web", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Periksa rilis terbaru otomatis saat aplikasi dibuka", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.autoUpdateEnabled,
                            onCheckedChange = { vm.setAutoUpdateEnabled(it) }
                        )
                    }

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
