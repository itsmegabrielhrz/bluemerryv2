package id.my.bluemerry.nativeapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.my.bluemerry.nativeapp.ui.AppUiState
import id.my.bluemerry.nativeapp.ui.BlueMerryViewModel
import id.my.bluemerry.nativeapp.ui.components.ChatListSkeleton
import id.my.bluemerry.nativeapp.ui.theme.BbmHeaderDark
import id.my.bluemerry.nativeapp.ui.theme.LocalIsBbmClassic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(state: AppUiState, vm: BlueMerryViewModel) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var joinToken by remember { mutableStateOf("") }

    val isBbm = LocalIsBbmClassic.current
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = if (isBbm) TopAppBarDefaults.topAppBarColors(
                containerColor = BbmHeaderDark,
                titleContentColor = Color.White,
                actionIconContentColor = Color.White
            ) else TopAppBarDefaults.topAppBarColors(),
            title = { Text("Grup", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Buat Grup")
                }
                IconButton(onClick = { vm.refreshGroups() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Segarkan")
                }
            }
        )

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
                        Text("Gabung via Token Undangan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = joinToken,
                                onValueChange = { joinToken = it },
                                placeholder = { Text("Token atau bluemerry://group/...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                if (joinToken.isNotBlank()) {
                                    vm.joinGroup(token = joinToken)
                                    joinToken = ""
                                }
                            }) { Text("Gabung") }
                        }
                    }
                }
            }

            item {
                Text("Grup Saya (${state.myGroups.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            if (state.groupsLoading && state.myGroups.isEmpty() && state.discoverGroups.isEmpty()) {
                item {
                    Box(modifier = Modifier.height(300.dp)) {
                        ChatListSkeleton(count = 4)
                    }
                }
            }

            items(state.myGroups, key = { "my_${it.id}" }) { g ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                "${g.memberCount} anggota • ${g.visibility} • ${g.myRole}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = { vm.openGroupChat(g) }) {
                            Text("Buka Chat")
                        }
                    }
                }
            }

            if (state.discoverGroups.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Jelajahi Grup Publik", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                items(state.discoverGroups, key = { "disc_${it.id}" }) { g ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(g.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "${g.memberCount} anggota • ${g.visibility}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { vm.joinGroup(groupId = g.id) }) {
                                Text(if (g.visibility == "public") "Gabung" else "Minta Gabung")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var grpName by remember { mutableStateOf("") }
        var grpVis by remember { mutableStateOf("private") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Buat Grup Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grpName,
                        onValueChange = { grpName = it },
                        label = { Text("Nama Grup") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("private" to "Privat", "public" to "Publik").forEach { (v, lbl) ->
                            FilterChip(
                                selected = grpVis == v,
                                onClick = { grpVis = v },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (grpName.isNotBlank()) {
                        vm.createGroup(grpName, grpVis)
                        showCreateDialog = false
                    }
                }) { Text("Buat") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal") }
            }
        )
    }
}
