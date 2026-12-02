package id.my.bluemerry.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.bluemerry.nativeapp.BuildConfig
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.ActivityStatusLine
import id.my.bluemerry.nativeapp.ui.components.AvatarCircle
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BmGold
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.util.UsagePermissionHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuSettingsScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val me = state.me
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.uploadAvatar(uri)
    }
    val isPrem = me.isPremium || me.isOwner

    var displayName by remember(me.displayName) { mutableStateOf(me.displayName) }
    var pmText by remember(me.personalMessage) { mutableStateOf(me.personalMessage) }
    var presence by remember(me.presenceStatus) { mutableStateOf(me.presenceStatus) }

    var customPin by remember(me.pin) { mutableStateOf(me.pin) }
    var customPinPassword by remember { mutableStateOf("") }

    var actType by remember(me.activity?.type) { mutableStateOf(me.activity?.type ?: "playing") }
    var actName by remember(me.activity?.name) { mutableStateOf(me.activity?.name ?: "") }
    var actDetail by remember(me.activity?.detail) { mutableStateOf(me.activity?.detail ?: "") }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasMediaAccess by remember { mutableStateOf(UsagePermissionHelper.hasNotificationListenerPermission(context)) }
    var hasUsageAccess by remember { mutableStateOf(UsagePermissionHelper.hasUsageStatsPermission(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasMediaAccess = UsagePermissionHelper.hasNotificationListenerPermission(context)
                hasUsageAccess = UsagePermissionHelper.hasUsageStatsPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Menu & Pengaturan", fontWeight = FontWeight.Bold) },
            actions = {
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Profile Summary Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarCircle(name = me.displayName, avatarUrl = me.avatarUrl, presenceStatus = me.presenceStatus, size = 58.dp, isAnimated = me.avatarIsAnimated)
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
                        Text("PIN: ${me.pin}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        if (me.activity != null && me.shareActivity) {
                            ActivityStatusLine(activity = me.activity)
                        }
                    }
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString("bluemerry://pin/${me.pin}"))
                        vm.showSnack("PIN ${me.pin} disalin!")
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin PIN")
                    }
                }
            }

            // 2. Quick Actions (Shop & QRIS + Notifications + Theme)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { vm.openShopScreen() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Shop & QRIS", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { vm.openNotificationsScreen() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (state.unreadNotifCount > 0) "Notif (${state.unreadNotifCount})" else "Notifikasi",
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            // 3. Realtime Activity & Native Android Auto-Detector Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("🎮 Aktivitas Realtime & Auto-Detector", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bagikan Aktivitas Realtime", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text("Tampilkan lagu, film, atau game ke kontak", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = me.shareActivity, onCheckedChange = { vm.toggleShareActivity(it) })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Post ke Linimasa", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text("Otomatis buat status saat main Roblox / Spotify", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = me.autoPostActivity, onCheckedChange = { vm.toggleAutoPostActivity(it) })
                    }

                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "✨ Deteksi Otomatis Senyap (Tanpa Notifikasi)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                "Otomatis membaca judul lagu Spotify, video YouTube, film Netflix, serta game Roblox tanpa memunculkan notifikasi apa pun di bilah atas.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { vm.enableMediaTitleDetector(context) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (hasMediaAccess) "✅ Judul Lagu & Film (Spotify/YouTube/Netflix): AKTIF"
                                    else "🎵 Aktifkan Deteksi Judul Lagu & Film",
                                    fontSize = 12.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { vm.enableGameDetector(context) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (hasUsageAccess) "✅ Deteksi Game (Roblox/MLBB): AKTIF"
                                    else "🎮 Aktifkan Deteksi Game (Opsional)",
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Preset Cepat (1-Klik)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("playing", "Roblox", "🎮 Roblox"),
                            Triple("playing", "Mobile Legends", "🎮 MLBB"),
                            Triple("listening", "Spotify", "🎵 Spotify"),
                            Triple("watching", "Netflix", "🎬 Netflix"),
                            Triple("watching", "YouTube", "🎬 YouTube")
                        ).forEach { (t, n, lbl) ->
                            AssistChip(
                                onClick = { vm.setActivity(t, n) },
                                label = { Text(lbl, fontSize = 12.sp) }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("playing" to "🎮 Game", "listening" to "🎵 Lagu", "watching" to "🎬 Film").forEach { (t, lbl) ->
                            FilterChip(
                                selected = actType == t,
                                onClick = { actType = t },
                                label = { Text(lbl, fontSize = 12.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = actName,
                        onValueChange = { actName = it },
                        label = { Text("Nama Game / Lagu / Film") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = actDetail,
                        onValueChange = { actDetail = it },
                        label = { Text("Detail (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { if (actName.isNotBlank()) vm.setActivity(actType, actName, actDetail) }) {
                            Text("Pasang")
                        }
                        OutlinedButton(onClick = { vm.clearActivity() }) {
                            Text("Hentikan")
                        }
                    }
                }
            }

            // 4. Premium & Custom PIN Card
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, BmGold.copy(alpha = 0.6f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("👑 BlueMerry Premium & Custom PIN", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isPrem) BmGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                if (isPrem) "👑 Aktif" else "Standar",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPrem) BmGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isPrem) "Status Premium aktif! Anda bebas menentukan Custom PIN (4–12 huruf/angka)."
                        else "Upgrade akun ke Premium melalui Digital Shop / Admin untuk mengaktifkan Custom PIN.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customPin,
                            onValueChange = { customPin = it.uppercase().take(12) },
                            label = { Text("Custom PIN (mis: MINERVA)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { vm.checkCustomPin(customPin) }) {
                            Text("Cek")
                        }
                    }
                    if (state.customPinFeedback.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            state.customPinFeedback,
                            fontSize = 12.sp,
                            color = if (state.customPinOk) Color(0xFF22C55E) else BmPing
                        )
                    }
                    if (isPrem) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customPinPassword,
                            onValueChange = { customPinPassword = it },
                            label = { Text("Kata Sandi Konfirmasi") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            vm.saveCustomPin(customPin, customPinPassword)
                            customPinPassword = ""
                        }) { Text("👑 Simpan Custom PIN") }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { vm.openShopScreen() },
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("💳 Upgrade Premium via QRIS") }
                    }
                }
            }

            // 5. Edit Profile Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Edit Profil & Status", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Nama Tampilan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = pmText,
                        onValueChange = { pmText = it },
                        label = { Text("Personal Message (PM)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("available" to "🟢 Available", "busy" to "🔴 Busy", "away" to "🟡 Away", "offline" to "⚫ Offline").forEach { (st, lbl) ->
                            FilterChip(
                                selected = presence == st,
                                onClick = { presence = st },
                                label = { Text(lbl, fontSize = 12.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { avatarPicker.launch("image/*") },
                        enabled = !state.avatarUploading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (state.avatarUploading) "Mengunggah foto profil..."
                            else "Ganti Foto Profil (Support GIF / WebP Bergerak)",
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.updateProfile(displayName, pmText, presence) }) {
                        Text("Simpan Profil")
                    }
                }
            }

            // 5b. Auto-Update Versi Aplikasi
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                var updUrlInput by remember(state.updateCheckUrl) { mutableStateOf(state.updateCheckUrl) }
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("🚀 Pembaruan Aplikasi (v${BuildConfig.VERSION_NAME})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Versi terpasang: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}). Aplikasi otomatis memeriksa rilis terbaru dari website Mierunai.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = updUrlInput,
                        onValueChange = { updUrlInput = it },
                        label = { Text("URL API Update (api/bluemerry.php)") },
                        placeholder = { Text("https://domain-web-anda.com/api/bluemerry.php") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.saveUpdateCheckUrl(updUrlInput) },
                            enabled = !state.checkingUpdate
                        ) {
                            Text(if (state.checkingUpdate) "Memeriksa..." else "🔄 Cek Update Sekarang", fontSize = 12.sp)
                        }
                    }
                }
            }

            // 6. Logout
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
            Spacer(Modifier.height(16.dp))
        }
    }
}
