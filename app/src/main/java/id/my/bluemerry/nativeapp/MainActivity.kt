package id.my.bluemerry.nativeapp

import android.Manifest
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.MainTab
import id.my.bluemerry.nativeapp.ui.screens.*
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.BlueMerryTheme
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.util.AppForegroundTracker
import id.my.bluemerry.nativeapp.util.ChatNotificationHelper

class MainActivity : ComponentActivity() {

    private var pendingDeepLinkPin by mutableStateOf<String?>(null)
    private var pendingNotifConvId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        captureDeepLink(intent)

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

            LaunchedEffect(state.isLoggedIn, pendingDeepLinkPin) {
                val deepLink = pendingDeepLinkPin
                if (state.isLoggedIn && !deepLink.isNullOrBlank()) {
                    vm.handleScannedQr(deepLink)
                    pendingDeepLinkPin = null
                }
            }

            LaunchedEffect(state.isLoggedIn, pendingNotifConvId) {
                val cid = pendingNotifConvId
                if (state.isLoggedIn && cid != null && cid > 0L) {
                    vm.openConversationById(cid)
                    pendingNotifConvId = null
                }
            }

            BlueMerryTheme(themeMode = state.appTheme) {
                val isBbm = LocalIsBbmClassic.current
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
                        state.showProfileScreen -> {
                            BackHandler { vm.closeProfileScreen() }
                            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { pad ->
                                Box(modifier = Modifier.padding(pad)) {
                                    ProfileScreen(state = state, vm = vm)
                                }
                            }
                        }
                        state.showActivityScreen -> {
                            BackHandler { vm.closeActivityScreen() }
                            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { pad ->
                                Box(modifier = Modifier.padding(pad)) {
                                    ActivityScreen(state = state, vm = vm)
                                }
                            }
                        }
                        state.showAdminScreen -> {
                            BackHandler { vm.closeAdminScreen() }
                            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { pad ->
                                Box(modifier = Modifier.padding(pad)) {
                                    AdminPanelScreen(state = state, vm = vm)
                                }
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
                                    NavigationBar(
                                        containerColor = if (isBbm) BbmHeaderDark else MaterialTheme.colorScheme.surface,
                                        contentColor = if (isBbm) Color.White else MaterialTheme.colorScheme.onSurface
                                    ) {
                                        val itemColors = if (isBbm) {
                                            NavigationBarItemDefaults.colors(
                                                selectedIconColor = Color.White,
                                                selectedTextColor = Color.White,
                                                indicatorColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = Color(0xFFCBD5E1),
                                                unselectedTextColor = Color(0xFFCBD5E1)
                                            )
                                        } else {
                                            NavigationBarItemDefaults.colors()
                                        }
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.CHATS,
                                            onClick = { vm.selectTab(MainTab.CHATS) },
                                            colors = itemColors,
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
                                            colors = itemColors,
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
                                            colors = itemColors,
                                            icon = { Icon(Icons.Filled.Groups, contentDescription = "Grup") },
                                            label = { Text("Grup", fontSize = 11.sp) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.UPDATES,
                                            onClick = { vm.selectTab(MainTab.UPDATES) },
                                            colors = itemColors,
                                            icon = { Icon(Icons.Filled.DynamicFeed, contentDescription = "Updates") },
                                            label = { Text("Updates", fontSize = 11.sp) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.MENU,
                                            onClick = { vm.selectTab(MainTab.MENU) },
                                            colors = itemColors,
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

                    // Dialog Auto-Update Global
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

    override fun onResume() {
        super.onResume()
        AppForegroundTracker.isForeground = true
    }

    override fun onPause() {
        super.onPause()
        AppForegroundTracker.isForeground = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureDeepLink(intent)
    }

    private fun captureDeepLink(intent: Intent?) {
        if (intent == null) return
        val cid = intent.getLongExtra(ChatNotificationHelper.EXTRA_CONVERSATION_ID, 0L)
        if (cid > 0L) {
            pendingNotifConvId = cid
        }
        val data = intent.dataString
        if (!data.isNullOrBlank() && data.startsWith("bluemerry://", ignoreCase = true)) {
            pendingDeepLinkPin = data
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
