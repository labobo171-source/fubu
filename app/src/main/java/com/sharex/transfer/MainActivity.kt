package com.sharex.transfer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.graphics.Bitmap
import android.content.Context
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.NetworkInterface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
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
    var receiveDialog by remember { mutableStateOf(false) }
    var receiveQrText by remember { mutableStateOf("") }
    var transferBusy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scanner = rememberLauncherForActivityResult(ScanContract()) { scanResult ->
        val raw = scanResult.contents
        if (raw.isNullOrBlank()) {
            notice = "اسکن QR لغو شد."
        } else {
            val parts = raw.split("|")
            if (parts.size != 3 || parts[0] != "SHAREX" || parts[1].isBlank() || parts[2].toIntOrNull() != 8988) {
                notice = "QR معتبر ShareX نیست."
            } else if (selectedUris.isEmpty()) {
                notice = "ابتدا فایل‌هایی را برای ارسال انتخاب کن."
            } else if (!transferBusy) {
                transferBusy = true
                val files = selectedUris.toList()
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        try {
                            Socket(parts[1], 8988).use { socket -> sendFiles(context, socket, files) }
                            "ارسال فایل‌ها با موفقیت انجام شد."
                        } catch (e: Exception) {
                            "ارسال ناموفق بود: " + (e.message ?: "خطای اتصال") + ". مطمئن شو گوشی گیرنده در حالت دریافت است و هر دو دستگاه روی یک شبکه‌اند."
                        }
                    }
                    transferBusy = false
                    if (result.startsWith("ارسال فایل‌ها")) selectedUris = emptyList()
                    notice = result
                }
            }
        }
    }
    val startQrScan = {
        val options = ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt("QR گوشی گیرنده را اسکن کن")
            .setBeepEnabled(false)
            .setOrientationLocked(false)
        scanner.launch(options)
    }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        selectedUris = uris
        notice = if (uris.isEmpty()) "فایلی انتخاب نشد." else "${uris.size} فایل انتخاب شد. برای ارسال، دکمه اسکن QR را بزن."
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
                    onSend = { if (selectedUris.isEmpty()) picker.launch(arrayOf("*/*")) else startQrScan() },
                    onReceive = {
                        if (transferBusy) {
                            notice = "یک عملیات انتقال در حال اجراست."
                        } else {
                            val ip = localIpv4Address()
                            if (ip == "IP پیدا نشد") {
                                notice = "آدرس شبکه پیدا نشد. ابتدا به Wi-Fi یا هات‌اسپات متصل شو."
                            } else {
                                receiveQrText = "SHAREX|" + ip + "|8988"
                                receiveDialog = true
                                transferBusy = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        try {
                                            ServerSocket(8988).use { server ->
                                                server.soTimeout = 120000
                                                server.accept().use { socket -> receiveFiles(context, socket) }
                                            }
                                            "دریافت فایل‌ها با موفقیت انجام شد. مسیر: Android/data/com.sharex.transfer/files/ShareX"
                                        } catch (e: Exception) {
                                            "دریافت انجام نشد: " + (e.message ?: "خطای اتصال")
                                        }
                                    }
                                    transferBusy = false
                                    receiveDialog = false
                                    notice = result
                                }
                            }
                        }
                    },
                    onScan = { startQrScan() },
                    onCategory = { mime -> picker.launch(arrayOf(mime)) },
                    onOpenFiles = { tab = 1 }
                )
                1 -> InfoScreen("مدیریت فایل‌ها", "برای انتخاب فایل جهت ارسال، از دکمه ارسال در صفحه خانه استفاده کن.", Modifier.padding(padding))
                2 -> InfoScreen("تاریخچه انتقال", "پس از پیاده‌سازی موتور انتقال، سوابق ارسال و دریافت اینجا نمایش داده می‌شود.", Modifier.padding(padding))
                else -> InfoScreen("تنظیمات ShareX", "زبان، نام دستگاه، امنیت اتصال و تنظیمات انتقال در این بخش قرار می‌گیرند.", Modifier.padding(padding))
            }
        }
        if (receiveDialog) {
            val qrBitmap = remember(receiveQrText) { createQrBitmap(receiveQrText) }
            AlertDialog(
                onDismissRequest = { receiveDialog = false },
                title = { Text("اسکن این کد برای ارسال فایل") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("گوشی فرستنده باید دکمه اسکن QR را بزند. هر دو گوشی به یک Wi-Fi یا هات‌اسپات متصل باشند.")
                        qrBitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "کد QR اتصال ShareX", modifier = Modifier.size(230.dp)) }
                        Text("IP: ${receiveQrText.split("|").getOrNull(1) ?: ""}   •   درگاه: 8988", color = Muted)
                        Text("منتظر اتصال فرستنده هستیم…", color = Cyan)
                    }
                },
                confirmButton = { TextButton(onClick = { receiveDialog = false }) { Text("بستن") } },
                containerColor = Panel,
                titleContentColor = Color.White,
                textContentColor = Color.White
            )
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
                    Text("اتصال مستقیم در شبکه محلی", color = Color.White, fontWeight = FontWeight.Bold)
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


