package id.my.bluemerry.nativeapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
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
import id.my.bluemerry.nativeapp.ui.theme.BmOnline
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.util.ApkUpdateInstaller
import id.my.bluemerry.nativeapp.util.AppForegroundTracker
import id.my.bluemerry.nativeapp.util.ChatNotificationHelper
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    private var pendingDeepLinkPin by mutableStateOf<String?>(null)
    private var pendingNotifConvId by mutableStateOf<Long?>(null)
    private var pendingNotifId by mutableStateOf<Long?>(null)
    private var resumeTrigger by mutableStateOf(0)
    private var pendingInstallApkFile: File? = null

    @OptIn(ExperimentalFoundationApi::class)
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
            val coroutineScope = rememberCoroutineScope()

            var isDownloadingApk by remember { mutableStateOf(false) }
            var downloadProgress by remember { mutableStateOf(0) }
            var downloadError by remember { mutableStateOf("") }

            // Auto-detect web updates on app resume (throttled)
            LaunchedEffect(resumeTrigger) {
                if (resumeTrigger > 0) {
                    vm.checkForAppUpdateIfDue()
                }
            }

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

            LaunchedEffect(state.isLoggedIn, pendingNotifId) {
                val nid = pendingNotifId
                if (state.isLoggedIn && nid != null && nid > 0L) {
                    vm.handleNotifTap(nid)
                    pendingNotifId = null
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
                            val tabs = MainTab.values()
                            val pagerState = rememberPagerState(
                                initialPage = state.currentTab.ordinal,
                                pageCount = { tabs.size }
                            )

                            // Swipe Pager -> Sync active tab in ViewModel
                            LaunchedEffect(pagerState.currentPage) {
                                val swipedTab = tabs.getOrElse(pagerState.currentPage) { MainTab.CHATS }
                                if (swipedTab != state.currentTab) {
                                    vm.selectTab(swipedTab)
                                }
                            }

                            // ViewModel tab change (e.g. from button or QR scan) -> Smoothly scroll Pager
                            LaunchedEffect(state.currentTab) {
                                val targetIdx = state.currentTab.ordinal
                                if (pagerState.currentPage != targetIdx) {
                                    pagerState.animateScrollToPage(targetIdx)
                                }
                            }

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
                                            onClick = {
                                                vm.selectTab(MainTab.CHATS)
                                                coroutineScope.launch { pagerState.animateScrollToPage(MainTab.CHATS.ordinal) }
                                            },
                                            colors = itemColors,
                                            icon = {
                                                BadgedBox(badge = {
                                                    if (totalUnreadChats > 0) Badge { Text(totalUnreadChats.toString()) }
                                                }) { Icon(Icons.Filled.ChatBubble, contentDescription = "Chats") }
                                            },
                                            label = { Text("Chats", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.CONTACTS,
                                            onClick = {
                                                vm.selectTab(MainTab.CONTACTS)
                                                coroutineScope.launch { pagerState.animateScrollToPage(MainTab.CONTACTS.ordinal) }
                                            },
                                            colors = itemColors,
                                            icon = {
                                                BadgedBox(badge = {
                                                    if (reqCount > 0) Badge { Text(reqCount.toString()) }
                                                }) { Icon(Icons.Filled.People, contentDescription = "Kontak") }
                                            },
                                            label = { Text("Kontak", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.GROUPS,
                                            onClick = {
                                                vm.selectTab(MainTab.GROUPS)
                                                coroutineScope.launch { pagerState.animateScrollToPage(MainTab.GROUPS.ordinal) }
                                            },
                                            colors = itemColors,
                                            icon = { Icon(Icons.Filled.Groups, contentDescription = "Grup") },
                                            label = { Text("Grup", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.UPDATES,
                                            onClick = {
                                                vm.selectTab(MainTab.UPDATES)
                                                coroutineScope.launch { pagerState.animateScrollToPage(MainTab.UPDATES.ordinal) }
                                            },
                                            colors = itemColors,
                                            icon = { Icon(Icons.Filled.DynamicFeed, contentDescription = "Updates") },
                                            label = { Text("Updates", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                        )
                                        NavigationBarItem(
                                            selected = state.currentTab == MainTab.MENU,
                                            onClick = {
                                                vm.selectTab(MainTab.MENU)
                                                coroutineScope.launch { pagerState.animateScrollToPage(MainTab.MENU.ordinal) }
                                            },
                                            colors = itemColors,
                                            icon = {
                                                BadgedBox(badge = {
                                                    if (notifCount > 0) Badge { Text(notifCount.toString()) }
                                                }) { Icon(Icons.Filled.Menu, contentDescription = "Menu") }
                                            },
                                            label = { Text("Menu", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) { page ->
                                    when (tabs.getOrElse(page) { MainTab.CHATS }) {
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

                    // Dialog Auto-Update Global (Direct In-App Download & Install via FileProvider)
                    state.availableUpdate?.let { upd ->
                        val hasInstallPerm = remember(resumeTrigger) {
                            ApkUpdateInstaller.canRequestPackageInstalls(this@MainActivity)
                        }
                        AlertDialog(
                            onDismissRequest = {
                                if (!upd.forceUpdate && !isDownloadingApk) {
                                    downloadError = ""
                                    vm.dismissUpdateDialog()
                                }
                            },
                            title = { Text("🚀 Update Tersedia: v${upd.versionName}", fontWeight = FontWeight.Bold) },
                            text = {
                                Column {
                                    Text(
                                        "Versi baru BlueMerry (v${upd.versionName}" +
                                            (if (upd.sizeLabel.isNotBlank()) " • ${upd.sizeLabel}" else "") +
                                            ") terdeteksi dari web! Versi saat ini: v${BuildConfig.VERSION_NAME}.",
                                        fontSize = 13.sp
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (hasInstallPerm) BmOnline.copy(alpha = 0.14f) else BmPing.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (hasInstallPerm) "✅ Izin instal otomatis aktif — langsung pasang setelah unduh"
                                            else "ℹ️ Izin 'Instal aplikasi tidak dikenal' akan diminta 1x untuk update otomatis",
                                            fontSize = 11.sp,
                                            color = if (hasInstallPerm) BmOnline else BmPing,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    if (upd.changelog.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text("Apa yang baru:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Spacer(Modifier.height(4.dp))
                                        upd.changelog.take(6).forEach { line ->
                                            Text("• $line", fontSize = 12.sp)
                                        }
                                    }
                                    if (isDownloadingApk) {
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            if (downloadProgress > 0) "Mengunduh pembaruan... $downloadProgress%"
                                            else "Menghubungkan ke server unduhan...",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        if (downloadProgress > 0) {
                                            LinearProgressIndicator(
                                                progress = { downloadProgress / 100f },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                    if (downloadError.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            downloadError,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = !isDownloadingApk,
                                    onClick = {
                                        downloadError = ""
                                        isDownloadingApk = true
                                        downloadProgress = 0
                                        coroutineScope.launch {
                                            val result = ApkUpdateInstaller.downloadApk(
                                                context = this@MainActivity,
                                                downloadUrl = upd.downloadUrl,
                                                versionName = upd.versionName,
                                                onProgress = { pct -> downloadProgress = pct }
                                            )
                                            isDownloadingApk = false
                                            if (result.ok && result.apkFile != null) {
                                                installDownloadedApk(result.apkFile)
                                                if (!upd.forceUpdate) vm.dismissUpdateDialog()
                                            } else {
                                                downloadError = result.error.ifBlank { "Gagal mengunduh APK." }
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (isDownloadingApk) "Mengunduh..." else "⬇️ Perbarui Langsung")
                                }
                            },
                            dismissButton = {
                                if (!isDownloadingApk) {
                                    if (downloadError.isNotBlank()) {
                                        TextButton(onClick = { openInBrowser(upd.downloadUrl) }) {
                                            Text("Unduh via Browser")
                                        }
                                    } else if (!upd.forceUpdate) {
                                        TextButton(onClick = { vm.dismissUpdateDialog() }) {
                                            Text("Nanti")
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppForegroundTracker.isForeground = true
        resumeTrigger++
        // If user just returned from granting "Install unknown apps" permission, resume APK install automatically!
        val queuedApk = pendingInstallApkFile
        if (queuedApk != null && queuedApk.exists() && ApkUpdateInstaller.canRequestPackageInstalls(this)) {
            pendingInstallApkFile = null
            ApkUpdateInstaller.launchPackageInstaller(this, queuedApk)
        }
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
        val nid = intent.getLongExtra(ChatNotificationHelper.EXTRA_NOTIF_ID, 0L)
        if (nid > 0L) {
            pendingNotifId = nid
        }
        val data = intent.dataString
        if (!data.isNullOrBlank() && data.startsWith("bluemerry://", ignoreCase = true)) {
            pendingDeepLinkPin = data
        }
    }

    private fun installDownloadedApk(apkFile: File) {
        if (!ApkUpdateInstaller.canRequestPackageInstalls(this)) {
            pendingInstallApkFile = apkFile
            android.widget.Toast.makeText(
                this,
                "Aktifkan izin 'Instal aplikasi tidak dikenal' untuk BlueMerry, lalu kembali untuk memasang update otomatis.",
                android.widget.Toast.LENGTH_LONG
            ).show()
            ApkUpdateInstaller.openUnknownAppSourcesSettings(this)
            return
        }
        val launched = ApkUpdateInstaller.launchPackageInstaller(this, apkFile)
        if (!launched) {
            android.widget.Toast.makeText(
                this,
                "Gagal membuka pemasang APK. Coba unduh melalui browser.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openInBrowser(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) {
        }
    }
}
