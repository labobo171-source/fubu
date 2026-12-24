package com.sharex.transfer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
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

private val Ink = Color(0xFF101426)
private val Panel = Color(0xFF1B2340)
private val Cyan = Color(0xFF43D9E8)
private val Violet = Color(0xFF8067FF)
private val Muted = Color(0xFF9BA7C7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ShareXApp() }
    }
}

@Composable
private fun ShareXApp() {
    var tab by remember { mutableIntStateOf(0) }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var notice by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        selectedUris = uris
        notice = if (uris.isEmpty()) "فایلی انتخاب نشد." else "${uris.size} فایل برای ارسال انتخاب شد. برای انتقال، ابتدا باید دستگاه مقصد متصل شود."
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan, secondary = Violet, background = Ink,
        surface = Panel, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("خانه") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Folder, null) }, label = { Text("فایل‌ها") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.History, null) }, label = { Text("انتقال‌ها") })
                    NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("تنظیمات") })
                }
            }
        ) { padding ->
            when (tab) {
                0 -> HomeScreen(
                    modifier = Modifier.padding(padding),
                    selectedCount = selectedUris.size,
                    onSend = {
                        if (selectedUris.isEmpty()) {
                            picker.launch(arrayOf("*/*"))
                        } else {
                            notice = "فایل‌ها انتخاب شده‌اند، اما ارسال واقعی هنوز فعال نیست. ابتدا باید اتصال بین دو گوشی و موتور انتقال فایل تکمیل شود."
                        }
                    },
                    onReceive = { notice = "حالت دریافت انتخاب شد. موتور اتصال مستقیم و دریافت فایل هنوز در حال پیاده‌سازی است؛ در این نسخه دریافت واقعی انجام نمی‌شود." },
                    onScan = { notice = "اسکن QR در نسخه بعدی پس از اضافه شدن اتصال دستگاه‌ها فعال می‌شود." },
                    onCategory = { mime -> picker.launch(arrayOf(mime)) },
                    onOpenFiles = { tab = 1 }
                )
                1 -> InfoScreen("مدیریت فایل‌ها", "برای انتخاب فایل جهت ارسال، از دکمه ارسال در صفحه خانه استفاده کن.", Modifier.padding(padding))
                2 -> InfoScreen("تاریخچه انتقال", "پس از پیاده‌سازی موتور انتقال، سوابق ارسال و دریافت اینجا نمایش داده می‌شود.", Modifier.padding(padding))
                else -> InfoScreen("تنظیمات ShareX", "زبان، نام دستگاه، امنیت اتصال و تنظیمات انتقال در این بخش قرار می‌گیرند.", Modifier.padding(padding))
            }
        }
        notice?.let { message ->
            AlertDialog(
                onDismissRequest = { notice = null },
                confirmButton = { TextButton(onClick = { notice = null }) { Text("متوجه شدم") } },
                title = { Text("ShareX") },
                text = { Text(message) },
                containerColor = Panel,
                titleContentColor = Color.White,
                textContentColor = Muted
            )
        }
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier = Modifier,
    selectedCount: Int,
    onSend: () -> Unit,
    onReceive: () -> Unit,
    onScan: () -> Unit,
    onCategory: (String) -> Unit,
    onOpenFiles: () -> Unit
) {
    Column(
        modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF151D38), Ink)))
            .padding(horizontal = 20.dp).padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).background(Brush.linearGradient(listOf(Cyan, Violet)), RoundedCornerShape(15.dp)), Alignment.Center) {
                Icon(Icons.Default.Bolt, null, tint = Ink, modifier = Modifier.size(29.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("ShareX", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("انتقال سریع، ساده و آفلاین", color = Muted, fontSize = 12.sp)
            }
            IconButton(onClick = onScan) {
                Icon(Icons.Default.QrCodeScanner, "اسکن QR", tint = Cyan, modifier = Modifier.size(27.dp))
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(132.dp).background(Brush.linearGradient(listOf(Violet, Cyan)), CircleShape), Alignment.Center) {
                    Box(Modifier.size(112.dp).background(Ink.copy(alpha = .92f), CircleShape), Alignment.Center) {
                        Icon(Icons.Default.Wifi, null, tint = Cyan, modifier = Modifier.size(52.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("ارسال و دریافت بدون اینترنت", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("اتصال مستقیم بین دستگاه‌ها", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onSend, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Violet), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Default.Send, null); Spacer(Modifier.width(7.dp)); Text(if (selectedCount == 0) "انتخاب فایل" else "ارسال ($selectedCount)")
                    }
                    OutlinedButton(onClick = onReceive, modifier = Modifier.weight(1f).height(52.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Cyan), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Default.CallReceived, null, tint = Cyan); Spacer(Modifier.width(7.dp)); Text("دریافت", color = Cyan)
                    }
                }
                if (selectedCount > 0) {
                    Spacer(Modifier.height(10.dp))
                    Text("$selectedCount فایل انتخاب شده", color = Cyan, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("دسته‌بندی فایل‌ها", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenFiles) { Text("همه فایل‌ها", color = Cyan) }
        }
        val items = listOf(
            Triple("عکس‌ها", Icons.Default.Photo, "image/*"),
            Triple("ویدئوها", Icons.Default.VideoLibrary, "video/*"),
            Triple("موسیقی", Icons.Default.MusicNote, "audio/*"),
            Triple("اسناد", Icons.Default.Description, "application/pdf"),
            Triple("همه فایل‌ها", Icons.Default.FolderOpen, "*/*")
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items.size) { i ->
                Card(
                    modifier = Modifier.clickable { onCategory(items[i].third) },
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.width(92.dp).padding(vertical = 17.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(items[i].second, null, tint = Cyan, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(items[i].first, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text("انتخاب فایل", color = Muted, fontSize = 10.sp)
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202C4B)), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, null, tint = Cyan)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("اتصال امن و مستقیم", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("بدون مصرف اینترنت و بدون سرور پولی", color = Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun InfoScreen(title: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(description, color = Muted, fontSize = 14.sp)
    }
}
