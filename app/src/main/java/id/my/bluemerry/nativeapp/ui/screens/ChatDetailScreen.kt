package id.my.bluemerry.nativeapp.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import id.my.bluemerry.nativeapp.data.model.ChatMessage
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.ActivityStatusLine
import id.my.bluemerry.nativeapp.ui.components.AvatarCircle
import id.my.bluemerry.nativeapp.ui.components.ChatMessagesSkeleton
import id.my.bluemerry.nativeapp.ui.components.InteractiveZoomableImage
import id.my.bluemerry.nativeapp.ui.components.UserBadgesRow
import id.my.bluemerry.nativeapp.ui.theme.BbmBlue
import id.my.bluemerry.nativeapp.ui.theme.BbmDarkMineBorder
import id.my.bluemerry.nativeapp.ui.theme.BbmDarkMineBubble
import id.my.bluemerry.nativeapp.ui.theme.BbmDarkPeerBorder
import id.my.bluemerry.nativeapp.ui.theme.BbmDarkPeerBubble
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
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmDark
import id.my.bluemerry.nativeapp.util.VoiceNotePlayer
import id.my.bluemerry.nativeapp.util.VoiceNoteRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val conv = state.activeConversation ?: return
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isPrivate = conv.type == "private"
    val isBbm = LocalIsBbmClassic.current
    val isBbmDark = LocalIsBbmDark.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val maxBubbleWidth = (screenWidthDp * 0.78f).dp.coerceIn(220.dp, 460.dp)

    var inputText by remember(conv.id) { mutableStateOf("") }
    var showStickerTray by remember { mutableStateOf(false) }
    var activePackSlug by remember { mutableStateOf("all") }
    var selectedMsgForAction by remember { mutableStateOf<ChatMessage?>(null) }

    // Voice Note (VN) Recorder & Long-press Send -> VN Mode
    val recorder = remember(context) { VoiceNoteRecorder(context) }
    var vnMode by remember(conv.id) { mutableStateOf(false) }
    var isRecordingVn by remember(conv.id) { mutableStateOf(false) }
    var recordingSeconds by remember(conv.id) { mutableStateOf(0) }
    var waveLevels by remember(conv.id) { mutableStateOf(List(14) { 0.18f }) }

    // Voice Note Playback state
    var playingMsgKey by remember(conv.id) { mutableStateOf<String?>(null) }
    var loadingVnKey by remember(conv.id) { mutableStateOf<String?>(null) }
    var playingProgress by remember(conv.id) { mutableStateOf(0f) }
    var playingElapsedSec by remember(conv.id) { mutableStateOf(0) }

    DisposableEffect(conv.id) {
        onDispose {
            recorder.stopAndDiscard()
            VoiceNotePlayer.stop()
        }
    }

    fun beginVnRecording() {
        showStickerTray = false
        if (recorder.start()) {
            isRecordingVn = true
            recordingSeconds = 0
            waveLevels = List(14) { 0.18f }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            vm.showSnack("Gagal memulai rekaman suara. Pastikan mikrofon tidak sedang dipakai aplikasi lain.")
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vnMode = true
            beginVnRecording()
        } else {
            vm.showSnack("Izin mikrofon diperlukan untuk merekam Voice Note (VN).")
        }
    }

    fun requestAndStartVn() {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            beginVnRecording()
        } else {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Live timer & dynamic waveform while recording VN
    LaunchedEffect(isRecordingVn) {
        while (isRecordingVn) {
            recordingSeconds = recorder.getElapsedSeconds()
            val amp = recorder.getMaxAmplitudeNormalized()
            waveLevels = (waveLevels.drop(1) + amp)
            delay(140L)
        }
    }

    // Live playback progress ticker for Voice Note bubbles
    LaunchedEffect(playingMsgKey) {
        while (playingMsgKey != null) {
            if (!VoiceNotePlayer.isPlaying()) {
                playingMsgKey = null
                playingProgress = 0f
                playingElapsedSec = 0
                break
            }
            playingProgress = VoiceNotePlayer.getProgress()
            playingElapsedSec = VoiceNotePlayer.getCurrentSec()
            delay(120L)
        }
    }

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
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.sendPing()
                        },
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
                if (showStickerTray && !isRecordingVn) {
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

                AnimatedContent(
                    targetState = isRecordingVn,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                    label = "composer_vn_transition"
                ) { recording ->
                    if (recording) {
                        // Interactive Live Voice Note Recording Bar
                        val pulseTransition = rememberInfiniteTransition(label = "vn_pulse")
                        val dotAlpha by pulseTransition.animateFloat(
                            initialValue = 0.35f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
                            label = "vn_dot"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    recorder.stopAndDiscard()
                                    isRecordingVn = false
                                    recordingSeconds = 0
                                }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Batal VN", tint = BmPing)
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = BmPing.copy(alpha = 0.12f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(BmPing.copy(alpha = dotAlpha))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = formatDuration(recordingSeconds),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = BmPing
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Row(
                                        modifier = Modifier.weight(1f).height(24.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        waveLevels.forEach { lvl ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight(lvl.coerceIn(0.18f, 1f))
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(BmPing.copy(alpha = 0.78f))
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.width(8.dp))
                            FilledIconButton(
                                onClick = {
                                    val captured = recorder.stopAndGetFile()
                                    isRecordingVn = false
                                    recordingSeconds = 0
                                    if (captured != null) {
                                        vm.sendVoiceNote(captured.first, captured.second)
                                    } else {
                                        vm.showSnack("Rekaman suara terlalu singkat.")
                                    }
                                },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = BmBlue)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim VN", tint = Color.White)
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (state.voiceSending) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
                            }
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
                                    onValueChange = {
                                        inputText = it
                                        if (it.isNotBlank() && vnMode) vnMode = false
                                    },
                                    placeholder = {
                                        Text(
                                            if (vnMode) "Ketuk Mic utk VN / tahan tombol" else "Tulis pesan... (tahan ➤ utk VN)",
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    maxLines = 4,
                                    shape = RoundedCornerShape(if (isBbm) 6.dp else 22.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))

                                // Interactive Send / VN Morph Button:
                                // Long-press Send button -> morphs into Mic (VN) icon & starts Voice Note recording!
                                val isMicIcon = vnMode && inputText.isBlank()
                                val btnBg = when {
                                    isMicIcon -> BmPing
                                    isBbm -> BbmBlue
                                    else -> BmBlue
                                }
                                Surface(
                                    shape = RoundedCornerShape(if (isBbm) 6.dp else 999.dp),
                                    color = btnBg,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(if (isBbm) 6.dp else 999.dp))
                                        .combinedClickable(
                                            onClick = {
                                                if (isMicIcon) {
                                                    requestAndStartVn()
                                                } else if (inputText.isNotBlank()) {
                                                    vm.sendText(inputText)
                                                    inputText = ""
                                                } else {
                                                    vm.showSnack("Tahan tombol Kirim untuk beralih ke Voice Note (VN)")
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (!isMicIcon) {
                                                    vnMode = true
                                                    requestAndStartVn()
                                                } else {
                                                    vnMode = false
                                                    vm.showSnack("Mode tombol kembali ke Kirim Pesan")
                                                }
                                            }
                                        )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        AnimatedContent(
                                            targetState = isMicIcon,
                                            transitionSpec = {
                                                (scaleIn(tween(180)) + fadeIn(tween(150))) togetherWith
                                                    (scaleOut(tween(140)) + fadeOut(tween(120)))
                                            },
                                            label = "send_vn_icon"
                                        ) { showMic ->
                                            if (showMic) {
                                                Icon(Icons.Filled.Mic, contentDescription = "Voice Note (VN)", tint = Color.White)
                                            } else {
                                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim / Tahan untuk VN", tint = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (state.messagesLoading && state.messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ChatMessagesSkeleton()
            }
        } else {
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
                                            val isVoice = msg.msgType == "voice" || att.mimeType.startsWith("audio/")
                                            when {
                                                isVoice -> {
                                                    val vnKey = "vn_${msg.id}_${att.uploadId}"
                                                    val isThisPlaying = playingMsgKey == vnKey
                                                    val isThisLoading = loadingVnKey == vnKey
                                                    val shownDur = if (isThisPlaying) {
                                                        formatDuration(playingElapsedSec)
                                                    } else if (att.durationSec > 0) {
                                                        formatDuration(att.durationSec)
                                                    } else {
                                                        "VN"
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.widthIn(min = 190.dp, max = maxBubbleWidth - 24.dp)
                                                    ) {
                                                        Surface(
                                                            onClick = {
                                                                if (isThisPlaying) {
                                                                    VoiceNotePlayer.stop()
                                                                    playingMsgKey = null
                                                                    playingProgress = 0f
                                                                    playingElapsedSec = 0
                                                                } else if (!isThisLoading) {
                                                                    scope.launch {
                                                                        loadingVnKey = vnKey
                                                                        val file = vm.api.downloadVoiceNoteToCache(att.downloadUrl, att.uploadId)
                                                                        loadingVnKey = null
                                                                        if (file != null) {
                                                                            val started = VoiceNotePlayer.play(vnKey, file) {
                                                                                playingMsgKey = null
                                                                                playingProgress = 0f
                                                                                playingElapsedSec = 0
                                                                            }
                                                                            if (started) {
                                                                                playingMsgKey = vnKey
                                                                            } else {
                                                                                vm.showSnack("Gagal memutar Voice Note.")
                                                                            }
                                                                        } else {
                                                                            vm.showSnack("Gagal mengunduh audio Voice Note.")
                                                                        }
                                                                    }
                                                                }
                                                            },
                                                            shape = CircleShape,
                                                            color = textColor.copy(alpha = 0.2f),
                                                            modifier = Modifier.size(38.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                when {
                                                                    isThisLoading -> CircularProgressIndicator(
                                                                        modifier = Modifier.size(18.dp),
                                                                        color = textColor,
                                                                        strokeWidth = 2.dp
                                                                    )
                                                                    isThisPlaying -> Icon(
                                                                        Icons.Filled.Stop,
                                                                        contentDescription = "Stop VN",
                                                                        tint = textColor,
                                                                        modifier = Modifier.size(20.dp)
                                                                    )
                                                                    else -> Icon(
                                                                        Icons.Filled.PlayArrow,
                                                                        contentDescription = "Putar VN",
                                                                        tint = textColor,
                                                                        modifier = Modifier.size(22.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Spacer(Modifier.width(10.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    "🎙️ Voice Note",
                                                                    color = textColor,
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Text(
                                                                    shownDur,
                                                                    color = textColor.copy(alpha = 0.85f),
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            }
                                                            Spacer(Modifier.height(5.dp))
                                                            LinearProgressIndicator(
                                                                progress = { if (isThisPlaying) playingProgress else 0f },
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(5.dp)
                                                                    .clip(RoundedCornerShape(999.dp)),
                                                                color = textColor,
                                                                trackColor = textColor.copy(alpha = 0.24f)
                                                            )
                                                        }
                                                    }
                                                }
                                                att.mimeType.startsWith("image/") -> {
                                                    // Long-press / tap for iPhone-vibes frosted blur fullscreen + pinch-to-zoom!
                                                    InteractiveZoomableImage(
                                                        model = att.downloadUrl,
                                                        contentDescription = att.originalName,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 120.dp, max = 230.dp)
                                                            .clip(RoundedCornerShape(10.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                    if (msg.body.isNotBlank() && msg.body != att.originalName) {
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(msg.body, color = textColor, fontSize = 14.sp)
                                                    }
                                                }
                                                else -> {
                                                    Text(
                                                        "📎 ${att.originalName} (${att.sizeBytes / 1024} KB)",
                                                        color = textColor,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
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

private fun formatDuration(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val mins = s / 60
    val secs = s % 60
    return String.format("%02d:%02d", mins, secs)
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
