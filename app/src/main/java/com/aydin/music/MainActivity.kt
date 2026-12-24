package com.aydin.music

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val Navy = Color(0xFF050D1D)
private val Blue = Color(0xFF13BFFF)
private val Purple = Color(0xFF9B42FF)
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
                            val art = mediaItem?.mediaMetadata?.artworkUri
                            if (title != null) selectedTrack = selectedTrack?.copy(title = title, artist = artist ?: selectedTrack?.artist.orEmpty(), artworkUri = art)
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
                            val metadata = MediaMetadata.Builder().setTitle(item.title).setArtist(item.artist)
                            item.artworkUri?.let { metadata.setArtworkUri(it) }
                            MediaItem.Builder().setUri(item.uri).setMediaMetadata(metadata.build()).build()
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
        NavigationBar(containerColor = Color(0xFF07152A)) {
            titles.forEachIndexed { index, title ->
                NavigationBarItem(selected = selected == index, onClick = { selected = index },
                    icon = { Icon(icons[index], contentDescription = title) }, label = { Text(title, fontSize = 10.sp) })
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07152A), Navy)))
            .padding(padding).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Blue, modifier = Modifier.size(27.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AYDIN", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                }
                Text("MUSIC PLAYER", color = Color(0xFF77BFFF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(6.dp))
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
                    { enabled -> val ok = effects.setTreble(enabled); if (ok) treble = enabled else effectMessage = "این افکت پشتیبانی نمی‌شود." }, effectMessage)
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
    val context = LocalContext.current
    var position by remember { mutableLongStateOf(player.currentPosition.coerceAtLeast(0)) }
    var duration by remember { mutableLongStateOf(player.duration.coerceAtLeast(0)) }
    var repeatMode by remember { mutableIntStateOf(player.repeatMode) }
    var shuffle by remember { mutableStateOf(player.shuffleModeEnabled) }
    val prefs = remember { context.getSharedPreferences("aydin_library", android.content.Context.MODE_PRIVATE) }
    var favorite by remember(track?.id) { mutableStateOf(track?.let { prefs.getStringSet("favorites", emptySet())?.contains(it.id.toString()) } == true) }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0)
            duration = player.duration.coerceAtLeast(0)
            delay(180)
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRepeatModeChanged(repeatModeValue: Int) { repeatMode = repeatModeValue }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { shuffle = shuffleModeEnabled }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { position = 0; duration = player.duration.coerceAtLeast(0) }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    val levels = rememberSpectrumLevels(audioSessionId, isPlaying)
    val progress = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
        Text("موسیقی خودت را زندگی کن", color = Color(0xFFB8D7F3), fontSize = 13.sp)
        Row(Modifier.fillMaxWidth().height(222.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            SpectrumSide(levels, Modifier.width(48.dp).height(174.dp), reverse = true)
            CircularAlbumSeek(track?.artworkUri, progress, position, duration, duration > 0, onSeek = { fraction ->
                if (duration > 0) { val target = (duration * fraction).toLong(); player.seekTo(target); position = target }
            }, modifier = Modifier.size(224.dp))
            SpectrumSide(levels, Modifier.width(48.dp).height(174.dp), reverse = false)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = {
                val key = track?.id?.toString() ?: return@IconButton
                val current = prefs.getStringSet("favorites", emptySet())?.toMutableSet() ?: mutableSetOf()
                if (current.contains(key)) current.remove(key) else current.add(key)
                prefs.edit().putStringSet("favorites", current).apply()
                favorite = current.contains(key)
            }, enabled = track != null) {
                Icon(if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = "علاقه‌مندی",
                    tint = if (favorite) Color(0xFFFF477E) else Color(0xFF62B8FF), modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(track?.title ?: "هنوز آهنگی انتخاب نشده", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(track?.artist ?: "برای شروع از کتابخانه آهنگ انتخاب کن", color = Color(0xFFAFC3DA), fontSize = 13.sp, maxLines = 1)
            }
            IconButton(onClick = {
                val current = track ?: return@IconButton
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/*"; putExtra(Intent.EXTRA_STREAM, current.uri)
                    clipData = android.content.ClipData.newUri(context.contentResolver, current.title, current.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری ${current.title}"))
            }, enabled = track != null) {
                Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری", tint = Color(0xFF62B8FF), modifier = Modifier.size(29.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                player.repeatMode = when (repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
            }) {
                Icon(if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = when (repeatMode) { Player.REPEAT_MODE_ALL -> "تکرار همه"; Player.REPEAT_MODE_ONE -> "تکرار یک"; else -> "تکرار خاموش" },
                    tint = if (repeatMode == Player.REPEAT_MODE_OFF) Color(0xFF71849B) else Blue, modifier = Modifier.size(29.dp))
            }
            IconButton(onClick = { if (player.mediaItemCount > 0) player.seekToPreviousMediaItem() }, enabled = player.mediaItemCount > 0) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "قبلی", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Surface(color = Blue, shape = CircleShape, modifier = Modifier.size(62.dp)) {
                IconButton(onClick = onTogglePlay) {
                    Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "پخش یا مکث",
                        tint = Color.White, modifier = Modifier.size(38.dp))
                }
            }
            IconButton(onClick = { if (player.mediaItemCount > 0) player.seekToNextMediaItem() }, enabled = player.mediaItemCount > 0) {
                Icon(Icons.Filled.SkipNext, contentDescription = "بعدی", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = { player.shuffleModeEnabled = !shuffle }) {
                Icon(Icons.Filled.Shuffle, contentDescription = "پخش تصادفی", tint = if (shuffle) Blue else Color(0xFF71849B), modifier = Modifier.size(29.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            EffectPill("3D Speakers", speakers, onSpeakers)
            EffectPill("3D Surround", surround, onSurround)
            EffectPill("Treble Boost", treble, onTreble)
        }
    }
}

@Composable
private fun CircularAlbumSeek(artworkUri: android.net.Uri?, progress: Float, position: Long, duration: Long, enabled: Boolean, onSeek: (Float) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.pointerInput(enabled) {
        fun seekAt(point: Offset) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val angle = Math.toDegrees(atan2((point.y - cy).toDouble(), (point.x - cx).toDouble())).toFloat()
            val fraction = ((angle + 90f + 360f) % 360f) / 360f
            if (enabled) onSeek(fraction)
        }
        detectTapGestures { seekAt(it) }
    }.pointerInput(enabled) {
        fun seekAt(point: Offset) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val angle = Math.toDegrees(atan2((point.y - cy).toDouble(), (point.x - cx).toDouble())).toFloat()
            val fraction = ((angle + 90f + 360f) % 360f) / 360f
            if (enabled) onSeek(fraction)
        }
        detectDragGestures { change, _ -> change.consume(); seekAt(change.position) }
    }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f + 3.dp.toPx()
            drawArc(Color(0xFF20365B), -90f, 360f, false, topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round))
            if (progress > 0f) drawArc(Brush.sweepGradient(listOf(Blue, Purple, Blue)), -90f, 360f * progress, false,
                topLeft = Offset(inset, inset), size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round))
            val radius = size.minDimension / 2f - inset
            val angle = Math.toRadians((-90.0 + 360.0 * progress).toDouble())
            drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(size.width / 2f + cos(angle).toFloat() * radius,
                size.height / 2f + sin(angle).toFloat() * radius))
        }
        Box(Modifier.fillMaxSize().padding(17.dp).clip(CircleShape).background(Color(0xFF10243B)), contentAlignment = Alignment.Center) {
            if (artworkUri != null) {
                AsyncImage(model = artworkUri, contentDescription = "کاور آهنگ", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
            } else {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFF75C9FF), modifier = Modifier.size(72.dp))
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Text("${formatTime(position)} / ${formatTime(duration)}", color = Color.White, fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 22.dp))
            }
        }
    }
}

@Composable
private fun rememberSpectrumLevels(audioSessionId: Int, isPlaying: Boolean): List<Float> {
    val context = LocalContext.current
    var levels by remember { mutableStateOf(List(22) { 0.06f }) }
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.RECORD_AUDIO) }
    DisposableEffect(audioSessionId, isPlaying, granted) {
        var visualizer: Visualizer? = null
        if (granted && isPlaying && audioSessionId != 0) runCatching {
            val visual = Visualizer(audioSessionId)
            visual.captureSize = Visualizer.getCaptureSizeRange()[1]
            visual.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) {}
                override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                    if (fft != null) levels = (0 until 22).map { index ->
                        val bin = (index + 2).coerceAtMost(fft.size - 1)
                        val re = fft[bin].toInt()
                        val im = if (bin + 1 < fft.size) fft[bin + 1].toInt() else 0
                        (kotlin.math.sqrt((re * re + im * im).toDouble()) / 38.0).toFloat().coerceIn(0.06f, 1f)
                    }
                }
            }, Visualizer.getMaxCaptureRate() / 2, false, true)
            visual.enabled = true
            visualizer = visual
        }
        onDispose { runCatching { visualizer?.release() } }
    }
    return levels
}

@Composable
private fun SpectrumSide(levels: List<Float>, modifier: Modifier = Modifier, reverse: Boolean) {
    Canvas(modifier) {
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * (levels.size - 1)) / levels.size
        levels.forEachIndexed { index, level ->
            val h = size.height * level
            val xIndex = if (reverse) levels.lastIndex - index else index
            val x = xIndex * (barWidth + gap)
            drawRoundRect(Brush.verticalGradient(listOf(if (reverse) Blue else Purple, Color(0xFF2756D9))),
                topLeft = Offset(x, (size.height - h) / 2), size = androidx.compose.ui.geometry.Size(barWidth, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2))
        }
    }
}

@Composable
private fun EffectPill(label: String, selected: Boolean, onClick: (Boolean) -> Unit) {
    FilterChip(selected = selected, onClick = { onClick(!selected) }, label = { Text(label, fontSize = 10.sp) },
        modifier = Modifier.padding(horizontal = 1.dp))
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