private fun createQrBitmap(value: String): Bitmap? {
    return try {
        val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 640, 640,
            mapOf(EncodeHintType.MARGIN to 1))
        Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888).also { bitmap ->
            for (x in 0 until 640) for (y in 0 until 640) {
                bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
    } catch (_: Exception) { null }
}

private fun localIpv4Address(): String {
    return try {
        val interfaces = NetworkInterface.getNetworkInterfaces().toList()
        val addresses = interfaces
            .filter { it.isUp && !it.isLoopback }
            .sortedBy { if (it.name.startsWith("wlan", ignoreCase = true)) 0 else 1 }
            .flatMap { it.inetAddresses.toList() }
        (addresses.firstOrNull { !it.isLoopbackAddress && it is java.net.Inet4Address && it.hostAddress?.startsWith("192.168.") == true }
            ?: addresses.firstOrNull { !it.isLoopbackAddress && it is java.net.Inet4Address })
            ?.hostAddress ?: "IP پیدا نشد"
    } catch (_: Exception) { "IP پیدا نشد" }
}

private fun displayName(context: Context, uri: Uri): String {
    var name = "file"
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) name = cursor.getString(0) ?: name
    }
    return name.replace("/", "_").replace("\\", "_")
}

private fun sendFiles(context: Context, socket: Socket, uris: List<Uri>) {
    val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
    output.writeInt(uris.size)
    uris.forEach { uri ->
        val name = displayName(context, uri)
        val size = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        require(size >= 0) { "اندازه فایل قابل خواندن نیست: " + name }
        output.writeUTF(name)
        output.writeLong(size)
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(64 * 1024)
            var remaining = size
            while (remaining > 0) {
                val n = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (n < 0) throw java.io.EOFException("خواندن فایل ناقص بود")
                output.write(buffer, 0, n)
                remaining -= n
            }
        } ?: throw IllegalStateException("خواندن فایل ممکن نیست: " + name)
        output.flush()
    }
}

private fun receiveFiles(context: Context, socket: Socket) {
    val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
    val folder = java.io.File(context.getExternalFilesDir(null), "ShareX").apply { mkdirs() }
    val count = input.readInt()
    require(count in 1..500) { "تعداد فایل نامعتبر است" }
    repeat(count) { index ->
        val name = input.readUTF().substringAfterLast('/').substringAfterLast('\\')
        val size = input.readLong()
        require(size in 0..(2L * 1024 * 1024 * 1024)) { "اندازه فایل نامعتبر است" }
        val safeName = name.ifBlank { "received_" + (index + 1) }
        var file = java.io.File(folder, safeName)
        if (file.exists()) {
            val base = file.nameWithoutExtension
            val ext = file.extension
            var suffix = 1
            while (file.exists()) {
                val candidate = if (ext.isBlank()) base + " (" + suffix + ")" else base + " (" + suffix + ")." + ext
                file = java.io.File(folder, candidate)
                suffix++
            }
        }
        BufferedOutputStream(file.outputStream()).use { output ->
            val buffer = ByteArray(64 * 1024)
            var remaining = size
            while (remaining > 0) {
                val n = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (n < 0) throw java.io.EOFException("انتقال ناقص بود")
                output.write(buffer, 0, n)
                remaining -= n
            }
        }
    }
}
