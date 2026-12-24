package com.aydin.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

private val Navy = Color(0xFF081321)
private val Blue = Color(0xFF168BDE)
private val Panel = Color(0xFF11243A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val player = remember { ExoPlayer.Builder(this@MainActivity).build() }
            var selectedTrack by remember { mutableStateOf<AydinTrack?>(null) }
            var isPlaying by remember { mutableStateOf(false) }
            DisposableEffect(player) {
                val listener = object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                }
                player.addListener(listener)
                onDispose {
                    player.removeListener(listener)
                    player.release()
                }
            }
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Blue, background = Navy, surface = Panel,
                onPrimary = Color.White, onBackground = Color.White, onSurface = Color.White
            )) {
                AydinApp(
                    player = player,
                    selectedTrack = selectedTrack,
                    isPlaying = isPlaying,
                    onTrackSelected = { track, queue ->
                        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        player.setMediaItems(queue.map { MediaItem.fromUri(it.uri) }, index, 0L)
                        player.prepare()
                        player.play()
                        selectedTrack = track
                    },
                    onTogglePlay = {
                        if (player.isPlaying) player.pause() else if (player.mediaItemCount > 0) player.play()
                    }
                )
            }
        }
    }
}

@Composable
private fun AydinApp(
    player: ExoPlayer,
    selectedTrack: AydinTrack?,
    isPlaying: Boolean,
    onTrackSelected: (AydinTrack, List<AydinTrack>) -> Unit,
    onTogglePlay: () -> Unit
) {
    val titles = listOf("خانه", "کتابخانه", "علاقه‌مندی‌ها", "افکت‌های صوتی", "تنظیمات")
    val icons = listOf(Icons.Filled.Home, Icons.Filled.LibraryMusic, Icons.Filled.Favorite, Icons.Filled.Tune, Icons.Filled.Settings)
    var selected by remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0D1C2D)) {
                titles.forEachIndexed { index, title ->
                    NavigationBarItem(selected = selected == index, onClick = { selected = index },
                        icon = { Icon(icons[index], contentDescription = title) }, label = { Text(title, fontSize = 10.sp) })
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF10243B), Navy)))
                .padding(padding).padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("AYDIN", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("MUSIC PLAYER", color = Color(0xFF77BFFF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(18.dp))
            when (selected) {
                0 -> HomeScreen(selectedTrack, isPlaying, player, onTogglePlay)
                1 -> LibraryScreen { track, queue -> onTrackSelected(track, queue) }
                2 -> PlaceholderScreen("علاقه‌مندی‌ها", "آهنگ‌های محبوب شما در این بخش قرار می‌گیرند.")
                3 -> PlaceholderScreen("افکت‌های صوتی", "3D Speakers، 3D Surround و Treble Boost در این بخش پیاده‌سازی می‌شوند.")
                else -> PlaceholderScreen("تنظیمات", "زبان، ظاهر و تنظیمات پخش Aydin")
            }
        }
    }
}

@Composable
private fun HomeScreen(track: AydinTrack?, isPlaying: Boolean, player: ExoPlayer, onTogglePlay: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("موسیقی خودت را زندگی کن", color = Color(0xFFB8D7F3), fontSize = 15.sp)
        Spacer(Modifier.height(20.dp))
        Box(Modifier.size(205.dp).background(
            Brush.linearGradient(listOf(Color(0xFF1E83CB), Color(0xFF102B49), Color(0xFF07111E))), CircleShape
        ), contentAlignment = Alignment.Center) {
            Box(Modifier.size(164.dp).background(Color(0xFF0C1B2C), CircleShape), contentAlignment = Alignment.Center) {
                Text("♫", color = Color(0xFF70C4FF), fontSize = 68.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(track?.title ?: "هنوز آهنگی انتخاب نشده", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(track?.artist ?: "برای شروع، از کتابخانه آهنگ انتخاب کن", color = Color(0xFF91A9C1), fontSize = 13.sp, maxLines = 1)
        Spacer(Modifier.height(18.dp))
        Slider(
            value = if (player.duration > 0) (player.currentPosition.toFloat() / player.duration).coerceIn(0f, 1f) else 0f,
            onValueChange = { value -> if (player.duration > 0) player.seekTo((player.duration * value).toLong()) },
            enabled = track != null
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(player.currentPosition), color = Color(0xFF91A9C1), fontSize = 11.sp)
            Text(formatTime(player.duration.coerceAtLeast(0)), color = Color(0xFF91A9C1), fontSize = 11.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (player.mediaItemCount > 0) player.seekToPreviousMediaItem() }, enabled = player.mediaItemCount > 0) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "قبلی", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.width(20.dp))
            Surface(color = Blue, shape = CircleShape, modifier = Modifier.size(60.dp)) {
                IconButton(onClick = onTogglePlay) {
                    Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "پخش یا مکث",
                        tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
            Spacer(Modifier.width(20.dp))
            IconButton(onClick = { if (player.mediaItemCount > 0) player.seekToNextMediaItem() }, enabled = player.mediaItemCount > 0) {
                Icon(Icons.Filled.SkipNext, contentDescription = "بعدی", tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { EffectChip("3D Speakers"); EffectChip("3D Surround") }
        Spacer(Modifier.height(10.dp))
        EffectChip("Treble Boost")
    }
}

private fun formatTime(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) / 1000).toInt()
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun EffectChip(label: String) {
    Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
        Text(label, modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp), color = Color(0xFF83C9FF), fontSize = 12.sp)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(description, color = Color(0xFF9BB2C9), fontSize = 14.sp)
    }
}
