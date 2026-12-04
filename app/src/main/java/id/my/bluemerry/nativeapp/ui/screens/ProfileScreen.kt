package id.my.bluemerry.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import id.my.bluemerry.nativeapp.data.model.UserSettingsData
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.AvatarCircle
import id.my.bluemerry.nativeapp.ui.components.IphoneBlurImageLightbox
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.BmBlue
import id.my.bluemerry.nativeapp.ui.theme.BmCyan
import id.my.bluemerry.nativeapp.ui.theme.BmGold
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.util.QrCodeUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val me = state.me
    val isPrem = me.isPremium || me.isOwner
    val isGoogleAcc = me.authProvider == "google"
    val isBbm = LocalIsBbmClassic.current
    val cardShape = RoundedCornerShape(if (isBbm) 6.dp else 16.dp)

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.uploadAvatar(uri)
    }

    val qrCameraLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val raw = result.contents
        if (!raw.isNullOrBlank()) vm.handleScannedQr(raw)
    }

    val qrGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val decoded = QrCodeUtil.decodeQrFromUri(context, uri)
            if (!decoded.isNullOrBlank()) {
                vm.handleScannedQr(decoded)
            } else {
                vm.showSnack("QR Code tidak terbaca pada gambar tersebut.")
            }
        }
    }

    var showRotatePinDialog by remember { mutableStateOf(false) }
    var showAvatarLightbox by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val collapseFraction = (scrollState.value / 260f).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            navigationIcon = {
                IconButton(onClick = { vm.closeProfileScreen() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            },
            title = {
                if (collapseFraction > 0.55f) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarCircle(
                            name = me.displayName,
                            avatarUrl = me.avatarUrl,
                            presenceStatus = me.presenceStatus,
                            size = 30.dp,
                            isAnimated = me.avatarIsAnimated
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(me.displayName.ifBlank { "Profil Saya" }, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                            Text("PIN: ${me.pin}", fontSize = 11.sp, color = if (isBbm) Color(0xFFD6DCE5) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    Text("Profil Saya", fontWeight = FontWeight.Bold)
                }
            }
        )

        TabRow(
            selectedTabIndex = state.profileTabIndex,
            containerColor = if (isBbm) BbmHeaderDark else MaterialTheme.colorScheme.surface,
            contentColor = if (isBbm) Color.White else MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = state.profileTabIndex == 0,
                onClick = { vm.selectProfileTab(0) },
                text = { Text("👤 Profil", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = state.profileTabIndex == 1,
                onClick = { vm.selectProfileTab(1) },
                text = { Text("🔑 PIN & QR", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = state.profileTabIndex == 2,
                onClick = { vm.selectProfileTab(2) },
                text = { Text("⚙️ Setting", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state.profileTabIndex) {
                0 -> {
                    // TAB 1: PROFIL & AVATAR (with Collapsible Parallax Hero Header + Pinch-to-Zoom Avatar)
                    var displayName by remember(me.displayName) { mutableStateOf(me.displayName) }
                    var pmText by remember(me.personalMessage) { mutableStateOf(me.personalMessage) }
                    var presence by remember(me.presenceStatus) { mutableStateOf(me.presenceStatus) }

                    Card(
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationY = scrollState.value * 0.25f
                                val sc = 1f - (collapseFraction * 0.08f)
                                scaleX = sc
                                scaleY = sc
                                alpha = (1f - collapseFraction * 0.55f).coerceIn(0.45f, 1f)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            BmBlue.copy(alpha = 0.22f),
                                            BmCyan.copy(alpha = 0.08f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .then(
                                            if (!me.avatarUrl.isNullOrBlank()) {
                                                Modifier.clickable { showAvatarLightbox = true }
                                            } else Modifier
                                        )
                                ) {
                                    AvatarCircle(
                                        name = me.displayName,
                                        avatarUrl = me.avatarUrl,
                                        presenceStatus = me.presenceStatus,
                                        size = (88f - collapseFraction * 18f).dp,
                                        isAnimated = me.avatarIsAnimated
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                UserBadgesRow(
                                    name = me.displayName,
                                    isVerified = me.isVerifiedBadge,
                                    badgeLabel = me.badgeLabel,
                                    isPremium = isPrem,
                                    showBadgeLabel = true,
                                    fontSizeSp = 18f
                                )
                                Text(
                                    "PIN: ${me.pin}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = { avatarPicker.launch("image/*") },
                                    enabled = !state.avatarUploading,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (state.avatarUploading) "Mengunggah foto..."
                                        else "Ganti Foto / GIF Bergerak",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Edit Identitas & Status", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Nama Tampilan") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = pmText,
                                onValueChange = { pmText = it },
                                label = { Text("Personal Message (PM)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("Status Ketersediaan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "available" to "🟢 Available",
                                    "busy" to "🔴 Busy",
                                    "away" to "🟡 Away",
                                    "offline" to "⚫ Offline"
                                ).forEach { (st, lbl) ->
                                    FilterChip(
                                        selected = presence == st,
                                        onClick = { presence = st },
                                        label = { Text(lbl, fontSize = 12.sp) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { vm.updateProfile(displayName, pmText, presence) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("💾 Simpan Profil", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                1 -> {
                    // TAB 2: PIN & QR CODE ASLI
                    val qrPayload = "bluemerry://pin/${me.pin}"
                    val qrBitmap = remember(qrPayload) {
                        QrCodeUtil.generateQrBitmap(qrPayload, 640)?.asImageBitmap()
                    }
                    var customPin by remember(me.pin) { mutableStateOf(me.pin) }
                    var customPinPassword by remember { mutableStateOf("") }

                    Card(
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("QR Code Profil Anda", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Standar ISO/IEC 18004 — langsung terbaca oleh kamera BlueMerry Web & Android.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))

                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                shadowElevation = 4.dp
                            ) {
                                val qrBoxSize = (LocalConfiguration.current.screenWidthDp.dp - 96.dp).coerceIn(160.dp, 220.dp)
                                Box(
                                    modifier = Modifier.size(qrBoxSize).padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = "QR Code ${me.pin}",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Text("Memuat QR Code...", color = Color.Black, fontSize = 12.sp)
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "PIN: ${me.pin}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val opts = ScanOptions().apply {
                                            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                            setPrompt("Scan QR Code Teman BlueMerry")
                                            setBeepEnabled(true)
                                            setOrientationLocked(false)
                                        }
                                        qrCameraLauncher.launch(opts)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Scan QR", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { qrGalleryLauncher.launch("image/*") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("QR Galeri", fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(me.pin))
                                        vm.showSnack("PIN ${me.pin} disalin!")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Salin PIN", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(qrPayload))
                                        vm.showSnack("Tautan QR disalin!")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("🔗 Salin Payload", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Pengaturan PIN (Putar PIN Acak & Custom PIN Premium)
                    Card(
                        shape = cardShape,
                        border = BorderStroke(1.2.dp, BmGold.copy(alpha = 0.6f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("👑 Atur PIN & Custom PIN", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isPrem) BmGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        if (isPrem) "👑 Premium" else "Standar",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPrem) BmGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (isPrem) "Anda bebas memilih Custom PIN (4–12 huruf/angka) atau memutar PIN acak."
                                else "Anda dapat memutar PIN acak gratis, atau upgrade ke Premium untuk Custom PIN pilihan sendiri.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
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
                                    label = { Text(if (isGoogleAcc) "Kata Sandi / Email Google" else "Kata Sandi Konfirmasi") },
                                    visualTransformation = if (isGoogleAcc) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            vm.saveCustomPin(customPin, customPinPassword)
                                            customPinPassword = ""
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("👑 Simpan Custom PIN", fontSize = 12.sp) }
                                    OutlinedButton(onClick = { showRotatePinDialog = true }) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            } else {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { vm.openShopScreen() },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("🎁 Upgrade Premium", fontSize = 12.sp) }
                                    OutlinedButton(onClick = { showRotatePinDialog = true }) {
                                        Text("🔄 Putar PIN", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // TAB 3: SETTING (Tema Klasik BBM Old, PING!, Privasi)
                    val curSet = state.userSettings
                    var selTheme by remember(state.appTheme) { mutableStateOf(state.appTheme) }
                    var selPing by remember(curSet.pingSound) { mutableStateOf(curSet.pingSound) }
                    var selLastSeen by remember(curSet.privacyLastSeen) { mutableStateOf(curSet.privacyLastSeen) }
                    var dnd by remember(curSet.dndEnabled) { mutableStateOf(curSet.dndEnabled) }
                    var readReceipts by remember(curSet.privacyReadReceipts) { mutableStateOf(curSet.privacyReadReceipts) }

                    Card(
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("🎨 Tema Aplikasi", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Pilih tampilan modern atau rasakan nostalgia Tema Klasik BBM Old.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Triple("light", "☀️ Modern Terang", "Bersih, cerah, dan segar"),
                                    Triple("dark", "🌙 Modern Gelap", "Nyaman di mata saat malam"),
                                    Triple("bbm_classic", "📟 Klasik BBM Old (Terang)", "Header metalik gelap, bubble kotak & badge D/R retro"),
                                    Triple("bbm_classic_dark", "📟 Klasik BBM Old (Gelap)", "Nuansa BlackBerry retro dengan mode gelap nyaman di mata")
                                ).forEach { (key, title, desc) ->
                                    val selected = selTheme == key
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        ),
                                        onClick = {
                                            selTheme = key
                                            vm.setAppTheme(key, syncServer = true)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(selected = selected, onClick = {
                                                selTheme = key
                                                vm.setAppTheme(key, syncServer = true)
                                            })
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("⚡ Nada PING! & Privasi", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Nada PING!", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "classic_spark" to "Classic Spark",
                                    "crystal_chime" to "Crystal Chime",
                                    "berry_pulse" to "Berry Pulse",
                                    "gentle_sonar" to "Gentle Sonar"
                                ).forEach { (k, lbl) ->
                                    FilterChip(selected = selPing == k, onClick = { selPing = k }, label = { Text(lbl, fontSize = 12.sp) })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Privasi Last Seen", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("everyone" to "Semua", "contacts" to "Kontak", "nobody" to "Tutup").forEach { (k, lbl) ->
                                    FilterChip(selected = selLastSeen == k, onClick = { selLastSeen = k }, label = { Text(lbl, fontSize = 12.sp) })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Do Not Disturb (DND)", fontSize = 14.sp)
                                Switch(checked = dnd, onCheckedChange = { dnd = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Kirim Read Receipt (R)", fontSize = 14.sp)
                                Switch(checked = readReceipts, onCheckedChange = { readReceipts = it })
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        vm.saveUserSettings(
                                            UserSettingsData(
                                                theme = selTheme,
                                                pingSound = selPing,
                                                privacyLastSeen = selLastSeen,
                                                dndEnabled = dnd,
                                                privacyReadReceipts = readReceipts,
                                                shareActivity = me.shareActivity,
                                                autoPostActivity = me.autoPostActivity
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("💾 Simpan Setting", fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = { vm.testPingAlert() },
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("🔊 Tes PING!") }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showRotatePinDialog) {
        var pwConfirm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRotatePinDialog = false },
            title = { Text("Putar PIN Acak Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isGoogleAcc) "Masukkan kata sandi atau alamat email Google Anda untuk mengonfirmasi pembuatan PIN baru:"
                        else "Masukkan kata sandi Anda untuk mengonfirmasi pembuatan PIN baru:",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = pwConfirm,
                        onValueChange = { pwConfirm = it },
                        label = { Text(if (isGoogleAcc) "Email Google / Kata Sandi" else "Kata Sandi") },
                        visualTransformation = if (isGoogleAcc) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.rotatePin(pwConfirm)
                    showRotatePinDialog = false
                }) { Text("Putar PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showRotatePinDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showAvatarLightbox && !me.avatarUrl.isNullOrBlank()) {
        IphoneBlurImageLightbox(
            imageModel = me.avatarUrl,
            contentDescription = me.displayName,
            onDismiss = { showAvatarLightbox = false }
        )
    }
}
