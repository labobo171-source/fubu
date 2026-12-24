package com.aydin.music

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.delay

private val Navy = Color(0xFF081321)
private val Blue = Color(0xFF168BDE)
private val Panel = Color(0xFF11243A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val controllerFuture = remember {
                val token = SessionToken(this@MainActivity, ComponentName(this@MainActivity, MusicPlaybackService::class.java))
                MediaController.Builder(this@MainActivity, token).buildAsync()
            }
            var controller by remember { mutableStateOf<MediaController?>(null) }
            var selectedTrack by remember { mutableStateOf<AydinTrack?>(null) }
            var isPlaying by remember { mutableStateOf(false) }
            DisposableEffect(controllerFuture) {
                controllerFuture.addListener({ controller = runCatching { controllerFuture.get() }.getOrNull() },
                    ContextCompat.getMainExecutor(this@MainActivity))
                onDispose { MediaController.releaseFuture(controllerFuture) }
            }
            DisposableEffect(controller) {
                val active = controller
                if (active == null) onDispose { } else {
                    isPlaying = active.isPlaying
                    val listener = object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            val title = mediaItem?.mediaMetadata?.title?.toString()
                            val artist = mediaItem?.mediaMetadata?.artist?.toString()
                            if (title != null) selectedTrack = selectedTrack?.copy(title = title, artist = artist ?: selectedTrack?.artist.orEmpty())
                        }
                    }
                    active.addListener(listener)
                    onDispose { active.removeListener(listener) }
                }
            }
            MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Navy, surface = Panel,
                onPrimary = Color.White, onBackground = Color.White, onSurface = Color.White)) {
                val active = controller
                if (active == null) Box(Modifier.fillMaxSize().background(Navy), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Blue)
                } else AydinApp(
                    player = active, selectedTrack = selectedTrack, isPlaying = isPlaying,
                    audioSessionId = MusicPlaybackService.audioSessionId,
                    onTrackSelected = { track, queue ->
                        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        val items = queue.map { item ->
                            MediaItem.Builder().setUri(item.uri).setMediaMetadata(MediaMetadata.Builder()
                                .setTitle(item.title).setArtist(item.artist).build()).build()
                        }
                        active.setMediaItems(items, index, 0L)
                        active.prepare()
                        active.play()
                        selectedTrack = track
                    },
                    onTogglePlay = { if (active.isPlaying) active.pause() else if (active.mediaItemCount > 0) active.play() }
                )
            }
        }
    }
}

@Composable
private fun AydinApp(
    player: Player, selectedTrack: AydinTrack?, isPlaying: Boolean, audioSessionId: Int,
    onTrackSelected: (AydinTrack, List<AydinTrack>) -> Unit, onTogglePlay: () -> Unit
) {
    val titles = listOf("خانه", "کتابخانه", "علاقه‌مندی‌ها", "افکت‌های صوتی", "تنظیمات")
    val icons = listOf(Icons.Filled.Home, Icons.Filled.LibraryMusic, Icons.Filled.Favorite, Icons.Filled.Tune, Icons.Filled.Settings)
    var selected by remember { mutableIntStateOf(0) }
    val effects = remember(audioSessionId) { AudioEffectsManager(audioSessionId) }
    var speakers by remember { mutableStateOf(false) }
    var surround by remember { mutableStateOf(false) }
    var treble by remember { mutableStateOf(false) }
    var effectMessage by remember { mutableStateOf("") }
    DisposableEffect(effects) { onDispose { effects.release() } }
    Scaffold(containerColor = Navy, bottomBar = {
        NavigationBar(containerColor = Color(0xFF0D1C2D)) {
            titles.forEachIndexed { index, title ->
                NavigationBarItem(selected = selected == index, onClick = { selected = index },
                    icon = { Icon(icons[index], contentDescription = title) }, label = { Text(title, fontSize = 10.sp) })
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF10243B), Navy)))
            .padding(padding).padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("AYDIN", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("MUSIC PLAYER", color = Color(0xFF77BFFF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(14.dp))
            when (selected) {
                0 -> HomeScreen(selectedTrack, isPlaying, player, audioSessionId, onTogglePlay,
                    speakers, surround, treble,
                    { enabled -> val ok = effects.setSpeakers(enabled); if (ok) speakers = enabled else effectMessage = "3D Speakers روی این دستگاه پشتیبانی نمی‌شود." },
                    { enabled -> val ok = effects.setSurround(enabled); if (ok) surround = enabled else effectMessage = "3D Surround روی این دستگاه پشتیبانی نمی‌شود." },
                    { enabled -> val ok = effects.setTreble(enabled); if (ok) treble = enabled else effectMessage = "Treble Boost روی این دستگاه پشتیبانی نمی‌شود." })
                1 -> LibraryScreen(onTrackSelected)
                2 -> LibraryScreen(onTrackSelected, favoritesOnly = true)
                3 -> EffectsScreen(speakers, surround, treble,
                    { enabled -> val ok = effects.setSpeakers(enabled); if (ok) speakers = enabled else effectMessage = "این افکت پشتیبانی نمی‌شود." },
                    { enabled -> val ok = effects.setSurround(enabled); if (ok) surround = enabled else effectMessage = "این افکت پشتیبانی نمی‌شود." },
                    { enabled -> val ok = effects.setTreble(enabled); if (ok) treble = enabled else effectMessage = "این افکت پشتیبانی نمی‌شود." },
                    effectMessage)
                else -> PlaceholderScreen("تنظیمات", "زبان، ظاهر و تنظیمات پخش Aydin")
            }
        }
    }
}

