package id.my.bluemerry.nativeapp.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

// =========================================================================
// LOADING SKELETON (SHIMMER ANIMATION)
// =========================================================================

@Composable
fun shimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "bm_shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = -300f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translateAnim, 0f),
        end = Offset(translateAnim + 320f, 180f)
    )
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(shimmerBrush())
    )
}

@Composable
fun ChatListSkeleton(count: Int = 7) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(count) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBox(modifier = Modifier.size(46.dp), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(14.dp))
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.82f).height(11.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    SkeletonBox(modifier = Modifier.size(20.dp), shape = CircleShape)
                }
            }
        }
    }
}

@Composable
fun ChatMessagesSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom)
    ) {
        val items = listOf(false to 0.62f, true to 0.50f, false to 0.72f, true to 0.42f, false to 0.56f, true to 0.66f)
        items.forEach { (mine, widthFrac) ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = if (mine) Alignment.End else Alignment.Start
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth(widthFrac)
                        .height(if (widthFrac > 0.6f) 56.dp else 38.dp),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    }
}

@Composable
fun FeedCardsSkeleton(count: Int = 4) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkeletonBox(modifier = Modifier.size(40.dp), shape = CircleShape)
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SkeletonBox(modifier = Modifier.width(130.dp).height(13.dp))
                            SkeletonBox(modifier = Modifier.width(85.dp).height(10.dp))
                        }
                    }
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(12.dp))
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.75f).height(12.dp))
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(110.dp), shape = RoundedCornerShape(12.dp))
                }
            }
        }
    }
}

// =========================================================================
// IPHONE / INSTAGRAM VIBES: LONG-PRESS BLUR FULLSCREEN + PINCH TO ZOOM
// =========================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InteractiveZoomableImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onRegularClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var showLightbox by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.combinedClickable(
            onClick = {
                if (onRegularClick != null) onRegularClick() else showLightbox = true
            },
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showLightbox = true
            }
        )
    ) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = contentScale
        )
    }

    if (showLightbox && model != null) {
        IphoneBlurImageLightbox(
            imageModel = model,
            contentDescription = contentDescription,
            onDismiss = { showLightbox = false }
        )
    }
}

@Composable
fun IphoneBlurImageLightbox(
    imageModel: Any,
    contentDescription: String?,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var dismissDragY by remember { mutableStateOf(0f) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val animatedScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "lightbox_scale"
    )
    val backdropAlpha = (1f - (kotlin.math.abs(dismissDragY) / 500f)).coerceIn(0.35f, 1f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.82f)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.84f * backdropAlpha))
                    .pointerInput(scale) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (scale <= 1.05f && kotlin.math.abs(dismissDragY) > 140f) {
                                    onDismiss()
                                } else {
                                    dismissDragY = 0f
                                }
                            },
                            onDragCancel = { dismissDragY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (scale <= 1.05f) {
                                    dismissDragY += dragAmount
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // iPhone Frosted Ambient Blur Backdrop using the image itself
                val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier
                        .fillMaxSize()
                        .blur(32.dp)
                } else {
                    Modifier.fillMaxSize()
                }
                AsyncImage(
                    model = imageModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = blurModifier.graphicsLayer {
                        alpha = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.42f else 0.16f) * backdropAlpha
                        scaleX = 1.15f
                        scaleY = 1.15f
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xAA020617),
                                    Color(0x77091326),
                                    Color(0xBB020617)
                                )
                            )
                        )
                )

                // Pinch-to-zoom + Pan + Double-tap Zoom Image Canvas
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.6f
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = newScale
                                if (newScale > 1.02f) {
                                    val maxShift = (newScale - 1f) * 480f
                                    offset = Offset(
                                        x = (offset.x + pan.x).coerceIn(-maxShift, maxShift),
                                        y = (offset.y + pan.y).coerceIn(-maxShift, maxShift)
                                    )
                                } else {
                                    offset = Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .graphicsLayer {
                                scaleX = animatedScale
                                scaleY = animatedScale
                                translationX = offset.x
                                translationY = offset.y + (if (scale <= 1.05f) dismissDragY else 0f)
                            }
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                // iOS Glass Top Pill Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.ZoomIn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = String.format("%.1fx", scale),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Tutup",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Bottom iOS Hint Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 22.dp)
                ) {
                    Text(
                        text = "Cubit untuk zoom • Ketuk 2x • Geser bawah untuk tutup",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
