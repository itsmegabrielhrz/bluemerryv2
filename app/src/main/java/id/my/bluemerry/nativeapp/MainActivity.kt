package id.my.bluemerry.nativeapp

import android.Manifest
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.MainTab
import id.my.bluemerry.nativeapp.ui.screens.*
import id.my.bluemerry.nativeapp.ui.theme.BlueMerryTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2001)
            }
        }

        setContent {
            val vm: BlueMerryViewModel = viewModel()
            val state by vm.state.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.snackMessage) {
                val msg = state.snackMessage
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    vm.clearSnack()
                }
            }

            BlueMerryTheme(darkTheme = state.darkTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when {
                        state.checkingSession -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        !state.isLoggedIn -> {
                            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { pad ->
                                Box(modifier = Modifier.padding(pad)) {
                                    AuthScreen(state = state, vm = vm)
                                }
                            }
                        }
                        state.activeConversation != null -> {
                            BackHandler { vm.closeConversation() }
                            Box(modifier = Modifier.fillMaxSize()) {
                                ChatDetailScreen(state = state, vm = vm)
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier.align(Alignment.TopCenter)
                                )
                            }
                        }
                        state.showNotificationsScreen -> {
                            BackHandler { vm.closeNotificationsScreen() }
                            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { pad ->
                                Box(modifier = Modifier.padding(pad)) {
                                    NotificationsScreen(state = state, vm = vm)
                                }
                            }
                        }
                        state.showShopScreen -> {
                            BackHandler { vm.closeShopScreen() }
                            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { pad ->
                                Box(modifier = Modifier.padding(pad)) {
                                    ShopScreen(state = state, vm = vm)
                                }
                            }
                        }
                        else -> {
                            val totalUnreadChats = state.conversations.sumOf { it.unreadCount }
                            val reqCount = state.contactRequests.size
                            val notifCount = state.unreadNotifCount

                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                bottomBar = {
                                    NavigationBar {
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.CHATS,
                                            onClick = { vm.selectTab(MainTab.CHATS) },
                                            icon = {
                                                BadgedBox(badge = {
                                                    if (totalUnreadChats > 0) Badge { Text(totalUnreadChats.toString()) }
                                                }) { Icon(Icons.Filled.ChatBubble, contentDescription = "Chats") }
                                            },
                                            label = { Text("Chats", fontSize = 11.sp) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.CONTACTS,
                                            onClick = { vm.selectTab(MainTab.CONTACTS) },
                                            icon = {
                                                BadgedBox(badge = {
                                                    if (reqCount > 0) Badge { Text(reqCount.toString()) }
                                                }) { Icon(Icons.Filled.People, contentDescription = "Kontak") }
                                            },
                                            label = { Text("Kontak", fontSize = 11.sp) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.GROUPS,
                                            onClick = { vm.selectTab(MainTab.GROUPS) },
                                            icon = { Icon(Icons.Filled.Groups, contentDescription = "Grup") },
                                            label = { Text("Grup", fontSize = 11.sp) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.UPDATES,
                                            onClick = { vm.selectTab(MainTab.UPDATES) },
                                            icon = { Icon(Icons.Filled.DynamicFeed, contentDescription = "Updates") },
                                            label = { Text("Updates", fontSize = 11.sp) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.MENU,
                                            onClick = { vm.selectTab(MainTab.MENU) },
                                            icon = {
                                                BadgedBox(badge = {
                                                    if (notifCount > 0) Badge { Text(notifCount.toString()) }
                                                }) { Icon(Icons.Filled.Menu, contentDescription = "Menu") }
                                            },
                                            label = { Text("Menu", fontSize = 11.sp) }
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                    when (state.currentTab) {
                                        MainTab.CHATS -> ChatsScreen(state = state, vm = vm)
                                        MainTab.CONTACTS -> ContactsScreen(state = state, vm = vm)
                                        MainTab.GROUPS -> GroupsScreen(state = state, vm = vm)
                                        MainTab.UPDATES -> UpdatesScreen(state = state, vm = vm)
                                        MainTab.MENU -> MenuSettingsScreen(state = state, vm = vm)
                                    }
                                }
                            }
                        }
                    }

                    // Dialog Auto-Update Global (muncul otomatis saat ada versi lebih baru)
                    state.availableUpdate?.let { upd ->
                        AlertDialog(
                            onDismissRequest = { if (!upd.forceUpdate) vm.dismissUpdateDialog() },
                            title = { Text("🚀 Update Tersedia: v${upd.versionName}", fontWeight = FontWeight.Bold) },
                            text = {
                                Column {
                                    Text(
                                        "Versi baru BlueMerry (v${upd.versionName}" +
                                            (if (upd.sizeLabel.isNotBlank()) " • ${upd.sizeLabel}" else "") +
                                            ") sudah tersedia! Versi saat ini: v${BuildConfig.VERSION_NAME}.",
                                        fontSize = 13.sp
                                    )
                                    if (upd.changelog.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text("Apa yang baru:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Spacer(Modifier.height(4.dp))
                                        upd.changelog.take(6).forEach { line ->
                                            Text("• $line", fontSize = 12.sp)
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    startApkDownload(upd.downloadUrl, upd.versionName)
                                    if (!upd.forceUpdate) vm.dismissUpdateDialog()
                                }) {
                                    Text("⬇️ Unduh & Perbarui")
                                }
                            },
                            dismissButton = if (!upd.forceUpdate) {
                                {
                                    TextButton(onClick = { vm.dismissUpdateDialog() }) {
                                        Text("Nanti")
                                    }
                                }
                            } else null
                        )
                    }
                }
            }
        }
    }

    private fun startApkDownload(url: String, versionName: String) {
        try {
            val req = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle("BlueMerry v$versionName")
                setDescription("Mengunduh pembaruan BlueMerry Messenger...")
                setMimeType("application/vnd.android.package-archive")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "BlueMerry-v$versionName.apk")
            }
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(req)
            android.widget.Toast.makeText(
                this,
                "Mengunduh BlueMerry-v$versionName.apk... Cek notifikasi atas lalu ketuk untuk memasang.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        } catch (_: Throwable) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Throwable) {
            }
        }
    }
}
