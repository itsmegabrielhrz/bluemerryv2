package id.my.bluemerry.nativeapp.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import id.my.bluemerry.nativeapp.data.model.QrisConfig
import id.my.bluemerry.nativeapp.data.model.ShopPurchase
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.FeedCardsSkeleton
import id.my.bluemerry.nativeapp.ui.components.InteractiveZoomableImage
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.BmBlue
import id.my.bluemerry.nativeapp.ui.theme.BmGold
import id.my.bluemerry.nativeapp.ui.theme.BmOnline
import id.my.bluemerry.nativeapp.ui.theme.BmPing
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private fun formatCurrency(amount: Double, currency: String = "IDR"): String {
    val n = amount.roundToLong()
    return if (currency.equals("IDR", ignoreCase = true)) {
        val nf = NumberFormat.getNumberInstance(Locale("id", "ID"))
        "Rp ${nf.format(n)}"
    } else {
        "$n $currency"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(state: AppUiState, vm: BlueMerryViewModel) {
    var selectedFilter by remember { mutableStateOf("all") }

    val filteredItems = remember(state.shopItems, selectedFilter) {
        when (selectedFilter) {
            "premium" -> state.shopItems.filter { it.itemType == "premium" }
            "sticker_pack" -> state.shopItems.filter { it.itemType == "sticker_pack" }
            "other" -> state.shopItems.filter { it.itemType != "premium" && it.itemType != "sticker_pack" }
            else -> state.shopItems
        }
    }

    val isBbm = LocalIsBbmClassic.current
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            navigationIcon = {
                IconButton(onClick = { vm.closeShopScreen() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            },
            title = { Text("Digital Shop & QRIS", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = { vm.refreshShop() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Segarkan")
                }
            }
        )

        if (state.shopLoading && state.shopItems.isEmpty()) {
            FeedCardsSkeleton(count = 4)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // QRIS Info Banner
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BmBlue.copy(alpha = 0.4f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = BmBlue,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Pembayaran QRIS (${state.qrisConfig.merchantName})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    "Mendukung DANA, GoPay, OVO, ShopeePay & semua Mobile Banking. Dilengkapi kode unik 3 digit & upload bukti langsung.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Category Filter Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "Semua",
                            "premium" to "👑 Premium",
                            "sticker_pack" to "🎨 Stiker",
                            "other" to "🏅 Badge & Tema"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                }

                // Shop Catalog Items
                items(filteredItems, key = { it.id }) { item ->
                    val isPrem = item.itemType == "premium"
                    val pend = item.pendingPurchase

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = if (isPrem) BorderStroke(1.3.dp, BmGold.copy(alpha = 0.7f)) else null,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    AsyncImage(
                                        model = item.previewUrl,
                                        contentDescription = item.name,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = (if (isPrem) "👑 " else "") + item.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = if (item.isFree) "Gratis" else formatCurrency(item.priceAmount, item.currency),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = if (item.isFree) BmOnline else (if (isPrem) BmGold else BmBlue)
                                    )
                                }
                            }

                            if (item.description.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = item.description,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            when {
                                item.owned -> {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = BmOnline.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            "✅ Sudah Dimiliki",
                                            color = BmOnline,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                pend != null -> {
                                    Button(
                                        onClick = { vm.openQrisPayment(pend) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            if (pend.hasProof) "⏳ Menunggu Verifikasi (Lihat Bukti)"
                                            else "💳 Lanjutkan Bayar QRIS",
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { vm.buyShopItem(item.id) },
                                        enabled = !state.shopLoading,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            if (item.isFree) "Klaim Gratis" else "💳 Beli via QRIS",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Order & Payment History
                if (state.shopPurchases.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "🧾 Riwayat Pesanan & Pembayaran QRIS",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    items(state.shopPurchases, key = { "purch_${it.id}" }) { p ->
                        val (stLabel, stColor) = when {
                            p.status == "paid" -> "✅ Lunas" to BmOnline
                            p.status == "failed" -> "❌ Ditolak" to BmPing
                            p.status == "refunded" -> "↩️ Refund" to MaterialTheme.colorScheme.onSurfaceVariant
                            p.hasProof -> "⏳ Bukti Terkirim — Menunggu Admin" to BmGold
                            else -> "💳 Menunggu Pembayaran QRIS" to BmBlue
                        }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        p.itemName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = stColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            stLabel,
                                            color = stColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                val totalFmt = formatCurrency(p.totalAmount, p.currency)
                                Text(
                                    "Ref: ${p.gatewayRef.ifBlank { "#${p.id}" }} • Total: $totalFmt" +
                                        if (p.uniqueCode > 0) " (kode unik +${p.uniqueCode})" else "",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (p.adminNote.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Catatan Admin: ${p.adminNote}",
                                        fontSize = 12.sp,
                                        color = BmPing
                                    )
                                }
                                if (p.status == "pending" || p.status == "failed") {
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = { vm.openQrisPayment(p) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            when {
                                                p.status == "failed" -> "📤 Upload Ulang Bukti"
                                                p.hasProof -> "🖼️ Lihat / Ganti Bukti"
                                                else -> "💳 Bayar QRIS & Upload Bukti"
                                            },
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Native QRIS Checkout & Proof Upload Dialog
    state.activeQrisPurchase?.let { purchase ->
        QrisPaymentDialog(
            purchase = purchase,
            qris = state.qrisConfig,
            defaultPayerName = purchase.payerName.ifBlank { state.me.displayName },
            uploading = state.proofUploading,
            onDismiss = { vm.closeQrisPayment() },
            onSaveQris = { vm.saveQrisToGallery() },
            onCopyAmount = { amt -> vm.showSnack("Nominal $amt disalin!") },
            onSubmitProof = { uri, payerName, payerNote ->
                vm.submitQrisProof(purchase.id, uri, payerName, payerNote)
            }
        )
    }
}

@Composable
private fun QrisPaymentDialog(
    purchase: ShopPurchase,
    qris: QrisConfig,
    defaultPayerName: String,
    uploading: Boolean,
    onDismiss: () -> Unit,
    onSaveQris: () -> Unit,
    onCopyAmount: (String) -> Unit,
    onSubmitProof: (Uri, String, String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var payerName by remember(purchase.id) { mutableStateOf(defaultPayerName) }
    var payerNote by remember(purchase.id) { mutableStateOf(purchase.payerNote) }
    var pickedProofUri by remember(purchase.id) { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) pickedProofUri = uri
    }

    val totalLong = purchase.totalAmount.roundToLong()
    val totalFmt = formatCurrency(purchase.totalAmount, purchase.currency)
    val baseFmt = formatCurrency(purchase.amount, purchase.currency)

    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    Dialog(
        onDismissRequest = { if (!uploading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 14.dp, vertical = 16.dp)
                .heightIn(max = maxDialogHeight),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    "💳 Pembayaran QRIS",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Text(
                    purchase.itemName,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                // QRIS Image Card (white background so QR scanner reads cleanly even in dark mode)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        InteractiveZoomableImage(
                            model = qris.imageUrl,
                            contentDescription = "QRIS ${qris.merchantName}",
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .heightIn(min = 200.dp, max = 310.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${qris.merchantName} • NMID: ${qris.nmid}",
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onSaveQris,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = BmBlue)
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan QRIS ke Galeri", fontSize = 12.sp, color = BmBlue)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Exact Amount + Unique Code Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (purchase.uniqueCode > 0) "Total Transfer Persis ($baseFmt + kode unik ${purchase.uniqueCode})"
                                    else "Total Transfer",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    totalFmt,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BmBlue
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(totalLong.toString()))
                                    onCopyAmount(totalLong.toString())
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Salin", fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Ref: ${purchase.gatewayRef.ifBlank { "#${purchase.id}" }}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (qris.instructions.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(qris.instructions, fontSize = 12.sp)
                        }
                    }
                }

                // Existing uploaded proof preview (if already submitted)
                if (purchase.hasProof && !purchase.proofUrl.isNullOrBlank() && pickedProofUri == null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BmGold.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "⏳ Bukti transfer sudah diunggah (menunggu verifikasi Admin)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BmGold
                            )
                            Spacer(Modifier.height(6.dp))
                            AsyncImage(
                                model = purchase.proofUrl,
                                contentDescription = "Bukti Transfer",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 170.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))

                // Upload Proof Form
                Text("📤 Konfirmasi & Upload Bukti Transfer", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = payerName,
                    onValueChange = { payerName = it },
                    label = { Text("Nama Pengirim / Akun E-Wallet") },
                    placeholder = { Text("Misal: Budi / Dana 0812xxx") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = payerNote,
                    onValueChange = { payerNote = it },
                    label = { Text("Catatan (Opsional)") },
                    placeholder = { Text("Misal: Sudah transfer via GoPay") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (pickedProofUri != null) "Ganti Screenshot Bukti Transfer"
                        else "Pilih Screenshot Bukti Transfer (Galeri)"
                    )
                }

                pickedProofUri?.let { localUri ->
                    Spacer(Modifier.height(8.dp))
                    AsyncImage(
                        model = localUri,
                        contentDescription = "Pratinjau Bukti Transfer",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !uploading) {
                        Text("Tutup")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val uri = pickedProofUri
                            if (uri != null) {
                                onSubmitProof(uri, payerName, payerNote)
                            }
                        },
                        enabled = !uploading && pickedProofUri != null,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (uploading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Mengunggah...")
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kirim Bukti ke Admin", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
