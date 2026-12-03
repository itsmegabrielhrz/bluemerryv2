package id.my.bluemerry.nativeapp.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.onesignal.OneSignal
import id.my.bluemerry.nativeapp.BlueMerryApp
import id.my.bluemerry.nativeapp.BuildConfig
import id.my.bluemerry.nativeapp.data.model.*
import id.my.bluemerry.nativeapp.service.SpotifyBroadcastTracker
import id.my.bluemerry.nativeapp.util.PingAlertHelper
import id.my.bluemerry.nativeapp.util.QrCodeUtil
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MainTab { CHATS, CONTACTS, GROUPS, UPDATES, MENU }

data class AppUiState(
    val checkingSession: Boolean = true,
    val isLoggedIn: Boolean = false,
    val appTheme: String = "dark",
    val darkTheme: Boolean = true,
    val serverUrl: String = "",
    val googleWebClientId: String = "",
    val me: UserProfile = UserProfile(),
    val userSettings: UserSettingsData = UserSettingsData(),
    val currentTab: MainTab = MainTab.CHATS,
    val showNotificationsScreen: Boolean = false,
    val showShopScreen: Boolean = false,
    val showProfileScreen: Boolean = false,
    val profileTabIndex: Int = 0,
    val showActivityScreen: Boolean = false,
    val shopLoading: Boolean = false,
    val proofUploading: Boolean = false,
    val avatarUploading: Boolean = false,
    val shopItems: List<ShopItem> = emptyList(),
    val shopPurchases: List<ShopPurchase> = emptyList(),
    val qrisConfig: QrisConfig = QrisConfig(),
    val activeQrisPurchase: ShopPurchase? = null,
    val updateCheckUrl: String = "",
    val availableUpdate: AppUpdateInfo? = null,
    val checkingUpdate: Boolean = false,
    val activeConversation: ConversationItem? = null,
    val conversations: List<ConversationItem> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val typingUsers: List<String> = emptyList(),
    val stickerPacks: List<StickerPack> = emptyList(),
    val contacts: List<ContactItem> = emptyList(),
    val contactRequests: List<ContactRequestItem> = emptyList(),
    val lookupResult: PeerInfo? = null,
    val lookupError: String = "",
    val myGroups: List<GroupItem> = emptyList(),
    val discoverGroups: List<GroupItem> = emptyList(),
    val updates: List<UpdatePost> = emptyList(),
    val activePostComments: List<PostComment> = emptyList(),
    val commentsPostId: Long? = null,
    val notifications: List<NotificationItem> = emptyList(),
    val unreadNotifCount: Int = 0,
    val peerActivities: Map<Long, PeerActivityUpdate> = emptyMap(),
    val captchaMode: String = "image",
    val captchaQuestion: String = "",
    val captchaImageData: String = "",
    val captchaImageUrl: String = "",
    val isBusy: Boolean = false,
    val customPinFeedback: String = "",
    val customPinOk: Boolean = false,
    val snackMessage: String? = null
)

class BlueMerryViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BlueMerryApp
    val api = app.api

    private val _state = MutableStateFlow(
        AppUiState(
            appTheme = api.getSavedTheme(),
            darkTheme = api.getSavedTheme() == "dark",
            serverUrl = api.getBaseUrl(),
            googleWebClientId = api.getGoogleWebClientId(),
            updateCheckUrl = api.getUpdateCheckUrl()
        )
    )
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var lastMsgId: Long = 0L
    private var lastNotifId: Long = 0L

    init {
        bootstrapSession()
        checkForAppUpdate(silent = true)
    }

    fun clearSnack() {
        _state.update { it.copy(snackMessage = null) }
    }

    fun showSnack(msg: String) {
        _state.update { it.copy(snackMessage = msg) }
    }

    fun updateServerUrl(url: String) {
        api.setBaseUrl(url)
        _state.update { it.copy(serverUrl = api.getBaseUrl()) }
        loadCaptcha()
        showSnack("Server diubah ke ${api.getBaseUrl()}")
    }

    fun saveUpdateCheckUrl(url: String) {
        api.setUpdateCheckUrl(url)
        _state.update { it.copy(updateCheckUrl = api.getUpdateCheckUrl()) }
        if (url.isNotBlank()) {
            checkForAppUpdate(silent = false)
        } else {
            showSnack("URL Cek Update dikosongkan.")
        }
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        val url = api.getUpdateCheckUrl()
        if (url.isBlank()) {
            if (!silent) showSnack("Isi URL API Update (https://web-anda.com/api/bluemerry.php) terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(checkingUpdate = true) }
            val res = api.checkAppUpdate(url)
            _state.update { it.copy(checkingUpdate = false) }
            if (res.ok && res.data != null) {
                val info = res.data
                if (info.versionCode > BuildConfig.VERSION_CODE && info.downloadUrl.isNotBlank()) {
                    _state.update { it.copy(availableUpdate = info) }
                } else if (!silent) {
                    showSnack("✅ Aplikasi sudah versi terbaru (v${BuildConfig.VERSION_NAME}).")
                }
            } else if (!silent) {
                showSnack(res.error.ifBlank { "Gagal memeriksa pembaruan." })
            }
        }
    }

    fun dismissUpdateDialog() {
        val upd = _state.value.availableUpdate
        if (upd != null && upd.forceUpdate) return
        _state.update { it.copy(availableUpdate = null) }
    }

    fun updateGoogleWebClientId(clientId: String) {
        api.setGoogleWebClientId(clientId)
        _state.update { it.copy(googleWebClientId = api.getGoogleWebClientId()) }
        showSnack("Google Web Client ID diperbarui.")
    }

    fun setAppTheme(theme: String, syncServer: Boolean = true) {
        val clean = if (theme in listOf("light", "dark", "bbm_classic")) theme else "dark"
        api.setSavedTheme(clean)
        _state.update {
            it.copy(
                appTheme = clean,
                darkTheme = clean == "dark",
                userSettings = it.userSettings.copy(theme = clean),
                me = it.me.copy(theme = clean)
            )
        }
        if (syncServer && _state.value.isLoggedIn) {
            val cur = _state.value.userSettings.copy(theme = clean)
            viewModelScope.launch { api.updateSettings(cur) }
        }
    }

    fun toggleDarkTheme() {
        val order = listOf("light", "dark", "bbm_classic")
        val idx = order.indexOf(_state.value.appTheme).let { if (it < 0) 0 else it }
        val next = order[(idx + 1) % order.size]
        setAppTheme(next, syncServer = true)
        val lbl = when (next) {
            "bbm_classic" -> "Klasik BBM Old"
            "dark" -> "Gelap"
            else -> "Terang"
        }
        showSnack("Tema diubah ke $lbl")
    }

    fun bootstrapSession() {
        viewModelScope.launch {
            _state.update { it.copy(checkingSession = true) }
            val meRes = api.getMe()
            if (meRes.ok && meRes.data != null) {
                onAuthenticated(meRes.data)
            } else {
                _state.update { it.copy(checkingSession = false, isLoggedIn = false) }
                loadCaptcha()
            }
        }
    }

    fun loadCaptcha() {
        viewModelScope.launch {
            val res = api.getCaptcha()
            if (res.ok && res.data != null) {
                val c = res.data
                _state.update {
                    it.copy(
                        captchaMode = c.mode,
                        captchaQuestion = c.question,
                        captchaImageData = c.imageData,
                        captchaImageUrl = c.imageUrl
                    )
                }
            }
        }
    }

    fun loginWithGoogle(idToken: String) {
        if (idToken.isBlank()) {
            showSnack("Google ID Token tidak valid.")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val res = api.loginWithGoogle(idToken)
            _state.update { it.copy(isBusy = false) }
            if (res.ok) {
                if (res.message.isNotBlank()) showSnack(res.message)
                val meRes = api.getMe()
                val loaded = meRes.data ?: res.data
                if (loaded != null && loaded.id > 0L) {
                    onAuthenticated(loaded)
                }
            } else {
                showSnack(res.error.ifBlank { "Login Google gagal" })
            }
        }
    }

    fun login(identifier: String, password: String) {
        if (identifier.isBlank() || password.isBlank()) {
            showSnack("Email/PIN dan kata sandi wajib diisi.")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val res = api.login(identifier, password)
            _state.update { it.copy(isBusy = false) }
            if (res.ok) {
                val meRes = api.getMe()
                onAuthenticated(meRes.data ?: res.data ?: UserProfile())
            } else {
                showSnack(res.error.ifBlank { "Login gagal" })
            }
        }
    }

    fun register(displayName: String, email: String, username: String, password: String, captchaAnswer: String) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val res = api.register(displayName, email, username, password, captchaAnswer)
            _state.update { it.copy(isBusy = false) }
            if (res.ok) {
                showSnack(res.data ?: "Akun berhasil dibuat!")
                val meRes = api.getMe()
                if (meRes.ok && meRes.data != null) {
                    onAuthenticated(meRes.data)
                } else {
                    loadCaptcha()
                }
            } else {
                showSnack(res.error.ifBlank { "Registrasi gagal" })
                loadCaptcha()
            }
        }
    }

    private fun onAuthenticated(user: UserProfile) {
        val resolvedTheme = when (user.theme) {
            "light", "dark", "bbm_classic" -> user.theme
            else -> api.getSavedTheme()
        }
        api.setSavedTheme(resolvedTheme)
        _state.update {
            it.copy(
                checkingSession = false,
                isLoggedIn = true,
                me = user,
                appTheme = resolvedTheme,
                darkTheme = resolvedTheme == "dark",
                userSettings = it.userSettings.copy(
                    theme = resolvedTheme,
                    shareActivity = user.shareActivity,
                    autoPostActivity = user.autoPostActivity
                )
            )
        }
        refreshUserSettings()
        if (BuildConfig.ONESIGNAL_APP_ID.isNotBlank() && user.id > 0L) {
            try { OneSignal.login("bm_user_${user.id}") } catch (_: Throwable) {}
        }
        syncNativeActivityBridge(user)
        refreshAllInitial()
        startPolling()
    }

    private fun syncNativeActivityBridge(user: UserProfile) {
        viewModelScope.launch {
            val bRes = api.getActivityBridgeInfo()
            if (bRes.ok && bRes.data != null) {
                val (bridgeUrl, token) = bRes.data
                val prefs = app.getSharedPreferences(BlueMerryApp.PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit()
                    .putString("bridge_url", bridgeUrl)
                    .putString("activity_token", token)
                    .putBoolean("share_activity", user.shareActivity)
                    .apply()

                SpotifyBroadcastTracker.register(app)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            pollJob?.cancel()
            app.getSharedPreferences(BlueMerryApp.PREFS_NAME, Context.MODE_PRIVATE)
                .edit().remove("activity_token").apply()
            SpotifyBroadcastTracker.clearCachedState()
            try { OneSignal.logout() } catch (_: Throwable) {}
            api.logout()
            lastMsgId = 0L
            lastNotifId = 0L
            _state.value = AppUiState(
                checkingSession = false,
                isLoggedIn = false,
                serverUrl = api.getBaseUrl()
            )
            loadCaptcha()
        }
    }

    private fun refreshAllInitial() {
        viewModelScope.launch {
            refreshConversations()
            refreshContacts()
            refreshNotifications()
            val sRes = api.getStickerPacks()
            if (sRes.ok && sRes.data != null) {
                _state.update { it.copy(stickerPacks = sRes.data) }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _state.update {
            it.copy(
                currentTab = tab,
                activeConversation = null,
                showNotificationsScreen = false,
                showShopScreen = false,
                activeQrisPurchase = null
            )
        }
        viewModelScope.launch {
            when (tab) {
                MainTab.CHATS -> refreshConversations()
                MainTab.CONTACTS -> refreshContacts()
                MainTab.GROUPS -> refreshGroups()
                MainTab.UPDATES -> refreshUpdates()
                MainTab.MENU -> {
                    val meRes = api.getMe()
                    if (meRes.ok && meRes.data != null) {
                        _state.update { it.copy(me = meRes.data) }
                    }
                    refreshNotifications()
                }
            }
        }
    }

    // ==================== CHATS ====================

    fun refreshConversations() {
        viewModelScope.launch {
            val res = api.getConversations()
            if (res.ok && res.data != null) {
                _state.update { it.copy(conversations = res.data) }
            }
        }
    }

    fun openConversation(conv: ConversationItem) {
        _state.update {
            it.copy(
                activeConversation = conv,
                messages = emptyList(),
                typingUsers = emptyList()
            )
        }
        viewModelScope.launch {
            val res = api.getMessages(conv.id)
            if (res.ok && res.data != null) {
                val (msgs, typing) = res.data
                msgs.maxOfOrNull { it.id }?.let { if (it > lastMsgId) lastMsgId = it }
                _state.update { it.copy(messages = msgs, typingUsers = typing) }
                api.markConversationRead(conv.id)
                refreshConversations()
            } else {
                showSnack(res.error.ifBlank { "Gagal memuat pesan" })
            }
        }
    }

    fun closeConversation() {
        _state.update { it.copy(activeConversation = null, messages = emptyList(), typingUsers = emptyList()) }
        refreshConversations()
    }

    fun startChatWithContact(contact: ContactItem) {
        viewModelScope.launch {
            val res = api.startPrivateChat(contact.id)
            if (res.ok && res.data != null) {
                val cid = res.data
                val convRes = api.getConversations()
                val convList = convRes.data ?: _state.value.conversations
                _state.update { it.copy(conversations = convList, currentTab = MainTab.CHATS) }
                val target = convList.firstOrNull { it.id == cid } ?: ConversationItem(
                    id = cid,
                    type = "private",
                    title = contact.nickname.ifBlank { contact.displayName },
                    peer = PeerInfo(
                        id = contact.id,
                        pin = contact.pin,
                        displayName = contact.displayName,
                        isVerifiedBadge = contact.isVerifiedBadge,
                        badgeLabel = contact.badgeLabel,
                        isPremium = contact.isPremium,
                        effectiveStatus = contact.effectiveStatus,
                        activity = contact.activity
                    )
                )
                openConversation(target)
            } else {
                showSnack(res.error.ifBlank { "Gagal membuka obrolan" })
            }
        }
    }

    fun openGroupChat(group: GroupItem) {
        if (group.conversationId <= 0L) return
        val conv = ConversationItem(
            id = group.conversationId,
            type = "group",
            title = group.name,
            groupId = group.id
        )
        _state.update { it.copy(currentTab = MainTab.CHATS) }
        openConversation(conv)
    }

    fun sendText(text: String) {
        val conv = _state.value.activeConversation ?: return
        val clean = text.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val res = api.sendTextMessage(conv.id, clean)
            if (res.ok) {
                val msg = res.data
                if (msg != null) {
                    if (msg.id > lastMsgId) lastMsgId = msg.id
                    _state.update { st ->
                        if (st.messages.any { it.id == msg.id }) st else st.copy(messages = st.messages + msg)
                    }
                } else {
                    openConversation(conv)
                }
            } else {
                showSnack(res.error.ifBlank { "Gagal mengirim pesan" })
            }
        }
    }

    fun sendSticker(sticker: StickerItem) {
        val conv = _state.value.activeConversation ?: return
        viewModelScope.launch {
            val res = api.sendStickerMessage(conv.id, sticker.code, sticker.label, sticker.assetUrl)
            if (res.ok) {
                val msg = res.data
                if (msg != null) {
                    if (msg.id > lastMsgId) lastMsgId = msg.id
                    _state.update { st ->
                        if (st.messages.any { it.id == msg.id }) st else st.copy(messages = st.messages + msg)
                    }
                } else {
                    openConversation(conv)
                }
            } else {
                showSnack(res.error.ifBlank { "Gagal mengirim stiker" })
            }
        }
    }

    fun uploadChatAttachment(uri: Uri) {
        val conv = _state.value.activeConversation ?: return
        val scope = if (conv.type == "group") "group_chat" else "private_chat"
        viewModelScope.launch {
            showSnack("Mengunggah berkas...")
            val res = api.uploadAndSendFile(conv.id, uri, scope)
            if (res.ok) {
                val msg = res.data
                if (msg != null) {
                    if (msg.id > lastMsgId) lastMsgId = msg.id
                    _state.update { st ->
                        if (st.messages.any { it.id == msg.id }) st else st.copy(messages = st.messages + msg)
                    }
                } else {
                    openConversation(conv)
                }
            } else {
                showSnack(res.error.ifBlank { "Upload gagal" })
            }
        }
    }

    fun sendPing() {
        val conv = _state.value.activeConversation ?: return
        viewModelScope.launch {
            val res = api.sendPing(conv.id)
            if (res.ok) {
                PingAlertHelper.triggerPing(app)
                showSnack("⚡ PING! terkirim!")
                val mRes = api.getMessages(conv.id)
                if (mRes.ok && mRes.data != null) {
                    _state.update { it.copy(messages = mRes.data.first) }
                }
            } else {
                showSnack(res.error.ifBlank { "PING cooldown" })
            }
        }
    }

    fun reactToMessage(msgId: Long, emoji: String) {
        val conv = _state.value.activeConversation ?: return
        viewModelScope.launch {
            api.reactMessage(msgId, emoji)
            val mRes = api.getMessages(conv.id)
            if (mRes.ok && mRes.data != null) _state.update { it.copy(messages = mRes.data.first) }
        }
    }

    fun deleteMessage(msgId: Long, mode: String = "for_everyone") {
        val conv = _state.value.activeConversation ?: return
        viewModelScope.launch {
            val res = api.deleteMessage(msgId, mode)
            if (!res.ok) showSnack(res.error)
            val mRes = api.getMessages(conv.id)
            if (mRes.ok && mRes.data != null) _state.update { it.copy(messages = mRes.data.first) }
        }
    }

    // ==================== CONTACTS ====================

    fun refreshContacts() {
        viewModelScope.launch {
            val cRes = api.getContacts()
            val rRes = api.getContactRequests()
            _state.update {
                it.copy(
                    contacts = cRes.data ?: it.contacts,
                    contactRequests = rRes.data ?: it.contactRequests
                )
            }
        }
    }

    fun lookupContact(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            val res = api.lookupContact(query)
            if (res.ok && res.data != null) {
                _state.update { it.copy(lookupResult = res.data, lookupError = "") }
            } else {
                _state.update { it.copy(lookupResult = null, lookupError = res.error.ifBlank { "Pengguna tidak ditemukan" }) }
            }
        }
    }

    fun sendContactRequest(targetId: Long) {
        viewModelScope.launch {
            val res = api.sendContactRequest(targetId)
            showSnack(if (res.ok) (res.data ?: "Permintaan dikirim!") else res.error)
            _state.update { it.copy(lookupResult = null) }
            refreshContacts()
        }
    }

    fun respondContactRequest(reqId: Long, action: String) {
        viewModelScope.launch {
            api.respondContactRequest(reqId, action)
            refreshContacts()
            refreshConversations()
        }
    }

    // ==================== GROUPS ====================

    fun refreshGroups() {
        viewModelScope.launch {
            val res = api.getGroups()
            if (res.ok && res.data != null) {
                _state.update { it.copy(myGroups = res.data.first, discoverGroups = res.data.second) }
            }
        }
    }

    fun createGroup(name: String, visibility: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val res = api.createGroup(name, visibility)
            showSnack(if (res.ok) "Grup berhasil dibuat!" else res.error)
            refreshGroups()
        }
    }

    fun joinGroup(groupId: Long? = null, token: String? = null) {
        viewModelScope.launch {
            val res = api.joinGroup(groupId, token)
            showSnack(if (res.ok) (res.data ?: "Berhasil bergabung!") else res.error)
            refreshGroups()
        }
    }

    // ==================== UPDATES / LINIMASA ====================

    fun refreshUpdates() {
        viewModelScope.launch {
            val res = api.getUpdates()
            if (res.ok && res.data != null) {
                _state.update { it.copy(updates = res.data) }
            }
        }
    }

    fun publishUpdate(caption: String, visibility: String) {
        if (caption.isBlank()) return
        viewModelScope.launch {
            val res = api.createUpdate(caption, visibility)
            if (res.ok) {
                showSnack("Status berhasil dibagikan!")
                refreshUpdates()
            } else {
                showSnack(res.error)
            }
        }
    }

    fun reactUpdate(postId: Long) {
        viewModelScope.launch {
            api.reactUpdate(postId)
            refreshUpdates()
        }
    }

    fun deleteUpdate(postId: Long) {
        viewModelScope.launch {
            api.deleteUpdate(postId)
            refreshUpdates()
        }
    }

    fun openComments(postId: Long) {
        _state.update { it.copy(commentsPostId = postId, activePostComments = emptyList()) }
        viewModelScope.launch {
            val res = api.getComments(postId)
            if (res.ok && res.data != null) {
                _state.update { it.copy(activePostComments = res.data) }
            }
        }
    }

    fun closeComments() {
        _state.update { it.copy(commentsPostId = null, activePostComments = emptyList()) }
    }

    fun addComment(postId: Long, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val res = api.addComment(postId, text)
            if (res.ok) {
                openComments(postId)
                refreshUpdates()
            } else {
                showSnack(res.error)
            }
        }
    }

    // ==================== DIGITAL SHOP & QRIS PAYMENT ====================

    fun openProfileScreen(tabIndex: Int = 0) {
        _state.update {
            it.copy(
                showProfileScreen = true,
                profileTabIndex = tabIndex.coerceIn(0, 2),
                showActivityScreen = false,
                showShopScreen = false,
                showNotificationsScreen = false
            )
        }
        refreshUserSettings()
    }

    fun selectProfileTab(tabIndex: Int) {
        _state.update { it.copy(profileTabIndex = tabIndex.coerceIn(0, 2)) }
    }

    fun closeProfileScreen() {
        _state.update { it.copy(showProfileScreen = false) }
    }

    fun openActivityScreen() {
        _state.update {
            it.copy(
                showActivityScreen = true,
                showProfileScreen = false,
                showShopScreen = false,
                showNotificationsScreen = false
            )
        }
    }

    fun closeActivityScreen() {
        _state.update { it.copy(showActivityScreen = false) }
    }

    fun refreshUserSettings() {
        viewModelScope.launch {
            val res = api.getSettings()
            if (res.ok && res.data != null) {
                val s = res.data
                val resolved = if (s.theme in listOf("light", "dark", "bbm_classic")) s.theme else _state.value.appTheme
                api.setSavedTheme(resolved)
                _state.update {
                    it.copy(
                        userSettings = s.copy(theme = resolved),
                        appTheme = resolved,
                        darkTheme = resolved == "dark"
                    )
                }
            }
        }
    }

    fun saveUserSettings(settings: UserSettingsData) {
        viewModelScope.launch {
            val cleanTheme = if (settings.theme in listOf("light", "dark", "bbm_classic")) settings.theme else "dark"
            val toSave = settings.copy(theme = cleanTheme)
            val res = api.updateSettings(toSave)
            if (res.ok) {
                api.setSavedTheme(cleanTheme)
                _state.update { cur ->
                    val freshMe = res.data?.copy(canAccessAdmin = cur.me.canAccessAdmin, isOwner = cur.me.isOwner) ?: cur.me.copy(theme = cleanTheme)
                    cur.copy(
                        me = freshMe,
                        userSettings = toSave,
                        appTheme = cleanTheme,
                        darkTheme = cleanTheme == "dark"
                    )
                }
                showSnack("Pengaturan berhasil disimpan!")
            } else {
                showSnack(res.error.ifBlank { "Gagal menyimpan pengaturan" })
            }
        }
    }

    fun rotatePin(password: String) {
        if (password.isBlank()) {
            showSnack("Masukkan kata sandi atau email konfirmasi terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            val res = api.rotatePin(password)
            if (res.ok && !res.data.isNullOrBlank()) {
                val newPin = res.data
                _state.update { it.copy(me = it.me.copy(pin = newPin)) }
                showSnack("PIN baru Anda: $newPin")
            } else {
                showSnack(res.error.ifBlank { "Gagal memutar PIN" })
            }
        }
    }

    fun testPingAlert() {
        PingAlertHelper.triggerPing(app)
        showSnack("⚡ Tes PING! berhasil.")
    }

    fun handleScannedQr(rawText: String) {
        val extracted = QrCodeUtil.extractPinOrQuery(rawText)
        if (extracted.isBlank()) {
            showSnack("QR Code tidak berisi PIN BlueMerry yang valid.")
            return
        }
        _state.update {
            it.copy(
                showProfileScreen = false,
                showActivityScreen = false,
                showShopScreen = false,
                showNotificationsScreen = false,
                currentTab = MainTab.CONTACTS
            )
        }
        showSnack("QR terdeteksi: $extracted — mencari kontak...")
        lookupContact(extracted)
    }

    fun openShopScreen() {
        _state.update { it.copy(showShopScreen = true, showNotificationsScreen = false, showProfileScreen = false, showActivityScreen = false, activeQrisPurchase = null) }
        refreshShop()
    }

    fun closeShopScreen() {
        _state.update { it.copy(showShopScreen = false, activeQrisPurchase = null) }
        viewModelScope.launch {
            val meRes = api.getMe()
            if (meRes.ok && meRes.data != null) {
                _state.update { it.copy(me = meRes.data) }
            }
        }
    }

    fun refreshShop() {
        viewModelScope.launch {
            _state.update { it.copy(shopLoading = true) }
            val res = api.getShopCatalog()
            _state.update { it.copy(shopLoading = false) }
            if (res.ok && res.data != null) {
                val cat = res.data
                _state.update { cur ->
                    val refreshedActive = cur.activeQrisPurchase?.let { act ->
                        cat.purchases.firstOrNull { it.id == act.id } ?: act
                    }
                    cur.copy(
                        shopItems = cat.items,
                        shopPurchases = cat.purchases,
                        qrisConfig = cat.qris,
                        activeQrisPurchase = refreshedActive
                    )
                }
            } else {
                showSnack(res.error.ifBlank { "Gagal memuat Digital Shop" })
            }
        }
    }

    fun buyShopItem(itemId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(shopLoading = true) }
            val res = api.purchaseShopItem(itemId)
            _state.update { it.copy(shopLoading = false) }
            if (!res.ok || res.data == null) {
                showSnack(res.error.ifBlank { "Gagal membuat pesanan" })
                return@launch
            }
            val act = res.data
            if (act.status == "paid") {
                showSnack(act.message.ifBlank { "Item gratis berhasil diklaim!" })
                refreshShop()
                return@launch
            }
            if (act.qris != null) {
                _state.update { it.copy(qrisConfig = act.qris) }
            }
            if (act.purchase != null) {
                _state.update { it.copy(activeQrisPurchase = act.purchase) }
            }
            showSnack(act.message.ifBlank { "Pesanan QRIS dibuat! Silakan scan & unggah bukti." })
            refreshShop()
        }
    }

    fun openQrisPayment(purchase: ShopPurchase) {
        _state.update { it.copy(activeQrisPurchase = purchase) }
    }

    fun closeQrisPayment() {
        _state.update { it.copy(activeQrisPurchase = null) }
    }

    fun submitQrisProof(purchaseId: Long, uri: Uri, payerName: String, payerNote: String) {
        viewModelScope.launch {
            _state.update { it.copy(proofUploading = true) }
            val res = api.submitPaymentProof(purchaseId, uri, payerName, payerNote)
            _state.update { it.copy(proofUploading = false) }
            if (res.ok) {
                showSnack(res.data ?: "Bukti transfer berhasil dikirim ke Admin!")
                _state.update { it.copy(activeQrisPurchase = null) }
                refreshShop()
            } else {
                showSnack(res.error.ifBlank { "Gagal mengirim bukti transfer" })
            }
        }
    }

    fun saveQrisToGallery() {
        val q = _state.value.qrisConfig
        if (q.imageUrl.isBlank()) {
            showSnack("Gambar QRIS belum tersedia.")
            return
        }
        viewModelScope.launch {
            val res = api.saveQrisImageToGallery(q.imageUrl, q.merchantName)
            showSnack(if (res.ok) (res.data ?: "QRIS disimpan ke Galeri!") else res.error)
        }
    }

    // ==================== NOTIFICATIONS ====================

    fun openNotificationsScreen() {
        _state.update { it.copy(showNotificationsScreen = true) }
        refreshNotifications()
    }

    fun closeNotificationsScreen() {
        _state.update { it.copy(showNotificationsScreen = false) }
    }

    fun refreshNotifications() {
        viewModelScope.launch {
            val res = api.getNotifications()
            if (res.ok && res.data != null) {
                val (list, unread) = res.data
                list.maxOfOrNull { it.id }?.let { if (it > lastNotifId) lastNotifId = it }
                _state.update { it.copy(notifications = list, unreadNotifCount = unread) }
            }
        }
    }

    fun markAllNotifsRead() {
        viewModelScope.launch {
            api.markAllNotifsRead()
            refreshNotifications()
        }
    }

    fun clearAllNotifs() {
        viewModelScope.launch {
            val res = api.clearAllNotifs()
            showSnack(if (res.ok) (res.data ?: "Semua notifikasi dibersihkan!") else res.error)
            refreshNotifications()
        }
    }

    fun deleteNotif(id: Long) {
        viewModelScope.launch {
            api.deleteNotif(id)
            refreshNotifications()
        }
    }

    // ==================== PROFILE, CUSTOM PIN & ACTIVITY ====================

    fun updateProfile(displayName: String, personalMessage: String, presenceStatus: String) {
        viewModelScope.launch {
            val res = api.updateProfile(displayName, personalMessage, presenceStatus)
            if (res.ok && res.data != null) {
                _state.update { it.copy(me = res.data.copy(canAccessAdmin = it.me.canAccessAdmin, isOwner = it.me.isOwner)) }
                showSnack("Profil berhasil diperbarui!")
            } else {
                showSnack(res.error.ifBlank { "Gagal menyimpan profil" })
            }
        }
    }

    fun uploadAvatar(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(avatarUploading = true) }
            val res = api.uploadAvatar(uri)
            _state.update { it.copy(avatarUploading = false) }
            if (res.ok && res.data != null) {
                val u = res.data
                _state.update { cur ->
                    val merged = if (u.id > 0L) {
                        u.copy(canAccessAdmin = cur.me.canAccessAdmin, isOwner = cur.me.isOwner)
                    } else {
                        cur.me.copy(avatarUrl = u.avatarUrl, avatarIsAnimated = u.avatarIsAnimated)
                    }
                    cur.copy(me = merged)
                }
                showSnack(res.message.ifBlank { "Foto profil berhasil diperbarui!" })
            } else {
                showSnack(res.error.ifBlank { "Gagal mengunggah foto profil" })
            }
        }
    }

    fun checkCustomPin(pin: String) {
        viewModelScope.launch {
            val res = api.checkCustomPin(pin)
            if (res.ok) {
                _state.update { it.copy(customPinOk = true, customPinFeedback = "✅ PIN ${res.data} tersedia dan siap digunakan!") }
            } else {
                _state.update { it.copy(customPinOk = false, customPinFeedback = "❌ ${res.error}") }
            }
        }
    }

    fun saveCustomPin(pin: String, password: String) {
        viewModelScope.launch {
            val res = api.setCustomPin(pin, password)
            if (res.ok && res.data != null) {
                _state.update {
                    it.copy(
                        me = res.data.copy(canAccessAdmin = it.me.canAccessAdmin, isOwner = it.me.isOwner),
                        customPinFeedback = ""
                    )
                }
                showSnack(res.message.ifBlank { "Custom PIN berhasil disimpan!" })
            } else {
                showSnack(res.error.ifBlank { "Gagal mengubah Custom PIN" })
            }
        }
    }

    fun setActivity(type: String, name: String, detail: String = "") {
        viewModelScope.launch {
            val res = api.updateActivity(type = type, name = name, detail = detail, shareActivity = true)
            if (res.ok && res.data != null) {
                val (freshUser, posted) = res.data
                _state.update { it.copy(me = freshUser.copy(canAccessAdmin = it.me.canAccessAdmin, isOwner = it.me.isOwner)) }
                syncNativeActivityBridge(freshUser)
                showSnack(if (posted) "Aktivitas dipasang & diposting ke Linimasa!" else "Aktivitas realtime diperbarui!")
            } else {
                showSnack(res.error)
            }
        }
    }

    fun clearActivity() {
        viewModelScope.launch {
            val res = api.updateActivity(clear = true)
            if (res.ok && res.data != null) {
                val (freshUser, _) = res.data
                _state.update { it.copy(me = freshUser.copy(canAccessAdmin = it.me.canAccessAdmin, isOwner = it.me.isOwner)) }
                showSnack("Aktivitas dihentikan.")
            }
        }
    }

    fun toggleShareActivity(enabled: Boolean) {
        viewModelScope.launch {
            val res = api.updateActivity(shareActivity = enabled)
            if (res.ok && res.data != null) {
                val (freshUser, _) = res.data
                _state.update { it.copy(me = freshUser.copy(canAccessAdmin = it.me.canAccessAdmin, isOwner = it.me.isOwner)) }
                syncNativeActivityBridge(freshUser)
                showSnack(if (enabled) "Berbagi aktivitas realtime ON" else "Berbagi aktivitas realtime OFF")
            }
        }
    }

    fun toggleAutoPostActivity(enabled: Boolean) {
        viewModelScope.launch {
            val res = api.updateActivity(autoPostActivity = enabled)
            if (res.ok && res.data != null) {
                val (freshUser, _) = res.data
                _state.update { it.copy(me = freshUser.copy(canAccessAdmin = it.me.canAccessAdmin, isOwner = it.me.isOwner)) }
                showSnack(if (enabled) "Auto-post ke Linimasa ON" else "Auto-post ke Linimasa OFF")
            }
        }
    }



    // ==================== REALTIME POLLING ====================

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(5000L)
                val st = _state.value
                if (!st.isLoggedIn) continue
                val activeCid = st.activeConversation?.id ?: 0L
                val res = api.pollRealtime(lastMsgId, lastNotifId, activeCid)
                if (!res.ok || res.data == null) continue
                val pr = res.data

                if (pr.latestNotifId > lastNotifId) lastNotifId = pr.latestNotifId

                // Handle incoming messages
                var needRefreshConvList = false
                if (pr.messages.isNotEmpty()) {
                    needRefreshConvList = true
                    for (m in pr.messages) {
                        if (m.id > lastMsgId) lastMsgId = m.id
                        if (m.senderId != st.me.id && m.msgType == "ping") {
                            PingAlertHelper.triggerPing(app)
                            showSnack("⚡ PING! dari ${m.senderName}")
                        }
                    }
                    if (activeCid > 0L) {
                        val incomingForActive = pr.messages.filter { it.conversationId == activeCid }
                        if (incomingForActive.isNotEmpty()) {
                            _state.update { cur ->
                                val existingIds = cur.messages.map { it.id }.toSet()
                                val toAdd = incomingForActive.filter { it.id !in existingIds }
                                if (toAdd.isEmpty()) cur else cur.copy(messages = cur.messages + toAdd)
                            }
                            api.markConversationRead(activeCid)
                        }
                    }
                }

                // Apply receipt updates, typing, unread notifs, and live peer activities
                _state.update { cur ->
                    val updatedMsgs = if (pr.receiptUpdates.isNotEmpty() && cur.activeConversation != null) {
                        cur.messages.map { m ->
                            val newRec = pr.receiptUpdates[m.id]
                            if (newRec != null && newRec != m.receiptStatus) m.copy(receiptStatus = newRec) else m
                        }
                    } else cur.messages

                    val updatedConvs = if (pr.peerActivities.isNotEmpty()) {
                        cur.conversations.map { c ->
                            val p = c.peer
                            val upd = p?.let { pr.peerActivities[it.id] }
                            if (p != null && upd != null) {
                                c.copy(peer = p.copy(effectiveStatus = upd.status, activity = upd.activity))
                            } else c
                        }
                    } else cur.conversations

                    val updatedActive = cur.activeConversation?.let { ac ->
                        val p = ac.peer
                        val upd = p?.let { pr.peerActivities[it.id] }
                        if (p != null && upd != null) {
                            ac.copy(peer = p.copy(effectiveStatus = upd.status, activity = upd.activity))
                        } else ac
                    }

                    val updatedMe = if (pr.hasMyActivityField) cur.me.copy(activity = pr.myActivity) else cur.me
                    cur.copy(
                        me = updatedMe,
                        messages = updatedMsgs,
                        conversations = updatedConvs,
                        activeConversation = updatedActive,
                        typingUsers = pr.typingUsers,
                        unreadNotifCount = pr.unreadNotifications,
                        peerActivities = if (pr.peerActivities.isNotEmpty()) pr.peerActivities else cur.peerActivities
                    )
                }

                if (needRefreshConvList && activeCid == 0L && _state.value.currentTab == MainTab.CHATS) {
                    refreshConversations()
                }
            }
        }
    }
}
