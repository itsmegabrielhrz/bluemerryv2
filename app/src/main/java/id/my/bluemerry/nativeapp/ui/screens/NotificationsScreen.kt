package id.my.bluemerry.nativeapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.theme.BmPing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(state: AppUiState, vm: BlueMerryViewModel) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = { vm.closeNotificationsScreen() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            },
            title = { Text("Notifikasi (${state.notifications.size})", fontWeight = FontWeight.Bold) },
            actions = {
                if (state.notifications.isNotEmpty()) {
                    IconButton(onClick = { vm.markAllNotifsRead() }) {
                        Icon(Icons.Filled.DoneAll, contentDescription = "Tandai Semua Dibaca")
                    }
                    IconButton(onClick = { confirmClear = true }) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear Notif", tint = BmPing)
                    }
                }
            }
        )

        if (state.notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Tidak ada notifikasi. Semua sudah bersih!", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.notifications, key = { it.id }) { n ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.alpha(if (n.isRead) 0.72f else 1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (n.body.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(n.body, fontSize = 13.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(n.createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { vm.deleteNotif(n.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear Semua Notifikasi?") },
            text = { Text("Semua riwayat notifikasi akan dihapus permanen agar tidak menumpuk.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.clearAllNotifs()
                        confirmClear = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BmPing, contentColor = Color.White)
                ) { Text("Clear Notif") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Batal") }
            }
        )
    }
}
