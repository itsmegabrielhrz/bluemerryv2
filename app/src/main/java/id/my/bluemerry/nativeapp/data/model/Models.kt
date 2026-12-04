package id.my.bluemerry.nativeapp.data.model

data class ActivityInfo(
    val type: String,
    val name: String,
    val detail: String = "",
    val icon: String = "",
    val verb: String = "",
    val shortText: String = "",
    val fullText: String = ""
) {
    fun displayShort(): String {
        if (shortText.isNotBlank()) return shortText
        val ic = icon.ifBlank {
            when (type) {
                "listening" -> "🎵"
                "watching" -> "🎬"
                else -> "🎮"
            }
        }
        val vb = verb.ifBlank {
            when (type) {
                "listening" -> "mendengarkan"
                "watching" -> "menonton"
                else -> "sedang bermain game"
            }
        }
        val suf = if (detail.isNotBlank()) " — $detail" else ""
        return "$ic ${vb.replaceFirstChar { it.uppercase() }} $name$suf"
    }

    fun displayFull(userName: String): String {
        val ic = icon.ifBlank {
            when (type) {
                "listening" -> "🎵"
                "watching" -> "🎬"
                else -> "🎮"
            }
        }
        if (fullText.isNotBlank() && userName.isBlank()) return "$ic $fullText"
        val vb = verb.ifBlank {
            when (type) {
                "listening" -> "mendengarkan"
                "watching" -> "menonton"
                else -> "sedang bermain game"
            }
        }
        val suf = if (detail.isNotBlank()) " — $detail" else ""
        return if (userName.isNotBlank()) "$ic $userName $vb $name$suf" else displayShort()
    }
}

data class UserProfile(
    val id: Long = 0L,
    val pin: String = "",
    val username: String = "",
    val email: String = "",
    val displayName: String = "",
    val personalMessage: String = "",
    val presenceStatus: String = "available",
    val avatarUrl: String? = null,
    val avatarIsAnimated: Boolean = false,
    val isVerifiedBadge: Boolean = false,
    val badgeLabel: String = "",
    val isPremium: Boolean = false,
    val premiumUntil: String? = null,
    val shareActivity: Boolean = true,
    val autoPostActivity: Boolean = true,
    val activity: ActivityInfo? = null,
    val theme: String = "dark",
    val authProvider: String = "local",
    val canAccessAdmin: Boolean = false,
    val isOwner: Boolean = false
)

data class PeerInfo(
    val id: Long,
    val pin: String,
    val displayName: String,
    val personalMessage: String = "",
    val avatarUrl: String? = null,
    val avatarIsAnimated: Boolean = false,
    val isVerifiedBadge: Boolean = false,
    val badgeLabel: String = "",
    val isPremium: Boolean = false,
    val effectiveStatus: String = "offline",
    val activity: ActivityInfo? = null
)

data class ConversationItem(
    val id: Long,
    val type: String,
    val title: String,
    val unreadCount: Int = 0,
    val lastMessageId: Long = 0L,
    val lastMessagePreview: String = "",
    val lastMessageAt: String = "",
    val peer: PeerInfo? = null,
    val groupId: Long = 0L
)

data class AttachmentInfo(
    val uploadId: Long,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val downloadUrl: String,
    val durationSec: Int = 0
)

data class MessageReaction(
    val emoji: String,
    val count: Int
)

data class ChatMessage(
    val id: Long,
    val conversationId: Long,
    val senderId: Long,
    val senderName: String,
    val senderPin: String = "",
    val senderIsVerified: Boolean = false,
    val senderBadgeLabel: String = "",
    val msgType: String = "text",
    val body: String = "",
    val recalled: Boolean = false,
    val edited: Boolean = false,
    val receiptStatus: String = "sent",
    val isRead: Boolean = false,
    val createdAt: String = "",
    val stickerCode: String? = null,
    val stickerAssetUrl: String? = null,
    val attachment: AttachmentInfo? = null,
    val reactions: List<MessageReaction> = emptyList()
)

data class StickerItem(
    val id: Long,
    val code: String,
    val label: String,
    val assetUrl: String
)

data class StickerPack(
    val id: Long,
    val slug: String,
    val name: String,
    val stickers: List<StickerItem>
)

data class ContactItem(
    val id: Long,
    val pin: String,
    val displayName: String,
    val nickname: String = "",
    val personalMessage: String = "",
    val category: String = "Umum",
    val isFavorite: Boolean = false,
    val isVerifiedBadge: Boolean = false,
    val badgeLabel: String = "",
    val isPremium: Boolean = false,
    val avatarUrl: String? = null,
    val avatarIsAnimated: Boolean = false,
    val effectiveStatus: String = "offline",
    val activity: ActivityInfo? = null
)

data class ContactRequestItem(
    val id: Long,
    val peerId: Long,
    val pin: String,
    val displayName: String,
    val isVerifiedBadge: Boolean = false,
    val badgeLabel: String = ""
)

data class GroupItem(
    val id: Long,
    val name: String,
    val visibility: String,
    val memberCount: Int,
    val myRole: String = "",
    val conversationId: Long = 0L
)

data class PostMedia(
    val uploadId: Long,
    val mediaType: String,
    val url: String
)

