package id.my.bluemerry.nativeapp.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.theme.BmBlue
import id.my.bluemerry.nativeapp.ui.theme.BmCyan
import id.my.bluemerry.nativeapp.util.GoogleAuthHelper
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(state: AppUiState, vm: BlueMerryViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRegister by remember { mutableStateOf(false) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var captchaAns by remember { mutableStateOf("") }
    var showServerDialog by remember { mutableStateOf(false) }
    var googleBusy by remember { mutableStateOf(false) }

    val captchaBitmap = remember(state.captchaImageData) {
        try {
            val raw = state.captchaImageData
            if (raw.startsWith("data:image/png;base64,", ignoreCase = true) ||
                raw.startsWith("data:image/jpeg;base64,", ignoreCase = true) ||
                raw.startsWith("data:image/webp;base64,", ignoreCase = true)
            ) {
                val b64 = raw.substringAfter("base64,")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun triggerGoogleSignIn() {
        if (googleBusy || state.isBusy) return
        scope.launch {
            googleBusy = true
            val outcome = GoogleAuthHelper.requestGoogleIdToken(context, state.googleWebClientId)
            googleBusy = false
            if (outcome.ok && outcome.idToken.isNotBlank()) {
                vm.loginWithGoogle(outcome.idToken)
            } else if (outcome.error.isNotBlank()) {
                vm.showSnack(outcome.error)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(BmBlue, BmCyan))),
                contentAlignment = Alignment.Center
            ) {
                Text("BM", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 27.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text("BlueMerry Messenger", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "PIN Unik • PING! Klasik • Tema BBM Old",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp)
                    ) {
                        Button(
                            onClick = { isRegister = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isRegister) BmBlue else Color.Transparent,
                                contentColor = if (!isRegister) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp)
                        ) { Text("Masuk", fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = {
                                isRegister = true
                                captchaAns = ""
                                vm.loadCaptcha()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRegister) BmBlue else Color.Transparent,
                                contentColor = if (isRegister) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp)
                        ) { Text("Daftar", fontWeight = FontWeight.Bold) }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Google Sign-In / Register Button
                    OutlinedButton(
                        onClick = { triggerGoogleSignIn() },
                        enabled = !state.isBusy && !googleBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        if (googleBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Menghubungkan ke Google...", fontSize = 13.sp)
                        } else {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White,
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                if (isRegister) "Daftar Cepat dengan Google" else "Masuk dengan Google",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            if (isRegister) "  atau daftar manual  " else "  atau PIN / Email  ",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))

                    if (!isRegister) {
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = { identifier = it },
                            label = { Text("Email atau PIN") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Kata Sandi") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { vm.login(identifier, password) },
                            enabled = !state.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (state.isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Masuk ke BlueMerry", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Nama Tampilan") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Kata Sandi (min. 8 karakter)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (state.captchaMode != "off") {
                            Spacer(Modifier.height(10.dp))
                            if (state.captchaMode == "image") {
                                Text(
                                    "Verifikasi Anti-Bot (Captcha Gambar)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(66.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFEEF5FF))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            captchaBitmap != null -> {
                                                Image(
                                                    bitmap = captchaBitmap,
                                                    contentDescription = "Captcha Gambar",
                                                    modifier = Modifier.fillMaxSize().padding(4.dp),
                                                    contentScale = ContentScale.Fit
                                                )
                                            }
                                            state.captchaImageUrl.isNotBlank() -> {
                                                AsyncImage(
                                                    model = state.captchaImageUrl,
                                                    contentDescription = "Captcha Gambar",
                                                    modifier = Modifier.fillMaxSize().padding(4.dp),
                                                    contentScale = ContentScale.Fit
                                                )
                                            }
                                            else -> {
                                                Text("Memuat captcha...", fontSize = 12.sp, color = Color(0xFF475569))
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            captchaAns = ""
                                            vm.loadCaptcha()
                                        },
                                        modifier = Modifier.height(66.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Ganti Captcha")
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = captchaAns,
                                    onValueChange = { captchaAns = it.uppercase().take(8) },
                                    label = { Text("Ketik 5 karakter pada gambar") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (state.captchaQuestion.isNotBlank()) {
                                OutlinedTextField(
                                    value = captchaAns,
                                    onValueChange = { captchaAns = it },
                                    label = { Text(state.captchaQuestion) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { vm.register(displayName, email, username, password, captchaAns) },
                            enabled = !state.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (state.isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Buat Akun & Dapatkan PIN", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            TextButton(onClick = { showServerDialog = true }) {
                Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Server & Google OAuth: ${state.serverUrl}", fontSize = 12.sp)
            }
        }
    }

    if (showServerDialog) {
        var urlInput by remember { mutableStateOf(state.serverUrl) }
        var googleIdInput by remember { mutableStateOf(state.googleWebClientId) }
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = { Text("Pengaturan Server & Google") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("URL Server (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = googleIdInput,
                        onValueChange = { googleIdInput = it },
                        label = { Text("Google Web Client ID (Opsional)") },
                        placeholder = { Text("xxxx.apps.googleusercontent.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateServerUrl(urlInput)
                    vm.updateGoogleWebClientId(googleIdInput)
                    showServerDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) { Text("Batal") }
            }
        )
    }
}
