package com.slowmotion.editor

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.delay

private val Background = Color(0xFF10111A)
private val SurfaceDark = Color(0xFF1B1D2A)
private val Purple = Color(0xFF9B5CFF)
private val Cyan = Color(0xFF19D5E8)
private val Muted = Color(0xFF9A9BAF)

internal data class TimelineClip(
    val id: Long,
    val uri: Uri,
    val name: String,
    val sourceStartMs: Long = 0L,
    val sourceEndMs: Long = 0L
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KadrioApp() }
    }
}

@Composable
private fun KadrioApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val clips = remember {
        mutableStateListOf<TimelineClip>().apply { addAll(ProjectStore.load(context)) }
    }
    var selectedClipId by remember { mutableStateOf(clips.firstOrNull()?.id) }
    var nextClipId by remember { mutableLongStateOf((clips.maxOfOrNull { it.id } ?: 0L) + 1L) }

    LaunchedEffect(clips.toList()) {
        ProjectStore.save(context, clips.toList())
    }

    val importVideos = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        uris.forEach { uri ->
            val clip = TimelineClip(
                id = nextClipId++,
                uri = uri,
                name = uri.lastPathSegment?.substringAfterLast('/')?.take(24) ?: "Видео ${clips.size + 1}"
            )
            clips.add(clip)
            if (selectedClipId == null) selectedClipId = clip.id
        }
        if (uris.isNotEmpty()) selectedTab = 1
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Background, surface = SurfaceDark)) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF171A2B), contentColor = Color.White) {
                    NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.Folder, null) }, label = { Text("Проекты") })
                    NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.VideoLibrary, null) }, label = { Text("Монтаж") })
                    NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.AutoAwesome, null) }, label = { Text("AI Studio") })
                    NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.Person, null) }, label = { Text("Профиль") })
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> ProjectsScreen(Modifier.padding(padding), clips.isNotEmpty()) { importVideos.launch(arrayOf("video/*")) }
                1 -> EditorScreen(
                    Modifier.padding(padding),
                    clips = clips,
                    selectedClipId = selectedClipId,
                    onSelectClip = { selectedClipId = it },
                    onImport = { importVideos.launch(arrayOf("video/*")) },
                    onDelete = { id ->
                        val index = clips.indexOfFirst { it.id == id }
                        if (index >= 0) {
                            clips.removeAt(index)
                            selectedClipId = clips.getOrNull(index.coerceAtMost(clips.lastIndex))?.id
                        }
                    },
                    onSplit = { id, position, trimStart, trimEnd ->
                        val index = clips.indexOfFirst { it.id == id }
                        if (index >= 0) {
                            val clip = clips[index]
                            val actualStart = if (clip.sourceEndMs > 0L) clip.sourceStartMs else trimStart
                            val actualEnd = if (clip.sourceEndMs > 0L) clip.sourceEndMs else trimEnd
                            if (position > actualStart + 500L && position < actualEnd - 500L) {
                                clips[index] = clip.copy(sourceStartMs = actualStart, sourceEndMs = position)
                                clips.add(index + 1, clip.copy(id = nextClipId++, sourceStartMs = position, sourceEndMs = actualEnd))
                                selectedClipId = clips[index + 1].id
                            }
                        }
                    },
                    onMove = { id, direction ->
                        val index = clips.indexOfFirst { it.id == id }
                        val target = index + direction
                        if (index >= 0 && target in clips.indices) {
                            val item = clips.removeAt(index)
                            clips.add(target, item)
                        }
                    },
                    onTrim = { id, start, end ->
                        val index = clips.indexOfFirst { it.id == id }
                        if (index >= 0) clips[index] = clips[index].copy(sourceStartMs = start, sourceEndMs = end)
                    }
                )
                2 -> AiScreen(Modifier.padding(padding))
                else -> ProfileScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun ProjectsScreen(modifier: Modifier, hasClips: Boolean, onImport: () -> Unit) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(top = 28.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).background(Brush.linearGradient(listOf(Purple, Color(0xFF554BFF), Cyan)), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Text("K", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("KADRIO", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("CREATE IN MOTION", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().glassSurface(RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("CREATE WITHOUT LIMITS", color = Color(0xFFD8CCFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Идеи превращаются\nв видео.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
                Text("Монтаж, эффекты и искусственный интеллект — в одном месте.", color = Color(0xFFE0DCEF), fontSize = 13.sp)
                Button(onClick = onImport) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Новый проект") }
            }
        }
        item {
            Text("Мои проекты", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            if (hasClips) ProjectCard("Новый проект KADRIO", "Материалы добавлены • Черновик")
            else EmptyCard("Пока здесь пусто", "Импортируй видео и начни монтаж")
        }
        item {
            Text("Инструменты AI", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureTile("AI-субтитры", "В разработке", Modifier.weight(1f))
                FeatureTile("Умные эффекты", "В разработке", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun EditorScreen(
    modifier: Modifier,
    clips: List<TimelineClip>,
    selectedClipId: Long?,
    onSelectClip: (Long) -> Unit,
    onImport: () -> Unit,
    onDelete: (Long) -> Unit,
    onSplit: (Long, Long, Long, Long) -> Unit,
    onMove: (Long, Int) -> Unit,
    onTrim: (Long, Long, Long) -> Unit
) {
    val context = LocalContext.current
    val selected = clips.firstOrNull { it.id == selectedClipId }
    val player = remember(selected?.id) {
        selected?.let { clip ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(clip.uri))
                prepare()
                playWhenReady = false
            }
        }
    }
    var durationMs by remember(selected?.id) { mutableLongStateOf(0L) }
    var playheadMs by remember(selected?.id) { mutableLongStateOf(0L) }
    var trimStartMs by remember(selected?.id) { mutableLongStateOf(selected?.sourceStartMs ?: 0L) }
    var trimEndMs by remember(selected?.id) { mutableLongStateOf(selected?.sourceEndMs ?: 0L) }

    DisposableEffect(player) { onDispose { player?.release() } }
    LaunchedEffect(player, selected?.id) {
        while (player != null) {
            val d = player.duration.takeIf { it > 0L && it < Long.MAX_VALUE } ?: 0L
            if (d > 0L) {
                durationMs = d
                if (trimEndMs == 0L || trimEndMs > d) {
                    trimEndMs = selected?.sourceEndMs?.takeIf { it in 1..d } ?: d
                }
                if (player.isPlaying && player.currentPosition >= trimEndMs && trimEndMs > trimStartMs) {
                    player.pause()
                    player.seekTo(trimStartMs)
                }
                playheadMs = player.currentPosition.coerceAtLeast(0L)
            }
            delay(120)
        }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Монтаж", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("KADRIO EDITOR", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
            }
            OutlinedButton(onClick = onImport) { Icon(Icons.Default.Add, null); Text("Добавить") }
        }

        if (player != null) {
            AndroidView(
                factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = true; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING) } },
                update = { it.player = player },
                modifier = Modifier.fillMaxWidth().height(205.dp).background(Color.Black, RoundedCornerShape(18.dp))
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(playheadMs), color = Color.White, fontSize = 12.sp)
                Text(formatTime(durationMs), color = Muted, fontSize = 12.sp)
            }
            Slider(
                value = playheadMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                onValueChange = { value -> playheadMs = value.toLong(); player.seekTo(playheadMs) },
                valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                enabled = durationMs > 0L,
                colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Purple)
            )
        } else {
            EmptyCard("Добавь видео", "Импортируй один или несколько роликов, чтобы собрать монтаж")
        }

        Column(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("ТАЙМЛАЙН", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${clips.size} клипов", color = Muted, fontSize = 11.sp)
            }
            if (clips.isEmpty()) {
                Text("Здесь появятся добавленные клипы", color = Muted, fontSize = 12.sp)
            } else {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    clips.forEachIndexed { index, clip ->
                        Column(
                            Modifier.width(116.dp)
                                .background(if (clip.id == selectedClipId) Color(0xFF393052) else Color(0xFF282B3B), RoundedCornerShape(10.dp))
                                .border(if (clip.id == selectedClipId) 1.dp else 0.dp, if (clip.id == selectedClipId) Purple else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { onSelectClip(clip.id) }
                                .padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("${index + 1}  VIDEO", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(clip.name, color = Color.White, fontSize = 11.sp, maxLines = 2, minLines = 2)
                            Text(if (clip.sourceEndMs > clip.sourceStartMs) formatTime(clip.sourceEndMs - clip.sourceStartMs) else "Выбран", color = Muted, fontSize = 10.sp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolButton("Разделить", Icons.Default.ContentCut, enabled = selected != null && playheadMs > trimStartMs + 500L && playheadMs < trimEndMs - 500L) {
                    selected?.let { onSplit(it.id, playheadMs, trimStartMs, trimEndMs) }
                }
                ToolButton("Удалить", Icons.Default.Delete, enabled = selected != null) { selected?.let { onDelete(it.id) } }
                ToolButton("←", Icons.Default.KeyboardArrowLeft, enabled = selected != null && clips.indexOf(selected) > 0) { selected?.let { onMove(it.id, -1) } }
                ToolButton("→", Icons.Default.KeyboardArrowRight, enabled = selected != null && clips.indexOf(selected) < clips.lastIndex) { selected?.let { onMove(it.id, 1) } }
            }
        }

        if (selected != null && player != null && durationMs > 0L) {
            Column(Modifier.fillMaxWidth().weight(1f, fill = false).background(SurfaceDark, RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("ОБРЕЗКА КЛИПА", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Начало  ${formatTime(trimStartMs)}", color = Muted, fontSize = 11.sp)
                Slider(value = trimStartMs.toFloat().coerceIn(0f, durationMs.toFloat()), onValueChange = {
                    trimStartMs = it.toLong().coerceIn(0L, (trimEndMs - 500L).coerceAtLeast(0L))
                    player.seekTo(trimStartMs)
                }, valueRange = 0f..durationMs.toFloat(), colors = SliderDefaults.colors(thumbColor = Purple, activeTrackColor = Purple))
                Text("Конец  ${formatTime(trimEndMs)}", color = Muted, fontSize = 11.sp)
                Slider(value = trimEndMs.toFloat().coerceIn(0f, durationMs.toFloat()), onValueChange = {
                    trimEndMs = it.toLong().coerceIn((trimStartMs + 500L).coerceAtMost(durationMs), durationMs)
                    if (playheadMs > trimEndMs) player.seekTo(trimEndMs)
                }, valueRange = 0f..durationMs.toFloat(), colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Cyan))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onTrim(selected.id, trimStartMs, trimEndMs) }, modifier = Modifier.weight(1f)) { Text("Применить") }
                    Button(onClick = {
                        if (player.currentPosition < trimStartMs || player.currentPosition >= trimEndMs) player.seekTo(trimStartMs)
                        player.play()
                    }, modifier = Modifier.weight(1f)) { Text("Просмотр фрагмента") }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp), modifier = Modifier.widthIn(min = 70.dp)) {
        Icon(icon, null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun EmptyCard(title: String, subtitle: String) {
    Box(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(18.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.VideoLibrary, null, tint = Purple, modifier = Modifier.size(32.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ProjectCard(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).background(Color(0xFF34304C), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.VideoLibrary, null, tint = Purple) }
        Spacer(Modifier.width(12.dp))
        Column { Text(title, color = Color.White, fontWeight = FontWeight.Medium); Text(subtitle, color = Muted, fontSize = 12.sp) }
    }
}

@Composable
private fun FeatureTile(title: String, status: String, modifier: Modifier) {
    Column(modifier.background(SurfaceDark, RoundedCornerShape(16.dp)).padding(14.dp)) {
        Icon(Icons.Default.AutoAwesome, null, tint = Purple)
        Spacer(Modifier.height(10.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
        Text(status, color = Muted, fontSize = 11.sp)
    }
}

private fun formatTime(timeMs: Long): String {
    val seconds = (timeMs / 1000L).coerceAtLeast(0L)
    return "%02d:%02d".format(seconds / 60L, seconds % 60L)
}

@Composable
private fun AiScreen(modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("AI Studio", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Инструменты искусственного интеллекта", color = Muted)
        listOf("Автоматические субтитры", "Удаление фона", "Улучшение качества", "AI-генерация видео", "Умный монтаж").forEach {
            Row(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(14.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = Purple)
                Spacer(Modifier.width(12.dp))
                Text(it, color = Color.White, modifier = Modifier.weight(1f))
                Text("В разработке", color = Muted, fontSize = 11.sp)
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
    .background(Color(0xCC202231), shape)
    .border(1.dp, Color(0x337F8CFF), shape)
