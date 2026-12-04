package id.my.bluemerry.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.ActivityStatusLine
import id.my.bluemerry.nativeapp.ui.components.AvatarCircle
import id.my.bluemerry.nativeapp.ui.components.ChatListSkeleton
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.util.QrCodeUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val context = LocalContext.current
    val isBbm = LocalIsBbmClassic.current
    var lookupInput by remember { mutableStateOf("") }

    val qrCameraLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val raw = result.contents
        if (!raw.isNullOrBlank()) {
            val extracted = QrCodeUtil.extractPinOrQuery(raw)
            lookupInput = extracted
            vm.lookupContact(extracted)
        }
    }

    val qrGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val decoded = QrCodeUtil.decodeQrFromUri(context, uri)
            if (!decoded.isNullOrBlank()) {
                val extracted = QrCodeUtil.extractPinOrQuery(decoded)
                lookupInput = extracted
                vm.lookupContact(extracted)
            } else {
                vm.showSnack("QR Code tidak terbaca pada gambar tersebut.")
            }
        }
    }

    fun launchCameraQr() {
        val opts = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Arahkan kamera ke QR Code BlueMerry")
            setBeepEnabled(true)
            setOrientationLocked(false)
        }
        qrCameraLauncher.launch(opts)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                actionIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            title = { Text("Kontak (${state.contacts.size})", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = { launchCameraQr() }) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan QR")
                }
                IconButton(onClick = { vm.refreshContacts() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Segarkan")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(if (isBbm) 6.dp else 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Tambah Kontak (PIN / QR / Username)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = lookupInput,
                                onValueChange = { lookupInput = it },
                                placeholder = { Text("Masukkan PIN atau username") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { vm.lookupContact(lookupInput) }) {
                                Text("Cari")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { launchCameraQr() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan QR Kamera", fontSize = 12.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { qrGalleryLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("QR dari Galeri", fontSize = 12.sp, maxLines = 1)
                            }
                        }
                        if (state.lookupError.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(state.lookupError, color = BmPing, fontSize = 13.sp)
                        }
                        state.lookupResult?.let { u ->
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    UserBadgesRow(
                                        name = u.displayName,
                                        isVerified = u.isVerifiedBadge,
                                        badgeLabel = u.badgeLabel,
                                        isPremium = u.isPremium,
                                        showBadgeLabel = true
                                    )
                                    Text("PIN: ${u.pin}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (u.personalMessage.isNotBlank()) {
                                        Text(u.personalMessage, fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Button(onClick = { vm.sendContactRequest(u.id) }) {
                                        Text("Kirim Permintaan Pertemanan")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.contactRequests.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(if (isBbm) 6.dp else 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Permintaan Masuk (${state.contactRequests.size})", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            state.contactRequests.forEach { req ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        UserBadgesRow(name = req.displayName, isVerified = req.isVerifiedBadge)
                                        Text("PIN: ${req.pin}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(
                                        onClick = { vm.respondContactRequest(req.id, "accept") },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Terima", fontSize = 12.sp) }
                                    Spacer(Modifier.width(6.dp))
                                    OutlinedButton(
                                        onClick = { vm.respondContactRequest(req.id, "decline") },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Tolak", fontSize = 12.sp) }
                                }
                            }
                        }
                    }
                }
            }

            if (state.contactsLoading && state.contacts.isEmpty()) {
                item {
                    Box(modifier = Modifier.height(340.dp)) {
                        ChatListSkeleton(count = 4)
                    }
                }
            }

            items(state.contacts, key = { it.id }) { contact ->
                val live = state.peerActivities[contact.id]
                val effStatus = live?.status ?: contact.effectiveStatus
                val effAct = if (live != null) live.activity else contact.activity

                Card(
                    shape = RoundedCornerShape(if (isBbm) 6.dp else 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarCircle(
                            name = contact.displayName,
                            avatarUrl = contact.avatarUrl,
                            presenceStatus = effStatus,
                            size = 46.dp,
                            isAnimated = contact.avatarIsAnimated
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            UserBadgesRow(
                                name = contact.nickname.ifBlank { contact.displayName },
                                isVerified = contact.isVerifiedBadge,
                                badgeLabel = contact.badgeLabel,
                                isPremium = contact.isPremium,
                                showBadgeLabel = true
                            )
                            Text(
                                "PIN: ${contact.pin} • ${contact.category}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (effAct != null) {
                                ActivityStatusLine(activity = effAct, userName = contact.displayName, fullFormat = true, maxLines = 2)
                            }
                            if (contact.personalMessage.isNotBlank()) {
                                Text(contact.personalMessage, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { vm.startChatWithContact(contact) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Chat", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
