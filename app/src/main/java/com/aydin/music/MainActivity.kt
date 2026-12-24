package com.aydin.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF081321)
private val Blue = Color(0xFF168BDE)
private val Panel = Color(0xFF11243A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Blue,
                background = Navy,
                surface = Panel,
                onPrimary = Color.White,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                AydinApp()
            }
        }
    }
}

@Composable
private fun AydinApp() {
    val titles = listOf("خانه", "کتابخانه", "علاقه‌مندی‌ها", "افکت‌های صوتی", "تنظیمات")
    val icons = listOf(
        Icons.Filled.Home,
        Icons.Filled.LibraryMusic,
        Icons.Filled.Favorite,
        Icons.Filled.Tune,
        Icons.Filled.Settings
    )
    var selected by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0D1C2D)) {
                titles.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Icon(icons[index], contentDescription = title) },
                        label = { Text(title, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF10243B), Navy)))
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("AYDIN", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("MUSIC PLAYER", color = Color(0xFF77BFFF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(28.dp))
            when (selected) {
                0 -> HomeScreen()
                1 -> PlaceholderScreen("کتابخانه موسیقی", "در مرحله بعد، آهنگ‌های حافظه گوشی اینجا نمایش داده می‌شوند.")
                2 -> PlaceholderScreen("علاقه‌مندی‌ها", "آهنگ‌های محبوب شما در این بخش قرار می‌گیرند.")
                3 -> PlaceholderScreen("افکت‌های صوتی", "3D Speakers، 3D Surround و Treble Boost در این بخش پیاده‌سازی می‌شوند.")
                else -> PlaceholderScreen("تنظیمات", "زبان، ظاهر و تنظیمات پخش Aydin")
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("موسیقی خودت را زندگی کن", color = Color(0xFFB8D7F3), fontSize = 15.sp)
        Spacer(Modifier.height(26.dp))
        Box(
            modifier = Modifier
                .size(218.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF1E83CB), Color(0xFF102B49), Color(0xFF07111E))),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(174.dp)
                    .background(Color(0xFF0C1B2C), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("♫", color = Color(0xFF70C4FF), fontSize = 64.sp)
                    Text("AYDIN", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(25.dp))
        Text("هنوز آهنگی انتخاب نشده", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("برای شروع، از کتابخانه موسیقی انتخاب کن", color = Color(0xFF91A9C1), fontSize = 13.sp)
        Spacer(Modifier.height(25.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⏮", color = Color.White, fontSize = 28.sp)
            Spacer(Modifier.size(28.dp))
            Surface(color = Blue, shape = CircleShape) {
                Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                    Text("▶", color = Color.White, fontSize = 25.sp)
                }
            }
            Spacer(Modifier.size(28.dp))
            Text("⏭", color = Color.White, fontSize = 28.sp)
        }
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EffectChip("3D Speakers")
            EffectChip("3D Surround")
        }
        Spacer(Modifier.height(10.dp))
        EffectChip("Treble Boost")
    }
}

@Composable
private fun EffectChip(label: String) {
    Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
        Text(label, modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp), color = Color(0xFF83C9FF), fontSize = 12.sp)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(description, color = Color(0xFF9BB2C9), fontSize = 14.sp)
    }
}
