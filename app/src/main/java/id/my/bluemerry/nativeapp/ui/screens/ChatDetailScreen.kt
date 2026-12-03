package id.my.bluemerry.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import id.my.bluemerry.nativeapp.data.model.ChatMessage
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.ActivityStatusLine
import id.my.bluemerry.nativeapp.ui.components.AvatarCircle
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BbmBlue
import id.my.bluemerry.nativeapp.ui.theme.BbmGreenRead
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.BbmMineBorder
import id.my.bluemerry.nativeapp.ui.theme.BbmMineBubble
import id.my.bluemerry.nativeapp.ui.theme.BbmPeerBorder
import id.my.bluemerry.nativeapp.ui.theme.BbmPeerBubble
import id.my.bluemerry.nativeapp.ui.theme.BbmPingRed
import id.my.bluemerry.nativeapp.ui.theme.BmBlue
import id.my.bluemerry.nativeapp.ui.theme.BmCyan
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.ui.theme.BbmDarkMineBorder
import id.my.bluemerry.nativeapp.ui.theme.BbmDarkMineBubble
import id.my.bluemerry.nativeapp.ui.theme.BbmDarkPeerBorder
import id.my.bluemerry.nativeapp.ui.theme.BbmDarkPeerBubble
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmDark

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val conv = state.activeConversation ?: return
    val isPrivate = conv.type == "private"
    val isBbm = LocalIsBbmClassic.current
    val isBbmDark = LocalIsBbmDark.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val maxBubbleWidth = (screenWidthDp * 0.78f).dp.coerceIn(220.dp, 460.dp)
    var inputText by remember(conv.id) { mutableStateOf("") }
    var showStickerTray by remember { mutableStateOf(false) }
    var activePackSlug by remember { mutableStateOf("all") }
    var selectedMsgForAction by remember { mutableStateOf<ChatMessage?>(null) }

    val listState = rememberLazyListState()
    val reversedMessages = remember(state.messages) { state.messages.asReversed() }
    val newestMsgId = state.messages.lastOrNull()?.id ?: 0L
    LaunchedEffect(conv.id, newestMsgId) {
        if (reversedMessages.isNotEmpty() && listState.firstVisibleItemIndex <= 3) {
            listState.scrollToItem(0)
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.uploadChatAttachment(uri)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                    containerColor = BbmHeaderDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ) else TopAppBarDefaults.topAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = { vm.closeConversation() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarCircle(
                            name = conv.title,
                            avatarUrl = conv.peer?.avatarUrl,
                            presenceStatus = if (isPrivate) (conv.peer?.effectiveStatus ?: "offline") else null,
                            size = 38.dp,
                            isAnimated = conv.peer?.avatarIsAnimated == true
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            UserBadgesRow(
                                name = conv.title,
                                isVerified = conv.peer?.isVerifiedBadge == true,
                                badgeLabel = conv.peer?.badgeLabel.orEmpty(),
                                isPremium = conv.peer?.isPremium == true,
                                showBadgeLabel = true,
                                fontSizeSp = 15f
                            )
                            val subtitle = when {
                                state.typingUsers.isNotEmpty() -> "${state.typingUsers.joinToString(", ")} sedang mengetik…"
                                isPrivate -> "${conv.peer?.effectiveStatus ?: "offline"} • PIN: ${conv.peer?.pin.orEmpty()}"
                                else -> "Grup BlueMerry"
                            }
                            Text(
                                text = subtitle,
                                fontSize = 11.sp,
                                color = if (isBbm) Color(0xFFD6DCE5) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isPrivate && conv.peer?.activity != null) {
                                ActivityStatusLine(
                                    activity = conv.peer.activity,
                                    userName = conv.peer.displayName,
                                    fullFormat = true
                                )
                            }
                        }
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { vm.sendPing() },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = BmPing,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.padding(end = 8.dp).height(34.dp)
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("PING!", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
            ) {
                if (showStickerTray) {
                    HorizontalDivider()
                    StickerTray(
                        state = state,
                        vm = vm,
                        activePackSlug = activePackSlug,
                        onSelectPack = { activePackSlug = it },
                        onPickSticker = {
                            vm.sendSticker(it)
                            showStickerTray = false
                        }
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showStickerTray = !showStickerTray }) {
                        Icon(
                            Icons.Filled.EmojiEmotions,
                            contentDescription = "Stiker",
                            tint = if (showStickerTray) BmBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { filePicker.launch("*/*") }) {
                        Icon(
                            Icons.Filled.AttachFile,
                            contentDescription = "Lampirkan File",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Tulis pesan...", fontSize = 14.sp) },
                        maxLines = 4,
                        shape = RoundedCornerShape(if (isBbm) 6.dp else 22.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    FilledIconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                vm.sendText(inputText)
                                inputText = ""
                            }
                        },
                        shape = RoundedCornerShape(if (isBbm) 6.dp else 999.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isBbm) BbmBlue else BmBlue
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim", tint = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            reverseLayout = true,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom)
        ) {
            items(reversedMessages, key = { it.id }) { msg ->
                val isMine = msg.senderId == state.me.id
                val isSticker = !msg.recalled && msg.msgType == "sticker" && !msg.stickerAssetUrl.isNullOrBlank()
                val isPing = !msg.recalled && msg.msgType == "ping"

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    if (isSticker) {
                        Column(
                            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                            modifier = Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = { selectedMsgForAction = msg }
                            )
                        ) {
                            if (!isMine && conv.type == "group") {
                                UserBadgesRow(
                                    name = msg.senderName,
                                    isVerified = msg.senderIsVerified,
                                    fontSizeSp = 12f
                                )
                            }
                            AsyncImage(
                                model = msg.stickerAssetUrl,
                                contentDescription = msg.body,
                                modifier = Modifier.size(124.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    } else {
                        val bubbleColor = when {
                            isPing -> Color(0xFFFFE4E6)
                            isBbmDark && isMine -> BbmDarkMineBubble
                            isBbmDark && !isMine -> BbmDarkPeerBubble
                            isBbm && isMine -> BbmMineBubble
                            isBbm && !isMine -> BbmPeerBubble
                            isMine -> BmBlue
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val textColor = when {
                            isPing -> if (isBbm) BbmPingRed else Color(0xFFBE123C)
                            isBbmDark -> Color(0xFFF1F5F9)
                            isBbm && isMine -> Color(0xFF0D1B2A)
                            isMine -> Color.White
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val bubbleBorder = when {
                            isPing && isBbm -> BorderStroke(1.5.dp, BbmPingRed)
                            isBbmDark && isMine -> BorderStroke(1.dp, BbmDarkMineBorder)
                            isBbmDark -> BorderStroke(1.dp, BbmDarkPeerBorder)
                            isBbm && isMine -> BorderStroke(1.dp, BbmMineBorder)
                            isBbm -> BorderStroke(1.dp, BbmPeerBorder)
                            else -> null
                        }
                        Surface(
                            shape = if (isBbm) RoundedCornerShape(6.dp) else RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isMine) 16.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 16.dp
                            ),
                            color = bubbleColor,
                            border = bubbleBorder,
                            tonalElevation = if (isMine || isBbm) 0.dp else 2.dp,
                            modifier = Modifier
                                .widthIn(max = maxBubbleWidth)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { selectedMsgForAction = msg }
                                )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                if (!isMine && conv.type == "group") {
                                    UserBadgesRow(
                                        name = msg.senderName,
                                        isVerified = msg.senderIsVerified,
                                        fontSizeSp = 12f
                                    )
                                    Spacer(Modifier.height(2.dp))
                                }
                                when {
                                    msg.recalled -> {
                                        Text(
                                            "Pesan ditarik kembali",
                                            fontStyle = FontStyle.Italic,
                                            color = textColor.copy(alpha = 0.7f),
                                            fontSize = 13.sp
                                        )
                                    }
                                    isPing -> {
                                        Text(
                                            "⚡ PING!",
                                            color = textColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    msg.attachment != null -> {
                                        val att = msg.attachment
                                        if (att.mimeType.startsWith("image/")) {
                                            AsyncImage(
                                                model = att.downloadUrl,
                                                contentDescription = att.originalName,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 220.dp)
                                                    .clip(RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            if (msg.body.isNotBlank() && msg.body != att.originalName) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(msg.body, color = textColor, fontSize = 14.sp)
                                            }
                                        } else {
                                            Text(
                                                "📎 ${att.originalName} (${att.sizeBytes / 1024} KB)",
                                                color = textColor,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(msg.body, color = textColor, fontSize = 14.sp)
                                    }
                                }
                                if (msg.reactions.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        msg.reactions.forEach { r ->
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color.Black.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    "${r.emoji} ${r.count}",
                                                    fontSize = 11.sp,
                                                    color = textColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                    ) {
                        val timeStr = if (msg.createdAt.length >= 16) msg.createdAt.substring(11, 16) else ""
                        Text(timeStr, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isMine) {
                            Spacer(Modifier.width(4.dp))
                            val recText = if (msg.receiptStatus == "sent") "✓" else msg.receiptStatus
                            if (isBbm && (msg.receiptStatus == "D" || msg.receiptStatus == "R")) {
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = if (msg.receiptStatus == "R") BbmGreenRead else BbmBlue
                                ) {
                                    Text(
                                        text = recText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            } else {
                                val recColor = when (msg.receiptStatus) {
                                    "R" -> BmCyan
                                    "D" -> BmBlue
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Text(recText, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = recColor)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMsgForAction?.let { target ->
        AlertDialog(
            onDismissRequest = { selectedMsgForAction = null },
            title = { Text("Aksi Pesan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("👍", "❤️", "😂", "🔥", "😮").forEach { em ->
                            OutlinedButton(
                                onClick = {
                                    vm.reactToMessage(target.id, em)
                                    selectedMsgForAction = null
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(42.dp)
                            ) { Text(em, fontSize = 18.sp) }
                        }
                    }
                    if (target.senderId == state.me.id && !target.recalled) {
                        TextButton(onClick = {
                            vm.deleteMessage(target.id, "for_everyone")
                            selectedMsgForAction = null
                        }) { Text("Tarik Pesan (Untuk Semua)", color = BmPing) }
                    }
                    TextButton(onClick = {
                        vm.deleteMessage(target.id, "for_me")
                        selectedMsgForAction = null
                    }) { Text("Hapus Untuk Saya") }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMsgForAction = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun StickerTray(
    state: AppUiState,
    vm: BlueMerryViewModel,
    activePackSlug: String,
    onSelectPack: (String) -> Unit,
    onPickSticker: (id.my.bluemerry.nativeapp.data.model.StickerItem) -> Unit
) {
    val visibleStickers = remember(state.stickerPacks, activePackSlug) {
        if (activePackSlug == "all") state.stickerPacks.flatMap { it.stickers }
        else state.stickerPacks.firstOrNull { it.slug == activePackSlug }?.stickers ?: emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = activePackSlug == "all",
                onClick = { onSelectPack("all") },
                label = { Text("Semua", fontSize = 12.sp) }
            )
            state.stickerPacks.forEach { pack ->
                FilterChip(
                    selected = activePackSlug == pack.slug,
                    onClick = { onSelectPack(pack.slug) },
                    label = { Text(pack.name, fontSize = 12.sp) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(76.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(visibleStickers, key = { "${it.id}_${it.code}" }) { st ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onPickSticker(st) }
                        .padding(6.dp)
                ) {
                    AsyncImage(
                        model = vm.api.resolveUrl(st.assetUrl),
                        contentDescription = st.label,
                        modifier = Modifier.size(52.dp),
                        contentScale = ContentScale.Fit
                    )
                    Text(st.label, fontSize = 10.sp, maxLines = 1, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
