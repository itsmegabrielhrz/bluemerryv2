package id.my.bluemerry.nativeapp.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.ActivityStatusLine
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val me = state.me
    val isBbm = LocalIsBbmClassic.current
    val cardShape = RoundedCornerShape(if (isBbm) 6.dp else 16.dp)

    var actType by remember(me.activity?.type) { mutableStateOf(me.activity?.type ?: "playing") }
    var actName by remember(me.activity?.name) { mutableStateOf(me.activity?.name ?: "") }
    var actDetail by remember(me.activity?.detail) { mutableStateOf(me.activity?.detail ?: "") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            navigationIcon = {
                IconButton(onClick = { vm.closeActivityScreen() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            },
            title = { Text("🎮 Akses Aktivitas Realtime", fontWeight = FontWeight.Bold) }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Pengaturan Aktivitas", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    if (me.activity != null && me.shareActivity) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Aktif sekarang:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                ActivityStatusLine(activity = me.activity, userName = me.displayName, fullFormat = true, maxLines = 2)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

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
                            Text("Otomatis buat status di Updates saat aktivitas berubah", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = me.autoPostActivity, onCheckedChange = { vm.toggleAutoPostActivity(it) })
                    }

                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "🎵 Auto-Detect Spotify (Aman Play Protect)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                "Aktifkan 'Device Broadcast Status' (Status Siaran Perangkat) di Pengaturan Spotify agar judul lagu otomatis tampil di BlueMerry tanpa izin sensitif & tanpa notifikasi.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    Text("Preset Cepat (1-Klik)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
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

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("playing" to "🎮 Game", "listening" to "🎵 Lagu", "watching" to "🎬 Film").forEach { (t, lbl) ->
                            FilterChip(
                                selected = actType == t,
                                onClick = { actType = t },
                                label = { Text(lbl, fontSize = 12.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = actName,
                        onValueChange = { actName = it },
                        label = { Text("Nama Game / Lagu / Film") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = actDetail,
                        onValueChange = { actDetail = it },
                        label = { Text("Detail (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { if (actName.isNotBlank()) vm.setActivity(actType, actName, actDetail) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Pasang Aktivitas") }
                        OutlinedButton(onClick = { vm.clearActivity() }) {
                            Text("Hentikan")
                        }
                    }
                }
            }
        }
    }
}