data class UpdatePost(
    val id: Long,
    val authorId: Long,
    val authorName: String,
    val authorAvatarUrl: String? = null,
    val authorAvatarIsAnimated: Boolean = false,
    val isVerifiedBadge: Boolean = false,
    val authorBadgeLabel: String = "",
    val isOfficial: Boolean = false,
    val caption: String = "",
    val hashtags: String = "",
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val myReaction: String? = null,
    val createdAt: String = "",
    val media: List<PostMedia> = emptyList()
)

data class PostComment(
    val id: Long,
    val displayName: String,
    val isVerifiedBadge: Boolean = false,
    val badgeLabel: String = "",
    val body: String,
    val createdAt: String = ""
)

data class NotificationItem(
    val id: Long,
    val type: String,
    val title: String,
    val body: String,
    val isRead: Boolean,
    val createdAt: String
)

data class PeerActivityUpdate(
    val status: String,
    val activity: ActivityInfo?
)

data class PollResult(
    val messages: List<ChatMessage>,
    val notifications: List<NotificationItem> = emptyList(),
    val receiptUpdates: Map<Long, String>,
    val typingUsers: List<String>,
    val unreadNotifications: Int,
    val latestMsgId: Long = 0L,
    val latestNotifId: Long,
    val peerActivities: Map<Long, PeerActivityUpdate>,
    val hasMyActivityField: Boolean = false,
    val myActivity: ActivityInfo? = null
)

data class ApiResult<T>(
    val ok: Boolean,
    val data: T? = null,
    val error: String = "",
    val message: String = "",
    val httpCode: Int = 200
)

data class QrisConfig(
    val merchantName: String = "MIERUNAI",
    val nmid: String = "ID1026539949713",
    val imageUrl: String = "",
    val useUniqueCode: Boolean = true,
    val instructions: String = "Scan QRIS, transfer sesuai TOTAL PERSIS (termasuk kode unik 3 digit), lalu unggah bukti transfer di bawah ini."
)

data class ShopPurchase(
    val id: Long,
    val shopItemId: Long = 0L,
    val itemName: String = "",
    val itemType: String = "",
    val amount: Double = 0.0,
    val uniqueCode: Int = 0,
    val totalAmount: Double = 0.0,
    val currency: String = "IDR",
    val paymentMethod: String = "qris",
    val status: String = "pending",
    val gatewayRef: String = "",
    val hasProof: Boolean = false,
    val proofUrl: String? = null,
    val payerName: String = "",
    val payerNote: String = "",
    val proofSubmittedAt: String = "",
    val adminNote: String = "",
    val createdAt: String = ""
)

data class ShopItem(
    val id: Long,
    val slug: String,
    val itemType: String,
    val name: String,
    val description: String,
    val previewUrl: String? = null,
    val isFree: Boolean = false,
    val priceAmount: Double = 0.0,
    val currency: String = "IDR",
    val owned: Boolean = false,
    val pendingPurchase: ShopPurchase? = null
)

data class ShopCatalogData(
    val items: List<ShopItem>,
    val purchases: List<ShopPurchase>,
    val qris: QrisConfig,
    val currency: String = "IDR"
)

data class PurchaseActionData(
    val status: String,
    val reused: Boolean = false,
    val purchase: ShopPurchase? = null,
    val qris: QrisConfig? = null,
    val message: String = ""
)

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val sizeLabel: String = "",
    val publishedAt: String = "",
    val changelog: List<String> = emptyList(),
    val forceUpdate: Boolean = false
)


data class CaptchaChallenge(
    val mode: String = "image",
    val question: String = "",
    val imageData: String = "",
    val imageUrl: String = ""
)

data class UserSettingsData(
    val theme: String = "dark",
    val pingSound: String = "classic_spark",
    val privacyLastSeen: String = "contacts",
    val dndEnabled: Boolean = false,
    val privacyReadReceipts: Boolean = true,
    val shareActivity: Boolean = true,
    val autoPostActivity: Boolean = true
)


// ==================== ADMIN PANEL MODELS ====================

data class AdminDashboardMetrics(
    val totalUsers: Int = 0,
    val newUsers7d: Int = 0,
    val activeUsers: Int = 0,
    val onlineUsers: Int = 0,
    val totalGroups: Int = 0,
    val totalChannels: Int = 0,
    val totalPosts: Int = 0,
    val aggregateMessages: Int = 0,
    val aggregatePings: Int = 0,
    val openReports: Int = 0,
    val phpVersion: String = "",
    val httpsEnabled: Boolean = true,
    val pushEnabled: Boolean = false
)

data class AdminUserRow(
    val id: Long,
    val pin: String,
    val displayName: String,
    val email: String,
    val status: String,
    val isVerifiedBadge: Boolean = false,
    val badgeLabel: String = "",
    val isPremium: Boolean = false,
    val roles: List<String> = emptyList()
)

data class AdminPurchaseRow(
    val id: Long,
    val userName: String,
    val userPin: String,
    val itemName: String,
    val totalAmount: Double,
    val uniqueCode: Int,
    val status: String,
    val hasProof: Boolean,
    val proofUrl: String? = null,
    val payerName: String = "",
    val payerNote: String = "",
    val createdAt: String = ""
)

data class AdminSystemSettings(
    val siteName: String = "BlueMerry",
    val registrationMode: String = "open",
    val captchaMode: String = "image",
    val maintenanceMode: Boolean = false,
    val googleOAuthEnabled: Boolean = false,
    val googleClientId: String = "",
    val googleHasSecret: Boolean = false
)
