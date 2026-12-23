package com.slowmotion.editor

import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.media3.ui.PlayerView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.MediaItem
import androidx.compose.ui.viewinterop.AndroidView
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF10111A)
private val SurfaceDark = Color(0xFF1B1D2A)
private val Purple = Color(0xFF9B5CFF)
private val Cyan = Color(0xFF19D5E8)
private val Muted = Color(0xFF9A9BAF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SloWMotionApp() }
    }
}

@Composable
private fun SloWMotionApp() {
    var selectedTab by remember { mutableStateOf(0) }
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> selectedVideo = uri }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            background = Background,
            surface = SurfaceDark
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = Color(0xCC171A2B), contentColor = Color.White) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                        label = { Text("Проекты") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.VideoLibrary, contentDescription = null) },
                        label = { Text("Монтаж") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                        label = { Text("AI Studio") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                        label = { Text("Профиль") }
                    )
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> ProjectsScreen(
                    modifier = Modifier.padding(padding),
                    hasVideo = selectedVideo != null,
                    onImport = { videoPicker.launch("video/*") }
                )
                1 -> EditorScreen(Modifier.padding(padding), selectedVideo)
                2 -> AiScreen(Modifier.padding(padding))
                else -> ProfileScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun ProjectsScreen(modifier: Modifier, hasVideo: Boolean, onImport: () -> Unit) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 28.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(44.dp).background(
                        Brush.linearGradient(listOf(Purple, Color(0xFF554BFF), Cyan)),
                        RoundedCornerShape(14.dp)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("K", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("KADRIO", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("CREATE IN MOTION", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                }
            }
        }
        item {
            Box(
                modifier = Modifier.fillMaxWidth().glassSurface(RoundedCornerShape(24.dp)).padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("CREATE WITHOUT LIMITS", color = Color(0xFFD8CCFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Идеи превращаются\nв видео.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
                    Text("Монтаж, эффекты и искусственный интеллект — в одном месте.", color = Color(0xFFE0DCEF), fontSize = 13.sp)
                    Button(onClick = onImport, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF39256D))) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Новый проект")
                    }
                }
            }
        }
        item {
            Text("Мои проекты", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            if (hasVideo) {
                ProjectCard("Новый видеопроект", "Видео импортировано • Черновик")
            } else {
                Box(
                    Modifier.fillMaxWidth().glassSurface(RoundedCornerShape(18.dp)).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Purple, modifier = Modifier.size(34.dp))
                        Text("Пока здесь пусто", color = Color.White, fontWeight = FontWeight.Medium)
                        Text("Импортируй первое видео и начни монтаж", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Text("Инструменты AI", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureTile("AI-субтитры", "Скоро", Modifier.weight(1f))
                FeatureTile("Умные эффекты", "Скоро", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProjectCard(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).background(Color(0xFF34304C), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Purple)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = Color.White, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FeatureTile(title: String, status: String, modifier: Modifier) {
    Column(modifier.background(SurfaceDark, RoundedCornerShape(16.dp)).padding(14.dp)) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Purple)
        Spacer(Modifier.height(10.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
        Text(status, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun EditorScreen(modifier: Modifier, video: Uri?) {
    val context = LocalContext.current
    val player = remember(video) {
        video?.let {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(it))
                prepare()
                playWhenReady = false
            }
        }
    }
    var playheadMs by remember(video) { mutableLongStateOf(0L) }
    var durationMs by remember(video) { mutableLongStateOf(0L) }
    var trimStartMs by remember(video) { mutableLongStateOf(0L) }
    var trimEndMs by remember(video) { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        onDispose { player?.release() }
    }

    LaunchedEffect(player) {
        while (player != null) {
            val actualDuration = player.duration.takeIf { it > 0L && it < Long.MAX_VALUE } ?: 0L
            if (actualDuration > 0L) {
                if (durationMs == 0L) {
                    durationMs = actualDuration
                    trimEndMs = actualDuration
                }
                if (player.isPlaying && player.currentPosition >= trimEndMs && trimEndMs > trimStartMs) {
                    player.pause()
                    player.seekTo(trimStartMs)
                }
                playheadMs = player.currentPosition.coerceAtLeast(0L)
            }
            delay(150)
        }
    }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Монтаж", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = true
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    }
                },
                modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black, RoundedCornerShape(20.dp))
            )
            Column(
                Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ОБРЕЗКА", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Начало  ${formatTime(trimStartMs)}", color = Color.White, fontSize = 12.sp)
                    Text("Конец  ${formatTime(trimEndMs)}", color = Color.White, fontSize = 12.sp)
                }
                Text("Начало фрагмента", color = Muted, fontSize = 11.sp)
                Slider(
                    value = trimStartMs.toFloat(),
                    onValueChange = { value ->
                        trimStartMs = value.toLong().coerceIn(0L, (trimEndMs - 500L).coerceAtLeast(0L))
                        if (playheadMs < trimStartMs) {
                            player.seekTo(trimStartMs)
                            playheadMs = trimStartMs
                        }
                    },
                    valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                    enabled = durationMs > 0L && trimEndMs > 500L,
                    colors = SliderDefaults.colors(thumbColor = Purple, activeTrackColor = Purple)
                )
                Text("Конец фрагмента", color = Muted, fontSize = 11.sp)
                Slider(
                    value = trimEndMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                    onValueChange = { value ->
                        trimEndMs = value.toLong().coerceIn((trimStartMs + 500L).coerceAtMost(durationMs), durationMs)
                        if (playheadMs > trimEndMs) {
                            player.seekTo(trimEndMs)
                            playheadMs = trimEndMs
                        }
                    },
                    valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                    enabled = durationMs > 0L,
                    colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Cyan)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Позиция: ${formatTime(playheadMs)}", color = Muted, fontSize = 11.sp)
                    Text("Фрагмент: ${formatTime((trimEndMs - trimStartMs).coerceAtLeast(0L))}", color = Color.White, fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            trimStartMs = playheadMs.coerceIn(0L, (trimEndMs - 500L).coerceAtLeast(0L))
                        },
                        modifier = Modifier.weight(1f),
                        enabled = durationMs > 0L
                    ) {
                        Text("Задать начало", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            trimEndMs = playheadMs.coerceIn((trimStartMs + 500L).coerceAtMost(durationMs), durationMs)
                        },
                        modifier = Modifier.weight(1f),
                        enabled = durationMs > 0L
                    ) {
                        Text("Задать конец", fontSize = 11.sp)
                    }
                }
                Button(
                    onClick = {
                        if (player.currentPosition < trimStartMs || player.currentPosition >= trimEndMs) {
                            player.seekTo(trimStartMs)
                        }
                        player.play()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = durationMs > 0L && trimEndMs > trimStartMs
                ) {
                    Icon(Icons.Default.ContentCut, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Просмотреть фрагмент")
                }
            }
        } else {
            Box(
                Modifier.fillMaxWidth().weight(1f).background(SurfaceDark, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("Выбери видео в разделе «Проекты»", color = Muted)
            }
            Text("Добавь видео, чтобы начать обрезку", color = Muted)
        }
    }
}

private fun formatTime(timeMs: Long): String {
    val totalSeconds = (timeMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}

@Composable
private fun AiScreen(modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("AI Studio", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Инструменты искусственного интеллекта", color = Muted)
        listOf("Автоматические субтитры", "Удаление фона", "Улучшение качества", "AI-генерация видео", "Умный монтаж").forEach {
            Row(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(14.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Purple)
                Spacer(Modifier.width(12.dp))
                Text(it, color = Color.White, modifier = Modifier.weight(1f))
                Text("Скоро", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ProfileScreen(modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Профиль", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("KADRIO • Версия 0.1.0", color = Muted)
        Text("CREATE IN MOTION", color = Cyan)
    }
}


private fun Modifier.glassSurface(shape: RoundedCornerShape): Modifier = this
    .background(
        Color(0xCC202231),
        shape
    )
    .border(
        1.dp,
        Color(0x337F8CFF),
        shape
    )
