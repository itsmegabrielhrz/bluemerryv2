package id.my.bluemerry.nativeapp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import id.my.bluemerry.nativeapp.data.model.AdminSystemSettings
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.InteractiveZoomableImage
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.BmBlue
import id.my.bluemerry.nativeapp.ui.theme.BmGold
import id.my.bluemerry.nativeapp.ui.theme.BmOnline
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val context = LocalContext.current
    val isBbm = LocalIsBbmClassic.current
    val cardShape = RoundedCornerShape(if (isBbm) 5.dp else 14.dp)
    var selectedTab by remember { mutableStateOf(0) }
    var userSearch by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            navigationIcon = {
                IconButton(onClick = { vm.closeAdminScreen() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            },
            title = { Text("🛡️ Admin Panel", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = {
                    try {
                        val url = state.serverUrl.trimEnd('/') + "/admin"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (_: Throwable) {
                    }
                }) {
                    Icon(Icons.Filled.OpenInBrowser, contentDescription = "Buka Web Admin")
                }
                IconButton(onClick = { vm.refreshAdminAll(userSearch) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Segarkan")
                }
            }
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = if (isBbm) BbmHeaderDark else MaterialTheme.colorScheme.surface,
            contentColor = if (isBbm) Color.White else MaterialTheme.colorScheme.primary
        ) {
            listOf("📊 Stats", "👥 User", "💳 QRIS", "⚙️ Sistem").forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        if (state.adminLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    val m = state.adminMetrics
                    Surface(
                        shape = cardShape,
                        color = BmBlue.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "🔒 Batas Privasi Admin: Hanya metadata agregat yang ditampilkan. Isi chat pribadi tetap terlindungi.",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminKpiCard("Total User", m.totalUsers.toString(), "+${m.newUsers7d} (7 hari)", cardShape, Modifier.weight(1f))
                        AdminKpiCard("Online", m.onlineUsers.toString(), "Aktif: ${m.activeUsers}", cardShape, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminKpiCard("Grup & Channel", "${m.totalGroups} / ${m.totalChannels}", "Posts: ${m.totalPosts}", cardShape, Modifier.weight(1f))
                        AdminKpiCard("Pesan & PING!", "${m.aggregateMessages}", "PING!: ${m.aggregatePings}", cardShape, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminKpiCard("Laporan Aktif", m.openReports.toString(), "Perlu tinjauan", cardShape, Modifier.weight(1f))
                        AdminKpiCard(
                            "Pending QRIS",
                            state.adminPurchases.count { it.status == "pending" }.toString(),
                            "Total: ${state.adminPurchases.size}",
                            cardShape,
                            Modifier.weight(1f)
                        )
                    }

                    Card(shape = cardShape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Kesehatan Server", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("PHP Version: ${m.phpVersion.ifBlank { "-" }}", fontSize = 12.sp)
                            Text("HTTPS: ${if (m.httpsEnabled) "✅ Aktif" else "⚠️ Nonaktif"}", fontSize = 12.sp)
                            Text("Push Notification: ${if (m.pushEnabled) "✅ Aktif" else "Nonaktif"}", fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            try {
                                val url = state.serverUrl.trimEnd('/') + "/admin"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: Throwable) {
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape
                    ) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buka Admin Panel Web Lengkap (Backup / System Update)")
                    }
                }

                1 -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            placeholder = { Text("Cari PIN, nama, email...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { vm.searchAdminUsers(userSearch) }) { Text("Cari") }
                    }

                    if (state.adminUsers.isEmpty()) {
                        Text("Tidak ada pengguna ditemukan.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    state.adminUsers.forEach { u ->
                        val isOwnerRow = u.roles.contains("owner")
                        Card(
                            shape = cardShape,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        UserBadgesRow(
                                            name = u.displayName,
                                            isVerified = u.isVerifiedBadge,
                                            badgeLabel = u.badgeLabel,
                                            isPremium = u.isPremium,
                                            showBadgeLabel = true
                                        )
                                        Text("PIN: ${u.pin} • ${u.email}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (u.status == "active") BmOnline.copy(alpha = 0.16f) else BmPing.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            u.status.uppercase(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (u.status == "active") BmOnline else BmPing,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { vm.adminToggleVerified(u) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (u.isVerifiedBadge) "Cabut Centang" else "✓ Centang Biru", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { vm.adminTogglePremium(u, 30) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (u.isPremium) "Cabut Premium" else "👑 Premium 30h", fontSize = 11.sp)
                                    }
                                    if (!isOwnerRow && u.id != state.me.id) {
                                        OutlinedButton(
                                            onClick = {
                                                vm.adminSetUserStatus(u, if (u.status == "active") "suspend" else "activate")
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(if (u.status == "active") "Suspend" else "Aktifkan", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (state.adminPurchases.isEmpty()) {
                        Text("Belum ada transaksi QRIS.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    state.adminPurchases.forEach { p ->
                        Card(
                            shape = cardShape,
                            border = if (p.status == "pending") BorderStroke(1.2.dp, BmGold) else null,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("#${p.id} • ${p.itemName}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        p.status.uppercase(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when (p.status) {
                                            "paid" -> BmOnline
                                            "pending" -> BmGold
                                            else -> BmPing
                                        }
                                    )
                                }
                                Text("Pembeli: ${p.userName} (PIN: ${p.userPin})", fontSize = 12.sp)
                                Text(
                                    "Total: Rp ${p.totalAmount.toLong()} (Kode Unik: ${p.uniqueCode})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (p.payerName.isNotBlank() || p.payerNote.isNotBlank()) {
                                    Text("Catatan: ${p.payerName} — ${p.payerNote}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (p.hasProof && !p.proofUrl.isNullOrBlank()) {
                                    InteractiveZoomableImage(
                                        model = p.proofUrl,
                                        contentDescription = "Bukti Transfer",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                if (p.status == "pending") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { vm.adminHandlePurchase(p.id, "paid") },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = BmOnline, contentColor = Color.White)
                                        ) { Text("✅ Konfirmasi Lunas", fontSize = 12.sp) }
                                        OutlinedButton(
                                            onClick = { vm.adminHandlePurchase(p.id, "failed", "Bukti tidak valid") },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("❌ Tolak", fontSize = 12.sp) }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    val cur = state.adminSettings
                    var siteName by remember(cur.siteName) { mutableStateOf(cur.siteName) }
                    var regMode by remember(cur.registrationMode) { mutableStateOf(cur.registrationMode) }
                    var capMode by remember(cur.captchaMode) { mutableStateOf(cur.captchaMode) }
                    var maint by remember(cur.maintenanceMode) { mutableStateOf(cur.maintenanceMode) }
                    var gOn by remember(cur.googleOAuthEnabled) { mutableStateOf(cur.googleOAuthEnabled) }
                    var gClientId by remember(cur.googleClientId) { mutableStateOf(cur.googleClientId) }
                    var gSecret by remember { mutableStateOf("") }

                    Card(shape = cardShape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pengaturan Umum & Keamanan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            OutlinedTextField(
                                value = siteName,
                                onValueChange = { siteName = it },
                                label = { Text("Nama Aplikasi") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Kebijakan Registrasi", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("open" to "Terbuka", "approval" to "Persetujuan", "invite_only" to "Tutup").forEach { (k, l) ->
                                    FilterChip(selected = regMode == k, onClick = { regMode = k }, label = { Text(l, fontSize = 12.sp) })
                                }
                            }
                            Text("Mode Captcha", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("image" to "Gambar", "math" to "Angka", "off" to "Nonaktif").forEach { (k, l) ->
                                    FilterChip(selected = capMode == k, onClick = { capMode = k }, label = { Text(l, fontSize = 12.sp) })
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mode Pemeliharaan (Maintenance)", fontSize = 13.sp)
                                Switch(checked = maint, onCheckedChange = { maint = it })
                            }
                        }
                    }

                    Card(shape = cardShape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🔐 Login & Register via Google", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Aktifkan Google OAuth", fontSize = 13.sp)
                                Switch(checked = gOn, onCheckedChange = { gOn = it })
                            }
                            OutlinedTextField(
                                value = gClientId,
                                onValueChange = { gClientId = it },
                                label = { Text("Google Client ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = gSecret,
                                onValueChange = { gSecret = it },
                                label = { Text(if (cur.googleHasSecret) "Google Client Secret (Tersimpan — isi untuk ubah)" else "Google Client Secret") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Button(
                        onClick = {
                            vm.saveAdminSettings(
                                AdminSystemSettings(
                                    siteName = siteName,
                                    registrationMode = regMode,
                                    captchaMode = capMode,
                                    maintenanceMode = maint,
                                    googleOAuthEnabled = gOn,
                                    googleClientId = gClientId,
                                    googleHasSecret = cur.googleHasSecret
                                ),
                                googleSecret = gSecret
                            )
                            gSecret = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("💾 Simpan Pengaturan Admin", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    sub: String,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
