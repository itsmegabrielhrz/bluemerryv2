package id.my.bluemerry.nativeapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.ui.components.AvatarCircle
import id.my.bluemerry.nativeapp.ui.components.FeedCardsSkeleton
import id.my.bluemerry.nativeapp.ui.components.InteractiveZoomableImage
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BmBlue
import id.my.bluemerry.nativeapp.ui.theme.BmPing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(state: AppUiState, vm: BlueMerryViewModel) {
    var caption by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("contacts") }

    val isBbm = LocalIsBbmClassic.current
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                actionIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            title = { Text("Updates & Linimasa", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = { vm.refreshUpdates() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Segarkan")
                }
            }
        )

        if (state.updatesLoading && state.updates.isEmpty()) {
            FeedCardsSkeleton(count = 4)
        } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            placeholder = { Text("Apa yang sedang terjadi? Gunakan #hashtag...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = visibility == "contacts",
                                    onClick = { visibility = "contacts" },
                                    label = { Text("Kontak", fontSize = 12.sp) }
                                )
                                FilterChip(
                                    selected = visibility == "public",
                                    onClick = { visibility = "public" },
                                    label = { Text("Publik", fontSize = 12.sp) }
                                )
                            }
                            Button(onClick = {
                                if (caption.isNotBlank()) {
                                    vm.publishUpdate(caption, visibility)
                                    caption = ""
                                }
                            }) { Text("Bagikan") }
                        }
                    }
                }
            }

            items(state.updates, key = { it.id }) { post ->
                val isAutoAct = post.hashtags.startsWith("activity,")
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarCircle(
                                name = post.authorName,
                                avatarUrl = post.authorAvatarUrl,
                                size = 36.dp,
                                isAnimated = post.authorAvatarIsAnimated
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                UserBadgesRow(
                                    name = post.authorName,
                                    isVerified = post.isVerifiedBadge,
                                    badgeLabel = post.authorBadgeLabel,
                                    showBadgeLabel = true
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(post.createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (isAutoAct) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xFF6366F1).copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                "⚡ Aktivitas Otomatis",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF818CF8),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (post.isOfficial) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = BmBlue.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                "Resmi",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BmBlue,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (post.authorId == state.me.id) {
                                IconButton(onClick = { vm.deleteUpdate(post.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = BmPing, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(post.caption, fontSize = 14.sp)

                        post.media.forEach { m ->
                            if (m.mediaType == "image" && m.url.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                InteractiveZoomableImage(
                                    model = m.url,
                                    contentDescription = post.caption,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 260.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.reactUpdate(post.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    if (post.myReaction != null) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (post.myReaction != null) BmPing else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Suka (${post.likeCount})", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { vm.openComments(post.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Komentar (${post.commentCount})", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
        }
    }

    state.commentsPostId?.let { pid ->
        var newCmt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.closeComments() },
            title = { Text("Komentar") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (state.activePostComments.isEmpty()) {
                        Text("Belum ada komentar.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.activePostComments.forEach { c ->
                                Column {
                                    UserBadgesRow(name = c.displayName, isVerified = c.isVerifiedBadge, fontSizeSp = 13f)
                                    Text(c.body, fontSize = 13.sp)
                                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newCmt,
                        onValueChange = { newCmt = it },
                        placeholder = { Text("Tulis komentar...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newCmt.isNotBlank()) {
                        vm.addComment(pid, newCmt)
                        newCmt = ""
                    }
                }) { Text("Kirim") }
            },
            dismissButton = {
                TextButton(onClick = { vm.closeComments() }) { Text("Tutup") }
            }
        )
    }
}
