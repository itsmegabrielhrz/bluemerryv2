package id.my.bluemerry.nativeapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import id.my.bluemerry.nativeapp.data.model.ActivityInfo
import id.my.bluemerry.nativeapp.ui.theme.*

@Composable
fun AvatarCircle(
    name: String,
    avatarUrl: String? = null,
    presenceStatus: String? = null,
    size: Dp = 44.dp,
    isAnimated: Boolean = false
) {
    val isBbm = LocalIsBbmClassic.current
    val shape = RoundedCornerShape(if (isBbm) 6.dp else 14.dp)
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Brush.linearGradient(listOf(BmBlue, BmCyan)))
                .then(
                    if (isAnimated) Modifier.border(2.dp, BmCyan, shape) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = name.trim().firstOrNull()?.uppercase() ?: "B",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.4f).sp
                )
            }
        }
        if (presenceStatus != null) {
            val dotColor = when (presenceStatus) {
                "available" -> BmOnline
                "busy" -> BmBusy
                "away" -> BmAway
                else -> BmOffline
            }
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun UserBadgesRow(
    name: String,
    isVerified: Boolean,
    badgeLabel: String = "",
    isPremium: Boolean = false,
    showBadgeLabel: Boolean = false,
    fontSizeSp: Float = 15f
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = name,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSizeSp.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (isVerified) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Terverifikasi",
                tint = BmVerifiedBlue,
                modifier = Modifier.size(16.dp)
            )
            if (showBadgeLabel && badgeLabel.isNotBlank()) {
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BmVerifiedBlue.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = badgeLabel,
                        color = BmVerifiedBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
        if (isPremium) {
            Spacer(Modifier.width(4.dp))
            Text(text = "👑", fontSize = 13.sp)
        }
    }
}

@Composable
fun ActivityStatusLine(
    activity: ActivityInfo?,
    userName: String = "",
    fullFormat: Boolean = false,
    maxLines: Int = 1
) {
    if (activity == null) return
    val text = if (fullFormat) activity.displayFull(userName) else activity.displayShort()
    val color = when (activity.type) {
        "listening" -> Color(0xFF34D399)
        "watching" -> Color(0xFFF472B6)
        else -> Color(0xFF818CF8)
    }
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}
