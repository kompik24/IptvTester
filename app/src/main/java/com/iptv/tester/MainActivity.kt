package com.iptv.tester

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IptvTesterTheme {
                MainScreen(viewModel)
            }
        }
    }
}

@Composable
fun IptvTesterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF4A7CFF),
            background = Color(0xFF0F1117),
            surface = Color(0xFF1A1D27),
            onPrimary = Color.White,
            onBackground = Color(0xFFE0E0E0),
            onSurface = Color(0xFFE0E0E0)
        ),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel) {
    val context = LocalContext.current
    var urlText by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val text = stream.bufferedReader().readText()
                vm.loadFromText(text)
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Ошибка чтения файла: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("IPTV Tester", color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1D27)
                ),
                actions = {
                    if (vm.okCount > 0) {
                        IconButton(onClick = {
                            val m3u = vm.exportWorking() ?: return@IconButton
                            shareM3u(context, m3u)
                        }) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Экспорт рабочих",
                                tint = Color(0xFF2ECC71)
                            )
                        }
                    }
                }
            )
        },
        containerColor = Color(0xFF0F1117)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp)
        ) {
            // Player
            vm.playingChannel.value?.let { ch ->
                PlayerScreen(channel = ch, onClose = { vm.stopPlayer() })
                Spacer(Modifier.height(8.dp))
            }

            // Input panel
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1D27)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        placeholder = { Text("URL плейлиста (http://.../playlist.m3u)", color = Color.Gray) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF4A7CFF),
                            unfocusedBorderColor = Color(0xFF3A3D4A),
                            cursorColor = Color(0xFF4A7CFF)
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { vm.loadFromUrl(urlText) },
                            enabled = !vm.isLoading.value,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (vm.isLoading.value) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("URL")
                            }
                        }
                        OutlinedButton(
                            onClick = { filePicker.launch("*/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Файл")
                        }
                        if (vm.isCheckingAll.value) {
                            Button(
                                onClick = { vm.stopCheckAll() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE74C3C)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Стоп")
                            }
                        } else {
                            Button(
                                onClick = { vm.checkAll() },
                                enabled = vm.channels.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2D3A)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Проверить")
                            }
                        }
                    }
                    if (vm.okCount > 0) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val m3u = vm.exportWorking() ?: return@Button
                                shareM3u(context, m3u)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27AE60)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Экспорт рабочих (${vm.okCount})")
                        }
                    }
                }
            }

            // Error
            vm.errorMessage.value?.let { msg ->
                Spacer(Modifier.height(8.dp))
                Text(msg, color = Color(0xFFE74C3C), fontSize = 13.sp)
            }

            // Stats + search
            if (vm.channels.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatChip("Всего: ${vm.totalCount}")
                    StatChip("OK: ${vm.okCount}", Color(0xFF2ECC71))
                    StatChip("FAIL: ${vm.failCount}", Color(0xFFE74C3C))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = vm.searchQuery.value,
                    onValueChange = { vm.searchQuery.value = it },
                    placeholder = { Text("Поиск канала...", color = Color.Gray) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF4A7CFF),
                        unfocusedBorderColor = Color(0xFF3A3D4A)
                    )
                )
            }

            // Channel list
            Spacer(Modifier.height(8.dp))
            if (vm.channels.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Загрузите плейлист, чтобы начать", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(vm.filteredChannels, key = { it.id }) { channel ->
                        ChannelItem(
                            channel = channel,
                            onPlay = { vm.play(channel) },
                            onCheck = { vm.checkOne(channel) }
                        )
                    }
                }
            }

            // Log (compact)
            if (vm.logMessages.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = vm.logMessages.take(3).joinToString("\n"),
                    color = Color(0xFF888888),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF12141C), RoundedCornerShape(6.dp))
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
fun StatChip(text: String, color: Color = Color(0xFFAAAAAA)) {
    Surface(
        color = Color(0xFF12141C),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun ChannelItem(
    channel: Channel,
    onPlay: () -> Unit,
    onCheck: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1D27)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (channel.group.isNotBlank()) {
                    Text(
                        text = channel.group,
                        color = Color(0xFF888888),
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            StatusBadge(channel.status)

            Spacer(Modifier.width(6.dp))

            IconButton(onClick = onCheck, modifier = Modifier.size(36.dp)) {
                if (channel.status == Channel.Status.WAIT) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFFF1C40F)
                    )
                } else {
                    Icon(Icons.Default.CheckCircle, "Проверить", tint = Color(0xFFAAAAAA), modifier = Modifier.size(20.dp))
                }
            }
            IconButton(onClick = onPlay, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.PlayArrow, "Смотреть", tint = Color(0xFF4A7CFF), modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
fun StatusBadge(status: Channel.Status) {
    val (text, bg, fg) = when (status) {
        Channel.Status.OK -> Triple("OK", Color(0xFF1A3A2A), Color(0xFF2ECC71))
        Channel.Status.FAIL -> Triple("FAIL", Color(0xFF3A1A1A), Color(0xFFE74C3C))
        Channel.Status.WAIT -> Triple("...", Color(0xFF2A2A1A), Color(0xFFF1C40F))
        Channel.Status.NONE -> Triple("—", Color(0xFF222222), Color(0xFF666666))
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

fun shareM3u(context: android.content.Context, content: String) {
    try {
        val file = File(context.cacheDir, "working_channels.m3u")
        file.writeText(content)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/x-mpegurl"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Working IPTV channels")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Экспорт рабочих каналов"))
    } catch (e: Exception) {
        Toast.makeText(context, "Ошибка экспорта: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
