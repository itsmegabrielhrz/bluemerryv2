package id.my.bluemerry.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.ui.MainTab
import id.my.bluemerry.nativeapp.ui.components.ActivityStatusLine
import id.my.bluemerry.nativeapp.ui.components.AvatarCircle
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BmBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(state: AppUiState, vm: BlueMerryViewModel) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(state.conversations, search) {
        if (search.isBlank()) state.conversations
        else state.conversations.filter {
            it.title.contains(search, ignoreCase = true) ||
                (it.peer?.pin?.contains(search, ignoreCase = true) == true)
        }
    }

    val isBbm = LocalIsBbmClassic.current
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                actionIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            title = {
                Column {
                    UserBadgesRow(
                        name = state.me.displayName.ifBlank { "BlueMerry" },
                        isVerified = state.me.isVerifiedBadge,
                        isPremium = state.me.isPremium,
                        fontSizeSp = 17f
                    )
                    Text(
                        text = "PIN: ${state.me.pin}",
                        fontSize = 12.sp,
                        color = if (isBbm) Color(0xFFD6DCE5) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            actions = {
                IconButton(onClick = { vm.openActivityScreen() }) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = "Aktivitas Realtime")
                }
                IconButton(onClick = { vm.refreshConversations() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Segarkan")
                }
            }
        )

        if (state.me.shareActivity && state.me.activity != null) {
            Surface(
                color = BmBlue.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ActivityStatusLine(activity = state.me.activity)
                    }
                    IconButton(
                        onClick = { vm.clearActivity() },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Hentikan", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Cari percakapan atau PIN...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(if (isBbm) 6.dp else 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("Belum ada percakapan", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tambahkan teman menggunakan PIN unik untuk mulai mengirim pesan dan PING!",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { vm.selectTab(MainTab.CONTACTS) }) {
                        Text("Tambah Kontak via PIN")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.id }) { conv ->
                    val peer = conv.peer
                    val status = if (conv.type == "private") (peer?.effectiveStatus ?: "offline") else "available"
                    val sub = conv.lastMessagePreview.ifBlank {
                        if (conv.type == "private") (peer?.personalMessage?.ifBlank { "Mulai obrolan" } ?: "Mulai obrolan")
                        else "Grup BlueMerry"
                    }

                    Surface(
                        shape = RoundedCornerShape(if (isBbm) 4.dp else 14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = if (isBbm) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.openConversation(conv) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarCircle(
                                name = conv.title,
                                avatarUrl = peer?.avatarUrl,
                                presenceStatus = status,
                                size = 46.dp,
                                isAnimated = peer?.avatarIsAnimated == true
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        UserBadgesRow(
                                            name = conv.title,
                                            isVerified = peer?.isVerifiedBadge == true,
                                            isPremium = peer?.isPremium == true
                                        )
                                    }
                                    if (conv.unreadCount > 0) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = BmBlue
                                        ) {
                                            Text(
                                                text = conv.unreadCount.toString(),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (peer?.activity != null) {
                                    ActivityStatusLine(activity = peer.activity)
                                }
                                Text(
                                    text = sub,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
