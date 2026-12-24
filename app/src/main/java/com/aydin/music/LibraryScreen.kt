package com.aydin.music

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AydinTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri,
    val artworkUri: Uri?
)
private val libraryPanel = Color(0xFF11243A)

@Composable
fun LibraryScreen(onTrackSelected: (AydinTrack, List<AydinTrack>) -> Unit, favoritesOnly: Boolean = false) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) }
    var tracks by remember { mutableStateOf(emptyList<AydinTrack>()) }
    var search by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("title") }
    val prefs = remember { context.getSharedPreferences("aydin_library", android.content.Context.MODE_PRIVATE) }
    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(granted, sort) { if (granted) tracks = withContext(Dispatchers.IO) { queryAydinTracks(context, sort) } }

    Column(Modifier.fillMaxSize()) {
        Text(if (favoritesOnly) "علاقه‌مندی‌ها" else "کتابخانه موسیقی", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (!granted) {
            Text("برای نمایش آهنگ‌های گوشی، اجازه دسترسی به موسیقی را بده.", color = Color(0xFFB8D7F3))
            Button(onClick = { requestPermission.launch(permission) }) { Text("اجازه دسترسی به موسیقی") }
        } else {
            OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
                singleLine = true, leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "جست‌وجو") },
                placeholder = { Text("جست‌وجوی آهنگ یا خواننده") })
            if (!favoritesOnly) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("مرتب‌سازی:", color = Color(0xFF9BB2C9), fontSize = 12.sp)
                    TextButton(onClick = { sort = "title" }) { Text("نام") }
                    TextButton(onClick = { sort = "artist" }) { Text("خواننده") }
                    TextButton(onClick = { sort = "date" }) { Text("تاریخ افزودن") }
                }
            }
            val visibleTracks = tracks.filter {
                (!favoritesOnly || favorites.contains(it.id.toString())) &&
                    (it.title.contains(search, true) || it.artist.contains(search, true))
            }
            Text("${visibleTracks.size} آهنگ", color = Color(0xFF9BB2C9), fontSize = 12.sp)
            if (visibleTracks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (favoritesOnly) "هنوز آهنگ محبوبی انتخاب نشده." else "آهنگی پیدا نشد.", color = Color(0xFF9BB2C9))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibleTracks, key = { it.id }) { track ->
                        Row(Modifier.fillMaxWidth().background(libraryPanel, RoundedCornerShape(14.dp)).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).background(Color(0xFF1B3B5B), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFF83C9FF))
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp).clickable { onTrackSelected(track, tracks) }) {
                                Text(track.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(track.artist, color = Color(0xFF9BB2C9), fontSize = 12.sp, maxLines = 1)
                            }
                            IconButton(onClick = {
                                val key = track.id.toString()
                                favorites = if (favorites.contains(key)) favorites - key else favorites + key
                                prefs.edit().putStringSet("favorites", favorites).apply()
                            }) {
                                Icon(if (favorites.contains(track.id.toString())) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "علاقه‌مندی", tint = if (favorites.contains(track.id.toString())) Color(0xFFFF6B91) else Color(0xFF83C9FF))
                            }
                            IconButton(onClick = { shareAydinTrack(context, track) }) {
                                Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری آهنگ", tint = Color(0xFF83C9FF))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun queryAydinTracks(context: android.content.Context, sort: String): List<AydinTrack> {
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val order = when (sort) {
        "artist" -> "${MediaStore.Audio.Media.ARTIST} COLLATE NOCASE ASC"
        "date" -> "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        else -> "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
    }
    val result = mutableListOf<AydinTrack>()
    val cursor: Cursor? = context.contentResolver.query(collection,
        arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM_ID),
        "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, order)
    cursor?.use {
        val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        while (it.moveToNext()) {
            val id = it.getLong(idColumn)
            val title = it.getString(titleColumn) ?: "بدون نام"
            val rawArtist = it.getString(artistColumn)
            val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "خواننده نامشخص" else rawArtist
            val albumId = it.getLong(albumColumn)
            val art = if (albumId > 0) Uri.parse("content://media/external/audio/albumart/$albumId") else null
            result += AydinTrack(id, title, artist, Uri.withAppendedPath(collection, id.toString()), art)
        }
    }
    return result
}

private fun shareAydinTrack(context: android.content.Context, track: AydinTrack) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, track.uri)
        clipData = android.content.ClipData.newUri(context.contentResolver, track.title, track.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری ${track.title}"))
}
