package id.my.bluemerry.nativeapp.data.network

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import id.my.bluemerry.nativeapp.BuildConfig
import id.my.bluemerry.nativeapp.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class BlueMerryApiClient(private val context: Context) {

    private val prefs = context.getSharedPreferences("bm_native_prefs", Context.MODE_PRIVATE)
    val cookieJar = PersistentCookieJar(context)

    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var csrfToken: String = ""

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val csrfRegexMeta = Regex("""name="csrf-token"\s+content="([^"]+)"""")
    private val csrfRegexInput = Regex("""id="csrf"[^>]*value="([^"]+)"""")

    fun getBaseUrl(): String {
        val saved = prefs.getString("server_url", null)?.trim()?.trimEnd('/')
        return if (!saved.isNullOrBlank()) saved else BuildConfig.BLUEMERRY_URL.trim().trimEnd('/')
    }

    fun setBaseUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        if (clean.startsWith("http://") || clean.startsWith("https://")) {
            prefs.edit().putString("server_url", clean).apply()
            csrfToken = ""
        }
    }

    fun getUpdateCheckUrl(): String {
        val saved = prefs.getString("update_check_url", null)?.trim()
        if (!saved.isNullOrBlank()) return saved
        return BuildConfig.UPDATE_CHECK_URL.trim()
    }

    fun setUpdateCheckUrl(url: String) {
        val clean = url.trim()
        prefs.edit().putString("update_check_url", clean).apply()
    }

    fun isAutoUpdateEnabled(): Boolean {
        return prefs.getBoolean("auto_update_enabled", true)
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("auto_update_enabled", enabled).apply()
    }

    fun getGoogleWebClientId(): String {
        val saved = prefs.getString("google_web_client_id", null)?.trim()
        if (!saved.isNullOrBlank()) return saved
        return BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
    }

    fun setGoogleWebClientId(clientId: String) {
        prefs.edit().putString("google_web_client_id", clientId.trim()).apply()
    }

    fun hasLocalThemePreference(): Boolean {
        return prefs.contains("app_theme")
    }

    fun getSavedTheme(): String {
        return prefs.getString("app_theme", "dark")?.trim().orEmpty().ifBlank { "dark" }
    }

    fun setSavedTheme(theme: String) {
        val clean = if (theme in listOf("light", "dark", "bbm_classic", "bbm_classic_dark")) theme else "dark"
        prefs.edit().putString("app_theme", clean).commit()
    }

    fun saveCachedSession(user: UserProfile) {
        if (user.id <= 0L) return
        val obj = JSONObject().apply {
            put("id", user.id)
            put("pin", user.pin)
            put("username", user.username)
            put("email", user.email)
            put("display_name", user.displayName)
            put("personal_message", user.personalMessage)
            put("presence_status", user.presenceStatus)
            put("avatar_url", user.avatarUrl ?: "")
            put("avatar_is_animated", user.avatarIsAnimated)
            put("is_verified_badge", user.isVerifiedBadge)
            put("badge_label", user.badgeLabel)
            put("is_premium", user.isPremium)
            put("premium_until", user.premiumUntil ?: "")
            put("share_activity", user.shareActivity)
            put("auto_post_activity", user.autoPostActivity)
            put("theme", user.theme)
            put("auth_provider", user.authProvider)
            put("can_access_admin", user.canAccessAdmin)
            put("is_owner", user.isOwner)
        }
        prefs.edit().putString("cached_user_session", obj.toString()).commit()
    }

    fun loadCachedSession(): UserProfile? {
        val raw = prefs.getString("cached_user_session", null) ?: return null
        return try {
            val u = JSONObject(raw)
            val id = u.optLong("id", 0L)
            if (id <= 0L) return null
            UserProfile(
                id = id,
                pin = u.optString("pin"),
                username = u.optString("username"),
                email = u.optString("email"),
                displayName = u.optString("display_name", "Pengguna"),
                personalMessage = u.optString("personal_message"),
                presenceStatus = u.optString("presence_status", "available"),
                avatarUrl = u.optString("avatar_url").takeIf { it.isNotBlank() },
                avatarIsAnimated = u.optBoolean("avatar_is_animated", false),
                isVerifiedBadge = u.optBoolean("is_verified_badge", false),
                badgeLabel = u.optString("badge_label"),
                isPremium = u.optBoolean("is_premium", false),
                premiumUntil = u.optString("premium_until").takeIf { it.isNotBlank() },
                shareActivity = u.optBoolean("share_activity", true),
                autoPostActivity = u.optBoolean("auto_post_activity", true),
                theme = u.optString("theme", getSavedTheme()),
                authProvider = u.optString("auth_provider", "local"),
                canAccessAdmin = u.optBoolean("can_access_admin", false),
                isOwner = u.optBoolean("is_owner", false)
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun clearCachedSession() {
        prefs.edit().remove("cached_user_session").commit()
    }

    suspend fun checkAppUpdate(customUrl: String = getUpdateCheckUrl()): ApiResult<AppUpdateInfo> =
        withContext(Dispatchers.IO) {
            val targetUrl = customUrl.trim()
            if (targetUrl.isBlank()) {
                return@withContext ApiResult(false, error = "URL Cek Update belum diatur.")
            }
            try {
                val req = Request.Builder()
                    .url(targetUrl)
                    .get()
                    .header("Accept", "application/json")
                    .header("User-Agent", "BlueMerryAndroidNative/${BuildConfig.VERSION_NAME}")
                    .build()
                okHttp.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext ApiResult(false, error = "Server update merespons HTTP ${resp.code}")
                    }
                    val j = JSONObject(resp.body?.string().orEmpty())
                    if (!j.optBoolean("ok", false)) {
                        return@withContext ApiResult(false, error = j.optString("error", "Respons update tidak valid"))
                    }
                    val dlUrl = j.optString("download_url").ifBlank { j.optString("direct_url") }
                    val clArr = j.optJSONArray("changelog")
                    val notes = mutableListOf<String>()
                    if (clArr != null) {
                        for (i in 0 until clArr.length()) {
                            val line = clArr.optString(i).trim()
                            if (line.isNotBlank()) notes.add(line)
                        }
                    }
                    ApiResult(
                        true,
                        AppUpdateInfo(
                            versionCode = j.optInt("version_code", 0),
                            versionName = j.optString("version_name", ""),
                            downloadUrl = dlUrl,
                            sizeLabel = j.optString("size_label", ""),
                            publishedAt = j.optString("published_at", ""),
                            changelog = notes,
                            forceUpdate = j.optBoolean("force_update", false)
                        )
                    )
                }
            } catch (e: Throwable) {
                ApiResult(false, error = "Gagal cek update: ${e.message ?: "Periksa koneksi internet"}")
            }
        }

    fun resolveUrl(pathOrUrl: String?): String? {
        if (pathOrUrl.isNullOrBlank()) return null
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) return pathOrUrl
        return getBaseUrl() + "/" + pathOrUrl.trimStart('/')
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    suspend fun refreshCsrfToken(preferAppPage: Boolean = false): String = withContext(Dispatchers.IO) {
        val paths = if (preferAppPage) listOf("/app", "/login") else listOf("/login", "/app")
        for (path in paths) {
            try {
                val req = Request.Builder()
                    .url(getBaseUrl() + path)
                    .get()
                    .header("User-Agent", "BlueMerryAndroidNative/${BuildConfig.VERSION_NAME}")
                    .build()
                okHttp.newCall(req).execute().use { resp ->
                    val html = resp.body?.string().orEmpty()
                    val m1 = csrfRegexMeta.find(html)?.groupValues?.getOrNull(1)
                    val m2 = csrfRegexInput.find(html)?.groupValues?.getOrNull(1)
                    val found = m1 ?: m2
                    if (!found.isNullOrBlank()) {
                        csrfToken = found
                        return@withContext found
                    }
                }
            } catch (_: Throwable) {
            }
        }
        csrfToken
    }

    private suspend fun requestJson(
        method: String,
        path: String,
        body: JSONObject? = null,
        retryCsrf: Boolean = true
    ): Pair<Int, JSONObject> = withContext(Dispatchers.IO) {
        if (method != "GET" && csrfToken.isBlank()) {
            refreshCsrfToken(preferAppPage = path != "/api/auth/login" && path != "/api/auth/register")
        }

        val url = getBaseUrl() + path
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "BlueMerryAndroidNative/${BuildConfig.VERSION_NAME}")

        if (method != "GET") {
            builder.header("X-CSRF-Token", csrfToken)
            val reqBody = (body?.toString() ?: "{}").toRequestBody(jsonMedia)
            when (method) {
                "POST" -> builder.post(reqBody)
                "DELETE" -> builder.delete(reqBody)
                else -> builder.method(method, reqBody)
            }
        } else {
            builder.get()
        }

        try {
            okHttp.newCall(builder.build()).execute().use { resp ->
                val code = resp.code
                val raw = resp.body?.string().orEmpty()
                if (code == 419 && retryCsrf && method != "GET") {
                    refreshCsrfToken(preferAppPage = path != "/api/auth/login" && path != "/api/auth/register")
                    return@withContext requestJson(method, path, body, retryCsrf = false)
                }
                val json = try {
                    JSONObject(raw)
                } catch (_: Throwable) {
                    JSONObject().apply {
                        put("ok", code in 200..299)
                        if (code !in 200..299) {
                            put("error", "Respons server tidak valid (HTTP $code)")
                        }
                    }
                }
                Pair(code, json)
            }
        } catch (e: Throwable) {
            Pair(0, JSONObject().apply {
                put("ok", false)
                put("error", "Koneksi ke server gagal: ${e.message ?: "Periksa internet / URL server"}")
            })
        }
    }

    // ==================== AUTH ====================

    suspend fun getCaptcha(): ApiResult<CaptchaChallenge> {
        val (_, j) = requestJson("GET", "/api/auth/captcha")
        return if (j.optBoolean("ok")) {
            ApiResult(
                true,
                CaptchaChallenge(
                    mode = j.optString("mode", "image"),
                    question = j.optString("question", ""),
                    imageData = j.optString("image_data", ""),
                    imageUrl = resolveUrl(j.optString("image_url").takeIf { it.isNotBlank() && it != "null" }).orEmpty()
                )
            )
        } else {
            ApiResult(false, error = j.optString("error", "Gagal memuat captcha"))
        }
    }

    suspend fun loginWithGoogle(idToken: String): ApiResult<UserProfile> {
        val payload = JSONObject().apply {
            put("id_token", idToken.trim())
        }
        val (_, j) = requestJson("POST", "/api/auth/google", payload)
        return if (j.optBoolean("ok")) {
            refreshCsrfToken(preferAppPage = true)
            val userObj = j.optJSONObject("user")
            val user = parseUser(userObj, j.optBoolean("can_access_admin", false))
            ApiResult(true, user, message = j.optString("message", "Berhasil masuk dengan Google!"))
        } else {
            ApiResult(false, error = j.optString("error", "Autentikasi Google gagal"))
        }
    }

    suspend fun login(identifier: String, password: String): ApiResult<UserProfile> {
        refreshCsrfToken(preferAppPage = false)
        val payload = JSONObject().apply {
            put("identifier", identifier.trim())
            put("password", password)
            put("remember", true)
        }
        val (_, j) = requestJson("POST", "/api/auth/login", payload)
        return if (j.optBoolean("ok")) {
            refreshCsrfToken(preferAppPage = true)
            val userObj = j.optJSONObject("user")
            val user = parseUser(userObj, j.optBoolean("can_access_admin", false))
            ApiResult(true, user)
        } else {
            ApiResult(false, error = j.optString("error", "Login gagal"))
        }
    }

    suspend fun register(
        displayName: String,
        email: String,
        username: String,
        password: String,
        captchaAnswer: String
    ): ApiResult<String> {
        refreshCsrfToken(preferAppPage = false)
        val payload = JSONObject().apply {
            put("display_name", displayName.trim())
            put("email", email.trim())
            put("username", username.trim())
            put("password", password)
            put("captcha_answer", captchaAnswer.trim())
        }
        val (_, j) = requestJson("POST", "/api/auth/register", payload)
        return if (j.optBoolean("ok")) {
            refreshCsrfToken(preferAppPage = true)
            ApiResult(true, j.optString("message", "Akun berhasil dibuat!"))
        } else {
            ApiResult(false, error = j.optString("error", "Registrasi gagal"))
        }
    }

    suspend fun getMe(): ApiResult<UserProfile> {
        val (code, j) = requestJson("GET", "/api/auth/me")
        if (code == 401 || !j.optBoolean("ok")) {
            return ApiResult(false, error = j.optString("error", "Sesi berakhir"), httpCode = code)
        }
        if (csrfToken.isBlank()) {
            refreshCsrfToken(preferAppPage = true)
        }
        val roles = j.optJSONArray("roles")
        var isOwner = false
        if (roles != null) {
            for (i in 0 until roles.length()) {
                if (roles.optJSONObject(i)?.optString("slug") == "owner") isOwner = true
            }
        }
        val androidAppObj = j.optJSONObject("android_app")
        val webUpdUrl = androidAppObj?.optString("update_check_url")?.trim().orEmpty()
        if (webUpdUrl.startsWith("https://") && prefs.getString("update_check_url", null).isNullOrBlank()) {
            prefs.edit().putString("update_check_url", webUpdUrl).apply()
        }
        val user = parseUser(j.optJSONObject("user"), j.optBoolean("can_access_admin", false), isOwner)
        return ApiResult(true, user)
    }

    suspend fun logout(): ApiResult<Unit> {
        requestJson("POST", "/api/auth/logout", JSONObject())
        cookieJar.clearAll()
        clearCachedSession()
        csrfToken = ""
        return ApiResult(true, Unit)
    }

    // ==================== CHATS & MESSAGES ====================

    suspend fun getConversations(): ApiResult<List<ConversationItem>> {
        val (_, j) = requestJson("GET", "/api/chats")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error", "Gagal memuat chat"))
        val arr = j.optJSONArray("conversations") ?: JSONArray()
        val list = mutableListOf<ConversationItem>()
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val peerObj = c.optJSONObject("peer")
            val peer = peerObj?.let { p ->
                PeerInfo(
                    id = p.optLong("id"),
                    pin = p.optString("pin"),
                    displayName = p.optString("display_name"),
                    personalMessage = p.optString("personal_message"),
                    avatarUrl = resolveUrl(p.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" }),
                    avatarIsAnimated = p.optBoolean("avatar_is_animated", false),
                    isVerifiedBadge = p.optBoolean("is_verified_badge"),
                    badgeLabel = p.optString("badge_label").takeIf { it != "null" }.orEmpty(),
                    isPremium = p.optBoolean("is_premium"),
                    effectiveStatus = p.optString("effective_status", "offline"),
                    activity = parseActivity(p.optJSONObject("activity"))
                )
            }
            val lm = c.optJSONObject("last_message")
            val grp = c.optJSONObject("group")
            list.add(
                ConversationItem(
                    id = c.optLong("id"),
                    type = c.optString("type", "private"),
                    title = c.optString("title", "Percakapan"),
                    unreadCount = c.optInt("unread_count", 0),
                    lastMessageId = lm?.optLong("id", 0L) ?: 0L,
                    lastMessagePreview = lm?.optString("preview").orEmpty(),
                    lastMessageAt = c.optString("last_message_at").takeIf { it != "null" }.orEmpty(),
                    peer = peer,
                    groupId = grp?.optLong("id") ?: 0L
                )
            )
        }
        return ApiResult(true, list)
    }

    suspend fun startPrivateChat(peerUserId: Long): ApiResult<Long> {
        val (_, j) = requestJson("POST", "/api/chats/private", JSONObject().put("peer_user_id", peerUserId))
        return if (j.optBoolean("ok")) {
            ApiResult(true, j.optLong("conversation_id"))
        } else {
            ApiResult(false, error = j.optString("error", "Gagal membuka percakapan"))
        }
    }

    suspend fun getMessages(convId: Long, limit: Int = 50): ApiResult<Pair<List<ChatMessage>, List<String>>> {
        val (_, j) = requestJson("GET", "/api/chats/$convId/messages?limit=$limit")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error", "Gagal memuat pesan"))
        val msgs = parseMessagesArray(j.optJSONArray("messages"))
        val typing = mutableListOf<String>()
        val tArr = j.optJSONArray("typing_users")
        if (tArr != null) {
            for (i in 0 until tArr.length()) typing.add(tArr.optString(i))
        }
        return ApiResult(true, Pair(msgs, typing))
    }

    suspend fun sendTextMessage(convId: Long, body: String): ApiResult<ChatMessage?> {
        val payload = JSONObject().apply {
            put("msg_type", "text")
            put("body", body)
        }
        val (_, j) = requestJson("POST", "/api/chats/$convId/messages", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, j.optJSONObject("message")?.let { parseMessage(it) })
        } else {
            ApiResult(false, error = j.optString("error", "Gagal mengirim pesan"))
        }
    }

    suspend fun sendStickerMessage(convId: Long, code: String, label: String, assetUrl: String): ApiResult<ChatMessage?> {
        val meta = JSONObject().apply {
            put("code", code)
            put("asset_url", assetUrl)
        }
        val payload = JSONObject().apply {
            put("msg_type", "sticker")
            put("body", label)
            put("metadata", meta)
        }
        val (_, j) = requestJson("POST", "/api/chats/$convId/messages", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, j.optJSONObject("message")?.let { parseMessage(it) })
        } else {
            ApiResult(false, error = j.optString("error", "Gagal mengirim stiker"))
        }
    }

    suspend fun uploadAndSendFile(convId: Long, uri: Uri, scope: String = "private_chat"): ApiResult<ChatMessage?> =
        withContext(Dispatchers.IO) {
            if (csrfToken.isBlank()) refreshCsrfToken(preferAppPage = true)
            try {
                val cr = context.contentResolver
                val mime = cr.getType(uri) ?: "application/octet-stream"
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext ApiResult(false, error = "Gagal membaca berkas dari perangkat.")
                val ext = when {
                    mime.contains("png") -> "png"
                    mime.contains("webp") -> "webp"
                    mime.contains("gif") -> "gif"
                    mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                    mime.contains("mp4") -> "mp4"
                    mime.contains("pdf") -> "pdf"
                    else -> "bin"
                }
                val fileName = "upload_${System.currentTimeMillis()}.$ext"
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("scope", scope)
                    .addFormDataPart("file", fileName, bytes.toRequestBody(mime.toMediaTypeOrNull()))
                    .build()

                val req = Request.Builder()
                    .url(getBaseUrl() + "/api/files/upload")
                    .header("X-CSRF-Token", csrfToken)
                    .header("Accept", "application/json")
                    .post(multipart)
                    .build()

                val upJson = okHttp.newCall(req).execute().use { resp ->
                    JSONObject(resp.body?.string().orEmpty())
                }
                if (!upJson.optBoolean("ok")) {
                    return@withContext ApiResult(false, error = upJson.optString("error", "Upload gagal"))
                }
                val uploadId = upJson.optLong("upload_id")
                val msgType = when {
                    mime.startsWith("image/") -> "image"
                    mime.startsWith("video/") -> "video"
                    mime.startsWith("audio/") -> "voice"
                    else -> "file"
                }
                val sendPayload = JSONObject().apply {
                    put("msg_type", msgType)
                    put("body", fileName)
                    put("upload_id", uploadId)
                }
                val (_, sj) = requestJson("POST", "/api/chats/$convId/messages", sendPayload)
                if (sj.optBoolean("ok")) {
                    ApiResult(true, sj.optJSONObject("message")?.let { parseMessage(it) })
                } else {
                    ApiResult(false, error = sj.optString("error", "Gagal mengirim lampiran"))
                }
            } catch (e: Throwable) {
                ApiResult(false, error = "Upload gagal: ${e.message}")
            }
        }

    suspend fun uploadAndSendVoiceNote(
        convId: Long,
        audioFile: File,
        durationSec: Int,
        scope: String = "private_chat",
        retryCsrf: Boolean = true
    ): ApiResult<ChatMessage?> = withContext(Dispatchers.IO) {
        if (csrfToken.isBlank()) refreshCsrfToken(preferAppPage = true)
        try {
            if (!audioFile.exists() || audioFile.length() <= 0L) {
                return@withContext ApiResult(false, error = "Rekaman suara kosong.")
            }
            val bytes = audioFile.readBytes()
            val fileName = "vn_${System.currentTimeMillis()}.m4a"
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("scope", scope)
                .addFormDataPart("file", fileName, bytes.toRequestBody("audio/mp4".toMediaTypeOrNull()))
                .build()

            val req = Request.Builder()
                .url(getBaseUrl() + "/api/files/upload")
                .header("X-CSRF-Token", csrfToken)
                .header("Accept", "application/json")
                .header("User-Agent", "BlueMerryAndroidNative/${BuildConfig.VERSION_NAME}")
                .post(multipart)
                .build()

            val (code, upJson) = okHttp.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val j = try { JSONObject(raw) } catch (_: Throwable) { JSONObject() }
                Pair(resp.code, j)
            }
            if (code == 419 && retryCsrf) {
                refreshCsrfToken(preferAppPage = true)
                return@withContext uploadAndSendVoiceNote(convId, audioFile, durationSec, scope, retryCsrf = false)
            }
            if (!upJson.optBoolean("ok")) {
                return@withContext ApiResult(false, error = upJson.optString("error", "Gagal mengunggah voice note (HTTP $code)"))
            }
            val uploadId = upJson.optLong("upload_id")
            val sendPayload = JSONObject().apply {
                put("msg_type", "voice")
                put("body", "Pesan Suara")
                put("upload_id", uploadId)
                put("duration_sec", durationSec.coerceAtLeast(1))
            }
            val (_, sj) = requestJson("POST", "/api/chats/$convId/messages", sendPayload)
            if (sj.optBoolean("ok")) {
                ApiResult(true, sj.optJSONObject("message")?.let { parseMessage(it) })
            } else {
                ApiResult(false, error = sj.optString("error", "Gagal mengirim voice note"))
            }
        } catch (e: Throwable) {
            ApiResult(false, error = "Gagal mengirim voice note: ${e.message}")
        }
    }

    suspend fun downloadVoiceNoteToCache(downloadUrl: String, uploadId: Long): File? = withContext(Dispatchers.IO) {
        try {
            val fullUrl = resolveUrl(downloadUrl) ?: return@withContext null
            val cacheDir = File(context.cacheDir, "vn_cache")
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val target = File(cacheDir, "vn_${uploadId}.m4a")
            if (target.exists() && target.length() > 128L) {
                return@withContext target
            }
            val req = Request.Builder()
                .url(fullUrl)
                .get()
                .header("User-Agent", "BlueMerryAndroidNative/${BuildConfig.VERSION_NAME}")
                .build()
            okHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bytes = resp.body?.bytes() ?: return@withContext null
                if (bytes.isEmpty()) return@withContext null
                FileOutputStream(target).use { it.write(bytes) }
                target
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun markConversationRead(convId: Long): ApiResult<Int?> {
        val (_, j) = requestJson("POST", "/api/chats/$convId/read", JSONObject())
        val unreadNotifs = if (j.has("unread_notifications")) j.optInt("unread_notifications", 0) else null
        return ApiResult(j.optBoolean("ok"), unreadNotifs, j.optString("error"))
    }

    suspend fun sendPing(convId: Long): ApiResult<String> {
        val (_, j) = requestJson("POST", "/api/chats/$convId/ping", JSONObject())
        return if (j.optBoolean("ok")) {
            ApiResult(true, "⚡ PING! terkirim!")
        } else {
            ApiResult(false, error = j.optString("error", "PING cooldown, coba sebentar lagi"))
        }
    }

    suspend fun reactMessage(msgId: Long, emoji: String): ApiResult<Unit> {
        val (_, j) = requestJson("POST", "/api/messages/$msgId/react", JSONObject().put("emoji", emoji))
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    suspend fun deleteMessage(msgId: Long, mode: String = "for_everyone"): ApiResult<Unit> {
        val (_, j) = requestJson("POST", "/api/messages/$msgId/delete", JSONObject().put("mode", mode))
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    // ==================== STICKERS ====================

    suspend fun getStickerPacks(): ApiResult<List<StickerPack>> {
        val (_, j) = requestJson("GET", "/api/stickers")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error"))
        val arr = j.optJSONArray("packs") ?: JSONArray()
        val packs = mutableListOf<StickerPack>()
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val sArr = p.optJSONArray("stickers") ?: JSONArray()
            val items = mutableListOf<StickerItem>()
            for (k in 0 until sArr.length()) {
                val s = sArr.optJSONObject(k) ?: continue
                items.add(
                    StickerItem(
                        id = s.optLong("id"),
                        code = s.optString("code"),
                        label = s.optString("label"),
                        assetUrl = s.optString("asset_url")
                    )
                )
            }
            packs.add(StickerPack(p.optLong("id"), p.optString("slug"), p.optString("name"), items))
        }
        return ApiResult(true, packs)
    }

    // ==================== DIGITAL SHOP & QRIS PAYMENT ====================

    suspend fun getShopCatalog(): ApiResult<ShopCatalogData> {
        val (_, j) = requestJson("GET", "/api/shop")
        if (!j.optBoolean("ok")) {
            return ApiResult(false, error = j.optString("error", "Gagal memuat Digital Shop"))
        }
        val qris = parseQrisConfig(j.optJSONObject("qris"))
        val pArr = j.optJSONArray("purchases") ?: JSONArray()
        val purchases = mutableListOf<ShopPurchase>()
        for (i in 0 until pArr.length()) {
            pArr.optJSONObject(i)?.let { purchases.add(parseShopPurchase(it)) }
        }

        val iArr = j.optJSONArray("items") ?: JSONArray()
        val items = mutableListOf<ShopItem>()
        for (i in 0 until iArr.length()) {
            val it = iArr.optJSONObject(i) ?: continue
            val pendObj = it.optJSONObject("pending_purchase")
            items.add(
                ShopItem(
                    id = it.optLong("id"),
                    slug = it.optString("slug"),
                    itemType = it.optString("item_type", "badge"),
                    name = it.optString("name"),
                    description = it.optString("description"),
                    previewUrl = resolveUrl(it.optString("preview_url").takeIf { s -> s.isNotBlank() && s != "null" }),
                    isFree = it.optInt("is_free", 0) == 1 || it.optBoolean("is_free") || it.optDouble("price_amount", 0.0) <= 0.0,
                    priceAmount = it.optDouble("price_amount", 0.0),
                    currency = it.optString("currency", "IDR"),
                    owned = it.optBoolean("owned"),
                    pendingPurchase = pendObj?.let { p -> parseShopPurchase(p) }
                )
            )
        }
        return ApiResult(
            true,
            ShopCatalogData(
                items = items,
                purchases = purchases,
                qris = qris,
                currency = j.optString("currency", "IDR")
            )
        )
    }

    suspend fun purchaseShopItem(itemId: Long): ApiResult<PurchaseActionData> {
        val (_, j) = requestJson("POST", "/api/shop/$itemId/purchase", JSONObject())
        if (!j.optBoolean("ok")) {
            return ApiResult(false, error = j.optString("error", "Gagal membuat pesanan"))
        }
        val pObj = j.optJSONObject("purchase")
        val qObj = j.optJSONObject("qris")
        return ApiResult(
            true,
            PurchaseActionData(
                status = j.optString("status", "pending"),
                reused = j.optBoolean("reused", false),
                purchase = pObj?.let { parseShopPurchase(it) },
                qris = qObj?.let { parseQrisConfig(it) },
                message = j.optString("message", "Pesanan berhasil diproses.")
            )
        )
    }

    suspend fun submitPaymentProof(
        purchaseId: Long,
        uri: Uri,
        payerName: String,
        payerNote: String,
        retryCsrf: Boolean = true
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        if (csrfToken.isBlank()) refreshCsrfToken(preferAppPage = true)
        try {
            val cr = context.contentResolver
            val mime = (cr.getType(uri) ?: "image/jpeg").lowercase()
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext ApiResult(false, error = "Gagal membaca foto bukti transfer dari perangkat.")
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                mime.contains("gif") -> "gif"
                else -> "jpg"
            }
            val safeMime = when (ext) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                else -> "image/jpeg"
            }
            val fileName = "bukti_qris_${purchaseId}_${System.currentTimeMillis()}.$ext"
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("payer_name", payerName.trim())
                .addFormDataPart("payer_note", payerNote.trim())
                .addFormDataPart("proof", fileName, bytes.toRequestBody(safeMime.toMediaTypeOrNull()))
                .build()

            val req = Request.Builder()
                .url(getBaseUrl() + "/api/shop/purchases/$purchaseId/proof")
                .header("X-CSRF-Token", csrfToken)
                .header("Accept", "application/json")
                .header("User-Agent", "BlueMerryAndroidNative/${BuildConfig.VERSION_NAME}")
                .post(multipart)
                .build()

            okHttp.newCall(req).execute().use { resp ->
                if (resp.code == 419 && retryCsrf) {
                    refreshCsrfToken(preferAppPage = true)
                    return@withContext submitPaymentProof(purchaseId, uri, payerName, payerNote, retryCsrf = false)
                }
                val raw = resp.body?.string().orEmpty()
                val j = try { JSONObject(raw) } catch (_: Throwable) { JSONObject() }
                if (j.optBoolean("ok")) {
                    ApiResult(true, j.optString("message", "Bukti transfer berhasil dikirim ke Admin!"))
                } else {
                    ApiResult(false, error = j.optString("error", "Gagal mengunggah bukti transfer (HTTP ${resp.code})"))
                }
            }
        } catch (e: Throwable) {
            ApiResult(false, error = "Gagal mengunggah bukti transfer: ${e.message}")
        }
    }

    suspend fun saveQrisImageToGallery(imageUrl: String, merchantName: String): ApiResult<String> =
        withContext(Dispatchers.IO) {
            try {
                val fullUrl = resolveUrl(imageUrl) ?: return@withContext ApiResult(false, error = "URL QRIS tidak valid.")
                val req = Request.Builder().url(fullUrl).get().build()
                val bytes = okHttp.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext ApiResult(false, error = "Gagal mengunduh gambar QRIS (HTTP ${resp.code}).")
                    }
                    resp.body?.bytes()
                } ?: return@withContext ApiResult(false, error = "Gambar QRIS kosong.")

                val safeMerchant = merchantName.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "BlueMerry" }
                val fileName = "QRIS_${safeMerchant}_${System.currentTimeMillis()}.jpg"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BlueMerry")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext ApiResult(false, error = "Gagal membuat berkas di Galeri.")
                    resolver.openOutputStream(uri)?.use { it.write(bytes) }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "BlueMerry")
                    if (!dir.exists()) dir.mkdirs()
                    FileOutputStream(File(dir, fileName)).use { it.write(bytes) }
                }

                ApiResult(true, "QRIS tersimpan di Galeri (Pictures/BlueMerry)! Silakan scan dari DANA/GoPay/OVO/M-Banking.")
            } catch (e: Throwable) {
                ApiResult(false, error = "Gagal menyimpan QRIS: ${e.message}")
            }
        }

    // ==================== CONTACTS ====================

    suspend fun getContacts(): ApiResult<List<ContactItem>> {
        val (_, j) = requestJson("GET", "/api/contacts")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error"))
        val arr = j.optJSONArray("contacts") ?: JSONArray()
        val list = mutableListOf<ContactItem>()
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            list.add(
                ContactItem(
                    id = c.optLong("id"),
                    pin = c.optString("pin"),
                    displayName = c.optString("display_name"),
                    nickname = c.optString("nickname").takeIf { it != "null" }.orEmpty(),
                    personalMessage = c.optString("personal_message").takeIf { it != "null" }.orEmpty(),
                    category = c.optString("category", "Umum"),
                    isFavorite = c.optBoolean("is_favorite"),
                    isVerifiedBadge = c.optBoolean("is_verified_badge"),
                    badgeLabel = c.optString("badge_label").takeIf { it != "null" }.orEmpty(),
                    isPremium = c.optBoolean("is_premium"),
                    avatarUrl = resolveUrl(c.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" }),
                    avatarIsAnimated = c.optBoolean("avatar_is_animated", false),
                    effectiveStatus = c.optString("effective_status", "offline"),
                    activity = parseActivity(c.optJSONObject("activity"))
                )
            )
        }
        return ApiResult(true, list)
    }

    suspend fun getContactRequests(): ApiResult<List<ContactRequestItem>> {
        val (_, j) = requestJson("GET", "/api/contacts/requests")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error"))
        val arr = j.optJSONArray("incoming") ?: JSONArray()
        val list = mutableListOf<ContactRequestItem>()
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            list.add(
                ContactRequestItem(
                    id = r.optLong("id"),
                    peerId = r.optLong("peer_id"),
                    pin = r.optString("pin"),
                    displayName = r.optString("display_name"),
                    isVerifiedBadge = r.optInt("is_verified_badge", 0) == 1 || r.optBoolean("is_verified_badge"),
                    badgeLabel = r.optString("badge_label").takeIf { it != "null" }.orEmpty()
                )
            )
        }
        return ApiResult(true, list)
    }

    suspend fun lookupContact(q: String): ApiResult<PeerInfo> {
        val (_, j) = requestJson("GET", "/api/contacts/lookup?q=${enc(q.trim())}")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error", "Pengguna tidak ditemukan"))
        val u = j.optJSONObject("user") ?: return ApiResult(false, error = "Pengguna tidak ditemukan")
        return ApiResult(
            true,
            PeerInfo(
                id = u.optLong("id"),
                pin = u.optString("pin"),
                displayName = u.optString("display_name"),
                personalMessage = u.optString("personal_message").takeIf { it != "null" }.orEmpty(),
                isVerifiedBadge = u.optBoolean("is_verified_badge"),
                badgeLabel = u.optString("badge_label").takeIf { it != "null" }.orEmpty(),
                isPremium = u.optBoolean("is_premium")
            )
        )
    }

    suspend fun sendContactRequest(targetUserId: Long): ApiResult<String> {
        val (_, j) = requestJson("POST", "/api/contacts/requests", JSONObject().put("target_user_id", targetUserId))
        return if (j.optBoolean("ok")) {
            ApiResult(true, j.optString("message", "Permintaan kontak dikirim!"))
        } else {
            ApiResult(false, error = j.optString("error", "Gagal mengirim permintaan"))
        }
    }

    suspend fun respondContactRequest(reqId: Long, action: String): ApiResult<Unit> {
        val (_, j) = requestJson("POST", "/api/contacts/requests/$reqId", JSONObject().put("action", action))
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    // ==================== GROUPS ====================

    suspend fun getGroups(): ApiResult<Pair<List<GroupItem>, List<GroupItem>>> {
        val (_, j) = requestJson("GET", "/api/groups")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error"))
        fun parseArr(arr: JSONArray?): List<GroupItem> {
            val out = mutableListOf<GroupItem>()
            if (arr == null) return out
            for (i in 0 until arr.length()) {
                val g = arr.optJSONObject(i) ?: continue
                out.add(
                    GroupItem(
                        id = g.optLong("id"),
                        name = g.optString("name"),
                        visibility = g.optString("visibility", "private"),
                        memberCount = g.optInt("member_count", 0),
                        myRole = g.optString("my_role"),
                        conversationId = g.optLong("conversation_id", 0L)
                    )
                )
            }
            return out
        }
        return ApiResult(true, Pair(parseArr(j.optJSONArray("my_groups")), parseArr(j.optJSONArray("discover"))))
    }

    suspend fun createGroup(name: String, visibility: String): ApiResult<Unit> {
        val payload = JSONObject().put("name", name.trim()).put("visibility", visibility)
        val (_, j) = requestJson("POST", "/api/groups", payload)
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    suspend fun joinGroup(groupId: Long? = null, token: String? = null): ApiResult<String> {
        val payload = JSONObject()
        if (groupId != null) payload.put("group_id", groupId)
        if (!token.isNullOrBlank()) payload.put("token", token.trim())
        val (_, j) = requestJson("POST", "/api/groups/join", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, j.optString("message", "Berhasil bergabung ke grup!"))
        } else {
            ApiResult(false, error = j.optString("error", "Gagal bergabung ke grup"))
        }
    }

    // ==================== UPDATES / LINIMASA ====================

    suspend fun getUpdates(): ApiResult<List<UpdatePost>> {
        val (_, j) = requestJson("GET", "/api/updates")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error"))
        val arr = j.optJSONArray("posts") ?: JSONArray()
        val list = mutableListOf<UpdatePost>()
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val mArr = p.optJSONArray("media") ?: JSONArray()
            val media = mutableListOf<PostMedia>()
            for (k in 0 until mArr.length()) {
                val m = mArr.optJSONObject(k) ?: continue
                media.add(
                    PostMedia(
                        uploadId = m.optLong("upload_id"),
                        mediaType = m.optString("media_type", "image"),
                        url = resolveUrl(m.optString("url")).orEmpty()
                    )
                )
            }
            list.add(
                UpdatePost(
                    id = p.optLong("id"),
                    authorId = p.optLong("author_id"),
                    authorName = p.optString("author_name"),
                    authorAvatarUrl = resolveUrl(p.optString("author_avatar_url").takeIf { it.isNotBlank() && it != "null" }),
                    authorAvatarIsAnimated = p.optBoolean("author_avatar_is_animated", false),
                    isVerifiedBadge = p.optInt("is_verified_badge", 0) == 1 || p.optBoolean("is_verified_badge"),
                    authorBadgeLabel = p.optString("author_badge_label").takeIf { it != "null" }.orEmpty(),
                    isOfficial = p.optInt("is_official_announcement", 0) == 1 || p.optBoolean("is_official_announcement"),
                    caption = p.optString("caption"),
                    hashtags = p.optString("hashtags").takeIf { it != "null" }.orEmpty(),
                    likeCount = p.optInt("like_count", 0),
                    commentCount = p.optInt("comment_count", 0),
                    myReaction = p.optString("my_reaction").takeIf { it.isNotBlank() && it != "null" },
                    createdAt = p.optString("created_at"),
                    media = media
                )
            )
        }
        return ApiResult(true, list)
    }

    suspend fun createUpdate(caption: String, visibility: String = "contacts"): ApiResult<Unit> {
        val payload = JSONObject().apply {
            put("caption", caption.trim())
            put("visibility", visibility)
            put("allow_comments", true)
        }
        val (_, j) = requestJson("POST", "/api/updates", payload)
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    suspend fun reactUpdate(postId: Long): ApiResult<Unit> {
        val (_, j) = requestJson("POST", "/api/updates/$postId/react", JSONObject().put("reaction", "like"))
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    suspend fun deleteUpdate(postId: Long): ApiResult<Unit> {
        val (_, j) = requestJson("DELETE", "/api/updates/$postId")
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    suspend fun getComments(postId: Long): ApiResult<List<PostComment>> {
        val (_, j) = requestJson("GET", "/api/updates/$postId/comments")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error"))
        val arr = j.optJSONArray("comments") ?: JSONArray()
        val list = mutableListOf<PostComment>()
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            list.add(
                PostComment(
                    id = c.optLong("id"),
                    displayName = c.optString("display_name"),
                    isVerifiedBadge = c.optInt("is_verified_badge", 0) == 1 || c.optBoolean("is_verified_badge"),
                    badgeLabel = c.optString("badge_label").takeIf { it != "null" }.orEmpty(),
                    body = c.optString("body"),
                    createdAt = c.optString("created_at")
                )
            )
        }
        return ApiResult(true, list)
    }

    suspend fun addComment(postId: Long, body: String): ApiResult<Unit> {
        val (_, j) = requestJson("POST", "/api/updates/$postId/comments", JSONObject().put("body", body.trim()))
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    // ==================== NOTIFICATIONS ====================

    suspend fun getNotifications(): ApiResult<Pair<List<NotificationItem>, Int>> {
        val (_, j) = requestJson("GET", "/api/notifications")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error"))
        val arr = j.optJSONArray("notifications") ?: JSONArray()
        val list = mutableListOf<NotificationItem>()
        for (i in 0 until arr.length()) {
            val n = arr.optJSONObject(i) ?: continue
            list.add(
                NotificationItem(
                    id = n.optLong("id"),
                    type = n.optString("type"),
                    title = n.optString("title"),
                    body = n.optString("body"),
                    isRead = n.optInt("is_read", 0) == 1 || n.optBoolean("is_read"),
                    createdAt = n.optString("created_at")
                )
            )
        }
        return ApiResult(true, Pair(list, j.optInt("unread_count", 0)))
    }

    suspend fun markAllNotifsRead(): ApiResult<Unit> {
        val (_, j) = requestJson("POST", "/api/notifications/read-all", JSONObject())
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error"))
    }

    suspend fun markNotifRead(id: Long): ApiResult<Int?> {
        val (_, j) = requestJson("POST", "/api/notifications/$id/read", JSONObject())
        val unread = if (j.has("unread_count")) j.optInt("unread_count", 0) else null
        return ApiResult(j.optBoolean("ok"), unread, j.optString("error"))
    }

    suspend fun clearAllNotifs(): ApiResult<String> {
        val (_, j) = requestJson("POST", "/api/notifications/clear", JSONObject())
        return ApiResult(j.optBoolean("ok"), j.optString("message", "Notifikasi dibersihkan"), j.optString("error"))
    }

    suspend fun deleteNotif(id: Long): ApiResult<Int> {
        val (_, j) = requestJson("DELETE", "/api/notifications/$id")
        return ApiResult(j.optBoolean("ok"), j.optInt("unread_count", 0), j.optString("error"))
    }

    // ==================== PROFILE, PREMIUM CUSTOM PIN & ACTIVITY ====================

    suspend fun updateProfile(displayName: String, personalMessage: String, presenceStatus: String): ApiResult<UserProfile> {
        val payload = JSONObject().apply {
            put("display_name", displayName.trim())
            put("personal_message", personalMessage.trim())
            put("presence_status", presenceStatus)
        }
        val (_, j) = requestJson("POST", "/api/profile", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, parseUser(j.optJSONObject("user")))
        } else {
            ApiResult(false, error = j.optString("error", "Gagal menyimpan profil"))
        }
    }

    suspend fun uploadAvatar(uri: Uri, retryCsrf: Boolean = true): ApiResult<UserProfile> =
        withContext(Dispatchers.IO) {
            if (csrfToken.isBlank()) refreshCsrfToken(preferAppPage = true)
            try {
                val cr = context.contentResolver
                val mime = (cr.getType(uri) ?: "image/jpeg").lowercase()
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext ApiResult(false, error = "Gagal membaca gambar dari perangkat.")
                val ext = when {
                    mime.contains("gif") -> "gif"
                    mime.contains("webp") -> "webp"
                    mime.contains("png") -> "png"
                    else -> "jpg"
                }
                val safeMime = when (ext) {
                    "gif" -> "image/gif"
                    "webp" -> "image/webp"
                    "png" -> "image/png"
                    else -> "image/jpeg"
                }
                val fileName = "avatar_${System.currentTimeMillis()}.$ext"
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("avatar", fileName, bytes.toRequestBody(safeMime.toMediaTypeOrNull()))
                    .build()

                val req = Request.Builder()
                    .url(getBaseUrl() + "/api/profile/avatar")
                    .header("X-CSRF-Token", csrfToken)
                    .header("Accept", "application/json")
                    .header("User-Agent", "BlueMerryAndroidNative/${BuildConfig.VERSION_NAME}")
                    .post(multipart)
                    .build()

                okHttp.newCall(req).execute().use { resp ->
                    if (resp.code == 419 && retryCsrf) {
                        refreshCsrfToken(preferAppPage = true)
                        return@withContext uploadAvatar(uri, retryCsrf = false)
                    }
                    val j = try { JSONObject(resp.body?.string().orEmpty()) } catch (_: Throwable) { JSONObject() }
                    if (j.optBoolean("ok")) {
                        val userObj = j.optJSONObject("user")
                        val parsed = if (userObj != null) {
                            parseUser(userObj)
                        } else {
                            UserProfile(
                                avatarUrl = resolveUrl(j.optString("avatar_url")),
                                avatarIsAnimated = j.optBoolean("avatar_is_animated", ext == "gif")
                            )
                        }
                        ApiResult(true, parsed, message = j.optString("message", "Foto profil berhasil diperbarui!"))
                    } else {
                        ApiResult(false, error = j.optString("error", "Gagal mengunggah foto profil (HTTP ${resp.code})"))
                    }
                }
            } catch (e: Throwable) {
                ApiResult(false, error = "Gagal mengunggah foto profil: ${e.message}")
            }
        }

    suspend fun checkCustomPin(pin: String): ApiResult<String> {
        val (_, j) = requestJson("GET", "/api/profile/custom-pin/check?pin=${enc(pin.trim())}")
        return if (j.optBoolean("ok")) {
            ApiResult(true, j.optString("pin"))
        } else {
            ApiResult(false, error = j.optString("error", "PIN tidak tersedia"))
        }
    }

    suspend fun setCustomPin(pin: String, password: String): ApiResult<UserProfile> {
        val payload = JSONObject().put("pin", pin.trim()).put("password", password)
        val (_, j) = requestJson("POST", "/api/profile/custom-pin", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, parseUser(j.optJSONObject("user")), message = j.optString("message", "Custom PIN diperbarui!"))
        } else {
            ApiResult(false, error = j.optString("error", "Gagal mengubah Custom PIN"))
        }
    }

    suspend fun rotatePin(password: String): ApiResult<String> {
        val payload = JSONObject().put("password", password)
        val (_, j) = requestJson("POST", "/api/profile/rotate-pin", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, j.optString("pin"), message = "PIN berhasil diputar!")
        } else {
            ApiResult(false, error = j.optString("error", "Gagal memutar PIN"))
        }
    }

    suspend fun getSettings(): ApiResult<UserSettingsData> {
        val (_, j) = requestJson("GET", "/api/settings")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error", "Gagal memuat pengaturan"))
        val s = j.optJSONObject("settings") ?: JSONObject()
        return ApiResult(
            true,
            UserSettingsData(
                theme = s.optString("theme", "dark").ifBlank { "dark" },
                pingSound = s.optString("ping_sound", "classic_spark").ifBlank { "classic_spark" },
                privacyLastSeen = s.optString("privacy_last_seen", "contacts").ifBlank { "contacts" },
                dndEnabled = parseJsonBool(s, "dnd_enabled", false),
                privacyReadReceipts = parseJsonBool(s, "privacy_read_receipts", true),
                shareActivity = parseJsonBool(s, "share_activity", true),
                autoPostActivity = parseJsonBool(s, "auto_post_activity", true)
            )
        )
    }

    suspend fun updateSettings(settings: UserSettingsData): ApiResult<UserProfile> {
        val payload = JSONObject().apply {
            put("theme", settings.theme)
            put("ping_sound", settings.pingSound)
            put("privacy_last_seen", settings.privacyLastSeen)
            put("dnd_enabled", settings.dndEnabled)
            put("privacy_read_receipts", settings.privacyReadReceipts)
            put("share_activity", settings.shareActivity)
            put("auto_post_activity", settings.autoPostActivity)
        }
        val (_, j) = requestJson("POST", "/api/settings", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, parseUser(j.optJSONObject("user")), message = "Pengaturan disimpan!")
        } else {
            ApiResult(false, error = j.optString("error", "Gagal menyimpan pengaturan"))
        }
    }

    suspend fun updateActivity(
        type: String? = null,
        name: String? = null,
        detail: String? = null,
        clear: Boolean = false,
        shareActivity: Boolean? = null,
        autoPostActivity: Boolean? = null
    ): ApiResult<Pair<UserProfile, Boolean>> {
        val payload = JSONObject()
        if (shareActivity != null) payload.put("share_activity", shareActivity)
        if (autoPostActivity != null) payload.put("auto_post_activity", autoPostActivity)
        if (clear) {
            payload.put("clear", true)
        } else if (!type.isNullOrBlank() && !name.isNullOrBlank()) {
            payload.put("type", type)
            payload.put("name", name.trim())
            if (!detail.isNullOrBlank()) payload.put("detail", detail.trim())
        }
        val (_, j) = requestJson("POST", "/api/profile/activity", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, Pair(parseUser(j.optJSONObject("user")), j.optBoolean("timeline_posted", false)))
        } else {
            ApiResult(false, error = j.optString("error", "Gagal memperbarui aktivitas"))
        }
    }

    suspend fun getActivityBridgeInfo(): ApiResult<Pair<String, String>> {
        val (_, j) = requestJson("GET", "/api/profile/activity/bridge")
        return if (j.optBoolean("ok")) {
            ApiResult(true, Pair(j.optString("bridge_url"), j.optString("token")))
        } else {
            ApiResult(false, error = j.optString("error"))
        }
    }

    // ==================== REALTIME POLLING ====================

    suspend fun pollRealtime(lastMsgId: Long, lastNotifId: Long, activeConvId: Long): ApiResult<PollResult> {
        val (_, j) = requestJson(
            "GET",
            "/api/realtime/poll?last_msg_id=$lastMsgId&last_notif_id=$lastNotifId&conversation_id=$activeConvId"
        )
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error"))

        val msgs = parseMessagesArray(j.optJSONArray("messages"))

        val receipts = mutableMapOf<Long, String>()
        val recObj = j.optJSONObject("receipt_updates")
        if (recObj != null) {
            val keys = recObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                k.toLongOrNull()?.let { receipts[it] = recObj.optString(k) }
            }
        }

        val typing = mutableListOf<String>()
        val tArr = j.optJSONArray("typing_users")
        if (tArr != null) {
            for (i in 0 until tArr.length()) typing.add(tArr.optString(i))
        }

        var latestMsg = maxOf(lastMsgId, j.optLong("latest_msg_id", 0L))
        for (m in msgs) {
            if (m.id > latestMsg) latestMsg = m.id
        }

        var latestNotif = maxOf(lastNotifId, j.optLong("latest_notif_id", 0L))
        val parsedNotifs = mutableListOf<NotificationItem>()
        val nArr = j.optJSONArray("notifications")
        if (nArr != null) {
            for (i in 0 until nArr.length()) {
                val n = nArr.optJSONObject(i) ?: continue
                val nid = n.optLong("id", 0L)
                if (nid > latestNotif) latestNotif = nid
                parsedNotifs.add(
                    NotificationItem(
                        id = nid,
                        type = n.optString("type"),
                        title = n.optString("title"),
                        body = n.optString("body"),
                        isRead = n.optInt("is_read", 0) == 1 || n.optBoolean("is_read"),
                        createdAt = n.optString("created_at")
                    )
                )
            }
        }

        val peerActs = mutableMapOf<Long, PeerActivityUpdate>()
        val paObj = j.optJSONObject("peer_activities")
        if (paObj != null) {
            val keys = paObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val uid = k.toLongOrNull() ?: continue
                val item = paObj.optJSONObject(k) ?: continue
                peerActs[uid] = PeerActivityUpdate(
                    status = item.optString("status", "offline"),
                    activity = parseActivity(item.optJSONObject("activity"))
                )
            }
        }

        return ApiResult(
            true,
            PollResult(
                messages = msgs,
                notifications = parsedNotifs,
                receiptUpdates = receipts,
                typingUsers = typing,
                unreadNotifications = j.optInt("unread_notifications", 0),
                latestMsgId = latestMsg,
                latestNotifId = latestNotif,
                peerActivities = peerActs,
                hasMyActivityField = j.has("my_activity"),
                myActivity = parseActivity(j.optJSONObject("my_activity"))
            )
        )
    }


    // ==================== ADMIN PANEL API ====================

    suspend fun getAdminDashboard(): ApiResult<AdminDashboardMetrics> {
        val (code, j) = requestJson("GET", "/api/admin/dashboard")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error", "Akses ditolak"), httpCode = code)
        val m = j.optJSONObject("metrics") ?: JSONObject()
        val h = j.optJSONObject("health") ?: JSONObject()
        return ApiResult(
            true,
            AdminDashboardMetrics(
                totalUsers = m.optInt("total_users", 0),
                newUsers7d = m.optInt("new_users_7d", 0),
                activeUsers = m.optInt("active_users", 0),
                onlineUsers = m.optInt("online_users", 0),
                totalGroups = m.optInt("total_groups", 0),
                totalChannels = m.optInt("total_channels", 0),
                totalPosts = m.optInt("total_posts", 0),
                aggregateMessages = m.optInt("aggregate_messages", 0),
                aggregatePings = m.optInt("aggregate_pings", 0),
                openReports = m.optInt("open_reports", 0),
                phpVersion = h.optString("php_version", ""),
                httpsEnabled = h.optBoolean("https", true),
                pushEnabled = h.optBoolean("push_enabled", false)
            )
        )
    }

    suspend fun getAdminUsers(query: String = ""): ApiResult<List<AdminUserRow>> {
        val qs = if (query.isNotBlank()) "?q=${enc(query.trim())}" else ""
        val (code, j) = requestJson("GET", "/api/admin/users$qs")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error", "Gagal memuat pengguna"), httpCode = code)
        val arr = j.optJSONArray("users") ?: JSONArray()
        val list = mutableListOf<AdminUserRow>()
        for (i in 0 until arr.length()) {
            val u = arr.optJSONObject(i) ?: continue
            val rolesArr = u.optJSONArray("roles")
            val roleNames = mutableListOf<String>()
            if (rolesArr != null) {
                for (r in 0 until rolesArr.length()) {
                    rolesArr.optJSONObject(r)?.optString("slug")?.takeIf { it.isNotBlank() }?.let { roleNames.add(it) }
                }
            }
            list.add(
                AdminUserRow(
                    id = u.optLong("id"),
                    pin = u.optString("pin"),
                    displayName = u.optString("display_name", "Pengguna"),
                    email = u.optString("email"),
                    status = u.optString("status", "active"),
                    isVerifiedBadge = u.optInt("is_verified_badge", 0) == 1 || u.optBoolean("is_verified_badge"),
                    badgeLabel = u.optString("badge_label").takeIf { it != "null" }.orEmpty(),
                    isPremium = u.optBoolean("is_premium_active") || u.optInt("is_premium", 0) == 1 || u.optBoolean("is_premium"),
                    roles = roleNames
                )
            )
        }
        return ApiResult(true, list)
    }

    suspend fun adminUserAction(
        userId: Long,
        action: String,
        extra: Map<String, Any?> = emptyMap()
    ): ApiResult<String> {
        val payload = JSONObject().put("action", action)
        for ((k, v) in extra) {
            if (v != null) payload.put(k, v)
        }
        val (code, j) = requestJson("POST", "/api/admin/users/$userId/action", payload)
        return if (j.optBoolean("ok")) {
            ApiResult(true, j.optString("message", "Aksi berhasil dijalankan!"))
        } else {
            ApiResult(false, error = j.optString("error", "Gagal menjalankan aksi"), httpCode = code)
        }
    }

    suspend fun getAdminPurchases(): ApiResult<List<AdminPurchaseRow>> {
        val (code, j) = requestJson("GET", "/api/admin/stickers-shop")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error", "Gagal memuat transaksi"), httpCode = code)
        val arr = j.optJSONArray("purchases") ?: JSONArray()
        val list = mutableListOf<AdminPurchaseRow>()
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val proofRaw = p.optString("proof_url").takeIf { it.isNotBlank() && it != "null" }
            list.add(
                AdminPurchaseRow(
                    id = p.optLong("id"),
                    userName = p.optString("user_name", "Pengguna"),
                    userPin = p.optString("user_pin"),
                    itemName = p.optString("item_name", "Item"),
                    totalAmount = p.optDouble("total_amount", p.optDouble("amount", 0.0)),
                    uniqueCode = p.optInt("unique_code", 0),
                    status = p.optString("status", "pending"),
                    hasProof = p.optBoolean("has_proof", false) || !proofRaw.isNullOrBlank(),
                    proofUrl = resolveUrl(proofRaw),
                    payerName = p.optString("payer_name").takeIf { it != "null" }.orEmpty(),
                    payerNote = p.optString("payer_note").takeIf { it != "null" }.orEmpty(),
                    createdAt = p.optString("created_at").takeIf { it != "null" }.orEmpty()
                )
            )
        }
        return ApiResult(true, list)
    }

    suspend fun adminPurchaseAction(purchaseId: Long, status: String, reason: String = ""): ApiResult<Unit> {
        val payload = JSONObject().put("status", status).put("reason", reason)
        val (code, j) = requestJson("POST", "/api/admin/purchases/$purchaseId/action", payload)
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error", "Gagal memperbarui status"), httpCode = code)
    }

    suspend fun getAdminSettings(): ApiResult<AdminSystemSettings> {
        val (code, j) = requestJson("GET", "/api/admin/settings")
        if (!j.optBoolean("ok")) return ApiResult(false, error = j.optString("error", "Gagal memuat pengaturan admin"), httpCode = code)
        val s = j.optJSONObject("settings") ?: JSONObject()
        return ApiResult(
            true,
            AdminSystemSettings(
                siteName = s.optString("site_name", "BlueMerry"),
                registrationMode = s.optString("registration_mode", "open"),
                captchaMode = s.optString("captcha_mode", "image"),
                maintenanceMode = s.optString("maintenance_mode", "0") == "1",
                googleOAuthEnabled = s.optString("google_oauth_enabled", "0") == "1",
                googleClientId = s.optString("google_client_id", ""),
                googleHasSecret = s.optString("google_has_client_secret", "0") == "1"
            )
        )
    }

    suspend fun saveAdminSettings(settings: AdminSystemSettings, googleClientSecret: String = ""): ApiResult<Unit> {
        val sObj = JSONObject().apply {
            put("site_name", settings.siteName.trim())
            put("registration_mode", settings.registrationMode)
            put("captcha_mode", settings.captchaMode)
            put("maintenance_mode", if (settings.maintenanceMode) "1" else "0")
            put("google_oauth_enabled", if (settings.googleOAuthEnabled) "1" else "0")
            put("google_client_id", settings.googleClientId.trim())
            if (googleClientSecret.isNotBlank()) {
                put("google_client_secret", googleClientSecret.trim())
            }
        }
        val payload = JSONObject().put("settings", sObj)
        val (code, j) = requestJson("POST", "/api/admin/settings", payload)
        return ApiResult(j.optBoolean("ok"), Unit, j.optString("error", "Gagal menyimpan pengaturan admin"), httpCode = code)
    }

    // ==================== JSON PARSERS ====================

    private fun parseJsonBool(obj: JSONObject, key: String, default: Boolean): Boolean {
        if (!obj.has(key) || obj.isNull(key)) return default
        return when (val v = obj.opt(key)) {
            is Boolean -> v
            is Number -> v.toInt() != 0
            is String -> v.equals("true", ignoreCase = true) || v == "1"
            else -> default
        }
    }

    private fun parseActivity(obj: JSONObject?): ActivityInfo? {
        if (obj == null) return null
        val type = obj.optString("type")
        val name = obj.optString("name")
        if (type.isBlank() || name.isBlank()) return null
        return ActivityInfo(
            type = type,
            name = name,
            detail = obj.optString("detail").takeIf { it != "null" }.orEmpty(),
            icon = obj.optString("icon"),
            verb = obj.optString("verb"),
            shortText = obj.optString("short_text"),
            fullText = obj.optString("full_text")
        )
    }

    private fun parseUser(u: JSONObject?, canAdmin: Boolean = false, isOwner: Boolean = false): UserProfile {
        if (u == null) return UserProfile()
        return UserProfile(
            id = u.optLong("id"),
            pin = u.optString("pin"),
            username = u.optString("username").takeIf { it != "null" }.orEmpty(),
            email = u.optString("email"),
            displayName = u.optString("display_name", "Pengguna"),
            personalMessage = u.optString("personal_message").takeIf { it != "null" }.orEmpty(),
            presenceStatus = u.optString("presence_status", "available"),
            avatarUrl = u.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" }?.let { resolveUrl(it) }
                ?: if (u.optString("avatar_path").let { it.isNotBlank() && it != "null" }) {
                    resolveUrl("/api/files/avatar/${u.optLong("id")}")
                } else null,
            avatarIsAnimated = u.optBoolean("avatar_is_animated", false),
            isVerifiedBadge = parseJsonBool(u, "is_verified_badge", false),
            badgeLabel = u.optString("badge_label").takeIf { it != "null" }.orEmpty(),
            isPremium = parseJsonBool(u, "is_premium_active", false) || parseJsonBool(u, "is_premium", false),
            premiumUntil = u.optString("premium_until").takeIf { it.isNotBlank() && it != "null" },
            shareActivity = parseJsonBool(u, "share_activity", true),
            autoPostActivity = parseJsonBool(u, "auto_post_activity", true),
            activity = parseActivity(u.optJSONObject("activity")),
            theme = u.optString("theme", "dark"),
            authProvider = u.optString("auth_provider", "local").takeIf { it.isNotBlank() && it != "null" } ?: "local",
            canAccessAdmin = canAdmin,
            isOwner = isOwner
        )
    }

    private fun parseMessagesArray(arr: JSONArray?): List<ChatMessage> {
        val list = mutableListOf<ChatMessage>()
        if (arr == null) return list
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { list.add(parseMessage(it)) }
        }
        return list
    }

    private fun parseMessage(m: JSONObject): ChatMessage {
        var meta = m.optJSONObject("metadata")
        if (meta == null && m.has("metadata_json")) {
            val rawMeta = m.optString("metadata_json")
            if (rawMeta.isNotBlank() && rawMeta != "null") {
                try { meta = JSONObject(rawMeta) } catch (_: Throwable) {}
            }
        }
        val attObj = m.optJSONObject("attachment")
        val att = attObj?.let { a ->
            AttachmentInfo(
                uploadId = a.optLong("upload_id"),
                originalName = a.optString("original_name"),
                mimeType = a.optString("mime_type"),
                sizeBytes = a.optLong("size_bytes"),
                downloadUrl = resolveUrl(a.optString("download_url")).orEmpty(),
                durationSec = a.optInt("duration_sec", 0)
            )
        }
        val reacts = mutableListOf<MessageReaction>()
        val rArr = m.optJSONArray("reactions")
        if (rArr != null) {
            for (i in 0 until rArr.length()) {
                val r = rArr.optJSONObject(i) ?: continue
                reacts.add(MessageReaction(r.optString("emoji"), r.optInt("count", 1)))
            }
        }
        return ChatMessage(
            id = m.optLong("id"),
            conversationId = m.optLong("conversation_id"),
            senderId = m.optLong("sender_id"),
            senderName = m.optString("sender_name"),
            senderPin = m.optString("sender_pin"),
            senderIsVerified = m.optBoolean("sender_is_verified") || m.optInt("sender_is_verified", 0) == 1,
            senderBadgeLabel = m.optString("sender_badge_label").takeIf { it != "null" }.orEmpty(),
            msgType = m.optString("msg_type", "text"),
            body = m.optString("body").takeIf { it != "null" }.orEmpty(),
            recalled = m.optBoolean("recalled"),
            edited = m.optBoolean("edited"),
            receiptStatus = m.optString("receipt_status", "sent"),
            isRead = m.optBoolean("is_read", false) || m.optInt("is_read", 0) == 1,
            createdAt = m.optString("created_at"),
            stickerCode = meta?.optString("code")?.takeIf { it.isNotBlank() },
            stickerAssetUrl = resolveUrl(meta?.optString("asset_url")?.takeIf { it.isNotBlank() }),
            attachment = att,
            reactions = reacts
        )
    }

    private fun parseQrisConfig(obj: JSONObject?): QrisConfig {
        if (obj == null) {
            return QrisConfig(imageUrl = resolveUrl("/assets/brand/qris-mierunai.jpg").orEmpty())
        }
        return QrisConfig(
            merchantName = obj.optString("merchant_name", "MIERUNAI"),
            nmid = obj.optString("nmid", "ID1026539949713"),
            imageUrl = resolveUrl(obj.optString("image_url", "/assets/brand/qris-mierunai.jpg")).orEmpty(),
            useUniqueCode = obj.optBoolean("use_unique_code", true),
            instructions = obj.optString("instructions", "Scan QRIS, transfer sesuai TOTAL PERSIS, lalu unggah bukti transfer.")
        )
    }

    private fun parseShopPurchase(p: JSONObject): ShopPurchase {
        val amt = p.optDouble("amount", 0.0)
        val totRaw = p.optDouble("total_amount", 0.0)
        val tot = if (totRaw > 0.0) totRaw else amt
        val proofUrlRaw = p.optString("proof_url").takeIf { it.isNotBlank() && it != "null" }
        return ShopPurchase(
            id = p.optLong("id"),
            shopItemId = p.optLong("shop_item_id", 0L),
            itemName = p.optString("item_name", "Item BlueMerry"),
            itemType = p.optString("item_type", ""),
            amount = amt,
            uniqueCode = p.optInt("unique_code", 0),
            totalAmount = tot,
            currency = p.optString("currency", "IDR"),
            paymentMethod = p.optString("payment_method", "qris"),
            status = p.optString("status", "pending"),
            gatewayRef = p.optString("gateway_ref").takeIf { it != "null" }.orEmpty(),
            hasProof = p.optBoolean("has_proof", false) || !proofUrlRaw.isNullOrBlank(),
            proofUrl = resolveUrl(proofUrlRaw),
            payerName = p.optString("payer_name").takeIf { it != "null" }.orEmpty(),
            payerNote = p.optString("payer_note").takeIf { it != "null" }.orEmpty(),
            proofSubmittedAt = p.optString("proof_submitted_at").takeIf { it != "null" }.orEmpty(),
            adminNote = p.optString("admin_note").takeIf { it != "null" }.orEmpty(),
            createdAt = p.optString("created_at").takeIf { it != "null" }.orEmpty()
        )
    }
}