@Composable
private fun HomeScreen(
    track: AydinTrack?, isPlaying: Boolean, player: Player, audioSessionId: Int, onTogglePlay: () -> Unit,
    speakers: Boolean, surround: Boolean, treble: Boolean,
    onSpeakers: (Boolean) -> Unit, onSurround: (Boolean) -> Unit, onTreble: (Boolean) -> Unit
) {
    var position by remember { mutableLongStateOf(player.currentPosition.coerceAtLeast(0)) }
    var duration by remember { mutableLongStateOf(player.duration.coerceAtLeast(0)) }
    var seeking by remember { mutableStateOf(false) }
    LaunchedEffect(player) {
        while (true) {
            if (!seeking) {
                position = player.currentPosition.coerceAtLeast(0)
                duration = player.duration.coerceAtLeast(0)
            }
            delay(250)
        }
    }
    var repeatMode by remember { mutableIntStateOf(player.repeatMode) }
    var shuffle by remember { mutableStateOf(player.shuffleModeEnabled) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRepeatModeChanged(repeatModeValue: Int) { repeatMode = repeatModeValue }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { shuffle = shuffleModeEnabled }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { position = 0; duration = player.duration.coerceAtLeast(0) }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("موسیقی خودت را زندگی کن", color = Color(0xFFB8D7F3), fontSize = 15.sp)
        Spacer(Modifier.height(14.dp))
        Box(Modifier.size(170.dp).background(Brush.linearGradient(listOf(Color(0xFF1E83CB), Color(0xFF102B49), Color(0xFF07111E))), CircleShape),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(136.dp).background(Color(0xFF0C1B2C), CircleShape), contentAlignment = Alignment.Center) {
                Text("♫", color = Color(0xFF70C4FF), fontSize = 58.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(track?.title ?: "هنوز آهنگی انتخاب نشده", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(track?.artist ?: "برای شروع، از کتابخانه آهنگ انتخاب کن", color = Color(0xFF91A9C1), fontSize = 13.sp, maxLines = 1)
        SpectrumBars(audioSessionId, isPlaying)
        Slider(value = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
            onValueChange = { value -> seeking = true; position = (duration * value).toLong() },
            onValueChangeFinished = { if (duration > 0) player.seekTo(position); seeking = false },
            enabled = player.mediaItemCount > 0)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(position), color = Color(0xFF91A9C1), fontSize = 11.sp)
            Text(formatTime(duration), color = Color(0xFF91A9C1), fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (player.mediaItemCount > 0) player.seekToPreviousMediaItem() }, enabled = player.mediaItemCount > 0) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "قبلی", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.width(18.dp))
            Surface(color = Blue, shape = CircleShape, modifier = Modifier.size(58.dp)) {
                IconButton(onClick = onTogglePlay) {
                    Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "پخش یا مکث",
                        tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
            Spacer(Modifier.width(18.dp))
            IconButton(onClick = { if (player.mediaItemCount > 0) player.seekToNextMediaItem() }, enabled = player.mediaItemCount > 0) {
                Icon(Icons.Filled.SkipNext, contentDescription = "بعدی", tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = repeatMode == Player.REPEAT_MODE_ONE, onClick = {
                player.repeatMode = if (repeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
            }, label = { Text("تکرار یک") })
            Spacer(Modifier.width(5.dp))
            FilterChip(selected = repeatMode == Player.REPEAT_MODE_ALL, onClick = {
                player.repeatMode = if (repeatMode == Player.REPEAT_MODE_ALL) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ALL
            }, label = { Text("تکرار همه") })
            Spacer(Modifier.width(5.dp))
            FilterChip(selected = shuffle, onClick = { player.shuffleModeEnabled = !player.shuffleModeEnabled },
                label = { Text("شافل") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            FilterChip(selected = speakers, onClick = { onSpeakers(!speakers) }, label = { Text("3D Speakers") })
            FilterChip(selected = surround, onClick = { onSurround(!surround) }, label = { Text("3D Surround") })
        }
        FilterChip(selected = treble, onClick = { onTreble(!treble) }, label = { Text("Treble Boost") })
    }
}

@Composable
private fun SpectrumBars(audioSessionId: Int, isPlaying: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var bars by remember { mutableStateOf(List(28) { 0.06f }) }
    var permissionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permissionGranted = it }
    LaunchedEffect(Unit) { if (!permissionGranted) permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
    DisposableEffect(audioSessionId, isPlaying, permissionGranted) {
        var visualizer: Visualizer? = null
        if (permissionGranted && isPlaying && audioSessionId != 0) {
            runCatching {
                val v = Visualizer(audioSessionId)
                v.captureSize = Visualizer.getCaptureSizeRange()[1]
                v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) {}
                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                        if (fft != null) bars = (0 until 28).map { index ->
                            val bin = (index + 1).coerceAtMost(fft.size - 1)
                            val real = fft[bin].toInt()
                            val imag = if (bin + 1 < fft.size) fft[bin + 1].toInt() else 0
                            (kotlin.math.sqrt((real * real + imag * imag).toDouble()) / 42.0).toFloat().coerceIn(0.06f, 1f)
                        }
                    }
                }, Visualizer.getMaxCaptureRate() / 2, false, true)
                v.enabled = true
                visualizer = v
            }
        }
        onDispose { runCatching { visualizer?.release() } }
    }
    Canvas(Modifier.fillMaxWidth().height(34.dp)) {
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * (bars.size - 1)) / bars.size
        bars.forEachIndexed { index, level ->
            val h = size.height * level
            drawRect(Blue, topLeft = androidx.compose.ui.geometry.Offset(index * (barWidth + gap), (size.height - h) / 2),
                size = androidx.compose.ui.geometry.Size(barWidth, h))
        }
    }
}

@Composable
private fun EffectsScreen(
    speakers: Boolean, surround: Boolean, treble: Boolean,
    onSpeakers: (Boolean) -> Unit, onSurround: (Boolean) -> Unit, onTreble: (Boolean) -> Unit, message: String
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("افکت‌های صوتی", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        FilterChip(selected = speakers, onClick = { onSpeakers(!speakers) }, label = { Text("3D Speakers") }, modifier = Modifier.padding(7.dp))
        FilterChip(selected = surround, onClick = { onSurround(!surround) }, label = { Text("3D Surround") }, modifier = Modifier.padding(7.dp))
        FilterChip(selected = treble, onClick = { onTreble(!treble) }, label = { Text("Treble Boost") }, modifier = Modifier.padding(7.dp))
        if (message.isNotBlank()) Text(message, color = Color(0xFFFFB4AB), fontSize = 12.sp)
    }
}

private fun formatTime(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) / 1000).toInt()
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(description, color = Color(0xFF9BB2C9), fontSize = 14.sp)
    }
}
